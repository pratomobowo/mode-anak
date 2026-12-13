package id.modeanak.ui

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.Toast
import id.modeanak.BuildConfig
import id.modeanak.core.DnsProviders
import id.modeanak.core.Prefs
import id.modeanak.guard.AdminReceiver

data class SettingsState(
    val adFilter: Boolean,
    val provider: String,
    val blockShorts: Boolean,
    val useDnd: Boolean,
    val adminActive: Boolean,
)

class SettingsActions(
    val onAdFilter: (Boolean) -> Unit,
    val onProvider: (String) -> Unit,
    val onShorts: (Boolean) -> Unit,
    val onDnd: (Boolean) -> Unit,
    val onChangePin: () -> Unit,
    val onRemoveAdmin: () -> Unit,
    val onBack: () -> Unit,
)

fun Context.buildSettingsPage(s: SettingsState, a: SettingsActions): View {
    val p = page(spacingDp = 18)
    val col = p.column
    col.addView(subpageHeader("Orang tua", "Pengaturan.", null, a.onBack), matchWrap())

    // Filter iklan
    col.addView(eyebrow("Filter iklan"))
    val ads = surface(16, 22, 28f)
    ads.addView(
        settingRow(
            Glyph.Kind.FILTER, "Filter iklan & situs berbahaya",
            "VPN lokal khusus DNS untuk aplikasi anak. Tanpa setel DNS manual.",
            styledSwitch(s.adFilter, a.onAdFilter), Palette.LIME,
        ),
        matchWrap(),
    )
    if (s.adFilter) {
        DnsProviders.ALL.forEach { prov ->
            val recommended = if (prov.id == DnsProviders.DEFAULT) tag("Disarankan", Palette.LIME, Palette.INK) else null
            val card = choiceCard(prov.name, recommended, prov.detail, prov.id == s.provider) { a.onProvider(prov.id) }
            ads.addView(card, matchWrap())
        }
    }
    col.addView(ads, matchWrap())

    // Perlindungan
    col.addView(eyebrow("Perlindungan"))
    val prot = surface(18, 22, 28f)
    prot.addView(
        settingRow(Glyph.Kind.PLAY, "Blokir YouTube Shorts", "Shorts yang terbuka otomatis ditutup.", styledSwitch(s.blockShorts, a.onShorts)),
        matchWrap(),
    )
    prot.addView(divider())
    prot.addView(
        settingRow(Glyph.Kind.MOON, "Jangan Ganggu selama sesi", "Chat dan email tidak muncul. Suara game dan alarm tetap jalan.", styledSwitch(s.useDnd, a.onDnd)),
        matchWrap(),
    )
    col.addView(prot, matchWrap())

    // Keamanan
    col.addView(eyebrow("Keamanan"))
    val sec = surface(18, 22, 28f)
    sec.addView(
        settingRow(Glyph.Kind.LOCK, "Ganti PIN", "PIN dipakai untuk semua akses orang tua.", circleButton(Glyph.Kind.ARROW_RIGHT, Btn.SOFT, 40) { a.onChangePin() }),
        matchWrap(),
    )
    sec.addView(divider())
    sec.addView(
        settingRow(
            Glyph.Kind.DEVICE, "Cegah uninstall",
            if (s.adminActive) "Aktif. Mode Anak tidak bisa dihapus diam-diam." else "Nonaktif. Aktifkan dari daftar Persiapan di beranda.",
            if (s.adminActive) pill("Matikan", Btn.DANGER, heightDp = 38, textSize = 13f) { a.onRemoveAdmin() } else tag("Nonaktif", Palette.SUNKEN, Palette.MUTED),
        ),
        matchWrap(),
    )
    col.addView(sec, matchWrap())

    // Tentang
    col.addView(eyebrow("Tentang"))
    val about = surface(12, 22, 28f)
    about.addView(brandMark())
    about.addView(body("Versi ${BuildConfig.VERSION_NAME} · untuk pemakaian keluarga. Semua data hanya tersimpan di $deviceNoun ini.", 13.5f))
    about.addView(
        body(
            "Deteksi Shorts diadaptasi dari Shorts Blocker oleh atick-faisal (Apache 2.0). Filter DNS memakai AdGuard DNS dan " +
                "Cloudflare for Families. Huruf Plus Jakarta Sans oleh Tokotype (SIL Open Font License).",
            12.5f, Palette.FAINT,
        ),
    )
    col.addView(about, matchWrap())
    return p.root
}

fun Context.checkDot(checked: Boolean): ImageView = ImageView(this).apply {
    if (checked) {
        background = oval(Palette.INK)
        setImageDrawable(Glyph(Glyph.Kind.CHECK, Palette.LIME, dpf(2.4f), dp(14)))
    } else {
        background = oval(0, Palette.LINE, dp(2))
    }
    scaleType = ImageView.ScaleType.CENTER
}

@Suppress("DEPRECATION")
fun Context.styledSwitch(value: Boolean, onChange: (Boolean) -> Unit): Switch = Switch(this).apply {
    val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
    thumbDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setSize(dp(30), dp(30))
        color = ColorStateList(states, intArrayOf(Palette.LIME, Palette.WHITE))
        setStroke(dp(4), android.graphics.Color.TRANSPARENT)
    }
    trackDrawable = GradientDrawable().apply {
        cornerRadius = dpf(15f)
        setSize(dp(54), dp(30))
        color = ColorStateList(states, intArrayOf(Palette.INK, 0xFFCFCAC0.toInt()))
    }
    thumbTintList = null
    trackTintList = null
    showText = false
    isChecked = value
    setOnCheckedChangeListener { _, checked -> onChange(checked) }
}

/** Pengaturan orang tua (dibuka setelah PIN). */
class SettingsActivity : Activity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        render()
    }

    private fun render() {
        val dpm = getSystemService(DevicePolicyManager::class.java)
        val admin = ComponentName(this, AdminReceiver::class.java)
        val state = SettingsState(prefs.adFilterEnabled, prefs.dnsProvider, prefs.blockShorts, prefs.useDnd, dpm.isAdminActive(admin))
        val actions = SettingsActions(
            onAdFilter = { prefs.adFilterEnabled = it; render() },
            onProvider = {
                prefs.dnsProvider = it
                Toast.makeText(this, "Berlaku mulai sesi berikutnya", Toast.LENGTH_SHORT).show()
                render()
            },
            onShorts = { prefs.blockShorts = it },
            onDnd = { prefs.useDnd = it },
            onChangePin = { PinGate.create(this, cancelable = true) { } },
            onRemoveAdmin = {
                Sheet.confirm(
                    this, Glyph.Kind.DEVICE, "Matikan cegah uninstall?",
                    "Setelah ini, Mode Anak bisa dihapus dari daftar aplikasi seperti biasa.",
                    yes = "Matikan", yesStyle = Btn.DANGER,
                ) {
                    dpm.removeActiveAdmin(admin)
                    Toast.makeText(this, "Cegah uninstall dimatikan", Toast.LENGTH_SHORT).show()
                    window.decorView.postDelayed({ render() }, 500)
                }
            },
            onBack = { finish() },
        )
        // Pertahankan posisi gulir saat halaman digambar ulang.
        val oldScroll = (window.decorView.findViewById<View>(android.R.id.content) as? android.view.ViewGroup)
            ?.getChildAt(0)?.scrollY ?: 0
        val root = buildSettingsPage(state, actions)
        setContentView(root)
        root.post { root.scrollTo(0, oldScroll) }
    }
}
