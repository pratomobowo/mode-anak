package id.modeanak.guard

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import id.modeanak.core.AppCatalog
import id.modeanak.core.AppMode
import id.modeanak.core.AppRules
import id.modeanak.core.Beeper
import id.modeanak.core.Notifications
import id.modeanak.core.Prefs
import id.modeanak.core.SessionController
import id.modeanak.core.SessionStore
import id.modeanak.ui.KidHomeActivity
import id.modeanak.ui.MainActivity

/**
 * "Penjaga Akses": selama sesi aktif, menutup aplikasi yang tidak diizinkan dengan layar PIN,
 * menghitung waktu, dan memblokir YouTube Shorts. Di luar sesi tidak melakukan apa-apa.
 */
class GuardService : AccessibilityService(), OverlayActions {

    companion object {
        @Volatile
        var instance: GuardService? = null
            private set

        fun isEnabled(ctx: Context): Boolean {
            if (instance != null) return true
            val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?: return false
            val me = ComponentName(ctx, GuardService::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private lateinit var session: SessionStore
    private lateinit var overlays: OverlayController
    private lateinit var policy: AccessPolicy
    private var homePackages: Set<String> = emptySet()
    private var rules = AppRules(AppMode.LISTED)
    private var blockShorts = true

    private var lastShortsCheck = 0L
    private var lastShortsBack = 0L
    private var lastKidHome = 0L
    private var lastNotif = 0L
    private var lastVpnCheck = 0L
    private var focusRequest: AudioFocusRequest? = null

    /** Di luar sesi penjaga mematikan dirinya, supaya aplikasi bank (BCA, dll.) tidak menolak jalan. */
    private val autoOff = Runnable {
        if (::session.isInitialized && !session.active && prefs.guardOnlyInSession) {
            try { disableSelf() } catch (e: Exception) { }
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            onTick()
            if (session.active) handler.postDelayed(this, 1000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = Prefs(this)
        session = SessionStore(this)
        overlays = OverlayController(this)
        instance = this
        prefs.guardSetupDone = true
        onSessionChanged()
    }

    /** Dipanggil saat sesi mulai, diperpanjang, atau selesai. */
    fun onSessionChanged() {
        if (!::session.isInitialized) return
        handler.removeCallbacks(tick)
        handler.removeCallbacks(autoOff)
        if (session.active) {
            refreshConfig()
            if (!session.timeUp) {
                overlays.hideTimeUp()
                releaseAudioFocus()
            }
            lastNotif = 0L
            handler.post(tick)
            SessionController.ensureVpn(this)
        } else {
            overlays.hideAll()
            releaseAudioFocus()
            if (prefs.guardOnlyInSession) {
                val hold = (prefs.guardHoldUntil - System.currentTimeMillis()).coerceIn(0L, 15 * 60_000L)
                handler.postDelayed(autoOff, hold + 1500L)
            }
        }
    }

    private fun refreshConfig() {
        homePackages = queryHomePackages()
        policy = AccessPolicy(packageName, homePackages, queryKeyboards())
        rules = AppCatalog.rules(this, prefs)
        blockShorts = prefs.blockShorts
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !::session.isInitialized || !session.active) return
        val pkg = event.packageName?.toString() ?: return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                handleWindow(pkg, event.className?.toString(), event.windowId)
                maybeCheckShorts(pkg)
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> maybeCheckShorts(pkg)
        }
    }

    private fun handleWindow(pkg: String, cls: String?, windowId: Int) {
        if (!::policy.isInitialized) refreshConfig()
        // Hanya jendela aplikasi yang dinilai. Overlay sistem (Game Turbo, sidebar, gelembung) diabaikan.
        val type = windowTypeOf(windowId)
        if (type != null && type != AccessibilityWindowInfo.TYPE_APPLICATION) return
        if (isLocked()) return
        when (policy.decide(pkg, cls, rules, session.tempAllowed)) {
            Decision.IGNORE -> Unit
            Decision.ALLOW -> {
                overlays.hideBlock()
                if (pkg != packageName) session.recordOpened(pkg)
            }
            Decision.GO_KID_HOME -> {
                overlays.hideBlock()
                openKidHome()
            }
            Decision.BLOCK -> {
                if (overlays.showBlock(pkg, AppCatalog.label(this, pkg))) session.recordBlocked()
            }
        }
    }

    private fun windowTypeOf(windowId: Int): Int? = try {
        windows.firstOrNull { it.id == windowId }?.type
    } catch (e: Exception) {
        null
    }

    private fun isLocked(): Boolean = try {
        getSystemService(KeyguardManager::class.java).isKeyguardLocked
    } catch (e: Exception) {
        false
    }

    private fun onTick() {
        if (!session.active) {
            onSessionChanged()
            return
        }
        // Saat layar terkunci, overlay disembunyikan supaya orang tua tetap bisa membuka kunci tablet.
        val locked = isLocked()
        if (locked) {
            overlays.hideBlock()
            overlays.hideTimeUp()
        }
        val now = System.currentTimeMillis()
        val remaining = session.remainingMs(now)
        when {
            session.timeUp -> if (!locked) overlays.showTimeUp()
            remaining <= 0L -> onTimeUp(locked)
            remaining <= 60_000L && !session.warned1 -> {
                session.markWarned1()
                if (!locked) {
                    overlays.showBanner("⏰ Sisa 1 menit lagi. Siap-siap selesai ya!")
                    Beeper.beep(2)
                }
            }
            remaining <= 5 * 60_000L && !session.warned5 -> {
                session.markWarned5()
                if (!locked) {
                    overlays.showBanner("⏰ Sisa 5 menit lagi")
                    Beeper.beep(1)
                }
            }
        }
        if (now - lastNotif >= 15_000L) {
            lastNotif = now
            Notifications.showSession(this, session)
        }
        val up = SystemClock.elapsedRealtime()
        if (up - lastVpnCheck >= 10_000L) {
            lastVpnCheck = up
            SessionController.ensureVpn(this)
        }
        if (!locked) enforceForeground()
    }

    /**
     * Jaring pengaman tiap detik: nilai ulang jendela aplikasi yang sedang aktif.
     * Ini juga mengoreksi layar blokir yang salah muncul.
     */
    private fun enforceForeground() {
        if (session.timeUp || !::policy.isInitialized) return
        val pkg = activeAppPackage() ?: return
        if (pkg == packageName) return
        when (policy.decide(pkg, null, rules, session.tempAllowed)) {
            Decision.ALLOW -> overlays.hideBlock()
            Decision.GO_KID_HOME -> {
                overlays.hideBlock()
                openKidHome()
            }
            Decision.BLOCK -> if (overlays.showBlock(pkg, AppCatalog.label(this, pkg))) session.recordBlocked()
            Decision.IGNORE -> Unit
        }
    }

    /** Paket dari jendela aplikasi yang aktif; null kalau yang aktif bukan jendela aplikasi (status bar, keyboard, overlay). */
    @Suppress("DEPRECATION")
    private fun activeAppPackage(): String? {
        val ws = try { windows } catch (e: Exception) { null }
        val active = ws?.firstOrNull { it.isActive }
        if (active != null) {
            if (active.type != AccessibilityWindowInfo.TYPE_APPLICATION) return null
            val root = active.root ?: return null
            val pkg = root.packageName?.toString()
            root.recycle()
            return pkg
        }
        // Jendela aktif tidak terdaftar (misalnya tertutup layar blokir): pakai jendela yang memegang fokus.
        val root = try { rootInActiveWindow } catch (e: Exception) { null } ?: return null
        val pkg = root.packageName?.toString()
        root.recycle()
        return pkg
    }

    private fun onTimeUp(locked: Boolean) {
        session.markTimeUp()
        Notifications.showSession(this, session)
        requestAudioFocus()
        if (locked) return
        Beeper.beep(3)
        performGlobalAction(GLOBAL_ACTION_HOME)
        openKidHome(force = true)
        overlays.showTimeUp()
    }

    private fun maybeCheckShorts(pkg: String) {
        if (!blockShorts || pkg !in ShortsDetector.PACKAGES) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastShortsCheck < 400L || now - lastShortsBack < 1500L) return
        lastShortsCheck = now
        val root = findRootFor(pkg) ?: return
        val shorts = try { ShortsDetector.isShortsOnScreen(root) } catch (e: Exception) { false }
        @Suppress("DEPRECATION") root.recycle()
        if (shorts) {
            lastShortsBack = now
            performGlobalAction(GLOBAL_ACTION_BACK)
            overlays.showBanner("Shorts tidak tersedia di Mode Anak 🙂")
        }
    }

    private fun findRootFor(pkg: String): AccessibilityNodeInfo? {
        val active = try { rootInActiveWindow } catch (e: Exception) { null }
        if (active != null && active.packageName?.toString() == pkg) return active
        @Suppress("DEPRECATION") active?.recycle()
        return try {
            windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.root?.packageName?.toString() == pkg }?.root
        } catch (e: Exception) {
            null
        }
    }

    fun openKidHome(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastKidHome < 1000L) return
        lastKidHome = now
        try {
            startActivity(
                Intent(this, KidHomeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        } catch (e: Exception) {
            // HyperOS: izin "Tampilkan jendela pop-up saat berjalan di latar belakang" belum diberikan
        }
    }

    // ---- Dipanggil dari layar overlay ----

    override fun blockBack() {
        performGlobalAction(GLOBAL_ACTION_BACK)
    }

    override fun blockHome() {
        overlays.hideBlock()
        openKidHome(force = true)
    }

    override fun tempAllow(pkg: String) {
        session.addTempAllowed(pkg)
        overlays.hideBlock()
    }

    override fun extendSession(minutes: Int) {
        SessionController.extend(this, minutes)
    }

    override fun endSession() {
        SessionController.end(this)
        try {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(MainActivity.EXTRA_SESSION_ENDED, true),
            )
        } catch (e: Exception) {
            // abaikan
        }
    }

    // ---- Audio: hentikan video/game saat waktu habis ----

    private fun requestAudioFocus() {
        if (focusRequest != null) return
        val am = getSystemService(AudioManager::class.java)
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setOnAudioFocusChangeListener { }
            .build()
        try {
            am.requestAudioFocus(req)
            focusRequest = req
        } catch (e: Exception) {
            // abaikan
        }
    }

    private fun releaseAudioFocus() {
        val req = focusRequest ?: return
        try { getSystemService(AudioManager::class.java).abandonAudioFocusRequest(req) } catch (e: Exception) { }
        focusRequest = null
    }

    // ---- Info perangkat ----

    @Suppress("DEPRECATION")
    private fun queryHomePackages(): Set<String> {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val found = packageManager.queryIntentActivities(i, android.content.pm.PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }
            .toMutableSet()
        found += setOf("com.miui.home", "com.mi.android.globallauncher")
        return found
    }

    private fun queryKeyboards(): Set<String> {
        val imm = getSystemService(InputMethodManager::class.java)
        val list = try { imm.inputMethodList.map { it.packageName } } catch (e: Exception) { emptyList() }
        return list.toSet() + setOf(
            "com.google.android.inputmethod.latin", "com.touchtype.swiftkey",
            "com.baidu.input_mi", "com.sohu.inputmethod.sogou.xiaomi",
        )
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        cleanup()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        handler.removeCallbacks(tick)
        handler.removeCallbacks(autoOff)
        if (::overlays.isInitialized) overlays.hideAll()
        releaseAudioFocus()
        if (instance === this) instance = null
    }
}
