package de.putzalarm.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import de.putzalarm.app.audio.Sfx
import de.putzalarm.app.audio.Voice
import de.putzalarm.app.ui.art.GermKind
import de.putzalarm.app.ui.art.HeroPose
import de.putzalarm.app.ui.art.Mascot
import de.putzalarm.app.ui.art.Sprites
import de.putzalarm.app.ui.art.drawGerm
import de.putzalarm.app.ui.art.drawStar
import de.putzalarm.app.ui.theme.M
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Mundspülen (Elternbereich, an/aus): Vor dem Putzen spült das Kind den Mund mit Wasser aus. Man sieht einen großen
 * offenen Mund, an dessen Zähnen Monster kleben; nach dem Tipp auf den Becher blubbert Wasser im Mund, die Monster
 * werden nass und wackelig und es gibt einen Extra-Stern. Nach dem Putzen wird nur ausgespuckt (nicht nachspülen,
 * damit das Fluorid wirkt): Der Zahnpasta-Schaum fliegt mit den letzten Monstern ins Becken und in den Abfluss.
 * Kein Text, nur Bilder und Bürstis Stimme.
 */

private val Water = Color(0xFF5AC8FA)
private val WaterDark = Color(0xFF1F6FAE)
private val Lip = Color(0xFFFF6F91)
private val MouthDark = Color(0xFF6A1836)
private val Tongue = Color(0xFFFF8FA8)
private val Slime = Color(0xFF7BE36B)
private val FoamEdge = Color(0xFFBFE3FF)

/** Monster für den Mund: Art und Farbe aus der Sprite-Palette. */
private val MouthGerms = listOf(
    GermKind.BLOB to Color(0xFFFF5D8F), GermKind.SPIKE to Color(0xFF7BDC5A),
    GermKind.BEAN to Color(0xFFFFB627), GermKind.BLOB to Color(0xFF5AC8FA),
)

/**
 * Ein runder Comic-Zahn im Mund-Raster (500 × 400): Mitte der Wurzel am Zahnfleisch ([x], [y]), Breite, Länge,
 * Drehung (zeigt zur Mundmitte) und die Stelle, an der ein Monster kleben kann.
 */
private class Tooth(val x: Float, val y: Float, val w: Float, val h: Float, val rot: Float, val ax: Float, val ay: Float)

/** Je Reihe 10 Zähne (5 pro Seite) entlang der inneren Mundkante, rund und knuffig wie im Comic (Konni). */
private val Teeth: List<Tooth> = buildList {
    val rx = 195f
    val ry = 138f
    for (upper in listOf(true, false)) {
        val pts = (0 until 10).map { i ->
            val deg = if (upper) -157f + i * (134f / 9f) else 157f - i * (134f / 9f)
            val a = Math.toRadians(deg.toDouble())
            Offset(250f + rx * cos(a).toFloat(), 200f + ry * sin(a).toFloat()) to a
        }
        pts.forEachIndexed { i, (pt, a) ->
            val prev = pts.getOrNull(i - 1)?.first ?: pts[i + 1].first
            val next = pts.getOrNull(i + 1)?.first ?: pts[i - 1].first
            val gap = ((prev - pt).getDistance() + (next - pt).getDistance()) / 2f
            // Normale der Ellipse zeigt nach außen; der Zahn wächst nach innen
            val nx = cos(a).toFloat() / rx
            val ny = sin(a).toFloat() / ry
            val nl = sqrt(nx * nx + ny * ny)
            val ix = -nx / nl
            val iy = -ny / nl
            val h = if (upper) 58f else 50f
            val rot = (Math.toDegrees(kotlin.math.atan2(iy.toDouble(), ix.toDouble())) - 90.0).toFloat()
            add(Tooth(pt.x - ix * 10f, pt.y - iy * 10f, gap * 0.94f, h, rot, pt.x + ix * h * 0.5f, pt.y + iy * h * 0.5f))
        }
    }
}

