package de.putzalarm.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import de.putzalarm.app.audio.Sfx
import de.putzalarm.app.data.Monsters
import de.putzalarm.app.data.Reward
import de.putzalarm.app.ui.art.Gear
import de.putzalarm.app.ui.art.MonsterImage
import de.putzalarm.app.ui.art.drawSparkle
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.u
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Was beim Putzen neu dazugekommen ist. Das Ergebnis nach dem Putzen verrät es noch nicht:
 * Erst zurück auf dem Startbildschirm wird es Stück für Stück ausgepackt (Konni, 07.12.2026).
 * Lebt nur im Speicher (gehört zum Bildschirm), an den gespeicherten Kinderdaten ändert sich nichts.
 */
data class Reveal(
    /** Schlüpfling aus dem Überraschungsei; [eggStars] > 0, wenn im Ei Sterne waren. */
    val egg: Int? = null,
    val eggStars: Int = 0,
    /** Ob eine Schatzkiste aufging, und was darin war (Ausrüstung oder [chestStars]). */
    val chest: Boolean = false,
    val chestGear: Gear? = null,
    val chestStars: Int = 0,
    /** Neuer Album-Sticker. */
    val sticker: Int? = null,
    /** Neu freigeschaltete Sachen für Super Bürsti. */
    val rewards: List<Reward> = emptyList(),
) {
    val isEmpty get() = egg == null && eggStars == 0 && !chest && sticker == null && rewards.isEmpty()
}

private sealed interface Part {
    data object Egg : Part
    data object Chest : Part
    data class Sticker(val id: Int) : Part
    data class Thing(val reward: Reward) : Part
}

/** Packt alles Neue nacheinander aus: Ei, Schatzkiste, dann je ein Geschenk pro Sticker und Belohnung. */
@Composable
fun RevealShow(reveal: Reveal, say: (String) -> Unit, sfx: Sfx?, onDone: () -> Unit) {
    val parts = remember(reveal) {
        buildList {
            if (reveal.egg != null || reveal.eggStars > 0) add(Part.Egg)
            if (reveal.chest) add(Part.Chest)
            reveal.sticker?.let { add(Part.Sticker(it)) }
            reveal.rewards.forEach { add(Part.Thing(it)) }
        }
    }
    var step by remember { mutableIntStateOf(0) }
    val done by rememberUpdatedState(onDone)
    if (step >= parts.size) {
        LaunchedEffect(Unit) { done() }
        return
    }
    BackHandler { step++ }
    val gifts = parts.filter { it is Part.Sticker || it is Part.Thing }
    key(step) {
        when (val p = parts[step]) {
            Part.Egg -> EggOverlay(reveal.egg, reveal.eggStars, say, sfx) { step++ }
            Part.Chest -> ChestOverlay(reveal.chestGear, reveal.chestStars, say, sfx) { step++ }
            is Part.Sticker -> {
                val m = Monsters[p.id]
                GiftOverlay(
                    gifts.indexOf(p), gifts.size,
                    if (m.rare) "Wow, ein seltenes Monster: ${m.name}! Ab ins Album!" else "Neu im Album: ${m.name}!",
                    say, sfx, { step++ },
                ) { MonsterImage(m, Modifier.fillMaxSize()) }
            }
            is Part.Thing -> GiftOverlay(
                gifts.indexOf(p), gifts.size, "Neu für Super Bürsti: ${p.reward.spoken}!", say, sfx, { step++ },
            ) { RewardImage(p.reward, Modifier.fillMaxHeight()) }
        }
    }
}

