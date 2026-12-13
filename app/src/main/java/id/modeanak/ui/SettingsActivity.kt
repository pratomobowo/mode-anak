package id.modeanak.ui

import android.app.Activity
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.Toast
import id.modeanak.core.DnsProviders
import id.modeanak.core.Prefs
import id.modeanak.guard.AdminReceiver

/** Pengaturan orang tua (dibuka setelah PIN). */
class SettingsActivity : Activity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        render()
    }

    private fun render() {
        val col = scrollPage()
        col.addView(pageHeader("Pengaturan"))

        // Filter iklan
        val ads = card(10)
        ads.addView(
            switchRow(
                "Filter iklan & situs berbahaya",
                "VPN lokal khusus DNS untuk aplikasi anak. Tidak perlu setel DNS manual.",
                prefs.adFilterEnabled,
            ) { prefs.adFilterEnabled = it; render() },
        )
        if (prefs.adFilterEnabled) {
            val group = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
            DnsProviders.ALL.forEachIndexed { i, p ->
                val rb = RadioButton(this).apply {
                    id = 1000 + i
                    text = "${p.name}\n${p.detail}"
                    textSize = 15f
                    setTextColor(Palette.TEXT)
                    setPadding(dp(8), dp(8), 0, dp(8))
                }
                group.addView(rb)
                if (p.id == prefs.dnsProvider) group.check(rb.id)
            }
            group.setOnCheckedChangeListener { _, checkedId ->
                val idx = checkedId - 1000
                DnsProviders.ALL.getOrNull(idx)?.let { prefs.dnsProvider = it.id }
                Toast.makeText(this, "Berlaku mulai sesi berikutnya", Toast.LENGTH_SHORT).show()
            }
            ads.addView(group, matchWrap())
        }
        col.addView(ads, matchWrap())

        // Perlindungan lain
        val other = card(10)
        other.addView(
            switchRow(
                "Blokir YouTube Shorts",
                "Kalau anak membuka Shorts di YouTube, otomatis kembali ke layar sebelumnya.",
                prefs.blockShorts,
            ) { prefs.blockShorts = it },
        )
        other.addView(
            switchRow(
                "Jangan Ganggu selama sesi",
                "Notifikasi chat/email tidak muncul di layar anak. Suara game dan alarm tetap jalan.",
                prefs.useDnd,
            ) { prefs.useDnd = it },
        )
        col.addView(other, matchWrap())

        // PIN & keamanan
        val sec = card(12)
        sec.addView(label("PIN & keamanan", 18f, bold = true))
        sec.addView(
            button("Ganti PIN", BtnStyle.SECONDARY) { PinGate.create(this, cancelable = true) { } },
            matchWrap(),
        )
        val dpm = getSystemService(DevicePolicyManager::class.java)
        val admin = ComponentName(this, AdminReceiver::class.java)
        if (dpm.isAdminActive(admin)) {
            sec.addView(
                button("Izinkan Mode Anak di-uninstall", BtnStyle.DANGER) {
                    AlertDialog.Builder(this)
                        .setTitle("Nonaktifkan cegah uninstall?")
                        .setMessage("Setelah ini, Mode Anak bisa dihapus dari daftar aplikasi seperti biasa.")
                        .setPositiveButton("Nonaktifkan") { _, _ ->
                            dpm.removeActiveAdmin(admin)
                            Toast.makeText(this, "Cegah uninstall dimatikan", Toast.LENGTH_SHORT).show()
                            window.decorView.postDelayed({ render() }, 500)
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                },
                matchWrap(),
            )
        }
        col.addView(sec, matchWrap())

        // Tentang
        val about = card(6)
        about.addView(label("Tentang", 18f, bold = true))
        about.addView(label("Mode Anak versi ${versionName()} — untuk pemakaian keluarga.", 14f, Palette.MUTED))
        about.addView(
            label(
                "Deteksi YouTube Shorts diadaptasi dari proyek open-source Shorts Blocker oleh atick-faisal (Lisensi Apache 2.0). " +
                    "Filter DNS memakai layanan publik AdGuard DNS / Cloudflare for Families.",
                13f, Palette.MUTED,
            ),
        )
        col.addView(about, matchWrap())
    }

    private fun switchRow(title: String, desc: String, value: Boolean, onChange: (Boolean) -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        val texts = vbox(2)
        texts.addView(label(title, 16f, bold = true))
        texts.addView(label(desc, 13f, Palette.MUTED))
        row.addView(texts, weighted())
        @Suppress("DEPRECATION")
        val sw = Switch(this).apply {
            isChecked = value
            setOnCheckedChangeListener { _, checked -> onChange(checked) }
        }
        row.addView(sw, wrap())
        return row
    }

    private fun versionName(): String = id.modeanak.BuildConfig.VERSION_NAME
}
