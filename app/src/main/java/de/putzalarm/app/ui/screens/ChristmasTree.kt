package de.putzalarm.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import de.putzalarm.app.data.Bosses
import de.putzalarm.app.data.Child
import de.putzalarm.app.data.Giant
import de.putzalarm.app.data.Monster
import de.putzalarm.app.data.Monsters
import de.putzalarm.app.ui.art.Icon
import de.putzalarm.app.ui.art.IconArt
import de.putzalarm.app.ui.art.SnowOverlay
import de.putzalarm.app.ui.art.drawGerm
import de.putzalarm.app.ui.art.drawGiant
import de.putzalarm.app.ui.theme.ComicButton
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.u
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Weihnachtsbaum im Monster-Album (nur in der Weihnachtszeit, siehe isChristmasSeason).
 * Jedes gesammelte Monster und jeder besiegte Boss hängt als Glaskugel am Baum. Gespeichert wird dafür nichts:
 * Der Baum entsteht jedes Mal neu aus Stickern und Boss-Siegen. Die Mischung ist je Kind fest
 * (aus Kind-Id und Monster-Id), so hängt jede Kugel beim nächsten Mal wieder an derselben Stelle.
 * Abgestimmt mit Konni über die Vorschau /mnt/project-files/weihnachtsbaum/vorschau.html.
 */

/** Eine Kugel am Baum: entweder ein Album-Monster oder ein besiegter Boss. */
private class Ornament(val monster: Monster?, val boss: Giant?)

/** Kugelfarben für normale Monster. */
private val Festive = listOf(0xFFE8364F, 0xFFFFB627, 0xFF2F6BFF, 0xFF2BB673, 0xFF9B5BFF, 0xFFFF5D8F).map { Color(it) }
private val BossBall = Color(0xFFB0124A)
private val RareBall = Color(0xFFFFC93C)
private val EggBall = Color(0xFF8FD8FF)
private val Gold = Color(0xFFFFD23F)
private val CapGold = Color(0xFFE6C35C)
private val Bulbs = listOf(0xFFFF5D5D, 0xFFFFD23F, 0xFF5AC8FA, 0xFF7BDC5A, 0xFFFF8FD8).map { Color(it) }

/** Alle Kugeln eines Kindes, gut gemischt, aber für dieses Kind immer gleich. */
private fun ornamentsOf(child: Child): List<Ornament> {
    val ms = child.stickers.distinct().mapNotNull { Monsters.getOrNull(it) }.map { Ornament(it, null) }
    val bs = Bosses.filter { child.bossWinsOf(it.id) > 0 }.map { Ornament(null, it) }
    fun key(o: Ornament) = (child.id + if (o.boss != null) "b${o.boss.id}" else "m${o.monster!!.id}").hashCode().let { it * -0x61c88647 }
    return (ms + bs).sortedBy { key(it) }
}

/** Lage des Baums und aller Kugeln in Bildpunkten (Weltkoordinaten, die Welt kann höher als der Bildschirm sein). */
private class TreeLayout(
    val cx: Float, val top: Float, val h: Float, val half: Float, val baseH: Float,
    val r: Float, val pts: List<Offset>, val worldH: Float,
) {
    val base get() = top + h
    fun halfAt(y: Float) = max(0f, (y - top) / h) * half
}

/**
 * Bis etwa 100 Kugeln passt alles auf einen Bildschirm, die Kugeln werden nur kleiner.
 * Danach bleiben sie gleich groß, der Baum wird höher (und breiter bis fast zum Rand) und man wischt ihn.
 */
