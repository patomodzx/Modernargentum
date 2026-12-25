package com.argentum.tuner

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

/** Opt-in, local-only allowance for other recognized games. Never an imported package list. */
internal object BackgroundBudget {
    private const val PREFIX="other_games."
    private val known=Catalog.games.map { it.pkg }.toSet()
    private val essential=Regex("voice|vpn|dns|keyboard|inputmethod|shizuku|telecom|dialer|launcher|discord|whatsapp|systemui|network",RegexOption.IGNORE_CASE)
    fun excluded(pkg:String,exceptions:Set<String>)=pkg in exceptions || !LabProfiles.validPackage(pkg) || essential.containsMatchIn(pkg)
    fun protect(ctx:Context):Set<String> {
        val pm=ctx.packageManager
        val deny=Engine.prefs.getStringSet("protected",emptySet()).orEmpty().toMutableSet()
        deny.addAll(listOf(ctx.packageName,AutoService.activeGame,GameFrames.game,"moe.shizuku.privileged.api"))
        val ime=ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        deny.addAll(ime.enabledInputMethodList.map { it.packageName })
        for (action in listOf("android.net.VpnService","android.service.voice.VoiceInteractionService","android.speech.RecognitionService","android.telecom.InCallService")) {
            deny.addAll(pm.queryIntentServices(Intent(action),0).map { it.serviceInfo.packageName })
        }
        val home=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        deny.addAll(pm.queryIntentActivities(home,0).map { it.activityInfo.packageName })
        pm.resolveActivity(home,0)?.activityInfo?.packageName?.let(deny::add)
        return deny
    }
    internal fun allowed(pkg:String,game:String,protected:Set<String>) = pkg!=game && pkg in known && !excluded(pkg,protected)
    private fun eligible(ctx:Context,game:String):List<Game> {
        if(Build.VERSION.SDK_INT<28 || game==LabProfiles.GENERAL || !LabProfiles.validPackage(game)) return emptyList()
        return runCatching {
            val safe=protect(ctx)
            GameLibrary.games(ctx).filter { g->
                allowed(g.pkg,game,safe) && runCatching {
                    val data=ctx.packageManager.getPackageInfo(g.pkg,android.content.pm.PackageManager.GET_SERVICES)
                    val flags=data.applicationInfo?.flags?:ApplicationInfo.FLAG_SYSTEM
                    flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)==0 &&
                        data.services.orEmpty().none { it.permission?.startsWith("android.permission.BIND_")==true }
                }.getOrDefault(false)
            }
        }.getOrDefault(emptyList())
    }
    private fun selected(game:String) = Engine.prefs.getStringSet(PREFIX+game,emptySet()).orEmpty()
    fun list(ctx:Context,game:String):JSONArray {
        val old=selected(game)
        return JSONArray().apply {eligible(ctx,game).forEach { put(JSONObject().put("name",it.name).put("pkg",it.pkg).put("selected",it.pkg in old)) }}
    }
    @Synchronized fun save(ctx:Context,game:String,packages:JSONArray) {
        require(game!=LabProfiles.GENERAL && LabProfiles.validPackage(game) && packages.length()<=3)
        val valid=eligible(ctx,game).map { it.pkg }.toSet()
        val next=List(packages.length()){packages.getString(it)}.toSet()
        require(valid.containsAll(next)) { "Se excluyeron aplicaciones protegidas. Revisa la selección." }
        check(Engine.prefs.edit().putStringSet(PREFIX+game,next).commit())
    }
    private fun current(pkg:String):Int? {
        if(pkg !in known)return null
        val r=Engine.exec("am get-standby-bucket $pkg",1900)
        return if(r.ok) r.out.trim().toIntOrNull() else null
    }
    fun apply(ctx:Context,game:String,journal:JSONObject,commit:()->Unit):Cmd? {
        val wanted=selected(game)
        if(wanted.isEmpty())return null
        if(Engine.mode()==Mode.NONE)return Cmd(false,"Sin permisos")
        val eligible=eligible(ctx,game).filter { it.pkg in wanted }.take(3)
        val before=JSONObject()
        var count=0
        for(g in eligible) {
            if(ForegroundGame.read(ctx)!=game)break
            // Only reduce a previously active bucket. Never restrict network, stop services or kill processes.
            if(current(g.pkg)!=10)continue
            before.put(g.pkg,10);journal.put("standby",before);commit()
            val r=Engine.exec("am set-standby-bucket ${g.pkg} working_set",2200)
            if(r.ok && current(g.pkg)==20)count++
        }
        return if(count==0)null else Cmd(true,"$count juegos en uso regular · comprobado")
    }
    fun restore(journal:JSONObject):Boolean {
        val before=journal.optJSONObject("standby") ?: return true
        var ok=true
        for(pkg in before.keys()) {
            if(pkg !in known || before.optInt(pkg)!=10){ok=false;continue}
            // Do not overwrite a later unrelated change by the OS or by the user.
            when(current(pkg)) {
                null->ok=false
                20->{if(!Engine.exec("am set-standby-bucket $pkg active",2200).ok || current(pkg)!=10)ok=false}
            }
        }
        return ok
    }
}
