package com.wca.independente

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.util.concurrent.ExecutorService

/** Ações de pareamento só ocorrem após escolha explícita do usuário. */
class Conexoes(private val activity: Activity, parent: LinearLayout, private val worker: ExecutorService) {
    private val panel = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; parent.addView(this) }
    private val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val status = text("Aguardando consulta à API.", 14f)
    private val title = text("CONEXÕES WHATSAPP", 17f, 0xffb5fb2a.toInt())
    private var busy = false
    fun ocupado(): Boolean = busy
    init {
        panel.addView(title); panel.addView(status); panel.addView(list)
        panel.addView(Button(activity).apply { text = "ATUALIZAR CONEXÕES"; setOnClickListener { atualizar(false) } })
        panel.addView(Button(activity).apply { text = "CRIAR NOVA CONEXÃO"; setOnClickListener { confirmarCriacao() } })
    }
    private fun ui(block: () -> Unit) = activity.runOnUiThread { if (!activity.isFinishing && !activity.isDestroyed) block() }
    private fun text(value: String, size: Float, color: Int = 0xffd3eeee.toInt()) = TextView(activity).apply {
        this.text = value; textSize = size; setTextColor(color)
        setPadding(0, 8, 0, 8)
    }
    private fun job(operation: () -> Unit) {
        if (busy) return
        busy = true
        worker.execute {
            try { operation() } catch (e: Exception) { ui { status.text = "Não foi possível concluir: ${e.message ?: "erro"}" } }
            finally { ui { busy = false } }
        }
    }
    fun atualizar(silencioso: Boolean = false) {
        if (busy) return
        if (!silencioso) status.text = "Consultando conexões…"
        job {
            val json = ApiLocal.requisicao(activity.applicationContext, "GET", "/devices")
            val devices = json.optJSONArray("results") ?: org.json.JSONArray()
            val data = (0 until devices.length()).map { devices.getJSONObject(it) }
            ui {
                list.removeAllViews()
                status.text = if (data.isEmpty()) "Nenhuma conexão cadastrada nesta API." else "Conexões nesta API: ${data.size}"
                data.forEach { device ->
                    val id = device.optString("id")
                    if (id.isBlank()) return@forEach
                    val jid = device.optString("jid").takeUnless { it == "null" }.orEmpty()
                    val state = device.optString("state", "desconhecido")
                    val shownName = device.optString("display_name").takeUnless { it.isBlank() || it == "null" } ?: jid.ifBlank { "Conexão" }
                    list.addView(text("$shownName • $state", 14f))
                    // Não iniciamos novo pareamento de um dispositivo com sessão existente.
                    if (jid.isBlank() && state.lowercase() == "disconnected") {
                        list.addView(Button(activity).apply { text = "CONECTAR POR CÓDIGO"; setOnClickListener { pedirTelefone(id) } })
                        list.addView(Button(activity).apply { text = "CONECTAR POR QR CODE"; setOnClickListener { pedirQr(id) } })
                    }
                }
            }
        }
    }
    private fun confirmarCriacao() {
        AlertDialog.Builder(activity).setTitle("Criar conexão")
            .setMessage("Será criado um novo dispositivo nesta API. Nenhuma sessão existente será removida. Continuar?")
            .setNegativeButton("CANCELAR", null).setPositiveButton("CRIAR") { _, _ ->
                status.text = "Criando conexão…"
                job {
                    val result = ApiLocal.requisicao(activity.applicationContext, "POST", "/devices", body = "{}").optJSONObject("results")
                    check(!result?.optString("id").isNullOrBlank()) { "A API não retornou o identificador." }
                    ui { status.text = "Conexão criada. Toque em atualizar para selecionar código ou QR." }
                }
            }.show()
    }
    private fun pedirTelefone(id: String) {
        val input = EditText(activity).apply { hint = "Ex.: 5581XXXXXXXXX"; inputType = InputType.TYPE_CLASS_PHONE }
        AlertDialog.Builder(activity).setTitle("Conectar por código").setMessage("Informe o número com código do país e DDD. A API solicitará um código ao WhatsApp.")
            .setView(input).setNegativeButton("CANCELAR", null).setPositiveButton("GERAR CÓDIGO") { _, _ ->
                val phone = input.text.toString().filter { it.isDigit() }
                if (phone.length !in 12..13) { status.text = "Informe um número com 12 ou 13 dígitos, incluindo país e DDD."; return@setPositiveButton }
                status.text = "Solicitando código ao WhatsApp…"
                job {
                    val encoded = Uri.encode(phone)
                    val result = ApiLocal.requisicao(activity.applicationContext, "GET", "/app/login-with-code?phone=$encoded", id).optJSONObject("results")
                    val code = result?.optString("pair_code").orEmpty()
                    check(code.matches(Regex("[A-Za-z0-9-]{6,20}"))) { "A API não retornou um código válido." }
                    ui { mostrarCodigo(code) }
                }
            }.show()
    }
    private fun mostrarCodigo(code: String) {
        status.text = "Código recebido. A conclusão depende da confirmação no WhatsApp."
        AlertDialog.Builder(activity).setTitle("Código de conexão")
            .setMessage("$code\n\nNo WhatsApp, abra Dispositivos conectados e escolha conectar com número de telefone. Confirme somente se você iniciou esta conexão.")
            .setNegativeButton("FECHAR", null).setPositiveButton("ABRIR WHATSAPP") { _, _ -> escolherWhatsapp() }.show()
    }
    private fun escolherWhatsapp() {
        val options = listOf("WhatsApp" to "com.whatsapp", "WhatsApp Business" to "com.whatsapp.w4b").filter {
            try { activity.packageManager.getPackageInfo(it.second, 0); true } catch (_: Exception) { false }
        }
        if (options.isEmpty()) { status.text = "WhatsApp não encontrado neste aparelho."; return }
        val abrir: (Int) -> Unit = { i ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://settings/linked_devices")).setPackage(options[i].second)
            runCatching { activity.startActivity(intent) }.onFailure { status.text = "Não foi possível abrir a tela de dispositivos. Abra o WhatsApp manualmente." }
        }
        if (options.size == 1) abrir(0)
        else AlertDialog.Builder(activity).setTitle("Escolha o WhatsApp").setItems(options.map { it.first }.toTypedArray()) { _, i -> abrir(i) }.show()
    }
    private fun pedirQr(id: String) {
        AlertDialog.Builder(activity).setTitle("Gerar QR Code")
            .setMessage("A API solicitará um QR Code de vinculação. Confirme a leitura no WhatsApp do aparelho que será conectado.")
            .setNegativeButton("CANCELAR", null).setPositiveButton("GERAR") { _, _ ->
                status.text = "Solicitando QR Code…"
                job {
                    val result = ApiLocal.requisicao(activity.applicationContext, "GET", "/app/login", id).optJSONObject("results")
                    val url = result?.optString("qr_link").orEmpty()
                    val seconds = result?.optInt("qr_duration", 0) ?: 0
                    val bitmap: Bitmap = ApiLocal.imagemQr(url)
                    ui {
                        status.text = "QR gerado. Consulte novamente as conexões após a confirmação."
                        val image = ImageView(activity).apply { setImageBitmap(bitmap); adjustViewBounds = true; layoutParams = ViewGroup.LayoutParams(-1, -2) }
                        AlertDialog.Builder(activity).setTitle("QR Code${if (seconds > 0) " • válido por aproximadamente $seconds s" else ""}")
                            .setView(image).setPositiveButton("FECHAR", null).show()
                    }
                }
            }.show()
    }
}
