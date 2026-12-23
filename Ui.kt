package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Sistema de diseño: todo redondeado, tipografía legible, acento elegible.

import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.Window
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object Pal {
    var accent: Int = Color.parseColor("#3DDC84")
    val bg = Color.parseColor("#0E0F13")
    val surface = Color.parseColor("#171920")
    val surface2 = Color.parseColor("#20232C")
    val outline = Color.parseColor("#2E313C")
    val text = Color.parseColor("#F1F2F6")
    val text2 = Color.parseColor("#AEB1BE")
    val text3 = Color.parseColor("#7D8090")
    val ok = Color.parseColor("#3DDC84")
    val warn = Color.parseColor("#F5C542")
    val bad = Color.parseColor("#FF6B57")

    val themes = listOf(
        "Menta" to "#3DDC84", "Violeta" to "#B38CFF", "Plata" to "#D5D8E0",
        "Azul" to "#6CB6FF", "Coral" to "#FF7A66", "Ámbar" to "#FFC857",
    )

    private fun lum(c: Int) = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0
    fun onAccent(): Int = if (lum(accent) > 0.42) Color.parseColor("#07140C") else Color.WHITE
    fun soft(alpha: Int = 44): Int = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
}

const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density

fun Context.shape(color: Int, radiusDp: Float, strokeColor: Int = 0, strokeDp: Float = 0f): GradientDrawable =
    GradientDrawable().apply {
        setColor(color)
        cornerRadius = dpf(radiusDp)
        if (strokeDp > 0f) setStroke((strokeDp * resources.displayMetrics.density).toInt().coerceAtLeast(1), strokeColor)
    }

fun Context.rippled(color: Int, radiusDp: Float, strokeColor: Int = 0, strokeDp: Float = 0f): Drawable =
    RippleDrawable(
        ColorStateList.valueOf(Color.argb(55, 255, 255, 255)),
        shape(color, radiusDp, strokeColor, strokeDp),
        shape(Color.WHITE, radiusDp),
    )

fun lp(w: Int = MATCH, h: Int = WRAP, weight: Float = 0f, l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(w, h, weight).apply { setMargins(l, t, r, b) }

fun Context.text(s: CharSequence, sp: Float = 14f, color: Int = Pal.text, weight: Int = 0): TextView = TextView(this).apply {
    text = s
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
    setTextColor(color)
    typeface = when (weight) {
        2 -> Typeface.DEFAULT_BOLD
        1 -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
        else -> Typeface.DEFAULT
    }
}

fun Context.mono(s: CharSequence, sp: Float = 11.5f, color: Int = Pal.text2): TextView = TextView(this).apply {
    text = s
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
    setTextColor(color)
    typeface = Typeface.MONOSPACE
}

fun Context.vbox(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
fun Context.hbox(center: Boolean = true): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    if (center) gravity = Gravity.CENTER_VERTICAL
}

fun Context.space(hDp: Int = 0, wDp: Int = 0): View = View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(wDp), dp(hDp)) }

fun Context.card(padDp: Int = 18, color: Int = Pal.surface, radius: Float = 28f): LinearLayout = vbox().apply {
    background = shape(color, radius)
    setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp))
    layoutParams = lp(b = dp(12))
}

fun Context.sectionTitle(s: String): TextView = text(s, 14f, Pal.text2, 1).apply {
    setPadding(dp(6), dp(8), 0, dp(8))
}

fun Context.icon(res: Int, sizeDp: Int = 24, tint: Int = Pal.text): ImageView = ImageView(this).apply {
    setImageResource(res)
    setColorFilter(tint)
    layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
}

fun View.roundClip(radiusDp: Float) {
    val r = context.dpf(radiusDp)
    outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) { outline.setRoundRect(0, 0, view.width, view.height, r) }
    }
    clipToOutline = true
}

enum class BtnStyle { FILLED, TONAL, OUTLINE, GHOST, DANGER }

fun Context.button(label: String, style: BtnStyle = BtnStyle.TONAL, heightDp: Int = 52, sp: Number = 15, onClick: () -> Unit): TextView {
    val h = heightDp
    val r = h / 2f
    return TextView(this).apply {
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp.toFloat())
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        gravity = Gravity.CENTER
        minHeight = dp(h)
        setPadding(dp(20), 0, dp(20), 0)
        isClickable = true
        isFocusable = true
        when (style) {
            BtnStyle.FILLED -> { background = rippled(Pal.accent, r); setTextColor(Pal.onAccent()) }
            BtnStyle.TONAL -> { background = rippled(Pal.soft(46), r); setTextColor(Pal.accent) }
            BtnStyle.OUTLINE -> { background = rippled(Color.TRANSPARENT, r, Pal.outline, 1.4f); setTextColor(Pal.text) }
            BtnStyle.GHOST -> { background = rippled(Pal.surface2, r); setTextColor(Pal.text2) }
            BtnStyle.DANGER -> { background = rippled(Color.argb(40, 255, 107, 87), r); setTextColor(Pal.bad) }
        }
        layoutParams = lp(h = dp(h))
        setOnClickListener { onClick() }
    }
}

