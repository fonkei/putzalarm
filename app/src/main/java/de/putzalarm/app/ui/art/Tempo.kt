package de.putzalarm.app.ui.art

import android.os.SystemClock
import android.util.Log

/**
 * Zeitmessung fürs Tablet: `adb logcat -s PutzTempo` zeigt, wie lange der Weg vom Antippen des Profilbilds
 * bis zum Startbildschirm dauert und was dabei Zeit kostet.
 */
object Tempo {
    const val TAG = "PutzTempo"
    private var mark = 0L

    fun start(what: String) {
        mark = SystemClock.uptimeMillis()
        Log.i(TAG, "$what: los")
    }

    fun step(what: String) {
        if (mark == 0L) return
        Log.i(TAG, "$what: ${SystemClock.uptimeMillis() - mark} ms")
    }
}
