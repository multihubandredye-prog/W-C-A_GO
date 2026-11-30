package com.wca.independente

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/** Uma notificação discreta informa que a API respondeu; não é serviço em primeiro plano. */
object Notificacoes {
    private const val CHANNEL = "api_status"
    fun manager(activity: Activity) = activity.getSystemService(NotificationManager::class.java)
    fun preparar(activity: Activity) {
        val channel = NotificationChannel(CHANNEL, "Estado da API", NotificationManager.IMPORTANCE_LOW)
        channel.description = "Aviso quando a API local responde ao aplicativo."
        manager(activity).createNotificationChannel(channel)
    }
    fun ativadas(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val m = manager(activity)
        return m.areNotificationsEnabled() && m.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }
    fun apiRespondeu(activity: Activity) {
        if (!ativadas(activity)) return
        val intent = Intent(activity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val open = PendingIntent.getActivity(activity, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(activity, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle("API local respondeu")
            .setContentText("Abra o WCA para verificar o estado atual.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        try { manager(activity).notify(1001, n) } catch (_: SecurityException) { /* Permissão pode mudar entre a verificação e a notificação. */ }
    }
}