/** Zeichnet einen Comic-Zahn: weiß, dicke Kontur, runde Spitze und ein kleiner Glanzpunkt. */
private fun DrawScope.drawComicTooth(g: Layout, t: Tooth) {
    val s = g.s
    val o = g.p(t.x, t.y)
    withTransform({ rotate(t.rot, o) }) {
        val w = t.w * s
        val h = t.h * s
        val tl = Offset(o.x - w / 2f, o.y)
        val r = CornerRadius(w * 0.46f)
        drawRoundRect(Color.White, tl, Size(w, h), r)
        // leichter Schatten an der Spitze für Tiefe
        drawRoundRect(Color(0xFFDCE9FF), Offset(tl.x + w * 0.12f, o.y + h * 0.62f), Size(w * 0.76f, h * 0.3f), CornerRadius(w * 0.3f))
        drawRoundRect(M.Ink, tl, Size(w, h), r, style = Stroke(5f * s))
        drawCircle(Color(0xFFBFD8FF), w * 0.09f, Offset(tl.x + w * 0.3f, o.y + h * 0.42f))
    }
}

/** Fester Zufall, damit Blasen und Schaum bei jedem Bild an derselben Stelle bleiben. */
private fun rnd(i: Int, salt: Int = 0): Float {
    val v = sin(i * 12.9898f + salt * 78.233f) * 43758.547f
    return v - floor(v)
}

private fun ease(k: Float) = 1f - (1f - k.coerceIn(0f, 1f)).let { it * it }

/** Punkt auf einem Wurfbogen von [a] nach [b] (k = 0 bis 1), [peak] = wie hoch der Bogen steigt. */
private fun arc(a: Offset, b: Offset, k: Float, peak: Float): Offset {
    val q = k.coerceIn(0f, 1f)
    return Offset(a.x + (b.x - a.x) * q, a.y + (b.y - a.y) * q - peak * 4f * q * (1f - q))
}

/** Wo Mund, Becher und Waschbecken auf dem Bildschirm liegen. */
private class Layout(val w: Float, val h: Float) {
    val s = min(w * 0.42f / 500f, h * 0.54f / 400f)
    val c = Offset(w * 0.49f, h * 0.06f + 200f * s)
    fun p(x: Float, y: Float) = Offset(c.x + (x - 250f) * s, c.y + (y - 200f) * s)
    val mouth = p(250f, 215f)
    val cupS = min(w * 0.14f, h * 0.22f)
    val cupTL = Offset(w * 0.75f, h * 0.08f)
    fun cup(x: Float, y: Float) = Offset(cupTL.x + x * cupS / 100f, cupTL.y + y * cupS / 100f)
    val ss = min(w * 0.26f / 160f, h * 0.3f / 100f)
    val sinkTL = Offset(w * 0.72f, h * 0.5f)
    fun sink(x: Float, y: Float) = Offset(sinkTL.x + x * ss, sinkTL.y + y * ss)
    val sinkMid = sink(80f, 56f)
    val drain = sink(80f, 70f)
    val germ = 105f * s
    fun cupHit(o: Offset) = (o - cup(50f, 50f)).getDistance() < cupS * 0.9f
    fun sinkHit(o: Offset) = Rect(sink(0f, 0f), sink(160f, 100f)).inflate(ss * 20f).contains(o)

