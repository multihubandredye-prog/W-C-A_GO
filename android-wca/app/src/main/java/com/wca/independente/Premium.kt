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

/** Apresenta o estado local da licença independentemente das conexões. */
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
        box.addView(Button(activity).apply { text = "IMPORTAR ESTADO DA CENTRAL"; setOnClickListener { importarLicenca() } })
        render()
    }
    private fun ui(block: () -> Unit) = activity.runOnUiThread { if (!activity.isDestroyed && !activity.isFinishing) block() }
    private fun state(): LicencaLocal.State? = runCatching { LicencaLocal.atual(activity) }.getOrNull()
    fun render() {
        val license = state()
        val active = license != null && license.tipo == "premium" && !license.expired
        photo.visibility = if (active) View.VISIBLE else View.GONE
        edit.visibility = if (active) View.VISIBLE else View.GONE
        label.text = when {
            license == null -> "LICENÇA INDISPONÍVEL · importe o arquivo da Central"
            license.expired -> "ASSINATURA EXPIRADA · ${license.nome}\n${license.expiracao} · ${license.origem}"
            active -> "👑 ${license.nome} · PREMIUM ATIVO\nVálido até ${license.expiracao} · ${license.origem}"
            else -> "MODO TESTE · ${license.nome}\nVálido até ${license.expiracao} · ${license.origem}"
        }
        if (active) {
            val picture = if (custom.isFile) BitmapFactory.decodeFile(custom.absolutePath) else null
            if (picture != null) { photo.tag = "custom"; photo.setImageBitmap(picture) }
            else {
                photo.tag = "avatar-padrao"; photo.setImageDrawable(null)
                worker.execute {
                    try {
                        val arr = ApiLocal.requisicao(activity.applicationContext, "GET", "/devices").optJSONArray("results") ?: org.json.JSONArray()
                        val dev = (0 until arr.length()).map { arr.getJSONObject(it) }.firstOrNull { it.optString("state").equals("logged_in", true) && it.optString("jid").isNotBlank() }
                        if (dev != null) ui { if (!custom.exists() && ativoAgora()) avatar(dev.optString("id"), dev.optString("jid"), photo) }
                    } catch (_: Exception) { }
                }
            }
        }
    }
    private fun ativoAgora(): Boolean { val l = state(); return l != null && l.tipo == "premium" && !l.expired }
    private fun importarLicenca() {
        AlertDialog.Builder(activity).setTitle("Importar arquivo da Central")
            .setMessage("Escolha o arquivo .mode-system.log da Central. O Android pode exigir que você habilite a exibição de arquivos ocultos. A importação lê o estado local; ela não é uma verificação no servidor.")
            .setNegativeButton("CANCELAR", null).setPositiveButton("ESCOLHER") { _, _ ->
                activity.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), REQUEST_LICENSE)
            }.show()
    }
    fun receberLicenca(uri: Uri) {
        worker.execute {
            try {
                val data = activity.contentResolver.openInputStream(uri)?.use { input ->
                    val out = java.io.ByteArrayOutputStream(); val buffer = ByteArray(1024)
                    while (true) { val n = input.read(buffer); if (n < 0) break; check(out.size() + n <= 8192); out.write(buffer, 0, n) }; out.toString("UTF-8")
                } ?: error("Arquivo indisponível")
                LicencaLocal.importar(activity, data)
                ui { render() }
            } catch (_: Exception) { ui { AlertDialog.Builder(activity).setMessage("Não foi possível importar o arquivo da Central. Verifique o formato e tente novamente.").setPositiveButton("OK", null).show() } }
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
    companion object { const val REQUEST_PHOTO = 2091; const val REQUEST_LICENSE = 2092 }
}
