package de.putzalarm.app.werbung

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap

/** Gezeichnete Platzhalter-Figur statt Kamerabild: ein Kind im Badezimmer, Mund bei (0.5, 0.56). */
@Composable
fun Platzhalter() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height; val u = h / 100f
        // Badezimmer, leicht unscharf wirkend: Fliesen, Spiegelrand, Handtuch
        drawRect(Brush.verticalGradient(listOf(Color(0xFFCFE3EA), Color(0xFFB9D3DC))))
        val tile = 9 * u
        var y = 0f
        while (y < h) { drawLine(Color(0x22FFFFFF), Offset(0f, y), Offset(w, y), u * 0.4f); y += tile }
        var x = 0f
        while (x < w) { drawLine(Color(0x22FFFFFF), Offset(x, 0f), Offset(x, h), u * 0.4f); x += tile }
        drawRoundRect(Color(0x33FFFFFF), Offset(w * 0.06f, h * 0.12f), Size(w * 0.16f, h * 0.5f), CornerRadius(3 * u))
        drawRoundRect(Color(0xFFF4B8C8), Offset(w * 0.8f, h * 0.2f), Size(w * 0.1f, h * 0.45f), CornerRadius(2 * u))
        drawRoundRect(Color(0xFFE79AB0), Offset(w * 0.8f, h * 0.2f), Size(w * 0.1f, h * 0.06f), CornerRadius(2 * u))
        val cx = w * 0.5f; val my = h * 0.56f
        // Körper (T-Shirt)
        drawRoundRect(Color(0xFFFF9C5B), Offset(cx - 30 * u, h * 0.78f), Size(60 * u, 40 * u), CornerRadius(18 * u))
        drawRoundRect(Color(0xFFF08A47), Offset(cx - 9 * u, h * 0.77f), Size(18 * u, 5 * u), CornerRadius(3 * u))
        // Hals, Ohren, Kopf
        drawRect(Color(0xFFEFC09A), Offset(cx - 7 * u, h * 0.68f), Size(14 * u, 12 * u))
        drawOval(Color(0xFFEFC09A), Offset(cx - 25 * u, h * 0.42f), Size(6 * u, 10 * u))
        drawOval(Color(0xFFEFC09A), Offset(cx + 19 * u, h * 0.42f), Size(6 * u, 10 * u))
        drawOval(Color(0xFFF6CDA8), Offset(cx - 22 * u, h * 0.2f), Size(44 * u, 52 * u))
        // Haare
        val hair = Path().apply {
            moveTo(cx - 23 * u, h * 0.42f)
            cubicTo(cx - 26 * u, h * 0.12f, cx + 26 * u, h * 0.12f, cx + 23 * u, h * 0.42f)
            cubicTo(cx + 18 * u, h * 0.3f, cx + 4 * u, h * 0.27f, cx - 6 * u, h * 0.3f)
            cubicTo(cx - 12 * u, h * 0.32f, cx - 18 * u, h * 0.33f, cx - 23 * u, h * 0.42f)
            close()
        }
        drawPath(hair, Color(0xFF7A4B2A))
        // Augen (zugekniffen vor Eifer), Wangen
        val eye = Stroke(1.4f * u, cap = StrokeCap.Round)
        drawArc(Color(0xFF3A2A20), 200f, 140f, false, Offset(cx - 13 * u, h * 0.44f), Size(8 * u, 5 * u), style = eye)
        drawArc(Color(0xFF3A2A20), 200f, 140f, false, Offset(cx + 5 * u, h * 0.44f), Size(8 * u, 5 * u), style = eye)
        drawCircle(Color(0x55FF7A8A), 3.5f * u, Offset(cx - 14 * u, h * 0.53f))
        drawCircle(Color(0x55FF7A8A), 3.5f * u, Offset(cx + 14 * u, h * 0.53f))
        // offener Mund mit Zahnbürste
        drawOval(Color(0xFF8A2A3A), Offset(cx - 7 * u, my - 3.5f * u), Size(14 * u, 8 * u))
        drawRect(Color.White, Offset(cx - 5 * u, my - 3.2f * u), Size(10 * u, 2 * u))
        rotate(-12f, Offset(cx, my)) {
            drawRoundRect(Color(0xFF3EC6A8), Offset(cx - 2 * u, my - 1.3f * u), Size(34 * u, 2.6f * u), CornerRadius(1.3f * u))
            drawRoundRect(Color(0xFF2FA88E), Offset(cx + 20 * u, my - 2f * u), Size(14 * u, 4f * u), CornerRadius(2f * u))
        }
        // Hand am Griff der Zahnbürste
        drawRoundRect(Color(0xFFF6CDA8), Offset(cx + 22 * u, my - 11 * u), Size(10 * u, 9 * u), CornerRadius(4 * u))
        drawRoundRect(Color(0xFFFF9C5B), Offset(cx + 22.5f * u, my - 3 * u), Size(9 * u, 30 * u), CornerRadius(4 * u))
        // Augenbrauen und Nase
        drawLine(Color(0xFF6A3F22), Offset(cx - 13 * u, h * 0.405f), Offset(cx - 6 * u, h * 0.4f), 1.3f * u, StrokeCap.Round)
        drawLine(Color(0xFF6A3F22), Offset(cx + 6 * u, h * 0.4f), Offset(cx + 13 * u, h * 0.405f), 1.3f * u, StrokeCap.Round)
        drawArc(Color(0xFFDDA27E), 20f, 140f, false, Offset(cx - 2.5f * u, h * 0.49f), Size(5 * u, 3 * u), style = Stroke(1.1f * u, cap = StrokeCap.Round))
    }
}
