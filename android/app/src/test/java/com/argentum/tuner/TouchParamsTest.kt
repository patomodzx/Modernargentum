package com.argentum.tuner

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class TouchParamsTest {
    private fun profile() = JSONObject("""{"enabled":true,"mx":1.3,"my":2.4,"linked":false,"lift":30,
        "zone":"Derecha","focus":true,"width":"Medio","anchor":"Manual","fx":0.6,"fy":0.4,
        "spread":50,"corner":20,"gesture":"Snap Flick","curve":"Precisión","adaptive":true,"filter":"Equilibrado"}""")
    private fun encoded(p: JSONObject, hz: Int = 120, landscape: Boolean = true, enabled: Boolean = true) =
        TouchParams.encode(p, DisplayState(1,landscape,hz),enabled,null,null).trim().lines()
            .associate { it.substringBefore('=') to it.substringAfter('=').toDouble() }
    @Test fun webProfileIsAlsoAcceptedOnAndroid() {
        val profile = JSONObject(java.io.File("src/main/assets/lab/default.json").readText())
        assertSame(profile, LabProfiles.checked(profile))
        assertEquals(1.65, encoded(profile)["mx"])
        assertEquals(2.1, encoded(profile)["my"])
        val duplicate = JSONObject(profile.toString())
        duplicate.getJSONArray("keys").put(duplicate.getJSONArray("keys").getJSONObject(0))
        assertTrue(runCatching { LabProfiles.checked(duplicate) }.isFailure)
        assertTrue(runCatching { LabProfiles.checked(profile.put("extra", 1)) }.isFailure)
    }
    @Test fun adaptiveRateFollowsDisplay() {
        for ((hz, expected) in mapOf(60 to 240, 90 to 360, 120 to 480, 144 to 720)) {
            assertEquals(expected.toDouble(), encoded(profile(),hz).getValue("rate"), .00001)
        }
    }
    @Test fun portraitAndCooldownAreNeutral() {
        assertEquals(1.0, encoded(profile())["enabled"])
        assertEquals(.0, encoded(profile(), landscape = false)["enabled"])
        assertEquals(.0, encoded(profile(), enabled = false)["enabled"])
        assertEquals(.0, encoded(profile().put("enabled",false))["enabled"])
    }
    @Test fun axesAndCurveRemainIndependent() {
        val p = encoded(profile())
        assertEquals(1.3,p["mx"]); assertEquals(2.4,p["my"])
        assertEquals(30.0,p["lift"]); assertEquals(2.0,p["gesture"]); assertEquals(2.0,p["curve"])
        assertEquals(1.3,encoded(profile().put("linked",true))["my"])
    }
    @Test fun anchorRelativeToPartition() {
        val p = encoded(profile())
        assertEquals(.8,p.getValue("fx"),.00001); assertEquals(.4,p.getValue("fy"),.00001)
        assertEquals(.6625,p.getValue("zx0"),.00001); assertEquals(.9375,p.getValue("zx1"),.00001)
        assertEquals(.09,p.getValue("zy0"),.00001); assertEquals(.71,p.getValue("zy1"),.00001)
    }
    @Test fun invalidInputsCannotEnterConfig() {
        val c = TouchParams.legacy(JSONObject("""{"mx":120,"my":-1,"link":false,"zone":"custom","zx0":1,"zx1":0}"""))
        assertEquals(8.0,c.getDouble("mx"),.0); assertEquals(.5,c.getDouble("my"),.0)
        assertTrue(c.getDouble("zx0") < c.getDouble("zx1"))
        assertFalse(LabProfiles.validPackage("com.bad;name"))
        assertTrue(LabProfiles.validPackage("com.dts.freefiremax"))
        val p = encoded(profile().put("rate",777).put("gesture","otro").put("adaptive",false))
        assertEquals(.0,p["gesture"]); assertEquals(240.0,p["rate"])
    }
}
