package id.modeanak.guard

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
    private val allowed = setOf("com.game.kids", "com.google.android.youtube")

    private fun d(pkg: String?, cls: String? = null, temp: Set<String> = emptySet()) = policy.decide(pkg, cls, allowed, temp)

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
    fun shortsIdMatching() {
        assertTrue(ShortsDetector.matchesId("com.google.android.youtube:id/reel_progress_bar"))
        assertTrue(ShortsDetector.matchesId("com.google.android.youtube:id/reel_player_page_container"))
        assertFalse(ShortsDetector.matchesId("com.google.android.youtube:id/watch_player"))
        assertFalse(ShortsDetector.matchesId(null))
    }
}
