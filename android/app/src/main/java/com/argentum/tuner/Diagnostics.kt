package com.argentum.tuner

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.app.NotificationManager
import android.media.AudioManager
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

internal object Diagnostics {
    @Volatile var health="Sin prueba"; private set
    @Volatile var bridgeMs=-1L; private set
    @Volatile var lastNet:JSONObject?=null; private set
    @Synchronized fun probe(ctx:Context,reconnect:Boolean=false):JSONObject {
        if(reconnect && Engine.mode()==Mode.NONE && ArgAdb.paired(ctx)) runCatching { PairFlow.connectNow(ctx.applicationContext,5400) }
        val transport=Engine.mode()
        val start=SystemClock.elapsedRealtime()
        val live=transport!=Mode.NONE && Engine.exec("echo ARGENTUM_OK",2300).let { it.ok && it.out.trim()=="ARGENTUM_OK" }
        bridgeMs=if(live)SystemClock.elapsedRealtime()-start else -1
        health=when {
            live->"${transport.label} · $bridgeMs ms"
            transport!=Mode.NONE->"Sin respuesta · comprueba el permiso"
            Engine.shizukuRunning() && !Engine.shizukuGranted()->"Autoriza Shizuku en Conectar"
            ArgAdb.paired(ctx)->"ADB sin conexión · revisa la depuración Wi-Fi"
            else -> "Sin conexión · abre Conectar el motor"
        }
        SessionPower.audit("Conexión · $health")
        return JSONObject().put("online",live).put("ms",bridgeMs).put("message",health)
    }
    fun route():JSONObject {
        val samples=ArrayList<Int>()
        repeat(7) { n-> samples+=Ping.measure(); if(n<6) Thread.sleep(160) }
        val good=samples.filter { it>=0 }
        val delta=good.zipWithNext { a,b -> abs(a-b) }
        val data=JSONObject().put("target","1.1.1.1:443 · TCP").put("values",JSONArray(samples))
            .put("failed",samples.size-good.size).put("total",samples.size)
        if(good.isNotEmpty())data.put("mean",good.average().roundToInt()).put("peak",good.maxOrNull())
        if(delta.isNotEmpty())data.put("jitter",delta.average().roundToInt())
        lastNet=data
        return data
    }
    fun metrics(ctx:Context,pkg:String,o:JSONObject):JSONObject {
        val dev=Dev(ctx)
        val nm=ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val am=ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return o.put("hardware",PowerPlan.hardware()).put("model",dev.name).put("ramGb",dev.ramGb).put("sdk",Build.VERSION.SDK_INT)
            .put("availableHz",JSONArray(PowerPlan.supported(ctx))).put("access",AutoService.hasUsage(ctx)).put("popup",Engine.overlayOk())
            .put("policy",nm.isNotificationPolicyAccessGranted).put("level",am.getStreamVolume(AudioManager.STREAM_MUSIC)*100/am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1))
            .put("angleAvailable",DriverChoice.supported(ctx)).put("driver",DriverChoice.selection(pkg)).put("driverNote",DriverChoice.status)
            .put("performanceBound",SessionPower.bound(pkg)).put("activePkg",SessionPower.owner).put("activePreset",SessionPower.preset)
            .put("sessionStatus",SessionPower.summary).put("pendingRestore",SessionPower.pending() || DriverChoice.pending()).put("edgeRunning",GameSpaceService.running)
            .put("bridgeMs",bridgeMs).put("health",health).put("side",if(Engine.prefs.getInt("gs_side",1)==1)"right" else "left")
            .put("swipe",Engine.prefs.getBoolean("gs_swipe",true)).put("edgeY",Engine.prefs.getInt("edge_y_pct",36))
            .put("reports",GameFrames.saved(pkg)).put("gameReading",GameFrames.latest()).put("frameSource",GameFrames.reason)
            .put("records",SessionPower.history()).put("network",lastNet)
    }
    fun setEdge(params:JSONObject) {
        val side=params.optString("side");require(side in listOf("right","left"))
        val y=params.getInt("y");require(y in 5..95)
        Engine.prefs.edit().putInt("gs_side",if(side=="right")1 else 0).putInt("edge_y_pct",y)
            .putBoolean("gs_swipe",params.getBoolean("swipe")).apply()
        GameSpaceService.updatePosition?.invoke()
    }
    fun overlay(ctx:Context,on:Boolean) {
        val i=Intent(ctx,GameSpaceService::class.java)
        if(!on) {ctx.stopService(i);return}
        check(Engine.overlayOk()){ "Concede Mostrar sobre otras apps antes de activar el panel." }
        if(Build.VERSION.SDK_INT>=26)ctx.startForegroundService(i) else ctx.startService(i)
    }
}
