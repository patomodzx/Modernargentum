package com.argentum.tuner

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import org.json.JSONObject

/** Optional Android 15+ GLES preference. Only a built-in system ANGLE implementation is allowed.
 * Never install a driver or touch data belonging to a game. Both Android lists must stay paired.
 */
internal object DriverChoice {
    private const val NAMES="angle_gl_driver_selection_pkgs"
    private const val VALUES="angle_gl_driver_selection_values"
    private const val KEY="angle14.pending"
    private const val PREFIX="angle14.pick."
    private val prefs get()=Engine.prefs
    private val choices=setOf("angle","native","default")
    @Volatile private var ticket=0L
    @Volatile var status="";private set
    @Suppress("DEPRECATION")
    fun supported(ctx:Context):Boolean {
        if(Build.VERSION.SDK_INT<35)return false
        return runCatching {
            val query=Intent("android.app.action.ANGLE_FOR_ANDROID")
            ctx.packageManager.queryIntentActivities(query,PackageManager.MATCH_SYSTEM_ONLY).size==1
        }.getOrDefault(false)
    }
    fun selection(pkg:String)=prefs.getString(PREFIX+pkg,"default").orEmpty().takeIf { it in choices }?:"default"
    fun remember(ctx:Context,pkg:String,driver:String) {
        require(pkg!=LabProfiles.GENERAL && LabProfiles.validPackage(pkg) && driver in choices)
        if(driver!="default") {
            require(supported(ctx)) { "No hay un controlador ANGLE del sistema disponible" }
            require(GameLibrary.games(ctx).any { it.pkg==pkg }) { "Selecciona un juego instalado" }
            require(SessionPower.bound(pkg)) { "Vincula el perfil antes de seleccionar un controlador" }
        }
        check(prefs.edit().putString(PREFIX+pkg,driver).commit())
    }
    internal fun pair(names:String,drivers:String,pkg:String,choice:String?):Pair<String,String> {
        require(LabProfiles.validPackage(pkg) && pkg!=LabProfiles.GENERAL)
        val a=if(names.isEmpty())mutableListOf() else names.split(',').toMutableList()
        val b=if(drivers.isEmpty())mutableListOf() else drivers.split(',').toMutableList()
        require(a.size==b.size && a.size<=80 && a.all(LabProfiles::validPackage) && b.all {it in choices} && a.distinct().size==a.size)
        require(choice==null || choice in choices)
        val index=a.indexOf(pkg)
        if(choice==null) {if(index>=0){a.removeAt(index);b.removeAt(index)}}
        else if(index<0){a+=pkg;b+=choice} else b[index]=choice
        return a.joinToString(",") to b.joinToString(",")
    }
    private fun read(key:String):String {
        require(key in setOf(NAMES,VALUES,"angle_gl_driver_all_angle"))
        val result=Engine.exec("settings get global $key",2400)
        check(result.ok && result.out.length<4096)
        return result.out.trim().let { if(it=="null")"" else it }
    }
    private fun write(key:String,value:String):Boolean {
        require(key==NAMES || key==VALUES)
        require(value.length<=4096 && value.matches(Regex("[A-Za-z0-9_.,]*")))
        val cmd=if(value.isEmpty())"settings delete global $key" else "settings put global $key $value"
        return Engine.exec(cmd,2500).ok && read(key)==value
    }
    private fun writeBoth(a:String,b:String):Boolean = write(NAMES,a) && write(VALUES,b)
    fun pending()=prefs.contains(KEY)
    @Synchronized fun prepare(ctx:Context,pkg:String):Boolean {
        if(pending() && !restore())return false
        val driver=selection(pkg)
        if(driver=="default" || !SessionPower.bound(pkg) || !supported(ctx))return true
        val result=runCatching {
            check(AutoService.hasUsage(ctx) && prefs.getBoolean("auto_on",false) && Engine.mode()!=Mode.NONE)
            check(!ThermalGuard.cooling(ctx))
            check(read("angle_gl_driver_all_angle") in listOf("","0"))
            val names=read(NAMES);val old=read(VALUES);val (a,b)=pair(names,old,pkg,driver)
            if(a==names && b==old)return@runCatching true
            val snapshot=JSONObject().put("pkg",pkg).put("beforeNames",names).put("beforeDrivers",old).put("afterNames",a).put("afterDrivers",b)
            check(prefs.edit().putString(KEY,snapshot.toString()).commit())
            check(writeBoth(a,b));true
        }.getOrDefault(false)
        val id=++ticket
        status=if(result)"Preferencia $driver verificada; Android decide el controlador efectivo" else "No se confirmó el controlador"
        SessionPower.audit("$pkg · $status")
        if(!result && pending())restore()
        if(result && pending())Handler(Looper.getMainLooper()).postDelayed({
            if(id==ticket && AutoService.activeGame!=pkg)Engine.io.execute {if(id==ticket)restore()}
        },18000L)
        return result
    }
    @Synchronized fun restore(only:String?=null):Boolean {
        val raw=prefs.getString(KEY,null) ?:return true
        val ok=runCatching {
            val s=JSONObject(raw);val pkg=s.getString("pkg")
            if(only!=null && only!=pkg)return true
            val names=read(NAMES);val drivers=read(VALUES)
            val old=s.getString("beforeNames");val previous=s.getString("beforeDrivers")
            val desired=if(names in listOf(old,s.getString("afterNames")) && drivers in listOf(previous,s.getString("afterDrivers"))) old to previous
            else {
                val pos=old.split(',').indexOf(pkg)
                val choice=if(pos<0)null else previous.split(',')[pos]
                pair(names,drivers,pkg,choice)
            }
            check((names==desired.first && drivers==desired.second) || writeBoth(desired.first,desired.second))
            prefs.edit().remove(KEY).commit()
        }.getOrDefault(false)
        ++ticket
        status=if(ok)"Preferencia del controlador restaurada" else "Controlador pendiente de restauración"
        SessionPower.audit(status);return ok
    }
}