private fun treeLayout(n: Int, w: Float, sh: Float): TreeLayout {
    val baseH = sh * 0.74f
    val top = sh * 0.09f
    val rMax = baseH * 0.085f
    val rMin = sh * 0.027f
    fun halfOf(h: Float) = min(w * 0.42f, h * 0.66f)
    // Reihen: y, halbe Breite, wie viele Kugeln hineinpassen
    fun rows(h: Float, r: Float): List<Triple<Float, Float, Int>> {
        val out = ArrayList<Triple<Float, Float, Int>>()
        var y = top + min(h, baseH) * 0.14f + r * 1.2f
        while (y < top + h * 0.97f) {
            val hw = max(0f, (y - top) / h * halfOf(h) * 0.84f)
            out += Triple(y, hw, max(1, floor(2 * hw / (r * 2.3f)).toInt() + 1))
            y += r * 2.6f
        }
        return out
    }
    fun cap(rs: List<Triple<Float, Float, Int>>) = rs.sumOf { it.third }
    var h = baseH
    var r = rMax
    while (cap(rows(h, r)) < n && r > rMin) r = max(rMin, r * 0.97f)
    while (cap(rows(h, r)) < n) h *= 1.04f
    val rs = rows(h, r)
    val total = cap(rs)
    val pts = ArrayList<Offset>()
    if (n > 0) {
        // gleichmäßig auf alle Reihen verteilen, damit der Baum überall Kugeln hat
        val ks = IntArray(rs.size) { (n.toLong() * rs[it].third / total).toInt() }
        var left = n - ks.sum()
        rs.indices.sortedByDescending { n.toFloat() * rs[it].third / total - ks[it] }.forEach {
            if (left > 0 && ks[it] < rs[it].third) { ks[it]++; left-- }
        }
        rs.forEachIndexed { i, (y, hw, c) ->
            val k = ks[i]
            for (j in 0 until k) {
                val f = if (k == 1) 0f else (j.toFloat() / (k - 1) * 2 - 1) * min(1f, (k + 0.3f) / c * 1.2f)
                pts += Offset(w / 2 + f * hw, y)
            }
        }
    }
    val extra = top + h + sh * 0.15f - sh
    // Ein kleines Stück Geschenk darf fehlen, dafür muss man dann noch nicht wischen
    val worldH = if (extra < sh * 0.12f) sh else sh + extra
    return TreeLayout(w / 2, top, h, halfOf(h), baseH, r, pts, worldH)
}

/** Die Etagen des Baums als (Anfang, Ende) in Anteilen der Baumhöhe; ein höherer Baum bekommt mehr Etagen. */
private fun TreeLayout.tiers(): List<Pair<Float, Float>> {
    val n = max(4, (4 * h / baseH).roundToInt())
    val e0 = 0.36f * baseH / h
    val step = (1 - e0) / (n - 1)
    return List(n) { i -> val e = e0 + i * step; (if (i == 0) 0f else max(0f, e - 1.9f * step)) to e }
}

/** Eine Lichterkette je Etage: Anfang, Kontrollpunkt und Ende einer durchhängenden Kurve. */
private fun TreeLayout.garlands(): List<Triple<Offset, Offset, Offset>> = tiers().map { (_, e) ->
    val f = e - 0.06f * baseH / h
    val ya = top + h * (f - 0.10f * baseH / h)
    val yb = top + h * f
    val a = Offset(cx - halfAt(ya) * 0.95f, ya)
    val b = Offset(cx + halfAt(yb) * 0.95f, yb)
    Triple(a, Offset((a.x + b.x) / 2, (a.y + b.y) / 2 + baseH * 0.07f), b)
}

private fun quad(a: Offset, c: Offset, b: Offset, u: Float) =
    a * ((1 - u) * (1 - u)) + c * (2 * u * (1 - u)) + b * (u * u)

