package com.baishakhee.carvision

import android.Manifest
import android.app.PendingIntent
import android.content.*
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.hardware.usb.*
import android.os.Build
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.sun.jna.Native
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.guava.await
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import org.tensorflow.lite.Interpreter

actual fun Frame.asBitmap():ImageBitmap {
    val pixels=IntArray(width*height)
    for(i in pixels.indices){
        val j=i*4; pixels[i]=0xff000000.toInt() or ((rgba[j].toInt() and 255) shl 16) or ((rgba[j+1].toInt() and 255) shl 8) or (rgba[j+2].toInt() and 255)
    }
    return Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888).asImageBitmap()
}
@OptIn(ExperimentalCamera2Interop::class)
class AndroidCameraGateway(private val activity:ComponentActivity,private val permission:suspend()->Boolean):CameraGateway {
    private val usb=activity.getSystemService(Context.USB_SERVICE) as? UsbManager
    private val provider get()=ProcessCameraProvider.getInstance(activity)
    private fun uvc(d:UsbDevice)=d.deviceClass==UsbConstants.USB_CLASS_VIDEO || (0 until d.interfaceCount).any{d.getInterface(it).interfaceClass==UsbConstants.USB_CLASS_VIDEO}
    override suspend fun discover():List<CameraDevice> = withContext(Dispatchers.Main) {
        val system=try{
            provider.await().availableCameraInfos.map{
                val info=Camera2CameraInfo.from(it);val id=info.cameraId
                val facing=info.getCameraCharacteristic(android.hardware.camera2.CameraCharacteristics.LENS_FACING)
                val title=when(facing){0->"Front camera";1->"Back camera";2->"External system camera";else->"Device camera"}
                CameraDevice("camera2:$id","$title ($id)","CameraX")
            }
        }catch(e:Exception){if(e is CancellationException)throw e;emptyList()}
        val external=usb?.deviceList?.values?.filter(::uvc)?.map{d->
            val title=if(d.vendorId==0x046d && d.productId==0x081a)"Logitech C270 HD Camera" else d.productName?: "USB camera ${d.vendorId.toString(16)}:${d.productId.toString(16)}"
            CameraDevice("usb:${d.deviceName}",title,"USB/UVC")
        }.orEmpty()
        system+external
    }
    override suspend fun open(device:CameraDevice):CameraStream {
        if(!permission())throw CameraFailure("Camera permission denied",false)
        return if(device.id.startsWith("usb:")) openUsb(device) else openSystem(device)
    }
    private suspend fun openSystem(device:CameraDevice):CameraStream=withContext(Dispatchers.Main) {
        val p=provider.await()
        val id=device.id.removePrefix("camera2:")
        val selector=CameraSelector.Builder().addCameraFilter{infos->infos.filter{Camera2CameraInfo.from(it).cameraId==id}}.build()
        val channel=Channel<Frame>(Channel.CONFLATED)
        val executor=Executors.newSingleThreadExecutor()
        val analysis=ImageAnalysis.Builder().setTargetResolution(Size(640,480))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).build()
        var last=0L
        analysis.setAnalyzer(executor){image->
            try{
                val now=android.os.SystemClock.elapsedRealtime()
                if(now-last>=200){
                    last=now
                    val w=image.width;val h=image.height;val p0=image.planes[0]
                    require(w in 1..4096 && h in 1..2160 && p0.pixelStride==4)
                    val buf=p0.buffer.duplicate();val base=buf.position()
                    val data=ByteArray(w*h*4)
                    for(y in 0 until h){buf.position(base+y*p0.rowStride);buf.get(data,y*w*4,w*4)}
                    channel.trySend(Frame(w,h,data,image.imageInfo.rotationDegrees))
                }
            }catch(e:Exception){channel.close(e)}finally{image.close()}
        }
        try{p.bindToLifecycle(activity,selector,analysis)}catch(e:Exception){analysis.clearAnalyzer();executor.shutdown();channel.close();throw e}
        object:CameraStream {
            override val frames=channel.receiveAsFlow()
            override suspend fun close()=withContext(Dispatchers.Main){analysis.clearAnalyzer();p.unbind(analysis);channel.close();executor.shutdown()}
        }
    }
    private suspend fun openUsb(device:CameraDevice):CameraStream {
        val manager=usb?:throw CameraFailure("Android USB Host unavailable",false)
        val d=manager.deviceList.values.firstOrNull{it.deviceName==device.id.removePrefix("usb:") && uvc(it)}?:throw CameraFailure("Selected USB camera disconnected; refresh camera list")
        if(!manager.hasPermission(d) && !requestUsb(manager,d)) throw CameraFailure("USB permission denied",false)
        val conn=manager.openDevice(d)?:throw CameraFailure("Could not open selected USB camera")
        val api=try {System.loadLibrary("flutter_ffi_uvc");Native.load("flutter_ffi_uvc",UvcApi::class.java)}
            catch(t:Throwable){conn.close();throw CameraFailure("UVC native runtime unavailable: ${t.message}",false,t)}
        return NativeCameraStream.open(api,conn.fileDescriptor){conn.close()}
    }
    private suspend fun requestUsb(manager:UsbManager,device:UsbDevice):Boolean=withContext(Dispatchers.Main){
        val action="${activity.packageName}.USB_PERMISSION.${device.deviceId}"
        val answer=CompletableDeferred<Boolean>()
        val receiver=object:BroadcastReceiver(){
            override fun onReceive(context:Context?,intent:Intent?) {
                if(intent?.action==action){
                    val granted= intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false)
                    answer.complete(granted && manager.hasPermission(device))
                }
            }
        }
        ContextCompat.registerReceiver(activity,receiver,IntentFilter(action),ContextCompat.RECEIVER_NOT_EXPORTED)
        try{
            val pending=PendingIntent.getBroadcast(activity,device.deviceId,Intent(action).setPackage(activity.packageName),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            manager.requestPermission(device,pending)
            withTimeoutOrNull(30000){answer.await()}?:false
        }finally{runCatching{activity.unregisterReceiver(receiver)}}
    }
}
class AndroidDetector(private val modelBytes:suspend()->ByteArray):Detector {
    private var interpreter:Interpreter?=null
    private var modelBuffer:ByteBuffer?=null
    override suspend fun start()=withContext(Dispatchers.IO){
        val b=modelBytes();val buffer=ByteBuffer.allocateDirect(b.size).order(ByteOrder.nativeOrder()).apply{put(b);rewind()}
        modelBuffer=buffer
        val i=try{Interpreter(buffer,Interpreter.Options().setNumThreads(2))}catch(e:LinkageError){throw CameraFailure("LiteRT runtime unavailable: ${e.message}",false,e)}
        interpreter=i
        check(i.getInputTensor(0).shape().contentEquals(intArrayOf(1,300,300,3)) && i.outputTensorCount==4){"Unexpected bundled SSD model"}
    }
    override suspend fun detect(frame:Frame):List<VehicleBox> = withContext(Dispatchers.Default){
        val i=interpreter?:error("Model not loaded")
        val rgb=packRgb(frame)
        val input=ByteBuffer.allocateDirect(rgb.size).order(ByteOrder.nativeOrder()).apply{put(rgb);rewind()}
        val n=i.getOutputTensor(0).shape()[1]
        val boxes=Array(1){Array(n){FloatArray(4)}};val classes=Array(1){FloatArray(n)};val scores=Array(1){FloatArray(n)};val count=FloatArray(1)
        i.runForMultipleInputsOutputs(arrayOf(input), mutableMapOf<Int,Any>(0 to boxes,1 to classes,2 to scores,3 to count))
        decodeBoxes(boxes[0].flatMap{it.asIterable()}.toFloatArray(),classes[0],scores[0],count[0])
    }
    override suspend fun close(){withContext(Dispatchers.IO){interpreter?.close();interpreter=null;modelBuffer=null}}
}

