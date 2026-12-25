package com.argentum.tuner

import org.junit.Assert.*
import org.junit.Test

class DriverChoiceTest {
    @Test fun preservesOtherAppsAndCanUndoOneSelection() {
        val pkg="com.test.game"
        val first=DriverChoice.pair("com.test.other","native",pkg,"angle")
        assertEquals("com.test.other,com.test.game" to "native,angle",first)
        assertEquals("com.test.other" to "native",DriverChoice.pair(first.first,first.second,pkg,null))
        assertEquals("com.test.other,com.test.game" to "native,native",DriverChoice.pair(first.first,first.second,pkg,"native"))
    }
    @Test fun neverRepairsUnknownOrMismatchedDriverListsByGuessing() {
        assertTrue(runCatching { DriverChoice.pair("com.test.a,com.test.b","native","com.test.c","angle") }.isFailure)
        assertTrue(runCatching { DriverChoice.pair("com.test.a","other","com.test.c","native") }.isFailure)
        assertTrue(runCatching { DriverChoice.pair("","",LabProfiles.GENERAL,"angle") }.isFailure)
    }
}