@Composable
fun ChristmasTreeScreen(child: Child, onBack: () -> Unit, say: (String) -> Unit) {
    val items = remember(child.id, child.stickers, child.bossWins, child.giantWins) { ornamentsOf(child) }
    var shown by remember { mutableStateOf<Ornament?>(null) }
    BackHandler { if (shown != null) shown = null else onBack() }
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = System.nanoTime()
        while (true) {
            time.floatValue = ((System.nanoTime() - start) / 1e9).toFloat()
            delay(50)
        }
    }
    // Antippen: die Kugel wackelt kurz (Startzeit je Kugel), danach geht die Großansicht auf
    val wobble = remember { mutableStateMapOf<Int, Float>() }
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }
        val sh = with(density) { maxHeight.toPx() }
        val k = sh / 1000f
        val lay = remember(items.size, w, sh) { treeLayout(items.size, w, sh) }
        val tiers = remember(lay) { lay.tiers() }
        val garlands = remember(lay) { lay.garlands() }

        // Nachthimmel mit funkelnden Sternen und Mond (bleibt stehen, während der Baum wischt)
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1B1446), Color(0xFF3B2C86))))
            val t = time.floatValue
            for (i in 0 until 40) {
                val p = Offset((i * 397f / 1600f % 1f) * size.width, (i * 173 % 550) / 1000f * size.height)
                val b = 0.5f + 0.5f * sin(t * 2 + i)
                drawCircle(Color(0xFFFFF0C8).copy(alpha = 0.25f + 0.5f * b), (2f + b * 1.5f) * k, p)
            }
            val moon = Offset(size.width * 0.88f, size.height * 0.16f)
            drawCircle(Color(0xFFFFF3C4), 55 * k, moon)
            drawCircle(Color(0xFF2A1F62), 50 * k, moon + Offset(24 * k, -14 * k))
        }

        Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().height(with(density) { lay.worldH.toDp() })) {
                // Was sich nicht bewegt (Schneehügel, Baum, Geschenke), wird nur einmal gezeichnet
                Canvas(Modifier.fillMaxSize().graphicsLayer()) { drawTreeBody(lay, tiers, garlands, k) }
                Canvas(
                    Modifier.fillMaxSize().pointerInput(lay, items) {
                        detectTapGestures { at ->
                            if (shown != null) return@detectTapGestures
                            val hit = lay.pts.indices.firstOrNull { i ->
                                val rr = if (items[i].boss != null) lay.r * 1.12f else lay.r
                                (lay.pts[i] - at).getDistance() < rr * 1.2f
                            } ?: return@detectTapGestures
                            wobble[hit] = time.floatValue
                            val o = items[hit]
                            say(o.monster?.let { "Das ist ${it.name}!" } ?: "${o.boss!!.name}! Den hast du besiegt!")
                            scope.launch { delay(250); shown = o }
                        }
                    },
                ) {
                    val t = time.floatValue
                    val y0 = scroll.value.toFloat()
                    drawLights(garlands, t, k)
                    // Stern auf der Spitze, mit pulsierendem Schein
                    val glow = 0.5f + 0.5f * sin(t * 2.2f)
                    val tip = Offset(lay.cx, lay.top - 10 * k)
                    drawCircle(Color(0xFFFFE27A).copy(alpha = 0.25f + 0.25f * glow), (70 + glow * 12) * k, tip + Offset(0f, 2 * k))
                    drawStar(tip, 56 * k, sin(t) * 0.08f, Gold)
                    items.forEachIndexed { i, o ->
                        val p = lay.pts.getOrNull(i) ?: return@forEachIndexed
                        val rr = if (o.boss != null) lay.r * 1.12f else lay.r
                        // Nur zeichnen, was gerade zu sehen ist
                        if (p.y + rr * 2 < y0 || p.y - rr * 3 > y0 + sh) return@forEachIndexed
                        var ang = sin(t * 1.6f + i * 1.37f) * 4f
                        wobble[i]?.let { s ->
                            val a = t - s
                            if (a < 1.2f) ang += sin(a * 14f) * 17f * (1 - a / 1.2f)
                        }
                        drawBauble(o, p, rr, ang, k)
                    }
                }
            }
        }

        SnowOverlay()

        RoundIconButton(Icon.BACK, onBack, Modifier.align(Alignment.TopStart).padding(horizontal = 5.u, vertical = 3.5.u), size = 6.u)
        // Hüpfende Pfeile zeigen: Der Baum geht noch weiter
        val bob = (sin(time.floatValue * 4f) * 0.4f).u
        if (scroll.maxValue > 0 && scroll.value < scroll.maxValue - 5) {
            ArrowButton(Icon.DOWN, Modifier.align(Alignment.BottomEnd).padding(end = 5.u, bottom = 3.u).offset(y = bob)) {
                scope.launch { scroll.animateScrollTo(scroll.value + (sh * 0.6f).toInt()) }
            }
        }
        if (scroll.value > 5) {
            ArrowButton(Icon.UP, Modifier.align(Alignment.TopEnd).padding(end = 5.u, top = 3.5.u).offset(y = -bob)) {
                scope.launch { scroll.animateScrollTo(scroll.value - (sh * 0.6f).toInt()) }
            }
        }

        shown?.let { o ->
            if (o.monster != null) MonsterCard(o.monster, owned = true, level = child.level(o.monster.id), onClose = { shown = null })
            else BossCard(o.boss!!, wins = child.bossWinsOf(o.boss.id), onClose = { shown = null })
        }
    }
}

