package com.baishakhee.carvision

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.use
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DashboardRenderTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test fun responsiveStandbyRenders() {
        val state=UiState(initialized=true,cameras=listOf(CameraDevice("test","Test camera","Preview")),
            settings=MonitorSettings(pitstop=2,cameraId="test"),detail="Ready")
        for ((w,h) in listOf(320 to 720,390 to 844,800 to 1200,1440 to 1000)) {
            ImageComposeScene(w,h,Density(1f),content={DashboardContent(state,DashboardActions())}).use { scene ->
                scene.render().close()
                val img=scene.render(16_000_000L)
                try {
                    assertEquals(w,img.width)
                    assertEquals(h,img.height)
                    assertTrue(img.encodeToData(EncodedImageFormat.PNG)!!.bytes.isNotEmpty())
                } finally { img.close() }
            }
        }
    }
}