    // Formen werden einmal gebaut und dann in jedem Bild wiederverwendet (spart Arbeit auf dem Tablet)
    val mouthInner: Path = Path().apply { addOval(Rect(p(55f, 62f), Size(390f * s, 276f * s))) }
    /** Wasser im Mund mit Wellen, Oberkante bei y = 0 im Mund-Raster; beim Zeichnen verschoben. */
    val wave: Path = Path().apply {
        var x = -300f
        moveTo(p(x, 0f).x, p(x, 0f).y)
        repeat(11) {
            val c1 = p(x + 25f, -22f); val e1 = p(x + 50f, 0f)
            val c2 = p(x + 75f, 22f); val e2 = p(x + 100f, 0f)
            quadraticTo(c1.x, c1.y, e1.x, e1.y)
            quadraticTo(c2.x, c2.y, e2.x, e2.y)
            x += 100f
        }
        val br = p(x, 420f); val bl = p(-300f, 420f)
        lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
    }
    val cupGlass: Path = Path().apply {
        moveTo(cup(22f, 10f).x, cup(22f, 10f).y); lineTo(cup(78f, 10f).x, cup(78f, 10f).y)
        lineTo(cup(70f, 92f).x, cup(70f, 92f).y); lineTo(cup(30f, 92f).x, cup(30f, 92f).y); close()
    }
    val cupWater: Path = Path().apply {
        moveTo(cup(26f, 40f).x, cup(26f, 40f).y)
        quadraticTo(cup(38f, 33f).x, cup(38f, 33f).y, cup(50f, 40f).x, cup(50f, 40f).y)
        quadraticTo(cup(62f, 47f).x, cup(62f, 47f).y, cup(74f, 40f).x, cup(74f, 40f).y)
        lineTo(cup(69f, 89f).x, cup(69f, 89f).y); lineTo(cup(31f, 89f).x, cup(31f, 89f).y); close()
    }
    val sinkBasin: Path = Path().apply {
        moveTo(sink(8f, 34f).x, sink(8f, 34f).y); lineTo(sink(152f, 34f).x, sink(152f, 34f).y)
        quadraticTo(sink(146f, 92f).x, sink(146f, 92f).y, sink(80f, 92f).x, sink(80f, 92f).y)
        quadraticTo(sink(14f, 92f).x, sink(14f, 92f).y, sink(8f, 34f).x, sink(8f, 34f).y); close()
    }
    val sinkInner: Path = Path().apply {
        moveTo(sink(20f, 40f).x, sink(20f, 40f).y); lineTo(sink(140f, 40f).x, sink(140f, 40f).y)
        quadraticTo(sink(132f, 80f).x, sink(132f, 80f).y, sink(80f, 82f).x, sink(80f, 82f).y)
        quadraticTo(sink(28f, 84f).x, sink(28f, 84f).y, sink(20f, 40f).x, sink(20f, 40f).y); close()
    }
}

/** Hält das Layout, solange sich die Bildschirmgröße nicht ändert. */
private class LayoutCache {
    private var last: Layout? = null
    fun of(w: Float, h: Float): Layout = last?.takeIf { it.w == w && it.h == h } ?: Layout(w, h).also { last = it }
}

/** Lädt die Monsterbilder für den Mund im Hintergrund, damit beim ersten Wackeln nichts hakt. */
private suspend fun warmGerms() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
    for ((kind, color) in MouthGerms) for (f in 0..1) Sprites.germ(kind, color, f)
}

private suspend fun waitQuiet(voice: Voice) {
    var waited = 0
    while (voice.speaking && waited < 10000) { delay(100); waited += 100 }
}

/** Uhr in Sekunden seit dem Öffnen, für alle Bewegungen. */
@Composable
private fun rememberClock(): () -> Float {
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var start = 0L
        while (true) withFrameNanos { n -> if (start == 0L) start = n; clock.floatValue = (n - start) / 1e9f }
    }
    return { clock.floatValue }
}

