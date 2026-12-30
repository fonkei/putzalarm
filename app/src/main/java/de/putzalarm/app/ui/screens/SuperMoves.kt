package de.putzalarm.app.ui.screens

import de.putzalarm.app.Marken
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import de.putzalarm.app.ui.art.Costume
import de.putzalarm.app.ui.art.HeroPose
import de.putzalarm.app.ui.art.drawSparkle
import de.putzalarm.app.ui.art.drawStar
import de.putzalarm.app.ui.theme.M
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Wie die Monster beim Signature-Move verschwinden. */
enum class SuperFate {
    /** Fliegen nach oben aus dem Bild (vom Aufprall hochgeschleudert). */
    UP,
    /** Werden vom Bürsti weg nach außen geschleudert. */
    OUT,
    /** Die Hai-Welle nimmt sie mit. */
    CARRY,
    /** Schweben langsam nach oben davon (schwerelos, in Seifenblasen). */
    FLOAT,
    /** Zerplatzen an Ort und Stelle. */
    POP,
    /** Werden in einen Punkt eingesaugt (Fangball). */
    SUCK,
    /** Werden von der Front in Laufrichtung weggefegt. */
    PUSH,
}

private const val TAU = 6.2831855f

/**
 * Signature-Moves der Kostüme (Konni, 21.12.2026): Ist die Blitz-Leiste beim Putzen voll geschrubbt,
 * springt Super Bürsti groß ins Bild und wirft mit seinem Kostüm-Move alle Monster auf einmal raus.
 * Riesen-Bosse nehmen dabei nur Schaden.
 *
 * [total] = Länge in Sekunden, [hit] = Treffer. Mit [sweep] (1 = nach rechts, -1 = nach links) läuft ab [hit]
 * in [sweepDur] Sekunden eine Front durchs Bild und trifft jedes Monster, wenn sie es erreicht; sonst trifft es alle
 * bei [hit], verteilt über [spread] Sekunden. [heroX]: wo Bürsti steht (Anteil der Breite).
 */
enum class SuperMove(
    val costume: Costume,
    val total: Float,
    val hit: Float,
    val fate: SuperFate,
    /** Was Bürsti dazu ruft, und wie tief (Darth tiefer). */
    val shout: String,
    val before: HeroPose,
    val after: HeroPose = before,
    val pitch: Float = 1f,
    val sweep: Int = 0,
    val sweepDur: Float = 1.2f,
    val spread: Float = 0f,
    val heroX: Float = 0.74f,
) {
    SMASH(Costume.RIESE, 3.3f, 1.25f, SuperFate.UP, Marken.RUF_SMASH, HeroPose.HULA, HeroPose.STOMP),
    MACHT(Costume.DARTH, 3.6f, 2.0f, SuperFate.OUT, Marken.RUF_MACHT, HeroPose.WAVE, HeroPose.JUBEL, pitch = 0.7f),
    WELLE(Costume.HAI, 3.4f, 0.35f, SuperFate.CARRY, "Haifisch-Welle!", HeroPose.KARATE),
    MUENZEN(Costume.GOLD, 3.4f, 1.3f, SuperFate.POP, "Goldregen!", HeroPose.JUBEL, HeroPose.DAB, spread = 0.6f),
    SPIEGEL(Costume.CHROM, 3.0f, 1.2f, SuperFate.OUT, "Spiegelblitz!", HeroPose.FLEX, HeroPose.JUBEL),
    DISCO(Costume.NEON, 3.6f, 1.5f, SuperFate.POP, "Laser-Disco!", HeroPose.DANCE, HeroPose.FLOSS, spread = 1.1f),
    FEUERWIRBEL(Costume.FEUER, 3.2f, 1.3f, SuperFate.OUT, "Feuerwirbel!", HeroPose.SPIN, heroX = 0.5f),
    FROST(Costume.EIS, 3.4f, 1.8f, SuperFate.POP, "Alles einfrieren!", HeroPose.WAVE, HeroPose.JUBEL, spread = 0.3f),
    FALLRUECKZIEHER(Costume.FUSSBALL, 3.2f, 0.95f, SuperFate.PUSH, "Fallrückzieher!", HeroPose.FALLRUECK, HeroPose.JUBEL, sweep = -1, sweepDur = 1.0f),
    PIROUETTE(Costume.BALLERINA, 3.4f, 1.8f, SuperFate.OUT, "Pirouette!", HeroPose.SPIN, heroX = 0.5f),
    NETZ(Costume.SPINNE, 3.6f, 2.1f, SuperFate.UP, Marken.RUF_NETZ, HeroPose.NETZ, HeroPose.JUBEL),
    GESCHENKE(Costume.WEIHNACHT, 3.4f, 1.5f, SuperFate.POP, "Ho ho ho! Geschenke-Regen!", HeroPose.JUBEL, HeroPose.WAVE, spread = 0.7f),
    REGENBOGEN(Costume.EINHORN, 3.4f, 1.0f, SuperFate.POP, "Regenbogen-Strahl!", HeroPose.WAVE, sweep = -1, sweepDur = 1.3f),
    FLEDERMAEUSE(Costume.FLEDERMAUS, 3.2f, 0.8f, SuperFate.PUSH, Marken.RUF_FLEDERMAEUSE, HeroPose.JUBEL, sweep = -1, sweepDur = 1.4f),
    FANGBALL(Costume.TRAINER, 3.6f, 1.4f, SuperFate.SUCK, Marken.RUF_FANGBALL, HeroPose.KARATE, HeroPose.JUBEL),
    SCHWERELOS(Costume.ASTRONAUT, 3.6f, 1.0f, SuperFate.FLOAT, "Schwerkraft aus!", HeroPose.FLY, spread = 0.5f),
    WURFSTERNE(Costume.NINJA, 3.2f, 0.9f, SuperFate.POP, "Ninja-Sterne!", HeroPose.KARATE, spread = 1.0f),
    BRUELLER(Costume.DINO, 3.2f, 1.1f, SuperFate.OUT, "Roaaaar!", HeroPose.STOMP, pitch = 0.6f),
    LASER(Costume.ROBOTER, 3.4f, 0.9f, SuperFate.POP, "Laserstrahl!", HeroPose.ROBOT, sweep = -1, sweepDur = 1.5f),
    RUNDUMSCHLAG(Costume.RITTER, 3.0f, 1.2f, SuperFate.OUT, "Rundumschlag!", HeroPose.BOX, HeroPose.SPIN, heroX = 0.6f),
    SEIFENBLASEN(Costume.MAGIER, 3.8f, 1.3f, SuperFate.FLOAT, "Simsalabim!", HeroPose.WAVE, HeroPose.JUBEL, spread = 0.6f),
    WASSER(Costume.FEUERWEHR, 3.4f, 0.8f, SuperFate.PUSH, "Wasser marsch!", HeroPose.KARATE, sweep = -1, sweepDur = 1.4f),
    SANDSTURM(Costume.PHARAO, 3.4f, 0.7f, SuperFate.PUSH, "Sandsturm!", HeroPose.WAVE, HeroPose.JUBEL, sweep = 1, sweepDur = 1.6f),
    EISLAWINE(Costume.EISCREME, 3.4f, 1.3f, SuperFate.POP, "Eiskugel-Lawine!", HeroPose.JUBEL, HeroPose.DANCE, spread = 0.6f),
    BLITZSCHNELL(Costume.BLITZ, 3.0f, 0.6f, SuperFate.POP, "Blitzschnell!", HeroPose.RUN, sweep = -1, sweepDur = 1.2f, heroX = 1.25f),
    RAKETE(Costume.PILOT, 3.4f, 1.2f, SuperFate.UP, "Raketenstart!", HeroPose.FLY, heroX = 0.6f),
    // 26.12.2026: die eigenen Figuren (in der Playstore-Version statt der Marken-Figuren oben)
    BUMM(Costume.BROCKI, 3.3f, 1.25f, SuperFate.UP, "Brocki Bumm!", HeroPose.HULA, HeroPose.STOMP),
    BLITZEBLANK(Costume.WHITE, 3.6f, 2.0f, SuperFate.OUT, "Blitzeblank!", HeroPose.WAVE, HeroPose.JUBEL, pitch = 0.7f),
    RAMMEN(Costume.NASHORN, 3.0f, 0.6f, SuperFate.PUSH, "Rumms!", HeroPose.HORN, sweep = -1, sweepDur = 1.5f, heroX = 1.25f),
    GEHEUL(Costume.WERWOLF, 3.4f, 1.3f, SuperFate.OUT, "Auuuuuu!", HeroPose.HEUL, HeroPose.HEUL, pitch = 0.85f),
    NACHTSCHWARM(Costume.ZAHNULA, 3.2f, 0.8f, SuperFate.PUSH, "Fledermaus-Schwarm!", HeroPose.JUBEL, sweep = -1, sweepDur = 1.4f, pitch = 0.85f),
    // 30.12.2026: sieben neue Kostüme
    SCHNEESTURM(Costume.SCHNEEMANN, 3.4f, 1.0f, SuperFate.POP, "Schneeball-Sturm!", HeroPose.BOX, HeroPose.JUBEL, spread = 1.0f),
    BAUCHRUTSCHER(Costume.PINGUIN, 3.0f, 0.6f, SuperFate.PUSH, "Bauchrutscher!", HeroPose.FLY, sweep = -1, sweepDur = 1.4f, heroX = 1.25f),
    FEUERPUSTER(Costume.DRACHE, 3.4f, 0.9f, SuperFate.PUSH, "Feuerpuster!", HeroPose.STOMP, HeroPose.JUBEL, sweep = -1, sweepDur = 1.4f, pitch = 0.8f),
    SUMMSCHWARM(Costume.BIENE, 3.2f, 0.8f, SuperFate.PUSH, "Summ-Schwarm!", HeroPose.FLY, HeroPose.JUBEL, sweep = -1, sweepDur = 1.4f),
    TRILLERPFEIFE(Costume.POLIZEI, 3.4f, 1.3f, SuperFate.OUT, "Halt, Polizei!", HeroPose.WAVE, HeroPose.JUBEL),
    LOEWENGEBRUELL(Costume.LOEWE, 3.2f, 1.1f, SuperFate.OUT, "Löwen-Gebrüll!", HeroPose.STOMP, HeroPose.FLEX, pitch = 0.7f),
    TURBORUNDE(Costume.RENNFAHRER, 3.4f, 0.9f, SuperFate.PUSH, "Turbo-Runde!", HeroPose.WAVE, HeroPose.JUBEL, sweep = -1, sweepDur = 1.2f, heroX = 0.8f);

    /** Welche Bewegung Bürsti zum Zeitpunkt [t] macht. */
    fun pose(t: Float): HeroPose = when (this) {
        SMASH -> if (t < 1f) before else after
        // Anlauf, dann Sprung mit Fallrückzieher, nach der Landung Jubel
        FALLRUECKZIEHER -> if (t < 0.35f) HeroPose.RUN else if (t < 1.85f) before else after
        else -> if (t < hit) before else after
    }

    /** Drehung des großen Bürsti in Grad (im Uhrzeigersinn): beim Fallrückzieher kippt er nach hinten, das Schussbein zeigt nach oben. */
    fun heroRotation(t: Float): Float = if (this == BAUCHRUTSCHER) -80f else if (this != FALLRUECKZIEHER) 0f else when {
        t < 0.45f -> 0f
        t < hit -> -100f * easeOut((t - 0.45f) / (hit - 0.45f))
        t < 1.3f -> -100f
        t < 1.8f -> -100f * (1f - (t - 1.3f) / 0.5f)
        else -> 0f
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
        WELLE -> { val x = waveFront(t, w) - w * 0.14f; Offset(x, waveSurface(x, t, w, h, u) + h * 0.43f) }
        // Rast von rechts nach links durchs Bild, genau an der Front
        BLITZSCHNELL -> Offset(if (t < hit) w * 1.3f else sweepFront(t, w), h * 0.98f)
        // Der Pinguin rutscht auf dem Bauch von rechts nach links übers Eis, genau an der Front
        BAUCHRUTSCHER -> Offset((if (t < hit) w * 1.3f else sweepFront(t, w)) + h * HeroHeight * 0.45f, h * 0.98f + h * HeroHeight * 0.3f)
        // Rumms stürmt mit gesenktem Horn von rechts nach links, das Horn genau an der Front
        RAMMEN -> Offset((if (t < hit) w * 1.3f else sweepFront(t, w)) + h * HeroHeight * 0.3f, h * 0.98f)
        // Steht kurz, dann hebt er ab wie eine Rakete
        RAKETE -> {
            val p = enterExit(t, total + 5f, w * heroX, w, h)
            val k = max(0f, t - (hit - 0.3f))
            Offset(p.x, p.y - k * k * h * 1.3f)
        }
        FALLRUECKZIEHER -> {
            // Springt hoch, liegt beim Schuss waagerecht in der Luft und landet wieder
            val p = enterExit(t, total, w * heroX, w, h)
            val k = ((t - 0.45f) / 1.35f).coerceIn(0f, 1f)
            Offset(p.x, p.y - sin(k * PI.toFloat()) * h * 0.22f)
        }
        else -> enterExit(t, total, w * heroX, w, h)
    }

    fun heroVisible(t: Float) = when (this) {
        WELLE -> t >= hit
        BLITZSCHNELL -> t >= hit && t < hit + sweepDur
        BAUCHRUTSCHER -> t >= hit && t < hit + sweepDur + 0.3f
        else -> true
    }

    /** Wo die Front gerade ist (nur mit [sweep]); nach links startet sie bei Bürsti. */
    fun sweepFront(t: Float, w: Float): Float {
        val k = (t - hit) / sweepDur
        return if (sweep > 0) -w * 0.15f + k * w * 1.3f
        else { val start = min(w * heroX, w * 1.1f); start - k * (start + w * 0.15f) }
    }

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

/** Bürstis erhobene Hand (Macht, Wurf, Strahl). */
fun superHand(game: BrushGame, w: Float, h: Float, u: Float): Offset {
    val m = game.superMove ?: return Offset.Zero
    val p = m.hero(game.superT, w, h, u)
    val hgt = h * SuperMove.HeroHeight
    return Offset(p.x + hgt * 0.2f, p.y - hgt * 0.78f)
}

/** Bürstis Kopf (Horn, Augen, Brüller). */
fun superHead(game: BrushGame, w: Float, h: Float, u: Float): Offset {
    val m = game.superMove ?: return Offset.Zero
    val p = m.hero(game.superT, w, h, u)
    val hgt = h * SuperMove.HeroHeight
    return Offset(p.x, p.y - hgt * 0.8f)
}

/** Wo der Fangball schwebt und die Monster einsaugt. */
fun ballSpot(w: Float, h: Float) = Offset(w * 0.45f, h * 0.3f)

/** Wackeln des Bildes nach dem Aufprall des Riesen (auch Brocki), Rumms und Dino-Brüller. */
fun superShake(game: BrushGame, u: Float): Offset {
    val m = game.superMove
    if (!game.superOn || (m != SuperMove.SMASH && m != SuperMove.BUMM && m != SuperMove.BRUELLER && m != SuperMove.RAMMEN && m != SuperMove.LOEWENGEBRUELL)) return Offset.Zero
    val k = (game.superT - m.hit) / if (m == SuperMove.BRUELLER || m == SuperMove.LOEWENGEBRUELL) 1.0f else 0.5f
    if (k < 0f || k > 1f) return Offset.Zero
    val a = (1f - k) * 1.4f * u
    return Offset(sin(game.superT * 90f) * a, cos(game.superT * 70f) * a)
}

/** Fade-In am Anfang und Fade-Out am Ende eines Moves (0 bis 1). */
private fun fade(t: Float, total: Float) = min(1f, t / 0.4f) * if (t > total - 0.4f) ((total - t) / 0.4f).coerceIn(0f, 1f) else 1f

/** Feste Pseudo-Zufallszahl 0 bis 1 für Teilchen Nummer [i] (bleibt jedes Bild gleich). */
private fun hash(i: Int, salt: Int = 0): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFF) / 65535f
}

