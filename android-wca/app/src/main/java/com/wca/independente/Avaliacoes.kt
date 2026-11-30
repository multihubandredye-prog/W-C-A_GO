package com.wca.independente

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ExecutorService

/** Interface local; somente requisições explícitas ao serviço de avaliações da Central. */
class Avaliacoes(private val activity: Activity, private val worker: ExecutorService) {
    private val handler = Handler(Looper.getMainLooper())
    private val endpoint = "https://vercel-api-wca-reviews.vercel.app/api/reviews"
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun phone() = RegistroDispositivos.telefonePrincipal(activity.applicationContext)
    private fun request(method: String, query: String = "", body: JSONObject? = null): JSONObject {
        val c = URL(endpoint + query).openConnection() as HttpURLConnection
        c.requestMethod = method; c.connectTimeout = 10_000; c.readTimeout = 20_000; c.instanceFollowRedirects = false
        c.setRequestProperty("Accept", "application/json"); c.useCaches = false
        try {
            if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type", "application/json; charset=utf-8"); c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) } }
            val status = c.responseCode
            val stream = if (status in 200..299) c.inputStream else c.errorStream
            val bytes = java.io.ByteArrayOutputStream()
            stream?.use { input ->
                val buf = ByteArray(8192)
                while (true) { val n = input.read(buf); if (n < 0) break; check(bytes.size() + n <= 2_000_000) { "Resposta muito grande." }; bytes.write(buf, 0, n) }
            }
            val json = runCatching { JSONObject(bytes.toString("UTF-8")) }.getOrElse { error("Resposta inválida do serviço de avaliações.") }
            check(status in 200..299 && json.optBoolean("success", false)) { json.optString("message", json.optString("error", "Não foi possível concluir (HTTP $status). ")).take(240) }
            return json
        } finally { c.disconnect() }
    }
    private fun sanitizedReviews(json: JSONObject, current: String): JSONArray {
        val data = json.optJSONArray("data") ?: error("Lista de avaliações indisponível.")
        check(data.length() <= 5000) { "Lista de avaliações muito grande." }
        val out = JSONArray()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val raw = item.opt("note"); val note = when (raw) {
                is Number -> raw.toInt()
                is String -> raw.toIntOrNull() ?: raw.count { it == '⭐' }
                else -> 0
            }.coerceIn(0, 5)
            val r = JSONObject().put("id", item.optString("id").take(200)).put("user", item.optString("user", "Anônimo").take(60))
                .put("text", item.optString("text").take(1000)).put("note", note).put("likes", item.optInt("likes", 0).coerceAtLeast(0))
                .put("createdAt", item.optString("createdAt").take(80)).put("mine", item.optString("phone").filter { it.isDigit() } == current)
            val replies = JSONArray(); val source = item.optJSONArray("replies")
            if (source != null) for (j in 0 until minOf(source.length(), 100)) {
                val reply = source.optJSONObject(j) ?: continue
                replies.put(JSONObject().put("user", reply.optString("user", "Desenvolvedor").take(60)).put("text", reply.optString("text").take(1000)))
            }
            if (replies.length() == 0) {
                val reply = item.opt("reply") ?: item.opt("developerReply") ?: item.opt("adminReply") ?: item.opt("response")
                val content = when (reply) { is String -> reply; is JSONObject -> reply.optString("text", reply.optString("message")); else -> "" }
                if (content.isNotBlank()) replies.put(JSONObject().put("user", "Desenvolvedor").put("text", content.take(1000)))
            }
            r.put("replies", replies); out.put(r)
        }
        return out
    }
    fun abrir() {
        val current = phone()
        if (current.length !in 7..15) {
            DialogoWca.Builder(activity).setTitle("Conexão necessária").setMessage("Conecte um número principal para avaliar o projeto.").setPositiveButton("FECHAR", null).show(); return
        }
        val license = runCatching { LicencaLocal.atual(activity) }.getOrNull()
        val name = license?.nome?.takeUnless { it == "Teste" }.orEmpty()
        val initial = JSONObject().put("phone", current).put("name", name)
        val html = activity.assets.open("avaliacoes.html").bufferedReader().use { it.readText() }
            .replace("__DADOS_INICIAIS__", Base64.encodeToString(initial.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
        val web = WebView(activity)
        val dialog = object : Dialog(activity) {
            override fun dismiss() { super.dismiss(); web.removeJavascriptInterface("ReviewBridge"); web.destroy() }
        }
        web.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        web.setBackgroundColor(Color.TRANSPARENT); web.settings.javaScriptEnabled = true
        web.settings.allowFileAccess = false; web.settings.allowContentAccess = false; web.settings.blockNetworkLoads = true
        web.webViewClient = object : WebViewClient() { override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = true }
        web.addJavascriptInterface(object {
            @JavascriptInterface fun close() { handler.post { if (dialog.isShowing) dialog.dismiss() } }
            @JavascriptInterface fun action(action: String, input: String) {
                if (action !in setOf("list", "post", "edit", "delete", "like") || input.length > 5000) return
                worker.execute {
                    val result = runCatching {
                        check(phone() == current) { "O número principal mudou. Abra as avaliações novamente." }
                        val data = JSONObject(input)
                        if (action == "list") JSONObject().put("ok", true).put("kind", "list").put("items", sanitizedReviews(request("GET"), current))
                        else {
                            val id = data.optString("id").take(200)
                            if (action != "post") require(id.isNotBlank()) { "Avaliação inválida." }
                            val query = "?id=${enc(id)}&phone=${enc(current)}"
                            when (action) {
                                "post", "edit" -> {
                                    val user = data.optString("user").trim(); val text = data.optString("text").trim(); val note = data.optInt("note")
                                    require(user.length in 2..50 && text.length in 2..1000 && note in 1..5 && !text.contains('<') && !text.contains('>') && !text.any { it.code in 0..8 || it.code in 11..12 || it.code in 14..31 || it.code in 127..159 }) { "Confira o nome, as estrelas e o comentário." }
                                    val body = JSONObject().put("user", user).put("text", text).put("note", note).put("phone", current)
                                    if (action == "post") request("POST", body = body) else request("PUT", query, body)
                                }
                                "delete" -> request("DELETE", query)
                                "like" -> request("PUT", "?id=${enc(id)}&action=like&phone=${enc(current)}", JSONObject().put("action", "like").put("phone", current))
                            }
                            JSONObject().put("ok", true).put("kind", action).put("message", "Operação confirmada pelo serviço.")
                        }
                    }.getOrElse {
                        val msg = if (action != "list" && it is java.net.SocketTimeoutException) "O serviço demorou para responder. A operação pode ter sido concluída; atualize a lista antes de tentar novamente." else it.message?.take(240) ?: "Não foi possível acessar as avaliações."
                        JSONObject().put("ok", false).put("message", msg)
                    }
                    handler.post { if (dialog.isShowing && !activity.isDestroyed) web.evaluateJavascript("response(${JSONObject.quote(result.toString())})", null) }
                }
            }
        }, "ReviewBridge")
        dialog.setContentView(web); dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.setOnShowListener { val dm = activity.resources.displayMetrics; dialog.window?.setLayout((dm.widthPixels - (20*dm.density).toInt()).coerceAtMost((600*dm.density).toInt()), (dm.heightPixels*.88f).toInt()) }
        web.loadDataWithBaseURL("https://avaliacoes.wca.invalid/", html, "text/html", "UTF-8", null); dialog.show()
    }
}
