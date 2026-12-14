package id.modeanak.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenOrientation
import id.modeanak.core.AppCatalog
import id.modeanak.core.AppMode
import id.modeanak.core.AppRules
import id.modeanak.core.HistoryEntry
import id.modeanak.guard.BlockScreen
import id.modeanak.guard.OverlayActions
import id.modeanak.guard.TimeUpScreen
import org.junit.Rule
import org.junit.Test

/** Tablet landscape seukuran Xiaomi Pad 7. */
class TabletPreviewTest : PreviewScreens(
    DeviceConfig.PIXEL_C.copy(
        screenWidth = 3200,
        screenHeight = 2136,
        xdpi = 343,
        ydpi = 343,
        orientation = ScreenOrientation.LANDSCAPE,
        density = Density.XHIGH,
    ),
)

/** HP potret seukuran Pixel 6. Halaman panjang dipecah per layar (p1, p2, …). */
class PhonePreviewTest : PreviewScreens(DeviceConfig.PIXEL_6)

/** HP dengan ukuran huruf sistem diperbesar (1,3×). */
class PhoneLargeFontPreviewTest : PreviewScreens(DeviceConfig.PIXEL_6.copy(fontScale = 1.3f))

/** Pratinjau layar (dirender tanpa emulator). Dijalankan per ukuran perangkat lewat subclass. */
abstract class PreviewScreens(device: DeviceConfig) {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = device,
        theme = "AppTheme",
        maxPercentDifference = 100.0,
    )

    private val ctx: Context get() = paparazzi.context

    private val noop = object : OverlayActions {
        override fun blockBack() = Unit
        override fun blockHome() = Unit
        override fun tempAllow(pkg: String) = Unit
        override fun extendSession(minutes: Int) = Unit
        override fun endSession() = Unit
    }

    private val sampleApps = listOf(
        "Minecraft" to 0xFF5D9C3B.toInt(), "YouTube Kids" to 0xFFFF3B30.toInt(), "Khan Academy Kids" to 0xFF1E88E5.toInt(),
        "Lego Duplo World" to 0xFFFFB300.toInt(), "Toca Boca" to 0xFF8E24AA.toInt(), "Ruangguru" to 0xFF00ACC1.toInt(),
        "Marbel Belajar" to 0xFFF4511E.toInt(), "Roblox" to 0xFF424242.toInt(),
    )

    @Test
    fun a_parentHome() {
        val steps = listOf(
            StepUi(Glyph.Kind.SHIELD, "Penjaga Akses", "Menjaga aplikasi, waktu, dan Shorts selama sesi.", true, true, "Aktifkan") {},
            StepUi(Glyph.Kind.APPS, "Aplikasi untuk anak", "Semua boleh, kecuali toko aplikasi, Pengaturan, dan belanja.", true, false, null) {},
            StepUi(Glyph.Kind.FILTER, "Filter iklan", "VPN lokal untuk menahan iklan dan situs berbahaya.", true, false, "Izinkan") {},
            StepUi(Glyph.Kind.MOON, "Jangan Ganggu", "Notifikasi chat tidak muncul di layar anak.", false, false, "Izinkan") {},
            StepUi(Glyph.Kind.BELL, "Notifikasi sisa waktu", "Sisa waktu tampil di bilah notifikasi.", true, false, "Izinkan") {},
            StepUi(Glyph.Kind.DEVICE, "Cegah uninstall", "Mode Anak tidak bisa dihapus diam-diam.", false, false, "Aktifkan") {},
            StepUi(Glyph.Kind.BOLT, "Izin khusus HyperOS", "Supaya penjaga tidak dimatikan sistem.", false, false, "Atur") {},
        )
        val state = ParentHomeState(100, steps, "Semua aplikasi", 12, "AdGuard Keluarga")
        snapScroll { ctx.buildParentHome(state, ParentHomeActions({}, {}, {}, {}, {})) }
    }

    @Test
    fun b_parentHomeFirstRun() {
        val steps = listOf(
            StepUi(Glyph.Kind.SHIELD, "Penjaga Akses", "Menjaga aplikasi, waktu, dan Shorts selama sesi.", false, true, "Aktifkan") {},
            StepUi(Glyph.Kind.APPS, "Aplikasi untuk anak", "Semua boleh, kecuali toko aplikasi, Pengaturan, dan belanja.", true, false, null) {},
            StepUi(Glyph.Kind.FILTER, "Filter iklan", "VPN lokal untuk menahan iklan dan situs berbahaya.", false, false, "Izinkan") {},
            StepUi(Glyph.Kind.MOON, "Jangan Ganggu", "Notifikasi chat tidak muncul di layar anak.", false, false, "Izinkan") {},
        )
        val state = ParentHomeState(30, steps, "Semua aplikasi", 0, "AdGuard Keluarga")
        snapScroll { ctx.buildParentHome(state, ParentHomeActions({}, {}, {}, {}, {})) }
    }

    @Test
    fun c_kidHome() {
        val v = KidHomeView(ctx, {}, {})
        v.setApps(sampleApps.take(6).map { (n, c) -> KidApp(n, n, FakeIcon(c, n.first())) })
        v.update(24 * 60_000L + 10_000L, 45 * 60_000L, timeUp = false, showLockFallback = false)
        paparazzi.snapshot(v)
    }

    private val moreApps = listOf(
        "Layanan Digital Kota Contoh" to 0xFFE53935.toInt(), "Kalkulator" to 0xFF2E7D32.toInt(),
        "Kamera" to 0xFF455A64.toInt(), "Kalender" to 0xFF1E88E5.toInt(), "Canva" to 0xFF7C4DFF.toInt(),
        "Chrome" to 0xFF4285F4.toInt(), "Duolingo" to 0xFF58CC02.toInt(),
    )

    @Test
    fun d_kidHomeLastMinutes() {
        val v = KidHomeView(ctx, {}, {})
        v.setApps((sampleApps + moreApps).sortedBy { it.first }.map { (n, c) -> KidApp(n, n, FakeIcon(c, n.first())) })
        v.update(4 * 60_000L, 45 * 60_000L, timeUp = false, showLockFallback = false)
        paparazzi.snapshot(v)
    }

    @Test
    fun d2_kidHomeSearch() {
        val v = KidHomeView(ctx, {}, {})
        v.setApps((sampleApps + moreApps).sortedBy { it.first }.map { (n, c) -> KidApp(n, n, FakeIcon(c, n.first())) })
        v.update(24 * 60_000L, 45 * 60_000L, timeUp = false, showLockFallback = false)
        v.setQuery("ka")
        paparazzi.snapshot(v)
    }

    @Test
    fun e_blockScreen() {
        val v = BlockScreen(ctx, noop)
        v.setTarget("com.android.vending", "Google Play Store")
        paparazzi.snapshot(v)
    }

    @Test
    fun f_timeUpScreen() {
        paparazzi.snapshot(TimeUpScreen(ctx, noop))
    }

    private fun pickerApps() = sampleApps.map { (n, c) -> PickerApp(n, n, FakeIcon(c, n.first()), null) } +
        listOf(
            PickerApp("store", "Play Store", FakeIcon(0xFF01875F.toInt(), 'P'), AppCatalog.Risk("Toko aplikasi", "", true)),
            PickerApp("settings", "Setelan", FakeIcon(0xFF607D8B.toInt(), 'S'), AppCatalog.Risk("Pengaturan", "", true)),
            PickerApp("chrome", "Chrome", FakeIcon(0xFF4285F4.toInt(), 'C'), AppCatalog.Risk("Browser", "")),
            PickerApp("wa", "WhatsApp", FakeIcon(0xFF25D366.toInt(), 'W'), AppCatalog.Risk("Chat/sosmed", "")),
            PickerApp("bank", "Mobile Banking", FakeIcon(0xFF0D47A1.toInt(), 'B'), AppCatalog.Risk("Bank/belanja", "", true)),
        )

    @Test
    fun g_appPicker() {
        val rules = AppRules(AppMode.ALL, defaultBlocked = setOf("store", "settings", "bank"), blocked = setOf("Roblox"))
        snapScroll {
            AppPickerPage(ctx, true, rules = { rules }, onMode = {}, onToggle = {}, onBack = {})
                .apply { setApps(pickerApps().sortedBy { it.label }) }.root
        }
    }

    @Test
    fun g2_appPickerListed() {
        val rules = AppRules(AppMode.LISTED, listed = setOf("Minecraft", "YouTube Kids", "Toca Boca"))
        snapScroll {
            AppPickerPage(ctx, false, rules = { rules }, onMode = {}, onToggle = {}, onBack = {})
                .apply { setApps(pickerApps().sortedBy { it.label }) }.root
        }
    }

    @Test
    fun h_settings() {
        val s = SettingsState(adFilter = true, provider = "adguard_family", blockShorts = true, useDnd = true, adminActive = true, xiaomi = true)
        snapScroll { ctx.buildSettingsPage(s, SettingsActions({}, {}, {}, {}, {}, {}, {})) }
    }

    @Test
    fun i_history() {
        val day = 24 * 3_600_000L
        val base = 1_765_600_000_000L
        val items = listOf(
            HistoryEntry(base, base + 52 * 60_000L, 45, 15, 3, listOf("Minecraft", "YouTube Kids", "Toca Boca", "Roblox")),
            HistoryEntry(base - day, base - day + 30 * 60_000L, 30, 0, 0, listOf("Khan Academy Kids")),
            HistoryEntry(base - 2 * day, base - 2 * day + 61 * 60_000L, 60, 0, 1, listOf("Minecraft", "Lego Duplo World")),
        )
        snapScroll { ctx.buildHistoryPage(items, { it }, {}, {}) }
    }

    @Test
    fun j_pinSheet() {
        val card = Sheet.sheetCard(ctx)
        val pad = PinPadView(ctx, onDark = false, autoSubmitLength = 4) { _, _ -> }
        pad.setTitle("Masukkan PIN orang tua")
        card.addView(FrameLayout(ctx).apply { addView(pad, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL)) }, matchWrap())
        card.addView(ctx.pill("Batal", Btn.TEXT) {}, matchWrap())
        paparazzi.snapshot(dimmed(card))
    }

    @Test
    fun k_setupSheet() {
        paparazzi.snapshot(dimmed(ctx.guardSetupSheet(xiaomi = false, restricted = true) {}.previewCard()))
    }

    @Test
    fun l_restrictedSheet() {
        paparazzi.snapshot(dimmed(ctx.restrictedSettingSheet({}, {}).previewCard()))
    }

    @Test
    fun m_durationSheet() {
        val pad = DurationPadView(ctx, onDark = false, 5, 360) {}
        pad.setDigits("130")
        val card = Sheet(ctx).eyebrow("Durasi sesi").title("Mau main berapa lama?").content(pad).action("Batal", Btn.TEXT).previewCard()
        paparazzi.snapshot(dimmed(card))
    }

    @Test
    fun n_timeUpCustom() {
        val v = TimeUpScreen(ctx, noop)
        v.showCustom()
        paparazzi.snapshot(v)
    }

    /** Halaman yang bisa di-scroll: ambil gambar per layar supaya tetap terbaca. */
    private fun snapScroll(build: () -> View) {
        val dm = ctx.resources.displayMetrics
        val probe = build()
        probe.measure(
            View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val total = probe.measuredHeight
        val step = (dm.heightPixels * 0.85f).toInt()
        var offset = 0
        var part = 1
        while (true) {
            paparazzi.snapshot(ScrolledPane(ctx, build(), offset), name = "p$part")
            if (offset + dm.heightPixels >= total || part >= 6) break
            offset += step
            part++
        }
    }

    /** Menampilkan isi penuh sebuah halaman, digeser ke atas sejauh [offset]. */
    private class ScrolledPane(ctx: Context, child: View, private val offset: Int) : FrameLayout(ctx) {
        init { addView(child) }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            getChildAt(0).measure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            )
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            val c = getChildAt(0)
            c.layout(0, -offset, c.measuredWidth, c.measuredHeight - offset)
        }
    }

    private fun dimmed(card: View): View = FrameLayout(ctx).apply {
        setBackgroundColor(0xFF6B6A67.toInt())
        val w = minOf(ctx.dp(520), ctx.resources.displayMetrics.widthPixels - ctx.dp(32))
        addView(card, FrameLayout.LayoutParams(w, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
    }

    /** Ikon contoh: kotak bulat berwarna dengan huruf. */
    private class FakeIcon(private val color: Int, private val letter: Char) : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(c: Canvas) {
            val b = RectF(bounds)
            p.color = color
            c.drawRoundRect(b, b.width() * 0.28f, b.width() * 0.28f, p)
            p.color = 0xFFFFFFFF.toInt()
            p.textSize = b.height() * 0.5f
            p.textAlign = Paint.Align.CENTER
            p.isFakeBoldText = true
            c.drawText(letter.toString(), b.centerX(), b.centerY() + p.textSize * 0.35f, p)
        }
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