private val Rainbow = listOf(0xFFFF3B30, 0xFFFF9500, 0xFFFFD23F, 0xFF4CD964, 0xFF5AC8FA, 0xFF5856D6, 0xFFB57BFF).map { Color(it) }

/** Was hinter den Monstern liegt: Abdunkeln, Bodenrisse, Wellen, Netz. */
fun DrawScope.drawSuperBack(game: BrushGame, u: Float) {
    val m = game.superMove ?: return
    if (!game.superOn) return
    val t = game.superT
    val w = size.width
    val h = size.height
    val a = fade(t, m.total)
    when (m) {
        SuperMove.SMASH -> {
            drawRect(Color(0xFF28781E), alpha = 0.22f * a)
            if (t > m.hit) drawCracks(t - m.hit, u)
        }
        SuperMove.MACHT -> {
            drawRect(Color(0xFF0A0014), alpha = 0.38f * a)
            drawVignette(Color(0xFFFF1432), 0.45f * a)
            if (t < m.hit) for (g in game.germs) if (g.held) glow(g, Color(0xFFFF283C))
        }
        SuperMove.WELLE -> if (t > m.hit) drawWave(t, u)
        SuperMove.MUENZEN -> drawVignette(Color(0xFFFFC700), 0.35f * a)
        SuperMove.SPIEGEL -> drawVignette(Color(0xFFD8E4F0), 0.5f * a)
        SuperMove.DISCO -> {
            drawRect(Color(0xFF14002A), alpha = 0.45f * a)
            drawDisco(t, u, a)
        }
        SuperMove.FEUERWIRBEL -> drawVignette(Color(0xFFFF5A00), 0.5f * a)
        SuperMove.FROST -> {
            drawRect(Color(0xFF9AD8FF), alpha = 0.25f * a)
            drawVignette(Color.White, 0.6f * a * min(1f, t / 1.0f))
        }
        SuperMove.PIROUETTE -> drawVignette(Color(0xFFFF8FC8), 0.4f * a)
        SuperMove.NETZ -> drawWeb(t, m.hit, u, a)
        SuperMove.GESCHENKE -> drawVignette(Color(0xFFE0262F), 0.3f * a)
        SuperMove.REGENBOGEN -> drawVignette(Color(0xFFFFB3F0), 0.4f * a)
        SuperMove.FLEDERMAEUSE -> {
            drawRect(Color(0xFF0C0A20), alpha = 0.45f * a)
            // Vollmond oben links
            drawCircle(Color(0xFFFFF4C2), 7f * u, Offset(w * 0.14f, h * 0.18f), alpha = 0.9f * a)
        }
        SuperMove.FANGBALL -> if (t > 1.0f && t < 2.3f) {
            // Lichtkegel, der die Monster in den Ball zieht
            val c = ballSpot(w, h)
            val k = ((t - 1.0f) / 0.2f).coerceAtMost(1f) * ((2.3f - t) / 0.3f).coerceIn(0f, 1f)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.7f * k), Color(0x00FFFFFF)), c, w * 0.45f), w * 0.45f, c)
        }
        SuperMove.BUMM -> {
            drawRect(Color(0xFF5A6070), alpha = 0.22f * a)
            if (t > m.hit) drawCracks(t - m.hit, u)
        }
        SuperMove.BLITZEBLANK -> {
            // White Bürsti: helles, kühles Glitzern
            drawRect(Color(0xFFBFF4FF), alpha = 0.22f * a)
            drawVignette(Color(0xFF6FE0FF), 0.4f * a)
            if (t < m.hit) for (g in game.germs) if (g.held) glow(g, Color(0xFF8FE8FF))
        }
        SuperMove.RAMMEN -> drawRect(Color(0xFFC9A56A), alpha = 0.18f * a)
        SuperMove.NACHTSCHWARM -> {
            // Graf Zahnula: Mitternacht, dunkles Lila und ein Vollmond oben links
            drawRect(Color(0xFF1A0E2A), alpha = 0.42f * a)
            drawCircle(Color(0xFFFFF4C2), 7f * u, Offset(w * 0.14f, h * 0.18f), alpha = 0.9f * a)
        }
        SuperMove.GEHEUL -> {
            // Werwolf Wuffi: Nacht mit großem Vollmond, zu dem er hochheult
            drawRect(Color(0xFF0C1430), alpha = 0.45f * a)
            drawCircle(Color(0xFFFFF4C2), 11f * u, Offset(w * 0.2f, h * 0.2f), alpha = 0.95f * a)
            drawCircle(Color(0xFFEDE0A8), 2f * u, Offset(w * 0.2f - 3f * u, h * 0.2f - 2f * u), alpha = 0.8f * a)
            drawCircle(Color(0xFFEDE0A8), 1.4f * u, Offset(w * 0.2f + 4f * u, h * 0.2f + 3f * u), alpha = 0.8f * a)
        }
        SuperMove.SCHWERELOS -> {
            drawRect(Color(0xFF050A28), alpha = 0.55f * a)
            for (i in 0 until 40) {
                val tw = 0.5f + 0.5f * sin(t * 4f + i)
                drawCircle(Color.White, (0.2f + hash(i, 3) * 0.35f) * u, Offset(hash(i, 1) * w, hash(i, 2) * h), alpha = a * tw)
            }
        }
        SuperMove.WURFSTERNE -> drawRect(Color(0xFF1A1030), alpha = 0.3f * a)
        SuperMove.BRUELLER -> drawRect(Color(0xFF2E6B1E), alpha = 0.2f * a)
        SuperMove.LASER -> drawRect(Color(0xFF100018), alpha = 0.35f * a)
        SuperMove.RUNDUMSCHLAG -> drawVignette(Color(0xFFB0C4DE), 0.45f * a)
        SuperMove.SEIFENBLASEN -> drawVignette(Color(0xFF8A5CFF), 0.45f * a)
        SuperMove.WASSER -> drawVignette(Color(0xFF3AA0FF), 0.35f * a)
        SuperMove.SANDSTURM -> if (t > m.hit) {
            // Sandwolke hinter der Front, die nach rechts zieht
            val f = m.sweepFront(t, w)
            val fa = if (t > m.hit + m.sweepDur) (1f - (t - m.hit - m.sweepDur) / 0.6f).coerceIn(0f, 1f) else 1f
            drawRect(
                Brush.horizontalGradient(0f to Color(0x99D2A04B), 0.85f to Color(0xB3E6BE6E), 1f to Color(0x00E6BE6E), startX = f - w * 1.2f, endX = f),
                alpha = fa,
            )
        }
        SuperMove.EISLAWINE -> drawVignette(Color(0xFFFFB3D9), 0.4f * a)
        SuperMove.BLITZSCHNELL -> drawRect(Color(0xFF101030), alpha = 0.3f * a)
        SuperMove.RAKETE -> drawVignette(Color(0xFFFF8A00), 0.3f * a)
        SuperMove.FALLRUECKZIEHER -> drawVignette(Color(0xFF4CD964), 0.3f * a)
        SuperMove.SCHNEESTURM -> {
            // Winterhimmel mit dichtem Schneetreiben
            drawRect(Color(0xFF9FC8F0), alpha = 0.28f * a)
            drawVignette(Color.White, 0.55f * a)
            for (i in 0 until 50) {
                val x = (hash(i) * w + t * (20f + hash(i, 2) * 30f) * u) % w
                val y = (hash(i, 1) * h + t * (12f + hash(i, 3) * 14f) * u) % h
                drawCircle(Color.White, (0.4f + hash(i, 4) * 0.8f) * u, Offset(x, y), alpha = 0.85f * a)
            }
        }
        SuperMove.BAUCHRUTSCHER -> {
            // Eisfläche unten, glänzend
            drawRect(Color(0xFFBFE8FF), alpha = 0.22f * a)
            drawRect(Brush.verticalGradient(0f to Color(0x00DFF4FF), 1f to Color(0xCCDFF4FF), startY = h * 0.7f, endY = h), alpha = a)
        }
        SuperMove.FEUERPUSTER -> drawVignette(Color(0xFFFF4A00), 0.45f * a)
        SuperMove.SUMMSCHWARM -> drawVignette(Color(0xFFFFC928), 0.4f * a)
        SuperMove.TRILLERPFEIFE -> {
            // Blaulicht: links blau, rechts rot, im Wechsel
            val on = (t * 4f).toInt() % 2 == 0
            drawRect(
                Brush.horizontalGradient(0f to Color(0xFF1E5BFF).copy(alpha = if (on) 0.45f else 0.1f), 0.5f to Color(0x00000000), 1f to Color(0xFFFF2030).copy(alpha = if (on) 0.1f else 0.45f)),
                alpha = a,
            )
        }
        SuperMove.LOEWENGEBRUELL -> drawRect(Color(0xFFC88A2A), alpha = 0.22f * a)
        SuperMove.TURBORUNDE -> {
            drawRect(Color(0xFF2A2B33), alpha = 0.25f * a)
            // Rennstrecke unten mit Zielflaggen-Karos am Rand
            val top = h * 0.84f
            drawRect(Color(0xFF3A3B44), Offset(0f, top), Size(w, h - top), alpha = 0.8f * a)
            val s = 2.4f * u
            var x = 0f
            var k = 0
            while (x < w) {
                drawRect(if (k % 2 == 0) Color.White else M.Ink, Offset(x, top), Size(s, s), alpha = a)
                drawRect(if (k % 2 == 0) M.Ink else Color.White, Offset(x, top + s), Size(s, s), alpha = a)
                x += s; k++
            }
        }
    }
}

