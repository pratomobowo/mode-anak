package id.modeanak.guard

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Mendeteksi pemutar YouTube Shorts lewat ID tampilan.
 * Ide dan ID diadaptasi dari proyek open-source "Shorts Blocker" (Apache 2.0) oleh atick-faisal.
 */
object ShortsDetector {
    const val YOUTUBE = "com.google.android.youtube"
    val PACKAGES = setOf(YOUTUBE)

    private val PATTERNS = listOf("reel_progress_bar", "reel_player_page_container")
    private val VIEW_IDS = PATTERNS.map { "$YOUTUBE:id/$it" }

    fun matchesId(viewId: String?): Boolean =
        viewId != null && PATTERNS.any { viewId.contains(it) }

    @Suppress("DEPRECATION")
    fun isShortsOnScreen(root: AccessibilityNodeInfo): Boolean {
        for (id in VIEW_IDS) {
            val nodes = try { root.findAccessibilityNodeInfosByViewId(id) } catch (e: Exception) { emptyList() }
            var found = false
            for (n in nodes) {
                if (!found && n.isVisibleToUser && matchesId(n.viewIdResourceName)) found = true
                n.recycle()
            }
            if (found) return true
        }
        return false
    }
}