/** Ein Geschenk wackelt; antippen reißt den Deckel hoch, und das Neue springt heraus. */
@Composable
private fun GiftOverlay(
    index: Int, count: Int, line: String, say: (String) -> Unit, sfx: Sfx?, onDone: () -> Unit,
    content: @Composable () -> Unit,
) {
    val open = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val t = rememberInfiniteTransition(label = "geschenk")
    val wob by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(280), RepeatMode.Reverse), label = "wackeln")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "strahlen")
    val color = GiftColors[index.coerceAtLeast(0) % GiftColors.size]
    fun doOpen() {
        if (open.value > 0f || open.isRunning) return
        scope.launch {
            sfx?.fanfare()
            open.animateTo(1f, tween(800))
            say(line)
        }
    }
    LaunchedEffect(Unit) {
        say(
            when {
                index == 0 && count > 1 -> "Schau mal, da warten Geschenke auf dich! Tipp drauf!"
                index == 0 -> "Schau mal, ein Geschenk für dich! Tipp drauf!"
                index == count - 1 -> "Und noch ein Geschenk!"
                else -> "Noch ein Geschenk!"
            },
        )
        delay(14000)
        doOpen()
    }
    Box(
        Modifier.fillMaxSize().background(
            // Glanz-Comic: in der Mitte heller, am Rand dunkel, damit das Geschenk leuchtet
            // Undurchsichtig (Konni): sonst sieht man Bürsti dahinter schon mit den neuen Sachen
            androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0xFF5A3596), Color(0xFF2A1450))),
        )
            .clickable(remember { MutableInteractionSource() }, null) { if (open.value >= 1f) onDone() else doOpen() },
        contentAlignment = Alignment.Center,
    ) {
        val k = open.value
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(center.x, size.height * 0.6f)
            val r = size.minDimension * (0.45f + 0.35f * k)
            // Strahlen hinter dem Geschenk: schon vor dem Öffnen leise, danach golden
            rotate(spin, c) {
                for (i in 0 until 14) rotate(i * (360f / 14), c) {
                    val p = Path().apply { moveTo(c.x, c.y); lineTo(c.x - r * 0.1f, c.y - r); lineTo(c.x + r * 0.1f, c.y - r); close() }
                    drawPath(p, M.Yellow.copy(alpha = 0.12f + 0.23f * k))
                }
            }
            // Tipp-Ring, solange es noch zu ist
            if (k == 0f) {
                val q = (spin / 40f) % 1f
                drawCircle(Color.White.copy(alpha = 0.5f * (1f - q)), size.minDimension * (0.2f + 0.12f * q), c, style = Stroke(size.minDimension * 0.01f))
            }
            // Konfetti fliegt beim Öffnen auseinander
            if (k > 0f) for (i in 0 until 18) {
                val a = i / 18f * 6.283f + i * 0.7f
                val d = size.minDimension * (0.1f + 0.4f * k) * (0.7f + (i % 3) * 0.15f)
                val col = listOf(M.Pink, M.Mint, M.Yellow, M.Blue)[i % 4]
                drawCircle(col.copy(alpha = 1f - 0.4f * k), size.minDimension * 0.012f, c + Offset(cos(a) * d, sin(a) * d - k * size.height * 0.05f))
            }
        }
        // Das Geschenk unten; beim Öffnen fliegt der Deckel weg
        Box(Modifier.fillMaxHeight(0.42f).aspectRatio(1f).offset(y = 12.u).rotate(if (k == 0f) wob * 5f else 0f)) {
            Canvas(Modifier.fillMaxSize()) { drawGift(color, k) }
        }
        if (k > 0.3f) {
            val pop = ((k - 0.3f) / 0.7f).coerceIn(0f, 1f)
            Box(Modifier.fillMaxHeight(0.55f).aspectRatio(0.9f).offset(y = (-6).u).scale(0.3f + 0.7f * pop), contentAlignment = Alignment.Center) {
                content()
            }
            Canvas(Modifier.fillMaxSize()) {
                for (i in 0 until 6) {
                    val a = i / 6f * 6.283f + spin / 60f
                    val rr = size.minDimension * (0.3f + 0.05f * pop)
                    drawSparkle(Offset(center.x, size.height * 0.4f) + Offset(cos(a) * rr, sin(a) * rr), size.minDimension * 0.035f * pop, M.Yellow)
                }
            }
        }
    }
}

private val GiftColors = listOf(M.Pink, M.Blue, M.Mint, Color(0xFFFF9F1C), Color(0xFFA463F2))

private fun ink(w: Float) = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)

/**
 * Ein eingepacktes Geschenk mit Schleife im Raster 100 × 100. [open] 0 = zu, 1 = Deckel weggeflogen.
 * Steht auch für alles, was noch nicht gewonnen ist: Man sieht nicht, was drin ist.
 */
