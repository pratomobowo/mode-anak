package id.modeanak.guard

import id.modeanak.core.AppRules

/** Keputusan untuk setiap jendela yang muncul selama sesi anak. Murni, tanpa Android, jadi bisa diuji. */
enum class Decision { IGNORE, ALLOW, GO_KID_HOME, BLOCK }

class AccessPolicy(
    private val ownPackage: String,
    homePackages: Set<String>,
    private val keyboards: Set<String>,
) {
    private val homes = homePackages - setOf("com.android.settings", ownPackage)

    fun decide(pkg: String?, className: String?, rules: AppRules, tempAllowed: Set<String>): Decision {
        if (pkg.isNullOrEmpty()) return Decision.IGNORE
        val cls = className.orEmpty()
        if (cls.contains("Toast")) return Decision.IGNORE
        if (pkg == ownPackage) {
            // Activity Mode Anak sendiri boleh; jendela overlay/dialog milik sendiri diabaikan.
            return if (cls.startsWith("$ownPackage.ui.")) Decision.ALLOW else Decision.IGNORE
        }
        if (pkg in SYSTEM_SAFE) return Decision.IGNORE
        if (pkg in keyboards && !cls.contains("Activity")) return Decision.IGNORE
        if (pkg in homes) return Decision.GO_KID_HOME
        if (rules.allows(pkg) || pkg in tempAllowed) return Decision.ALLOW
        return Decision.BLOCK
    }

    companion object {
        /** Jendela sistem yang tidak boleh diganggu (status bar, dialog izin, pemilih aplikasi, telepon). */
        val SYSTEM_SAFE = setOf(
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.intentresolver",
            "com.lbe.security.miui",
            "com.google.android.gms",
            "com.android.incallui",
            "com.android.server.telecom",
        )
    }
}