/** Vor dem Putzen: Mund ausspülen. [onDone] startet das Putzen, [onQuit] geht zurück. */
@Composable
fun RinseScreen(voice: Voice, sfx: Sfx, onDone: () -> Unit, onQuit: () -> Unit) {
    val done by rememberUpdatedState(onDone)
    val clock = rememberClock()
    var tapAt by remember { mutableStateOf<Float?>(null) }
    var starAt by remember { mutableStateOf<Float?>(null) }
    val layouts = remember { LayoutCache() }
    LaunchedEffect(Unit) { warmGerms() }
    BackHandler { voice.stop(); onQuit() }
    LaunchedEffect(Unit) {
        delay(400)
        voice.say("Oh nein, die Monster kleben an deinen Zähnen! Erst spülen wir den Mund aus. Wasser in den Mund, blubbern und ins Waschbecken spucken. Dann tipp auf den Becher!")
    }
    LaunchedEffect(tapAt) {
        if (tapAt == null) return@LaunchedEffect
        sfx.plopp()
        delay(1500)
        voice.say("Blubb, blubb, blubb! Die Monster werden ganz nass und wackeln an den Zähnen!")
        repeat(7) { sfx.plopp(); delay(420) }
        delay(160)
        sfx.plopp()
        delay(900)
        waitQuiet(voice)
        sfx.combo()
        starAt = clock()
        voice.say("Super ausgespült! Jetzt sind sie nass und wackelig. Die schnappen wir uns beim Putzen!")
        delay(300)
        waitQuiet(voice)
        delay(500)
        done()
    }
    DottedBackground(M.Cream) {
        // Fertige Bilder statt 3D-Szene: der Mund mit Wasser und Monstern braucht die ganze Kraft des Tablets
        Mascot(Modifier.align(Alignment.BottomStart).fillMaxHeight(0.58f), pose = HeroPose.FLEX, live3D = false)
        Canvas(
            // Eigene Ebene: pro Bild wird nur der Mund neu gemalt, nicht der Punkte-Hintergrund darunter
            Modifier.fillMaxSize().graphicsLayer().pointerInput(Unit) {
                detectTapGestures { pos ->
                    if (tapAt == null && Layout(size.width.toFloat(), size.height.toFloat()).cupHit(pos)) tapAt = clock()
                }
            },
        ) {
            val now = clock()
            val g = layouts.of(size.width, size.height)
            val t = tapAt?.let { now - it } ?: -1f
            // Wasserstand im Mund, Schwappen und Backen-Aufblasen
            val level = when {
                t < 0.5f -> 0f
                t < 1.6f -> ease((t - 0.5f) / 1.1f)
                t < 4.6f -> 1f
                else -> 1f - ((t - 4.6f) / 0.7f).coerceIn(0f, 1f).let { it * it }
            }
            val sloshing = t in 1.5f..4.6f
            val ph = (t - 1.5f) / 0.38f * PI.toFloat()
            val sx = if (sloshing) 26f * sin(ph) else 0f
            val rot = if (sloshing) 4f * sin(ph) else 0f
            val puff = if (sloshing) 0.03f * (1f + sin(ph)) else 0f
            val wet = t > 1.1f
            val spots = listOf(2, 7, 12, 16)
            drawMouth(g, 1f + puff, 1f + puff / 2f, spots, level, sx, rot, (now * 200f) % 100f, emptyList(), 0f, 1f) {
                // Luftblasen beim Blubbern
                if (sloshing) for (k in 0 until 14) {
                    val q = ((t - 1.5f) * 0.9f + k / 14f) % 1f
                    val c = g.p(150f + rnd(k) * 200f, 250f - q * 100f)
                    drawBubble(c, (6f + rnd(k, 2) * 10f) * g.s, 1f - q)
                }
            }
            // Monster an den Zähnen: erst frech, beim Blubbern wild, danach nass und wackelig
            val (amp, period) = when {
                t < 1.5f -> 5f to 0.8f
                t < 4.6f -> 22f to 0.15f
                else -> 12f to 0.45f
            }
            spots.forEachIndexed { i, ti ->
                val tooth = Teeth[ti]
                val pos = g.p(tooth.ax, tooth.ay)
                val a = sin(now * 2f * PI.toFloat() / (period + i * 0.03f) + i)
                drawGerm(pos, g.germ, MouthGerms[i].second, MouthGerms[i].first, rotation = amp * a, wiggle = a)
                if (wet) {
                    // Tropfen auf dem Monster und welche, die herunterfallen
                    drawDrop(pos + Offset(-g.germ * 0.22f, -g.germ * 0.1f), g.germ * 0.07f, 0.9f)
                    drawDrop(pos + Offset(g.germ * 0.25f, g.germ * 0.05f), g.germ * 0.06f, 0.9f)
                    for (j in 0 until 3) {
                        val q = (now * 1.2f + j / 3f + i * 0.27f) % 1f
                        drawDrop(pos + Offset((rnd(i * 3 + j) - 0.5f) * g.germ * 0.6f, g.germ * 0.35f + q * size.height * 0.06f), g.germ * 0.06f, 1f - q)
                    }
                }
            }
            // Becher: kippt zum Mund, das Wasser fliegt hinein
            val tilt = when {
                t < 0f -> 0f
                t < 0.4f -> -55f * t / 0.4f
                t < 0.9f -> -55f
                t < 1.3f -> -55f * (1f - (t - 0.9f) / 0.4f)
                else -> 0f
            }
            val cupWater = if (t < 0f) 1f else 1f - ((t - 0.3f) / 0.9f).coerceIn(0f, 1f)
            if (tapAt == null) drawRing(g.cup(50f, 50f), g.cupS * 0.62f, now)
            rotate(tilt, g.cup(50f, 90f)) { drawCup(g, cupWater) }
            for (i in 0 until 22) {
                val k = (t - 0.25f - i * 0.035f) / 0.65f
                if (k in 0f..1f) drawDrop(arc(g.cup(20f, 20f), g.mouth + Offset((rnd(i) - 0.5f) * g.s * 120f, rnd(i, 1) * g.s * 40f), k, size.height * 0.12f), g.s * 9f, 1f)
            }
            drawSink(g)
            // Ausspucken ins Becken
            for (i in 0 until 30) {
                val k = (t - 4.6f - i * 0.022f) / 0.7f
                if (k in 0f..1f) drawDrop(arc(g.mouth + Offset((rnd(i, 3) - 0.5f) * g.s * 60f, 0f), g.sinkMid + Offset((rnd(i, 4) - 0.5f) * g.ss * 60f, (rnd(i, 5) - 0.5f) * g.ss * 15f), k, size.height * 0.16f), g.s * 9f, 1f)
            }
            // Bonus: Tropfen-Stern
            starAt?.let { sa ->
                val k = ((now - sa) / 0.8f).coerceIn(0f, 1f)
                val sc = k * (1f + 0.4f * sin(k * PI.toFloat()))
                drawDropStar(Offset(size.width * 0.93f, size.height * 0.11f), size.width * 0.075f * sc)
            }
        }
    }
}

