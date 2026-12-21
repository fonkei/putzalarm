package de.putzalarm.app.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import de.putzalarm.app.ui.art.Costume
import de.putzalarm.app.ui.art.HeroPose
import de.putzalarm.app.ui.theme.M
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Wie die Monster beim Signature-Move verschwinden. */
enum class SuperFate {
    /** Alle fliegen nach oben aus dem Bild (z. B. vom Aufprall hochgeschleudert). */
    UP,
    /** Alle werden vom Bürsti weg nach außen geschleudert. */
    OUT,
    /** Eine Front läuft von links nach rechts durchs Bild und nimmt alle mit. */
    SWEEP,
}

/**
 * Signature-Moves der Kostüme (Konni, 21.12.2026): Ist die Blitz-Leiste beim Putzen voll geschrubbt,
 * springt Super Bürsti groß ins Bild und wirft mit seinem Kostüm-Move alle Monster auf einmal raus.
 * Riesen-Bosse nehmen dabei nur Schaden. [total] = Länge in Sekunden, [hit] = Zeitpunkt des Treffers.
 */
enum class SuperMove(
    val costume: Costume,
    val total: Float,
    val hit: Float,
    val fate: SuperFate,
    /** Was Bürsti dazu ruft, und wie tief (Darth tiefer). */
    val shout: String,
    val pitch: Float = 1f,
) {
    SMASH(Costume.RIESE, 3.3f, 1.25f, SuperFate.UP, "Hulk Smash!"),
    MACHT(Costume.DARTH, 3.6f, 2.0f, SuperFate.OUT, "Spüre die Macht!", 0.7f),
    WELLE(Costume.HAI, 3.4f, 0.35f, SuperFate.SWEEP, "Haifisch-Welle!");

    /** Welche Bewegung Bürsti zum Zeitpunkt [t] macht. */
    fun pose(t: Float): HeroPose = when (this) {
        SMASH -> if (t < 1f) HeroPose.HULA else HeroPose.STOMP
        MACHT -> if (t < hit) HeroPose.WAVE else HeroPose.JUBEL
        WELLE -> HeroPose.KARATE
    }

    /** Wo der große Bürsti steht: Mitte seiner Füße in Bildpunkten. */
    fun hero(t: Float, w: Float, h: Float, u: Float): Offset = when (this) {
        SMASH -> {
            // Kommt von rechts, springt hoch in die Mitte und landet mit Wumms beim Treffer
            var bx = w * 0.72f
            var by = h * 0.98f
            when {
                t < 0.4f -> bx = w * 1.25f + (w * 0.72f - w * 1.25f) * easeOut(t / 0.4f)
                t < hit -> {
                    val k = (t - 0.4f) / (hit - 0.4f)
                    bx = w * 0.72f + (w * 0.5f - w * 0.72f) * k
                    val up = if (k < 0.75f) sin(k / 0.75f * PI.toFloat() / 2f) else 1f - ((k - 0.75f) / 0.25f).let { it * it }
                    by -= up * h * 0.33f
                }
                t < total - 0.45f -> bx = w * 0.5f
                else -> { val k = (t - (total - 0.45f)) / 0.45f; bx = w * 0.5f + w * 0.8f * k * k }
            }
            Offset(bx, by)
        }
        MACHT -> enterExit(t, total, w * 0.74f, w, h)
        WELLE -> { val x = waveFront(t, w) - w * 0.14f; Offset(x, waveSurface(x, t, w, h, u) + h * 0.43f) }
    }

    fun heroVisible(t: Float) = this != WELLE || t >= hit

    companion object {
        /** Höhe des großen Bürsti im Verhältnis zur Bildhöhe. */
        const val HeroHeight = 0.6f
        fun of(c: Costume): SuperMove? = entries.firstOrNull { it.costume == c }
    }
}

private fun easeOut(k: Float) = 1f - (1f - k) * (1f - k) * (1f - k)

private fun enterExit(t: Float, total: Float, px: Float, w: Float, h: Float): Offset {
    val x = when {
        t < 0.4f -> w * 1.25f + (px - w * 1.25f) * easeOut(t / 0.4f)
        t > total - 0.45f -> { val k = (t - (total - 0.45f)) / 0.45f; px + (w * 1.3f - px) * k * k }
        else -> px
    }
    return Offset(x, h * 0.98f)
}

/** Hai-Welle: wo die Vorderkante gerade ist. */
fun waveFront(t: Float, w: Float) = -w * 0.35f + max(0f, t - 0.35f) / 1.9f * w * 1.75f

