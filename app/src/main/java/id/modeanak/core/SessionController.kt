package id.modeanak.core

import android.content.Context
import android.content.Intent
import android.net.VpnService
import id.modeanak.dns.DnsVpnService
import id.modeanak.guard.GuardService

/** Satu pintu untuk memulai, memperpanjang, dan mengakhiri sesi anak. */
object SessionController {

    fun start(ctx: Context, minutes: Int) {
        SessionStore(ctx).start(minutes)
        if (Prefs(ctx).useDnd) DndController.enable(ctx)
        ensureVpn(ctx)
        Notifications.showSession(ctx, SessionStore(ctx))
        GuardService.instance?.onSessionChanged()
    }

    fun extend(ctx: Context, minutes: Int) {
        val s = SessionStore(ctx)
        if (!s.active) return
        s.extend(minutes)
        GuardService.instance?.onSessionChanged()
        Notifications.showSession(ctx, s)
    }

    fun end(ctx: Context) {
        val s = SessionStore(ctx)
        if (s.active) {
            HistoryStore(ctx).add(
                HistoryEntry(
                    startedAt = s.startedAt,
                    endedAt = System.currentTimeMillis(),
                    plannedMinutes = s.plannedMinutes,
                    extendedMinutes = s.extendedMinutes,
                    blockedCount = s.blockedCount,
                    apps = s.appsOpened.toList(),
                ),
            )
        }
        s.end()
        DndController.restore(ctx)
        DnsVpnService.stopNow(ctx)
        Notifications.cancelSession(ctx)
        GuardService.instance?.onSessionChanged()
    }

    /** Nyalakan filter iklan kalau sesi aktif, fitur aktif, dan izin VPN sudah diberikan. */
    fun ensureVpn(ctx: Context) {
        if (!SessionStore(ctx).active || !Prefs(ctx).adFilterEnabled) return
        if (DnsVpnService.isRunning) return
        val notPrepared = try { VpnService.prepare(ctx) != null } catch (e: Exception) { true }
        if (notPrepared) return
        try {
            ctx.startService(Intent(ctx, DnsVpnService::class.java))
        } catch (e: Exception) {
            // Android menolak start dari latar belakang; dicoba lagi pada tick berikutnya.
        }
    }
}
