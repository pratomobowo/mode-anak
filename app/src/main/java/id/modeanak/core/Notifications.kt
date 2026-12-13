package id.modeanak.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import id.modeanak.R
import id.modeanak.ui.KidHomeActivity

object Notifications {
    private const val CHANNEL_SESSION = "sesi"
    private const val ID_SESSION = 1

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL_SESSION, "Sesi Mode Anak", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Sisa waktu sesi anak"
            setShowBadge(false)
        }
        nm.createNotificationChannel(ch)
    }

    fun showSession(ctx: Context, session: SessionStore) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!session.active || !nm.areNotificationsEnabled()) return
        val text = if (session.timeUp) "Waktu habis — menunggu orang tua" else "Sisa ${TimeText.remaining(session.remainingMs())}"
        val pi = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, KidHomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = Notification.Builder(ctx, CHANNEL_SESSION)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Mode Anak aktif")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(pi)
            .build()
        try {
            nm.notify(ID_SESSION, n)
        } catch (e: SecurityException) {
            // izin notifikasi dicabut
        }
    }

    fun cancelSession(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).cancel(ID_SESSION)
    }
}
