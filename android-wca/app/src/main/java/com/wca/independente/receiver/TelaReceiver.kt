package com.wca.independente.receiver

import android.app.Activity
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.util.concurrent.ExecutorService

/** Painel local da aba; jamais lê arquivos fora do diretório de miniaturas. */
class TelaReceiver(private val activity: Activity, parent: ViewGroup, private val worker: ExecutorService) {
    private val handler = Handler(Looper.getMainLooper())
    private val web = WebView(activity)
    private var active = false
    private var pending = false
    private var last = ""
    private val refresh = object : Runnable { override fun run() {
        if (!active || activity.isDestroyed || activity.isFinishing) return
        if (!pending) {
            pending = true
            worker.execute {
                val result = runCatching {
                    val data=HistoricoReceiver.listar(activity.applicationContext)
                    for(i in 0 until data.length()) {
                        val item=data.optJSONObject(i) ?: continue
                        val id=item.optString("miniatura")
                        if (id.isNotBlank()) MiniaturasReceiver.ler(activity.applicationContext,id)?.let { item.put("preview_data",it) }
                    }
                    data.toString()
                }
                handler.post {
                    pending = false
                    if (active && !activity.isDestroyed) result.onSuccess { json ->
                        if (json != last) { last = json; web.evaluateJavascript("mostrar(${JSONObject.quote(json)})",null) }
                    }.onFailure { web.evaluateJavascript("erro(${JSONObject.quote("Não foi possível ler o histórico. Os dados foram preservados.")})",null) }
                }
            }
        }
        handler.postDelayed(this,3000)
    } }
    init {
        // A lista tem rolagem própria dentro do ScrollView da tela principal.
        // Enquanto o dedo estiver na lista, o contêiner externo não deve roubar o gesto.
        web.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_MOVE -> view.parent?.requestDisallowInterceptTouchEvent(true)
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> view.parent?.requestDisallowInterceptTouchEvent(false)
            }
            false
        }
        web.setBackgroundColor(Color.TRANSPARENT); web.settings.javaScriptEnabled=true
        web.settings.allowFileAccess=false; web.settings.allowContentAccess=false; web.settings.blockNetworkLoads=true
        web.webViewClient=object:WebViewClient(){override fun shouldOverrideUrlLoading(view:WebView?,request:WebResourceRequest?)=true}
        val h=(500*activity.resources.displayMetrics.density).toInt()
        parent.addView(web,ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,h))
        val html=activity.assets.open("receiver-eventos.html").bufferedReader().use{it.readText()}
        web.loadDataWithBaseURL("https://receiver.wca.invalid/",html,"text/html","UTF-8",null)
    }
    fun ativar(show:Boolean){active=show;handler.removeCallbacks(refresh);if(show){last="";handler.post(refresh)}}
    fun encerrar(){active=false;handler.removeCallbacksAndMessages(null);web.destroy()}
}
