package de.putzalarm.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import de.putzalarm.app.ui.art.Buersti3D
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ladebildschirm beim App-Start (ohne Text): eine Zahnbürste ist erst grau und halb durchsichtig und wird von links nach
 * rechts bunt, so weit Bürstis 3D-Szene im Hintergrund schon geladen ist. Ganz bunt: kurzes Glitzern, dann [onDone].
 */
@Composable
fun LoadingScreen(start: () -> Unit = {}, onDone: () -> Unit) {
    val shown = remember { mutableFloatStateOf(0f) }
    val clock = remember { mutableFloatStateOf(0f) }
    val sparkle = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        // erst die Zahnbürste zeigen, dann das schwere Laden anstoßen (die WebView anzulegen hält alles kurz an)
        withFrameNanos { }
        withFrameNanos { }
        kotlinx.coroutines.delay(150)
        start()
        val t0 = withFrameNanos { it }
        var last = t0
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1e9f
            last = now
            val t = (now - t0) / 1e9f
            clock.floatValue = t
            val scene = Buersti3D.loading
            val done = scene?.ready == true || !Buersti3D.enabled || Buersti3D.loadFailed || t > MaxWaitS
            // echter Stand: Aufbau der Szene bis 8 %, Shader bis 95 %, die ersten Bilder bis 100 %
            val target = if (done) 1f else 0.08f * min(1f, t / 3f) + 0.87f * (scene?.progress ?: 0f)
            // gleichmäßig nachziehen; hängt die Meldung (ein Shader dauert lange), trotzdem ganz langsam weiter
            val goal = if (done) 1f else max(target, min(target + 0.08f, shown.floatValue + dt * 0.004f))
            val speed = if (done) 1.5f else 0.25f
            shown.floatValue = min(goal, shown.floatValue + dt * speed).coerceAtLeast(shown.floatValue)
            if (done && shown.floatValue >= 1f) break
        }
        sparkle.animateTo(1f, tween(900))
        fade.animateTo(0f, tween(450))
        onDone()
    }
    Box(
        Modifier.fillMaxSize().alpha(fade.value)
            .background(Brush.verticalGradient(listOf(Color(0xFF14245A), Color(0xFF2B4AA0))))
            // Tippen geht nicht durch
            .clickable(remember { MutableInteractionSource() }, null) {},
    ) {
        val stars = remember { List(60) { Triple(Random.nextFloat(), Random.nextFloat() * 0.6f, 1f + Random.nextFloat() * 3f) } }
        Canvas(Modifier.fillMaxSize()) {
            stars.forEach { (x, y, r) -> drawCircle(Color.White.copy(alpha = 0.5f), r * density / 2f, Offset(x * size.width, y * size.height)) }
            // Zeichnung in 1600 x 1000, mittig eingepasst
            val k = min(size.width / 1600f, size.height / 1000f)
            withTransform({
                translate((size.width - 1600f * k) / 2f, (size.height - 1000f * k) / 2f)
                scale(k, k, Offset.Zero)
            }) {
                val wig = if (sparkle.value in 0.01f..0.6f) sin(clock.floatValue * 35f) * 2f else 0f
                drawOval(Color(0x660A1433), Offset(260f, 610f), Size(1120f, 60f))
                withTransform({ rotate(wig, Offset(820f, 500f)) }) { brush(shown.floatValue, clock.floatValue) }
                if (sparkle.value > 0f) sparkles(sparkle.value)
            }
        }
    }
}

/** So lange wartet der Ladebildschirm höchstens, dann geht es auch ohne fertigen 3D-Bürsti weiter. */
private const val MaxWaitS = 35f

private val Ink = Color(0xFF13213F)

