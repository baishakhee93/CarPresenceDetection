package com.baishakhee.carvision

import kotlinx.coroutines.flow.Flow

data class CameraDevice(val id: String, val name: String, val transport: String)
data class Frame(val width: Int, val height: Int, val rgba: ByteArray, val rotation: Int = 0) {
    init { require(width > 0 && height > 0 && rgba.size.toLong() == width.toLong()*height*4) }
}
data class VehicleBox(val left: Float, val top: Float, val right: Float, val bottom: Float, val score: Float, val classId: Int)
data class Region(val left: Float = 0f, val top: Float = 0f, val right: Float = 1f, val bottom: Float = 1f) {
    init { require(left >= 0 && top >= 0 && right <= 1 && bottom <= 1 && left < right && top < bottom) }
    fun contains(box: VehicleBox) = (box.left + box.right)/2 in left..right && box.bottom in top..bottom
}
fun vehicleLabel(index: Int): String = "Vehicle $index"

data class MonitorSettings(val pitstop: Int = 1, val cameraId: String = "", val confidence: Float = .45f, val entrySeconds: Int = 2, val exitSeconds: Int = 2, val rotation: Int = 0, val regions: List<Region> = List(4){Region()})
enum class VisitStatus { ACTIVE, COMPLETED, INTERRUPTED }
data class Visit(val id: String, val pitstop: Int, val start: Long, val end: Long? = null, val dwellMs: Long? = null, val status: VisitStatus = VisitStatus.ACTIVE)
enum class Presence { UNKNOWN, IDLE, ACTIVE }
interface CameraStream { val frames: Flow<Frame>; suspend fun close() }
interface CameraGateway { suspend fun discover(): List<CameraDevice>; suspend fun open(device: CameraDevice): CameraStream }
interface Detector { suspend fun start(); suspend fun detect(frame: Frame): List<VehicleBox>; suspend fun close() }
interface LocalStore {
    suspend fun loadSettings(): MonitorSettings
    suspend fun saveSettings(settings: MonitorSettings)
    suspend fun add(visit: Visit)
    suspend fun finish(id: String, end: Long?, dwell: Long?, status: VisitStatus)
    suspend fun recover()
    suspend fun history(): List<Visit>
    suspend fun close()
}
fun interface CsvExporter { suspend fun export(content: String): String }
class CameraFailure(message: String, val retryable: Boolean = true, cause: Throwable? = null): Exception(message, cause)

val vehicleClasses = setOf(2, 3, 5, 7)
fun occupied(boxes: List<VehicleBox>, region: Region, threshold: Float) =
    boxes.any { it.classId in vehicleClasses && it.score >= threshold && region.contains(it) }

sealed interface VisitEvent {
    data class Started(val visit: Visit): VisitEvent
    data class Finished(val id: String, val end: Long?, val dwellMs: Long?, val status: VisitStatus): VisitEvent
}

/** Only successful contiguous observations confirm presence/absence. Switching is an interruption, never a fabricated departure. */
class PresenceMachine(
    private val pitstop: Int, private val entryMs: Long=2000, private val exitMs: Long=2000,
    private val maxGapMs: Long=2500, private val id: () -> String
) {
    var state = Presence.UNKNOWN
        private set
    private var last: Long? = null
    private var pending: Long? = null
    private var pendingPresent = false
    private var startMono: Long? = null
    private var exitWall: Long? = null
    private var visit: Visit? = null
    fun dwell(now: Long): Long? = startMono?.let { ((if(state==Presence.ACTIVE && !pendingPresent) pending ?: now else now)-it).coerceAtLeast(0) }
    fun interrupt(): List<VisitEvent> {
        val events = visit?.let { listOf(VisitEvent.Finished(it.id,null,null,VisitStatus.INTERRUPTED)) }.orEmpty()
        visit=null; startMono=null; pending=null; last=null; exitWall=null; state=Presence.UNKNOWN
        return events
    }
    fun observe(present: Boolean, mono: Long, wall: Long): List<VisitEvent> {
        val events = mutableListOf<VisitEvent>()
        if (last?.let { mono<it || mono-it>maxGapMs } == true) events += interrupt()
        last=mono
        if (state==Presence.ACTIVE) {
            if (present) { pending=null; pendingPresent=true; exitWall=null }
            else {
                if(pending==null || pendingPresent) { pending=mono; pendingPresent=false; exitWall=wall }
                if(mono-pending!!>=exitMs) {
                    visit?.let { events += VisitEvent.Finished(it.id,exitWall, (pending!!-startMono!!).coerceAtLeast(0),VisitStatus.COMPLETED) }
                    visit=null; startMono=null; exitWall=null; pending=null; state=Presence.IDLE
                }
            }
        } else {
            if(pending==null || pendingPresent!=present) { pending=mono; pendingPresent=present }
            if(present && mono-pending!!>=entryMs) {
                startMono=mono
                val v=Visit(id(),pitstop,wall); visit=v; state=Presence.ACTIVE; pending=null
                events += VisitEvent.Started(v)
            } else if(!present && mono-pending!!>=exitMs) { state=Presence.IDLE }
        }
        return events
    }
}