@Composable
private fun ArrowButton(icon: Icon, modifier: Modifier, onClick: () -> Unit) {
    val s = 5.5.u
    ComicButton(onClick, modifier.size(s, s + 0.7.u), bg = Color.White, radius = s, border = 0.45.u, shadow = 0.7.u, padding = s * 0.22f) {
        IconArt(icon, Modifier.fillMaxSize(), color = M.Ink)
    }
}

/** Fünfzackiger Stern mit dunklem Rand. */
private fun DrawScope.drawStar(c: Offset, r: Float, rot: Float, fill: Color) {
    val p = Path()
    for (i in 0 until 10) {
        val a = rot - PI.toFloat() / 2 + i * PI.toFloat() / 5
        val rr = if (i % 2 == 1) r * 0.45f else r
        val q = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
        if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y)
    }
    p.close()
    drawPath(p, fill)
    drawPath(p, M.Ink, style = Stroke(r * 0.12f, join = StrokeJoin.Round))
}

/** Schneehügel, Stamm, Baum-Etagen mit Schnee auf den Zweigen, die Kabel der Lichterketten und die Geschenke. */
private fun DrawScope.drawTreeBody(lay: TreeLayout, tiers: List<Pair<Float, Float>>, garlands: List<Triple<Offset, Offset, Offset>>, k: Float) {
    val w = size.width
    val ink = Stroke(7 * k, join = StrokeJoin.Round)
    // Schneehügel unter dem Baum
    val gy = lay.base + 20 * k
    val ground = Path().apply {
        moveTo(0f, gy + 30 * k)
        quadraticBezierTo(w * 0.25f, gy - 30 * k, w * 0.5f, gy + 10 * k)
        quadraticBezierTo(w * 0.78f, gy + 50 * k, w, gy - 10 * k)
        lineTo(w, gy + 600 * k); lineTo(0f, gy + 600 * k); close()
    }
    drawPath(ground, Color(0xFFEAF4FF))
    drawPath(ground, M.Ink, style = Stroke(6 * k))
    // Stamm
    drawRoundRect(Color(0xFF9A5B2E), Offset(lay.cx - 48 * k, lay.base - 30 * k), Size(96 * k, 95 * k), CornerRadius(12 * k))
    drawRoundRect(M.Ink, Offset(lay.cx - 48 * k, lay.base - 30 * k), Size(96 * k, 95 * k), CornerRadius(12 * k), style = ink)
    // Etagen von unten nach oben, damit die oberen über den unteren liegen
    for (i in tiers.indices.reversed()) {
        val (a, b) = tiers[i]
        val y0 = lay.top + lay.h * a
        val y1 = lay.top + lay.h * b
        val hw = lay.halfAt(y1) * 1.06f + 20 * k
        val tipY = if (i == 0) lay.top else y0
        val tipHW = if (i == 0) 0f else lay.halfAt(y0) * 0.55f
        val sc = max(3, (hw / (70 * k)).roundToInt())
        val p = Path().apply {
            moveTo(lay.cx - tipHW, tipY)
            lineTo(lay.cx + tipHW, tipY)
            quadraticBezierTo(lay.cx + hw * 0.55f, (tipY + y1) / 2, lay.cx + hw, y1)
            for (s in 0 until sc) {
                val xa = lay.cx + hw - 2 * hw * s / sc
                val xb = lay.cx + hw - 2 * hw * (s + 1) / sc
                quadraticBezierTo((xa + xb) / 2, y1 + 34 * k, xb, y1)
            }
            quadraticBezierTo(lay.cx - hw * 0.55f, (tipY + y1) / 2, lay.cx - tipHW, tipY)
            close()
        }
        drawPath(p, Brush.horizontalGradient(0f to Color(0xFF1F9E5A), 0.45f to Color(0xFF33C46E), 1f to Color(0xFF167A46), startX = lay.cx - hw, endX = lay.cx + hw))
        // Schnee auf den Zweigspitzen
        clipPath(p) {
            for (s in 0 until sc) {
                val xa = lay.cx + hw - 2 * hw * (s + 0.5f) / sc
                val ew = hw / sc * 0.32f
                drawOval(Color.White.copy(alpha = 0.9f), Offset(xa - ew, y1 + 4 * k - 10 * k), Size(ew * 2, 20 * k))
            }
        }
        drawPath(p, M.Ink, style = ink)
    }
    // Kabel der Lichterketten
    for ((a, c, b) in garlands) {
        val p = Path().apply { moveTo(a.x, a.y); quadraticBezierTo(c.x, c.y, b.x, b.y) }
        drawPath(p, Color(0xFF1E4D2B), style = Stroke(3 * k))
    }
    // Geschenke unter dem Baum
    val gifts = listOf(
        Gift(-330f, 0xFFE8364F, 0xFFFFD23F, 120f, 96f), Gift(-200f, 0xFF2F6BFF, 0xFFFFFFFF, 90f, 72f),
        Gift(190f, 0xFF9B5BFF, 0xFF3EE0B0, 124f, 88f), Gift(330f, 0xFFFFB627, 0xFFE8364F, 86f, 66f),
    )
    for (g in gifts) {
        val x = lay.cx + g.dx * k
        val gw = g.w * k
        val gh = g.h * k
        val y = lay.base + 92 * k - gh
        val box = Color(g.color)
        val rib = Color(g.ribbon)
        drawRoundRect(box, Offset(x - gw / 2, y), Size(gw, gh), CornerRadius(8 * k))
        drawRoundRect(M.Ink, Offset(x - gw / 2, y), Size(gw, gh), CornerRadius(8 * k), style = Stroke(6 * k))
        drawRect(rib, Offset(x - 9 * k, y), Size(18 * k, gh))
        drawRect(M.Ink, Offset(x - 9 * k, y), Size(18 * k, gh), style = Stroke(6 * k))
        for (sx in listOf(-1f, 1f)) {
            rotate(sx * 23f, Offset(x + sx * 18 * k, y - 10 * k)) {
                drawOval(rib, Offset(x + sx * 18 * k - 20 * k, y - 22 * k), Size(40 * k, 24 * k))
                drawOval(M.Ink, Offset(x + sx * 18 * k - 20 * k, y - 22 * k), Size(40 * k, 24 * k), style = Stroke(6 * k))
            }
        }
    }
}