fun Context.chip(label: String, selected: Boolean, onClick: () -> Unit): TextView = TextView(this).apply {
    text = label
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
    gravity = Gravity.CENTER
    minHeight = dp(46)
    setPadding(dp(8), 0, dp(8), 0)
    isClickable = true
    isFocusable = true
    styleChip(this, selected)
    setOnClickListener { onClick() }
}

fun Context.styleChip(v: TextView, selected: Boolean) {
    if (selected) {
        v.background = rippled(Pal.soft(52), 23f, Pal.accent, 1.6f)
        v.setTextColor(Pal.accent)
        v.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    } else {
        v.background = rippled(Pal.surface2, 23f, Pal.outline, 1.2f)
        v.setTextColor(Pal.text2)
        v.typeface = Typeface.DEFAULT
    }
}

/** Rejilla de chips seleccionables: perRow columnas, anchura igual. */
fun Context.chipGrid(options: List<String>, selected: Int, perRow: Int, onSelect: (Int) -> Unit): LinearLayout {
    val col = vbox()
    val chips = ArrayList<TextView>()
    var row: LinearLayout? = null
    for ((i, label) in options.withIndex()) {
        if (i % perRow == 0) {
            row = hbox().apply { layoutParams = lp(b = dp(8)) }
            col.addView(row)
        }
        val c = chip(label, i == selected) {
            for ((j, v) in chips.withIndex()) styleChip(v, j == i)
            onSelect(i)
        }
        c.layoutParams = lp(0, dp(46), 1f, r = if (i % perRow == perRow - 1) 0 else dp(8))
        chips += c
        row!!.addView(c)
    }
    // rellena la última fila con huecos para que los chips no se estiren
    val rem = options.size % perRow
    if (rem != 0) for (k in rem until perRow) row!!.addView(View(this).apply { layoutParams = lp(0, dp(46), 1f, r = if (k == perRow - 1) 0 else dp(8)) })
    return col
}

/** Fila con título + descripción + interruptor. */
fun Context.toggleRow(title: String, desc: String?, checked: Boolean, onChange: (Boolean) -> Unit): Pair<LinearLayout, Toggle> {
    val row = hbox().apply { setPadding(0, dp(12), 0, dp(12)) }
    val col = vbox()
    col.addView(text(title, 15.5f, Pal.text, 1))
    if (desc != null) col.addView(text(desc, 12.5f, Pal.text3).apply { setPadding(0, dp(3), 0, 0) })
    row.addView(col, lp(0, WRAP, 1f, r = dp(14)))
    val t = Toggle(this)
    t.setCheckedSilently(checked)
    t.onChange = onChange
    row.addView(t)
    return row to t
}

class Toggle(ctx: Context) : View(ctx) {
    var onChange: ((Boolean) -> Unit)? = null
    var checked = false
        private set
    private var t = 0f
    private val track = Paint(Paint.ANTI_ALIAS_FLAG)
    private val thumb = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var anim: ValueAnimator? = null

    init {
        layoutParams = LinearLayout.LayoutParams(ctx.dp(54), ctx.dp(32))
        isClickable = true
        isFocusable = true
        setOnClickListener { setChecked(!checked, true) }
    }

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(context.dp(54), context.dp(32))

    fun setCheckedSilently(v: Boolean) { anim?.cancel(); checked = v; t = if (v) 1f else 0f; invalidate() }

    fun setChecked(v: Boolean, notify: Boolean) {
        if (v == checked) return
        checked = v
        anim?.cancel()
        anim = ValueAnimator.ofFloat(t, if (v) 1f else 0f).apply {
            duration = 180
            interpolator = DecelerateInterpolator()
            addUpdateListener { t = it.animatedValue as Float; invalidate() }
            start()
        }
        if (notify) onChange?.invoke(v)
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        track.color = blend(Pal.outline, Pal.accent, t)
        rect.set(0f, h * 0.06f, w, h * 0.94f)
        c.drawRoundRect(rect, h, h, track)
        val pad = context.dpf(4f)
        val r = h * 0.94f / 2f - pad
        val cx = pad + r + (w - 2 * pad - 2 * r) * t + 0f
        thumb.color = blend(Pal.text2, Pal.onAccent(), t).let { if (t > 0.5f) Color.WHITE else Pal.text2 }
        c.drawCircle(cx, h / 2f, r, thumb)
    }

