package com.argentum.tuner

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.SystemClock
import java.util.Locale

/** One local source for Juegos, the advanced editor and the automatic service. No privileged shell. */
object GameLibrary {
    private data class Entry(val game: Game, val detected: Boolean)
    @Volatile private var refreshedAt = -30000L
    private var cache: List<Entry> = emptyList()
    private val titleByPackage = Catalog.games.associate { it.pkg to it.name }
    fun invalidate() { refreshedAt = -30000L }
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("argentum_state",Context.MODE_PRIVATE)
    private fun custom(ctx: Context) = prefs(ctx).getStringSet("custom_games",emptySet()).orEmpty()
        .map { it.substringBefore('|') }.toSet()
    private fun hidden(ctx: Context) = prefs(ctx).getStringSet("library_hidden",emptySet()).orEmpty()

    @Suppress("DEPRECATION")
    @Synchronized private fun entries(ctx: Context): List<Entry> {
        val now = SystemClock.elapsedRealtime()
        if (now - refreshedAt in 0..20000) return cache
        val pm = ctx.packageManager
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val all = runCatching { pm.queryIntentActivities(launch,0) }.getOrNull() ?: return cache
        cache = all.distinctBy { it.activityInfo.packageName }.mapNotNull { item ->
            val pkg = item.activityInfo.packageName
            if (pkg == ctx.packageName || pkg == LabProfiles.GENERAL || !LabProfiles.validPackage(pkg)) return@mapNotNull null
            val ai = item.activityInfo.applicationInfo
            val isGame = (Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME) ||
                (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0 || pkg in titleByPackage
            val name = titleByPackage[pkg] ?: runCatching { item.loadLabel(pm).toString() }.getOrDefault(pkg)
            Entry(Game(name.replace('|',' ').trim().take(65).ifEmpty { pkg.substringAfterLast('.') },pkg), isGame)
        }.sortedBy { it.game.name.lowercase(Locale.ROOT) }
        refreshedAt = now
        return cache
    }
    fun games(ctx: Context): List<Game> {
        val explicit = custom(ctx); val exclude = hidden(ctx)
        return entries(ctx).filter { it.game.pkg !in exclude && (it.detected || it.game.pkg in explicit) }.map { it.game }
    }
    fun selectable(ctx: Context): List<Game> {
        val used = games(ctx).map { it.pkg }.toSet()
        return entries(ctx).filter { it.game.pkg !in used }.sortedByDescending { it.detected }.map { it.game }
    }
    @Synchronized fun setVisible(ctx: Context, pkg: String, visible: Boolean): Game? {
        val game = entries(ctx).find { it.game.pkg == pkg }?.game ?: return null
        val p = prefs(ctx)
        val exclude = hidden(ctx).toMutableSet()
        val added = p.getStringSet("custom_games",emptySet()).orEmpty().filterNot { it.startsWith("$pkg|") }.toMutableSet()
        if (visible) { added.add("$pkg|${game.name}"); exclude.remove(pkg) } else exclude.add(pkg)
        p.edit().putStringSet("custom_games",added).putStringSet("library_hidden",exclude).apply()
        return game
    }
}