private class Gift(val dx: Float, val color: Long, val ribbon: Long, val w: Float, val h: Float)

/** Bunte, abwechselnd aufleuchtende Lämpchen auf den Lichterketten. */
private fun DrawScope.drawLights(garlands: List<Triple<Offset, Offset, Offset>>, t: Float, k: Float) {
    garlands.forEachIndexed { gi, (a, c, b) ->
        val n = max(2, ((b.x - a.x) / (45 * k)).roundToInt())
        for (i in 1 until n) {
            val p = quad(a, c, b, i.toFloat() / n) + Offset(0f, 6 * k)
            val on = 0.5f + 0.5f * sin(t * 3 + i * 1.7f + gi)
            val col = Bulbs[(i + gi) % Bulbs.size]
            drawCircle(col.copy(alpha = 0.35f * on), 16 * k, p)
            drawOval(col, p - Offset(6 * k, 9 * k), Size(12 * k, 18 * k))
            drawOval(M.Ink, p - Offset(6 * k, 9 * k), Size(12 * k, 18 * k), style = Stroke(2.5f * k))
        }
    }
}

/**
 * Eine Glaskugel mit dem Monster darin, an einem Faden, die um den Aufhängepunkt schaukelt ([angle] in Grad).
 * Seltene Monster: Goldkugel. Schlüpflinge: hellblau. Bosse: dunkelrot mit Goldring und zwei goldenen Zacken.
 */
