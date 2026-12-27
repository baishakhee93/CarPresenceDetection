package com.baishakhee.carvision
import kotlin.test.*

class PresenceMachineTest {
    @Test fun vehicleLabelsAndCsvKeepOriginalSlotId() {
        assertEquals(listOf("Vehicle 1","Vehicle 2","Vehicle 3","Vehicle 4"),(1..4).map(::vehicleLabel))
        val oldRecord=Visit("old-session",2,1000L,5000L,4000L,VisitStatus.COMPLETED)
        assertEquals(2,oldRecord.pitstop)
        val rows=csv(listOf(oldRecord)).trim().lines()
        assertTrue(rows.first().startsWith("Vehicle,"))
        assertEquals("Vehicle 2,1000,5000,4.0",rows[1])
    }

    @Test fun pitstop2OnlyAndDwell() {
        val m=PresenceMachine(2,id={"session-2"})
        assertTrue(m.observe(true,0,10000).isEmpty())
        assertTrue(m.observe(true,1000,11000).isEmpty())
        val started=m.observe(true,2000,12000).single() as VisitEvent.Started
        assertEquals(2,started.visit.pitstop)
        assertEquals(Presence.ACTIVE,m.state)
        m.observe(true,4000,14000)
        m.observe(false,5000,15000)
        assertEquals(3000L,m.dwell(6000))
        assertTrue(m.observe(false,6000,16000).isEmpty())
        val end=m.observe(false,7000,17000).single() as VisitEvent.Finished
        assertEquals(VisitStatus.COMPLETED,end.status)
        assertEquals(15000L,end.end)
        assertEquals(3000L,end.dwellMs)
        assertEquals(Presence.IDLE,m.state)
    }
    @Test fun switchingIsNotDeparture() {
        val m=PresenceMachine(1,id={"old"})
        m.observe(true,0,0);m.observe(true,1000,1000);m.observe(true,2000,2000)
        val end=m.interrupt().single() as VisitEvent.Finished
        assertEquals(VisitStatus.INTERRUPTED,end.status);assertNull(end.end)
        assertNull(end.dwellMs);assertEquals(Presence.UNKNOWN,m.state)
        val next=PresenceMachine(4,id={"new"})
        assertTrue(next.observe(true,3000,3000).isEmpty())
        assertEquals(4,(next.observe(true,5000,5000).single() as VisitEvent.Started).visit.pitstop)
    }
    @Test fun shortMissAndFrameGap() {
        val m=PresenceMachine(3,id={"test"})
        m.observe(true,0,0);m.observe(true,2000,2000);m.observe(false,3000,3000)
        assertTrue(m.observe(true,4000,4000).isEmpty())
        assertEquals(Presence.ACTIVE,m.state)
        assertEquals(VisitStatus.INTERRUPTED,(m.observe(true,8000,8000).single() as VisitEvent.Finished).status)
        assertEquals(Presence.UNKNOWN,m.state)
    }
    @Test fun roiAndRgb() {
        val frame=Frame(2,1,byteArrayOf(1,2,3,4,5,6,7,8))
        assertContentEquals(byteArrayOf(1,2,3,5,6,7),packRgb(frame,2,1))
        assertEquals(2,rotateFrame(frame,90).height)
        val b=VehicleBox(.2f,.2f,.5f,.6f,.9f,2)
        assertTrue(occupied(listOf(b),Region(),.45f))
        assertFalse(occupied(listOf(b),Region(.6f,0f,1f,1f),.45f))
        assertFalse(occupied(listOf(b.copy(classId=0)),Region(),.45f))
    }
}
