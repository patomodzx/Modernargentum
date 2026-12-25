package com.argentum.tuner

import org.junit.Assert.*
import org.junit.Test

class FrameStatsTest {
    private val game="com.example.racer"
    @Test fun excludesOtherPackagesAndOverlays() {
        val raw="""com.example.racer.beta/Activity#2
            |Splash Screen com.example.racer#3
            |com.example.racer/App#27
            |SurfaceView[com.example.racer/Main](BLAST)#36
            |com.argentum.tuner/game
            |com.example.racer/bad'layer""".trimMargin()
        val values=FrameStats.layers(raw, game)
        assertEquals(2,values.size);assertTrue(values[0].startsWith("SurfaceView"))
        assertTrue(FrameStats.layers(raw,"com.example").isEmpty())
    }
    @Test fun ignoresRefreshPeriodPendingAndDuplicatePresents() {
        val times=FrameStats.times("8333333\n0 0 0\n0 9223372036854775807 0\n33 1000000000 45\n55 1000000000 58\n60 1033333333 68", 1040000000)
        assertEquals(listOf(1000000000L,1033333333L),times)
        assertTrue(FrameStats.times("0 1033333333 0",50000000000).isEmpty())
    }
    @Test fun measured30IsNotDisplay120() {
        val window=FrameWindow(); val times=(1..120).map { it*33333333L }
        window.push(times.take(75),times[74]);window.push(times.drop(50),times.last())
        val values=window.samples(0)
        assertEquals(119,values.size); val result=FrameStats.summarize(values,"max",game,1)!!
        assertEquals(30,result.getInt("fps")); assertEquals(30,result.getInt("low"));assertTrue(result.isNull("rare"))
        assertFalse(window.fresh(times.last()+2000000000L))
    }
    @Test fun longFramesStayVisibleInTailMetrics() {
        val times=List(999){10.0}+100.0
        val result=FrameStats.summarize(times,"speed",game,1)!!
        assertEquals(10,result.getInt("rare"));assertEquals(53,result.getInt("low"));assertEquals(1,result.getInt("stutters"))
        assertEquals(100,result.getInt("peak"));assertTrue(result.getJSONArray("series").length()<=72)
    }
}
