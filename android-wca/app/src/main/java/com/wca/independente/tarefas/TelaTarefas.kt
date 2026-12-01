package com.wca.independente.tarefas

import android.app.Activity
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.wca.independente.ApiLocal
import com.wca.independente.IdiomaWca
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ExecutorService

/** Editor local. A WebView não tem acesso direto à rede, arquivos ou URIs. */
class TelaTarefas(private val activity: Activity, parent: ViewGroup, private val worker: ExecutorService,
                  private val escolher: (String, (Uri?) -> Unit) -> Unit) {
    private val main=Handler(Looper.getMainLooper())
    private val web=WebView(activity)
    @Volatile private var encerrada=false
    private fun js(code: String) { main.post { if (!encerrada && !activity.isDestroyed && !activity.isFinishing) web.evaluateJavascript(code,null) } }
    private fun erro(t: Throwable) = t.message?.take(240) ?: "Não foi possível concluir a operação."
    private val bridge = object {
        @JavascriptInterface fun carregar() {
            worker.execute {
                runCatching { ArmazenamentoFluxos.listar(activity.applicationContext) }
                    .onSuccess { js("carregar(${JSONObject.quote(it)})") }
                    .onFailure { js("erroEditor(${JSONObject.quote(erro(it))})") }
                runCatching {
                    val result=ApiLocal.listaDispositivos(ApiLocal.requisicao(activity.applicationContext,"GET","/devices"))
                    val saida=JSONArray()
                    for (i in 0 until result.length()) {
                        val d=result.optJSONObject(i) ?: continue
                        val conta=d.optString("jid").substringBefore('@').substringBefore(':')
                        val id=d.optString("id")
                        if (d.optString("state").equals("logged_in",true) && conta.matches(Regex("[0-9]{5,20}")) && id.isNotBlank()) {
                            saida.put(JSONObject().put("conta",conta).put("dispositivo",id).put("nome",d.optString("display_name").ifBlank { conta }))
                        }
                    }
                    saida.toString()
                }.onSuccess { js("carregarContas(${JSONObject.quote(it)})") }
                    .onFailure { js("erroContas()") }
            }
        }
        @JavascriptInterface fun salvar(json: String) {
            if (json.length > 2_000_000) { js("salvo(false,${JSONObject.quote("Rascunhos muito grandes.")})"); return }
            worker.execute {
                runCatching { ArmazenamentoFluxos.salvar(activity.applicationContext,json) }
                    .onSuccess { js("salvo(true,${JSONObject.quote("Rascunho salvo.")})") }
                    .onFailure { js("salvo(false,${JSONObject.quote(erro(it))})") }
            }
        }
        @JavascriptInterface fun escolherMidia(tipo: String) {
            val mime=when(tipo){"IMAGEM"->"image";"AUDIO"->"audio";"VIDEO"->"video";else->return}
            main.post {
                if (!encerrada && !activity.isDestroyed) escolher(mime) { uri ->
                    if (uri==null) js("midiaRecebida('',${JSONObject.quote("Nenhuma mídia selecionada.")})")
                    else worker.execute {
                        runCatching { ArmazenamentoFluxos.importar(activity.applicationContext,uri,mime) }
                            .onSuccess { js("midiaRecebida(${JSONObject.quote(it)},'')") }
                            .onFailure { js("midiaRecebida('',${JSONObject.quote(erro(it))})") }
                    }
                }
            }
        }
    }
    init {
        web.setBackgroundColor(Color.TRANSPARENT)
        web.settings.javaScriptEnabled=true; web.settings.allowFileAccess=false; web.settings.allowContentAccess=false
        web.settings.blockNetworkLoads=true; web.settings.domStorageEnabled=false
        web.webViewClient=object: WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?)=true
        }
        web.addJavascriptInterface(bridge,"FluxosBridge")
        parent.addView(web,ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT))
        val html=activity.assets.open("tarefas-editor.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
        web.loadDataWithBaseURL("https://tarefas.wca.invalid/",IdiomaWca.html(activity,html),"text/html","UTF-8",null)
    }
    fun encerrar() { encerrada=true; web.removeJavascriptInterface("FluxosBridge"); (web.parent as? ViewGroup)?.removeView(web); web.destroy() }
}
