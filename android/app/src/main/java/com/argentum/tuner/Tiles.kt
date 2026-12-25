package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Mosaicos de Ajustes rápidos (barra de notificaciones).

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast

@androidx.annotation.RequiresApi(24)
abstract class BaseTile : TileService() {
    abstract fun isOn(): Boolean
    abstract fun toggle()
    abstract val action: String

    override fun onStartListening() { refresh() }
    override fun onClick() {
        try { toggle() } catch (_: Exception) { openApp() }
        refresh()
    }
    protected fun refresh() { qsTile?.let { it.state = if (isOn()) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE; it.updateTile() } }

    // PendingIntent is available only on 34+. The Intent overload remains required on 24–33.
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    protected fun openApp() {
        val i = Intent(this, MainActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        else startActivityAndCollapse(i)
    }

    protected fun overlayGuard(): Boolean {
        Engine.init(this)
        if (!Engine.overlayOk()) { Toast.makeText(this, "Activa «Mostrar sobre otras apps» en ARGENTUM", Toast.LENGTH_LONG).show(); openApp(); return false }
        return true
    }
    protected fun startFgService(cls: Class<*>) {
        val i = Intent(this, cls)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
    }
}

@androidx.annotation.RequiresApi(24)
class GameSpaceTile : BaseTile() {
    override val action = "com.argentum.tuner.GAMESPACE"
    override fun isOn() = GameSpaceService.running
    override fun toggle() { if (isOn()) stopService(Intent(this, GameSpaceService::class.java)) else if (overlayGuard()) startFgService(GameSpaceService::class.java) }
}

@androidx.annotation.RequiresApi(24)
class CrosshairTile : BaseTile() {
    override val action = "com.argentum.tuner.CROSSHAIR"
    override fun isOn() = CrosshairService.running
    override fun toggle() { if (isOn()) stopService(Intent(this, CrosshairService::class.java)) else if (overlayGuard()) startFgService(CrosshairService::class.java) }
}

@androidx.annotation.RequiresApi(24)
class OptimizeTile : BaseTile() {
    override val action = "com.argentum.tuner.OPTIMIZE"
    override fun isOn() = false
    override fun toggle() {
        Engine.init(this)
        val hz = Engine.prefs.getInt("hz", 60)
        Toast.makeText(this, "Optimizando…", Toast.LENGTH_SHORT).show()
        Engine.io.execute {
            val n = Engine.killAll()
            val r = Engine.applyDesired(Catalog.profiles[1].ids, hz)
            android.os.Handler(mainLooper).post {
                Toast.makeText(this, if (r.needShell) "Falta conectar el motor en ARGENTUM" else "Listo · $n solicitudes · ${r.changed.size} ajustes", Toast.LENGTH_LONG).show()
            }
        }
    }
}
