package id.modeanak.core

import android.content.Context

/** Pengaturan orang tua. Semua tersimpan lokal di perangkat. */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var pinHash: String?
        get() = sp.getString("pinHash", null)
        set(v) { sp.edit().putString("pinHash", v).commit() }

    var pinSalt: String?
        get() = sp.getString("pinSalt", null)
        set(v) { sp.edit().putString("pinSalt", v).commit() }

    var pinLength: Int
        get() = sp.getInt("pinLength", 4)
        set(v) { sp.edit().putInt("pinLength", v).apply() }

    val hasPin: Boolean get() = pinHash != null && pinSalt != null

    var allowedPackages: Set<String>
        get() = sp.getStringSet("allowed", emptySet())?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet("allowed", HashSet(v)).apply() }

    /** Mode akses aplikasi. Pengguna lama yang sudah mencentang aplikasi tetap di mode daftar. */
    var appMode: AppMode
        get() = AppMode.of(sp.getString("appMode", null))
            ?: if (allowedPackages.isNotEmpty()) AppMode.LISTED else AppMode.ALL
        set(v) { sp.edit().putString("appMode", v.id).apply() }

    /** Mode semua aplikasi: aplikasi yang dikunci orang tua. */
    var blockedPackages: Set<String>
        get() = sp.getStringSet("blocked", emptySet())?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet("blocked", HashSet(v)).apply() }

    /** Mode semua aplikasi: aplikasi berisiko yang tetap diizinkan orang tua. */
    var unblockedPackages: Set<String>
        get() = sp.getStringSet("unblocked", emptySet())?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet("unblocked", HashSet(v)).apply() }

    fun saveRules(r: AppRules) {
        sp.edit()
            .putString("appMode", r.mode.id)
            .putStringSet("allowed", HashSet(r.listed))
            .putStringSet("blocked", HashSet(r.blocked))
            .putStringSet("unblocked", HashSet(r.unblocked))
            .apply()
    }

    var defaultMinutes: Int
        get() = sp.getInt("defaultMinutes", 30)
        set(v) { sp.edit().putInt("defaultMinutes", v).apply() }

    var adFilterEnabled: Boolean
        get() = sp.getBoolean("adFilter", true)
        set(v) { sp.edit().putBoolean("adFilter", v).apply() }

    /** Salah satu id di [DnsProviders]. */
    var dnsProvider: String
        get() = sp.getString("dnsProvider", DnsProviders.DEFAULT) ?: DnsProviders.DEFAULT
        set(v) { sp.edit().putString("dnsProvider", v).apply() }

    var blockShorts: Boolean
        get() = sp.getBoolean("blockShorts", true)
        set(v) { sp.edit().putBoolean("blockShorts", v).apply() }

    var useDnd: Boolean
        get() = sp.getBoolean("useDnd", true)
        set(v) { sp.edit().putBoolean("useDnd", v).apply() }

    var failedAttempts: Int
        get() = sp.getInt("failedAttempts", 0)
        set(v) { sp.edit().putInt("failedAttempts", v).commit() }

    var lockoutUntil: Long
        get() = sp.getLong("lockoutUntil", 0L)
        set(v) { sp.edit().putLong("lockoutUntil", v).commit() }

    /** Orang tua sudah menandai langkah HyperOS (autostart, baterai, pop-up) selesai. */
    /** Penjaga Akses hanya menyala selama sesi, supaya aplikasi bank tetap bisa dibuka di luar sesi. */
    var guardOnlyInSession: Boolean
        get() = sp.getBoolean("guardOnlyInSession", true)
        set(v) { sp.edit().putBoolean("guardOnlyInSession", v).apply() }

    /** Penjaga Akses pernah berhasil dinyalakan (izin setelan terbatas sudah beres). */
    var guardSetupDone: Boolean
        get() = sp.getBoolean("guardSetupDone", false)
        set(v) { sp.edit().putBoolean("guardSetupDone", v).apply() }

    /** Jam (ms) sampai kapan penjaga dibiarkan menyala walau belum ada sesi (orang tua sedang menyiapkan). */
    var guardHoldUntil: Long
        get() = sp.getLong("guardHoldUntil", 0L)
        set(v) { sp.edit().putLong("guardHoldUntil", v).apply() }

    var hyperosDone: Boolean
        get() = sp.getBoolean("hyperosDone", false)
        set(v) { sp.edit().putBoolean("hyperosDone", v).apply() }

    /** Status Jangan Ganggu sebelum sesi, untuk dipulihkan. -1 = tidak ada yang disimpan. */
    var savedDndFilter: Int
        get() = sp.getInt("savedDndFilter", -1)
        set(v) { sp.edit().putInt("savedDndFilter", v).commit() }

    var savedDndPolicy: String?
        get() = sp.getString("savedDndPolicy", null)
        set(v) { sp.edit().putString("savedDndPolicy", v).commit() }
}

object DnsProviders {
    data class Provider(val id: String, val name: String, val detail: String, val servers: List<String>)

    const val DEFAULT = "adguard_family"

    val ALL = listOf(
        Provider(
            "adguard_family", "AdGuard Keluarga",
            "Blok iklan, pelacak, situs dewasa, dan wajibkan SafeSearch/Mode Terbatas YouTube.",
            listOf("94.140.14.15", "94.140.15.16"),
        ),
        Provider(
            "adguard", "AdGuard Standar",
            "Blok iklan, pelacak, dan situs penipuan.",
            listOf("94.140.14.14", "94.140.15.15"),
        ),
        Provider(
            "cloudflare_family", "Cloudflare Keluarga",
            "Blok malware dan situs dewasa (iklan tidak diblok).",
            listOf("1.1.1.3", "1.0.0.3"),
        ),
    )

    fun byId(id: String): Provider = ALL.firstOrNull { it.id == id } ?: ALL.first()
}
