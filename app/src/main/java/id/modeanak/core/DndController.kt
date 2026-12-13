package id.modeanak.core

import android.app.NotificationManager
import android.app.NotificationManager.Policy
import android.content.Context
import android.os.Build

/**
 * Jangan Ganggu selama sesi: notifikasi chat/email orang tua tidak muncul di layar anak,
 * tapi suara game/video (media) dan alarm tetap jalan.
 */
object DndController {

    fun hasAccess(ctx: Context): Boolean =
        ctx.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

    fun enable(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) return
        val prefs = Prefs(ctx)
        try {
            if (prefs.savedDndFilter == -1) {
                prefs.savedDndFilter = nm.currentInterruptionFilter
                if (Build.VERSION.SDK_INT < 35) prefs.savedDndPolicy = encode(nm.notificationPolicy)
            }
            val categories = Policy.PRIORITY_CATEGORY_ALARMS or Policy.PRIORITY_CATEGORY_MEDIA
            val suppressed = Policy.SUPPRESSED_EFFECT_PEEK or
                Policy.SUPPRESSED_EFFECT_STATUS_BAR or
                Policy.SUPPRESSED_EFFECT_BADGE or
                Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST or
                Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT or
                Policy.SUPPRESSED_EFFECT_LIGHTS or
                Policy.SUPPRESSED_EFFECT_AMBIENT
            nm.notificationPolicy = Policy(categories, 0, 0, suppressed)
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        } catch (e: Exception) {
            // HyperOS bisa menolak; sesi tetap jalan tanpa Jangan Ganggu.
        }
    }

    fun restore(ctx: Context) {
        val prefs = Prefs(ctx)
        val saved = prefs.savedDndFilter
        if (saved == -1) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        try {
            if (nm.isNotificationPolicyAccessGranted) {
                if (Build.VERSION.SDK_INT >= 35) {
                    // Android 15+: aplikasi punya "mode" sendiri; cukup dimatikan, mode milik orang tua tidak tersentuh.
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                } else {
                    decode(prefs.savedDndPolicy)?.let { nm.notificationPolicy = it }
                    val filter = if (saved in 1..4) saved else NotificationManager.INTERRUPTION_FILTER_ALL
                    nm.setInterruptionFilter(filter)
                }
            }
        } catch (e: Exception) {
            // abaikan
        } finally {
            prefs.savedDndFilter = -1
            prefs.savedDndPolicy = null
        }
    }

    private fun encode(p: Policy): String {
        val conv = if (Build.VERSION.SDK_INT >= 30) p.priorityConversationSenders else 0
        return listOf(p.priorityCategories, p.priorityCallSenders, p.priorityMessageSenders, p.suppressedVisualEffects, conv)
            .joinToString(",")
    }

    private fun decode(s: String?): Policy? {
        val parts = s?.split(",")?.mapNotNull { it.toIntOrNull() } ?: return null
        if (parts.size < 5) return null
        return if (Build.VERSION.SDK_INT >= 30) {
            Policy(parts[0], parts[1], parts[2], parts[3], parts[4])
        } else {
            Policy(parts[0], parts[1], parts[2], parts[3])
        }
    }
}
