package com.wca.independente

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import android.os.Build
import android.os.PowerManager
import android.os.Handler
import android.os.Looper
import android.view.View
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
    private lateinit var permissionSection: LinearLayout
    private lateinit var conexoes: Conexoes
    private lateinit var premium: Premium
    private var apiOnlineReported = false
    private val notificationPermissionRequest = 100
    private val timer = Handler(Looper.getMainLooper())
    private val poll = object : Runnable {
        override fun run() {
            if (!isFinishing && !isDestroyed) {
                if (install.isEnabled && startApi.isEnabled && (!::conexoes.isInitialized || !conexoes.ocupado())) worker.execute {
                    val message = ApiLocal.status(applicationContext)
                    ui { setApiStatus(message) }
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
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val d = resources.displayMetrics.density
            setPadding((20*d).toInt(), (24*d).toInt(), (20*d).toInt(), (32*d).toInt())
            setBackgroundColor(0xff071018.toInt())
        }
        // Reservar espaço para a barra de status e a navegação em telas edge-to-edge.
        root.setOnApplyWindowInsetsListener { view, insets ->
            val d = resources.displayMetrics.density
            view.setPadding((20*d).toInt(), (24*d).toInt() + insets.systemWindowInsetTop,
                (20*d).toInt(), (32*d).toInt() + insets.systemWindowInsetBottom)
            insets
        }
        val heading = TextView(this).apply { text = "WCA INDEPENDENTE"; textSize = 23f; setTextColor(0xffb5fb2a.toInt()); setPadding(0,0,0,(14*resources.displayMetrics.density).toInt()) }
        root.addView(heading)
        val premiumPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; root.addView(premiumPanel)
        premium = Premium(this, premiumPanel, worker) { id, jid, photo -> if (::conexoes.isInitialized) conexoes.carregarAvatar(id, jid, photo) }
        val card = CartaoAnimado(this); root.addView(card)
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val installTab = Button(this).apply { text = "INSTALAÇÃO"; isAllCaps = false }
        val connectTab = Button(this).apply { text = "CONEXÕES"; isAllCaps = false }
        tabs.addView(installTab, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        tabs.addView(connectTab, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(tabs)
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val connectionPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        card.addView(panel); card.addView(connectionPanel)
        fun showTab(connections: Boolean) {
            panel.visibility = if (connections) View.GONE else View.VISIBLE
            connectionPanel.visibility = if (connections) View.VISIBLE else View.GONE
            installTab.alpha = if (connections) .6f else 1f
            connectTab.alpha = if (connections) 1f else .6f
            if (connections && ::conexoes.isInitialized) conexoes.atualizar(false)
        }
        installTab.setOnClickListener { showTab(false) }; connectTab.setOnClickListener { showTab(true) }
        fun line(text: String, size: Float, color: Int): TextView = TextView(this).apply {
            this.text = text; textSize = size; setTextColor(color)
            val d = resources.displayMetrics.density
            setPadding(0, 0, 0, (12*d).toInt())
            panel.addView(this, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        line("Versão 1.0-dev14", 15f, 0xffd3eeee.toInt())
        line("PREPARAÇÃO DA API", 17f, 0xffb5fb2a.toInt())
        line("Esta etapa baixa os arquivos da última release estável CORE/FULL da API e verifica o SHA-256. Os arquivos ficam na pasta selecionada.", 15f, 0xffd3eeee.toInt())
        line("Pasta selecionada: ${Preparacao.raiz(applicationContext).absolutePath}/wca-core/", 12f, 0xff8aabb3.toInt())
        Button(this).apply { text = "INSTALAR EM ANDROID/DATA"; setOnClickListener { escolherInstalacaoExterna() }; panel.addView(this) }
        status = line("Verificando arquivos locais…", 14f, 0xffd3eeee.toInt())
        install = Button(this).apply {
            text = "PREPARAR ARQUIVOS DA API"
            setOnClickListener { startPreparation() }
            panel.addView(this)
        }
        line("API LOCAL", 17f, 0xffb5fb2a.toInt())
        apiStatus = line("Verificando processo local…", 14f, 0xffd3eeee.toInt())
        startApi = Button(this).apply {
            text = "INICIAR API"
            setOnClickListener { iniciarApi() }
            panel.addView(this)
        }
        line("Após preparar os arquivos, o aplicativo inicia a API. O Android pode encerrar processos em segundo plano; confira o estado ao voltar ao aplicativo.", 14f, 0xff8aabb3.toInt())
        line("Dados da API e .env: ${Preparacao.raiz(applicationContext).absolutePath}/wca-runtime/", 12f, 0xff8aabb3.toInt())
        Button(this).apply {
            text = "REINICIAR API"
            setOnClickListener { confirmarReinicio() }
            panel.addView(this)
        }
        line("Os dados e sessões do Tasker não são importados automaticamente.", 14f, 0xff8aabb3.toInt())
        line("WHATSAPP NO APARELHO", 17f, 0xffb5fb2a.toInt())
        line("WhatsApp: ${if (installed("com.whatsapp")) "encontrado" else "não encontrado"}\nWhatsApp Business: ${if (installed("com.whatsapp.w4b")) "encontrado" else "não encontrado"}", 14f, 0xffd3eeee.toInt())
        line("O código e o QR dependem da API. A conexão assistida por código requer acessibilidade habilitada.", 14f, 0xff8aabb3.toInt())
        conexoes = Conexoes(this, connectionPanel, worker)
        premium.render()
        permissionSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            panel.addView(this)
        }
        // A pasta externa específica do app contém apenas informações não sensíveis.
        getExternalFilesDir(null)?.let { dir ->
            runCatching {
                val info = java.io.File(dir, "LEIA-ME-WCA.txt")
                if (!info.exists()) info.writeText("Pasta de arquivos do WCA. A API e as sessões ficam na área interna protegida do aplicativo.\n")
            }
        }
        Notificacoes.preparar(this)
        atualizarPermissoes()
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
        worker.execute {
            val message = runCatching { Preparacao.status(applicationContext) }.getOrElse { "Não foi possível verificar os arquivos locais." }
            val api = ApiLocal.status(applicationContext)
            ui { status.text = message; setApiStatus(api) }
        }
        timer.postDelayed(poll, 5000)
    }
    private fun escolherInstalacaoExterna() {
        if (getSharedPreferences("api_local", MODE_PRIVATE).getBoolean("armazenamento_externo", false)) { status.text = "Android/data já está selecionado. Prepare os arquivos da API."; return }
        if (getExternalFilesDir(null) == null) { status.text = "Android/data indisponível neste aparelho."; return }
        AlertDialog.Builder(this).setTitle("Nova instalação em Android/data?")
            .setMessage("A API atual será parada e uma instalação nova será preparada em Android/data. Você poderá precisar conectar novamente. Os arquivos e sessões existentes não serão apagados automaticamente. Essa pasta é menos protegida e o Android pode bloquear a execução do binário. Continuar?")
            .setNegativeButton("CANCELAR", null).setPositiveButton("SELECIONAR") { _, _ ->
                stopService(Intent(this, ServicoApi::class.java))
                install.isEnabled = false; startApi.isEnabled = false
                worker.execute {
                    val ok = runCatching { ApiLocal.pararParaTroca() }.getOrDefault(false)
                    if (ok) getSharedPreferences("api_local", MODE_PRIVATE).edit().putBoolean("armazenamento_externo", true).remove("prepared_release_id").commit()
                    ui {
                        install.isEnabled = true; startApi.isEnabled = true
                        status.text = if (ok) "Android/data selecionado. Reabra o aplicativo e prepare os arquivos; a instalação anterior foi preservada." else "Não foi possível parar a API; nenhum caminho foi alterado."
                        apiStatus.text = "API parada."
                    }
                }
            }.show()
    }
    private fun startPreparation() {
        install.isEnabled = false; startApi.isEnabled = false
        status.text = "Preparando…"
        worker.execute {
            try {
                val message = Preparacao.preparar(applicationContext) { update -> ui { status.text = update } }
                ui { status.text = message }
                ui { runCatching { ServicoApi.iniciar(this) } }
                val api = try { ApiLocal.iniciar(applicationContext) { update -> ui { apiStatus.text = update } } }
                catch (e: Exception) { "API OFFLINE — ${e.message ?: "erro inesperado"}." }
                ui { setApiStatus(api) }
            } catch (e: Exception) {
                ui { status.text = "Não foi possível preparar: ${e.message ?: "erro inesperado"}." }
            } finally { ui { install.isEnabled = true; startApi.isEnabled = true } }
        }
    }
    private fun iniciarApi() {
        startApi.isEnabled = false; install.isEnabled = false
        runCatching { ServicoApi.iniciar(this) }.onFailure { apiStatus.text = "Não foi possível iniciar o monitor em primeiro plano." }
        apiStatus.text = "Tentando iniciar a API…"
        worker.execute {
            val api = try { ApiLocal.iniciar(applicationContext) { update -> ui { apiStatus.text = update } } }
            catch (e: Exception) { "API OFFLINE — ${e.message ?: "erro inesperado"}." }
            ui { setApiStatus(api); startApi.isEnabled = true; install.isEnabled = true }
        }
    }
    private fun confirmarReinicio() {
        AlertDialog.Builder(this).setTitle("Reiniciar API?")
            .setMessage("Somente o processo iniciado pelo APK será encerrado e iniciado novamente. A configuração .env será aplicada e nenhuma sessão será apagada. A opção experimental de chaves da configuração solicitada pode afetar o armazenamento: faça backup antes de usar com sessões importantes.")
            .setNegativeButton("CANCELAR", null).setPositiveButton("REINICIAR") { _, _ ->
                install.isEnabled = false; startApi.isEnabled = false
                apiStatus.text = "Reiniciando API…"
                worker.execute {
                    val message = try { ApiLocal.reiniciar(applicationContext) { update -> ui { apiStatus.text = update } } }
                    catch (e: Exception) { "API OFFLINE — ${e.message ?: "erro inesperado"}." }
                    ui { setApiStatus(message); install.isEnabled = true; startApi.isEnabled = true }
                }
            }.show()
    }
    private fun setApiStatus(message: String) {
        apiStatus.text = message
        val online = message.startsWith("API ONLINE")
        if (online && !apiOnlineReported) Notificacoes.apiRespondeu(this)
        val justOnline = online && !apiOnlineReported
        apiOnlineReported = online
        if (justOnline && ::conexoes.isInitialized) conexoes.atualizar(true)
    }
    private fun shortcut(label: String, description: String, action: () -> Unit) {
        val density = resources.displayMetrics.density
        permissionSection.addView(TextView(this).apply {
            text = description; textSize = 14f; setTextColor(0xffd3eeee.toInt())
            setPadding(0, (6*density).toInt(), 0, (4*density).toInt())
        })
        permissionSection.addView(Button(this).apply { text = label; setOnClickListener { action() } })
    }
    private fun openSettings(intent: Intent) {
        runCatching { startActivity(intent) }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
                .onFailure { status.text = "Não foi possível abrir as configurações do Android." }
        }
    }
    private fun atualizarPermissoes() {
        permissionSection.removeAllViews()
        val missingInternet = checkSelfPermission(Manifest.permission.INTERNET) != PackageManager.PERMISSION_GRANTED
        val notificationsMissing = !Notificacoes.ativadas(this)
        val power = getSystemService(PowerManager::class.java)
        val batteryRestricted = !power.isIgnoringBatteryOptimizations(packageName)
        val accessibilityMissing = !AssistenteAcessibilidade.habilitado(this)
        if (!missingInternet && !notificationsMissing && !batteryRestricted && !accessibilityMissing) return
        permissionSection.addView(TextView(this).apply {
            text = "AJUSTES NECESSÁRIOS"; textSize = 17f; setTextColor(0xffb5fb2a.toInt())
        })
        if (missingInternet) shortcut("CONFIGURAR INTERNET", "Acesso à internet não está disponível para o aplicativo.") {
            openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
        if (notificationsMissing) shortcut("ATIVAR NOTIFICAÇÕES", "Permite receber o aviso quando a API responder.") {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                (!getPreferences(MODE_PRIVATE).getBoolean("notification_requested", false) || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
                getPreferences(MODE_PRIVATE).edit().putBoolean("notification_requested", true).apply()
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), notificationPermissionRequest)
            } else {
                openSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            }
        }
        if (batteryRestricted) shortcut("AJUSTAR BATERIA", "Pode ajudar a reduzir interrupções. O Android ainda pode encerrar o processo; esta opção pode aumentar o consumo de bateria.") {
            openSettings(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }
        if (accessibilityMissing) shortcut("ATIVAR ACESSIBILIDADE", "Habilita o Assistente WCA nas configurações do Android.") {
            AlertDialog.Builder(this)
                .setTitle("Acessibilidade do WCA")
                .setMessage("Quando você escolher abrir o WhatsApp para conectar por código, o assistente lê os elementos da tela e tenta selecionar os botões de vinculação e inserir o código. Ele age somente no WhatsApp selecionado e não confirma operações de segurança. A conexão assistida depende do layout do WhatsApp. Ative apenas se concordar.")
                .setNegativeButton("AGORA NÃO", null)
                .setPositiveButton("ABRIR CONFIGURAÇÕES") { _, _ -> openSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                .show()
        }
        // Nenhuma permissão de arquivos é necessária para os dados privados atuais.
    }
    override fun onResume() {
        super.onResume()
        if (::permissionSection.isInitialized) atualizarPermissoes()
    }
    @Deprecated("Android permission callback")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == notificationPermissionRequest) {
            atualizarPermissoes()
            if (apiOnlineReported && Notificacoes.ativadas(this)) Notificacoes.apiRespondeu(this)
        }
    }
    @Deprecated("Android activity result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == Premium.REQUEST_PHOTO && resultCode == Activity.RESULT_OK) data?.data?.let { premium.receberFoto(it) }
    }
    override fun onDestroy() { timer.removeCallbacks(poll); worker.shutdown(); super.onDestroy() }
}
