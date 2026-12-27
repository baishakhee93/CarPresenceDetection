package com.baishakhee.carvision

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import java.io.File
import java.sql.DriverManager
import java.sql.Connection
import javax.swing.JFileChooser

actual fun Frame.asBitmap():ImageBitmap = Image.makeRaster(
    ImageInfo(width,height,ColorType.RGBA_8888,ColorAlphaType.OPAQUE),rgba,width*4
).toComposeImageBitmap()

internal object NativeFiles {
    val windows=System.getProperty("os.name").lowercase().contains("windows")
    private val platform=if(windows) "windows-x64" else "linux-x64"
    fun find(name:String):File {
        val roots=listOfNotNull(System.getProperty("carvision.native.dir"),System.getProperty("compose.application.resources.dir"),File("native/runtime").absolutePath,File("../native/runtime").absolutePath)
        return roots.flatMap{listOf(File(it,name),File(File(it,platform),name))}
            .firstOrNull{it.isFile} ?: throw CameraFailure("Native file $name not found. On Windows run build-windows-native.ps1 from project root.",false)
    }
}
private fun <T:Library> loadNative(file:File,type:Class<T>):T = try { Native.load(file.absolutePath,type) } catch(e:LinkageError){throw CameraFailure("Native library could not load: ${e.message}",false,e)}
class DesktopCameraGateway:CameraGateway {
    private val api by lazy { loadNative(NativeFiles.find("carvision_camera.dll"),WindowsCameraApi::class.java) }
    override suspend fun discover()=withContext(Dispatchers.IO){
        if(!NativeFiles.windows) throw CameraFailure("Live desktop capture is implemented for Windows x64.",false)
        val buffer=ByteArray(65536); val n=api.kmp_list_cameras(buffer,buffer.size)
        check(n>=0){"Windows camera enumeration failed"}
        buffer.decodeToString(0,n).lineSequence().filter{it.isNotBlank()}.mapNotNull {
            val f=it.split('\t',limit=4)
            if(f.size!=4)null else CameraDevice("mf:${f[0]}",f[3].ifBlank{"Windows camera ${f[0]}"},"Windows / Media Foundation")
        }.toList()
    }
    override suspend fun open(device:CameraDevice):CameraStream =
        NativeCameraStream.open(api,device.id.removePrefix("mf:").toInt())
}
interface TfLiteC:Library {
    fun TfLiteModelCreate(data:Pointer,size:Long):Pointer?
    fun TfLiteModelDelete(model:Pointer)
    fun TfLiteInterpreterOptionsCreate():Pointer?
    fun TfLiteInterpreterOptionsSetNumThreads(options:Pointer,threads:Int)
    fun TfLiteInterpreterOptionsDelete(options:Pointer)
    fun TfLiteInterpreterCreate(model:Pointer,options:Pointer):Pointer?
    fun TfLiteInterpreterDelete(interpreter:Pointer)
    fun TfLiteInterpreterAllocateTensors(interpreter:Pointer):Int
    fun TfLiteInterpreterGetInputTensor(interpreter:Pointer,index:Int):Pointer?
    fun TfLiteInterpreterGetOutputTensor(interpreter:Pointer,index:Int):Pointer?
    fun TfLiteInterpreterGetOutputTensorCount(interpreter:Pointer):Int
    fun TfLiteTensorByteSize(tensor:Pointer):Long
    fun TfLiteTensorType(tensor:Pointer):Int
    fun TfLiteTensorNumDims(tensor:Pointer):Int
    fun TfLiteTensorDim(tensor:Pointer,index:Int):Int
    fun TfLiteTensorCopyFromBuffer(tensor:Pointer,bytes:Pointer,size:Long):Int
    fun TfLiteTensorCopyToBuffer(tensor:Pointer,bytes:Pointer,size:Long):Int
    fun TfLiteInterpreterInvoke(interpreter:Pointer):Int
}
class DesktopDetector(private val loadModel:suspend ()->ByteArray):Detector {
    private val api by lazy {loadNative(NativeFiles.find(if(NativeFiles.windows)"libtensorflowlite_c-win.dll" else "libtensorflowlite_c-linux.so"),TfLiteC::class.java)}
    private var backing:Memory?=null
    private var model:Pointer?=null
    private var interpreter:Pointer?=null
    override suspend fun start()=withContext(Dispatchers.IO){
        val bytes=loadModel();val memory=Memory(bytes.size.toLong());backing=memory;memory.write(0,bytes,0,bytes.size)
        model=api.TfLiteModelCreate(memory,bytes.size.toLong())?:error("Invalid bundled vehicle model")
        val opts=api.TfLiteInterpreterOptionsCreate()?:error("Cannot allocate detector options")
        try{
            api.TfLiteInterpreterOptionsSetNumThreads(opts,2)
            interpreter=api.TfLiteInterpreterCreate(model!!,opts)?:error("Cannot create detector")
            check(api.TfLiteInterpreterAllocateTensors(interpreter!!)==0){"Cannot allocate model tensors"}
            val input=api.TfLiteInterpreterGetInputTensor(interpreter!!,0)!!
            check(api.TfLiteTensorType(input)==3 && api.TfLiteTensorByteSize(input)==270000L && api.TfLiteInterpreterGetOutputTensorCount(interpreter!!)==4){"Unexpected model tensor contract"}
        }finally{api.TfLiteInterpreterOptionsDelete(opts)}
    }
    override suspend fun detect(frame:Frame)=withContext(Dispatchers.Default){
        val i=interpreter?:error("Detector not loaded")
        val bytes=packRgb(frame);Memory(bytes.size.toLong()).use{mem->
            mem.write(0,bytes,0,bytes.size)
            check(api.TfLiteTensorCopyFromBuffer(api.TfLiteInterpreterGetInputTensor(i,0)!!,mem,bytes.size.toLong())==0)
        }
        check(api.TfLiteInterpreterInvoke(i)==0){"Vehicle model inference failed"}
        fun read(index:Int):FloatArray {
            val t=api.TfLiteInterpreterGetOutputTensor(i,index)!!
            check(api.TfLiteTensorType(t)==1)
            val len=api.TfLiteTensorByteSize(t)
            return Memory(len).use{m->check(api.TfLiteTensorCopyToBuffer(t,m,len)==0);m.getFloatArray(0,(len/4).toInt())}
        }
        decodeBoxes(read(0),read(1),read(2),read(3).first())
    }
    override suspend fun close()=withContext(Dispatchers.IO){
        interpreter?.let{api.TfLiteInterpreterDelete(it)};interpreter=null
        model?.let{api.TfLiteModelDelete(it)};model=null
        backing?.close();backing=null
    }
}
class DesktopStore(private val file:File):LocalStore {
    private var connection:Connection?=null
    private fun db():Connection=connection?:run {
        file.parentFile?.mkdirs();Class.forName("org.sqlite.JDBC")
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").also{c->
            c.createStatement().use{it.execute(CREATE_VISITS);it.execute(CREATE_SETTINGS)};connection=c
        }
    }
    override suspend fun loadSettings()=withContext(Dispatchers.IO){db().createStatement().use{st->st.executeQuery("SELECT value FROM settings WHERE id=1").use{SettingsCodec.decode(if(it.next())it.getString(1) else null)}}}
    override suspend fun saveSettings(settings:MonitorSettings){withContext(Dispatchers.IO){db().prepareStatement("INSERT OR REPLACE INTO settings(id,value) VALUES(1,?)").use{it.setString(1,SettingsCodec.encode(settings));it.executeUpdate()}}}
    override suspend fun add(visit:Visit){withContext(Dispatchers.IO){db().prepareStatement("INSERT INTO visits(id,pitstop,start_ms,status) VALUES(?,?,?,?)").use{it.setString(1,visit.id);it.setInt(2,visit.pitstop);it.setLong(3,visit.start);it.setString(4,visit.status.name);it.executeUpdate()}}}
    override suspend fun finish(id:String,end:Long?,dwell:Long?,status:VisitStatus){withContext(Dispatchers.IO){db().prepareStatement("UPDATE visits SET end_ms=?,dwell_ms=?,status=? WHERE id=? AND status='ACTIVE'").use{it.setObject(1,end);it.setObject(2,dwell);it.setString(3,status.name);it.setString(4,id);it.executeUpdate()}}}
    override suspend fun recover(){withContext(Dispatchers.IO){db().createStatement().use{it.executeUpdate("UPDATE visits SET status='INTERRUPTED' WHERE status='ACTIVE'")}}}
    override suspend fun history():List<Visit> = withContext(Dispatchers.IO){db().createStatement().use{st->st.executeQuery("SELECT id,pitstop,start_ms,end_ms,dwell_ms,status FROM visits ORDER BY start_ms DESC").use{r->buildList{while(r.next()){add(Visit(r.getString(1),r.getInt(2),r.getLong(3),(r.getObject(4) as? Number)?.toLong(),(r.getObject(5) as? Number)?.toLong(),VisitStatus.valueOf(r.getString(6))))}}}}}
    override suspend fun close(){withContext(Dispatchers.IO){connection?.close();connection=null}}
}
class DesktopExporter:CsvExporter {override suspend fun export(content:String):String=withContext(Dispatchers.Main){
    val chooser=JFileChooser().apply{selectedFile=File("dwell_history.csv")}
    if(chooser.showSaveDialog(null)!=JFileChooser.APPROVE_OPTION)"Export cancelled" else withContext(Dispatchers.IO){chooser.selectedFile.writeText(content);"Saved ${chooser.selectedFile.absolutePath}"}
}}
