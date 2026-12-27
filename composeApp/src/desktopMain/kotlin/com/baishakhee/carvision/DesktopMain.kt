package com.baishakhee.carvision

import androidx.compose.runtime.*
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.window.WindowPlacement
import com.baishakhee.carvision.resources.Res
import kotlinx.coroutines.*
import java.io.File

@OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
fun main()=application {
    val scope=rememberCoroutineScope()
    val vm=remember {
        PitstopViewModel(DesktopCameraGateway(),{DesktopDetector{Res.readBytes("files/detect.tflite")}},
            DesktopStore(File(System.getenv("LOCALAPPDATA")?:System.getProperty("user.home"),"CarPresenceKMP/pitstop.sqlite")),
            DesktopExporter(),scope)
    }
    var closing by remember{mutableStateOf(false)}
    Window(state=rememberWindowState(placement=WindowPlacement.Maximized),onCloseRequest={if(!closing){closing=true;scope.launch{vm.close();exitApplication()}}}, title="Car Presence Detection · KMP") {Dashboard(vm)}
}