/** Was vor den Monstern liegt. [word] setzt ein Comic-Wort (Umriss, Füllung) in der Farbe. */
fun DrawScope.drawSuperFront(game: BrushGame, u: Float, word: (String, Color) -> Pair<TextLayoutResult, TextLayoutResult>) {
    val m = game.superMove ?: return
    if (!game.superOn) return
    val t = game.superT
    val w = size.width
    val h = size.height
    val since = t - m.hit
    when (m) {
        SuperMove.SMASH -> if (since > 0f) {
            if (since < 0.2f) drawRect(Color.White, alpha = 0.55f * (1f - since / 0.2f))
            drawGroundRings(since, u, Color(0xFFA0F078))
            drawDust(since, u)
            if (since < 1.4f) drawComicWord(word("SMASH!", Color(0xFF7BDC5A)), Offset(w * 0.5f, h * 0.24f), since, u)
        }
        SuperMove.MACHT -> {
            val hand = superHand(game, w, h, u)
            if (t > 0.45f && since < 0f) for (g in game.germs) if (g.held) drawZap(hand, Offset(g.x, g.y), t, g.ph, u, Color(0xFFFF3246))
            if (since > 0f) ring(hand, since / 0.7f, w * 0.7f, u, Color(0xFFFF3C50))
        }
        SuperMove.WELLE -> Unit
        SuperMove.MUENZEN -> {
            // Goldmünzen regnen herab und drehen sich
            for (i in 0 until 26) {
                val start = 0.3f + hash(i) * 1.2f
                val k = (t - start) / 1.1f
                if (k < 0f || k > 1f) continue
                val x = hash(i, 1) * w
                val y = -4f * u + k * (h + 8f * u)
                val flip = abs(cos(t * 9f + i))
                drawOval(Color(0xFFB8860B), Offset(x - 2.2f * u * flip, y - 2.2f * u + 0.4f * u), Size(4.4f * u * flip + 1f, 4.4f * u))
                drawOval(Color(0xFFFFD23F), Offset(x - 2.2f * u * flip, y - 2.2f * u), Size(4.4f * u * flip + 1f, 4.4f * u))
                if (flip > 0.5f) drawCircle(Color(0xFFFFF0A0), 0.7f * u, Offset(x - 0.6f * u, y - 0.6f * u))
            }
            if (since > 0f && since < 1.3f) drawComicWord(word("KLING!", Color(0xFFFFD23F)), Offset(w * 0.45f, h * 0.22f), since, u)
        }
        SuperMove.SPIEGEL -> {
            val c = superHand(game, w, h, u).let { Offset(it.x - h * 0.12f, it.y + h * 0.1f) }
            // Silberne Strahlen von der Brust, beim Treffer ein heller Blitz
            val k = (t / m.hit).coerceAtMost(1f)
            for (i in 0 until 16) {
                val ang = i / 16f * TAU + t * 0.8f
                val len = w * (0.15f + 0.55f * k) * (0.7f + 0.3f * hash(i))
                drawLine(Color.White, c, c + Offset(cos(ang) * len, sin(ang) * len), (0.4f + 0.6f * hash(i, 2)) * u, alpha = 0.6f * fade(t, m.total))
            }
            if (since > 0f && since < 0.35f) drawRect(Color.White, alpha = 0.85f * (1f - since / 0.35f))
            if (since > 0f) ring(c, since / 0.6f, w * 0.8f, u, Color(0xFFE0F0FF))
        }
        SuperMove.DISCO -> Unit
        SuperMove.FEUERWIRBEL -> {
            val c = m.hero(t, w, h, u) - Offset(0f, h * 0.3f)
            // Flammen-Spirale um Bürsti, wächst bis zum Treffer, dann fliegt sie auseinander
            val grow = (t / m.hit).coerceAtMost(1f)
            val burst = max(0f, since) / 0.8f
            for (i in 0 until 36) {
                val ang = i / 36f * TAU * 2f + t * 7f
                val r = (h * 0.12f + i * h * 0.008f) * grow + burst * w * 0.6f
                val p = c + Offset(cos(ang) * r, sin(ang) * r * 0.7f)
                val al = fade(t, m.total) * (1f - burst).coerceIn(0f, 1f)
                drawCircle(Color(0xFFFF3B00), (2.4f - i * 0.03f) * u, p, alpha = 0.8f * al)
                drawCircle(Color(0xFFFFD23F), (1.2f - i * 0.015f) * u, p, alpha = al)
            }
        }
        SuperMove.FROST -> {
            // Eisblöcke um jedes Monster, die beim Treffer zerspringen
            if (t > 0.5f) for (g in game.germs) if (g.held) {
                val k = ((t - 0.5f) / 0.6f).coerceAtMost(1f)
                val s = g.size * g.z * 1.15f * k
                drawRoundRect(Color(0xFFCFF0FF), Offset(g.x - s / 2, g.y - s / 2), Size(s, s), CornerRadius(s * 0.15f), alpha = 0.55f)
                drawRoundRect(Color.White, Offset(g.x - s / 2, g.y - s / 2), Size(s, s), CornerRadius(s * 0.15f), alpha = 0.9f, style = Stroke(0.4f * u))
                drawLine(Color.White, Offset(g.x - s * 0.3f, g.y - s * 0.35f), Offset(g.x - s * 0.1f, g.y - s * 0.15f), 0.5f * u, alpha = 0.9f)
            }
            for (i in 0 until 10) drawSparkle(Offset(hash(i) * w, hash(i, 1) * h), (1.5f + 1.5f * abs(sin(t * 3f + i))) * u * fade(t, m.total), Color.White)
        }
        SuperMove.FALLRUECKZIEHER -> if (since > 0f && since < m.sweepDur) {
            // Der Ball fliegt vom Fuß nach links durchs Bild, mit Speed-Streifen
            // Startet oben am Schussfuß (er liegt waagerecht, das Bein zeigt nach oben) und fliegt über seinen Kopf nach links
            val x = m.sweepFront(t, w)
            val k = since / m.sweepDur
            val foot = m.hero(m.hit, w, h, u).y - h * SuperMove.HeroHeight * 0.75f
            val y = foot + (h * 0.45f - foot) * k - sin(k * PI.toFloat()) * h * 0.12f
            for (j in 1..4) drawLine(Color.White, Offset(x + 3f * u + j * 2.5f * u, y - 2f * u + j * u), Offset(x + 10f * u + j * 4f * u, y - 2f * u + j * u), 0.6f * u, alpha = 0.7f)
            drawBall(Offset(x, y), 5f * u, since * -900f, u)
        }
        SuperMove.PIROUETTE -> {
            val c = m.hero(t, w, h, u) - Offset(0f, h * 0.3f)
            val grow = (t / m.hit).coerceAtMost(1f)
            val burst = max(0f, since) / 0.9f
            // Wirbelwind: rosa Bögen, die sich um sie drehen
            for (i in 0 until 9) {
                val r = (h * 0.15f + i * h * 0.04f) * grow + burst * w * 0.5f
                val al = fade(t, m.total) * (1f - burst).coerceIn(0f, 1f)
                drawArc(
                    if (i % 2 == 0) Color(0xFFFF8FC8) else Color.White, t * 540f + i * 40f, 120f, false,
                    Offset(c.x - r, c.y - r * 0.5f), Size(2 * r, r), alpha = 0.85f * al, style = Stroke(0.8f * u, cap = StrokeCap.Round),
                )
            }
        }
        SuperMove.NETZ -> {
            // Aus der ausgestreckten Hand (der Arm zeigt nach links zum Netz)
            val hand = m.hero(t, w, h, u).let { Offset(it.x - h * SuperMove.HeroHeight * 0.28f, it.y - h * SuperMove.HeroHeight * 0.52f) }
            // Netzfäden schießen aus der Hand
            if (t > 0.3f && t < 1.3f) for (i in 0 until 5) {
                val k = (((t - 0.3f) % 0.5f) / 0.25f).coerceAtMost(1f)  // ein Schuss alle halbe Sekunde
                drawLine(Color.White, hand, hand + (Offset(w * 0.45f, h * 0.4f) - hand) * k + Offset((i - 2) * 6f * u * k, (i - 2) * 3f * u * k), 0.35f * u, alpha = 0.9f)
            }
        }
        SuperMove.GESCHENKE -> {
            for (i in 0 until 16) {
                val start = 0.3f + hash(i) * 1.0f
                val k = (t - start) / 1.3f
                if (k < 0f || k > 1f) continue
                val c = Offset(hash(i, 1) * w, -6f * u + k * (h + 12f * u))
                drawPresent(c, (3.5f + hash(i, 2) * 2f) * u, sin(t * 3f + i) * 25f, Rainbow[i % Rainbow.size], u)
            }
        }
        SuperMove.REGENBOGEN -> if (since > 0f) {
            val head = superHead(game, w, h, u) + Offset(-h * 0.02f, 0f)
            val f = m.sweepFront(t, w)
            val al = if (since > m.sweepDur) (1f - (since - m.sweepDur) / 0.5f).coerceIn(0f, 1f) else 1f
            // Regenbogenstrahl aus dem Horn, quer durchs Bild bis zur Front
            val band = 1.4f * u
            Rainbow.forEachIndexed { i, c ->
                val y = head.y + (i - 3) * band + sin(t * 8f + i) * 0.3f * u
                drawLine(c, Offset(head.x, y), Offset(f, y + (f - head.x) * 0.25f), band * 1.1f, alpha = 0.9f * al)
            }
            for (i in 0 until 6) drawSparkle(Offset(f + (hash(i) - 0.5f) * 8f * u, head.y + (f - head.x) * 0.25f + (hash(i, 1) - 0.5f) * 10f * u), 2.2f * u * al, Color.White)
        }
        SuperMove.FLEDERMAEUSE -> if (since > -0.3f) {
            val f = m.sweepFront(t, w)
            for (i in 0 until 26) {
                val x = f + (hash(i) - 0.2f) * w * 0.35f
                val y = h * (0.08f + 0.84f * hash(i, 1)) + sin(t * 9f + i) * 2f * u
                drawBat(Offset(x, y), (2.5f + hash(i, 2) * 2f) * u, sin(t * 30f + i * 1.7f))
            }
        }
        SuperMove.FANGBALL -> drawCatchBall(game, t, w, h, u)
        SuperMove.BUMM -> if (since > 0f) {
            if (since < 0.2f) drawRect(Color.White, alpha = 0.55f * (1f - since / 0.2f))
            drawGroundRings(since, u, Color(0xFF9FE8FF))
            drawDust(since, u)
            if (since < 1.4f) drawComicWord(word("BUMM!", Color(0xFF6FD3FF)), Offset(w * 0.5f, h * 0.24f), since, u)
        }
        SuperMove.BLITZEBLANK -> {
            val hand = superHand(game, w, h, u)
            if (t > 0.45f && since < 0f) for (g in game.germs) if (g.held) drawZap(hand, Offset(g.x, g.y), t, g.ph, u, Color(0xFF6FE0FF))
            if (since > 0f) ring(hand, since / 0.7f, w * 0.7f, u, Color(0xFFFFFFFF))
            if (since > 0f && since < 1.4f) drawComicWord(word("BLITZEBLANK!", Color(0xFF6FE0FF)), Offset(w * 0.5f, h * 0.24f), since, u)
        }
        SuperMove.RAMMEN -> {
            // Rumms stürmt mit dem Horn voran durchs Bild, hinter ihm eine Staubwolke; das Horn schleudert die Monster weg
            if (since > -0.3f && since < m.sweepDur + 0.4f) {
                val f = m.sweepFront(t, w)
                val al = if (since > m.sweepDur) (1f - (since - m.sweepDur) / 0.4f).coerceIn(0f, 1f) else 1f
                for (i in 0 until 22) {
                    val x = f + hash(i) * w * 0.22f
                    val y = h * (0.15f + 0.8f * hash(i, 1)) + sin(t * 7f + i) * u
                    drawCircle(Color(0xFFD9C29A), (3f + hash(i, 2) * 4f) * u, Offset(x, y), alpha = 0.55f * al)
                }
            }
            if (since > 0f && since < 1.4f) drawComicWord(word("RUMMS!", Color(0xFFE0262F)), Offset(w * 0.5f, h * 0.24f), since, u)
        }
        SuperMove.GEHEUL -> {
            // Schallwellen aus Wuffis Schnauze, die alle Monster wegpusten
            val mouth = m.hero(t, w, h, u).let { Offset(it.x, it.y - h * SuperMove.HeroHeight * 0.86f) }
            if (t > m.hit - 0.4f) for (r in 0 until 4) {
                val k = ((t - m.hit + 0.4f - r * 0.25f) / 1.1f)
                if (k in 0f..1f) ring(mouth, k, w * 0.8f, u, Color(0xFFFFF4C2))
            }
            if (since > 0f && since < 1.4f) drawComicWord(word("AUUUU!", Color(0xFFFFD23F)), Offset(w * 0.5f, h * 0.24f), since, u)
        }
        SuperMove.NACHTSCHWARM -> if (since > -0.3f) {
            val f = m.sweepFront(t, w)
            for (i in 0 until 26) {
                val x = f + (hash(i) - 0.2f) * w * 0.35f
                val y = h * (0.08f + 0.84f * hash(i, 1)) + sin(t * 9f + i) * 2f * u
                drawCuteBat(Offset(x, y), (2.5f + hash(i, 2) * 2f) * u, sin(t * 30f + i * 1.7f))
            }
        }
        SuperMove.SCHWERELOS -> if (since > 0f && since < 1.4f) drawComicWord(word("SCHWEBEN!", Color(0xFF5AC8FA)), Offset(w * 0.45f, h * 0.2f), since, u)
        SuperMove.WURFSTERNE -> {
            val hand = superHand(game, w, h, u)
            // Jeder Wurfstern fliegt zu seinem Monster und trifft es genau, wenn es zerplatzt
            for (g in game.germs) if (g.held) {
                val k = 1f - (m.hit + g.delay - t) / 0.35f
                if (k < 0f || k > 1f) continue
                val p = hand + (Offset(g.x, g.y) - hand) * k
                drawShuriken(p, 2.2f * u, t * 1400f)
            }
        }
        SuperMove.BRUELLER -> {
            val mouth = superHead(game, w, h, u) + Offset(-h * 0.04f, h * 0.06f)
            if (since > 0f) {
                for (j in 0 until 4) {
                    val k = (since - j * 0.15f) / 0.9f
                    if (k < 0f || k > 1f) continue
                    val r = k * w * 0.9f
                    drawArc(Color.White, 120f, 120f, false, Offset(mouth.x - r, mouth.y - r), Size(2 * r, 2 * r), alpha = 1f - k, style = Stroke(1.6f * u * (1f - k) + 0.2f * u))
                }
                if (since < 1.4f) drawComicWord(word("ROAAAR!", Color(0xFFFF7A5C)), Offset(w * 0.4f, h * 0.24f), since, u)
            }
        }
        SuperMove.LASER -> if (since > 0f && since < m.sweepDur) {
            val eye = superHead(game, w, h, u)
            val f = m.sweepFront(t, w)
            val tgt = Offset(f, h * (0.45f + 0.35f * sin(since * 9f)))
            drawLine(Color(0xFFFF2040), eye, tgt, 2.4f * u, alpha = 0.35f)
            drawLine(Color(0xFFFF4060), eye, tgt, 1.0f * u)
            drawLine(Color.White, eye, tgt, 0.35f * u)
            // Abtast-Linie von oben bis unten
            drawLine(Color(0xFFFF4060), Offset(f, 0f), Offset(f, h), 0.4f * u, alpha = 0.6f)
            drawCircle(Color.White, 1.6f * u, tgt)
        }
        SuperMove.RUNDUMSCHLAG -> {
            val c = m.hero(t, w, h, u) - Offset(0f, h * 0.28f)
            if (since > 0f && since < 0.7f) {
                // Weiße Schwert-Sichel einmal rundherum
                val k = since / 0.7f
                val r = h * 0.25f + k * w * 0.6f
                drawArc(Color.White, k * 360f - 90f, 200f, false, Offset(c.x - r, c.y - r * 0.6f), Size(2 * r, 1.2f * r), alpha = 1f - k, style = Stroke(3f * u * (1f - k) + 0.3f * u, cap = StrokeCap.Round))
                drawArc(Color(0xFF9FD3FF), k * 360f - 90f, 200f, false, Offset(c.x - r * 0.95f, c.y - r * 0.57f), Size(1.9f * r, 1.14f * r), alpha = 0.7f * (1f - k), style = Stroke(1f * u, cap = StrokeCap.Round))
            }
            if (since > 0f && since < 1.3f) drawComicWord(word("ZACK!", Color(0xFFDDE8F5)), Offset(w * 0.3f, h * 0.22f), since, u)
        }
        SuperMove.SEIFENBLASEN -> {
            for (g in game.germs) if ((g.held && t > 0.6f) || g.floating) {
                val r = g.size * g.z * 0.72f * if (g.held) ((t - 0.6f) / 0.4f).coerceAtMost(1f) else 1f
                drawBubble(Offset(g.x, g.y), r, u)
            }
            val hand = superHand(game, w, h, u)
            for (i in 0 until 8) drawSparkle(hand + Offset(cos(t * 6f + i) * 4f * u, sin(t * 6f + i) * 4f * u), 1.5f * u * fade(t, m.total), Color(0xFFFFE27A))
        }
        SuperMove.WASSER -> if (since > 0f && since < m.sweepDur + 0.2f) {
            val hand = superHand(game, w, h, u) + Offset(-h * 0.25f, h * 0.2f)
            val f = m.sweepFront(t, w).coerceAtLeast(-w * 0.1f)
            val tgt = Offset(f, h * (0.5f + 0.25f * sin(since * 6f)))
            val ctrl = Offset((hand.x + tgt.x) / 2, min(hand.y, tgt.y) - h * 0.12f)
            val jet = Path().apply { moveTo(hand.x, hand.y); quadraticBezierTo(ctrl.x, ctrl.y, tgt.x, tgt.y) }
            drawPath(jet, Color(0xFF3AA0FF), style = Stroke(3.2f * u, cap = StrokeCap.Round))
            drawPath(jet, Color.White, alpha = 0.8f, style = Stroke(1.0f * u, cap = StrokeCap.Round))
            for (i in 0 until 10) drawCircle(Color(0xFFBFE4FF), (0.6f + hash(i) * 0.8f) * u, tgt + Offset((hash(i, 1) - 0.5f) * 8f * u, (hash(i, 2) - 0.5f) * 8f * u + sin(t * 20f + i) * u))
        }
        SuperMove.SANDSTURM -> if (since > 0f && since < m.sweepDur + 0.4f) {
            val f = m.sweepFront(t, w)
            for (i in 0 until 60) {
                val x = f - hash(i) * w * 0.9f + ((t * 900f + i * 37f) % (w * 0.3f))
                val y = hash(i, 1) * h
                drawLine(Color(0xFFF3D69A), Offset(x, y), Offset(x + 3f * u, y + 0.3f * u), (0.3f + hash(i, 2) * 0.4f) * u, alpha = 0.8f)
            }
        }
        SuperMove.EISLAWINE -> {
            // Bunte Eiskugeln purzeln von oben und hüpfen am Boden
            for (i in 0 until 18) {
                val start = 0.3f + hash(i) * 1.1f
                val k = t - start
                if (k < 0f || k > 2f) continue
                val x = hash(i, 1) * w + k * (hash(i, 2) - 0.5f) * 20f * u
                val fall = 4f * u + k * k * h * 1.6f
                val y = if (fall < h * 0.92f) -4f * u + fall else h * 0.92f - abs(sin((k - sqrt(h * 0.96f / (h * 1.6f))) * 7f)) * 8f * u * (2f - k)
                val col = listOf(Color(0xFFFFB3D9), Color(0xFFFFF4C2), Color(0xFF8B5A3C), Color(0xFFB5F2C2), Color(0xFFCDB4FF))[i % 5]
                drawCircle(col, 3.2f * u, Offset(x, y))
                drawCircle(Color.White, 0.9f * u, Offset(x - u, y - u), alpha = 0.7f)
                drawCircle(M.Ink, 3.2f * u, Offset(x, y), style = Stroke(0.3f * u), alpha = 0.6f)
            }
        }
        SuperMove.BLITZSCHNELL -> if (since > 0f) {
            val p = m.hero(t, w, h, u)
            // Gelbe Speed-Streifen hinter ihm und Blitze bei jedem getroffenen Monster
            if (since < m.sweepDur) for (j in 0 until 6) {
                val y = p.y - h * (0.1f + j * 0.08f)
                drawLine(Color(0xFFFFD23F), Offset(p.x + h * 0.15f, y), Offset(p.x + h * 0.15f + w * (0.2f + hash(j) * 0.3f), y), (0.6f + hash(j, 1)) * u, alpha = 0.85f)
            }
            for (s in game.splats) if (s.age < 0.3f) drawBolt(Offset(s.x, s.y - 8f * u), Offset(s.x, s.y), u, 1f - s.age / 0.3f)
        }
        SuperMove.RAKETE -> {
            val p = m.hero(t, w, h, u)
            if (since > -0.3f) {
                // Feuerstrahl und Rauchwolken unter den Füßen
                val flame = Path().apply {
                    moveTo(p.x - 3f * u, p.y - u)
                    lineTo(p.x, p.y + (8f + 3f * sin(t * 40f)) * u)
                    lineTo(p.x + 3f * u, p.y - u)
                    close()
                }
                drawPath(flame, Color(0xFFFF7A00))
                drawPath(flame, Color(0xFFFFD23F), alpha = 0.8f)
                for (i in 0 until 14) {
                    val k = ((t * 1.5f + hash(i)) % 1f)
                    val sx = p.x + (hash(i, 1) - 0.5f) * 30f * u * k
                    val sy = min(h * 0.97f, p.y + 6f * u + k * 10f * u)
                    drawCircle(Color(0xFFEDEDED), (2f + k * 4f) * u, Offset(sx, sy), alpha = 0.7f * (1f - k))
                }
            }
            if (since > 0f && since < 1.4f) drawComicWord(word("WUSCH!", Color(0xFFFFB627)), Offset(w * 0.4f, h * 0.24f), since, u)
        }
        SuperMove.SCHNEESTURM -> {
            val hand = superHand(game, w, h, u)
            // Jeder Schneeball fliegt im Bogen zu seinem Monster und trifft es genau, wenn es zerplatzt
            for (g in game.germs) if (g.held) {
                val k = 1f - (m.hit + g.delay - t) / 0.45f
                if (k < 0f || k > 1f) continue
                val p = hand + (Offset(g.x, g.y) - hand) * k - Offset(0f, sin(k * PI.toFloat()) * h * 0.12f)
                drawCircle(Color.White, 2.4f * u, p)
                drawCircle(Color(0xFFCFE4F7), 2.4f * u, p, style = Stroke(0.35f * u))
            }
            for (s in game.splats) if (s.age < 0.35f) for (j in 0 until 6) {
                val ang = j / 6f * TAU
                drawCircle(Color.White, (1.1f - s.age * 2f).coerceAtLeast(0.2f) * u, Offset(s.x + cos(ang) * s.age * 18f * u, s.y + sin(ang) * s.age * 18f * u))
            }
            if (since > 0f && since < 1.4f) drawComicWord(word("PLATSCH!", Color(0xFFBFE4FF)), Offset(w * 0.4f, h * 0.22f), since, u)
        }
        SuperMove.BAUCHRUTSCHER -> {
            if (since > 0f && since < m.sweepDur + 0.3f) {
                // Eis-Splitter und Glitzer hinter dem rutschenden Pinguin
                val f = m.sweepFront(t, w)
                for (i in 0 until 16) {
                    val x = f + h * 0.3f + hash(i) * w * 0.25f
                    val y = h * (0.9f + 0.07f * hash(i, 1)) - abs(sin(t * 8f + i)) * 3f * u
                    drawCircle(Color.White, (0.5f + hash(i, 2)) * u, Offset(x, y), alpha = 0.8f)
                }
                for (i in 0 until 5) drawSparkle(Offset(f + h * 0.35f + hash(i, 5) * w * 0.2f, h * (0.82f + 0.1f * hash(i, 6))), 1.6f * u, Color.White)
            }
            if (since > 0f && since < 1.4f) drawComicWord(word("RUTSCH!", Color(0xFF5AC8FA)), Offset(w * 0.5f, h * 0.24f), since, u)
        }
        SuperMove.FEUERPUSTER -> if (since > 0f && since < m.sweepDur + 0.3f) {
            // Feuerstrahl aus dem Drachenmaul bis zur Front, flackernd
            val mouth = superHead(game, w, h, u) + Offset(-h * 0.03f, h * 0.05f)
            val f = m.sweepFront(t, w).coerceAtLeast(-w * 0.1f)
            val al = if (since > m.sweepDur) (1f - (since - m.sweepDur) / 0.3f).coerceIn(0f, 1f) else 1f
            for (i in 0 until 40) {
                val k = i / 39f
                val x = mouth.x + (f - mouth.x) * k
                val y = mouth.y + (h * 0.5f - mouth.y) * k * 0.6f + sin(t * 30f + i) * 2.5f * u * k
                val r = (1.5f + 6f * k) * u * (0.8f + 0.4f * hash(i, (t * 20f).toInt()))
                drawCircle(Color(0xFFFF3B00), r, Offset(x, y), alpha = 0.55f * al)
                drawCircle(Color(0xFFFFB020), r * 0.6f, Offset(x, y), alpha = 0.8f * al)
                drawCircle(Color(0xFFFFF2A0), r * 0.25f, Offset(x, y), alpha = al)
            }
            if (since < 1.4f) drawComicWord(word("FAUCH!", Color(0xFFFF7A00)), Offset(w * 0.45f, h * 0.22f), since, u)
        }
        SuperMove.SUMMSCHWARM -> if (since > -0.3f) {
            val f = m.sweepFront(t, w)
            for (i in 0 until 28) {
                val x = f + (hash(i) - 0.2f) * w * 0.35f
                val y = h * (0.08f + 0.84f * hash(i, 1)) + sin(t * 11f + i) * 2.5f * u
                drawBee(Offset(x, y), (1.8f + hash(i, 2) * 1.4f) * u, sin(t * 60f + i * 1.3f))
            }
            if (since > 0f && since < 1.4f) drawComicWord(word("SUMMM!", Color(0xFFFFC928)), Offset(w * 0.5f, h * 0.22f), since, u)
        }
        SuperMove.TRILLERPFEIFE -> {
            // Pfiff-Wellen aus der Trillerpfeife, dann werden alle Monster weggeschleudert
            val mouth = superHead(game, w, h, u) + Offset(0f, h * 0.05f)
            if (t > m.hit - 0.5f) for (r in 0 until 4) {
                val k = (t - m.hit + 0.5f - r * 0.2f) / 1.0f
                if (k in 0f..1f) ring(mouth, k, w * 0.8f, u, if (r % 2 == 0) Color(0xFF5AA8FF) else Color(0xFFFF5060))
            }
            if (since > 0f && since < 1.4f) drawComicWord(word("TRIIILL!", Color(0xFF5AA8FF)), Offset(w * 0.45f, h * 0.22f), since, u)
        }
        SuperMove.LOEWENGEBRUELL -> {
            val mouth = superHead(game, w, h, u) + Offset(-h * 0.02f, h * 0.06f)
            if (since > 0f) {
                for (j in 0 until 5) {
                    val k = (since - j * 0.13f) / 0.9f
                    if (k < 0f || k > 1f) continue
                    val r = k * w * 0.9f
                    drawArc(Color(0xFFFFE2A8), 110f, 140f, false, Offset(mouth.x - r, mouth.y - r), Size(2 * r, 2 * r), alpha = 1f - k, style = Stroke(1.8f * u * (1f - k) + 0.2f * u))
                }
                if (since < 1.4f) drawComicWord(word("BRÜLL!", Color(0xFFFFB627)), Offset(w * 0.4f, h * 0.24f), since, u)
            }
        }
        SuperMove.TURBORUNDE -> {
            // Ein roter Rennwagen braust von rechts nach links und schiebt alle Monster weg
            if (since > -0.2f && since < m.sweepDur + 0.4f) {
                val f = m.sweepFront(t, w)
                val y = h * 0.86f
                for (j in 0 until 5) {
                    val sy = y - (1f + j * 1.6f) * u
                    drawLine(Color.White, Offset(f + 24f * u, sy), Offset(f + (34f + hash(j) * 30f) * u, sy), 0.5f * u, alpha = 0.7f)
                }
                for (i in 0 until 8) {
                    val k = ((t * 2f + hash(i)) % 1f)
                    drawCircle(Color(0xFFDADADA), (1.5f + k * 3f) * u, Offset(f + 22f * u + k * 20f * u, y + 2f * u - k * 4f * u), alpha = 0.6f * (1f - k))
                }
                drawRaceCar(Offset(f, y), 1.6f * u, t)
            }
            if (since > 0f && since < 1.4f) drawComicWord(word("WROOOM!", Color(0xFFE0262F)), Offset(w * 0.45f, h * 0.24f), since, u)
        }
    }
}