/** Nach dem Putzen: Zahnpasta-Schaum mit den letzten Monstern ausspucken. [onDone] zeigt das Ergebnis. */
@Composable
fun SpitScreen(voice: Voice, sfx: Sfx, onDone: () -> Unit) {
    val done by rememberUpdatedState(onDone)
    val layouts = remember { LayoutCache() }
    LaunchedEffect(Unit) { warmGerms() }
    val clock = rememberClock()
    var tapAt by remember { mutableStateOf<Float?>(null) }
    BackHandler { voice.stop(); done() }
    LaunchedEffect(Unit) {
        delay(300)
        waitQuiet(voice)
        voice.say("Jetzt noch ausspucken! Die letzten Monster stecken im Zahnpasta-Schaum. Spuck kräftig ins Waschbecken und tipp dann aufs Becken!")
    }
    LaunchedEffect(tapAt) {
        if (tapAt == null) return@LaunchedEffect
        delay(600)
        sfx.plopp(); sfx.plopp()
        delay(850)
        sfx.plopp()
        delay(1450)
        sfx.fanfare()
        voice.say("Und weg sind die letzten Monster! Blitzsaubere Zähne! Nicht mit Wasser nachspülen, dann schützt die Zahnpasta deine Zähne noch länger.")
        delay(300)
        waitQuiet(voice)
        delay(600)
        done()
    }
    // Schaumflocken auf den Zähnen und in der Mitte (Mund-Raster)
    val foam = remember {
        buildList {
            Teeth.forEachIndexed { ti, tooth ->
                for (j in 0 until 4) add(Triple(tooth.ax + (rnd(ti * 4 + j, 7) - 0.5f) * 40f, tooth.ay + (rnd(ti * 4 + j, 8) - 0.5f) * 34f, 10f + rnd(ti * 4 + j, 9) * 12f))
            }
            for (j in 0 until 10) add(Triple(160f + rnd(j, 10) * 180f, 190f + rnd(j, 11) * 50f, 8f + rnd(j, 12) * 10f))
        }
    }
    DottedBackground(M.Cream) {
        Mascot(Modifier.align(Alignment.BottomStart).fillMaxHeight(0.58f), pose = HeroPose.JUBEL, live3D = false)
        Canvas(
            // Eigene Ebene: pro Bild wird nur der Mund neu gemalt, nicht der Punkte-Hintergrund darunter
            Modifier.fillMaxSize().graphicsLayer().pointerInput(Unit) {
                detectTapGestures { pos ->
                    if (tapAt == null && Layout(size.width.toFloat(), size.height.toFloat()).sinkHit(pos)) tapAt = clock()
                }
            },
        ) {
            val now = clock()
            val g = layouts.of(size.width, size.height)
            val t = tapAt?.let { now - it } ?: -1f
            val puffK = if (t in 0f..0.9f) sin(t / 0.9f * PI.toFloat()) else 0f
            val gather = if (t < 0f) 0f else ease(t / 0.5f) * 0.8f
            val foamAlpha = if (t < 0.6f) 1f else 1f - ((t - 0.6f) / 0.15f).coerceIn(0f, 1f)
            drawMouth(g, 1f + 0.08f * puffK, 1f + 0.05f * puffK, emptyList(), 0f, 0f, 0f, 0f, foam, gather, foamAlpha) {}
            drawSink(g)
            if (tapAt == null) drawRing(g.sink(80f, 55f), g.ss * 85f, now)
            // Schaumklumpen fliegt ins Becken und wirbelt in den Abfluss
            if (t in 0.6f..1.35f) drawGlob(arc(g.mouth, g.sinkMid, (t - 0.6f) / 0.75f, size.height * 0.16f), g.s * 70f, (t - 0.6f) * 30f, 1f)
            if (t in 1.35f..2.95f) {
                val k = ((t - 1.65f) / 1.3f).coerceIn(0f, 1f)
                drawGlob(g.sinkMid + (g.drain - g.sinkMid) * k, g.s * 70f * (1f - k * 0.9f), 540f * k, 1f - k)
            }
            if (t > 1.45f) for (i in 0 until 16) {
                val k = ((t - 2.15f - i * 0.04f) / 0.9f).coerceIn(0f, 1f)
                if (k < 1f) {
                    val c = g.sink(50f + rnd(i, 13) * 60f, 52f + rnd(i, 14) * 24f)
                    val r = (4f + rnd(i, 15) * 7f) * g.ss * (1f - k)
                    drawCircle(Color.White, r, c)
                    drawCircle(FoamEdge, r, c, style = Stroke(g.ss * 2f))
                }
            }
            // Die letzten drei Monster: im Schaum, dann mit hinaus und in den Abfluss
            listOf(2, 7, 9).forEachIndexed { i, ti ->
                val tooth = Teeth[ti]
                val home = g.p(tooth.ax, tooth.ay)
                val off = Offset((i - 1) * size.width * 0.03f, (i % 2) * size.height * 0.02f)
                val a = sin(now * 2f * PI.toFloat() / (if (t < 0f) 0.5f + i * 0.08f else 0.18f) + i)
                when {
                    t < 0.6f -> {
                        val pos = home + (g.mouth - home) * gather
                        drawGerm(pos, g.germ * (1f - gather * 0.25f), MouthGerms[i].second, MouthGerms[i].first, rotation = 10f * a, wiggle = a)
                    }
                    t < 1.45f -> {
                        val k = ((t - 0.6f - i * 0.04f) / 0.75f).coerceIn(0f, 1f)
                        drawGerm(arc(g.mouth + off, g.sinkMid + Offset(off.x, -g.ss * 6f), k, size.height * 0.16f), g.germ * 0.8f, MouthGerms[i].second, MouthGerms[i].first, rotation = 360f * k + 25f * a, wiggle = a)
                    }
                    else -> {
                        val k = ((t - 1.65f - i * 0.12f) / 1.4f).coerceIn(0f, 1f)
                        if (k < 1f) {
                            val start = g.sinkMid + Offset(off.x, -g.ss * 6f)
                            val ang = k * 6f + i * 2f
                            val swirl = Offset(cos(ang), sin(ang) * 0.4f) * (g.ss * 25f * (1f - k))
                            drawGerm(start + (g.drain - start) * (k * k) + swirl, g.germ * 0.8f * (1f - k * 0.95f), MouthGerms[i].second, MouthGerms[i].first, rotation = 1080f * k, wiggle = a, alpha = 1f - k * k)
                        }
                    }
                }
            }
            // Saubere Zähne funkeln
            if (t > 2.9f) Teeth.forEachIndexed { i, tooth ->
                val q = (t - 2.9f - i * 0.09f) / 1f
                if (q in 0f..3f) {
                    val sc = sin((q % 1f) * PI.toFloat())
                    drawStar(g.p(tooth.ax, tooth.ay - 12f), (34f + rnd(i, 16) * 22f) * g.s * sc, alpha = 0.95f)
                }
            }
        }
    }
}

