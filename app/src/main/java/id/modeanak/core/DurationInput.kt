package id.modeanak.core

/** Batas durasi yang bisa diatur orang tua. */
object SessionLimits {
    const val MIN_MINUTES = 5
    /** Satu sesi paling lama 6 jam (mencegah salah ketik, mis. 9 jam). */
    const val MAX_SESSION_MINUTES = 360
    /** Tambahan waktu sekali tambah paling lama 4 jam. */
    const val MAX_EXTEND_MINUTES = 240
}

/**
 * Input durasi ala timer jam: angka masuk dari kanan sebagai j:mm.
 * "45" = 45 menit, "90" = 90 menit (1 jam 30), "130" = 1 jam 30 menit.
 */
object DurationInput {
    const val MAX_DIGITS = 3

    /** Jam dan menit seperti yang diketik (menit bisa lebih dari 59, mis. "90"). */
    fun parts(digits: String): Pair<Int, Int> {
        val p = digits.takeLast(MAX_DIGITS).padStart(MAX_DIGITS, '0')
        return p.substring(0, 1).toInt() to p.substring(1).toInt()
    }

    fun minutes(digits: String): Int {
        val (h, m) = parts(digits)
        return h * 60 + m
    }

    /** Pesan kesalahan, atau null kalau durasi bisa dipakai. */
    fun problem(minutes: Int, min: Int, max: Int): String? = when {
        minutes < min -> "Minimal ${TimeText.minutesLabel(min)}"
        minutes > max -> "Maksimal ${TimeText.minutesLabel(max)}"
        else -> null
    }
}
