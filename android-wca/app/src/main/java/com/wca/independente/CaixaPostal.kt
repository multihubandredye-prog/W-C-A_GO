package com.wca.independente

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.media.MediaPlayer
import java.io.File
import java.io.FileInputStream
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ExecutorService

/** Prévia somente leitura: nenhuma alteração é enviada à API ou ao .env. */
class CaixaPostal(private val activity: Activity, private val worker: ExecutorService) {
    private val handler = Handler(Looper.getMainLooper())
    private fun ui(f: () -> Unit) = handler.post { if (!activity.isDestroyed && !activity.isFinishing) f() }
    fun abrir() {
        val web = WebView(activity)
        var audioPlayer: MediaPlayer? = null
        fun liberarPlayer() { val anterior=audioPlayer; audioPlayer=null; runCatching { anterior?.reset() }; runCatching { anterior?.release() } }
        val dialog = object : Dialog(activity) {
            override fun dismiss() { liberarPlayer(); super.dismiss(); web.removeJavascriptInterface("Postal"); web.destroy() }
        }
        var generation = 0
        val idPermitidos = java.util.concurrent.atomic.AtomicReference<Set<String>>(emptySet())
        web.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT)
        web.setBackgroundColor(Color.TRANSPARENT); web.settings.javaScriptEnabled = true
        web.settings.allowFileAccess=false; web.settings.allowContentAccess=false; web.settings.blockNetworkLoads=true
        web.webViewClient = object : WebViewClient() { override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = true }
        web.addJavascriptInterface(object {
            @JavascriptInterface fun fechar() { ui { if (dialog.isShowing) dialog.dismiss() } }
            @JavascriptInterface fun pararAudio() { ui {
                if (dialog.isShowing) { liberarPlayer(); web.evaluateJavascript("audioState(false,${JSONObject.quote("Reprodução interrompida.")})", null) }
            } }
            @JavascriptInterface fun testarAudio(caminho: String) { ui {
                if (!dialog.isShowing) return@ui
                liberarPlayer()
                val player = MediaPlayer()
                try {
                    require(caminho.length in 1..4096 && !caminho.contains('\u0000')) { "Caminho inválido." }
                    val raiz = File("/storage/emulated/0").canonicalFile
                    val arquivo = File(caminho).canonicalFile
                    require(arquivo.path.startsWith(raiz.path + File.separator)) { "Escolha um arquivo do armazenamento compartilhado." }
                    require(arquivo.extension.lowercase() in setOf("mp3", "opus", "ogg", "wav", "m4a", "aac", "flac")) { "Formato de áudio não aceito." }
                    require(arquivo.isFile && arquivo.canRead() && arquivo.length() in 1..20_000_000) { "Arquivo indisponível, vazio ou maior que 20 MB." }
                    audioPlayer=player
                    player.setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    FileInputStream(arquivo).use { player.setDataSource(it.fd) }
                    player.setOnPreparedListener { p ->
                        if (dialog.isShowing && audioPlayer === p) { p.start(); web.evaluateJavascript("audioState(true,${JSONObject.quote("Reproduzindo no aparelho. Isso não é uma chamada.")})", null) }
                    }
                    player.setOnCompletionListener { p ->
                        if (audioPlayer === p) { liberarPlayer(); if (dialog.isShowing) web.evaluateJavascript("audioState(false,${JSONObject.quote("Reprodução concluída.")})", null) }
                    }
                    player.setOnErrorListener { p, _, _ ->
                        if (audioPlayer === p) { liberarPlayer(); if (dialog.isShowing) web.evaluateJavascript("audioState(false,${JSONObject.quote("Não foi possível reproduzir este áudio no aparelho.")})", null) }; true
                    }
                    player.prepareAsync()
                } catch (e: Exception) {
                    if (audioPlayer === player) liberarPlayer() else runCatching { player.release() }
                    val msg=e.message?.take(180) ?: "Não foi possível abrir o áudio."
                    if (dialog.isShowing) web.evaluateJavascript("audioState(false,${JSONObject.quote(msg)})", null)
                }
            } }
            @JavascriptInterface fun dispositivos() {
                val seq = synchronized(this@CaixaPostal) { ++generation }
                worker.execute {
                    val result = runCatching {
                        val response=ApiLocal.requisicao(activity.applicationContext,"GET","/devices")
                        val list=ApiLocal.listaDispositivos(response);val out=JSONArray();val ids=mutableSetOf<String>()
                        for (i in 0 until list.length()) {
                            val d=list.optJSONObject(i) ?: continue
                            val id=d.optString("id");val jid=d.optString("jid").takeUnless { it=="null" }.orEmpty()
                            if(id.isBlank() || jid.isBlank() || !d.optString("state").equals("logged_in",true)) continue
                            val phone=jid.substringBefore('@').substringBefore(':').filter(Char::isDigit)
                            if(phone.isEmpty()) continue
                            ids.add(id)
                            val name=d.optString("display_name").takeUnless { it.isBlank() || it=="null" } ?: phone
                            out.put(JSONObject().put("id",id).put("name",name.take(120)).put("phone",phone))
                        }
                        out to ids.toSet()
                    }
                    ui {
                        if (!dialog.isShowing || synchronized(this@CaixaPostal) { seq != generation }) return@ui
                        result.onSuccess { (items, ids) -> idPermitidos.set(ids); web.evaluateJavascript("devices($items)",null) }
                            .onFailure { web.evaluateJavascript("error(${JSONObject.quote("Não foi possível carregar os WhatsApps. Verifique se a API está online.")})",null) }
                    }
                }
            }
            @JavascriptInterface fun carregar(id: String) {
                if (id !in idPermitidos.get()) return
                worker.execute {
                    val result=runCatching {
                        val response=ApiLocal.requisicao(activity.applicationContext,"GET","/call/auto-contacts",id)
                        check(response.optString("code")=="SUCCESS")
                        val list=response.optJSONArray("results") ?: JSONArray();val out=JSONArray()
                        for(i in 0 until list.length()) {
                            val c=list.optJSONObject(i) ?: continue; val n=c.optString("number")
                            if(n.matches(Regex("[1-9][0-9]{6,14}"))) out.put(JSONObject().put("number",n).put("name",c.optString("name").take(120)))
                        }
                        out
                    }
                    ui {
                        if (!dialog.isShowing || id !in idPermitidos.get()) return@ui
                        val data=JSONObject().put("id",id).put("policy",JSONObject()).put("contacts",result.getOrElse { JSONArray() })
                            .put("message",if(result.isSuccess) "Contatos carregados. Regras ainda não podem ser aplicadas nesta prévia." else "Contatos indisponíveis. Você pode testar a inclusão manual.")
                        web.evaluateJavascript("policy($data)",null)
                    }
                }
            }
        },"Postal")
        val html=activity.assets.open("caixa-postal.html").bufferedReader().use{it.readText()}
        dialog.setContentView(web);dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT));dialog.setCanceledOnTouchOutside(true)
        dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.setOnShowListener { val dm=activity.resources.displayMetrics;dialog.window?.setLayout((dm.widthPixels-(20*dm.density).toInt()).coerceAtMost((600*dm.density).toInt()),(dm.heightPixels*.9f).toInt()) }
        web.loadDataWithBaseURL("https://caixapostal.wca.invalid/",html,"text/html","UTF-8",null);dialog.show()
    }
}
