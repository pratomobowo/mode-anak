package id.modeanak.core

import android.content.Context
import kotlin.math.max

/** Status sesi anak. Disimpan supaya tetap berlaku setelah aplikasi dimatikan atau tablet restart. */
class SessionStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)

    val active: Boolean get() = sp.getBoolean("active", false)
    val startedAt: Long get() = sp.getLong("startedAt", 0L)
    val endsAt: Long get() = sp.getLong("endsAt", 0L)
    val plannedMinutes: Int get() = sp.getInt("planned", 0)
    val extendedMinutes: Int get() = sp.getInt("extended", 0)
    val timeUp: Boolean get() = sp.getBoolean("timeUp", false)
    val warned5: Boolean get() = sp.getBoolean("warned5", false)
    val warned1: Boolean get() = sp.getBoolean("warned1", false)
    val tempAllowed: Set<String> get() = sp.getStringSet("tempAllowed", emptySet())?.toSet() ?: emptySet()
    val blockedCount: Int get() = sp.getInt("blocked", 0)
    val appsOpened: Set<String> get() = sp.getStringSet("opened", emptySet())?.toSet() ?: emptySet()

    fun remainingMs(now: Long = System.currentTimeMillis()): Long = max(0L, endsAt - now)

    fun totalMs(): Long = max(1L, endsAt - startedAt)

    fun start(minutes: Int, now: Long = System.currentTimeMillis()) {
        val (w5, w1) = SessionMath.warnedFor(minutes * 60_000L)
        sp.edit().clear()
            .putBoolean("active", true)
            .putLong("startedAt", now)
            .putLong("endsAt", now + minutes * 60_000L)
            .putInt("planned", minutes)
            .putBoolean("warned5", w5)
            .putBoolean("warned1", w1)
            .commit()
    }

    fun extend(minutes: Int, now: Long = System.currentTimeMillis()) {
        val newEnd = SessionMath.endAfterExtend(now, endsAt, minutes)
        val (w5, w1) = SessionMath.warnedFor(newEnd - now)
        sp.edit()
            .putLong("endsAt", newEnd)
            .putInt("extended", extendedMinutes + minutes)
            .putBoolean("timeUp", false)
            .putBoolean("warned5", w5)
            .putBoolean("warned1", w1)
            .commit()
    }

    fun markWarned5() { sp.edit().putBoolean("warned5", true).apply() }
    fun markWarned1() { sp.edit().putBoolean("warned5", true).putBoolean("warned1", true).apply() }
    fun markTimeUp() { sp.edit().putBoolean("timeUp", true).commit() }

    fun addTempAllowed(pkg: String) {
        sp.edit().putStringSet("tempAllowed", HashSet(tempAllowed + pkg)).commit()
    }

    fun recordBlocked() { sp.edit().putInt("blocked", blockedCount + 1).apply() }

    fun recordOpened(pkg: String) {
        val now = appsOpened
        if (pkg !in now) sp.edit().putStringSet("opened", HashSet(now + pkg)).apply()
    }

    fun end() { sp.edit().clear().commit() }
}
