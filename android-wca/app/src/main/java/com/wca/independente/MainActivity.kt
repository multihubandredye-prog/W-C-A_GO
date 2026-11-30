package com.wca.independente

import android.app.Activity
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var install: Button
    private lateinit var apiStatus: TextView
    private lateinit var startApi: Button
    private val timer = Handler(Looper.getMainLooper())
    private val poll = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                if (install.isEnabled && startApi.isEnabled) worker.execute {
                    val message = ApiLocal.status(applicationContext)
                    ui { apiStatus.text = message }
                }
                timer.postDelayed(this, 5000)
            }
        }
    }
    private fun ui(block: () -> Unit) = runOnUiThread { if (!isFinishing && !isDestroyed) block() }
    private fun installed(packageName: String): Boolean = try {
        packageManager.getPackageInfo(packageName, 0); true
    } catch (_: PackageManager.NameNotFoundException) { false }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val d = resources.displayMetrics.density
            setPadding((20*d).toInt(), (24*d).toInt(), (20*d).toInt(), (32*d).toInt())
            setBackgroundColor(0xff071018.toInt())
        }
        fun line(text: String, size: Float, color: Int): TextView = TextView(this).apply {
            this.text = text; textSize = size; setTextColor(color)
            val d = resources.displayMetrics.density
            setPadding(0, 0, 0, (12*d).toInt())
            panel.addView(this, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        line("WCA INDEPENDENTE", 24f, 0xffb5fb2a.toInt())
        line("Prévia de desenvolvimento • 1.0-dev4", 15f, 0xffd3eeee.toInt())
        line("PREPARAÇÃO DA API", 17f, 0xffb5fb2a.toInt())
        line("Esta etapa baixa os arquivos da última release estável CORE/FULL da API e verifica o SHA-256. Os arquivos ficam apenas neste aplicativo.", 15f, 0xffd3eeee.toInt())
        line("Pasta privada: ${applicationContext.filesDir.absolutePath}/wca-core/", 12f, 0xff8aabb3.toInt())
        status = line("Verificando arquivos locais…", 14f, 0xffd3eeee.toInt())
        install = Button(this).apply {
            text = "PREPARAR ARQUIVOS DA API"
            setOnClickListener { startPreparation() }
            panel.addView(this)
        }
        line("API LOCAL • EXPERIMENTAL", 17f, 0xffb5fb2a.toInt())
        apiStatus = line("Verificando processo local…", 14f, 0xffd3eeee.toInt())
        startApi = Button(this).apply {
            text = "TENTAR INICIAR API"
            setOnClickListener { iniciarApi() }
            panel.addView(this)
        }
        line("Após preparar os arquivos, o aplicativo tenta iniciar a API automaticamente. Esta é uma etapa experimental; o Android pode bloquear o binário. A execução em segundo plano ainda não está garantida.", 14f, 0xffffcf6b.toInt())
        line("Dados da API: ${applicationContext.filesDir.absolutePath}/wca-runtime/", 12f, 0xff8aabb3.toInt())
        line("Esta prévia ainda não substitui o Tasker e não importa dados nem sessões.", 14f, 0xffffcf6b.toInt())
        line("WHATSAPP NO APARELHO", 17f, 0xffb5fb2a.toInt())
        line("WhatsApp: ${if (installed("com.whatsapp")) "encontrado" else "não encontrado"}\nWhatsApp Business: ${if (installed("com.whatsapp.w4b")) "encontrado" else "não encontrado"}", 14f, 0xffd3eeee.toInt())
        line("Seleção, conexão e cliques automáticos ainda não foram implementados. O aplicativo não acessa nem controla o WhatsApp nesta versão.", 14f, 0xff8aabb3.toInt())
        line("PERMISSÕES", 17f, 0xffb5fb2a.toInt())
        line("Nesta prévia, o acesso à internet é concedido na instalação. A acessibilidade ainda não foi implementada; nenhum clique automático é feito.", 14f, 0xffd3eeee.toInt())
        Button(this).apply {
            text = "ABRIR CONFIGURAÇÕES DO APP"
            setOnClickListener {
                runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
                    .onFailure { status.text = "Não foi possível abrir as configurações do aplicativo." }
            }
            panel.addView(this)
        }
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(panel) })
        worker.execute {
            val message = runCatching { Preparacao.status(applicationContext) }.getOrElse { "Não foi possível verificar os arquivos locais." }
            val api = ApiLocal.status(applicationContext)
            ui { status.text = message; apiStatus.text = api }
        }
        timer.postDelayed(poll, 5000)
    }
    private fun startPreparation() {
        install.isEnabled = false; startApi.isEnabled = false
        status.text = "Preparando…"
        worker.execute {
            try {
                val message = Preparacao.preparar(applicationContext) { update -> ui { status.text = update } }
                ui { status.text = message }
                val api = try { ApiLocal.iniciar(applicationContext) { update -> ui { apiStatus.text = update } } }
                catch (e: Exception) { "API OFFLINE — ${e.message ?: "erro inesperado"}." }
                ui { apiStatus.text = api }
            } catch (e: Exception) {
                ui { status.text = "Não foi possível preparar: ${e.message ?: "erro inesperado"}." }
            } finally { ui { install.isEnabled = true; startApi.isEnabled = true } }
        }
    }
    private fun iniciarApi() {
        startApi.isEnabled = false; install.isEnabled = false
        apiStatus.text = "Tentando iniciar a API…"
        worker.execute {
            val api = try { ApiLocal.iniciar(applicationContext) { update -> ui { apiStatus.text = update } } }
            catch (e: Exception) { "API OFFLINE — ${e.message ?: "erro inesperado"}." }
            ui { apiStatus.text = api; startApi.isEnabled = true; install.isEnabled = true }
        }
    }
    override fun onDestroy() { timer.removeCallbacks(poll); worker.shutdown(); super.onDestroy() }
}