fun packRgb(frame: Frame, width: Int=300, height: Int=300): ByteArray {
    require(width>0 && height>0)
    val data=ByteArray(width*height*3)
    val r=((frame.rotation%360)+360)%360; require(r in setOf(0,90,180,270))
    val rw=if(r==90||r==270) frame.height else frame.width
    val rh=if(r==90||r==270) frame.width else frame.height
    var j=0
    for(y in 0 until height) for(x in 0 until width) {
        val rx=x*rw/width; val ry=y*rh/height
        val (sx,sy)=when(r){90->ry to frame.height-1-rx;180->frame.width-1-rx to frame.height-1-ry;270->frame.width-1-ry to rx;else->rx to ry}
        val i=(sy*frame.width+sx)*4
        data[j++]=frame.rgba[i];data[j++]=frame.rgba[i+1];data[j++]=frame.rgba[i+2]
    }
    return data
}
fun rotateFrame(frame: Frame, extra: Int=0): Frame {
    val r=((frame.rotation+extra)%360+360)%360
    require(r in setOf(0,90,180,270))
    if(r==0) return frame.copy(rotation=0)
    val w=if(r==90||r==270) frame.height else frame.width
    val h=if(r==90||r==270) frame.width else frame.height
    val out=ByteArray(w*h*4)
    for(y in 0 until h) for(x in 0 until w) {
        val (sx,sy)=when(r){90->y to frame.height-1-x;180->frame.width-1-x to frame.height-1-y;else->frame.width-1-y to x}
        val i=(sy*frame.width+sx)*4; val j=(y*w+x)*4
        frame.rgba.copyInto(out,j,i,i+4)
    }
    return Frame(w,h,out)
}
fun decodeBoxes(boxes: FloatArray, classes: FloatArray, scores: FloatArray, count: Float): List<VehicleBox> {
    if(!count.isFinite()) return emptyList()
    return (0 until count.toInt().coerceIn(0,minOf(boxes.size/4,classes.size,scores.size))).mapNotNull { i ->
        val y0=boxes[i*4];val x0=boxes[i*4+1];val y1=boxes[i*4+2];val x1=boxes[i*4+3]
        if(listOf(y0,x0,y1,x1,classes[i],scores[i]).any{!it.isFinite()} || y1<=y0 || x1<=x0) null
        else VehicleBox(x0.coerceIn(0f,1f),y0.coerceIn(0f,1f),x1.coerceIn(0f,1f),y1.coerceIn(0f,1f),scores[i],classes[i].toInt())
    }
}
fun csv(history:List<Visit>) = buildString {
    appendLine("Vehicle,Start time (UTC epoch ms),End time (UTC epoch ms),Dwell seconds")
    history.filter{it.status==VisitStatus.COMPLETED}.forEach{appendLine("${vehicleLabel(it.pitstop)},${it.start},${it.end},${it.dwellMs?.div(1000.0)}")}
}