private val Handle = Path().apply {
    moveTo(260f, 520f); quadraticTo(250f, 470f, 300f, 462f); lineTo(1000f, 448f); quadraticTo(1060f, 446f, 1080f, 470f)
    lineTo(1180f, 486f); quadraticTo(1200f, 490f, 1200f, 510f); quadraticTo(1200f, 530f, 1180f, 534f); lineTo(1080f, 550f)
    quadraticTo(1060f, 574f, 1000f, 572f); lineTo(300f, 558f); quadraticTo(250f, 550f, 260f, 520f); close()
}
private val Bristles = listOf(1196f to 380f, 1230f to 370f, 1264f to 364f, 1298f to 370f, 1332f to 380f)

private fun DrawScope.brushShape(fill: Brush, head: Brush, bristle: Brush, stroke: Color, sw: Float) {
    drawPath(Handle, fill)
    drawPath(Handle, stroke, style = Stroke(sw, join = StrokeJoin.Round))
    drawRoundRect(head, Offset(1180f, 478f), Size(200f, 64f), CornerRadius(30f))
    drawRoundRect(stroke, Offset(1180f, 478f), Size(200f, 64f), CornerRadius(30f), style = Stroke(sw))
    Bristles.forEach { (x, y) ->
        val h = 484f - y
        drawRoundRect(bristle, Offset(x, y), Size(26f, h), CornerRadius(10f))
        drawRoundRect(stroke, Offset(x, y), Size(26f, h), CornerRadius(10f), style = Stroke(sw * 0.8f))
    }
}

private fun DrawScope.brush(p: Float, t: Float) {
    // grau und halb durchsichtig
    val grey = Brush.linearGradient(listOf(Color(0x59C4CCD8), Color(0x59C4CCD8)))
    brushShape(grey, grey, grey, Color(0x59E6EBF3), 8f)
    // bunt, so weit geladen
    val x = 250f + (1390f - 250f) * p
    clipRect(0f, 0f, x, 1000f) {
        val rainbow = Brush.horizontalGradient(
            listOf(Color(0xFFFF5C8A), Color(0xFFFFB13D), Color(0xFF4FE0C0), Color(0xFF3D8BFF)), startX = 260f, endX = 1200f,
        )
        brushShape(
            rainbow,
            Brush.linearGradient(listOf(Color(0xFFF4F7FB), Color(0xFFF4F7FB))),
            Brush.verticalGradient(listOf(Color.White, Color(0xFF7FD3FF)), startY = 364f, endY = 484f),
            Ink, 10f,
        )
        drawOval(Color(0x59FFFFFF), Offset(370f, 488f), Size(300f, 44f))
        drawLine(Color(0x8CFFFFFF), Offset(320f, 478f), Offset(980f, 466f), 10f, StrokeCap.Round)
    }
    // Leuchtkante am Ladestand
    if (p < 1f) drawRoundRect(Color.White.copy(alpha = 0.4f + 0.4f * sin(t * 6.5f).let { it * it }), Offset(x - 5f, 350f), Size(10f, 230f), CornerRadius(5f))
}

private fun DrawScope.sparkles(s: Float) {
    val a = (if (s < 0.4f) s / 0.4f else 1f - (s - 0.4f) / 0.6f).coerceIn(0f, 1f)
    val r = 22f * (0.2f + 1.4f * s)
    for (i in 0 until 12) {
        val ang = i / 12f * 2f * PI.toFloat()
        val cx = 820f + cos(ang) * 620f
        val cy = 480f + sin(ang) * 230f
        val star = Path().apply {
            moveTo(cx, cy - r); lineTo(cx + r * 0.3f, cy - r * 0.3f); lineTo(cx + r, cy); lineTo(cx + r * 0.3f, cy + r * 0.3f)
            lineTo(cx, cy + r); lineTo(cx - r * 0.3f, cy + r * 0.3f); lineTo(cx - r, cy); lineTo(cx - r * 0.3f, cy - r * 0.3f); close()
        }
        drawPath(star, Color(0xFFFFE680).copy(alpha = a))
    }
}
