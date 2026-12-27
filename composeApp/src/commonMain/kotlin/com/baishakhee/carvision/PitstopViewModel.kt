@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.baishakhee.carvision

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlin.random.Random

data class UiState(
    val initialized: Boolean=false, val busy: Boolean=false, val running:Boolean=false,
    val cameras:List<CameraDevice> = emptyList(), val settings:MonitorSettings=MonitorSettings(),
    val frame:Frame?=null, val boxes:List<VehicleBox> = emptyList(), val presence:Presence=Presence.UNKNOWN,
    val dwell:Long?=null, val history:List<Visit> = emptyList(), val detail:String="Opening local database…",
    val inferenceMs:Long=0, val frames:Long=0, val error:String?=null
) { val camera get()=cameras.firstOrNull{it.id==settings.cameraId} }

class PitstopViewModel(
    private val gateway:CameraGateway, private val detectorFactory:()->Detector,
    private val store:LocalStore, private val exporter:CsvExporter,
    private val scope:CoroutineScope
) {
    private val data=MutableStateFlow(UiState())
    val state:StateFlow<UiState> = data.asStateFlow()
    private val lock=Mutex()
    private var job:Job?=null
    private var generation=0
    private var closed=false
    private val timer=TimeSource.Monotonic.markNow()
    private fun mono()=timer.elapsedNow().inWholeMilliseconds
    private fun wall()=Clock.System.now().toEpochMilliseconds()
    private fun newMachine(settings:MonitorSettings)=PresenceMachine(settings.pitstop,settings.entrySeconds*1000L,settings.exitSeconds*1000L, id={"${wall()}-${Random.nextLong()}"})
    private var machine=newMachine(MonitorSettings())
    init { scope.launch {
        try {
            store.recover()
            val saved=store.loadSettings()
            machine=newMachine(saved)
            val history=store.history()
            data.update{it.copy(initialized=true,settings=saved,history=history,detail="Select a camera and start monitoring")}
            refreshInternal()
        } catch(e:Exception) { if(e is CancellationException) throw e; data.update{it.copy(error="Initialization: ${e.message}",detail="Initialization failed")} }
    } }
    private suspend fun refreshInternal() {
        val cams=gateway.discover()
        val s=data.value.settings
        val next=if(s.cameraId.isEmpty() && cams.isNotEmpty()) s.copy(cameraId=cams.first().id) else s
        if(next!=s) store.saveSettings(next)
        data.update{it.copy(cameras=cams,settings=next,error=null)}
    }
    fun refresh() { if(closed) return; scope.launch { try { lock.withLock{refreshInternal()} } catch(e:Exception){if(e is CancellationException) throw e; fail(e)} } }
    private fun fail(e:Throwable) { data.update{it.copy(error=e.message?:e.toString())} }
    private suspend fun persist(events:List<VisitEvent>) {
        for(event in events) when(event) {
            is VisitEvent.Started -> store.add(event.visit)
            is VisitEvent.Finished -> store.finish(event.id,event.end,event.dwellMs,event.status)
        }
        if(events.isNotEmpty()) { val history=store.history();data.update{it.copy(history=history)} }
    }
    fun selectPitstop(index:Int) {
        if(index !in 1..4 || closed) return
        scope.launch { lock.withLock {
            try {
                if(data.value.settings.pitstop==index) return@withLock
                generation++
                persist(machine.interrupt())
                val s=data.value.settings.copy(pitstop=index)
                store.saveSettings(s);machine=newMachine(s)
                data.update{it.copy(settings=s,presence=Presence.UNKNOWN,dwell=null,boxes=emptyList(),detail="Selected ${vehicleLabel(index)} · waiting for fresh frames")}
            } catch(e:Exception){if(e is CancellationException) throw e;fail(e)}
        } }
    }
    fun selectCamera(id:String) {
        if(closed || id==data.value.settings.cameraId) return
        scope.launch {
            val restart=data.value.running
            stopAndJoin()
            lock.withLock {
                try { val s=data.value.settings.copy(cameraId=id);store.saveSettings(s);data.update{it.copy(settings=s,frame=null,boxes=emptyList(),detail="Camera selected")}}
                catch(e:Exception){if(e is CancellationException) throw e;fail(e)}
            }
            if(restart) start()
        }
    }
    fun saveSettings(settings:MonitorSettings) {
        if(closed) return
        scope.launch {
            lock.withLock{
                try {
                    val s=settings.copy(pitstop=data.value.settings.pitstop,cameraId=data.value.settings.cameraId)
                    generation++;persist(machine.interrupt());store.saveSettings(s);machine=newMachine(s)
                    data.update{it.copy(settings=s,presence=Presence.UNKNOWN,dwell=null,frame=null,boxes=emptyList(),detail="Detection settings saved")}
                } catch(e:Exception){if(e is CancellationException) throw e;fail(e)}
            }
        }
    }
    fun start() {
        if(closed || !data.value.initialized || job?.isActive==true) return
        val camera=data.value.camera ?: run {data.update{it.copy(error="Select an available camera")};return}
        data.update{it.copy(running=true,busy=true,error=null,detail="Loading local vehicle model…")}
        job=scope.launch {
            try {
                var attempt=0
                while(isActive) {
                    var detector:Detector?=null
                    var stream:CameraStream?=null
                    try {
                        val engine=detectorFactory();detector=engine;engine.start()
                        data.update{it.copy(detail="Opening ${camera.name}…")}
                        val opened=gateway.open(camera);stream=opened
                        data.update{it.copy(busy=false,detail="Live · waiting for confirmation")}
                        var lastFrame=mono()
                        coroutineScope {
                            val watchdog=launch {
                                while(isActive) {
                                    delay(200)
                                    if(mono()-lastFrame>5000) throw CameraFailure("Camera frame timeout")
                                    lock.withLock{data.update{it.copy(dwell=machine.dwell(mono()))}}
                                }
                            }
                            try {
                                opened.frames.conflate().collect { raw ->
                                    val (stamp,settings)=lock.withLock{generation to data.value.settings}
                                    lastFrame=mono()
                                    val frame=withContext(Dispatchers.Default){rotateFrame(raw,settings.rotation)}
                                    val t=mono()
                                    val boxes=engine.detect(frame).filter{it.classId in vehicleClasses && it.score>=settings.confidence}
                                    val now=mono(); lastFrame=now
                                    lock.withLock {
                                        if(stamp==generation) {
                                            persist(machine.observe(occupied(boxes,settings.regions[settings.pitstop-1],settings.confidence),now,wall()))
                                            data.update{it.copy(frame=frame,boxes=boxes,presence=machine.state,dwell=machine.dwell(now),inferenceMs=now-t,frames=it.frames+1,detail="Monitoring ${vehicleLabel(settings.pitstop)}",error=null)}
                                        }
                                    }
                                }
                                throw CameraFailure("Camera stream ended")
                            } finally { watchdog.cancel() }
                        }
                    } catch(e:Exception) {
                        if(e is CancellationException) throw e
                        attempt++
                        lock.withLock {persist(machine.interrupt());data.update{it.copy(frame=null,boxes=emptyList(),presence=Presence.UNKNOWN,dwell=null,error=e.message,detail=if(attempt<4)"Reconnecting selected camera…" else "Monitoring stopped")}}
                        if(attempt>=4 || (e is CameraFailure && !e.retryable)) break
                    } finally {
                        withContext(NonCancellable) {
                            try { stream?.close() } catch(_:Exception){}
                            try { detector?.close() } catch(_:Exception){}
                        }
                    }
                    delay(1000L*attempt)
                }
            } finally {
                withContext(NonCancellable) { lock.withLock {
                    try {persist(machine.interrupt())} catch(e:Exception){fail(e)}
                    data.update{it.copy(running=false,busy=false,frame=null,boxes=emptyList(),presence=Presence.UNKNOWN,dwell=null,detail="Monitoring stopped")}
                } }
            }
        }
    }
    fun stop() { scope.launch{stopAndJoin()} }
    private suspend fun stopAndJoin() { val active=job;active?.cancelAndJoin();if(job===active)job=null }
    fun exportHistory() {scope.launch {try{val msg=exporter.export(csv(data.value.history));data.update{it.copy(detail=msg)}}catch(e:Exception){if(e is CancellationException) throw e;fail(e)}}}
    suspend fun close() {closed=true;stopAndJoin();lock.withLock{store.close()}}
}