/** Der große offene Mund mit Zähnen, Schleim unter den Monstern, Wasser und Schaum. */
private fun DrawScope.drawMouth(
    g: Layout, puffX: Float, puffY: Float, slime: List<Int>, level: Float, sloshX: Float, sloshRot: Float, waveShift: Float,
    foam: List<Triple<Float, Float, Float>>, gather: Float, foamAlpha: Float, extra: DrawScope.() -> Unit,
) {
    val s = g.s
    withTransform({ scale(puffX, puffY, g.c) }) {
        drawOval(Lip, g.p(18f, 28f), Size(464f * s, 344f * s))
        drawOval(M.Ink, g.p(18f, 28f), Size(464f * s, 344f * s), style = Stroke(9f * s))
        drawLine(Color(0xFFFFB3C6), g.p(95f, 112f), g.p(160f, 86f), 10f * s, StrokeCap.Round)
        drawLine(Color(0xFFFFB3C6), g.p(405f, 112f), g.p(340f, 86f), 10f * s, StrokeCap.Round)
        clipPath(g.mouthInner) {
            drawRect(MouthDark, g.p(55f, 62f), Size(390f * s, 276f * s))
            drawOval(Tongue, g.p(130f, 192f), Size(240f * s, 116f * s))
            drawLine(Color(0xFFE86D8A), g.p(250f, 205f), g.p(250f, 265f), 6f * s, StrokeCap.Round)
            // Zahnfleisch als rosa Rand, darauf die runden Comic-Zähne
            drawOval(Color(0xFFFF9DB5), g.p(55f, 62f), Size(390f * s, 276f * s), style = Stroke(34f * s))
            for (tooth in Teeth) drawComicTooth(g, tooth)
            // Grüner Schleim, mit dem die Monster an den Zähnen kleben
            for (ti in slime) {
                val tooth = Teeth[ti]
                drawOval(Slime.copy(alpha = 0.75f), g.p(tooth.ax - 30f, tooth.ay - 6f), Size(60f * s, 28f * s))
                drawLine(Slime.copy(alpha = 0.85f), g.p(tooth.ax - 12f, tooth.ay + 18f), g.p(tooth.ax - 12f, tooth.ay + 30f), 6f * s, StrokeCap.Round)
                drawLine(Slime.copy(alpha = 0.85f), g.p(tooth.ax + 12f, tooth.ay + 18f), g.p(tooth.ax + 12f, tooth.ay + 36f), 6f * s, StrokeCap.Round)
            }
            if (level > 0f) {
                val top = 410f - level * 280f
                withTransform({ rotate(sloshRot, g.c); translate((sloshX + waveShift - 100f) * s, top * s) }) { drawPath(g.wave, Water.copy(alpha = 0.78f)) }
            }
            for ((x, y, r) in foam) {
                val c = g.p(x + (250f - x) * gather, y + (215f - y) * gather)
                drawCircle(Color.White, r * s, c, alpha = foamAlpha)
                drawCircle(FoamEdge, r * s, c, alpha = foamAlpha, style = Stroke(3f * s))
            }
            extra()
        }
        drawOval(M.Ink, g.p(55f, 62f), Size(390f * s, 276f * s), style = Stroke(7f * s))
    }
}

