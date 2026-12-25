package com.argentum.tuner

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Versioned, package-scoped settings. Importing JSON never opts a package into automatic control. */
object LabProfiles {
    const val GENERAL = "argentum.profile.general"
    private const val PREFIX = "calibration."
    private const val BINDING = "useCalibration."
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("argentum_state", Context.MODE_PRIVATE)
    private val packageName = Regex("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+")
    private val title = Regex("[\\p{L}\\p{N} .:+_()'’!&—-]{1,44}")
    private val allowedKeys = Regex("[A-Z0-9]|Space|Shift|Enter|Tab|↑|→|↓|←|Ctrl|Alt")
    private val allowedActions = Regex("[\\p{L}\\p{N} _.+()/-]{1,24}")
    val curves = listOf("Lineal 1:1", "Rampa cinética", "Precisión", "Aim Vector")
    val gestures = listOf("Equilibrado", "Quick Swipe", "Snap Flick", "Vertical Lock")
    val filters = listOf("Sin suavizar", "Agresivo", "Calmante", "Equilibrado", "Liso")
    val widths = listOf("Zona", "Angosto", "Medio", "Ancho")
    val anchor = listOf("Apex", "Mid", "Center", "Manual")
    private val zones = listOf("Toda la pantalla", "Derecha", "Izquierda", "Personalizada")
    private val options = mapOf("curve" to curves, "gesture" to gestures, "filter" to filters,
        "width" to widths, "anchor" to anchor, "zone" to zones)
    private val flags = listOf("enabled", "linked", "locked", "adaptive", "thermal", "focus")
    private val coords = listOf("zx0", "zx1", "zy0", "zy1", "fx", "fy")
    private val fields = options.keys + flags + coords + listOf("mx", "my", "lift", "corner", "spread", "rate", "keys")
    fun validPackage(pkg: String) = pkg.length <= 142 && packageName.matches(pkg)
    fun bound(ctx: Context, pkg: String) = pkg != GENERAL && validPackage(pkg) && prefs(ctx).getBoolean(BINDING + pkg, false)
    internal fun checked(c: JSONObject): JSONObject {
        fun num(k: String, min: Double, max: Double): Double {
            require(c.get(k) is Number && c.getDouble(k) in min..max) { "Valor fuera de rango: $k" }
            return c.getDouble(k)
        }
        if (c.has("performance")) PowerPlan.validate(c.getJSONObject("performance"))
        require(c.keys().asSequence().toSet() - "performance" == fields.toSet()) { "Formato de perfil no válido" }
        for (k in flags) require(c.get(k) is Boolean)
        for ((k, values) in options) require(c.getString(k) in values)
        num("mx", .5, 8.0); num("my", .5, 8.0)
        require(!c.getBoolean("linked") || c.getDouble("mx") == c.getDouble("my"))
        require(num("rate", 240.0, 720.0) in listOf(240.0, 360.0, 480.0, 720.0))
        for (k in coords) num(k, 0.0, 1.0)
        for (k in listOf("lift", "corner", "spread")) require(num(k, 0.0, 100.0) % 1 == 0.0)
        require(c.getDouble("zx1") - c.getDouble("zx0") >= .09999 && c.getDouble("zy1") - c.getDouble("zy0") >= .09999)
        val keys = c.getJSONArray("keys"); require(keys.length() <= 12)
        val used = HashSet<String>()
        for (i in 0 until keys.length()) {
            val e = keys.getJSONObject(i); val key = e.getString("key")
            require(e.length() == 4 && key.matches(allowedKeys) && used.add(key))
            require(e.getString("label").matches(allowedActions))
            require(e.get("x") is Number && e.get("y") is Number && e.getDouble("x") in 0.0..1.0 && e.getDouble("y") in 0.0..1.0)
        }
        return c
    }
    private fun defaults(ctx: Context) = JSONObject(ctx.assets.open("lab/default.json").bufferedReader().use { it.readText() })
    private fun record(ctx: Context, pkg: String) = prefs(ctx).getString(PREFIX + pkg, null)?.let { JSONObject(it) }
    fun power(ctx:Context,pkg:String):JSONObject {
        require(validPackage(pkg))
        val cfg=record(ctx,pkg)?.getJSONObject("config")
        val saved=cfg?.optJSONObject("performance")
        if(saved!=null)return PowerPlan.validate(saved)
        // Migrate legacy sliders on first use. Reading them never grants a binding.
        val p=prefs(ctx);val base=defaults(ctx).getJSONObject("performance")
        val tag="g_${pkg}_"
        val choice=listOf("balanced","balanced","speed","max").getOrNull(p.getInt(tag+"prof",0)) ?: "balanced"
        val out=PowerPlan.preset(ctx,base,choice)
        listOf(0,100,90,80,70,60).getOrNull(p.getInt(tag+"res",0))?.takeIf { it>0 }?.let { out.put("scale",it) }
        listOf(0,30,45,60,90,120).getOrNull(p.getInt(tag+"fps",0))?.takeIf { it>0 }?.let { out.put("cap",it) }
        listOf("auto","performance","standard","battery").getOrNull(p.getInt(tag+"mode",0))?.takeIf { it!="auto" }?.let { out.put("mode",it) }
        return out
    }
    fun profile(ctx: Context, pkg: String): JSONObject? {
        if (!bound(ctx, pkg)) return null
        return runCatching { checked(record(ctx, pkg)?.getJSONObject("config") ?: defaults(ctx)) }.getOrElse {
            // Fail closed if preferences were corrupted. Never fall through to a global override.
            JSONObject().put("enabled", false)
        }
    }
    fun guideKeys(ctx: Context, pkg: String): JSONArray {
        require(validPackage(pkg))
        return checked(record(ctx,pkg)?.getJSONObject("config") ?: defaults(ctx)).getJSONArray("keys")
    }
    fun boundPackages(ctx: Context) = prefs(ctx).all.filter { it.key.startsWith(BINDING) && it.value == true }
        .map { it.key.removePrefix(BINDING) }.filter { it != GENERAL && validPackage(it) }