/** Kleine Comic-Biene: gelb-schwarz gestreift, flatternde Flügel, Blick nach links. */
private fun DrawScope.drawBee(c: Offset, s: Float, flap: Float) {
    val wing = s * (0.5f + 0.5f * abs(flap))
    drawOval(Color(0xCCE6F6FF), Offset(c.x - s * 0.2f, c.y - s * 0.6f - wing), Size(s * 0.8f, wing * 1.1f))
    drawOval(Color(0xCCE6F6FF), Offset(c.x + s * 0.3f, c.y - s * 0.5f - wing * 0.8f), Size(s * 0.7f, wing * 0.9f))
    drawOval(Color(0xFFFFC928), Offset(c.x - s, c.y - s * 0.6f), Size(s * 2f, s * 1.2f))
    for (k in 0 until 2) drawRect(M.Ink, Offset(c.x - s * 0.15f + k * s * 0.5f, c.y - s * 0.55f), Size(s * 0.25f, s * 1.1f))
    drawCircle(M.Ink, s * 0.12f, Offset(c.x - s * 0.6f, c.y - s * 0.12f))
    val sting = Path().apply { moveTo(c.x + s * 0.95f, c.y - s * 0.12f); lineTo(c.x + s * 1.35f, c.y); lineTo(c.x + s * 0.95f, c.y + s * 0.12f); close() }
    drawPath(sting, M.Ink)
}