/** Hai-Welle: Höhe der Wasseroberfläche an der Stelle [px] (unterhalb des Bildes, wo noch kein Wasser ist). */
fun waveSurface(px: Float, t: Float, w: Float, h: Float, u: Float): Float {
    val d = waveFront(t, w) - px
    if (d < 0f) return h * 1.2f
    val crest = h * 0.30f
    val y = if (d < w * 0.22f) h - (h - crest) * sqrt(d / (w * 0.22f))
    else crest + h * 0.25f * min(1f, (d - w * 0.22f) / (w * 0.6f))
    // Am Ende läuft das Wasser wieder ab
    val drain = max(0f, t - 2.25f) / 0.9f * h * 0.8f
    return y + drain + sin(px / w * 19.2f + t * 6f) * 0.6f * u
}

/** Wo Darths Hand mit der Macht ist (die erhobene Hand in der Winke-Bewegung). */
fun forceHand(game: BrushGame, w: Float, h: Float, u: Float): Offset {
    val m = game.superMove ?: return Offset.Zero
    val p = m.hero(game.superT, w, h, u)
    val hgt = h * SuperMove.HeroHeight
    return Offset(p.x + hgt * 0.2f, p.y - hgt * 0.78f)
}

/** Wackeln des Bildes nach dem Hulk-Aufprall. */
fun superShake(game: BrushGame, u: Float): Offset {
    val m = game.superMove
    if (!game.superOn || m != SuperMove.SMASH) return Offset.Zero
    val k = (game.superT - m.hit) / 0.5f
    if (k < 0f || k > 1f) return Offset.Zero
    val a = (1f - k) * 1.4f * u
    return Offset(sin(game.superT * 90f) * a, cos(game.superT * 70f) * a)
}

/** Fade-In am Anfang und Fade-Out am Ende eines Moves (0 bis 1). */
private fun fade(t: Float, total: Float) = min(1f, t / 0.4f) * if (t > total - 0.4f) ((total - t) / 0.4f).coerceIn(0f, 1f) else 1f

/** Was hinter den Monstern liegt: Abdunkeln, Bodenrisse, die Welle. */
fun DrawScope.drawSuperBack(game: BrushGame, u: Float) {
    val m = game.superMove ?: return
    if (!game.superOn) return
    val t = game.superT
    val w = size.width
    val h = size.height
    when (m) {
        SuperMove.SMASH -> {
            drawRect(Color(0xFF28781E), alpha = 0.22f * fade(t, m.total))
            if (t > m.hit) {
                val k = t - m.hit
                val a = (1f - max(0f, k - 1.4f) / 0.5f).coerceIn(0f, 1f)
                // Risse im Boden, vom Aufprall aus nach links und rechts
                for (i in 0 until 8) {
                    val dir = if (i < 4) -1f else 1f
                    val len = min(1f, k / 0.15f) * w * (0.18f + 0.06f * (i % 4))
                    var s = 1234L + i * 99L
                    val path = Path().apply { moveTo(w * 0.5f, h * 0.975f) }
                    for (j in 1..6) {
                        s = (s * 16807L) % 2147483647L
                        val jx = w * 0.5f + dir * len * j / 6f
                        val jy = h * 0.975f - (i % 4) * 0.035f * h * j / 6f + (s / 2147483647f - 0.5f) * 3f * u
                        path.lineTo(jx, jy)
                    }
                    drawPath(path, M.Ink, alpha = a, style = Stroke(0.8f * u, cap = StrokeCap.Round))
                }
            }
        }
        SuperMove.MACHT -> {
            val a = fade(t, m.total)
            drawRect(Color(0xFF0A0014), alpha = 0.38f * a)
            drawRect(
                Brush.radialGradient(
                    0f to Color(0x00FF0028), 0.45f to Color(0x00FF0028), 1f to Color(0xFFFF1432).copy(alpha = 0.45f * a),
                    center = Offset(w / 2, h / 2), radius = w * 0.65f,
                ),
            )
            if (t < m.hit) for (g in game.germs) if (g.held) {
                val r = g.size * g.z * 0.85f
                drawCircle(Brush.radialGradient(listOf(Color(0x8CFF283C), Color(0x00FF283C)), Offset(g.x, g.y), r), r, Offset(g.x, g.y))
            }
        }
        SuperMove.WELLE -> if (t > m.hit) drawWave(t, u)
    }
}

