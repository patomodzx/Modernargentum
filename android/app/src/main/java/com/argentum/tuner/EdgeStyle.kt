package com.argentum.tuner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.view.View
import kotlin.math.max
import org.json.JSONObject

/** Square on the screen boundary, rounded only on the inward side. */
internal fun Context.docked(right:Boolean,fill:Int,radius:Float,stroke:Int=0) = GradientDrawable().apply {
    val r=dpf(radius)
    cornerRadii=if(right)floatArrayOf(r,r,0f,0f,0f,0f,r,r) else floatArrayOf(0f,0f,r,r,r,r,0f,0f)
    setColor(fill);if(stroke!=0)setStroke(dp(1),stroke)
}
internal class EdgeGrip(context:Context) : View(context) {
    private val line=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.WHITE;strokeWidth=context.dpf(1.5f);strokeCap=Paint.Cap.ROUND;style=Paint.Style.STROKE }
    private val path=Path()
    var dockRight=true
    fun adapt(right:Boolean,accent:Int) { dockRight=right; background=context.docked(right,accent,7f); invalidate() }
    override fun onDraw(canvas:Canvas) {
        val x=width*.5f; val y=height*.5f;val d=if(dockRight)1f else -1f
        path.reset();path.moveTo(x+context.dpf(1.5f)*d,y-context.dpf(5f));path.lineTo(x-context.dpf(1.5f)*d,y);path.lineTo(x+context.dpf(1.5f)*d,y+context.dpf(5f))
        canvas.drawPath(path,line)
    }
    override fun performClick():Boolean { super.performClick();return true }
}
internal class FramePlot(context:Context):View(context) {
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val line=Path()
    private var values=doubleArrayOf()
    fun update(row:JSONObject?) {
        val samples=row?.optJSONArray("series")
        values=DoubleArray(samples?.length()?:0){samples!!.optDouble(it)}
        contentDescription=if(row==null)"Sin datos de juego" else "Tiempo de cuadro · ${row.optDouble("median")} milisegundos"
        invalidate()
    }
    override fun onDraw(canvas:Canvas) {
        val w=width.toFloat();val h=height.toFloat()
        p.strokeWidth=context.dpf(1f);p.color=Pal.outline
        for(i in 1..3) canvas.drawLine(0f,h*i/4,w,h*i/4,p)
        if(values.size<2)return
        val top=max(33.33,values.maxOrNull()?:0.0)
        p.color=Pal.accent;p.strokeWidth=context.dpf(1.8f);p.style=Paint.Style.STROKE;p.strokeJoin=Paint.Join.ROUND
        line.reset()
        values.forEachIndexed { i,v->
            val x=w*i/(values.size-1);val y=h-(v/top*.9*h).toFloat()
            if(i==0)line.moveTo(x,y) else line.lineTo(x,y)
        }
        canvas.drawPath(line,p)
    }
}