private class AndroidSqlite(context:Context):SQLiteOpenHelper(context.applicationContext,"pitstop_kmp.sqlite",null,1) {
    override fun onCreate(db:SQLiteDatabase){db.execSQL(CREATE_VISITS);db.execSQL(CREATE_SETTINGS)}
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int){error("Unsupported schema upgrade")}
    suspend fun loadSettings()=withContext(Dispatchers.IO){readableDatabase.rawQuery("SELECT value FROM settings WHERE id=1",null).use{SettingsCodec.decode(if(it.moveToFirst())it.getString(0) else null)}}
    suspend fun saveSettings(settings:MonitorSettings){withContext(Dispatchers.IO){writableDatabase.insertWithOnConflict("settings",null,ContentValues().apply{put("id",1);put("value",SettingsCodec.encode(settings))},SQLiteDatabase.CONFLICT_REPLACE)}}
    suspend fun add(visit:Visit){withContext(Dispatchers.IO){writableDatabase.insertOrThrow("visits",null,ContentValues().apply{put("id",visit.id);put("pitstop",visit.pitstop);put("start_ms",visit.start);put("status",visit.status.name)})}}
    suspend fun finish(id:String,end:Long?,dwell:Long?,status:VisitStatus){withContext(Dispatchers.IO){writableDatabase.update("visits",ContentValues().apply{if(end==null)putNull("end_ms")else put("end_ms",end);if(dwell==null)putNull("dwell_ms")else put("dwell_ms",dwell);put("status",status.name)},"id=? AND status='ACTIVE'",arrayOf(id))}}
    suspend fun recover(){withContext(Dispatchers.IO){writableDatabase.execSQL("UPDATE visits SET status='INTERRUPTED' WHERE status='ACTIVE'")}}
    suspend fun history():List<Visit> = withContext(Dispatchers.IO){readableDatabase.rawQuery("SELECT id,pitstop,start_ms,end_ms,dwell_ms,status FROM visits ORDER BY start_ms DESC",null).use{c->buildList{while(c.moveToNext())add(Visit(c.getString(0),c.getInt(1),c.getLong(2),if(c.isNull(3))null else c.getLong(3),if(c.isNull(4))null else c.getLong(4),VisitStatus.valueOf(c.getString(5))))}}}
}
class AndroidRepository(context:Context):LocalStore {
    private val db=AndroidSqlite(context)
    override suspend fun loadSettings()=db.loadSettings()
    override suspend fun saveSettings(settings:MonitorSettings)=db.saveSettings(settings)
    override suspend fun add(visit:Visit)=db.add(visit)
    override suspend fun finish(id:String,end:Long?,dwell:Long?,status:VisitStatus)=db.finish(id,end,dwell,status)
    override suspend fun recover()=db.recover()
    override suspend fun history()=db.history()
    override suspend fun close(){withContext(Dispatchers.IO){db.close()}}
}
