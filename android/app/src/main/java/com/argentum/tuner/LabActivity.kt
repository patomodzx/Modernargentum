package com.argentum.tuner

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.provider.Settings
import android.util.Base64
import android.net.Uri
import java.io.ByteArrayOutputStream
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** Local editor, deliberately separate from the legacy settings WebView and its command console. */
class LabActivity : Activity() {
    companion object {
        private const val PATH = "https://appassets.androidplatform.net/assets/lab/"
        private const val OPEN = 232
        private const val SAVE = 233
        private const val MODULE = 234
        private const val BINARY = 235
        fun open(ctx: Context, page: String = "panel", pkg: String = "") {
            val intent = Intent(ctx, LabActivity::class.java).putExtra("page", page)
                .putExtra("pkg", pkg.takeIf(LabProfiles::validPackage) ?: "")
            if (ctx !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        }
    }
    private lateinit var web: WebView
    private val images = ReferencePicker(this)
    private val worker = Executors.newSingleThreadExecutor()
    private var document: Pair<Int, String>? = null
    private var binary: ByteArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Engine.init(this)
        val bg = Color.rgb(13,13,17)
        window.statusBarColor = bg; window.navigationBarColor = bg
        val loader = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        web = WebView(this).apply {
            setBackgroundColor(bg)
            settings.javaScriptEnabled = true; settings.domStorageEnabled = true
            settings.allowFileAccess = false; settings.allowContentAccess = false; settings.textZoom = 100
            webChromeClient = images
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
                    val uri = request.url
                    if (uri.toString().startsWith(PATH) && uri.path?.contains("..") == false && request.method == "GET") {
                        loader.shouldInterceptRequest(uri)?.let { return it }
                    }
                    return WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden", emptyMap(), null)
                }
                @Suppress("OVERRIDE_DEPRECATION")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?) = true
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = true
            }
            addJavascriptInterface(Port(), "AndroidLab")
        }
        setContentView(web); web.loadUrl(PATH + "index.html")
    }
    override fun onResume() { super.onResume(); TouchEngine.controlsVisible = true }
    override fun onPause() { TouchEngine.controlsVisible = false; super.onPause() }
    override fun onDestroy() {
        images.clear(); worker.shutdown(); web.removeJavascriptInterface("AndroidLab"); web.destroy(); super.onDestroy()
    }
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        web.evaluateJavascript("typeof window.argentumBack==='function' && (window.argentumBack(),true)") { if (it != "true") finish() }
    }
    private fun respond(id: Int, result: Any = true, error: String? = null) {
        val json = JSONObject().put("result",result).put("error",error).toString()
        runOnUiThread {
            if (!isDestroyed && !isFinishing) web.evaluateJavascript("window.dispatchEvent(new CustomEvent('argentum:$id',{detail:JSON.parse(${JSONObject.quote(json)})}))",null)
        }
    }
    private fun metrics(pkg: String): JSONObject {
        val m = PhoneTools.monitor(this)
        val t = JSONObject().put("display",screen(this).hz).put("mode",Engine.mode().name)
            .put("running",TouchEngine.running).put("status",TouchEngine.status).put("supported",TouchEngine.available(this))
            .put("writeMs",TouchEngine.lastMs).put("bound",LabProfiles.bound(this,pkg))
            .put("auto",AutoService.running && Engine.prefs.getBoolean("auto_on",false) && AutoService.hasUsage(this))
        val total = m.optLong("ramTotalMb")
        if (total>0) t.put("ram", (100.0*(total-m.optLong("ramFreeMb"))/total).roundToInt().coerceIn(0,100))
        if (m.optDouble("temp",0.0) > 0.0) t.put("temp", m.getDouble("temp"))
        if (m.has("batt")) t.put("battery",m.getInt("batt"))
        if (ThermalGuard.cooling(this)) t.put("cooldown", ThermalGuard.remaining)
        return Diagnostics.metrics(this,pkg,t)
    }
    private fun pickBinary(id:Int, payload:JSONObject?) {
        val request=if(payload==null) MODULE else BINARY
        val isCard=payload?.optString("kind")=="card"
        val bytes=if(payload!=null)Base64.decode(payload.getString("file"),Base64.DEFAULT) else null
        if(bytes!=null) {
            require(bytes.size in 1..900000)
            require(if(isCard) bytes.take(4)==listOf(137.toByte(),80.toByte(),78.toByte(),71.toByte()) else bytes.take(2)==listOf(80.toByte(),75.toByte()))
        }
        runOnUiThread {
            if (document!=null) { respond(id,error="Hay un selector abierto.");return@runOnUiThread }
            val intent=Intent(if(request==MODULE) Intent.ACTION_OPEN_DOCUMENT else Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            if(bytes!=null) {
                intent.type=if(isCard) "image/png" else "application/zip"
                intent.putExtra(Intent.EXTRA_TITLE,if(isCard)"Argentum-Benchmark.png" else "Argentum-Plugin.zip")
            } else intent.type="*/*"
            binary=bytes;document=id to ""
            try { startActivityForResult(intent,request) } catch (_:Exception) { binary=null;document=null;respond(id,error="Selector no disponible") }
        }
    }
    private fun pick(id: Int, save: Boolean, data: JSONObject) = runOnUiThread {
        if (document != null) { respond(id,error="Hay un selector abierto."); return@runOnUiThread }
        val chooser = Intent(if (save) Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(if (save) "application/json" else "*/*")
        if (save) chooser.putExtra(Intent.EXTRA_TITLE, "Argentum-${data.getJSONObject("game").getString("pkg")}.json")
        document = id to if (save) data.toString(2) else ""
        try { startActivityForResult(chooser, if (save) SAVE else OPEN) }
        catch (_: Exception) { document = null; respond(id,error="No se encontró un selector de documentos.") }
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (images.deliver(requestCode,resultCode,data) || requestCode !in listOf(OPEN,SAVE,MODULE,BINARY)) return
        val (id, upload) = document ?: return; document = null
        val bytes = binary; binary=null
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null || uri.scheme != "content") { respond(id,error="Operación cancelada."); return }
        worker.execute {
            try {
                if (requestCode == MODULE) {
                    val buffer = ByteArrayOutputStream()
                    checkNotNull(contentResolver.openInputStream(uri)).use { input ->
                        val part=ByteArray(4096)
                        while(true) {
                            val n=input.read(part); if(n<0)break
                            require(buffer.size()+n<=65536)
                            buffer.write(part,0,n)
                        }
                    }
                    respond(id,Base64.encodeToString(buffer.toByteArray(),Base64.NO_WRAP))
                } else if(requestCode==BINARY) {
                    checkNotNull(contentResolver.openOutputStream(uri,"wt")).use { it.write(checkNotNull(bytes)) }
                    respond(id)
                } else if (requestCode == OPEN) {
                    val input = checkNotNull(contentResolver.openInputStream(uri))
                    respond(id, input.limitedText(32768))
                } else {
                    checkNotNull(contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(upload) }
                    respond(id)
                }
            } catch (_: Exception) { respond(id,error="No se pudo leer o escribir el archivo. Límite de lectura: perfil 32 KB, plugin 64 KB.") }
        }
    }

    inner class Port {
        @JavascriptInterface fun post(id: Int, action: String, json: String) {
            if (id < 1 || json.length > (if(action=="binary") 1250000 else 48000) || worker.isShutdown) return
            worker.execute {
                try {
                    val data = JSONObject(json)
                    when (action) {
                        "load" -> respond(id, LabProfiles.load(this@LabActivity,intent.getStringExtra("page") ?: "panel",intent.getStringExtra("pkg").orEmpty()))
                        "metrics" -> respond(id, metrics(data.optString("pkg")))
                        "standbyOptions" -> respond(id,BackgroundBudget.list(this@LabActivity,data.getString("pkg")))
                        "standbySave" -> {BackgroundBudget.save(this@LabActivity,data.getString("pkg"),data.getJSONArray("games"));respond(id)}
                        "measurements" -> respond(id,GameFrames.archive())
                        "clearMeasurements" -> {
                            val edit=Engine.prefs.edit().remove("bench.archive14")
                            Engine.prefs.all.keys.filter { it.startsWith("frames14.") }.forEach { edit.remove(it) }
                            respond(id,edit.commit())
                        }
                        "moduleFile" -> pickBinary(id,null)
                        "binary" -> pickBinary(id,data)
                        "perfBind" -> respond(id, SessionPower.enable(this@LabActivity,data.getString("pkg"),data.getBoolean("value")))
                        "dryRun" -> respond(id,SessionPower.preview(this@LabActivity,data.getString("pkg"),data.getJSONObject("plan")))
                        "driver" -> {DriverChoice.remember(this@LabActivity,data.getString("pkg"),data.getString("key"));respond(id)}
                        "recover" -> respond(id,SessionPower.stop(this@LabActivity) and DriverChoice.restore())
                        "network" -> respond(id,Diagnostics.route())
                        "health" -> respond(id,Diagnostics.probe(this@LabActivity,data.optBoolean("reconnect")))
                        "position" -> { Diagnostics.setEdge(data);respond(id) }
                        "overlay" -> { Diagnostics.overlay(this@LabActivity,data.getBoolean("on"));respond(id) }
                        "permission" -> {
                            val config=when(data.getString("kind")) {
                                "usage" ->Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                "overlay" ->Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName"))
                                "quiet" ->Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                                else ->error("Permiso no admitido")
                            }
                            runOnUiThread { runCatching { startActivity(config) }.onSuccess { respond(id) }.onFailure { respond(id,error="Abre los permisos en Ajustes de Android") } }
                        }
                        "mutate" -> respond(id, LabProfiles.mutate(this@LabActivity,data))
                        "bind" -> { LabProfiles.bind(this@LabActivity,data); respond(id) }
                        "remove" -> respond(id, LabProfiles.remove(this@LabActivity,data))
                        "import", "export" -> pick(id,action == "export",data)
                        "exit" -> runOnUiThread { finish() }
                        "openTouch", "openHugo", "connect" -> runOnUiThread {
                            startActivity(Intent(this@LabActivity,MainActivity::class.java).setAction(when(action){"openHugo"->"com.argentum.tuner.HUGO";"connect"->"com.argentum.tuner.CONNECT";else->"com.argentum.tuner.TOUCH_SETTINGS"})
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                            finish()
                        }
                        else -> respond(id,error="Operación no disponible.")
                    }
                } catch (e: Exception) {
                    respond(id,error=if (e is java.io.IOException) "No se pudo leer la configuración." else e.message?.take(140) ?: "No se pudo completar la operación.")
                }
            }
        }
    }
}
