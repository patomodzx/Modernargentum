package com.argentum.tuner

// ARGENTUM by PatoModzX · Team ModzX — Todos los derechos reservados.
// Game Space: pestaña lateral que se despliega en un panel (inspirado en las barras de juego de los móviles gamer).

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

fun Service.startFg(id: Int, channelId: String, channelName: String, title: String, text: String) {
    if (Build.VERSION.SDK_INT >= 26) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_LOW))
    }
    @Suppress("DEPRECATION")
    val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId) else Notification.Builder(this)
    val n = b.setSmallIcon(R.drawable.ic_bolt).setContentTitle(title).setContentText(text).setOngoing(true).build()
    if (Build.VERSION.SDK_INT >= 34) startForeground(id, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(id, n)
}

fun overlayType(): Int =
    if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

class GameSpaceService : Service() {
    companion object {
        @Volatile var running = false
        @Volatile var updatePosition:(()->Unit)?=null
        @Volatile var panelVisible = false; private set
    }

    private lateinit var wm: WindowManager
    private val main = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("argentum_state", MODE_PRIVATE) }

    private var handle: View? = null
    private lateinit var hp: WindowManager.LayoutParams
    private var panel: View? = null
    private var guide: KeyGuide? = null
    private var guidedPackage = ""
    private var quickState: TextView? = null
    private var tuning: QuickTune? = null
    private var reading = false
    private var rateBusy = false
    private var resolutionBusy = false
    private var audioBusy=false
    private var focusBusy=false
    private val hide = Runnable { removeGuide() }
    private lateinit var pp: WindowManager.LayoutParams
    private var open = false
    private val right get() = prefs.getInt("gs_side", 1) == 1
    private val startMs = SystemClock.elapsedRealtime()

    private var page=0
    private var tHz:TextView?=null
    private var tail:TextView?=null
    private var netLine:TextView?=null
    private var plot:FramePlot?=null
    private var lastTitle=""
    private var title:TextView?=null
    private var reconnecting=false
    private var tuningProfile=false
    private var previousFilter:Int?=null
    private val reduced get() = prefs.getBoolean("look_calm",false) || SessionPower.quiet || SessionPower.light || isDnd()
    private lateinit var tPing: TextView; private lateinit var tFps: TextView; private lateinit var tTemp: TextView; private lateinit var tRam: TextView; private lateinit var tBat: TextView; private lateinit var tTime: TextView
    private val perfSeg = ArrayList<TextView>()
    private val tileLabels = HashMap<String, TextView>()
    private val tileBoxes = HashMap<String, View>()

    // estados de mosaicos
    private var timerLeft = 0; private var timerIdx = 0; private val timerSteps = intArrayOf(0, 30, 45, 60, 90)
    private var hzList: List<Int> = emptyList(); private var hzIdx = 0
    private val resSteps = intArrayOf(100, 90, 80, 70, 60); private var resIdx = 0
    private var restReminded = false
    private val multSteps = doubleArrayOf(.5, 1.0, 1.25, 1.5, 2.0, 3.0, 5.0, 8.0); private var multIdx = 3
    private val satSteps = intArrayOf(100, 130, 160, 190); private var satIdx = 0
    private var audioIdx = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        Engine.init(this)
        startFg(4121, "argentum_gamespace", "ARGENTUM Game Space", "ARGENTUM · Game Space", "Desliza desde el borde para abrir el panel")
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        hzList = try {
            @Suppress("DEPRECATION") wm.defaultDisplay.supportedModes.map { Math.round(it.refreshRate) }.distinct().sorted()
        } catch (_: Exception) { listOf(60) }
        hzIdx = (hzList.size - 1).coerceAtLeast(0)
        Pal.accent=runCatching { Color.parseColor(prefs.getString("accent","#8B5CF6")) }.getOrDefault(Pal.accent)
        buildHandle()
        updatePosition={main.post { moveEdge() }}
        main.postDelayed(tick, 1000)
    }

    private val NEON get() = Pal.accent
    private fun soft(a:Int)=Color.argb(a,Color.red(NEON),Color.green(NEON),Color.blue(NEON))
    private fun neonTile(on:Boolean)=rippled(if(on)soft(54) else Pal.surface2,12f,if(on)soft(156) else Pal.outline,1f)
    private fun localize(v: View) {
        val lang = java.util.Locale.getDefault().language
        if (lang == "es") return
        if (v is TextView) WORDS[v.text.toString()]?.let { v.text = if (lang == "pt") it.second else it.first }
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) localize(v.getChildAt(i))
    }

    private fun lab(page: String) {
        val game = AutoService.activeGame
        closePanel()
        try { LabActivity.open(this,page,game) } catch (_: Exception) { toast("Abre Juegos → Táctil en ARGENTUM") }
    }
    private fun removeGuide() {
        main.removeCallbacks(hide)
        guide?.let { runCatching { wm.removeView(it) } }
        guide = null; guidedPackage = ""
        if (open) setTileOn("guide", false)
    }
    private fun toggleGuide() {
        if (guide != null) { removeGuide(); return }
        val pkg = AutoService.activeGame
        if (pkg.isEmpty()) { toast("Abre un juego con el modo automático activo para usar su guía"); return }
        if (CrosshairService.running) { toast("Apaga la mira para no superponer las dos capas"); return }
        closePanel()
        Engine.io.execute {
            val data = runCatching { LabProfiles.guideKeys(this,pkg) }.getOrNull()
            main.post {
                if (!running || AutoService.activeGame != pkg || CrosshairService.running || guide != null) return@post
                if (data == null || data.length() == 0) { toast("Añade teclas en el editor de keymap"); return@post }
                val v = KeyGuide(this,data)
                try {
                    wm.addView(v,guideParams()); guide = v; guidedPackage = pkg
                    main.postDelayed(hide,12000)
                } catch (_: Exception) { toast("No se pudo mostrar la guía") }
            }
        }
    }

    private fun moveEdge() {
        val v=handle as? EdgeGrip ?:return
        val max=(resources.displayMetrics.heightPixels-hp.height).coerceAtLeast(1)
        val y=if(prefs.contains("edge_y_pct"))max*prefs.getInt("edge_y_pct",36)/100 else prefs.getInt("gs_y",max*36/100)
        val g=if(right)Gravity.RIGHT else Gravity.LEFT
        hp.y=y.coerceIn(0,max);hp.x=0;hp.gravity=Gravity.TOP or g;v.adapt(right,NEON)
        runCatching {wm.updateViewLayout(v,hp)}
        panel?.let { view ->
            pp.gravity=Gravity.CENTER_VERTICAL or g;pp.x=0
            view.background=docked(right,Color.argb(251,17,17,24),21f,Pal.outline)
            runCatching { wm.updateViewLayout(view,pp) }
        }
    }
    override fun onConfigurationChanged(newConfig:android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if(open) closePanel()
        main.post { moveEdge() }
    }
    private fun buildHandle() {
        val v = EdgeGrip(this).apply { alpha=.89f;contentDescription="Abrir Game Space";isClickable=true;setOnClickListener { openPanel() } }
        hp = WindowManager.LayoutParams(dp(10),dp(74),overlayType(),WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT)
        hp.gravity=Gravity.TOP or if(right)Gravity.RIGHT else Gravity.LEFT;hp.x=0
        var start=0;var sy=0f;var sx=0f;var drag=false;var entered=false
        v.setOnTouchListener { _,e->
            val dy=e.rawY-sy;val dx=if(right)sx-e.rawX else e.rawX-sx
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{ start=hp.y;sy=e.rawY;sx=e.rawX;drag=false;entered=false;v.alpha=1f }
                MotionEvent.ACTION_MOVE->{
                    if(!drag && !entered && dx>dp(22) && dx>kotlin.math.abs(dy)) { entered=true; v.performClick() }
                    if(!entered && kotlin.math.abs(dy)>dp(9)) {
                        drag=true;hp.y=(start+dy).toInt().coerceIn(0,(resources.displayMetrics.heightPixels-hp.height).coerceAtLeast(0));hp.x=0
                        runCatching{wm.updateViewLayout(v,hp)}
                    }
                }
                MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
                    v.alpha=.89f
                    if(drag) {
                        val y=(100*hp.y/(resources.displayMetrics.heightPixels-hp.height).coerceAtLeast(1)).coerceIn(5,95)
                        prefs.edit().putInt("edge_y_pct",y).apply();moveEdge()
                    } else if(!entered && e.actionMasked==MotionEvent.ACTION_UP && !prefs.getBoolean("gs_swipe",true) && !SessionPower.edgeGuard)v.performClick()
                }
            };true
        }
        handle=v
        try {wm.addView(v,hp);moveEdge()}catch(_:Exception){stopSelf()}
    }

    // ── panel ──────────────────────────────────────────────────────
    private fun chipStat(label: String): Pair<LinearLayout, TextView> {
        val box = vbox().apply { setPadding(0,dp(8),0,dp(8));gravity=Gravity.CENTER_HORIZONTAL }
        val v = text("—", 16f, if(label=="FPS")Pal.ok else Pal.text, 2)
        box.addView(v); box.addView(text(label, 9.5f, Pal.text2))
        return box to v
    }

    private fun tile(key: String, iconRes: Int, label: String, on: Boolean = false, onClick: () -> Unit): View {
        val box = vbox().apply {
            gravity = Gravity.CENTER
            setPadding(dp(2),dp(9),dp(2),dp(8))
            background = neonTile(on)
            isClickable = true
            setOnClickListener { onClick() }
        }
        box.addView(icon(iconRes, 21, if (on) NEON else Pal.text))
        val l = text(label, 10.5f, if (on) NEON else Pal.text2, 1).apply { gravity = Gravity.CENTER; setPadding(0, dp(5), 0, 0); maxLines = 1 }
        box.addView(l)
        tileLabels[key] = l; tileBoxes[key] = box
        return box
    }

    private fun setTileOn(key: String, on: Boolean, label: String? = null) {
        val box = tileBoxes[key] ?: return; val l = tileLabels[key] ?: return
        box.background = neonTile(on)
        l.setTextColor(if (on) NEON else Pal.text2)
        (box as LinearLayout).getChildAt(0).let { (it as android.widget.ImageView).setColorFilter(if (on) NEON else Pal.text) }
        if (label != null) l.text = label
    }

    private fun slider(iconRes: Int, max: Int, start: Int, onChange: (Int, Boolean) -> Unit): View {
        val row = hbox().apply { setPadding(0, dp(4), 0, dp(4)) }
        row.addView(icon(iconRes, 20, Pal.text2).apply { layoutParams = lp(dp(20), dp(20), r = dp(10)) })
        val sb = SeekBar(this).apply {
            this.max = max; progress = start
            progressTintList = ColorStateList.valueOf(NEON); thumbTintList = ColorStateList.valueOf(NEON)
            progressBackgroundTintList = ColorStateList.valueOf(Pal.outline)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { if (user) onChange(p, false) }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { onChange(s?.progress ?: 0, true) }
            })
        }
        row.addView(sb, lp(0, WRAP, 1f))
        return row
    }

    private fun control(label:String, action:()->Unit) = text(label,12f,Pal.text,1).apply {
        gravity=Gravity.CENTER;isClickable=true;setPadding(dp(5),dp(10),dp(5),dp(10));background=rippled(Pal.surface2,11f)
        setOnClickListener { action() }
    }
    private fun buildPanel():View {
        perfSeg.clear();tileLabels.clear();tileBoxes.clear();tuning?.dispose()
        val root=vbox().apply {setPadding(dp(15),dp(14),dp(15),dp(12))}
        val head=hbox()
        head.addView(icon(R.drawable.ic_bolt,23,NEON),lp(dp(24),dp(24),r=dp(8)))
        val caption=vbox()
        title=text("GAME SPACE",14f,Pal.text,2).apply{letterSpacing=.05f;maxLines=1};caption.addView(title)
        tTime=text("TURBO CORE",10.5f,Pal.text2,1);caption.addView(tTime)
        var anchorX=0f;var anchorY=0f
        caption.setOnTouchListener { _,e ->
            if(e.actionMasked==MotionEvent.ACTION_DOWN) {anchorX=e.rawX;anchorY=e.rawY}
            if(e.actionMasked==MotionEvent.ACTION_UP) {
                val dx=(e.rawX-anchorX)*(if(right)1 else -1)
                if(dx>dp(42) && dx>kotlin.math.abs(e.rawY-anchorY))closePanel()
            }
            true
        }
        head.addView(caption,lp(0,WRAP,1f))
        head.addView(control("⇄"){prefs.edit().putInt("gs_side",if(this@GameSpaceService.right)0 else 1).apply();moveEdge()}.apply { contentDescription="Cambiar de borde";textSize=18f },lp(dp(39),dp(38),r=dp(8)))
        head.addView(control("×"){closePanel()}.apply { contentDescription="Cerrar";textSize=18f },lp(dp(39),dp(38)))
        root.addView(head,lp(b=dp(12)))
        val stats=hbox(false).apply { background=shape(Color.argb(245,27,27,36),13f) }
        val chips=listOf("FPS","HZ","PING","BAT °C","RAM %","BAT %").map { chipStat(it) }
        tFps=chips[0].second;tHz=chips[1].second;tPing=chips[2].second;tTemp=chips[3].second;tRam=chips[4].second;tBat=chips[5].second
        for(chip in chips)stats.addView(chip.first,lp(0,WRAP,1f))
        root.addView(stats,lp(b=dp(9)))
        val nav=hbox()
        val pager=android.widget.FrameLayout(this)
        val panes=List(3){vbox().also{v->pager.addView(v)}}
        val buttons=mutableListOf<TextView>()
        fun select(which:Int) {
            page=which
            for((i,view) in panes.withIndex())view.visibility=if (which==i)View.VISIBLE else View.GONE
            for((i,view) in buttons.withIndex()) {
                view.setTextColor(if(i==which)Pal.text else Pal.text2)
                view.background=if(which==i) shape(soft(60),10f,soft(125),1f) else null
            }
        }
        listOf("Atajos","Rendimiento","Diagnóstico").forEachIndexed { i,name->
            val b=control(name){select(i)};buttons+=b;nav.addView(b,lp(0,dp(36),1f))
        }
        root.addView(nav,lp(b=dp(10)))
        val quick=QuickTune(this,NEON,AutoService.activeGame){lab("panel")};tuning=quick
        fun tiles(box:LinearLayout,items:List<View>) {
            items.chunked(4).forEach { batch->val row=hbox(false);box.addView(row,lp(b=dp(7)))
                batch.forEachIndexed { i,v->row.addView(v,lp(0,WRAP,1f,r=if(i<3)dp(7) else 0)) }
            }
        }
        val instant=panes[0];instant.addView(quick.box)
        val active=LabProfiles.bound(this,AutoService.activeGame)
        val global=TouchEngine.config(this).optDouble("mx",3.0)
        multIdx=multSteps.indexOfFirst{it>=global-.01}.let{if(it<0)multSteps.size-1 else it}
        audioIdx=prefs.getInt("audio_preset",0).coerceIn(0,3)
        tiles(instant,listOf(
            tile("cross",R.drawable.ic_cross,"Mira",CrosshairService.running){toggleSvc("cross")},
            tile("map",R.drawable.ic_screen,"Keymap"){lab("keymap")},
            tile("guide",R.drawable.ic_timer,"Guía 12 s",guide!=null){toggleGuide()},
            tile("fps",R.drawable.ic_speed,"FPS",FpsOverlayService.running){toggleSvc("fps")},
            tile("touch",R.drawable.ic_game,"Táctil",TouchEngine.running){toggleTouch()},
            tile("mult",R.drawable.ic_tune,if(active)"Ajuste X/Y" else "Sens ×${fmtMult(global)}"){if(active)quick.toggle() else cycleMult()},
            tile("dnd",R.drawable.ic_dnd,"Enfoque",isDnd()){toggleDnd()},
            tile("shot",R.drawable.ic_camera,"Captura"){screenshot()},
            tile("sat",R.drawable.ic_brightness,"Color"){cycleSat()},
            tile("audio",R.drawable.ic_volume,"Sonido",audioIdx>0){cycleAudio()},
            tile("timer",R.drawable.ic_timer,"Temporiz.",timerLeft>0){cycleTimer()},
            tile("calib",R.drawable.ic_tune,"Calibrar"){lab("calibration")}
        ))
        val br=runCatching {Settings.System.getInt(contentResolver,Settings.System.SCREEN_BRIGHTNESS,128)}.getOrDefault(128)
        instant.addView(slider(R.drawable.ic_brightness,255,br){value,done->if(done)Engine.io.execute {
            val r=SettingJournal.change("play_brightness",true,listOf("settings put system screen_brightness_mode 0","settings put system screen_brightness ${value.coerceAtLeast(1)}"))
            if(!r.ok) toast("Brillo: ${r.out}")
        }})
        val am=getSystemService(AUDIO_SERVICE) as android.media.AudioManager
        instant.addView(slider(R.drawable.ic_volume,100,am.getStreamVolume(3)*100/am.getStreamMaxVolume(3).coerceAtLeast(1)){v,_->runCatching{PhoneTools.setVolume(this,v)}})
        val performance=panes[1]
        val seg=hbox()
        PowerPlan.names.values.forEachIndexed { i,name->
            val item=control(name){applyPerf(i)}.apply {textSize=10.5f;setPadding(0,dp(11),0,dp(11))};perfSeg+=item
            seg.addView(item,lp(0,WRAP,1f,r=if(i<3)dp(4) else 0))
        }
        performance.addView(seg,lp(b=dp(8)));refreshPerf()
        quickState=text(SessionPower.summary,11.5f,Pal.text2).apply {setPadding(dp(4),dp(5),0,dp(9))};performance.addView(quickState)
        val hz=runCatching{screen(this).hz}.getOrNull();hzIdx=hzList.indexOf(hz).coerceAtLeast(0)
        tiles(performance,listOf(
            tile("hz",R.drawable.ic_hz,"${hz?:"—"} Hz"){cycleHz()},
            tile("res",R.drawable.ic_screen,"Resolución"){cycleRes()},
            tile("games",R.drawable.ic_game,"Perfiles"){lab("profiles")},
            tile("plugins",R.drawable.ic_tune,"Plugins"){lab("plugins")},
            tile("ram",R.drawable.ic_trash,"Memoria"){cleanRam()},
            tile("cool",R.drawable.ic_power,"Enfriar"){applyPerf(0)},
            tile("guard",R.drawable.ic_dnd,"Solo gesto",prefs.getBoolean("gs_swipe",true)){
                val next=!prefs.getBoolean("gs_swipe",true);prefs.edit().putBoolean("gs_swipe",next).apply();setTileOn("guard",next)
                if(!next && SessionPower.edgeGuard)toast("El perfil activo aún protege el borde")
            },
            tile("revert",R.drawable.ic_close,"Restaurar"){Engine.io.execute {val ok=SessionPower.stop(this);toast(if(ok)"Sesión restaurada" else SessionPower.summary)}}
        ))
        performance.addView(control("Optimizar sesión") {
            if(!tuningProfile && !SessionPower.busy) {
                tuningProfile=true
                Engine.io.execute {
                    val result=runCatching{ SessionPower.autoTune(this) }.getOrElse { "No se pudo preparar el perfil" }
                    main.post {tuningProfile=false;toast(result)}
                }
            }
        }.apply {background=shape(NEON,12f);setTextColor(Pal.onAccent())},lp(t=dp(3)))
        performance.addView(control("Configurar rendimiento por juego  ›"){lab("performance")},lp(t=dp(8)))
        val diagnostics=panes[2]
        plot=FramePlot(this);diagnostics.addView(plot,lp(MATCH,dp(53)))
        tail=text("Esperando fotogramas",11.7f,Pal.text2);diagnostics.addView(tail,lp(t=dp(6),b=dp(8)))
        val test=control("Comparar 10 s + 10 s"){
            val message=GameFrames.startTrial();toast(message);if(GameFrames.phase.isNotEmpty())closePanel()
        };tileLabels["compare"]=test;diagnostics.addView(test,lp(b=dp(9)))
        netLine=text("",11.5f,Pal.text2);diagnostics.addView(netLine,lp(b=dp(9)))
        val probe=hbox();diagnostics.addView(probe,lp(b=dp(9)))
        probe.addView(control("Probar / reconectar") {
            if(!reconnecting) {reconnecting=true;Engine.io.execute {try{Diagnostics.probe(this,true);toast(Diagnostics.health)} finally {main.post{reconnecting=false}}}}
        },lp(0,WRAP,1f,r=dp(6)))
        probe.addView(control("Red · 7 muestras") {if(!netBusy){netBusy=true;Engine.io.execute {try{Diagnostics.route()}finally{main.post{netBusy=false}}}}},lp(0,WRAP,1f))
        diagnostics.addView(control("Ver resultados y registro  ›"){lab("diagnostics")})
        select(page);root.addView(pager,lp())
        val sc=MaxHeightScroll(this,(resources.displayMetrics.heightPixels-dp(18)).coerceAtLeast(dp(180))).apply {
            isVerticalScrollBarEnabled=false;addView(root);background=docked(this@GameSpaceService.right,Color.argb(251,17,17,24),21f,Pal.outline)
        }
        quick.reveal={sc.post{if(open)sc.smoothScrollTo(0,(pager.top-dp(10)).coerceAtLeast(0))}}
        return sc
    }
    private var netBusy=false
    private fun openPanel() {
        if(open)return
        open=true;handle?.visibility=View.INVISIBLE
        val v=buildPanel().also{localize(it)};panel=v
        pp=WindowManager.LayoutParams(dp(374).coerceAtMost((resources.displayMetrics.widthPixels - dp(12)).coerceAtLeast(1)),WRAP,overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT).apply {
            gravity=Gravity.CENTER_VERTICAL or (if(this@GameSpaceService.right) Gravity.RIGHT else Gravity.LEFT);x=0
        }
        v.setOnTouchListener {_,e-> if(e.action==MotionEvent.ACTION_OUTSIDE){closePanel();true}else false}
        try { wm.addView(v,pp) }catch(_:Exception){open=false;panel=null;handle?.visibility=View.VISIBLE;return}
        if(!reduced){v.translationX=(if(right)1 else -1)*dp(65).toFloat();v.alpha=.65f;v.animate().translationX(0f).alpha(1f).setDuration(155).start()}
        panelVisible=true
        if(TouchEngine.running)Engine.io.execute{TouchEngine.retune(this)}
        Ping.acquire();GameFrames.acquire();updateStats()
    }
    private fun closePanel() {
        if(!open)return
        open=false;panelVisible=false;tuning?.dispose();tuning=null
        if(TouchEngine.running)Engine.io.execute{TouchEngine.retune(this)}
        Ping.release();GameFrames.release()
        val v=panel?:return
        v.animate().cancel();runCatching {wm.removeView(v)};panel=null;handle?.visibility=View.VISIBLE
    }

    // ── bucle de 1 s ───────────────────────────────────────────────
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            if (guide != null && (guidedPackage != AutoService.activeGame || CrosshairService.running)) removeGuide()
            if (open) {
                updateStats()
                if(!SessionPower.busy && !tuningProfile && page==1) setTileOn("guard",prefs.getBoolean("gs_swipe",true)||SessionPower.edgeGuard)
            }
            if (timerLeft > 0) {
                timerLeft--
                if (open) tileLabels["timer"]?.text = fmt(timerLeft)
                if (timerLeft == 0) { buzz(); Toast.makeText(applicationContext, "⏱ ¡Cronómetro listo!", Toast.LENGTH_SHORT).show(); if (open) setTileOn("timer", false, "Cronómetro"); timerIdx = 0 }
            }
            val mins = (SystemClock.elapsedRealtime() - startMs) / 60000
            if (!restReminded && mins >= 45) { restReminded = true; Toast.makeText(applicationContext, "Llevas 45 min jugando · descansa 2 minutos 👀", Toast.LENGTH_LONG).show() }
            main.postDelayed(this, 1000)
        }
    }

    private fun fmt(s: Int) = String.format(java.util.Locale.ROOT,"%d:%02d", s / 60, s % 60)

    private fun updateStats() {
        val now = SystemClock.elapsedRealtime()
        val report=GameFrames.latest()
        tFps.text=report?.optInt("current")?.takeIf{it>0}?.toString()?:"—"
        tHz?.text=runCatching {screen(this).hz.toString()}.getOrDefault("—")
        tPing.text=if(Ping.ms>=0)Ping.ms.toString() else "—"
        val game=GameFrames.game
        if(game!=lastTitle){lastTitle=game;title?.text=if(game.isEmpty())"GAME SPACE" else game.substringAfterLast('.').take(22).uppercase(java.util.Locale.ROOT)}
        if(page==1){
            refreshPerf()
            quickState?.text=(if(ThermalGuard.remaining>0)"Enfriando · ${ThermalGuard.remaining}s · " else "") + SessionPower.summary
        }
        if(page==2){
            plot?.update(report)
            tail?.text=if(report==null)GameFrames.description() else "${report.optDouble("median")} ms · 1% ${report.opt("low").takeUnless { it==org.json.JSONObject.NULL }?:"—"} · 0,1% ${report.opt("rare").takeUnless { it==org.json.JSONObject.NULL }?:"—"} · ${report.optInt("stutters")} tirones\n${GameFrames.description()}"
            tileLabels["compare"]?.text=if(GameFrames.phase.isEmpty())"Comparar 10 s + 10 s" else "Cancelar prueba · ${GameFrames.remaining}s"
            val route=Diagnostics.lastNet
            netLine?.text=(if(reconnecting)"Probando motor…" else "Motor: ${Diagnostics.health}") + "\n" + when {
                netBusy->"Midiendo la red…"; route==null->"Destino: 1.1.1.1 · TCP"
                else->"Red: ${route.opt("mean")?:"—"} ms · jitter ${route.opt("jitter")?:"—"} ms · ${route.optInt("failed")}/7 fallos"
            }
        }
        if (!reading) {
            reading = true
            Engine.io.execute {
                val m = runCatching { PhoneTools.monitor(this) }.getOrNull()
                main.post {
                    reading = false
                    if (!running || !open || m == null) return@post
                    val t = m.optDouble("temp",0.0); val ram = m.optLong("ramTotalMb")
                    tTemp.text = if (t > 0) "${t.toInt()}°" else "—"
                    tTemp.setTextColor(if (t >= 42) Pal.bad else if (t >= 38) Pal.warn else Pal.text)
                    tRam.text = if (ram > 0) "${((ram - m.optLong("ramFreeMb")) * 100 / ram).coerceIn(0,100)}" else "—"
                    tBat.text = if (m.has("batt")) "${m.optInt("batt")}%" else "—"
                }
            }
        }
        val sec = (now - startMs) / 1000
        tTime.text = String.format(java.util.Locale.ROOT,"TURBO CORE   ·   %02d:%02d",sec/60,sec%60)
    }

    // ── acciones ───────────────────────────────────────────────────
    private fun toast(s: String) { main.post { Toast.makeText(applicationContext, s, Toast.LENGTH_SHORT).show() } }
    private fun buzz() { try { (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(longArrayOf(0, 120, 80, 120), -1) } catch (_: Exception) { } }

    private fun refreshPerf() {
        val sel=PowerPlan.names.keys.indexOf(SessionPower.preset)
        perfSeg.forEachIndexed { i,t->if (t.isSelected!=(i==sel)) {t.isSelected=i==sel;t.background=neonTile(i==sel);t.setTextColor(if(i==sel)NEON else Pal.text)} }
    }
    private fun applyPerf(i:Int) {
        if(tuningProfile || SessionPower.busy || GameFrames.phase.isNotEmpty()) { toast("Hay una prueba o cambio en curso");return }
        if(AutoService.activeGame.isEmpty()){toast("Activa Modo automático y entra en tu juego");return}
        tuningProfile=true
        Engine.io.execute {
            val result=runCatching {SessionPower.switch(this,PowerPlan.names.keys.elementAt(i))}.getOrElse{it.message?:"No se pudo cambiar el perfil"}
            main.post {tuningProfile=false;if(open)refreshPerf();toast(result)}
        }
    }
    private fun cleanRam() {
        Engine.io.execute {val n=Engine.killAll();toast(if(n>0)"Solicitudes de limpieza: $n" else "Android gestiona la memoria · sin cierres")}
    }

    private fun screenshot() {
        if (Engine.mode() == Mode.NONE) { toast("La captura necesita el motor conectado"); return }
        closePanel()
        Engine.io.execute {
            val f = "/sdcard/Pictures/ARGENTUM/shot_${System.currentTimeMillis()}.png"
            Thread.sleep(450)
            Engine.exec("mkdir -p /sdcard/Pictures/ARGENTUM")
            val r = Engine.exec("screencap -p $f")
            toast(if (r.ok) "Captura guardada en Imágenes/ARGENTUM" else "No se pudo: ${r.out.take(50)}")
        }
    }

    private fun toggleSvc(which: String) {
        val cls = if (which == "cross") CrosshairService::class.java else FpsOverlayService::class.java
        val on = if (which == "cross") CrosshairService.running else FpsOverlayService.running
        val i = Intent(this, cls)
        try {
            if (on) stopService(i) else { if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i) }
        } catch (_: Exception) { toast("No se pudo cambiar"); return }
        main.postDelayed({ setTileOn(which, if (which == "cross") CrosshairService.running else FpsOverlayService.running) }, 350)
    }

    private fun isDnd() = try { (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).currentInterruptionFilter in 2..4 } catch (_: Exception) { false }

    private fun toggleDnd() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) { toast("Concede «No molestar» a ARGENTUM desde la app"); return }
        if(AutoService.activeGame.isNotEmpty()) {
            if(focusBusy)return
            focusBusy=true;val next=!isDnd()
            Engine.io.execute {
                val result=runCatching{SessionPower.adjust(this,"quiet",next)}.getOrNull()
                main.post {focusBusy=false;if(open)setTileOn("dnd",isDnd());toast(result?.out?:"No se confirmó el modo de enfoque")}
            }
            return
        }
        try {
            if(previousFilter==null && !isDnd())previousFilter=nm.currentInterruptionFilter
            val next=if(isDnd())previousFilter?:NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY
            nm.setInterruptionFilter(next)
            if(next==previousFilter)previousFilter=null
            main.postDelayed({if(open)setTileOn("dnd",isDnd())},300)
        } catch(_:Exception){toast("No se pudo cambiar el modo de enfoque")}
    }

    private fun cycleHz() {
        if (rateBusy) return
        if (hzList.size < 2) { toast("Sin otros modos de pantalla disponibles"); return }
        val idx = (hzIdx + 1) % hzList.size; val hz = hzList[idx]
        if (hz > 60 && ThermalGuard.cooling(this)) { toast("Espera a que termine la pausa térmica"); return }
        rateBusy = true
        Engine.io.execute {
            val r = runCatching{ SessionPower.adjust(this,"refresh",hz) }.getOrElse { Cmd(false,"No se pudo cambiar el refresco") }
            val reported = runCatching { screen(this).hz }.getOrNull()
            main.post {
                rateBusy = false
                if (r.ok) hzIdx = idx
                if (open && reported != null) setTileOn("hz", r.ok, "$reported Hz")
                toast(if (r.ok) "Preferencia verificada: $hz Hz · pantalla: ${reported ?: "—"} Hz" else "No se confirmó: ${r.out.take(70)}")
            }
        }
    }

    private fun cycleRes() {
        if (resolutionBusy) return
        if (Engine.mode() == Mode.NONE) { toast("La resolución necesita el motor conectado"); return }
        if(AutoService.activeGame.isEmpty()){toast("Abre el juego con Modo automático. Para la escala global usa Juegos → Resolución global.");return}
        val idx = (resIdx + 1) % resSteps.size
        val p = resSteps[idx]; resolutionBusy = true
        Engine.io.execute {
            val r = runCatching {SessionPower.adjust(this,"scale",p)}.getOrElse { Cmd(false,"Escala no confirmada") }
            main.post {
                resolutionBusy = false
                if (r.ok) {
                    resIdx = idx
                    if (open) setTileOn("res", p < 100, if (p == 100) "Resolución" else "$p%")
                }
                toast(if (r.ok) "Escala $p % solicitada · puede requerir reinicio" else r.out.take(99))
            }
        }
    }

    private fun fmtMult(v: Double) = if (v == Math.floor(v)) v.toInt().toString() else v.toString()

    private fun toggleTouch() {
        if (Engine.mode() == Mode.NONE) { toast("El multiplicador táctil necesita el motor conectado"); return }
        if (!TouchEngine.running && LabProfiles.bound(this,AutoService.activeGame)) { lab("panel"); return }
        Engine.io.execute {
            if (TouchEngine.running) { TouchEngine.stop(this); prefs.edit().putBoolean("touch_global", false).apply(); main.post { setTileOn("touch", false) }; toast(TouchEngine.status) }
            else { val r = TouchEngine.start(this); if (r.ok) prefs.edit().putBoolean("touch_global", true).apply(); main.post { setTileOn("touch", r.ok) }; toast(r.out.take(110)) }
        }
    }

    private fun cycleMult() {
        multIdx = (multIdx + 1) % multSteps.size
        val m = multSteps[multIdx]
        val c = TouchEngine.config(this); c.put("mx", m); if (c.optBoolean("link", true)) c.put("my", m)
        TouchEngine.save(this, c)
        setTileOn("mult", m != 1.0, "Sens ×${fmtMult(m)}")
        if (TouchEngine.running) Engine.io.execute { TouchEngine.retune(this) } else toast("×${fmtMult(m)} guardado · activa «Táctil» para usarlo")
    }

    private fun cycleSat() {
        if (Engine.mode() == Mode.NONE) { toast("El color necesita el motor conectado"); return }
        satIdx = (satIdx + 1) % satSteps.size
        val p = satSteps[satIdx]
        setTileOn("sat", p != 100, if (p == 100) "Color" else "Color $p%")
        Engine.io.execute { val r = Engine.setSaturation(p / 100f); if (!r.ok) toast("Tu teléfono no aceptó el filtro de color") }
    }

    private fun cycleAudio() {
        if(audioBusy)return
        if(AutoService.activeGame.isNotEmpty()) {
            audioBusy=true
            val idx=(audioIdx+1)%AudioFx.names.size
            Engine.io.execute {
                val result=runCatching { SessionPower.adjust(this,"audio",idx) }.getOrNull()
                main.post {
                    audioBusy=false
                    if(result?.ok==true) {audioIdx=idx;if(open)setTileOn("audio",idx>0,if(idx==0)"Sonido" else AudioFx.names[idx].substringBefore(' '))}
                    toast(result?.out?:"Audio no confirmado")
                }
            }
            return
        }
        audioIdx = (audioIdx + 1) % AudioFx.names.size
        setTileOn("audio", audioIdx != 0, if (audioIdx == 0) "Sonido" else AudioFx.names[audioIdx].split(" ").first())
        prefs.edit().putInt("audio_preset", audioIdx).apply()
        Engine.io.execute { toast(AudioFx.names[audioIdx] + " · " + AudioFx.apply(audioIdx, prefs.getInt("audio_gain", 0))) }
    }

    private fun cycleTimer() {
        timerIdx = (timerIdx + 1) % timerSteps.size
        timerLeft = timerSteps[timerIdx]
        setTileOn("timer", timerLeft > 0, if (timerLeft > 0) fmt(timerLeft) else "Cronómetro")
    }

    override fun onDestroy() {
        running = false
        updatePosition=null
        if (open) {Ping.release();GameFrames.release()}
        previousFilter?.let{f->runCatching{(getSystemService(NOTIFICATION_SERVICE) as NotificationManager).setInterruptionFilter(f)}}
        Engine.io.execute {if(SettingJournal.pending("play_brightness"))SettingJournal.change("play_brightness",false,listOf("settings put system screen_brightness_mode 0","settings put system screen_brightness 128"))}
        tuning?.dispose(); tuning = null
        open = false; panelVisible = false; removeGuide()
        main.removeCallbacksAndMessages(null)
        try { panel?.let { wm.removeView(it) } } catch (_: Exception) { }
        try { handle?.let { wm.removeView(it) } } catch (_: Exception) { }
        panel = null; handle = null
        super.onDestroy()
    }
}

private val WORDS = mapOf(
    "Táctil" to Pair("Touch", "Toque"),
    "Libera RAM al instante" to Pair("Free RAM instantly", "Libera RAM na hora"),
    "Liberar caché" to Pair("Clear cache", "Limpar cache"),
    "Todas las apps" to Pair("All apps", "Todos os apps"),
    "Limpiar" to Pair("Clean", "Limpar"),
    "Captura" to Pair("Screenshot", "Captura"),
    "Mira" to Pair("Crosshair", "Mira"),
    "No molestar" to Pair("Do not disturb", "Não perturbe"),
    "Resolución" to Pair("Resolution", "Resolução"),
    "Cronómetro" to Pair("Stopwatch", "Cronômetro"),
    "Sonido" to Pair("Sound", "Som"),
    "Rendimiento" to Pair("Performance", "Desempenho"),
    "Equilibrio" to Pair("Balanced", "Equilíbrio"),
    "Extremo" to Pair("Extreme", "Extremo"),
    "BATERÍA" to Pair("BATTERY", "BATERIA"),
)

