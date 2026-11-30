package com.wca.independente

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Mantém o processo do aplicativo em primeiro plano enquanto a API estiver solicitada. */
class ServicoApi : Service() {
    private val executor = Executors.newSingleThreadScheduledExecutor()
    @Volatile private var encerrando = false
    private var falhas = 0
    private val channel = "wca_api_foreground"
    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel, "API WCA em execução", NotificationManager.IMPORTANCE_LOW)
        )
        startForeground(3001, notificacao("Preparando monitoramento da API…"))
        executor.scheduleWithFixedDelay({ monitorar() }, 0, 30, TimeUnit.SECONDS)
    }
    private fun notificacao(texto: String): Notification {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val abrir = PendingIntent.getActivity(this, 3001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, channel).setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle("WCA · API local").setContentText(texto).setContentIntent(abrir)
            .setOngoing(true).setOnlyAlertOnce(true).build()
    }
    private fun monitorar() {
        if (encerrando) return
        try {
            var estado = ApiLocal.status(applicationContext)
            if (estado.startsWith("API OFFLINE") && falhas < 3) {
                estado = ApiLocal.iniciar(applicationContext) { }
                if (estado.startsWith("API ONLINE")) falhas = 0 else falhas++
            } else if (estado.startsWith("API ONLINE")) falhas = 0
            val texto = when {
                estado.startsWith("API ONLINE") -> "API online. Toque para abrir o WCA."
                falhas >= 3 -> "API indisponível. Abra o WCA para verificar."
                else -> "API indisponível; verificando novamente."
            }
            getSystemService(NotificationManager::class.java).notify(3001, notificacao(texto))
        } catch (_: Exception) { falhas++ }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { encerrando = true; executor.shutdownNow(); super.onDestroy() }
    companion object {
        /** Chamado apenas quando o usuário inicia a API com a tela aberta. */
        fun iniciar(context: android.content.Context) {
            val intent = Intent(context, ServicoApi::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }
    }
}