private fun DrawScope.drawCup(g: Layout, water: Float) {
    fun pt(x: Float, y: Float) = g.cup(x, y)
    val k = g.cupS / 100f
    drawPath(g.cupGlass, Color(0xFFE8F6FF))
    if (water > 0f) drawPath(g.cupWater, Water, alpha = water)
    drawLine(Color.White, pt(32f, 52f), pt(42f, 52f), 4f * k, StrokeCap.Round)
    drawLine(Color.White, pt(34f, 66f), pt(43f, 66f), 4f * k, StrokeCap.Round)
    drawPath(g.cupGlass, M.Ink, style = Stroke(5f * k))
}

private fun DrawScope.drawSink(g: Layout) {
    val k = g.ss
    fun pt(x: Float, y: Float) = g.sink(x, y)
    drawLine(M.Ink, pt(104f, 6f), pt(104f, 22f), 7f * k, StrokeCap.Round)
    drawLine(M.Ink, pt(104f, 22f), pt(122f, 22f), 7f * k, StrokeCap.Round)
    drawLine(Color(0xFF9AA7B8), pt(100f, 6f), pt(110f, 6f), 9f * k, StrokeCap.Round)
    drawPath(g.sinkBasin, Color.White)
    drawPath(g.sinkInner, Color(0xFFE8F6FF))
    drawOval(M.Ink, pt(71f, 66f), Size(18f * k, 8f * k))
    drawPath(g.sinkBasin, M.Ink, style = Stroke(6f * k))
}

