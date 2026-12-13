package id.modeanak.core

import kotlin.math.max

object TimeText {
    /** Sisa waktu untuk anak: "25 menit" atau "40 detik". */
    fun remaining(ms: Long): String {
        val safe = max(0L, ms)
        if (safe >= 60_000L) {
            val minutes = (safe + 59_999L) / 60_000L
            return minutesLabel(minutes.toInt())
        }
        val seconds = (safe + 999L) / 1000L
        return "$seconds detik"
    }

    /** Durasi: "45 menit", "1 jam", "1 jam 30 menit". */
    fun minutesLabel(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "$m menit"
            m == 0 -> "$h jam"
            else -> "$h jam $m menit"
        }
    }
}

/** Hitungan sesi yang murni (bisa diuji tanpa perangkat). */
object SessionMath {
    const val WARN_5_MS = 5 * 60_000L
    const val WARN_1_MS = 60_000L

    fun endAfterExtend(now: Long, endsAt: Long, minutes: Int): Long =
        max(now, endsAt) + minutes * 60_000L

    /** Peringatan yang dianggap sudah lewat untuk sisa waktu tertentu (supaya tidak berbunyi dobel). */
    fun warnedFor(remainingMs: Long): Pair<Boolean, Boolean> =
        Pair(remainingMs <= WARN_5_MS, remainingMs <= WARN_1_MS)
}
