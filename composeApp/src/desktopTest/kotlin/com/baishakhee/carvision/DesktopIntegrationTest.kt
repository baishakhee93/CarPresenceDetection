package com.baishakhee.carvision
import kotlin.test.*
import kotlinx.coroutines.runBlocking
import java.io.File
import javax.imageio.ImageIO

class DesktopIntegrationTest {
    @Test fun sqliteRoundTrip() = runBlocking {
        val file=File.createTempFile("pitstop-test",".sqlite");file.delete()
        val store=DesktopStore(file)
        try{
            store.saveSettings(MonitorSettings(pitstop=2))
            assertEquals(2,store.loadSettings().pitstop)
            store.add(Visit("test",2,1000))
            store.finish("test",5000,4000,VisitStatus.COMPLETED)
            assertEquals(2,store.history().single().pitstop)
            assertEquals(4000L,store.history().single().dwellMs)
        }finally{store.close();file.delete()}
    }
}
