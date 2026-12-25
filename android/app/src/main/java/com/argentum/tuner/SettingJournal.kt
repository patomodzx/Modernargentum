package com.argentum.tuner

import android.provider.Settings
import org.json.JSONObject

/** Recovery journal for settings in the built-in Catalog only. No imported commands. */
internal object SettingJournal {
    private val safeValue = Regex("[A-Za-z0-9_.,=:+/-]{1,2048}")
    private data class Setting(val namespace: String, val key: String, val value: String?) {
        val id get() = "$namespace.$key"
        fun read(): String? {
            val cr = Engine.app.contentResolver
            return when (namespace) {
                "global" -> Settings.Global.getString(cr,key)
                "system" -> Settings.System.getString(cr,key)
                "secure" -> Settings.Secure.getString(cr,key)
                else -> error("Grupo de sistema desconocido")
            }
        }
        fun same(other: String?): Boolean {
            if (value == other) return true
            return value?.toDoubleOrNull()?.let { n -> n == other?.toDoubleOrNull() } ?: false
        }
        fun apply(): Boolean {
            if (value != null && !safeValue.matches(value)) return false
            if (same(read())) return true
            val command = if (value == null) "settings delete $namespace $key" else "settings put $namespace $key $value"
            return Engine.exec(command).ok && same(read())
        }
    }
    private fun parse(command: String): Setting {
        val words = command.split(' ', limit=5)
        require(words[0] == "settings" && words[1] in setOf("put","delete") && words[3].matches(Regex("[a-z0-9_]+")))
        return Setting(words[2], words[3], words.getOrNull(4))
    }
    private fun tag(id: String) = "setting_baseline.$id"
    fun pending(id: String) = Engine.prefs.contains(tag(id))
    @Synchronized fun change(id: String, on: Boolean, commands: List<String>): Cmd {
        val prefs = Engine.prefs
        val old = prefs.getString(tag(id), null)
        val saved = old?.let(::JSONObject)
        val before = mutableListOf<Setting>()
        val completed = mutableListOf<Setting>()
        return try {
            val targets = commands.map(::parse).map { item ->
                val value = item.read()
                if (value != null && !safeValue.matches(value)) error("No hay una copia restaurable de ${item.key}")
                before += item.copy(value=value)
                if (!on && saved != null && saved.has(item.id)) item.copy(value=if (saved.isNull(item.id)) null else saved.getString(item.id))
                else item
            }
            if (on && saved == null) {
                val snapshot = JSONObject()
                for (item in before) snapshot.put(item.id, item.value ?: JSONObject.NULL)
                check(prefs.edit().putString(tag(id),snapshot.toString()).commit()) { "Falló el guardado de la línea base" }
            }
            for ((i, item) in targets.withIndex()) {
                completed += before[i]
                check(item.apply()) { "Android no confirmó ${item.key}" }
            }
            val changes = prefs.edit().putBoolean("tw_$id",on)
            if (!on) changes.remove(tag(id))
            check(changes.commit()) { "No se guardó el estado del sistema" }
            Cmd(true, "verificado por lectura · ${targets.size} ajuste(s)")
        } catch (e: Exception) {
            var recovered = true
            for (item in completed.asReversed()) if (!runCatching { item.apply() }.getOrDefault(false)) recovered = false
            if (recovered) prefs.edit().putString(tag(id), old).commit()
            val status = if (recovered) "sin cambios en el grupo" else "restauración pendiente, revisa el Registro"
            Cmd(false, "${e.message?.take(72) ?: "Sin permiso"} · $status")
        }
    }
}
