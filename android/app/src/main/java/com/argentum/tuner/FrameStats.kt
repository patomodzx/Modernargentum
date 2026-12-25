package com.argentum.tuner

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Pure functions over actual-present times. The first row of --latency is NOT an FPS sample. */
internal object FrameStats {
    fun layers(input: String, pkg: String): List<String> {
        if (!LabProfiles.validPackage(pkg) || pkg == LabProfiles.GENERAL) return emptyList()
        val matches = Regex("(?<![A-Za-z0-9_.])${Regex.escape(pkg)}(?![A-Za-z0-9_.])")
        return input.lineSequence().map { it.trim() }.filter { line ->
            line.length in 1..360 && matches.containsMatchIn(line) &&
                line.none { it.code < 32 || it == '\'' } &&
                !Regex("Splash Screen|Snapshot|InputSink|Starting Window|Wallpaper|Background for|dim layer|Transition Root|Task=", RegexOption.IGNORE_CASE).containsMatchIn(line)
        }.distinct().sortedByDescending { line ->
            (if (line.contains("SurfaceView", true)) 10 else 0) + (if (line.contains("BLAST", true)) 3 else 0) + (if ('/' in line) 1 else 0)
        }.take(5).toList()
    }
    private val spaces = Regex("\\s+")
    fun times(input: String, nowNs: Long): List<Long> {
        return input.lineSequence().mapNotNull { line ->
            val cols = line.trim().split(spaces)
            if (cols.size != 3 || cols[0].toLongOrNull() == null || cols[2].toLongOrNull() == null) return@mapNotNull null
            cols[1].toLongOrNull()?.takeIf { it > 0 && it <= nowNs && nowNs-it < 15_000_000_000L }
        }.distinct().sorted().toList()
    }
    fun summarize(ms:List<Double>, mode:String, pkg:String, date:Long): JSONObject? {
        val sorted = ms.filter { it.isFinite() && it > 0 }.sorted()
        if (sorted.size < 4) return null
        val mid = sorted[sorted.size/2]
        fun low(min:Int):Any = if (sorted.size < min) JSONObject.NULL else
            (1000.0/sorted.takeLast(ceil(sorted.size.toDouble()/min).toInt()).average()).roundToInt()
        fun compact(n:Double) = (n*100).roundToInt()/100.0
        val step = ceil(ms.size/72.0).toInt().coerceAtLeast(1)
        val series=ms.chunked(step).mapNotNull { block -> block.filter { it.isFinite() && it > 0 }.maxOrNull()?.let(::compact) }
        return JSONObject().put("fps",(1000/sorted.average()).roundToInt()).put("median",compact(mid))
            .put("low",low(100)).put("rare",low(1000)).put("peak",compact(sorted.last()))
            .put("stutters",sorted.count { it > mid*1.5 }).put("count",sorted.size)
            .put("time",sorted.sum().roundToInt()).put("series",JSONArray(series)).put("source","SurfaceFlinger")
            .put("pkg",pkg).put("mode",mode).put("date",date)
    }
}

internal class FrameWindow {
    private val intervals = java.util.ArrayDeque<Pair<Long,Double>>()
    private var last = 0L
    private var startAfter = 0L
    fun reset(after:Long=0) { intervals.clear(); last=0L; startAfter=after }
    fun push(stamps:List<Long>,nowNs:Long):Boolean {
        if (stamps.isEmpty() || nowNs-stamps.last() > 1_800_000_000L) return false
        val previous = last
        if (previous>0L && stamps.first()>previous && stamps.size>=110) {
            // Ring buffer wrapped while we were waiting. Do not call missing samples a stutter.
            last=0L
        }
        for (stamp in stamps) {
            if (stamp<=last || stamp<startAfter) continue
            if (last>0L) {
                val dt = (stamp-last)/1e6
                if (dt in 1.0..2000.0) intervals.add(stamp to dt)
                else if(dt>2000.0) intervals.clear()
            }
            last=stamp
        }
        while (intervals.isNotEmpty() && (nowNs-intervals.first.first>12_000_000_000L || intervals.size>4000)) intervals.removeFirst()
        return last>previous
    }
    fun samples(after:Long) = intervals.filter { it.first >= after }.map { it.second }
    fun fresh(nowNs:Long) = last>0L && nowNs-last<=1_800_000_000L
}