    private fun blend(a: Int, b: Int, f: Float): Int {
        val inv = 1f - f
        return Color.argb(
            (Color.alpha(a) * inv + Color.alpha(b) * f).toInt(),
            (Color.red(a) * inv + Color.red(b) * f).toInt(),
            (Color.green(a) * inv + Color.green(b) * f).toInt(),
            (Color.blue(a) * inv + Color.blue(b) * f).toInt(),
        )
    }
}

/** Anillo de ticks estilo VOID con un valor en el centro. */
class RingGauge(ctx: Context, private val value: String, private val unit: String, private val fraction: Float) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    override fun onDraw(c: Canvas) {
        val cx = width / 2f; val cy = height / 2f
        val rOut = minOf(cx, cy) - context.dpf(4f)
        val rIn = rOut - context.dpf(8f)
        p.strokeWidth = context.dpf(3.2f)
        val n = 34
        val activeTicks = (fraction.coerceIn(0f, 1f) * n).toInt()
        for (i in 0 until n) {
            val ang = Math.toRadians(135.0 + i * (270.0 / (n - 1)))
            p.color = if (i < activeTicks) Pal.accent else Pal.outline
            c.drawLine(
                (cx + rIn * Math.cos(ang)).toFloat(), (cy + rIn * Math.sin(ang)).toFloat(),
                (cx + rOut * Math.cos(ang)).toFloat(), (cy + rOut * Math.sin(ang)).toFloat(), p,
            )
        }
        tp.color = Pal.text
        tp.typeface = Typeface.DEFAULT_BOLD
        tp.textSize = context.dpf(30f)
        c.drawText(value, cx, cy + context.dpf(6f), tp)
        tp.color = Pal.text3
        tp.typeface = Typeface.DEFAULT
        tp.textSize = context.dpf(12f)
        c.drawText(unit, cx, cy + context.dpf(26f), tp)
    }
}

class MaxHeightScroll(ctx: Context, private val maxH: Int) : ScrollView(ctx) {
    override fun onMeasure(w: Int, h: Int) {
        super.onMeasure(w, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST))
    }
}

/** Hoja inferior redondeada con cuerpo desplazable y pie fijo. */
class Sheet(private val act: Activity, title: String, subtitle: String? = null) {
    val body: LinearLayout = act.vbox().apply { setPadding(act.dp(20), act.dp(4), act.dp(20), act.dp(12)) }
    private val dialog = Dialog(act)
    private val container = act.vbox()
    private var footer: View? = null

    init {
        val screenH = act.resources.displayMetrics.heightPixels
        container.background = GradientDrawable().apply {
            setColor(Pal.surface)
            val r = act.dpf(32f)
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }
        val handle = View(act).apply {
            background = act.shape(Pal.outline, 3f)
            layoutParams = lp(act.dp(44), act.dp(5), l = 0, t = act.dp(10), b = act.dp(12)).apply { gravity = Gravity.CENTER_HORIZONTAL }
        }
        container.addView(handle)
        val head = act.vbox().apply { setPadding(act.dp(24), 0, act.dp(24), act.dp(12)) }
        head.addView(act.text(title, 22f, Pal.text, 2))
        if (subtitle != null) head.addView(act.text(subtitle, 13.5f, Pal.text2).apply { setPadding(0, act.dp(4), 0, 0) })
        container.addView(head)
        val scroll = MaxHeightScroll(act, (screenH * 0.66f).toInt()).apply { isVerticalScrollBarEnabled = false }
        scroll.addView(body)
        container.addView(scroll)
    }

    fun footer(v: View): Sheet {
        footer = v
        return this
    }

    fun show(): Sheet {
        footer?.let { f ->
            val wrap = act.hbox().apply { setPadding(act.dp(20), act.dp(10), act.dp(20), act.dp(22)) }
            if (f.parent != null) (f.parent as ViewGroup).removeView(f)
            wrap.addView(f, lp(MATCH, WRAP))
            container.addView(wrap)
        }
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(container)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            setLayout(MATCH, WRAP)
            setGravity(Gravity.BOTTOM)
            setDimAmount(0.62f)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
        dialog.setCanceledOnTouchOutside(true)
        container.translationY = act.dp(520).toFloat()
        dialog.show()
        container.animate().translationY(0f).setDuration(260).setInterpolator(DecelerateInterpolator()).start()
        return this
    }

    fun dismiss() { try { dialog.dismiss() } catch (_: Exception) {} }
    val isShowing: Boolean get() = dialog.isShowing
}
