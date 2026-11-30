package com.wca.independente

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject

/** Progresso visual sem tempo artificial: fecha apenas quando o processo termina. */
class ProgressoReinicio(private val activity: Activity, private val titulo: String = "REINICIANDO API", private val inicial: String = "Preparando reinício…") {
    private val web = WebView(activity)
    private val dialog = Dialog(activity)
    private var passo = inicial
    private var carregado = false
    init {
        web.setBackgroundColor(Color.TRANSPARENT); web.settings.javaScriptEnabled = true
        web.addJavascriptInterface(object {
            @android.webkit.JavascriptInterface fun fechar() { activity.runOnUiThread { if (dialog.isShowing) dialog.dismiss() } }
        }, "ProgressoBridge")
        web.settings.allowFileAccess = false; web.settings.allowContentAccess = false; web.settings.blockNetworkLoads = true
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = true
            override fun onPageFinished(view: WebView?, url: String?) { carregado = true; atualizar() }
        }
        web.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dialog.setContentView(web); dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(true); dialog.setCanceledOnTouchOutside(true)
        dialog.setOnShowListener { val d = activity.resources.displayMetrics; dialog.window?.setLayout((d.widthPixels-(32*d.density).toInt()).coerceAtMost((420*d.density).toInt()), (300*d.density).toInt().coerceAtMost((d.heightPixels*.7).toInt())) }
        web.loadDataWithBaseURL("https://progresso.wca.invalid/", """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><style>
        *{box-sizing:border-box}html,body{height:100%;margin:0;background:transparent;font-family:system-ui;color:#d7ebe9}body{display:flex;align-items:center;justify-content:center;padding:3px}.border{width:100%;border-radius:22px;padding:2px;background:linear-gradient(130deg,#0f9dcb,#b5fb2a,#10303b);box-shadow:0 0 20px #51bd7355}.box{background:#0a1822;border-radius:20px;text-align:center;padding:24px 20px}h2{font-size:17px;color:#b5fb2a;margin:0 0 18px}.ring{width:52px;height:52px;border:3px solid #244553;border-top-color:#b5fb2a;border-right-color:#0f9dcb;border-radius:50%;margin:0 auto 16px;animation:spin 1s linear infinite}@keyframes spin{to{transform:rotate(360deg)}}p{font-size:13px;line-height:1.5;margin:0;color:#bad3d1}
        </style></head><body><div class="border"><div class="box"><h2 id="title"></h2><div class="ring"></div><p id="step"></p></div></div><script>document.body.addEventListener('click',function(e){if(!e.target.closest('.border'))ProgressoBridge.fechar()});function etapa(s){document.getElementById('step').textContent=s}function titulo(s){document.getElementById('title').textContent=s}</script></body></html>""", "text/html", "UTF-8", null)
    }
    private fun atualizar() { if (carregado && dialog.isShowing) web.evaluateJavascript("titulo(${JSONObject.quote(titulo)});etapa(${JSONObject.quote(passo)})", null) }
    fun mostrar() { dialog.show(); atualizar() }
    fun etapa(text: String) { passo = text; atualizar() }
    fun fechar() { if (dialog.isShowing) dialog.dismiss(); web.removeJavascriptInterface("ProgressoBridge"); web.destroy() }
}
