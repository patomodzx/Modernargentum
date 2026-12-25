package com.argentum.tuner

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.PowerManager
import android.os.SystemClock

/** Shared foreground detection for automatic profiles and HUD-only sessions. */
internal object ForegroundGame {
    @Volatile private var last = ""
    private var checked = -2000L
    private var queried = 0L
    private val ignore = setOf("com.android.systemui", "android", "com.google.android.inputmethod.latin", "com.samsung.android.honeyboard")
    @Synchronized fun read(ctx: Context): String {
        val time = SystemClock.elapsedRealtime()
        if (!AutoService.hasUsage(ctx) || !(ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive) {
            last=""; queried=0L; return last
        }
        if (time-checked in 0..550) return last
        checked=time
        try {
            val um = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val from = if (queried==0L || now<queried) now-180_000 else maxOf(now-180_000,queried-100)
            val events = um.queryEvents(from, now)
            val row=UsageEvents.Event()
            var candidate:String?=null
            while(events.hasNextEvent()) {
                events.getNextEvent(row)
                if (row.eventType==UsageEvents.Event.ACTIVITY_RESUMED && row.packageName !in ignore) candidate = row.packageName
            }
            queried=now
            if(candidate!=null) last=if (GameLibrary.games(ctx).any { it.pkg==candidate }) candidate else ""
        } catch (_:Exception) { last=""; queried=0L }
        return last
    }
}