private fun DrawScope.drawWave(t: Float, u: Float) {
    val w = size.width
    val h = size.height
    val f = waveFront(t, w)
    val a = if (t > 2.6f) (1f - (t - 2.6f) / 0.6f).coerceIn(0f, 1f) else 1f
    val end = min(f, w + 10f)
    val step = w / 120f
    val body = Path().apply {
        moveTo(-10f, h)
        var px = -10f
        while (px <= end) { lineTo(px, waveSurface(px, t, w, h, u)); px += step }
        lineTo(end, waveSurface(end, t, w, h, u))
        lineTo(end, h)
        close()
    }
    drawPath(body, Brush.verticalGradient(0.3f to Color(0xBF3CAAFF), 1f to Color(0xCC0A46AA), startY = 0f, endY = h), alpha = a)
    // Schaumkrone auf dem vorderen Teil
    val foam = Path()
    var px = max(-10f, f - w * 0.55f)
    var first = true
    while (px <= end) {
        val y = waveSurface(px, t, w, h, u)
        if (first) { foam.moveTo(px, y); first = false } else foam.lineTo(px, y)
        px += step
    }
    drawPath(foam, Color.White, alpha = 0.95f * a, style = Stroke(1.6f * u, cap = StrokeCap.Round))
    // Brechende Lippe oben an der Kante: weiße Rolle, die nach vorne überkippt
    val lx = f - w * 0.2f
    val ly = waveSurface(lx, t, w, h, u)
    val lip = Path().apply {
        moveTo(lx - w * 0.05f, ly + 0.5f * u)
        quadraticBezierTo(lx + w * 0.06f, ly - h * 0.07f, lx + w * 0.13f, ly + h * 0.05f)
        quadraticBezierTo(lx + w * 0.08f, ly - h * 0.01f, lx + w * 0.03f, ly + h * 0.03f)
        close()
    }
    drawPath(lip, Color.White, alpha = 0.95f * a)
    // Luftblasen steigen im Wasser auf
    for (i in 0 until 14) {
        val bx = f - ((i * 137) % 100) / 100f * w * 0.7f
        val top = waveSurface(bx, t, w, h, u)
        val ph = (t * 0.9f + i * 0.13f) % 1f
        drawCircle(Color.White, (0.6f + (i % 3) * 0.4f) * u, Offset(bx + sin(t * 5f + i) * u, h - (h - top) * ph), alpha = 0.5f * a)
    }
    for (i in 0 until 10) {
        val bx = f - ((i * 71) % 100) / 100f * w * 0.35f
        drawCircle(Color.White, (0.8f + (i % 3) * 0.5f) * u, Offset(bx, waveSurface(bx, t, w, h, u) - 0.5f * u), alpha = a)
    }
    // Haiflosse schwimmt mit
    val fx = f - w * 0.42f
    val fy = waveSurface(fx, t, w, h, u) + h * 0.02f
    val fin = Path().apply {
        moveTo(fx - 5f * u, fy)
        quadraticBezierTo(fx - 1f * u, fy - 6f * u, fx + 3f * u, fy - 11f * u)
        quadraticBezierTo(fx + 3f * u, fy - 4f * u, fx + 6f * u, fy)
        close()
    }
    drawPath(fin, Color(0xFF5B6B7C), alpha = a)
    drawPath(fin, M.Ink, alpha = a, style = Stroke(0.5f * u))
}

