package com.wca.independente

import android.content.Context
import android.util.Base64
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.security.SecureRandom

/** Experimento: controla somente o processo iniciado por este aplicativo. */
object ApiLocal {
    private const val PORT = 3000
    private var process: Process? = null
    private val lock = Any()
    private fun credential(context: Context): String {
        val p = context.getSharedPreferences("api_local", Context.MODE_PRIVATE)
        val saved = p.getString("credential", null)
        if (!saved.isNullOrBlank()) return saved
        val b = ByteArray(32); SecureRandom().nextBytes(b)
        val result = "wca:" + Base64.encodeToString(b, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
        check(p.edit().putString("credential", result).commit()) { "Não foi possível guardar a credencial da API." }
        return result
    }
    private fun responseCode(path: String, cred: String?): Int {
        val c = URL("http://127.0.0.1:$PORT$path").openConnection() as HttpURLConnection
        c.connectTimeout = 1200; c.readTimeout = 1200
        c.instanceFollowRedirects = false
        if (cred != null) c.setRequestProperty("Authorization", "Basic " + Base64.encodeToString(cred.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
        return try { c.responseCode } finally { c.disconnect() }
    }
    private fun responding(context: Context): Boolean = try {
        // Uma resposta autenticada e outra rejeitada evitam confundir uma API
        // de outro aplicativo com o processo privado iniciado por nós.
        val without = responseCode("/devices", null)
        val with = responseCode("/devices", credential(context))
        without == 401 && with in 200..299
    } catch (_: Exception) { false }
    private fun isOccupied(): Boolean = try {
        Socket().use { it.connect(InetSocketAddress("127.0.0.1", PORT), 500) }; true
    } catch (_: Exception) { false }
    fun status(context: Context): String = synchronized(lock) {
        val p = process ?: return@synchronized "API OFFLINE — ainda não iniciada pelo aplicativo."
        if (!p.isAlive) { process = null; return@synchronized "API OFFLINE — processo encerrado." }
        if (responding(context)) "API ONLINE — processo local respondeu autenticado."
        else "API INICIANDO ou indisponível — aguardando resposta."
    }
    fun iniciar(context: Context, report: (String) -> Unit): String = synchronized(lock) {
        val existing = process
        if (existing != null && existing.isAlive) return@synchronized status(context)
        process = null
        if (isOccupied()) return@synchronized "API OFFLINE — porta 3000 já está em uso. Nenhum processo foi alterado."
        report("Verificando arquivos preparados…")
        val binDir = Preparacao.pastaPreparada(context) ?: return@synchronized "API OFFLINE — prepare os arquivos primeiro."
        val bin = File(binDir, "whatsapp-wca-aarch64.bin")
        val runtime = File(context.filesDir, "wca-runtime")
        check(runtime.isDirectory || runtime.mkdirs()) { "Não foi possível preparar a pasta da API." }
        // Não copiamos banco de dados e jamais acessamos o diretório privado do Tasker.
        report("Tentando iniciar a API no armazenamento privado…")
        val builder = ProcessBuilder("/system/bin/linker64", bin.absolutePath, "rest", "--port", PORT.toString(), "--host", "127.0.0.1")
            .directory(runtime).redirectErrorStream(true)
        builder.environment()["APP_BASIC_AUTH"] = credential(context)
        builder.environment()["APP_HOST"] = "127.0.0.1"
        val p = try { builder.start() } catch (e: Exception) {
            return@synchronized "API OFFLINE — não foi possível iniciar o binário neste Android: ${e.message ?: "erro"}."
        }
        process = p
        // Consumir stdout sem gravar dados potencialmente sensíveis em log.
        Thread {
            try { p.inputStream.use { stream -> val bytes = ByteArray(4096); while (stream.read(bytes) >= 0) {} } } catch (_: Exception) {}
        }.apply { isDaemon = true; start() }
        for (i in 0 until 20) {
            if (!p.isAlive) { process = null; return@synchronized "API OFFLINE — o processo encerrou na inicialização. O Android pode ter bloqueado o binário baixado." }
            if (responding(context)) return@synchronized "API ONLINE — processo local respondeu autenticado."
            try { Thread.sleep(750) } catch (_: InterruptedException) {
                p.destroy(); process = null; Thread.currentThread().interrupt()
                return@synchronized "API OFFLINE — inicialização interrompida."
            }
        }
        // Evita deixar um servidor não verificado ou sem autenticação ativo.
        p.destroy()
        if (!p.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) p.destroyForcibly()
        process = null
        "API OFFLINE — sem resposta autenticada no prazo; processo interrompido. Verifique se a porta está livre e se o Android permite a execução."
    }
}
