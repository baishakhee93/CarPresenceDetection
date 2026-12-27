package com.baishakhee.carvision

import java.util.Properties
import java.io.StringReader
import java.io.StringWriter

object SettingsCodec {
    fun encode(s:MonitorSettings):String {
        val p=Properties()
        p.setProperty("pitstop",s.pitstop.toString());p.setProperty("camera",s.cameraId)
        p.setProperty("confidence",s.confidence.toString());p.setProperty("entry",s.entrySeconds.toString())
        p.setProperty("exit",s.exitSeconds.toString());p.setProperty("rotation",s.rotation.toString())
        s.regions.forEachIndexed{i,r->p.setProperty("roi.$i",listOf(r.left,r.top,r.right,r.bottom).joinToString(","))}
        return StringWriter().also{p.store(it,null)}.toString()
    }
    fun decode(text:String?):MonitorSettings {
        val p=Properties()
        if(text!=null)runCatching{p.load(StringReader(text))}
        return MonitorSettings(
            pitstop=p.getProperty("pitstop")?.toIntOrNull()?.coerceIn(1,4)?:1,
            cameraId=p.getProperty("camera",""),
            confidence=p.getProperty("confidence")?.toFloatOrNull()?.takeIf{it.isFinite() && it in .2f.. .9f}?:.45f,
            entrySeconds=p.getProperty("entry")?.toIntOrNull()?.coerceIn(1,10)?:2,
            exitSeconds=p.getProperty("exit")?.toIntOrNull()?.coerceIn(1,10)?:2,
            rotation=p.getProperty("rotation")?.toIntOrNull()?.takeIf{it in listOf(0,90,180,270)}?:0,
            regions=List(4){i->runCatching{val a=p.getProperty("roi.$i").split(",").map{it.toFloat()};Region(a[0],a[1],a[2],a[3])}.getOrDefault(Region())}
        )
    }
}
const val CREATE_VISITS="CREATE TABLE IF NOT EXISTS visits(id TEXT PRIMARY KEY, pitstop INTEGER NOT NULL, start_ms INTEGER NOT NULL, end_ms INTEGER, dwell_ms INTEGER, status TEXT NOT NULL)"
const val CREATE_SETTINGS="CREATE TABLE IF NOT EXISTS settings(id INTEGER PRIMARY KEY CHECK(id=1), value TEXT NOT NULL)"