    @Synchronized fun bind(ctx: Context, request: JSONObject) {
        val pkg = request.getString("pkg"); require(validPackage(pkg) && pkg != ctx.packageName)
        require(pkg != GENERAL) { "Selecciona un juego antes de vincular" }
        val enable = request.getBoolean("value")
        if (enable) {
            checked(record(ctx, pkg)?.getJSONObject("config") ?: defaults(ctx))
            require(GameLibrary.games(ctx).any { it.pkg == pkg } || record(ctx, pkg) != null) { "Añade o guarda el perfil primero" }
            require(ctx.packageManager.getLaunchIntentForPackage(pkg) != null) { "El juego no está instalado en este dispositivo" }
            GameLibrary.setVisible(ctx,pkg,true)
        }
        check(prefs(ctx).edit().putBoolean(BINDING + pkg, enable).commit()) { "No se guardó la vinculación" }
    }

    private fun present(row: JSONObject) = JSONObject().put("game", row.getJSONObject("game"))
        .put("config", checked(row.getJSONObject("config"))).put("revision", row.getInt("revision"))
        .put("canRollback", row.getBoolean("canRollback"))

    @Synchronized fun mutate(ctx: Context, request: JSONObject): JSONObject {
        val game = request.getJSONObject("game"); val pkg = game.getString("pkg"); val name = game.getString("name").trim()
        require((pkg != GENERAL || name == "Perfil general") && validPackage(pkg) && name.matches(title)) { "Juego o paquete no válido" }
        val before = record(ctx, pkg)
        val revision = before?.getInt("revision") ?: 0
        require(revision == request.getInt("revision")) { "Hay una versión más reciente, vuelve a entrar al panel." }
        if (before == null) require(prefs(ctx).all.keys.count { it.startsWith(PREFIX) } < 48)
        val prev = before?.getJSONObject("config") ?: defaults(ctx).put("performance",power(ctx,pkg))
        val rollback = request.getString("action") == "rollback"
        val config = if (rollback) {
            require(before != null && before.getBoolean("canRollback")) { "No hay una versión anterior" }
            before.getJSONObject("previous")
        } else {
            require(request.getString("action") == "save")
            request.getJSONObject("config")
        }
        if(!config.has("performance")) config.put("performance",power(ctx,pkg))
        val row = JSONObject().put("game", JSONObject().put("pkg", pkg).put("name", name))
            .put("revision", revision + 1).put("config", checked(config)).put("previous", checked(prev)).put("canRollback", !rollback)
        val encoded = row.toString(); val storage = prefs(ctx)
        // One commit for both snapshots, off the UI thread. A failed commit may still update Android's memory cache.
        val old = storage.getString(PREFIX + pkg, null)
        if (!storage.edit().putString(PREFIX + pkg, encoded).commit() || storage.getString(PREFIX + pkg, null) != encoded) {
            storage.edit().putString(PREFIX + pkg, old).commit()
            error("Error de escritura. No se confirmó el cambio.")
        }
        return present(row)
    }

