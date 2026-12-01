package com.wca.independente.receiver

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.util.concurrent.ExecutorService

class TelaReceiver(private val activity: Activity, private val worker: ExecutorService) {
    fun abrir() {
        val handler = Handler(Looper.getMainLooper()); val web = WebView(activity)
        val dialog = object : Dialog(activity) { override fun dismiss() { super.dismiss(); handler.removeCallbacksAndMessages(null); web.removeJavascriptInterface("Eventos"); web.destroy() } }
        web.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        web.setBackgroundColor(Color.TRANSPARENT); web.settings.javaScriptEnabled = true
        web.settings.allowFileAccess = false; web.settings.allowContentAccess = false; web.settings.blockNetworkLoads = true
        web.webViewClient = object : WebViewClient() { override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = true }
        var pending = false; var last = ""
        lateinit var refresh: Runnable
        refresh = object : Runnable { override fun run() {
            if (!dialog.isShowing || activity.isDestroyed || activity.isFinishing) return
            if (!pending) {
                pending = true
                worker.execute {
                    val result = runCatching { HistoricoReceiver.listar(activity.applicationContext).toString() }
                    handler.post {
                        pending = false
                        if (dialog.isShowing && !activity.isDestroyed) result.onSuccess { json ->
                            if (json != last) { last = json; web.evaluateJavascript("mostrar(${JSONObject.quote(json)})", null) }
                        }.onFailure { web.evaluateJavascript("erro(${JSONObject.quote("Não foi possível ler o histórico. Os dados foram preservados.")})", null) }
                    }
                }
            }
            handler.postDelayed(this, 3000)
        } }
        web.addJavascriptInterface(object {
            @JavascriptInterface fun fechar() { handler.post { if (dialog.isShowing) dialog.dismiss() } }
        }, "Eventos")
        val html = activity.assets.open("receiver-eventos.html").bufferedReader().use { it.readText() }
        dialog.setContentView(web); dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT)); dialog.setCanceledOnTouchOutside(true)
        dialog.setOnShowListener { val d=activity.resources.displayMetrics;dialog.window?.setLayout((d.widthPixels-(20*d.density).toInt()).coerceAtMost((600*d.density).toInt()),(d.heightPixels*.9f).toInt()); handler.post(refresh) }
        web.loadDataWithBaseURL("https://receiver.wca.invalid/",html,"text/html","UTF-8",null); dialog.show()
    }
}