/** Gelber, pulsierender Ring: hier tippen. */
private fun DrawScope.drawRing(c: Offset, r: Float, now: Float) {
    val q = (now % 1.4f) / 1.4f
    drawCircle(M.Yellow, r * (0.85f + 0.3f * q), c, alpha = 1f - q, style = Stroke(size.width * 0.006f))
}

private fun DrawScope.drawDrop(c: Offset, r: Float, alpha: Float) {
    if (alpha <= 0f) return
    drawOval(Water, Offset(c.x - r, c.y - r * 1.4f), Size(r * 2f, r * 2.8f), alpha = alpha)
    drawOval(WaterDark, Offset(c.x - r, c.y - r * 1.4f), Size(r * 2f, r * 2.8f), alpha = alpha, style = Stroke(r * 0.3f))
}

private fun DrawScope.drawBubble(c: Offset, r: Float, alpha: Float) {
    drawCircle(Color.White, r, c, alpha = 0.55f * alpha)
    drawCircle(Color(0xFF2A8BD8), r, c, alpha = alpha, style = Stroke(r * 0.25f))
}

/** Ein Klumpen Zahnpasta-Schaum. */
private fun DrawScope.drawGlob(c: Offset, r: Float, rot: Float, alpha: Float) {
    if (r <= 0f || alpha <= 0f) return
    rotate(rot, c) {
        val parts = listOf(Offset(0f, 0f) to 1f, Offset(-0.8f, 0.2f) to 0.6f, Offset(0.8f, 0.15f) to 0.65f, Offset(-0.35f, -0.6f) to 0.6f, Offset(0.4f, -0.55f) to 0.55f, Offset(0.1f, 0.65f) to 0.55f)
        for ((o, f) in parts) drawCircle(FoamEdge, r * f + r * 0.08f, c + o * r, alpha = alpha)
        for ((o, f) in parts) drawCircle(Color.White, r * f, c + o * r, alpha = alpha)
    }
}

/** Bonus fürs Ausspülen: ein Wassertropfen mit Stern. */
private fun DrawScope.drawDropStar(c: Offset, d: Float) {
    if (d <= 0f) return
    val k = d / 100f
    fun pt(x: Float, y: Float) = Offset(c.x + (x - 50f) * k, c.y + (y - 50f) * k)
    val drop = Path().apply {
        moveTo(pt(50f, 6f).x, pt(50f, 6f).y)
        cubicTo(pt(56f, 6f).x, pt(56f, 6f).y, pt(80f, 40f).x, pt(80f, 40f).y, pt(80f, 60f).x, pt(80f, 60f).y)
        arcTo(Rect(pt(20f, 30f), Size(60f * k, 60f * k)), 0f, 180f, false)
        cubicTo(pt(20f, 40f).x, pt(20f, 40f).y, pt(44f, 6f).x, pt(44f, 6f).y, pt(50f, 6f).x, pt(50f, 6f).y)
        close()
    }
    drawPath(drop, Water)
    drawPath(drop, M.Ink, style = Stroke(5f * k))
    drawStar(pt(50f, 60f), 40f * k)
}

