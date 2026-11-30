package com.wca.independente

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/** Consulta ou envia pedido somente após ação explícita. Não rebaixa licença em resposta ambígua. */
object PremiumOnline {
    private const val BASE = "https://wca-api-three-alpha.vercel.app"
    private fun call(path: String, body: JSONObject? = null): JSONObject {
        val connection = URL(BASE + path).openConnection() as HttpURLConnection
        connection.connectTimeout = 10000; connection.readTimeout = 20000; connection.instanceFollowRedirects = false
        connection.setRequestProperty("Accept", "application/json")
        if (body != null) {
            connection.requestMethod = "POST"; connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            check(text.length <= 200_000) { "Resposta inválida." }
            val data = JSONObject(text)
            check(code in 200..299 && data.optBoolean("success", true)) { data.optString("error", "Não foi possível concluir a solicitação.").take(200) }
            return data
        } finally { connection.disconnect() }
    }
    fun verificar(context: Context): String {
        val phone = RegistroDispositivos.telefonePrincipal(context)
        require(phone.length in 10..15) { "Conecte primeiro um número principal." }
        val data = call("/?phone=$phone")
        val status = data.optString("status").lowercase()
        if (status == "premium" || status == "expired") {
            val expiration = LocalDate.parse(data.getString("expiracao"))
            check(status != "expired" || expiration.isBefore(LocalDate.now())) { "O estado e a data da assinatura são inconsistentes." }
            val state = LicencaLocal.salvarVerificada(context, data.optString("nome"), expiration)
            return "${if (state.expired) "ASSINATURA EXPIRADA" else "PREMIUM ATIVO"}\n${state.nome}\nVálido até ${state.expiracao}"
        }
        return "O servidor retornou: ${status.ifBlank { "indisponível" }}. A licença anterior foi preservada; confira novamente ou fale com o suporte."
    }
    fun solicitar(context: Context, name: String, plan: String, amount: String): String {
        val phone = RegistroDispositivos.telefonePrincipal(context)
        require(phone.length in 10..15) { "Conecte primeiro um número principal." }
        require(name.trim().length >= 2) { "Informe seu nome." }
        val body = JSONObject().put("name", name.trim()).put("phone", phone).put("plan", plan).put("amount", amount).put("updatePending", false).put("requestId", "")
        val result = call("/api/premium/request", body)
        return result.optString("message").ifBlank { "Pedido registrado. Aguarde a confirmação do desenvolvedor." }
    }
}