/** Roter Comic-Rennwagen, Nase nach links; [p] = Mitte der Nase am Boden, [s] = Maßstab. */
private fun DrawScope.drawRaceCar(p: Offset, s: Float, t: Float) {
    val body = Path().apply {
        moveTo(p.x, p.y - 2f * s)
        lineTo(p.x + 4f * s, p.y - 4.5f * s)
        lineTo(p.x + 9f * s, p.y - 4.5f * s)
        lineTo(p.x + 11f * s, p.y - 8f * s)
        lineTo(p.x + 15f * s, p.y - 8f * s)
        lineTo(p.x + 16f * s, p.y - 4.5f * s)
        lineTo(p.x + 20f * s, p.y - 4.5f * s)
        lineTo(p.x + 21f * s, p.y - 9f * s)
        lineTo(p.x + 23f * s, p.y - 9f * s)
        lineTo(p.x + 23f * s, p.y - 1.5f * s)
        lineTo(p.x, p.y - 1.5f * s)
        close()
    }
    drawPath(body, Color(0xFFE0262F))
    drawPath(body, M.Ink, style = Stroke(0.5f * s))
    drawLine(Color.White, Offset(p.x + 2f * s, p.y - 3f * s), Offset(p.x + 20f * s, p.y - 3f * s), 0.8f * s)
    // Helm im Cockpit
    drawCircle(Color(0xFFE0262F), 2f * s, Offset(p.x + 13f * s, p.y - 9f * s))
    drawCircle(M.Ink, 2f * s, Offset(p.x + 13f * s, p.y - 9f * s), style = Stroke(0.4f * s))
    drawRect(Color(0xFF1A1B22), Offset(p.x + 11.2f * s, p.y - 10f * s), Size(2.2f * s, 1.2f * s))
    for (wx in listOf(4.5f, 18f)) {
        val c = Offset(p.x + wx * s, p.y - 1f * s)
        drawCircle(M.Ink, 2.6f * s, c)
        drawCircle(Color(0xFFBFC6D2), 1.1f * s, c)
        val a = -t * 40f
        drawLine(M.Ink, c, c + Offset(cos(a) * 1.1f * s, sin(a) * 1.1f * s), 0.4f * s)
    }
}

