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
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Solicitação explícita e confirmada; consulta não cria pedido nem modifica a licença. */
class RenovacaoPremium(private val activity: Activity, private val phone: String) {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val consultando = AtomicBoolean(false)
    private val enviando = AtomicBoolean(false)
    @Volatile private var podeEnviar = false
    private val planos = arrayOf("1 mês", "3 meses", "6 meses", "1 ano")
    private val precos = arrayOf("R$ 35,00", "R$ 100,00", "R$ 200,00", "R$ 400,00")
    private fun pendente(data: JSONObject): JSONObject? {
        val lista = data.optJSONArray("pendingRequests")
        if (lista != null) for (i in lista.length()-1 downTo 0) {
            val p = lista.optJSONObject(i) ?: continue
            return p
        }
        val item = data.optJSONObject("pendingRequest")
        if (item != null && item.optString("status") == "pending_activation") return item
        return if (data.optString("status") == "pending_activation") data else null
    }
    fun abrir() {
        val local = runCatching { LicencaLocal.atual(activity.applicationContext) }.getOrNull()
        val nome = local?.takeIf { it.tipo == "premium" }?.nome?.takeUnless { it.isBlank() || it.equals("Premium", true) || it.equals("Teste", true) }.orEmpty()
        val initial = JSONObject().put("name", nome).put("renew", local?.tipo == "premium" || local?.expired == true)
        val encoded = Base64.encodeToString(initial.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val web = WebView(activity)
        var pageReady = false
        var resultadoConsulta: JSONObject? = null
        val dialog = object : Dialog(activity) {
            override fun dismiss() { super.dismiss(); web.removeJavascriptInterface("PremiumForm"); web.destroy(); worker.shutdown() }
        }
        fun atualizarConsulta() {
            val result = resultadoConsulta ?: return
            if (pageReady && dialog.isShowing) web.evaluateJavascript("consulta(${result})", null)
        }
        fun consultarStatus() {
            if (!consultando.compareAndSet(false, true)) return
            podeEnviar = false
            worker.execute {
                val result = runCatching {
                    val data = PremiumOnline.consultarRenovacao(activity.applicationContext, phone)
                    val pending = pendente(data)
                    val serverName = data.optString("nome").ifBlank { data.optString("name") }.trim().take(100)
                        .takeUnless { it.equals("Teste", true) || it.equals("Premium", true) || it == "null" }.orEmpty()
                    // A Central não exige registered. Seu servidor só inclui pendingRequests
                    // quando há pendências; o status teste isolado também pode ser fallback de erro.
                    val uncertain = pending == null && data.optString("status").equals("teste", true) && !data.has("registered")
                    val message = if (pending != null) {
                        val plan = pending.optString("requestedPlan").ifBlank { pending.optString("plan") }.take(50)
                        val amount = pending.optString("requestedAmount").ifBlank { pending.optString("amount") }.take(40)
                        val whenSent = pending.optString("lastRequestAtBR").take(50)
                        "Já existe um pedido para este número." + (if (plan.isNotBlank()) "\nPlano: $plan" else "") + (if (amount.isNotBlank()) " · $amount" else "") + (if (whenSent.isNotBlank()) "\nEnviado em: $whenSent" else "") + "\nAguarde o retorno do desenvolvedor."
                    } else if (uncertain) "Não foi possível confirmar os pedidos pendentes. Confira seus pedidos anteriores antes de enviar."
                    else ""
                    JSONObject().put("name", serverName).put("pending", pending != null).put("uncertain", uncertain).put("error", false).put("message", message)
                }.getOrElse { JSONObject().put("name", "").put("pending", false).put("error", true).put("message", "Não foi possível consultar os pedidos. Tente novamente antes de enviar.") }
                consultando.set(false)
                podeEnviar = !result.optBoolean("error") && !result.optBoolean("pending")
                main.post { if (!activity.isFinishing && !activity.isDestroyed) { resultadoConsulta = result; atualizarConsulta() } }
            }
        }
        web.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        web.setBackgroundColor(Color.TRANSPARENT); web.settings.javaScriptEnabled = true
        web.settings.allowFileAccess = false; web.settings.allowContentAccess = false; web.settings.blockNetworkLoads = true
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?) = true
            override fun onPageFinished(view: WebView?, url: String?) { pageReady = true; atualizarConsulta() }
        }
        web.addJavascriptInterface(object {
            @JavascriptInterface fun fechar() { main.post { if (dialog.isShowing) dialog.dismiss() } }
            @JavascriptInterface fun consultar() { if (dialog.isShowing && !worker.isShutdown) consultarStatus() }
            @JavascriptInterface fun enviar(nome: String, index: Int) {
                val name = nome.trim()
                if (name.length !in 2..100 || index !in planos.indices || name.any { it.code < 32 } || !podeEnviar || !enviando.compareAndSet(false, true)) return
                worker.execute {
                    val result = runCatching {
                        val latest = PremiumOnline.consultarRenovacao(activity.applicationContext, phone)
                        check(pendente(latest) == null) { "Já existe um pedido pendente para esse número." }
                        PremiumOnline.solicitar(activity.applicationContext, name, planos[index], precos[index], phone)
                    }
                    enviando.set(false)
                    main.post {
                        if (activity.isFinishing || activity.isDestroyed) return@post
                        if (result.isSuccess) {
                            if (dialog.isShowing) dialog.dismiss()
                            DialogoWca.Builder(activity).setTitle("Pedido Premium").setMessage(result.getOrThrow()).setPositiveButton("FECHAR", null).show()
                        } else if (dialog.isShowing) {
                            podeEnviar = false
                            val message = "Não foi possível confirmar o envio. Verifique os pedidos pendentes antes de tentar novamente."
                            web.evaluateJavascript("falha(${JSONObject.quote(message)})", null)
                        } else {
                            DialogoWca.Builder(activity).setTitle("Pedido Premium").setMessage("Não foi possível confirmar o envio. Verifique os pedidos pendentes antes de tentar novamente.").setPositiveButton("FECHAR", null).show()
                        }
                    }
                }
            }
        }, "PremiumForm")
        val html = activity.assets.open("renovacao-premium.html").bufferedReader().use { it.readText() }.replace("__INITIAL__", encoded)
        dialog.setContentView(web); dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT)); dialog.setCanceledOnTouchOutside(true)
        dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.setOnShowListener { val d = activity.resources.displayMetrics; dialog.window?.setLayout((d.widthPixels-(32*d.density).toInt()).coerceAtMost((470*d.density).toInt()), (d.heightPixels*.84f).toInt()) }
        web.loadDataWithBaseURL("https://renovacao.wca.invalid/", html, "text/html", "UTF-8", null)
        dialog.show(); consultarStatus()
    }
}