fun DrawScope.drawGift(color: Color = M.Pink, open: Float = 0f) {
    val s = size.minDimension / 100f
    val ox = (size.width - 100f * s) / 2
    val oy = (size.height - 100f * s) / 2
    val ribbon = M.Yellow
    val lift = open.coerceIn(0f, 1f)
    val la = (1f - lift * 1.4f).coerceIn(0f, 1f)
    translate(ox, oy) {
        scale(s, s, Offset.Zero) {
            if (open > 0.05f) drawOval(ribbon.copy(alpha = 0.6f * open), Offset(16f, 38f), Size(68f, 16f))
            // Kasten
            drawRoundRect(color, Offset(16f, 46f), Size(68f, 50f), CornerRadius(5f))
            drawRect(ribbon, Offset(45f, 46f), Size(10f, 50f))
            drawRoundRect(M.Ink, Offset(16f, 46f), Size(68f, 50f), CornerRadius(5f), style = ink(3.5f))
            drawLine(M.Ink, Offset(45f, 46f), Offset(45f, 96f), 2f)
            drawLine(M.Ink, Offset(55f, 46f), Offset(55f, 96f), 2f)
        }
    }
    // Deckel mit Schleife: fliegt weit nach oben rechts weg, dreht sich und verblasst dabei,
    // damit er das Neue, das herausspringt, nicht verdeckt
    if (la > 0f) {
        val rb = ribbon.copy(alpha = la)
        val ik = M.Ink.copy(alpha = la)
        // Raster 100 × 100 -> Bildpunkte, samt Wegflug
        fun P(x: Float, y: Float) = Offset(ox + (x + lift * 70f) * s, oy + (y - lift * 110f) * s)
        rotate(lift * 60f, P(50f, 38f)) {
            // Schleife: Pfade in echten Bildpunkten bauen statt im skalierten Raster. Android 8 rechnet Pfade
            // sonst in der kleinen Rastergröße und zieht sie dann groß, dann wird die Schleife unscharf.
            for (side in listOf(-1f, 1f)) {
                fun Q(x: Float, y: Float) = P(50f + side * x, y)
                val loop = Path().apply {
                    Q(0f, 30f).let { moveTo(it.x, it.y) }
                    val c1 = Q(4f, 4f); val c2 = Q(36f, 4f); val e = Q(28f, 25f)
                    cubicTo(c1.x, c1.y, c2.x, c2.y, e.x, e.y)
                    val q = Q(16f, 33f); val e2 = Q(0f, 30f)
                    quadraticBezierTo(q.x, q.y, e2.x, e2.y)
                    close()
                }
                drawPath(loop, rb)
                drawPath(Path().apply {
                    Q(7f, 27f).let { moveTo(it.x, it.y) }
                    val q = Q(16f, 15f); val e = Q(24f, 22f); quadraticBezierTo(q.x, q.y, e.x, e.y)
                }, ik.copy(alpha = 0.45f * la), style = ink(2f * s))
                drawPath(Path().apply {
                    Q(9f, 13f).let { moveTo(it.x, it.y) }
                    val q = Q(18f, 8f); val e = Q(26f, 13f); quadraticBezierTo(q.x, q.y, e.x, e.y)
                }, Color.White.copy(alpha = 0.7f * la), style = ink(2.2f * s))
                drawPath(loop, ik, style = ink(2.6f * s))
            }
            translate(ox + lift * 70f * s, oy - lift * 110f * s) {
                scale(s, s, Offset.Zero) {
                    val lc = color.copy(alpha = la)
                    drawRoundRect(lc, Offset(10f, 30f), Size(80f, 17f), CornerRadius(4f))
                    drawRect(rb, Offset(44f, 30f), Size(12f, 17f))
                    drawRoundRect(ik, Offset(10f, 30f), Size(80f, 17f), CornerRadius(4f), style = ink(3.5f))
                }
            }
            drawCircle(rb, 6f * s, P(50f, 29f))
            drawCircle(ik, 6f * s, P(50f, 29f), style = ink(2.5f * s))
        }
    }
    if (open > 0f) translate(ox, oy) {
        scale(s, s, Offset.Zero) {
            for (i in 0 until 3) drawSparkle(Offset(30f + i * 20f, 40f - open * 10f), 6f * open, Color.White)
        }
    }
}

/** Ein geschlossenes Geschenk als kleines Bild: so sieht alles aus, was noch nicht gewonnen ist. */
@Composable
fun GiftIcon(modifier: Modifier = Modifier, color: Color = M.Pink) {
    Canvas(modifier.aspectRatio(1f)) { drawGift(color) }
}
