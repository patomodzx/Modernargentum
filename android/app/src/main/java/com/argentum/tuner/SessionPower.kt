package com.argentum.tuner

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt
import kotlin.math.roundToInt

/** One serialized session per device. Never start from imported data without a local opt-in. */
internal object SessionPower {
    private const val SNAPSHOT = "perf14.snapshot"
    private const val AUDIT = "perf14.history"
    private const val AUTO = "performance.auto."
    private const val USER_STOP = "perf14.stop"
    @Volatile var owner=""; private set
    @Volatile var preset=""; private set
    @Volatile private var appliedGraphics:JSONObject?=null
    @Volatile private var verified=false
    fun captureConfig():JSONObject? = appliedGraphics?.let { JSONObject(it.toString()).put("confirmed",verified) }
    @Volatile var summary="Sin sesión"; private set
    @Volatile var quiet=false; private set
    @Volatile var light=false; private set
    @Volatile var edgeGuard=false; private set
    @Volatile var busy=false; private set
    private var key=""
    private var staged=""
    private var sequence=0L
    @Volatile private var temporary:String?=null
    private val manual=linkedMapOf<String,Any>()
    private var lastHeat=0L
    private var lastFrameCheck=0L
    private val gfx=GameOverrides()
    private val prefs get()=Engine.prefs
    fun bound(pkg:String)=pkg!=LabProfiles.GENERAL && LabProfiles.validPackage(pkg) && prefs.getBoolean(AUTO+pkg,false)
    fun pending()=prefs.contains(SNAPSHOT)
    fun history():JSONArray=runCatching { JSONArray(prefs.getString(AUDIT,"[]")) }.getOrDefault(JSONArray())
    @Synchronized fun audit(text:String) {
        val rows=history()
        while(rows.length()>=36)rows.remove(0)
        rows.put(JSONObject().put("at",System.currentTimeMillis()).put("message",text.take(180)))
        prefs.edit().putString(AUDIT,rows.toString()).apply()
    }
    fun enable(ctx:Context,pkg:String,value:Boolean):String {
        require(pkg!=LabProfiles.GENERAL && LabProfiles.validPackage(pkg) && pkg!=ctx.packageName) { "Selecciona un juego instalado" }
        if(value) {
            require(GameLibrary.games(ctx).any { it.pkg==pkg }) { "Añade este juego instalado en Juegos antes de vincularlo" }
            require(AutoService.hasUsage(ctx)) { "Concede Acceso de uso para reconocer el juego y restaurar al salir" }
            PowerPlan.merge(PowerPlan.load(ctx,pkg))
        }
        val edit=prefs.edit().putBoolean(AUTO+pkg,value)
        if(value) edit.putBoolean("auto_on",true).remove(USER_STOP)
        check(edit.commit()) { "No se pudo guardar el permiso del perfil" }
        if(value) AutoService.start(ctx) else if(owner==pkg)stop(ctx)
        audit(if(value)"Perfil vinculado a $pkg" else "Perfil desvinculado de $pkg")
        return if(value)"Vinculado · se aplicará al entrar" else "Desvinculado"
    }
    fun preview(ctx:Context,pkg:String,raw:JSONObject):JSONArray {
        val c=PowerPlan.merge(raw)
        val lines=JSONArray()
        val sessionGame=GameLibrary.games(ctx).any { it.pkg==pkg }
        val shell=Engine.mode()!=Mode.NONE
        val rates=PowerPlan.supported(ctx)
        val max=rates.maxOrNull()?:0
        val refresh=c.getInt("refresh")
        fun line(label:String,ok:Boolean,reason:String) { lines.put(JSONObject().put("label",label).put("ok",ok).put("reason",reason)) }
        line("Paquete",sessionGame,if(sessionGame)pkg else "Solo plantilla · selecciona un juego instalado")
        line("Detección",AutoService.hasUsage(ctx),if(AutoService.hasUsage(ctx))"Acceso de uso concedido" else "Falta Acceso de uso")
        line("Transporte",shell,if(shell)Engine.mode().label else "Conecta Shizuku o ADB")
        if(refresh!=0) {
            val rate=if(refresh<0)max else refresh
            line("Pantalla · $rate Hz",shell && rate in rates, "Modos detectados: ${rates.joinToString()} Hz")
        }
        if(c.getString("mode")!="auto" || c.getInt("scale")!=0 || c.getInt("cap")!=0) {
            val original=if(sessionGame && shell && Build.VERSION.SDK_INT>=31)gfx.read(pkg) else null
            val custom=c.getInt("scale")!=0 || c.getInt("cap")!=0
            val target=if(custom)"custom" else c.getString("mode")
            val available=original?.getJSONArray("available")
            val compatible=available!=null && (0 until available.length()).any { available.getString(it)==target } && (!custom || original.has("factor")) && c.getInt("cap")<=max
            line("Game Mode · $target",compatible,if(original!=null)"Actual: ${original.optString("mode")} · disponibles: $available" else "El sistema no ofrece lectura restaurable por paquete")
        }
        if(c.getBoolean("quiet"))line("Sin distracciones",notifications(ctx).isNotificationPolicyAccessGranted,"Requiere permiso de No molestar")
        if(c.getBoolean("panel") || c.getBoolean("meter")) line("Superposición",Engine.overlayOk(),"Requiere permiso para mostrar sobre otras apps")
        return lines
    }
    private fun notifications(ctx:Context)=ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private fun audio(ctx:Context)=ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private fun save(snapshot:JSONObject) { check(prefs.edit().putString(SNAPSHOT,snapshot.toString()).commit()) { "No se pudo guardar la línea base" } }
    private fun volume(ctx:Context)=audio(ctx).getStreamVolume(AudioManager.STREAM_MUSIC)
    private fun dnd(ctx:Context)=notifications(ctx).currentInterruptionFilter
    private fun canDnd(ctx:Context)=notifications(ctx).isNotificationPolicyAccessGranted && dnd(ctx) in 1..4
    private fun setDnd(ctx:Context,target:Int):Boolean = runCatching {
        if(!canDnd(ctx) || target !in 1..4) return@runCatching false
        notifications(ctx).setInterruptionFilter(target);dnd(ctx)==target
    }.getOrDefault(false)
    private fun presetPlan(ctx:Context,pkg:String,over:String?):Pair<JSONObject,String> {
        val original=PowerPlan.load(ctx,pkg)
        val base=PowerPlan.merge(if(over!=null) PowerPlan.preset(ctx,original,over) else original)
        for ((name,value) in manual) base.put(name,value)
        PowerPlan.validate(base)
        val b=ctx.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val battery=(b?.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)?:-1)*100/(b?.getIntExtra(BatteryManager.EXTRA_SCALE,100)?:100).coerceAtLeast(1)
        val plugged=(b?.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)?:0)>0
        val t=(b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)?:0)/10.0
        val hot=ThermalGuard.cooling(ctx)
        val now=SystemClock.elapsedRealtime()
        if(t>=38 || hot)lastHeat=now
        val guard=if(t<38 && lastHeat!=0L && now-lastHeat<30000L)38.0 else t
        val chosen=PowerPlan.choose(base,plugged,battery,guard,hot)
        val adjusted=if(chosen==base.getString("preset"))base else PowerPlan.preset(ctx,base,chosen)
        if(hot)adjusted.put("power",false).put("refresh",0).put("light",true).put("scale",0).put("cap",0).put("mode","battery")
        if(guard>=40 && !hot)adjusted.put("refresh",0).put("power",false)
        val why=when {hot->"Enfriando";guard>=38->"Protección térmica"; chosen!=base.getString("preset")->"Batería";else->""}
        return adjusted to why
    }
    /** Some games read their backbuffer scale on launch. Stage *only* graphics, after opt-in.
     * If no foreground package arrives the timeout uses the same persisted rollback journal. */
    @Synchronized fun stage(ctx:Context,pkg:String) {
        if (!bound(pkg) || !prefs.getBoolean("auto_on",false) || !AutoService.hasUsage(ctx) ||
            !LabProfiles.validPackage(pkg) || Engine.mode()==Mode.NONE || Build.VERSION.SDK_INT<31 || pending() || owner.isNotEmpty()) return
        val c=runCatching { presetPlan(ctx,pkg,null).first }.getOrNull() ?:return
        if(c.getString("orientation")!="any" || c.getInt("scale")==0 && c.getInt("cap")==0 && c.getString("mode")=="auto")return
        val original=gfx.read(pkg) ?:return
        val custom=c.getInt("scale")!=0 || c.getInt("cap")!=0
        val snap=JSONObject().put("pkg",pkg).put("graphics",original).put("custom",custom)
        val id=++sequence
        try {
            save(snap)
            val r=gfx.request(pkg,original,c,PowerPlan.supported(ctx).maxOrNull()?:0)
            audit("Preparación de $pkg · ${r.out}")
            if(!r.ok){finish(ctx);return}
            staged=pkg+c.toString()+Engine.mode().name
            summary="Gráficos confirmados · esperando juego"
            Handler(Looper.getMainLooper()).postDelayed({
                Engine.io.execute {
                    synchronized(this) { if(id==sequence && staged.isNotBlank())finish(ctx) }
                }
            },20000)
        }catch (_:Exception) {if(pending())finish(ctx)}
    }
    @Synchronized fun tick(ctx:Context,pkg:String,force:Boolean=false) {
        if(pkg!=owner && owner.isNotEmpty()) { if(!finish(ctx))return; temporary=null;manual.clear() }
        if(pkg.isEmpty())return
        val now=SystemClock.elapsedRealtime()
        if(!force && now-lastFrameCheck<2400 && owner==pkg)return
        if(owner.isEmpty() && pending() && staged.isEmpty() && !force) {summary="Restauración pendiente · revisar en Rendimiento";return}
        lastFrameCheck=now
        if(!bound(pkg) && temporary==null && manual.isEmpty() || prefs.getString(USER_STOP,"")==pkg) { if(owner==pkg)finish(ctx);return }
        val (c,reason)=presetPlan(ctx,pkg,temporary)
        if(!PowerPlan.matches(c,screen(ctx).horizontal)) { if(owner==pkg)finish(ctx);summary="Esperando orientación";return }
        val next=pkg+c.toString()+Engine.mode().name
        if(next==key && owner==pkg)return
        val prior=if(pending()) prefs.getString(SNAPSHOT,null)?.let { runCatching { JSONObject(it) }.getOrNull() } else null
        val handoff = staged.isNotBlank() && next==staged && prior?.optString("pkg")==pkg
        if(!handoff && pending() && !finish(ctx,keepPanel=true))return
        if(!AutoService.running || AutoService.activeGame!=pkg || ForegroundGame.read(ctx)!=pkg)return
        busy=true
        try {
            apply(ctx,pkg,c,reason,prior?.optBoolean("openedPanel")==true,if(handoff)prior else null)
            key=next
        } catch(e:Exception) {
            val msg=e.message?.take(64)?:"Error en el perfil"
            finish(ctx);summary="Error · $msg"; audit(summary)
            prefs.edit().putString(USER_STOP,pkg).apply()
        } finally { busy=false }
    }
    private fun startSvc(ctx:Context,clazz:Class<*>) {
        val intent=Intent(ctx,clazz)
        if(Build.VERSION.SDK_INT>=26)ctx.startForegroundService(intent) else ctx.startService(intent)
    }
    private fun apply(ctx:Context,pkg:String,c:JSONObject,reason:String,ownsPanel:Boolean,staging:JSONObject?) {
        require(LabProfiles.validPackage(pkg) && pkg!=LabProfiles.GENERAL)
        val at=SystemClock.elapsedRealtime()
        owner=pkg;preset=c.getString("preset");edgeGuard=c.getBoolean("guard");light=c.getBoolean("light");quiet=c.getBoolean("quiet")
        val snap=(staging?:JSONObject()).put("pkg",pkg).put("openedPanel",ownsPanel)
        save(snap);staged="";sequence++
        var ok=0;var skipped=0
        fun report(name:String,r:Cmd){ if(r.ok)ok++ else skipped++; audit("${if(r.ok) "✓" else "—"} $name · ${r.out.take(104)}") }
        val shell=Engine.mode()!=Mode.NONE
        val rates=PowerPlan.supported(ctx);val max=rates.maxOrNull()?:0
        val custom=c.getInt("scale")!=0 || c.getInt("cap")!=0
        if(staging!=null) report("Game Mode",Cmd(true,"Confirmado antes de iniciar el juego"))
        else if(custom || c.getString("mode")!="auto") {
            val before=if(shell && Build.VERSION.SDK_INT>=31) gfx.read(pkg) else null
            if(before!=null) {
                snap.put("graphics",before).put("custom",custom);save(snap)
                val result=gfx.request(pkg,before,c,max);report("Game Mode",result)
                if(!result.ok) {
                    if(!gfx.restore(pkg,before,custom))error("Revisa la restauración gráfica")
                    snap.remove("graphics");save(snap)
                }
            } else report("Game Mode",Cmd(false,"No hay lectura previa · no se modificó"))
        }
        fun settings(id:String,cmds:List<String>) {
            if (!shell && !Engine.hasSecure()) { report(id,Cmd(false,"Sin autorización"));return }
            report(id,SettingJournal.change("play_$id",true,cmds))
        }
        if(c.getBoolean("light")) BackgroundBudget.apply(ctx,pkg,snap) { save(snap) }?.let {report("Segundo plano",it)}
        if(c.getBoolean("power"))settings("low_power_off",Catalog.byId("low_power_off").on(max))
        if(c.getString("animation")!="native")settings("animation",Catalog.byId(if(c.getString("animation")=="half")"anim_fast" else "anim_off").on(max))
        val rate=if(c.getInt("refresh")==-1)max else c.getInt("refresh")
        if(rate>0) {
            if(rate in rates)settings("hz",Catalog.byId("hz_max").on(rate))
            else report("Pantalla",Cmd(false,"$rate Hz no admitidos"))
        }
        if(quiet) {
            if(canDnd(ctx)) {
                snap.put("dnd",dnd(ctx));save(snap)
                val accepted=dnd(ctx) in 2..4 || setDnd(ctx,NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                report("No molestar",Cmd(accepted,if(accepted)"Prioridad o filtro previo más estricto" else "No confirmado"))
            } else report("No molestar",Cmd(false,"Sin permiso · solo se reducen animaciones"))
        }
        val eq=c.getInt("audio")
        if(eq>0) {
            snap.put("eq",prefs.getInt("audio_preset",0)).put("gain",prefs.getInt("audio_gain",0));save(snap)
            val out=AudioFx.apply(eq,0);report("Audio",Cmd(out=="Sonido aplicado",out))
        }
        val vol=c.getInt("volume")
        if(vol>=0) {
            val before=volume(ctx);snap.put("volume",before);save(snap)
            val level=(audio(ctx).getStreamMaxVolume(AudioManager.STREAM_MUSIC)*vol/100.0).roundToInt()
            // Imported profiles and automatic rules can attenuate, never raise the system volume.
            val target=minOf(level,before)
            val accepted=runCatching { audio(ctx).setStreamVolume(AudioManager.STREAM_MUSIC,target,0);volume(ctx)==target }.getOrDefault(false)
            report("Volumen",Cmd(accepted,"Tope $vol %"))
        }
        if(Engine.overlayOk()) {
            if(c.getBoolean("panel") && !GameSpaceService.running) {
                snap.put("openedPanel",true);save(snap);runCatching { startSvc(ctx,GameSpaceService::class.java) }.onFailure { skipped++ }
            }
            if(c.getBoolean("meter") && !FpsOverlayService.running) {
                snap.put("openedMeter",true);save(snap);runCatching { startSvc(ctx,FpsOverlayService::class.java) }.onFailure { skipped++ }
            }
        } else if(c.getBoolean("meter") || c.getBoolean("panel"))report("Overlay",Cmd(false,"Sin permiso"))
        val recorded=JSONObject()
        for (k in listOf("preset","refresh","cap","mode","scale","animation")) recorded.put(k,c.get(k))
        verified=skipped==0 && ok>0
        appliedGraphics=recorded
        val detail=if(skipped>0)"$ok verificados · $skipped omitidos" else if(ok>0)"$ok verificados" else "Sin escrituras de sistema"
        summary=listOfNotNull(PowerPlan.names[preset],reason.ifEmpty { null },detail,"${SystemClock.elapsedRealtime()-at} ms").joinToString(" · ")
        audit("$pkg · $summary")
    }
    fun confirmed()=verified
    fun temporaryMode()=temporary
    @Synchronized fun resetTest(ctx:Context,pkg:String,wasOwner:Boolean,previous:String?) {
        if(AutoService.activeGame!=pkg || owner!=pkg)return
        if(!wasOwner) stop(ctx) else switch(ctx,previous)
    }
    @Synchronized fun switch(ctx:Context,kind:String?):String {
        val pkg=AutoService.activeGame
        require(pkg.isNotEmpty() && AutoService.running) { "Activa el modo automático y entra en un juego" }
        require(kind==null || kind in PowerPlan.names)
        if(GameFrames.phase.isEmpty())manual.clear()
        prefs.edit().remove(USER_STOP).apply();temporary=kind;key=""
        tick(ctx,pkg,true);return summary
    }
    @Synchronized fun adjust(ctx:Context,k:String,value:Any):Cmd {
        if(busy || GameFrames.phase.isNotEmpty())return Cmd(false,"Espera a que termine la medición")
        val pkg=AutoService.activeGame
        if(!AutoService.running || pkg.isBlank() || ForegroundGame.read(ctx)!=pkg) return Cmd(false,"Activa Modo automático y abre un juego")
        require(k in setOf("refresh","scale","audio","quiet"))
        val test=PowerPlan.load(ctx,pkg).put(k,value)
        PowerPlan.validate(test)
        manual[k]=value
        prefs.edit().remove(USER_STOP).apply()
        tick(ctx,pkg,true)
        return Cmd(owner==pkg && verified,summary)
    }
    @Synchronized fun autoTune(ctx:Context):String {
        if(GameFrames.phase.isNotEmpty())return "Espera a que termine la prueba"
        val pkg=AutoService.activeGame
        if(pkg.isBlank() || !AutoService.running)return "Activa Modo automático y entra en un juego"
        val b=ctx.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temp=b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1)?:-1
        val pct=(b?.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)?:-1)*100/(b?.getIntExtra(BatteryManager.EXTRA_SCALE,100)?:100).coerceAtLeast(1)
        val kind=when {
            ThermalGuard.cooling(ctx) || pct in 0..15 -> "eco"
            temp<0 || temp>=390 || pct in 16..25 -> "balanced"
            else -> "speed"
        }
        manual.clear()
        return switch(ctx,kind)
    }
    @Synchronized fun stop(ctx:Context):Boolean {
        if(AutoService.activeGame.isNotEmpty())prefs.edit().putString(USER_STOP,AutoService.activeGame).apply()
        temporary=null;manual.clear();return finish(ctx)
    }
    @Synchronized fun leave(ctx:Context) {
        temporary=null;manual.clear();prefs.edit().remove(USER_STOP).apply();finish(ctx)
    }
    @Synchronized fun recover(ctx:Context):Boolean {
        if(owner.isNotEmpty() || staged.isNotEmpty())return false
        return !pending() || finish(ctx)
    }
    private fun finish(ctx:Context,keepPanel:Boolean=false):Boolean {
        staged="";sequence++
        val snap=prefs.getString(SNAPSHOT,null)?.let { runCatching{JSONObject(it)}.getOrNull() }
        if (snap==null && pending()) {summary="Snapshot ilegible";return false}
        var ok=true
        if(snap!=null) {
            val pkg=snap.getString("pkg")
            if(snap.has("graphics") && !runCatching { gfx.restore(pkg,snap.getJSONObject("graphics"),snap.optBoolean("custom")) }.getOrDefault(false)) ok=false
            if(!BackgroundBudget.restore(snap))ok=false
            for((id,source) in listOf("hz" to "hz_max","animation" to "anim_fast","low_power_off" to "low_power_off")) {
                if(SettingJournal.pending("play_$id") && !SettingJournal.change("play_$id",false,Catalog.byId(source).off(60)).ok)ok=false
            }
            if(snap.has("dnd") && dnd(ctx)!=snap.getInt("dnd") && !setDnd(ctx,snap.getInt("dnd")))ok=false
            if(snap.has("volume")) {
                val saved=snap.getInt("volume");if(!runCatching {audio(ctx).setStreamVolume(AudioManager.STREAM_MUSIC,saved,0);volume(ctx)==saved}.getOrDefault(false))ok=false
            }
            if(snap.has("eq")) {
                val response=AudioFx.apply(snap.getInt("eq"),snap.optInt("gain"))
                if(response.startsWith("Este teléfono"))audit("No se pudo restaurar el efecto de audio")
            }
            if(snap.optBoolean("openedMeter"))ctx.stopService(Intent(ctx,FpsOverlayService::class.java))
            if(!keepPanel && snap.optBoolean("openedPanel"))ctx.stopService(Intent(ctx,GameSpaceService::class.java))
            if(ok)ok=prefs.edit().remove(SNAPSHOT).commit()
            summary=if(ok)"Restaurado" else "Restauración pendiente · reconecta el motor"
            audit("$pkg · $summary")
        }
        owner="";preset="";key="";quiet=false;light=false;edgeGuard=false;appliedGraphics=null;verified=false
        return ok
    }
}
