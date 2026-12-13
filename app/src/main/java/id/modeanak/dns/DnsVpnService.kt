package id.modeanak.dns

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import id.modeanak.core.AppMode
import id.modeanak.core.DnsProviders
import id.modeanak.core.Prefs
import id.modeanak.core.SessionStore
import id.modeanak.ui.MainActivity
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Filter iklan lewat DNS, otomatis tanpa setel DNS manual.
 * VPN lokal ini hanya menangkap permintaan DNS dari aplikasi anak, lalu meneruskannya ke DNS penyaring
 * (AdGuard/Cloudflare). Lalu lintas lain tetap lewat jaringan biasa dan tidak disentuh.
 */
class DnsVpnService : VpnService() {

    companion object {
        const val FAKE_DNS = "10.111.222.1"
        const val VPN_ADDR = "10.111.222.2"
        private val FAKE_DNS_BYTES = byteArrayOf(10, 111, 222.toByte(), 1)

        @Volatile
        private var instance: DnsVpnService? = null

        val isRunning: Boolean get() = instance?.running == true

        fun stopNow(ctx: Context) {
            val svc = instance
            if (svc != null) svc.stopVpn() else ctx.stopService(Intent(ctx, DnsVpnService::class.java))
        }
    }

    /** Satu putaran VPN. Dibuat baru tiap kali VPN dinyalakan supaya putaran lama tidak mengganggu. */
    private class Worker(val pfd: ParcelFileDescriptor, val pool: ExecutorService) {
        @Volatile
        var alive = true
        val out = FileOutputStream(pfd.fileDescriptor)

        fun stop() {
            alive = false
            pool.shutdownNow()
        }
    }

    @Volatile
    private var worker: Worker? = null
    private val running: Boolean get() = worker?.alive == true
    private var upstreams: List<InetAddress> = emptyList()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        instance = this
        if (!SessionStore(this).active || !Prefs(this).adFilterEnabled) {
            stopVpn()
            return START_NOT_STICKY
        }
        if (!running) startVpn()
        return START_STICKY
    }

    private fun startVpn() {
        val prefs = Prefs(this)
        upstreams = DnsProviders.byId(prefs.dnsProvider).servers.mapNotNull {
            try { InetAddress.getByName(it) } catch (e: Exception) { null }
        }
        val builder = Builder()
            .setSession("Mode Anak – filter iklan")
            .addAddress(VPN_ADDR, 32)
            .addRoute(FAKE_DNS, 32)
            .addDnsServer(FAKE_DNS)
            .setMtu(1500)
            .allowFamily(OsConstants.AF_INET6)
            .setBlocking(false)
            .setConfigureIntent(
                PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE),
            )
        if (prefs.appMode == AppMode.ALL) {
            // Mode semua aplikasi: semua lewat filter selama sesi, kecuali Mode Anak sendiri.
            try {
                builder.addDisallowedApplication(packageName)
            } catch (e: PackageManager.NameNotFoundException) {
                // tidak mungkin terjadi
            }
        } else {
            // Mode daftar: hanya aplikasi anak yang lewat filter; aplikasi orang tua tidak terpengaruh.
            var added = 0
            for (pkg in prefs.allowedPackages) {
                try {
                    builder.addAllowedApplication(pkg)
                    added++
                } catch (e: PackageManager.NameNotFoundException) {
                    // aplikasi sudah dihapus
                }
            }
            if (added == 0) builder.addAllowedApplication(packageName)
        }

        val pfd = try { builder.establish() } catch (e: Exception) { null }
        if (pfd == null) {
            stopSelf()
            return
        }
        val w = Worker(pfd, Executors.newFixedThreadPool(4))
        worker = w
        Thread({ readLoop(w) }, "mode-anak-dns").start()
    }

    private fun readLoop(w: Worker) {
        val fd = w.pfd.fileDescriptor
        val buf = ByteArray(32767)
        val pollFd = StructPollfd().apply {
            this.fd = fd
            events = OsConstants.POLLIN.toShort()
        }
        try {
            while (w.alive) {
                try {
                    val n = Os.poll(arrayOf(pollFd), 1000)
                    if (n <= 0 || !w.alive) continue
                    val rev = pollFd.revents.toInt()
                    if ((rev and (OsConstants.POLLERR or OsConstants.POLLHUP or OsConstants.POLLNVAL)) != 0) break
                    if ((rev and OsConstants.POLLIN) == 0) continue
                    val len = Os.read(fd, buf, 0, buf.size)
                    if (len <= 0) continue
                    val q = DnsPacket.parseQuery(buf, len, FAKE_DNS_BYTES) ?: continue
                    w.pool.execute { forward(w, q) }
                } catch (e: ErrnoException) {
                    if (e.errno == OsConstants.EINTR || e.errno == OsConstants.EAGAIN) continue
                    break
                }
            }
        } catch (e: Exception) {
            // keluar dari loop
        } finally {
            w.stop()
            // Thread pembaca yang menutup tun, supaya nomor fd tidak dipakai ulang saat masih dibaca.
            try { w.pfd.close() } catch (e: Exception) { }
        }
    }

    private fun forward(w: Worker, q: DnsPacket.Query) {
        for (server in upstreams) {
            if (!w.alive) return
            try {
                DatagramSocket().use { sock ->
                    protect(sock) // keluar lewat jaringan biasa, bukan balik ke VPN ini
                    sock.soTimeout = 2500
                    sock.send(DatagramPacket(q.payload, q.payload.size, server, 53))
                    val rb = ByteArray(8192)
                    val rp = DatagramPacket(rb, rb.size)
                    sock.receive(rp)
                    val resp = DnsPacket.buildResponse(q, rb.copyOf(rp.length))
                    synchronized(w) { if (w.alive) w.out.write(resp) }
                    return
                }
            } catch (e: Exception) {
                // coba server cadangan
            }
        }
    }

    fun stopVpn() {
        worker?.stop() // tun ditutup oleh thread pembaca dalam <= 1 detik
        worker = null
        stopSelf()
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpn()
        if (instance === this) instance = null
        super.onDestroy()
    }
}