// ---------- Bausteine ----------

private fun DrawScope.drawVignette(c: Color, alpha: Float) {
    if (alpha <= 0f) return
    drawRect(
        Brush.radialGradient(
            0f to c.copy(alpha = 0f), 0.45f to c.copy(alpha = 0f), 1f to c.copy(alpha = alpha),
            center = Offset(size.width / 2, size.height / 2), radius = size.width * 0.65f,
        ),
    )
}

private fun DrawScope.glow(g: FlyingGerm, c: Color) {
    val r = g.size * g.z * 0.85f
    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.55f), c.copy(alpha = 0f)), Offset(g.x, g.y), r), r, Offset(g.x, g.y))
}

private fun DrawScope.ring(c: Offset, k: Float, maxR: Float, u: Float, color: Color) {
    if (k < 0f || k >= 1f) return
    drawCircle(color, k * maxR, c, alpha = 1f - k, style = Stroke(3f * u * (1f - k) + 0.1f * u))
}

private fun DrawScope.drawZap(from: Offset, to: Offset, t: Float, ph: Float, u: Float, c: Color) {
    val fl = 0.55f + 0.45f * sin(t * 37f + ph * 5f)
    val dx = to.x - from.x
    val dy = to.y - from.y
    val l = hypot(dx, dy).coerceAtLeast(1f)
    val path = Path().apply {
        moveTo(from.x, from.y)
        for (j in 1..10) {
            val k = j / 10f
            val off = sin(k * 12f + t * 25f + ph) * 1.2f * u * sin(k * PI.toFloat())
            lineTo(from.x + dx * k - dy / l * off, from.y + dy * k + dx / l * off)
        }
    }
    drawPath(path, c, alpha = 0.25f * fl, style = Stroke(1.4f * u, cap = StrokeCap.Round))
    drawPath(path, c, alpha = 0.95f * fl, style = Stroke(0.35f * u, cap = StrokeCap.Round))
}

