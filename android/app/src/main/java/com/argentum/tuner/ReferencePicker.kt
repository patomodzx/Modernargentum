package com.argentum.tuner

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView

/** The OS gives a transient grant for one user-picked image. No media/storage permissions. */
internal class ReferencePicker(private val owner: Activity) : WebChromeClient() {
    private var pending: ValueCallback<Array<Uri>>? = null
    private val types = arrayOf("image/jpeg", "image/png", "image/webp")
    private val request = 4928
    override fun onShowFileChooser(view: WebView, result: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
        if (params.acceptTypes.none { it.startsWith("image/") }) return false
        clear()
        pending = result
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
            .putExtra(Intent.EXTRA_MIME_TYPES,types)
        runCatching { owner.startActivityForResult(pick,request) }.onFailure { clear() }
        return true
    }
    fun deliver(code: Int, result: Int, intent: Intent?): Boolean {
        if (code != request) return false
        val uri = intent?.data
        val valid = uri != null && uri.scheme == "content" && result == Activity.RESULT_OK &&
            runCatching { owner.contentResolver.getType(uri) in types }.getOrDefault(false)
        pending?.onReceiveValue(if (valid && uri != null) arrayOf(uri) else null)
        pending = null
        return true
    }
    fun clear() { pending?.onReceiveValue(null); pending = null }
}
