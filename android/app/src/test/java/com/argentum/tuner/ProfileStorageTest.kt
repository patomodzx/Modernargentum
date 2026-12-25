package com.argentum.tuner

import android.content.Context
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Simulated Android storage and asset loading. No transport, physical touch or game is accessed. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class ProfileStorageTest {
    private val ctx:Context get() = RuntimeEnvironment.getApplication()
    private val game = "com.example.racing"
    private fun request(pkg:String,revision:Int, x:Double):JSONObject {
        val config=JSONObject(ctx.assets.open("lab/default.json").bufferedReader().use { it.readText() })
        config.put("mx",x)
        val title=if(pkg == LabProfiles.GENERAL) "Perfil general" else "Racing"
        return JSONObject().put("action","save").put("game", JSONObject().put("pkg",pkg).put("name",title))
            .put("revision",revision).put("config",config)
    }
    @Before fun isolate() {
        ctx.getSharedPreferences("argentum_state",Context.MODE_PRIVATE).edit().clear().commit()
        GameLibrary.invalidate()
    }
    @Test fun snapshotsAreAtomicAndIsolated() {
        val other = "com.example.platform"
        LabProfiles.mutate(ctx,request(game,0,1.5))
        LabProfiles.mutate(ctx,request(other,0,2.25))
        LabProfiles.mutate(ctx,request(game,1,3.0))
        val undo = LabProfiles.mutate(ctx,request(game,2,2.0).put("action","rollback"))
        assertEquals(3,undo.getInt("revision")); assertFalse(undo.getBoolean("canRollback"))
        assertEquals(1.5,undo.getJSONObject("config").getDouble("mx"),0.0)
        assertTrue(runCatching { LabProfiles.mutate(ctx,request(game,3,2.0).put("action","rollback")) }.isFailure)
        assertTrue(LabProfiles.remove(ctx,JSONObject().put("pkg",game).put("revision",3)))
        val rows=LabProfiles.load(ctx,"profiles",other).getJSONArray("rows")
        assertEquals(1,rows.length())
        assertEquals(other,rows.getJSONObject(0).getJSONObject("game").getString("pkg"))
        assertEquals(2.25,rows.getJSONObject(0).getJSONObject("config").getDouble("mx"),0.0)
    }
    @Test fun staleOrMalformedProfilesDoNotReplaceConfirmedSettings() {
        LabProfiles.mutate(ctx,request(game,0,1.1))
        assertTrue(runCatching { LabProfiles.mutate(ctx,request(game,0,1.7)) }.isFailure)
        assertTrue(runCatching { LabProfiles.mutate(ctx,request(game,1,20.0)) }.isFailure)
        assertTrue(runCatching { LabProfiles.remove(ctx,JSONObject().put("pkg",game).put("revision",0)) }.isFailure)
        val rows=LabProfiles.load(ctx,"panel",game).getJSONArray("rows")
        assertEquals(1,rows.getJSONObject(0).getInt("revision"))
        assertEquals(1.1,rows.getJSONObject(0).getJSONObject("config").getDouble("mx"),0.0)
        assertFalse(LabProfiles.bound(ctx,game))
        assertTrue(runCatching { LabProfiles.quick(ctx,game) }.isFailure)
    }
    @Test fun generalIsNotAnInstalledPackageAndCannotBeBound() {
        val pkg=LabProfiles.GENERAL
        LabProfiles.mutate(ctx,request(pkg,0,1.8))
        assertTrue(runCatching { LabProfiles.bind(ctx,JSONObject().put("pkg",pkg).put("value",true)) }.isFailure)
        assertFalse(LabProfiles.bound(ctx,pkg))
        assertTrue(runCatching { LabProfiles.remove(ctx,JSONObject().put("pkg",pkg).put("revision",1)) }.isFailure)
        assertEquals(7,LabProfiles.guideKeys(ctx,pkg).length())
    }
    @Test fun hugoDoesNotAcceptCloudMessagesBeforePermission() {
        assertFalse(HugoCloud.consented(ctx))
        assertTrue(runCatching { HugoCloud.request(ctx,JSONObject()) }.isFailure)
        HugoCloud.consent(ctx,true); assertTrue(HugoCloud.consented(ctx))
        HugoCloud.consent(ctx,false); assertFalse(HugoCloud.info(ctx).getBoolean("allowed"))
        assertFalse(HugoCloud.info(ctx).has("origin"))
    }
}