private fun DrawScope.drawCracks(k: Float, u: Float) {
    val w = size.width
    val h = size.height
    val a = (1f - max(0f, k - 1.4f) / 0.5f).coerceIn(0f, 1f)
    // Risse im Boden, vom Aufprall aus nach links und rechts
    for (i in 0 until 8) {
        val dir = if (i < 4) -1f else 1f
        val len = min(1f, k / 0.15f) * w * (0.18f + 0.06f * (i % 4))
        val path = Path().apply { moveTo(w * 0.5f, h * 0.975f) }
        for (j in 1..6) path.lineTo(w * 0.5f + dir * len * j / 6f, h * 0.975f - (i % 4) * 0.035f * h * j / 6f + (hash(i * 7 + j) - 0.5f) * 3f * u)
        drawPath(path, M.Ink, alpha = a, style = Stroke(0.8f * u, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawGroundRings(k: Float, u: Float, c2: Color) {
    val w = size.width
    val h = size.height
    for ((d, c) in listOf(0f to Color.White, 0.12f to c2)) {
        val kk = (k - d) / 0.8f
        if (kk < 0f || kk > 1f) continue
        val rx = kk * w * 0.75f
        val ry = kk * w * 0.12f
        drawOval(c, Offset(w * 0.5f - rx, h * 0.96f - ry), Size(rx * 2, ry * 2), alpha = 1f - kk, style = Stroke(2.5f * u * (1f - kk) + 0.3f * u))
    }
}

private fun DrawScope.drawDust(k: Float, u: Float) {
    val w = size.width
    val h = size.height
    val kk = min(1f, k / 0.9f)
    for (i in 0 until 12) {
        val dir = if (i % 2 == 1) 1f else -1f
        val px = w * 0.5f + dir * (0.05f + kk * (0.15f + (i % 6) * 0.05f)) * w
        val py = h * 0.95f - kk * (i % 3) * 3f * u
        drawCircle(Color(0xFFE6E1D7), (2f + kk * 3f + (i % 3)) * u, Offset(px, py), alpha = 0.8f * (1f - kk))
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
    // Ein ganzer Hai schwimmt in der Welle mit (Konni, 21.12.2026: nicht nur die Flosse)
    val fx = f - w * 0.42f
    val fy = waveSurface(fx, t, w, h, u) + h * 0.05f + sin(t * 5f) * 0.8f * u
    drawShark(Offset(fx, fy), 40f * u, sin(t * 4f) * 6f, t, u, a)
}

/** Freundlicher Comic-Hai, schwimmt nach rechts: Körper, Schwanz, Rückenflosse, heller Bauch, Auge und grinsendes Maul. */
private fun DrawScope.drawShark(c: Offset, l: Float, tilt: Float, t: Float, u: Float, a: Float) {
    fun P(x: Float, y: Float) = Offset(c.x + x * l, c.y + y * l)
    val ink = M.Ink
    val skin = Color(0xFF6B7F95)
    val outline = Stroke(0.4f * u, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    rotate(tilt, c) {
        // Schwanz wedelt
        val wag = sin(t * 12f) * 0.05f
        val tail = Path().apply {
            moveTo(P(-0.4f, 0.01f).x, P(-0.4f, 0.01f).y)
            lineTo(P(-0.63f, -0.22f + wag).x, P(-0.63f, -0.22f + wag).y)
            quadraticBezierTo(P(-0.54f, 0.01f).x, P(-0.54f, 0.01f).y, P(-0.63f, 0.19f + wag).x, P(-0.63f, 0.19f + wag).y)
            close()
        }
        drawPath(tail, skin, alpha = a); drawPath(tail, ink, alpha = a, style = outline)
        val fin = Path().apply {
            moveTo(P(-0.06f, -0.14f).x, P(-0.06f, -0.14f).y)
            quadraticBezierTo(P(0f, -0.32f).x, P(0f, -0.32f).y, P(0.08f, -0.38f).x, P(0.08f, -0.38f).y)
            quadraticBezierTo(P(0.08f, -0.22f).x, P(0.08f, -0.22f).y, P(0.16f, -0.14f).x, P(0.16f, -0.14f).y)
            close()
        }
        drawPath(fin, skin, alpha = a); drawPath(fin, ink, alpha = a, style = outline)
        val body = Path().apply {
            moveTo(P(0.5f, 0.02f).x, P(0.5f, 0.02f).y)
            cubicTo(P(0.3f, -0.2f).x, P(0.3f, -0.2f).y, P(-0.15f, -0.17f).x, P(-0.15f, -0.17f).y, P(-0.42f, -0.02f).x, P(-0.42f, -0.02f).y)
            lineTo(P(-0.42f, 0.04f).x, P(-0.42f, 0.04f).y)
            cubicTo(P(-0.15f, 0.17f).x, P(-0.15f, 0.17f).y, P(0.3f, 0.17f).x, P(0.3f, 0.17f).y, P(0.5f, 0.02f).x, P(0.5f, 0.02f).y)
            close()
        }
        drawPath(body, skin, alpha = a)
        val belly = Path().apply {
            moveTo(P(0.48f, 0.04f).x, P(0.48f, 0.04f).y)
            cubicTo(P(0.3f, 0.16f).x, P(0.3f, 0.16f).y, P(-0.15f, 0.16f).x, P(-0.15f, 0.16f).y, P(-0.4f, 0.04f).x, P(-0.4f, 0.04f).y)
            cubicTo(P(-0.1f, 0.07f).x, P(-0.1f, 0.07f).y, P(0.3f, 0.08f).x, P(0.3f, 0.08f).y, P(0.48f, 0.04f).x, P(0.48f, 0.04f).y)
            close()
        }
        drawPath(belly, Color(0xFFEFF4F8), alpha = a)
        drawPath(body, ink, alpha = a, style = outline)
        // Brustflosse, Kiemen, Auge, grinsendes Maul mit Zähnchen
        val side = Path().apply {
            moveTo(P(0.1f, 0.09f).x, P(0.1f, 0.09f).y); lineTo(P(-0.02f, 0.27f).x, P(-0.02f, 0.27f).y); lineTo(P(0.2f, 0.11f).x, P(0.2f, 0.11f).y); close()
        }
        drawPath(side, skin, alpha = a); drawPath(side, ink, alpha = a, style = outline)
        for (i in 0 until 3) drawLine(ink, P(0.17f + i * 0.035f, -0.05f), P(0.15f + i * 0.035f, 0.05f), 0.3f * u, alpha = a)
        drawCircle(Color.White, 0.045f * l, P(0.33f, -0.05f), alpha = a)
        drawCircle(ink, 0.025f * l, P(0.34f, -0.05f), alpha = a)
        val mouth = Path().apply {
            moveTo(P(0.27f, 0.07f).x, P(0.27f, 0.07f).y)
            quadraticBezierTo(P(0.38f, 0.12f).x, P(0.38f, 0.12f).y, P(0.47f, 0.05f).x, P(0.47f, 0.05f).y)
        }
        for (i in 0 until 4) {
            val x = 0.3f + i * 0.04f
            val tooth = Path().apply {
                moveTo(P(x, 0.085f).x, P(x, 0.085f).y); lineTo(P(x + 0.02f, 0.085f).x, P(x + 0.02f, 0.085f).y); lineTo(P(x + 0.01f, 0.06f).x, P(x + 0.01f, 0.06f).y); close()
            }
            drawPath(tooth, Color.White, alpha = a)
        }
        drawPath(mouth, ink, alpha = a, style = Stroke(0.45f * u, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawDisco(t: Float, u: Float, a: Float) {
    val w = size.width
    val ball = Offset(w * 0.45f, 7f * u)
    // Bunte Laser aus der Discokugel, die durchs Bild fegen
    for (i in 0 until 8) {
        val ang = (PI / 2).toFloat() + sin(t * (1.5f + i * 0.2f) + i) * 1.1f
        val end = ball + Offset(cos(ang) * w * 1.2f, sin(ang) * w * 1.2f)
        val c = Rainbow[i % Rainbow.size]
        drawLine(c, ball, end, 1.6f * u, alpha = 0.25f * a)
        drawLine(c, ball, end, 0.45f * u, alpha = 0.9f * a)
    }
    drawCircle(Color(0xFFC8C8D8), 4.5f * u, ball, alpha = a)
    for (i in 0 until 10) drawCircle(Color.White, 0.6f * u, ball + Offset(cos(i * 1.7f + t * 3f) * 3f * u, sin(i * 2.3f) * 3f * u), alpha = a * (0.4f + 0.6f * abs(sin(t * 6f + i))))
    drawLine(Color(0xFF888888), Offset(ball.x, 0f), Offset(ball.x, ball.y - 4.5f * u), 0.3f * u, alpha = a)
}

private fun DrawScope.drawWeb(t: Float, hit: Float, u: Float, a: Float) {
    val w = size.width
    val h = size.height
    if (t < 0.8f) return
    val grow = ((t - 0.8f) / 0.5f).coerceAtMost(1f)
    // Nach dem Treffer wird das Netz mit allen Monstern nach oben weggezogen
    val lift = if (t > hit) (t - hit).let { it * it } * h * 2.2f else 0f
    val c = Offset(w * 0.45f, h * 0.4f - lift)
    val r = w * 0.6f * grow
    val spokes = 12
    for (i in 0 until spokes) {
        val ang = i / spokes.toFloat() * TAU
        drawLine(Color.White, c, c + Offset(cos(ang) * r, sin(ang) * r), 0.3f * u, alpha = 0.85f * a)
    }
    for (ring in 1..6) {
        val rr = r * ring / 6f
        val path = Path()
        for (i in 0..spokes) {
            val ang = i / spokes.toFloat() * TAU
            val sag = if (i % 2 == 0) 1f else 0.94f
            val p = c + Offset(cos(ang) * rr * sag, sin(ang) * rr * sag)
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, Color.White, alpha = 0.8f * a, style = Stroke(0.25f * u))
    }
}

private fun DrawScope.drawBall(c: Offset, r: Float, rot: Float, u: Float) {
    drawCircle(Color.White, r, c)
    rotate(rot, c) {
        drawCircle(M.Ink, r * 0.3f, c)
        for (i in 0 until 5) {
            val ang = i / 5f * TAU
            drawCircle(M.Ink, r * 0.2f, c + Offset(cos(ang) * r * 0.72f, sin(ang) * r * 0.72f))
        }
    }
    drawCircle(M.Ink, r, c, style = Stroke(0.4f * u))
}

private fun DrawScope.drawPresent(c: Offset, s: Float, rot: Float, col: Color, u: Float) {
    rotate(rot, c) {
        drawRect(col, Offset(c.x - s / 2, c.y - s / 2), Size(s, s))
        drawRect(Color.White, Offset(c.x - s * 0.1f, c.y - s / 2), Size(s * 0.2f, s))
        drawRect(Color.White, Offset(c.x - s / 2, c.y - s * 0.1f), Size(s, s * 0.2f))
        drawCircle(Color.White, s * 0.16f, Offset(c.x - s * 0.15f, c.y - s * 0.6f))
        drawCircle(Color.White, s * 0.16f, Offset(c.x + s * 0.15f, c.y - s * 0.6f))
        drawRect(M.Ink, Offset(c.x - s / 2, c.y - s / 2), Size(s, s), style = Stroke(0.3f * u))
    }
}

private fun DrawScope.drawBat(c: Offset, s: Float, flap: Float) {
    val wing = s * (0.4f + 0.6f * abs(flap))
    val bat = Path().apply {
        moveTo(c.x, c.y)
        quadraticBezierTo(c.x - s * 0.6f, c.y - wing, c.x - s * 1.4f, c.y - wing * 0.4f)
        quadraticBezierTo(c.x - s * 0.9f, c.y + s * 0.1f, c.x - s * 0.3f, c.y + s * 0.35f)
        lineTo(c.x, c.y + s * 0.2f)
        lineTo(c.x + s * 0.3f, c.y + s * 0.35f)
        quadraticBezierTo(c.x + s * 0.9f, c.y + s * 0.1f, c.x + s * 1.4f, c.y - wing * 0.4f)
        quadraticBezierTo(c.x + s * 0.6f, c.y - wing, c.x, c.y)
        close()
    }
    drawPath(bat, Color(0xFF1A1428))
    drawCircle(Color(0xFF1A1428), s * 0.35f, c + Offset(0f, s * 0.05f))
    drawCircle(Color(0xFFFFD23F), s * 0.07f, c + Offset(-s * 0.12f, 0f))
    drawCircle(Color(0xFFFFD23F), s * 0.07f, c + Offset(s * 0.12f, 0f))
}

/** Kleine, freundliche Comic-Fledermaus (lila, große Augen, rosa Bäckchen), bewusst kein schwarzer Umriss wie ein Logo. */
private fun DrawScope.drawCuteBat(c: Offset, s: Float, flap: Float) {
    val body = Color(0xFF7A4FC8)
    val wingC = Color(0xFF5A35A0)
    val wing = s * (0.3f + 0.7f * abs(flap))
    for (side in listOf(-1f, 1f)) {
        val p = Path().apply {
            moveTo(c.x + side * s * 0.25f, c.y - s * 0.1f)
            quadraticBezierTo(c.x + side * s * 0.8f, c.y - wing, c.x + side * s * 1.3f, c.y - wing * 0.5f)
            quadraticBezierTo(c.x + side * s * 1.1f, c.y + s * 0.15f, c.x + side * s * 0.85f, c.y + s * 0.05f)
            quadraticBezierTo(c.x + side * s * 0.65f, c.y + s * 0.35f, c.x + side * s * 0.25f, c.y + s * 0.2f)
            close()
        }
        drawPath(p, wingC)
        // Öhrchen
        drawCircle(body, s * 0.13f, c + Offset(side * s * 0.22f, -s * 0.38f))
    }
    drawCircle(body, s * 0.42f, c)
    for (side in listOf(-1f, 1f)) {
        drawCircle(Color.White, s * 0.13f, c + Offset(side * s * 0.15f, -s * 0.05f))
        drawCircle(M.Ink, s * 0.065f, c + Offset(side * s * 0.14f, -s * 0.03f))
        drawCircle(Color(0xFFFF8FC8), s * 0.07f, c + Offset(side * s * 0.27f, s * 0.15f), alpha = 0.8f)
    }
    drawCircle(Color.White, s * 0.05f, c + Offset(-s * 0.05f, s * 0.24f))
    drawCircle(Color.White, s * 0.05f, c + Offset(s * 0.05f, s * 0.24f))
}

private fun DrawScope.drawShuriken(c: Offset, r: Float, rot: Float) {
    rotate(rot, c) {
        val p = Path().apply {
            for (i in 0 until 8) {
                val ang = i / 8f * TAU
                val rr = if (i % 2 == 0) r else r * 0.35f
                val q = c + Offset(cos(ang) * rr, sin(ang) * rr)
                if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y)
            }
            close()
        }
        drawPath(p, Color(0xFFC8D0DC))
        drawPath(p, M.Ink, style = Stroke(r * 0.12f))
        drawCircle(M.Ink, r * 0.15f, c)
    }
}

private fun DrawScope.drawBubble(c: Offset, r: Float, u: Float) {
    if (r <= 0f) return
    drawCircle(Color(0xFFBFE8FF), r, c, alpha = 0.22f)
    drawCircle(Color.White, r, c, alpha = 0.85f, style = Stroke(0.35f * u))
    drawArc(Color(0xFFFF9EE0), 200f, 60f, false, Offset(c.x - r * 0.8f, c.y - r * 0.8f), Size(r * 1.6f, r * 1.6f), alpha = 0.8f, style = Stroke(0.4f * u, cap = StrokeCap.Round))
    drawCircle(Color.White, r * 0.15f, c + Offset(-r * 0.45f, -r * 0.45f), alpha = 0.9f)
}

private fun DrawScope.drawBolt(top: Offset, bottom: Offset, u: Float, a: Float) {
    val p = Path().apply {
        moveTo(top.x, top.y)
        lineTo(top.x - 1.5f * u, (top.y + bottom.y) / 2)
        lineTo(top.x + 1f * u, (top.y + bottom.y) / 2)
        lineTo(bottom.x, bottom.y)
    }
    drawPath(p, Color(0xFFFFD23F), alpha = a, style = Stroke(0.8f * u, cap = StrokeCap.Round))
    drawPath(p, Color.White, alpha = a, style = Stroke(0.3f * u, cap = StrokeCap.Round))
}

/** Fangball: fliegt von der Hand hoch, klappt auf, saugt alle ein, klappt zu, wackelt und funkelt. */
private fun DrawScope.drawCatchBall(game: BrushGame, t: Float, w: Float, h: Float, u: Float) {
    if (t < 0.4f || t > game.superMove!!.total - 0.2f) return
    val hand = superHand(game, w, h, u)
    val spot = ballSpot(w, h)
    val k = ((t - 0.4f) / 0.6f).coerceAtMost(1f)
    val c = Offset(hand.x + (spot.x - hand.x) * k, hand.y + (spot.y - hand.y) * k - sin(k * PI.toFloat()) * h * 0.2f)
    val r = 4.5f * u
    val open = when {
        t < 1.0f -> 0f
        t < 1.2f -> (t - 1.0f) / 0.2f
        t < 2.1f -> 1f
        t < 2.3f -> 1f - (t - 2.1f) / 0.2f
        else -> 0f
    }
    val wobble = if (t > 2.4f && t < 3.0f) sin((t - 2.4f) * 25f) * 15f * (3.0f - t) / 0.6f else if (k < 1f) t * 720f else 0f
    rotate(wobble, c) {
        // Unten weiß, oben rot (klappt beim Öffnen hoch)
        drawArc(Color.White, 0f, 180f, true, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r))
        drawArc(M.Ink, 0f, 180f, true, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = Stroke(0.4f * u))
        rotate(-open * 70f, Offset(c.x - r, c.y)) {
            drawArc(Color(0xFFFF3B30), 180f, 180f, true, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r))
            drawArc(M.Ink, 180f, 180f, true, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = Stroke(0.4f * u))
        }
        drawLine(M.Ink, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 0.5f * u)
        drawCircle(Color.White, r * 0.3f, c)
        drawCircle(M.Ink, r * 0.3f, c, style = Stroke(0.4f * u))
    }
    if (t > 3.0f) {
        val s = ((t - 3.0f) / 0.4f).coerceAtMost(1f)
        drawStar(c + Offset(0f, -r * 1.8f), 3f * u * s)
        drawSparkle(c + Offset(r * 1.5f, -r), 2f * u * s, Color.White)
        drawSparkle(c + Offset(-r * 1.5f, -r * 0.8f), 1.6f * u * s, Color.White)
    }
}

/**
 * Großes Comic-Wort, schräg, poppt auf und federt zurück.
 * Bleibt zwischen Zahnkarte/Uhr links (bis ~23u) und Blitz-Leiste rechts (ab w−21u),
 * sonst lief es darunter durch (Tablet-Test 22.12.2026). Zu breite Wörter werden kleiner.
 */
private fun DrawScope.drawComicWord(layouts: Pair<TextLayoutResult, TextLayoutResult>, wanted: Offset, k: Float, u: Float) {
    val (outline, fill) = layouts
    val left = 23f * u
    val right = size.width - 21f * u
    val room = (right - left).coerceAtLeast(1f)
    val tw = fill.size.width * 1.2f
    val fit = if (tw > room) room / tw else 1f
    val half = fill.size.width * 1.2f * fit / 2f
    val center = Offset(
        if (half * 2 >= room) (left + right) / 2f else wanted.x.coerceIn(left + half, right - half),
        wanted.y,
    )
    val sc = fit * when {
        k < 0.15f -> k / 0.15f * 1.2f
        k < 0.3f -> 1.2f - (k - 0.15f) / 0.15f * 0.2f
        else -> 1f
    }
    val tl = Offset(center.x - fill.size.width / 2f, center.y - fill.size.height / 2f)
    rotate(-8f, center) {
        scale(sc, sc, center) {
            // Farbe und Stift ausdrücklich setzen, sonst nimmt drawText, was der Stift zuletzt hatte (Android 8: Füllung blieb Kontur)
            drawText(outline, color = outline.layoutInput.style.color, topLeft = tl, drawStyle = outline.layoutInput.style.drawStyle)
            drawText(fill, color = fill.layoutInput.style.color, topLeft = tl, drawStyle = androidx.compose.ui.graphics.drawscope.Fill)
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
    translate(1.6f * u, size.height / 2f) {
        val bolt = Path().apply {
            moveTo(0.2f * s, -1.2f * s); lineTo(-0.6f * s, 0.15f * s); lineTo(0f, 0.15f * s)
            lineTo(-0.25f * s, 1.2f * s); lineTo(0.6f * s, -0.2f * s); lineTo(0f, -0.2f * s); close()
        }
        drawPath(bolt, M.Yellow)
        drawPath(bolt, M.Ink, style = Stroke(0.35f * u))
    }
}