private fun DrawScope.drawBauble(o: Ornament, c: Offset, r: Float, angle: Float, k: Float) {
    val m = o.monster
    val boss = o.boss != null
    val gold = boss || m?.rare == true
    val base = when {
        boss -> BossBall
        m!!.rare -> RareBall
        m.egg -> EggBall
        else -> Festive[(m.id * 5) % Festive.size]
    }
    val hook = Offset(c.x, c.y - r * 1.55f)
    rotate(angle, hook) {
        drawLine(Color(0xFFFFE9A8), hook, Offset(c.x, hook.y + r * 0.45f), max(2f * k, r * 0.07f))
        drawCircle(
            Brush.radialGradient(
                0f to Color.White, 0.45f to lerp(base, Color.White, 0.6f), 1f to base,
                center = Offset(c.x - r * 0.25f, c.y - r * 0.3f), radius = r * 1.3f,
            ),
            r, c,
        )
        // Das Monster sitzt ganz in der Kugel (ohne Ausschneiden, das spart Zeit auf dem Tablet)
        if (boss) drawGiant(o.boss!!.id, Offset(c.x, c.y + r * 0.08f), r * 2.3f)
        else drawGerm(Offset(c.x, c.y + r * 0.05f), r * 1.85f, m!!.color, m.kind, pattern = m.pattern)
        // Glanzlicht
        rotate(-40f, Offset(c.x - r * 0.42f, c.y - r * 0.5f)) {
            drawOval(Color.White.copy(alpha = 0.55f), Offset(c.x - r * 0.68f, c.y - r * 0.64f), Size(r * 0.52f, r * 0.28f))
        }
        drawCircle(M.Ink, r, c, style = Stroke(max(3f * k, r * 0.09f)))
        if (gold) drawCircle(Gold, r * 0.9f, c, style = Stroke(r * 0.07f))
        // Kappe
        val capTop = Offset(c.x - r * 0.28f, c.y - r * 1.13f)
        val capSize = Size(r * 0.56f, r * 0.3f)
        drawRoundRect(if (gold) Gold else CapGold, capTop, capSize, CornerRadius(r * 0.08f))
        drawRoundRect(M.Ink, capTop, capSize, CornerRadius(r * 0.08f), style = Stroke(max(2.5f * k, r * 0.07f)))
        if (boss) for (sx in listOf(-1f, 1f)) {
            val y = c.y - r * 1.13f
            val spike = Path().apply {
                moveTo(c.x + sx * r * 0.28f, y + r * 0.05f)
                lineTo(c.x + sx * r * 0.5f, y - r * 0.28f)
                lineTo(c.x + sx * r * 0.1f, y)
                close()
            }
            drawPath(spike, Gold)
            drawPath(spike, M.Ink, style = Stroke(max(2.5f * k, r * 0.07f), join = StrokeJoin.Round, cap = StrokeCap.Round))
        }
    }
}