/** Was vor den Monstern liegt: Druckwelle, Staub, Macht-Blitze, Comic-Wort. [word] ist das fertig gesetzte Wort (Umriss, Füllung). */
fun DrawScope.drawSuperFront(game: BrushGame, u: Float, word: (String) -> Pair<TextLayoutResult, TextLayoutResult>) {
    val m = game.superMove ?: return
    if (!game.superOn) return
    val t = game.superT
    val w = size.width
    val h = size.height
    when (m) {
        SuperMove.SMASH -> if (t > m.hit) {
            val k = t - m.hit
            if (k < 0.2f) drawRect(Color.White, alpha = 0.55f * (1f - k / 0.2f))
            // Zwei Druckwellen-Ringe am Boden
            for ((d, c) in listOf(0f to Color.White, 0.12f to Color(0xFFA0F078))) {
                val kk = (k - d) / 0.8f
                if (kk < 0f || kk > 1f) continue
                val rx = kk * w * 0.75f
                val ry = kk * w * 0.12f
                drawOval(c, Offset(w * 0.5f - rx, h * 0.96f - ry), Size(rx * 2, ry * 2), alpha = 1f - kk, style = Stroke(2.5f * u * (1f - kk) + 0.3f * u))
            }
            // Staubwolken
            val kk = min(1f, k / 0.9f)
            for (i in 0 until 12) {
                val dir = if (i % 2 == 1) 1f else -1f
                val px = w * 0.5f + dir * (0.05f + kk * (0.15f + (i % 6) * 0.05f)) * w
                val py = h * 0.95f - kk * (i % 3) * 3f * u
                drawCircle(Color(0xFFE6E1D7), (2f + kk * 3f + (i % 3)) * u, Offset(px, py), alpha = 0.8f * (1f - kk))
            }
            if (k < 1.4f) drawComicWord(word("SMASH!"), Offset(w * 0.5f, h * 0.24f), k)
        }
        SuperMove.MACHT -> {
            val hand = forceHand(game, w, h, u)
            if (t > 0.45f && t < m.hit) for (g in game.germs) if (g.held) {
                // Zitternde rote Macht-Blitze von der Hand zu jedem Monster
                val fl = 0.55f + 0.45f * sin(t * 37f + g.ph * 5f)
                val dx = g.x - hand.x
                val dy = g.y - hand.y
                val l = hypot(dx, dy).coerceAtLeast(1f)
                val path = Path().apply {
                    moveTo(hand.x, hand.y)
                    for (j in 1..10) {
                        val k = j / 10f
                        val off = sin(k * 12f + t * 25f + g.ph) * 1.2f * u * sin(k * PI.toFloat())
                        lineTo(hand.x + dx * k - dy / l * off, hand.y + dy * k + dx / l * off)
                    }
                }
                drawPath(path, Color(0xFFFF3246), alpha = 0.25f * fl, style = Stroke(1.4f * u, cap = StrokeCap.Round))
                drawPath(path, Color(0xFFFF3246), alpha = 0.95f * fl, style = Stroke(0.35f * u, cap = StrokeCap.Round))
            }
            if (t > m.hit) {
                val k = (t - m.hit) / 0.7f
                if (k < 1f) drawCircle(Color(0xFFFF3C50), k * w * 0.7f, hand, alpha = 1f - k, style = Stroke(3f * u * (1f - k) + 0.1f * u))
            }
        }
        SuperMove.WELLE -> Unit
    }
}

/** Großes Comic-Wort, schräg, poppt auf und federt zurück. */
private fun DrawScope.drawComicWord(layouts: Pair<TextLayoutResult, TextLayoutResult>, center: Offset, k: Float) {
    val sc = when {
        k < 0.15f -> k / 0.15f * 1.2f
        k < 0.3f -> 1.2f - (k - 0.15f) / 0.15f * 0.2f
        else -> 1f
    }
    val (outline, fill) = layouts
    val tl = Offset(center.x - fill.size.width / 2f, center.y - fill.size.height / 2f)
    rotate(-8f, center) {
        scale(sc, sc, center) {
            drawText(outline, topLeft = tl)
            drawText(fill, topLeft = tl)
        }
    }
}

/** Die Blitz-Leiste unter der Uhr: füllt sich beim Schrubben, läuft während des Moves leer. */
fun DrawScope.drawSuperMeter(game: BrushGame) {
    val m = game.superMove ?: return
    val u = size.height / 3f
    val bx = 3.4f * u
    val bw = size.width - bx
    val bh = 2.4f * u
    val by = (size.height - bh) / 2f
    val k = if (game.superOn) 1f - game.superT / m.total else game.superCharge
    val r = CornerRadius(bh / 2)
    drawRoundRect(M.Ink, Offset(bx, by + 0.4f * u), Size(bw, bh), r)
    drawRoundRect(Color.White, Offset(bx, by), Size(bw, bh), r)
    if (k > 0f) drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFFFFB627), Color(0xFFFF3D7F)), startX = bx, endX = bx + bw),
        Offset(bx, by), Size(max(bh, bw * k), bh), r,
    )
    drawRoundRect(M.Ink, Offset(bx, by), Size(bw, bh), r, style = Stroke(0.35f * u))
    // Blitz davor, pocht, wenn die Leiste fast voll ist
    val full = !game.superOn && game.superCharge >= 0.85f
    val s = 1.6f * u * if (full) 1f + 0.15f * sin(game.time * 12f) else 1f
    val lx = 1.6f * u
    val ly = size.height / 2f
    val bolt = Path().apply {
        moveTo(lx + 0.2f * s, ly - 1.2f * s); lineTo(lx - 0.6f * s, ly + 0.15f * s); lineTo(lx, ly + 0.15f * s)
        lineTo(lx - 0.25f * s, ly + 1.2f * s); lineTo(lx + 0.6f * s, ly - 0.2f * s); lineTo(lx, ly - 0.2f * s); close()
    }
    drawPath(bolt, M.Yellow)
    drawPath(bolt, M.Ink, style = Stroke(0.35f * u))
}
