package de.putzalarm.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import de.putzalarm.app.ui.art.Sprites
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Vom 20. bis 24. Dezember fliegt beim Putzen der Weihnachtsschlitten vorbei. */
fun isSleighTime(): Boolean {
    val d = java.time.LocalDate.now()
    // Zum Ausprobieren auch am 3. und 4. Dezember 2026 (danach von selbst wieder aus)
    if (d.year == 2026 && d.monthValue == 12 && d.dayOfMonth in 3..4) return true
    return d.monthValue == 12 && d.dayOfMonth in 20..24
}

/**
 * Wann der Weihnachtsschlitten in einer Putzrunde vorbeifliegt: viermal, gleichmäßig verteilt (mindestens dreimal,
 * auch bei 90 Sekunden). Bei jedem Start ruft der Weihnachtsmann „Ho, ho, ho!“ über [onHoHoHo].
 */
class SleighFlights(duration: Int, private val onHoHoHo: (first: Boolean) -> Unit) {
    private val starts = (0 until 4).map { duration * (0.1f + it * 0.24f) }.filter { it + FlySeconds < duration }
    private var announced = -1
    /** Sekunden seit Beginn des aktuellen Vorbeiflugs, oder -1, wenn gerade keiner fliegt. Nur beim Zeichnen gelesen. */
    val t = mutableFloatStateOf(-1f)

    fun step(elapsed: Float) {
        val i = starts.indexOfLast { elapsed >= it }
        val since = if (i >= 0) elapsed - starts[i] else -1f
        t.floatValue = if (i >= 0 && since < FlySeconds) since else -1f
        if (i > announced && since in 0f..FlySeconds) { announced = i; onHoHoHo(i == 0) }
    }

    companion object { const val FlySeconds = 6.5f }
}

/** Der Schlitten fliegt oben von links nach rechts übers Bild, wippt dabei und zieht eine Glitzerspur. */
@Composable
fun SleighLayer(flights: SleighFlights, modifier: Modifier = Modifier.fillMaxSize()) {
    Canvas(modifier.graphicsLayer()) {
        val t = flights.t.floatValue
        if (t < 0f) return@Canvas
        val img = Sprites.sleigh((t * 6).toInt())
        val dw = size.width * 0.42f
        val dh = dw * img.height / img.width
        fun pos(tt: Float): Offset {
            val u = tt / SleighFlights.FlySeconds
            return Offset(-dw + (size.width + dw) * u, size.height * 0.07f + sin(u * 2 * PI.toFloat()) * size.height * 0.05f)
        }
        // Glitzerspur hinter dem Schlitten
        for (k in 1..16) {
            val tk = t - k * 0.06f
            if (tk < 0f) continue
            val p = pos(tk)
            val a = 1f - k / 17f
            val jx = sin(k * 12.9f) * dw * 0.015f
            val jy = sin(k * 7.3f + t * 3) * dh * 0.06f
            val c = Offset(p.x + dw * 0.02f + jx, p.y + dh * 0.72f + jy)
            drawCircle(Color(0xFFFFE680).copy(alpha = a * 0.5f), dw * 0.012f * (1.6f - a * 0.4f), c)
            drawCircle(Color.White.copy(alpha = a), dw * 0.005f, c)
        }
        val p = pos(t)
        drawImage(
            img, IntOffset.Zero, IntSize(img.width, img.height),
            IntOffset(p.x.roundToInt(), p.y.roundToInt()), IntSize(dw.roundToInt(), dh.roundToInt()),
        )
    }
}
