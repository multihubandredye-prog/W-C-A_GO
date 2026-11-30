package com.wca.independente

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Outline
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.time.LocalDate
import java.util.concurrent.ExecutorService
import javax.net.ssl.HttpsURLConnection

/** Estado baseado na resposta do serviço da Central, não na existência de WhatsApp conectado. */
class Premium(private val activity: Activity, parent: LinearLayout, private val worker: ExecutorService, private val avatar: (String, String, ImageView) -> Unit) {
    private val prefs = activity.getSharedPreferences("premium_wca", Context.MODE_PRIVATE)
    private val custom = File(activity.filesDir, "foto-personalizada-wca")
    private val box = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; parent.addView(this) }
    private val photo = ImageView(activity).apply {
        val d = activity.resources.displayMetrics.density
        layoutParams = LinearLayout.LayoutParams((88*d).toInt(), (88*d).toInt())
        setBackgroundColor(0xff153643.toInt()); scaleType = ImageView.ScaleType.CENTER_CROP
        outlineProvider = object : ViewOutlineProvider() { override fun getOutline(view: View, outline: Outline) { outline.setOval(0,0,view.width,view.height) } }; clipToOutline = true
        contentDescription = "Foto do perfil Premium"
    }
    private val label = TextView(activity).apply { gravity = Gravity.CENTER; textSize = 17f; setTextColor(0xffb5fb2a.toInt()) }
    private val edit = Button(activity).apply { text = "ALTERAR FOTO"; setOnClickListener { editar() } }
    init {
        box.addView(photo); box.addView(label); box.addView(edit)
        box.addView(Button(activity).apply { text = "VERIFICAR PREMIUM"; setOnClickListener { escolherNumero() } })
        render()
    }
    private fun ui(block: () -> Unit) = activity.runOnUiThread { if (!activity.isDestroyed && !activity.isFinishing) block() }
    private fun ativo(): Boolean = prefs.getString("status", "") == "premium" && runCatching { !LocalDate.parse(prefs.getString("expiracao", "")).isBefore(LocalDate.now()) }.getOrDefault(false)
    fun render() {
        val active = ativo()
        photo.visibility = if (active) View.VISIBLE else View.GONE
        edit.visibility = if (active) View.VISIBLE else View.GONE
        label.text = if (active) "👑 ${prefs.getString("nome", "Premium")} · PREMIUM ATIVO\nVálido até ${prefs.getString("expiracao", "")}" else "Premium não verificado ou inativo"
        if (active) {
            val picture = if (custom.isFile) BitmapFactory.decodeFile(custom.absolutePath) else null
            if (picture != null) { photo.tag = "custom"; photo.setImageBitmap(picture) }
            else {
                photo.tag = "avatar-" + prefs.getString("device_id", "")
                photo.setImageDrawable(null)
                val id = prefs.getString("device_id", "").orEmpty(); val jid = prefs.getString("jid", "").orEmpty()
                if (id.isNotEmpty() && jid.isNotEmpty()) avatar(id, jid, photo)
            }
        }
    }
    private fun escolherNumero() {
        label.text = "Consultando conexões…"
        worker.execute {
            try {
                val arr = ApiLocal.requisicao(activity.applicationContext, "GET", "/devices").optJSONArray("results") ?: org.json.JSONArray()
                val options = (0 until arr.length()).map { arr.getJSONObject(it) }.filter {
                    it.optString("state").equals("logged_in", true) && it.optString("jid").endsWith("@s.whatsapp.net") && it.optString("jid").substringBefore('@').matches(Regex("[0-9]{10,15}"))
                }
                ui {
                    render()
                    if (options.isEmpty()) { AlertDialog.Builder(activity).setMessage("Nenhum número conectado disponível para verificar. Atualize as conexões e tente novamente.").setPositiveButton("OK", null).show(); return@ui }
                    val names = options.map { (it.optString("display_name").ifBlank { "WhatsApp" }) + " • " + it.optString("jid").substringBefore('@') }.toTypedArray()
                    AlertDialog.Builder(activity).setTitle("Número principal para Premium").setItems(names) { _, i -> confirmar(options[i]) }.setNegativeButton("CANCELAR", null).show()
                }
            } catch (e: Exception) { ui { render(); AlertDialog.Builder(activity).setMessage("Não foi possível consultar as conexões. Confira se a API está online.").setPositiveButton("OK", null).show() } }
        }
    }
    private fun confirmar(device: JSONObject) {
        val phone = device.optString("jid").substringBefore('@')
        AlertDialog.Builder(activity).setTitle("Verificar Premium?").setMessage("O número $phone será enviado ao servidor Premium usado pela Central. Continuar?")
            .setNegativeButton("CANCELAR", null).setPositiveButton("VERIFICAR") { _, _ -> verificar(device) }.show()
    }
    private fun verificar(device: JSONObject) {
        label.text = "Verificando Premium…"
        worker.execute {
            try {
                val jid = device.optString("jid"); val phone = jid.substringBefore('@')
                val c = URL("https://wca-api-three-alpha.vercel.app/?phone=${Uri.encode(phone)}").openConnection() as HttpsURLConnection
                c.instanceFollowRedirects = false; c.connectTimeout = 15000; c.readTimeout = 20000
                val data = try {
                    check(c.responseCode == 200)
                    val text = c.inputStream.bufferedReader().use { it.readText() }; check(text.length <= 65536); JSONObject(text)
                } finally { c.disconnect() }
                val state = data.optString("status").lowercase(); val expiration = data.optString("expiracao")
                val date = runCatching { LocalDate.parse(expiration) }.getOrNull()
                val isActive = state == "premium" && date != null && !date.isBefore(LocalDate.now())
                prefs.edit().putString("status", if (isActive) "premium" else "inativo")
                    .putString("nome", data.optString("nome").take(120)).putString("expiracao", expiration)
                    .putString("device_id", device.optString("id")).putString("jid", jid).apply()
                ui { render(); AlertDialog.Builder(activity).setMessage(if (isActive) "Premium confirmado para $phone." else "Premium ativo não encontrado para $phone.").setPositiveButton("OK", null).show() }
            } catch (_: Exception) { ui { render(); AlertDialog.Builder(activity).setMessage("Não foi possível verificar no servidor. O último estado salvo foi mantido; tente novamente.").setPositiveButton("OK", null).show() } }
        }
    }
    private fun editar() {
        AlertDialog.Builder(activity).setTitle("Foto de perfil")
            .setItems(arrayOf("Escolher imagem", "Usar foto do WhatsApp")) { _, which ->
                if (which == 0) activity.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), REQUEST_PHOTO)
                else { custom.delete(); render() }
            }.setNegativeButton("CANCELAR", null).show()
    }
    fun receberFoto(uri: Uri) {
        worker.execute {
            try {
                val bytes = activity.contentResolver.openInputStream(uri)?.use { input ->
                    val out = java.io.ByteArrayOutputStream(); val b = ByteArray(8192)
                    while (true) { val n = input.read(b); if (n < 0) break; check(out.size() + n <= 8_000_000); out.write(b,0,n) }; out.toByteArray()
                } ?: error("Imagem indisponível")
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                check(opts.outWidth in 1..4096 && opts.outHeight in 1..4096)
                check(BitmapFactory.decodeByteArray(bytes, 0, bytes.size) != null)
                val atomic = android.util.AtomicFile(custom); val stream = atomic.startWrite()
                try { stream.write(bytes); atomic.finishWrite(stream) } catch (e: Exception) { atomic.failWrite(stream); throw e }
                ui { render() }
            } catch (_: Exception) { ui { AlertDialog.Builder(activity).setMessage("Não foi possível abrir a imagem. Escolha uma imagem válida de até 8 MB.").setPositiveButton("OK", null).show() } }
        }
    }
    companion object { const val REQUEST_PHOTO = 2091 }
}
