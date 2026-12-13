package id.modeanak.guard

import id.modeanak.core.AppMode
import id.modeanak.core.AppRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessPolicyTest {
    private val policy = AccessPolicy(
        ownPackage = "id.modeanak",
        homePackages = setOf("com.miui.home", "com.android.settings"),
        keyboards = setOf("com.google.android.inputmethod.latin"),
    )
    private val listed = AppRules(AppMode.LISTED, listed = setOf("com.game.kids", "com.google.android.youtube"))
    private val all = AppRules(
        AppMode.ALL,
        defaultBlocked = setOf("com.android.vending", "com.google.android.packageinstaller", "com.android.settings", "com.shopee.id"),
        blocked = setOf("com.whatsapp"),
        unblocked = setOf("com.shopee.id"),
    )

    private fun d(pkg: String?, cls: String? = null, temp: Set<String> = emptySet()) = policy.decide(pkg, cls, listed, temp)
    private fun a(pkg: String?, cls: String? = null) = policy.decide(pkg, cls, all, emptySet())

    @Test
    fun allowedAppsAreAllowed() {
        assertEquals(Decision.ALLOW, d("com.game.kids", "com.game.kids.MainActivity"))
        assertEquals(Decision.ALLOW, d("com.google.android.youtube"))
    }

    @Test
    fun storesBrowsersAndSettingsAreBlocked() {
        assertEquals(Decision.BLOCK, d("com.android.vending"))
        assertEquals(Decision.BLOCK, d("com.xiaomi.mipicks"))
        assertEquals(Decision.BLOCK, d("com.android.chrome"))
        assertEquals(Decision.BLOCK, d("com.android.settings", "com.android.settings.Settings"))
        assertEquals(Decision.BLOCK, d("com.miui.packageinstaller"))
    }

    @Test
    fun launcherGoesToKidHomeButSettingsFallbackHomeDoesNot() {
        assertEquals(Decision.GO_KID_HOME, d("com.miui.home"))
        assertEquals(Decision.BLOCK, d("com.android.settings", "com.android.settings.FallbackHome"))
    }

    @Test
    fun systemWindowsAndToastsAreIgnored() {
        assertEquals(Decision.IGNORE, d("com.android.systemui"))
        assertEquals(Decision.IGNORE, d("com.google.android.permissioncontroller"))
        assertEquals(Decision.IGNORE, d("com.random.app", "android.widget.Toast\$TN"))
        assertEquals(Decision.IGNORE, d(null))
        assertEquals(Decision.IGNORE, d(""))
    }

    @Test
    fun keyboardWindowIgnoredButKeyboardSettingsBlocked() {
        assertEquals(Decision.IGNORE, d("com.google.android.inputmethod.latin", "android.inputmethodservice.SoftInputWindow"))
        assertEquals(Decision.BLOCK, d("com.google.android.inputmethod.latin", "com.android.inputmethod.latin.SettingsActivity"))
    }

    @Test
    fun ownActivitiesAllowedButOwnOverlaysIgnored() {
        assertEquals(Decision.ALLOW, d("id.modeanak", "id.modeanak.ui.KidHomeActivity"))
        assertEquals(Decision.IGNORE, d("id.modeanak", "android.widget.FrameLayout"))
        assertEquals(Decision.IGNORE, d("id.modeanak", "id.modeanak.guard.BlockScreen"))
    }

    @Test
    fun tempAllowedWorksOnlyWhenGranted() {
        assertEquals(Decision.BLOCK, d("com.other.game"))
        assertEquals(Decision.ALLOW, d("com.other.game", temp = setOf("com.other.game")))
    }

    @Test
    fun allModeOpensEverythingExceptInstallAndSettings() {
        assertEquals(Decision.ALLOW, a("com.random.game"))
        assertEquals(Decision.ALLOW, a("com.android.chrome"))
        assertEquals(Decision.BLOCK, a("com.android.vending"))
        assertEquals(Decision.BLOCK, a("com.google.android.packageinstaller", "com.android.packageinstaller.PackageInstallerActivity"))
        assertEquals(Decision.BLOCK, a("com.android.settings", "com.android.settings.Settings"))
        // Pengecualian dari orang tua
        assertEquals(Decision.BLOCK, a("com.whatsapp"))
        assertEquals(Decision.ALLOW, a("com.shopee.id"))
        // Launcher tetap diarahkan ke beranda anak
        assertEquals(Decision.GO_KID_HOME, a("com.miui.home"))
    }

    @Test
    fun rulesToggleInBothModes() {
        val r1 = all.set("com.android.vending", true)
        assertTrue(r1.allows("com.android.vending"))
        assertFalse(r1.set("com.android.vending", false).allows("com.android.vending"))
        val r2 = all.set("com.random.game", false)
        assertFalse(r2.allows("com.random.game"))
        assertTrue(r2.set("com.random.game", true).allows("com.random.game"))
        val r3 = listed.set("com.random.game", true)
        assertTrue(r3.allows("com.random.game"))
        assertFalse(r3.allows("com.other.game"))
    }

    @Test
    fun shortsIdMatching() {
        assertTrue(ShortsDetector.matchesId("com.google.android.youtube:id/reel_progress_bar"))
        assertTrue(ShortsDetector.matchesId("com.google.android.youtube:id/reel_player_page_container"))
        assertFalse(ShortsDetector.matchesId("com.google.android.youtube:id/watch_player"))
        assertFalse(ShortsDetector.matchesId(null))
    }
}
