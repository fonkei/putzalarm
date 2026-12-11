package de.putzalarm.app.ui.screens

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
            // Glanz-Comic wie im Entwurf: warmes Gelb mit Strahlen
            .background(Brush.radialGradient(0f to Color(0xFFFFF0A8), 0.38f to Color(0xFFFFD84A), 1f to Color(0xFFFFB830), center = Offset(800f, 450f), radius = 1600f))
            // Tippen geht nicht durch
            .clickable(remember { MutableInteractionSource() }, null) {},
    ) {
        de.putzalarm.app.ui.theme.HeroGlow(de.putzalarm.app.data.Backdrop.DOTS, Modifier.align(Alignment.Center).fillMaxHeight().aspectRatio(1f))
        Canvas(Modifier.fillMaxSize()) {
            // Zeichnung in 1600 x 1000, mittig eingepasst
            val k = min(size.width / 1600f, size.height / 1000f)
            withTransform({
                translate((size.width - 1600f * k) / 2f, (size.height - 1000f * k) / 2f)
                scale(k, k, Offset.Zero)
            }) {
                val wig = if (sparkle.value in 0.01f..0.6f) sin(clock.floatValue * 35f) * 2f else 0f
                drawOval(Color(0x33241238), Offset(300f, 620f), Size(1000f, 50f))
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

/** Umriss der ganzen Bürste (Stiel, Kopf, Borsten) als eine Form, in den Koordinaten von [brush]. */
private val Silhouette: Path by lazy {
    val k = 1.4f
    fun rr(x: Float, y: Float, w: Float, h: Float, r: Float) = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(240f + x * k, 352f + y * k, 240f + (x + w) * k, 352f + (y + h) * k, CornerRadius(r * k)))
    }
    var all = rr(40f, 95f, 520f, 56f, 28f)
    // Stiel und Kopf überlappen leicht, die Borsten reichen in den Kopf hinein: so entsteht keine Lücke
    val parts = listOf(rr(540f, 80f, 200f, 86f, 26f)) + (0 until 6).map { i -> rr(570f + i * 28f, 36f, 18f, 50f, 8f) }
    for (p in parts) all = Path().apply { op(all, p, androidx.compose.ui.graphics.PathOperation.Union) }
    all
}

/** Zahnbürste aus dem Entwurf (Raster 800 × 220), in die 1600 × 1000-Zeichnung gesetzt. */
private fun DrawScope.brush(p: Float, t: Float) {
    val k = 1.4f
    fun o(x: Float, y: Float) = Offset(240f + x * k, 352f + y * k)
    fun sz(w: Float, h: Float) = Size(w * k, h * k)
    val ink = Color(0xFF24123A)
    // Noch nicht geladen: die ganze Bürste als EINE durchsichtige Silhouette, ohne Kanten zwischen Stiel,
    // Kopf und Borsten (Konni, 11.12.2026). Die Teile werden zu einer Form vereint und einmal gefüllt.
    drawPath(Silhouette, Color.White.copy(alpha = 0.42f))
    // Bunt, so weit geladen: blauer Griff mit Glanz, mintfarbener Kopf, weiße Borsten
    val x = o(40f, 0f).x + (o(740f, 0f).x - o(40f, 0f).x) * p
    // ganz geladen: nicht mehr beschneiden, sonst fehlt rechts die halbe Kontur des Kopfes
    clipRect(0f, 0f, if (p >= 1f) 1600f else x, 1000f) {
        drawRoundRect(Color(0xFF2F6BFF), o(40f, 95f), sz(520f, 56f), CornerRadius(28f * k))
        drawRoundRect(ink, o(40f, 95f), sz(520f, 56f), CornerRadius(28f * k), style = Stroke(8f * k))
        drawRoundRect(Color.White.copy(alpha = 0.5f), o(80f, 108f), sz(300f, 12f), CornerRadius(6f * k))
        drawRoundRect(Color(0xFF3EE0B0), o(540f, 80f), sz(200f, 86f), CornerRadius(26f * k))
        drawRoundRect(ink, o(540f, 80f), sz(200f, 86f), CornerRadius(26f * k), style = Stroke(8f * k))
        drawRoundRect(Color.White.copy(alpha = 0.45f), o(560f, 92f), sz(150f, 14f), CornerRadius(7f * k))
        for (i in 0 until 6) {
            drawRoundRect(Color.White, o(570f + i * 28f, 36f), sz(18f, 50f), CornerRadius(8f * k))
            drawRoundRect(ink, o(570f + i * 28f, 36f), sz(18f, 50f), CornerRadius(8f * k), style = Stroke(6f * k))
        }
    }
    // Funkeln an der Ladekante
    if (p < 1f) {
        val c = Offset(x, o(0f, 123f).y)
        val pulse = 0.75f + 0.25f * sin(t * 6.5f).let { it * it }
        drawCircle(Color.White.copy(alpha = 0.35f), 34f * k * pulse, c)
        drawCircle(Color.White, 16f * k, c)
        val r = 36f * k * pulse
        val star = Path().apply {
            moveTo(c.x, c.y - r - 60f); lineTo(c.x + r * 0.25f, c.y - 60f - r * 0.25f); lineTo(c.x + r, c.y - 60f); lineTo(c.x + r * 0.25f, c.y - 60f + r * 0.25f)
            lineTo(c.x, c.y - 60f + r); lineTo(c.x - r * 0.25f, c.y - 60f + r * 0.25f); lineTo(c.x - r, c.y - 60f); lineTo(c.x - r * 0.25f, c.y - 60f - r * 0.25f); close()
        }
        drawPath(star, Color.White)
    }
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
        drawPath(star, Color.White.copy(alpha = a))
    }
}
