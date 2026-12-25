package com.argentum.tuner

import android.content.Context
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Exactly one poller for the edge panel, passive meter and A/B capture. */
internal object GameFrames {
    private val worker = Executors.newSingleThreadScheduledExecutor()
    private val window=FrameWindow()
    private var consumers=0
    private var scheduled=false
    private var layer=""
    private var chosen=""
    private var misses=0
    private var nextSearch=0L
    private var lastUpdated=0L
    @Volatile private var report:JSONObject?=null
    @Volatile var reason="Esperando juego"; private set
    @Volatile var game=""; private set
    @Volatile var phase=""; private set
    @Volatile var remaining=0; private set
    @Volatile private var trial:Trial?=null
    @Volatile private var stopped=false
    @Volatile private var output=""
    private class Trial(val pkg:String,val beforeMode:String,val wasOwner:Boolean,val old:String?,var start:Long,var before:JSONObject?=null)
    @Synchronized fun acquire() { consumers++; schedule(0) }
    @Synchronized fun release() { consumers=(consumers-1).coerceAtLeast(0) }
    @Synchronized private fun schedule(ms:Long) {
        if(scheduled || consumers==0 && trial==null)return
        scheduled=true
        worker.schedule({
            try { poll(Engine.app) } catch (_:Exception) { missing("Lectura interrumpida");abort("Lectura interrumpida") }
            finally {
                synchronized(this){
                    scheduled=false
                    if (consumers>0 || trial!=null) schedule(when {game.isEmpty()->1600L;layer.isEmpty()->1200L;trial!=null->450L;SessionPower.light->920L;else->700L})
                    else { report=null;chosen="";layer="";window.reset() }
                }
            }
        },ms,TimeUnit.MILLISECONDS)
    }
    fun latest():JSONObject? = report?.takeIf { SystemClock.elapsedRealtime()-lastUpdated < 1850 }
    fun description()=when { phase.isNotEmpty()->"$phase · ${remaining}s";output.isNotBlank()->output;else->reason }
    private fun missing(why:String){ report=null;reason=why }
    private fun poll(ctx:Context) {
        val pkg=ForegroundGame.read(ctx)
        game=pkg
        if(pkg!=chosen){window.reset();layer="";misses=0;nextSearch=0;chosen=pkg;output="";report=null}
        val t=trial
        if(t!=null && (stopped || pkg!=t.pkg || t.pkg!=AutoService.activeGame || ThermalGuard.cooling(ctx) || Engine.mode()==Mode.NONE || System.nanoTime()-t.start>16_000_000_000L)) abort("Comparación cancelada")
        if(pkg.isEmpty()){missing(if(AutoService.hasUsage(ctx)) "Abre un juego de tu biblioteca" else "Falta Acceso de uso");return}
        if(Engine.mode()==Mode.NONE){missing("Conecta Shizuku o ADB");return}
        if(layer.isEmpty()) {
            if(SystemClock.elapsedRealtime()<nextSearch)return
            val layers=Engine.exec("dumpsys SurfaceFlinger --list",2200)
            val available=if(layers.ok)FrameStats.layers(layers.out,pkg) else emptyList()
            if(available.isEmpty()){missing("Sin superficie legible");nextSearch=SystemClock.elapsedRealtime()+4500;abort("Superficie no disponible");return}
            layer=available[misses%available.size]
        }
        // Names come from SurfaceFlinger, never from plugin or chat text. FrameStats excludes quotes and controls.
        val r=Engine.exec("dumpsys SurfaceFlinger --latency '$layer'",2200)
        val now=System.nanoTime()
        val times=if(r.ok)FrameStats.times(r.out,now) else emptyList()
        val changed=window.push(times,now)
        if(!changed && !window.fresh(now)) {
            missing("Sin cuadros recientes")
            misses++;layer="";nextSearch=SystemClock.elapsedRealtime()+if(misses%4==0)5000 else 0L
            if(t!=null && now-t.start>2_500_000_000L) abort("Datos insuficientes")
            return
        }
        val mode=PowerPlan.names[SessionPower.preset] ?: "Original"
        val recent=window.samples(now-2_000_000_000L)
        if(recent.size>=4 && changed) {
            val all=window.samples(now-10_000_000_000L)
            val recorded=FrameStats.summarize(all,mode,pkg,System.currentTimeMillis())
            recorded?.put("current",(1000/recent.average()).roundToInt())
            report=recorded;lastUpdated=SystemClock.elapsedRealtime();reason="SurfaceFlinger · ${all.size} intervalos"
        } else if(recent.size<4) missing("Esperando cuadros")
        trial?.let { progress(ctx,it,now,mode) }
    }
    fun archive():JSONArray=runCatching { JSONArray(Engine.prefs.getString("bench.archive14","[]")) }.getOrDefault(JSONArray())
    private fun tag(ctx:Context,record:JSONObject) {
        val dev=Dev(ctx)
        record.put("device",dev.name).put("ram",dev.ramGb).put("hz",screen(ctx).hz)
            .put("chip",PowerPlan.hardware()).put("title",GameLibrary.games(ctx).firstOrNull { it.pkg==game }?.name ?:game)
        val power=SessionPower.captureConfig()
        if(power!=null && SessionPower.owner==game) {
            record.put("confirmed",power.optBoolean("confirmed"));power.remove("confirmed")
            record.put("graphics",power)
        }
    }
    fun saved(pkg:String):JSONArray {
        if(!LabProfiles.validPackage(pkg))return JSONArray()
        return runCatching { JSONArray(Engine.prefs.getString("frames14.$pkg","[]")) }.getOrDefault(JSONArray())
    }
    @Synchronized fun startTrial():String {
        if(trial!=null){ stopped=true;return "Cancelando comparación" }
        val current=latest() ?: return reason
        val pkg=game
        if(pkg.isEmpty() || AutoService.activeGame!=pkg || current.optString("pkg")!=pkg)return "Activa el modo automático y abre el juego"
        if(SessionPower.busy || ThermalGuard.cooling(Engine.app))return "Espera a que el dispositivo esté listo"
        stopped=false;phase="Antes";remaining=10;output=""
        trial=Trial(pkg,current.getString("mode"),SessionPower.owner==pkg,SessionPower.temporaryMode(),System.nanoTime())
        schedule(0)
        return "Juega 10 s por fase · prueba de rendimiento"
    }
    private fun progress(ctx:Context,t:Trial,now:Long,mode:String) {
        val elapsed=(now-t.start)/1e9
        remaining=(10-elapsed.toInt()).coerceAtLeast(0)
        if(elapsed<10)return
        val points=window.samples(t.start)
        val capture=FrameStats.summarize(points,if(t.before==null)t.beforeMode else mode,t.pkg,System.currentTimeMillis())
        if(capture==null || capture.getInt("time")<8100 || !window.fresh(now)) {abort("Cobertura insuficiente");return}
        tag(ctx,capture)
        if(t.before==null) {
            t.before=capture;phase="Cambiando perfil"
            val next=if(SessionPower.preset=="speed")"balanced" else "speed"
            SessionPower.switch(ctx,next)
            if(SessionPower.owner!=t.pkg || SessionPower.preset!=next || next=="speed" && !SessionPower.confirmed()){abort("Cambio no confirmado · prueba cancelada");return}
            t.start=System.nanoTime();window.reset(t.start);phase="Después";remaining=10
        }else {
            val first=t.before!!
            val saved=archive();saved.put(first).put(capture)
            while(saved.length()>32)saved.remove(0)
            Engine.prefs.edit().putString("frames14.${t.pkg}",JSONArray().put(first).put(capture).toString())
                .putString("bench.archive14",saved.toString()).apply()
            abort("${first.getInt("fps")} → ${capture.getInt("fps")} FPS")
        }
    }
    private fun abort(msg:String) {
        val t=trial ?:return
        try { if(t.before!=null) SessionPower.resetTest(Engine.app,t.pkg,t.wasOwner,t.old) }
        finally {
            trial=null;remaining=0;phase="";stopped=false
            output=if(SessionPower.pending() && SessionPower.owner.isEmpty())"Revisar restauración" else msg
            SessionPower.audit("Prueba: $msg · ${SessionPower.summary}")
        }
    }
}
