package id.modeanak.core

import android.content.Context
import java.util.Base64

class PinManager(context: Context) {
    sealed interface Result {
        data object Ok : Result
        data class Wrong(val attemptsLeft: Int) : Result
        data class Locked(val seconds: Int) : Result
    }

    private val prefs = Prefs(context)

    fun hasPin(): Boolean = prefs.hasPin

    fun setPin(pin: String) {
        require(PinHasher.isValidPin(pin))
        val salt = PinHasher.newSalt()
        val enc = Base64.getEncoder()
        prefs.pinSalt = enc.encodeToString(salt)
        prefs.pinHash = enc.encodeToString(PinHasher.hash(pin, salt))
        prefs.pinLength = pin.length
        prefs.failedAttempts = 0
        prefs.lockoutUntil = 0L
    }

    fun lockedSeconds(now: Long = System.currentTimeMillis()): Int {
        val left = prefs.lockoutUntil - now
        return if (left > 0) ((left + 999) / 1000).toInt() else 0
    }

    fun check(pin: String, now: Long = System.currentTimeMillis()): Result {
        val locked = lockedSeconds(now)
        if (locked > 0) return Result.Locked(locked)
        val dec = Base64.getDecoder()
        val salt = prefs.pinSalt?.let { dec.decode(it) } ?: return Result.Wrong(0)
        val hash = prefs.pinHash?.let { dec.decode(it) } ?: return Result.Wrong(0)
        if (PinHasher.verify(pin, salt, hash)) {
            prefs.failedAttempts = 0
            return Result.Ok
        }
        val failed = prefs.failedAttempts + 1
        return if (failed >= MAX_ATTEMPTS) {
            prefs.failedAttempts = 0
            prefs.lockoutUntil = now + LOCKOUT_MS
            Result.Locked((LOCKOUT_MS / 1000).toInt())
        } else {
            prefs.failedAttempts = failed
            Result.Wrong(MAX_ATTEMPTS - failed)
        }
    }

    /** null = PIN benar; selain itu pesan kesalahan untuk ditampilkan. */
    fun verifyMessage(pin: String): String? = when (val r = check(pin)) {
        Result.Ok -> null
        is Result.Wrong -> if (r.attemptsLeft > 0) "PIN salah. Sisa ${r.attemptsLeft} kali coba." else "PIN salah."
        is Result.Locked -> "Terlalu banyak salah. Coba lagi dalam ${r.seconds} detik."
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        const val LOCKOUT_MS = 30_000L
    }
}
