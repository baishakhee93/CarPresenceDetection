package com.baishakhee.carvision

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.baishakhee.carvision.resources.Res
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.ExperimentalResourceApi

@OptIn(ExperimentalResourceApi::class)
class MainActivity:ComponentActivity() {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private lateinit var vm:PitstopViewModel
    private var permissionResult:CompletableDeferred<Boolean>?=null
    private var exportResult:CompletableDeferred<android.net.Uri?>?=null
    private val permissionLock=Mutex()
    private val permissionLauncher=registerForActivityResult(ActivityResultContracts.RequestPermission()){permissionResult?.complete(it)}
    private val exportLauncher=registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){exportResult?.complete(it)}
    private suspend fun cameraPermission()=withContext(Dispatchers.Main){
        permissionLock.withLock {
            if(ContextCompat.checkSelfPermission(this@MainActivity,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)return@withLock true
            val wait=CompletableDeferred<Boolean>();permissionResult=wait
            try{permissionLauncher.launch(Manifest.permission.CAMERA);wait.await()}finally{permissionResult=null}
        }
    }
    private suspend fun exportCsv(content:String)=withContext(Dispatchers.Main){
        if(exportResult!=null)return@withContext "Export already in progress"
        val wait=CompletableDeferred<android.net.Uri?>();exportResult=wait
        try{
            exportLauncher.launch("dwell_history.csv")
            val uri=wait.await()?:return@withContext "Export cancelled"
            withContext(Dispatchers.IO){contentResolver.openOutputStream(uri)?.use{it.write(content.encodeToByteArray())}?:error("Cannot write CSV")}
            "History exported"
        }finally{exportResult=null}
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window,false)
        window.statusBarColor=android.graphics.Color.TRANSPARENT
        window.navigationBarColor=android.graphics.Color.WHITE
        WindowCompat.getInsetsController(window,window.decorView).apply{
            isAppearanceLightStatusBars=false
            isAppearanceLightNavigationBars=true
        }
        vm=PitstopViewModel(AndroidCameraGateway(this,::cameraPermission),{AndroidDetector{Res.readBytes("files/detect.tflite")}},AndroidRepository(this),CsvExporter(::exportCsv),scope)
        setContent{Dashboard(vm)}
    }
    override fun onStop(){super.onStop();if(::vm.isInitialized)vm.stop()}
    override fun onDestroy(){if(::vm.isInitialized)scope.launch{try{vm.close()}finally{scope.cancel()}}else scope.cancel();super.onDestroy()}
}
