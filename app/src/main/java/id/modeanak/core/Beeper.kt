package id.modeanak.core

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

object Beeper {
    fun beep(times: Int = 1) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
            val handler = Handler(Looper.getMainLooper())
            for (i in 0 until times) {
                handler.postDelayed({ tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 350) }, i * 600L)
            }
            handler.postDelayed({ tg.release() }, times * 600L + 400L)
        } catch (e: Exception) {
            // ToneGenerator bisa gagal kalau audio sedang dipakai sistem
        }
    }
}
