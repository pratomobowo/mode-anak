package id.modeanak.core

/** Cara orang tua mengatur aplikasi anak. */
enum class AppMode(val id: String) {
    /** Semua aplikasi boleh, kecuali toko aplikasi, pemasangan aplikasi, Pengaturan, serta bank & belanja. */
    ALL("all"),

    /** Paling ketat: hanya aplikasi yang dicentang orang tua. */
    LISTED("list"),
    ;

    companion object {
        fun of(id: String?): AppMode? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Aplikasi mana yang boleh dibuka anak. Murni (tanpa Android), jadi bisa diuji.
 *
 * - [listed]: centangan untuk mode [AppMode.LISTED].
 * - [defaultBlocked]: dikunci otomatis di mode [AppMode.ALL] (toko aplikasi, installer, Pengaturan, bank & belanja).
 * - [blocked] / [unblocked]: pengecualian dari orang tua di mode [AppMode.ALL].
 */
data class AppRules(
    val mode: AppMode,
    val listed: Set<String> = emptySet(),
    val defaultBlocked: Set<String> = emptySet(),
    val blocked: Set<String> = emptySet(),
    val unblocked: Set<String> = emptySet(),
) {
    fun allows(pkg: String): Boolean = when (mode) {
        AppMode.LISTED -> pkg in listed
        AppMode.ALL -> pkg !in blocked && (pkg !in defaultBlocked || pkg in unblocked)
    }

    /** Aturan baru setelah orang tua menyalakan/mematikan satu aplikasi di mode yang sedang dipakai. */
    fun set(pkg: String, allow: Boolean): AppRules = when (mode) {
        AppMode.LISTED -> copy(listed = if (allow) listed + pkg else listed - pkg)
        AppMode.ALL -> if (allow) {
            copy(blocked = blocked - pkg, unblocked = unblocked + pkg)
        } else {
            copy(blocked = blocked + pkg, unblocked = unblocked - pkg)
        }
    }
}
