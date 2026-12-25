package com.argentum.tuner

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PowerPlanTest {
    private fun config()=JSONObject(java.io.File("src/main/assets/lab/default.json").readText()).getJSONObject("performance")
    private val pkg="com.example.racing"
    @Test fun standbyNeverSelectsAnUnknownAppTheForegroundGameOrProtectedTitles() {
        val racer="com.roblox.client";val other="com.supercell.clashroyale"
        assertFalse(BackgroundBudget.allowed("com.any.keyboard",racer,emptySet()))
        assertFalse(BackgroundBudget.allowed("org.example.app",racer,emptySet()))
        assertFalse(BackgroundBudget.allowed(racer,racer,emptySet()))
        assertFalse(BackgroundBudget.allowed(other,racer,setOf(other)))
        assertTrue(BackgroundBudget.allowed(other,racer,emptySet()))
    }
    @Test fun handlesPowerTemperatureAndOrientation() {
        val c=config().put("byBattery",true).put("charging","max").put("orientation","landscape")
        assertFalse(PowerPlan.matches(c,false));assertTrue(PowerPlan.matches(c,true))
        assertEquals("eco",PowerPlan.choose(c,false,15,32.0,false))
        assertEquals("max",PowerPlan.choose(c,true,82,31.0,false))
        assertEquals("speed",PowerPlan.choose(c,true,82,39.0,false))
        assertEquals("balanced",PowerPlan.choose(c,true,82,40.4,false))
        assertEquals("eco",PowerPlan.choose(c,true,82,42.5,true))
    }
    @Test fun pluginsAllowOnlyBoundedOptions() {
        val c=config()
        val module=JSONObject("""{"format":"argentum.plugin/1","name":"Test","id":"test.focus","description":"Demo","version":"1.0","author":"Test","settings":{"quiet":true}}""")
        val entry=JSONObject().put("file",module).put("enabled",false)
        c.getJSONArray("modules").put(entry)
        assertFalse(PowerPlan.merge(c).getBoolean("quiet"))
        entry.put("enabled",true);assertTrue(PowerPlan.merge(c).getBoolean("quiet"))
        module.getJSONObject("settings").put("external",true)
        assertTrue(runCatching {PowerPlan.merge(c)}.isFailure)
        assertTrue(runCatching {PowerPlan.validate(config().put("cap",999))}.isFailure)
        assertTrue(runCatching {PowerPlan.validate(config().put("volume",100.1))}.isFailure)
    }
    @Test fun snapshotsRestoreOnlyTheSelectedPackage() {
        var mode="standard"; var factor="0.8"; var cap="45"
        val commands=mutableListOf<String>()
        val adapter=GameOverrides { command ->
            commands.add(command)
            when {
                command=="cmd game list-modes $pkg" -> Cmd(true,"$pkg current mode: $mode, available game modes: [standard, performance, battery, custom]")
                command=="cmd game list-configs $pkg" -> Cmd(true,"[Name:$pkg Modes: {4=[Game Mode:4,Scaling:$factor,Use Angle:false,Fps:$cap,Loading Boost Duration:-1]}]")
                command.startsWith("cmd game set ") -> {
                    mode="custom";factor=command.substringAfter("--downscale ").substringBefore(" ");cap=if("--fps" in command)command.substringAfter("--fps ").substringBefore(" ") else "0";Cmd(true,"")
                }
                command=="cmd game mode standard $pkg"->{mode="standard";Cmd(true,"")}
                else->Cmd(false,"unsupported")
            }
        }
        val snapshot=adapter.read(pkg)!!
        assertTrue(adapter.request(pkg,snapshot,config().put("scale",60).put("cap",-1),120).ok)
        assertEquals("custom",mode);assertEquals("0.6",factor);assertEquals("0",cap)
        assertTrue(adapter.restore(pkg,snapshot,true));assertEquals("standard",mode);assertEquals("0.8",factor);assertEquals("45",cap)
        assertTrue(commands.all {it.endsWith(" $pkg") && "reset" !in it})
    }
    @Test fun unsupportedDevicesDoNotGetUnrestorableCommands() {
        val adapter=GameOverrides {error("No command should run")}
        assertNull(adapter.parse(pkg,"Unknown command", ""))
        val snap=adapter.parse(pkg,"$pkg current mode: standard, available game modes: [standard, custom]","vendor config")!!
        assertFalse(adapter.request(pkg,snap,config().put("scale",60),90).ok)
        assertFalse(adapter.request(pkg,snap,config().put("mode","performance"),90).ok)
    }
}
