package com.argentum.tuner

import android.content.Context
import android.os.Build
import android.view.WindowManager
import org.json.JSONObject

/** All booleans, numbers and identifiers from the editor are validated a second time here. */
internal object PowerPlan {
    val modes=listOf("auto","standard","performance","battery")
    val names=linkedMapOf("eco" to "Ahorro","balanced" to "Equilibrado","speed" to "Rendimiento","max" to "Máx. FPS")
    private val numbers=mapOf(
        "refresh" to setOf(-1,0,60,90,120,144,165,240), "scale" to setOf(0,100,90,80,75,70,65,60,55,50),
        "cap" to setOf(-1,0,30,40,45,60,90,120,144), "audio" to (0..3).toSet(), "volume" to (-1..100).toSet())
    private val flags=setOf("power","quiet","guard","light","panel","meter")
    private val fields=numbers.keys+flags+setOf("mode","animation")
    private val metadata=setOf("preset","orientation","byBattery","charging","lowAt","modules")
    private val moduleKeys=setOf("id","format","settings","name","author","version","description")
    private fun keys(obj: JSONObject) = obj.keys().asSequence().toSet()
    private fun integer(obj:JSONObject,k:String):Int {
        val n=obj.get(k);require(n is Number && n.toDouble()==n.toInt().toDouble());return n.toInt()
    }
    private fun effects(config:JSONObject,fieldsToCheck:Set<String>) {
        require(fieldsToCheck.isNotEmpty() && fields.containsAll(fieldsToCheck)) { "Ajuste no admitido" }
        for(k in fieldsToCheck) when(k) {
            in numbers -> require(integer(config,k) in numbers.getValue(k)) { "Valor fuera de rango: $k" }
            in flags -> require(config.get(k) is Boolean)
            "mode" -> require(config.get(k) in modes)
            "animation" -> require(config.get(k) in listOf("native","half","off"))
        }
    }
    fun validate(c:JSONObject):JSONObject {
        require(keys(c)==fields+metadata) { "Perfil de rendimiento no válido" }
        effects(c,fields)
        require(c.getString("preset") in names && c.getString("orientation") in listOf("any","landscape","portrait"))
        require(c.get("byBattery") is Boolean && integer(c,"lowAt") in 10..40 && c.getString("charging") in listOf("same","speed","max"))
        val list=c.getJSONArray("modules");require(list.length()<=8)
        val ids=mutableSetOf<String>()
        for(i in 0 until list.length()) {
            val entry=list.getJSONObject(i);require(keys(entry)==setOf("file","enabled") && entry.get("enabled") is Boolean)
            val module=entry.getJSONObject("file");require(keys(module)==moduleKeys && module.getString("format")=="argentum.plugin/1")
            val id=module.getString("id");require(id.matches(Regex("[a-zA-Z][a-zA-Z0-9_.-]{1,50}")) && ids.add(id))
            for((k,len) in mapOf("name" to 42,"author" to 38,"version" to 20,"description" to 160)) {
                val v=module.get(k);require(v is String && v.isNotBlank() && v.length<=len && v.none { it.code<32 || it=='<' || it=='>' })
            }
            val overrides=module.getJSONObject("settings");effects(overrides,keys(overrides))
        }
        return c
    }
    fun merge(c:JSONObject):JSONObject {
        val out=JSONObject(validate(c).toString());val list=out.getJSONArray("modules")
        for(i in 0 until list.length()) {
            val entry=list.getJSONObject(i)
            if(!entry.getBoolean("enabled"))continue
            val settings=entry.getJSONObject("file").getJSONObject("settings")
            for(k in keys(settings))out.put(k,settings.get(k))
        }
        return out
    }
    fun matches(c:JSONObject,horizontal:Boolean) = when(c.optString("orientation")) {
        "portrait"->!horizontal; "landscape"->horizontal; else->true
    }
    fun choose(c:JSONObject, plugged:Boolean, battery:Int, temp:Double, severe:Boolean):String {
        if(severe) return "eco"
        if(c.optBoolean("byBattery") && !plugged && battery in 0..c.getInt("lowAt"))return "eco"
        val preferred = if (plugged && c.optBoolean("byBattery") && c.optString("charging")!="same") c.getString("charging") else c.getString("preset")
        return when {
            temp>=40 && preferred in listOf("max","speed")->"balanced"
            temp>=38 && preferred=="max"->"speed"
            else -> preferred
        }
    }
    private var plans:JSONObject?=null
    @Synchronized fun preset(ctx:Context,c:JSONObject,kind:String):JSONObject {
        require(kind in names)
        val choices=plans ?: JSONObject(ctx.assets.open("lab/presets.json").bufferedReader().use { it.readText() }).also { plans=it }
        val patch=choices.getJSONObject(kind); val next=JSONObject(c.toString()).put("preset",kind)
        for(k in keys(patch)) next.put(k,patch.get(k))
        return validate(next)
    }
    fun load(ctx:Context,pkg:String) = LabProfiles.power(ctx,pkg)
    @Suppress("DEPRECATION")
    fun supported(ctx:Context):List<Int> = runCatching {
        (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.supportedModes.map { Math.round(it.refreshRate) }.filter { it in 24..480 }.distinct().sorted()
    }.getOrDefault(emptyList())
    fun hardware():String {
        val chip=if(Build.VERSION.SDK_INT>=31) Build.SOC_MODEL else Build.HARDWARE
        return when {
            Regex("^(mt[0-9]|mediatek)|dimensity|helio",RegexOption.IGNORE_CASE).containsMatchIn(chip)->"MediaTek"
            Regex("^(sm[0-9]|msm|qcom)|qualcomm|snapdragon",RegexOption.IGNORE_CASE).containsMatchIn(chip)->"Snapdragon"
            Regex("exynos|s5e[0-9]",RegexOption.IGNORE_CASE).containsMatchIn(chip)->"Exynos"
            else -> chip.take(42)
        }
    }
}
