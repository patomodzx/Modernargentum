package com.argentum.tuner

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Exercise the actual native layout without activating a shell or contacting a network. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w820dp-h390dp-land")
class EdgePanelTest {
    private fun field(s:GameSpaceService,key:String) = s.javaClass.getDeclaredField(key).apply { isAccessible = true }.get(s)
    @Test fun leftAndRightRemainFlushAndDoNotCreateFullscreenInputWindows() {
        val control=Robolectric.buildService(GameSpaceService::class.java).create()
        val service=control.get()
        val prefs=service.getSharedPreferences("argentum_state",Context.MODE_PRIVATE)
        val params=field(service,"hp") as WindowManager.LayoutParams
        val move=service.javaClass.getDeclaredMethod("moveEdge").apply {isAccessible=true}
        for(side in 0..1){
            prefs.edit().putInt("gs_side",side).putInt("edge_y_pct",65).commit()
            move.invoke(service)
            assertEquals(0,params.x)
            assertEquals(if(side==1)Gravity.RIGHT else Gravity.LEFT,params.gravity and Gravity.HORIZONTAL_GRAVITY_MASK)
            assertTrue(params.y>=0 && params.y+params.height<=service.resources.displayMetrics.heightPixels)
            assertTrue(params.width<=service.dp(12) && params.height<=service.dp(76))
            assertTrue((params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)!=0)
            assertTrue((params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)!=0)
        }
        control.destroy()
    }
    @Test fun nativeTabsExposeActualToolsAndNoFictitiousFps() {
        val control=Robolectric.buildService(GameSpaceService::class.java).create()
        val service=control.get()
        val panel=service.javaClass.getDeclaredMethod("buildPanel").apply { isAccessible=true }.invoke(service) as View
        val all=mutableListOf<TextView>()
        fun visit(view:View){
            if(view is TextView)all.add(view)
            if(view is ViewGroup)for(i in 0 until view.childCount) visit(view.getChildAt(i))
        }
        visit(panel)
        val names=all.map { it.text.toString() }
        for(label in listOf("Atajos","Rendimiento","Diagnóstico","Plugins","Keymap","Mira","Máx. FPS","Restaurar","FPS","HZ")) assertTrue("Missing: $label",label in names)
        assertEquals("—",(field(service,"tFps") as TextView).text.toString())
        all.first { it.text=="Diagnóstico" }.performClick()
        assertEquals(2,field(service,"page"))
        control.destroy()
    }
}
