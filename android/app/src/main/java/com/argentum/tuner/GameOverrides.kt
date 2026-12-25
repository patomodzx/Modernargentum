package com.argentum.tuner

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Android GameManager interventions only. Never writes a game's data, memory or system driver properties. */
internal class GameOverrides(private val call:(String)->Cmd = { Engine.exec(it,3100) }) {
    private val modes=setOf("standard","performance","battery","custom")
    private val fpsValues=setOf(0,30,36,40,45,48,60,72,90,120,144)
    fun parse(pkg:String,selected:String,configs:String):JSONObject? {
        if(!LabProfiles.validPackage(pkg))return null
        val match=Regex("${Regex.escape(pkg)}\\s+current mode:\\s*([a-z]+),\\s*available game modes:\\s*\\[([^]]*)]",RegexOption.IGNORE_CASE).find(selected) ?: return null
        val mode=match.groupValues[1].lowercase(Locale.ROOT)
        if(mode !in modes)return null
        val available=match.groupValues[2].split(',').map { it.trim().lowercase(Locale.ROOT) }.filter { it in modes }
        val result=JSONObject().put("mode",mode).put("available",JSONArray(available))
        // Missing / unfamiliar vendor data means no write, not a guess about the previous value.
        if(!configs.contains("Name:$pkg ") && !configs.contains("No intervention found for package $pkg"))return result
        val custom=Regex("Game Mode:\\s*4,([^\\]]+)").find(configs)
        if(custom==null && (configs.contains("Game Mode:4") || mode=="custom"))return result
        var scale=-1.0;var cap=0
        if(custom!=null) {
            val body=custom.groupValues[1]
            scale=Regex("Scaling:\\s*([-.0-9]+)").find(body)?.groupValues?.get(1)?.toDoubleOrNull() ?:return result
            val raw=Regex("Fps:\\s*([^,]*)").find(body)?.groupValues?.get(1)?.trim() ?: return result
            cap=if(raw.isBlank() || raw=="disable")0 else raw.toIntOrNull() ?:return result
        }
        if ((scale==-1.0 || scale in .3..1.0) && cap in fpsValues) result.put("factor",scale).put("fps",cap)
        return result
    }
    fun read(pkg:String):JSONObject? {
        if(!LabProfiles.validPackage(pkg))return null
        val modes=call("cmd game list-modes $pkg");if(!modes.ok)return null
        val configs=call("cmd game list-configs $pkg")
        return parse(pkg,modes.out,if(configs.ok)configs.out else "")
    }
    private fun set(pkg:String,factor:Double,cap:Int):Cmd {
        require((factor == -1.0 || factor in .3..1.0) && cap in fpsValues && LabProfiles.validPackage(pkg))
        val ratio=if(factor==-1.0)"disable" else factor.toString()
        val fpsOpt=if(cap>0) " --fps $cap" else ""
        val cmd="cmd game set --downscale $ratio$fpsOpt $pkg"
        return call(cmd)
    }
    fun request(pkg:String,previous:JSONObject,plan:JSONObject,maxHz:Int):Cmd {
        require(LabProfiles.validPackage(pkg))
        val scale=plan.getInt("scale");val cap=plan.getInt("cap");val mode=plan.getString("mode")
        val custom=scale!=0 || cap!=0
        val target=if(custom)"custom" else mode
        if(target=="auto")return Cmd(true,"Game Mode sin cambios")
        val available=previous.getJSONArray("available")
        if(target !in modes || (0 until available.length()).none{available.getString(it)==target})return Cmd(false,"El juego no admite el modo $target")
        if(cap>0 && (maxHz<=0 || cap>maxHz))return Cmd(false,"Límite superior al refresco disponible")
        if(custom && !previous.has("factor"))return Cmd(false,"No hay snapshot gráfico legible")
        val factor=when(scale){0->previous.optDouble("factor",-1.0);100->-1.0;else->scale/100.0}
        val fps=when(cap){0->previous.optInt("fps");-1->0;else->cap}
        val result=if(custom)set(pkg,factor,fps) else call("cmd game mode $target $pkg")
        if(!result.ok)return Cmd(false,"Android rechazó la solicitud de gráficos")
        val check=read(pkg) ?: return Cmd(false,"No hay lectura posterior al cambio")
        if(check.optString("mode")!=target || custom && !matches(check,factor,fps))return Cmd(false,"Android no confirmó los ajustes del juego")
        return Cmd(true, if(custom)"Escala y límite leídos · el juego puede requerir reinicio" else "Game Mode $target verificado")
    }
    private fun matches(config:JSONObject,f:Double,cap:Int):Boolean {
        val v=config.optDouble("factor");return config.optInt("fps",-1)==cap && (kotlin.math.abs(v-f)<.001 || f in listOf(1.0,-1.0) && v in listOf(1.0,-1.0))
    }
    fun restore(pkg:String,previous:JSONObject,custom:Boolean):Boolean {
        if(!LabProfiles.validPackage(pkg))return false
        val mode=previous.optString("mode"); if(mode !in modes)return false
        val current=read(pkg) ?: return false
        val changed=custom && previous.has("factor") && !matches(current,previous.getDouble("factor"),previous.getInt("fps"))
        if (!changed && current.optString("mode")==mode) return true
        if(changed) {
            if(!set(pkg,previous.getDouble("factor"),previous.getInt("fps")).ok)return false
        }
        if(!call("cmd game mode $mode $pkg").ok)return false
        val restored=read(pkg) ?:return false
        return restored.optString("mode")==mode && (!custom || !previous.has("factor") || matches(restored,previous.getDouble("factor"),previous.getInt("fps")))
    }
}
