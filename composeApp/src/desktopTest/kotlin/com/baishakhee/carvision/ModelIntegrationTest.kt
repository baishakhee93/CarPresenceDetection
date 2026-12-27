package com.baishakhee.carvision
import kotlin.test.*
import kotlinx.coroutines.runBlocking
import com.baishakhee.carvision.resources.Res
import javax.imageio.ImageIO
import org.jetbrains.compose.resources.ExperimentalResourceApi

class ModelIntegrationTest {
    @OptIn(ExperimentalResourceApi::class)
    @Test fun realModelCarVersusBlank() = runBlocking {
        if(!System.getProperty("os.arch").lowercase().let{it=="amd64"||it=="x86_64"}) return@runBlocking
        if(!System.getProperty("os.name").lowercase().let{it.contains("windows")||it.contains("linux")})return@runBlocking
        val d=DesktopDetector{Res.readBytes("files/detect.tflite")}
        try{
            d.start()
            val im=ImageIO.read(javaClass.getResourceAsStream("/reference_camera.png"))
            val rgba=ByteArray(im.width*im.height*4)
            for(y in 0 until im.height)for(x in 0 until im.width){
                val p=im.getRGB(x,y);val i=(y*im.width+x)*4
                rgba[i]=(p shr 16).toByte();rgba[i+1]=(p shr 8).toByte();rgba[i+2]=p.toByte();rgba[i+3]=(-1).toByte()
            }
            assertTrue(occupied(d.detect(Frame(im.width,im.height,rgba)),Region(),.45f))
            assertFalse(occupied(d.detect(Frame(300,300,ByteArray(300*300*4))),Region(),.45f))
        }finally{d.close()}
    }
}