    /** An immutable snapshot for the overlay; the revision must still match at commit time. */
    @Synchronized fun quick(ctx: Context,pkg: String): JSONObject {
        require(pkg.isNotBlank() && bound(ctx,pkg) && pkg == AutoService.activeGame) { "Abre un juego con el perfil vinculado." }
        val row = record(ctx,pkg)
        if (row != null) return present(row)
        val game = GameLibrary.games(ctx).firstOrNull { it.pkg == pkg } ?: error("No se detectó el juego.")
        val name = game.name.filter { it.toString().matches(title) }.trim().take(44).ifEmpty { "Juego" }
        return JSONObject().put("game",JSONObject().put("pkg",pkg).put("name",name))
            .put("revision",0).put("config",defaults(ctx)).put("canRollback",false)
    }

    @Synchronized fun applyQuick(ctx: Context, pkg: String, draft: JSONObject, undo: Boolean): JSONObject {
        val old = quick(ctx,pkg)
        require(draft.getInt("revision") == old.getInt("revision")) { "El perfil cambió. Vuelve a abrir el panel." }
        val c = old.getJSONObject("config")
        require(!c.getBoolean("locked")) { "Desbloquea los ejes en Panel gamer." }
        if (!undo) {
            val next = draft.getJSONObject("config")
            for (k in listOf("mx","my","lift")) c.put(k,next.get(k))
        }
        return mutate(ctx,old.put("action",if (undo) "rollback" else "save"))
    }

    @Synchronized fun remove(ctx: Context, data: JSONObject): Boolean {
        val pkg = data.getString("pkg")
        require(pkg != GENERAL && validPackage(pkg))
        val revision = record(ctx,pkg)?.getInt("revision") ?: 0
        require(revision == data.getInt("revision")) { "El perfil cambió. Vuelve a abrir el panel." }
        return prefs(ctx).edit().remove(PREFIX + pkg).remove(BINDING + pkg).remove("performance.auto.$pkg").remove("angle14.pick.$pkg").remove("other_games.$pkg").commit().also { check(it) }
    }

    @Synchronized fun load(ctx: Context, screen: String, chosen: String): JSONObject {
        val rows = JSONArray(); val games = JSONArray(); val packages = mutableSetOf<String>()
        val p = prefs(ctx)
        p.all.forEach { (k, v) -> if (k.startsWith(PREFIX) && v is String) rows.put(present(JSONObject(v))) }
        fun add(pkg: String, name: String) {
            if (validPackage(pkg) && pkg != ctx.packageName && packages.add(pkg)) {
                val safe = name.filter { it.toString().matches(title) }.trim().take(44).ifEmpty { "Juego" }
                games.put(JSONObject().put("pkg", pkg).put("name", safe))
            }
        }
        GameLibrary.games(ctx).forEach { add(it.pkg,it.name) }
        if (validPackage(chosen) && chosen !in packages) {
            runCatching { add(chosen,ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(chosen,0)).toString()) }
        }
        val swatches = listOf("#8B5CF6","#3DDC84","#D5D8E0","#6CB6FF","#FF7A66","#FFC857")
        val look = JSONObject().put("tint",swatches.indexOf(p.getString("accent",null)?.uppercase()).coerceAtLeast(0))
        for (flag in listOf("oled","large","calm")) look.put(flag,p.getBoolean("look_$flag",false))
        for (i in 0 until rows.length()) {
            val row=rows.getJSONObject(i); val cfg=row.getJSONObject("config")
            if(!cfg.has("performance")) cfg.put("performance",power(ctx,row.getJSONObject("game").getString("pkg")))
        }
        for (i in 0 until games.length()) {
            val g=games.getJSONObject(i);val pkg=g.getString("pkg")
            if (record(ctx,pkg)==null && listOf("prof","res","fps","mode").any { p.getInt("g_${pkg}_$it",0)>0 }) {
                rows.put(JSONObject().put("game",g).put("config",defaults(ctx).put("performance",power(ctx,pkg))).put("revision",0).put("canRollback",false))
            }
        }
        return JSONObject().put("rows",rows).put("games",games).put("pkg",chosen).put("screen",screen).put("appearance",look)

    }
}
