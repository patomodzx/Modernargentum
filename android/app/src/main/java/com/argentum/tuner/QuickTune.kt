package com.argentum.tuner

import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

/** Compact X/Y editor in TURBO CORE. Touching a slider never launches a shell command. */
internal class QuickTune(
    private val ctx: GameSpaceService,
    private val accent: Int,
    private val pkg: String,
    private val full: () -> Unit,
) {
    val box = ctx.vbox().apply {
        setPadding(ctx.dp(12), ctx.dp(9), ctx.dp(12), ctx.dp(10))
        background = ctx.shape(Pal.surface2, 15f)
        visibility = View.GONE
    }
    var reveal: () -> Unit = {}
    private val main = Handler(Looper.getMainLooper())
    private var disposed = false
    private var busy = false
    private var generation = 0
    fun dispose() { disposed = true; generation++; main.removeCallbacksAndMessages(null) }
    private fun close() { generation++; box.visibility = View.GONE; box.removeAllViews() }
    private fun button(label: String, click: () -> Unit): TextView = with(ctx) {
        text(label, 12f, Pal.text, 2).apply {
            isClickable = true; gravity = Gravity.CENTER
            background = rippled(Pal.surface,12f)
            setPadding(dp(6),dp(12),dp(6),dp(12)); setOnClickListener { click() }
        }
    }
    fun toggle() {
        if (busy || disposed) return
        if (box.visibility == View.VISIBLE) { close(); return }
        box.visibility=View.VISIBLE
        refresh(null,false)
    }
    private fun refresh(draft: JSONObject?, undo:Boolean) {
        if (busy || disposed) return
        busy = true
        val token = ++generation
        box.removeAllViews()
        box.addView(ctx.text(if (draft == null) "Leyendo perfil…" else "Guardando…",13f,Pal.text2))
        Engine.io.execute {
            val result = runCatching {
                if (draft == null) LabProfiles.quick(ctx,pkg) else LabProfiles.applyQuick(ctx,pkg,draft,undo)
            }
            main.post {
                busy=false
                if (disposed || token != generation) return@post
                result.onSuccess { render(it,if (draft == null) "" else if (undo) "Versión anterior restaurada" else "Perfil guardado") }
                    .onFailure { fail(it.message ?: "No se pudo leer el perfil.") }
                reveal()
            }
        }
    }
    private fun fail(reason:String) {
        box.removeAllViews()
        box.addView(ctx.text(reason.take(98),12f,Pal.warn))
        box.addView(button("Abrir Panel gamer",full))
        box.addView(button("Cerrar") { close() })
    }
    private fun render(row: JSONObject, message: String) = with(ctx) {
        val config = row.getJSONObject("config")
        if (config.getBoolean("locked")) { fail("Desbloquea las coordenadas en el editor.");return@with }
        val linked=config.getBoolean("linked")
        val state = if (linked) " · vinculados" else ""
        val title = row.getJSONObject("game").getString("name")
        box.removeAllViews()
        val head = hbox()
        head.addView(text(title.take(24)+state,12f,Pal.text,2),lp(0,WRAP,1f))
        head.addView(button("×"){ close() },lp(dp(38),dp(38)))
        box.addView(head)
        val status = text(message.ifBlank { if (config.getBoolean("enabled")) "Guarda para actualizar el perfil." else "Motor apagado · solo se guardan los valores." },11.5f,Pal.text2)
        val seek = HashMap<String,SeekBar>()
        val values = HashMap<String,TextView>()
        fun display(key:String) {
            val value=config.getDouble(key)
            values[key]?.text=if (key=="lift") "${value.toInt()} %" else String.format(Locale.ROOT,"%.2f×",value)
        }
        val apply=button("Guardar") { refresh(row,false) }
        apply.setTextColor(accent);apply.isEnabled=false;apply.alpha=.45f
        for ((key,label) in listOf("mx" to "Eje X", "my" to "Eje Y", "lift" to "Elevación")) {
            val line=hbox(); val axis=key!="lift"
            line.addView(text(label,11.5f,Pal.text2,1),lp(dp(59),WRAP))
            val bar=SeekBar(ctx).apply {
                max=if(axis)150 else 100
                progress=if(axis)((config.getDouble(key)-.5)*20).roundToInt() else config.getInt(key)
                contentDescription=label;progressTintList=ColorStateList.valueOf(accent);thumbTintList=ColorStateList.valueOf(accent)
                setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(b:SeekBar?,n:Int,user:Boolean) {
                        if (!user) return
                        val v=if(axis)(n+10)/20.0 else n.toDouble()
                        config.put(key,v); display(key)
                        if (axis && linked) {
                            val mate=if(key=="mx")"my" else "mx"
                            config.put(mate,v);seek[mate]?.progress=n;display(mate)
                        }
                        apply.isEnabled=true;apply.alpha=1f;status.text="Cambios sin guardar"
                    }
                    override fun onStartTrackingTouch(b:SeekBar?) {}
                    override fun onStopTrackingTouch(b:SeekBar?) {}
                })
            }
            val value=text("",12f,Pal.text,2).apply { gravity=Gravity.END }
            seek[key]=bar;values[key]=value;display(key)
            line.addView(bar,lp(0,dp(41),1f));line.addView(value,lp(dp(47),WRAP)); box.addView(line)
        }
        box.addView(status,lp(t=dp(2),b=dp(10)))
        val actions=hbox()
        if (row.optBoolean("canRollback")) actions.addView(button("Deshacer"){refresh(row,true)},lp(0,WRAP,1f,r=dp(7)))
        actions.addView(apply,lp(0,WRAP,1f)); box.addView(actions)
    }
}
