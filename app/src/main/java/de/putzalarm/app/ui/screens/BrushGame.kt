package de.putzalarm.app.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import de.putzalarm.app.data.GermColors
import de.putzalarm.app.data.Giant
import de.putzalarm.app.data.Monster
import de.putzalarm.app.ui.art.Pattern
import de.putzalarm.app.ui.art.GermKind
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class FlyingGerm(
    var x: Float, var y: Float, var vx: Float, var vy: Float, var rot: Float,
    var spin: Float, val size: Float, val color: Color, val kind: GermKind, val seed: Float,
    val life: Float, val scream: String?,
    /** Tiefe: > 0 fliegt auf die Kamera zu (wird größer), < 0 fliegt nach hinten weg (wird kleiner). */
    val vz: Float = 0f,
    /** Ein Monster aus dem eigenen Album (mit Muster und, wenn selten, Krone), sonst null. */
    val album: Monster? = null,
    /** Macht beim Rausfliegen „Six seven“: die Ärmchen gehen abwechselnd hoch und runter. */
    val sixSeven: Boolean = false,
) {
    val pattern: Pattern get() = album?.pattern ?: Pattern.PLAIN
    var age = 0f

    /** Signature-Move: hängt erschrocken in der Luft (fliegt zu [tx], [ty]), [ph] = eigener Wackel-Takt. */
    var held = false
    var tx = 0f
    var ty = 0f
    var ph = 0f
    /** Vom Move getroffen: fliegt ohne Bremsen aus dem Bild. */
    var blasted = false
    /** Von der Welle mitgenommen: [off] hinter der Vorderkante, [dy] über dem Wasser. */
    var carried = false
    var off = 0f
    var dy = 0f
    /** Wird erst so viele Sekunden nach dem Treffer getroffen (z. B. Wurfstern für Wurfstern). */
    var delay = 0f
    /** Schwebt davon (schwerelos, in einer Seifenblase). */
    var floating = false
    /** Zerplatzt im nächsten Bild. */
    var pop = false
    /** Wird in den Fangball gesaugt: Startpunkt und Zeit. */
    var sucked = false
    var sx = 0f
    var sy = 0f
    var sT = 0f

    /** Größenfaktor durch die Tiefe, 1 = auf Höhe des Mundes. */
    var z = 1f
}

class Splat(val x: Float, val y: Float, val color: Color, val size: Float, val plopp: Boolean) {
    var age = 0f
    val drops = List(7) { Triple(Random.nextFloat() * 6.283f, 0.5f + Random.nextFloat() * 0.7f, 0.12f + Random.nextFloat() * 0.14f) }
}

enum class Phase { COUNTDOWN, RUN, DONE }

/** Riesen-Boss während des Putzens: kommt angeflogen, kämpft, wird besiegt oder haut am Ende ab. */
enum class GiantPhase { WAITING, ARRIVING, FIGHT, BEATEN, ESCAPED }

/** Ein Stern, der vom Mund zum Riesen-Boss fliegt. [t] läuft von 0 bis 1. */
class Shot(val from: Offset, var t: Float = 0f)

interface GameEvents {
    fun onCountdown(n: Int) {}
    fun onZone(zone: Int) {}
    /** Ein Monster will [text] rufen; false, wenn gerade ein anderes redet. */
    fun onScream(text: String): Boolean = false
    fun onPlopp() {}
    fun onCombo() {}
    fun onIdle() {}
    fun onFinish() {}
    fun onGiantArrive(giant: Giant) {}
    fun onGiantHit() {}
    fun onGiantBeaten(giant: Giant) {}
    /** Signature-Move startet (Blitz-Leiste voll) und trifft die Monster. */
    fun onSuper(move: SuperMove) {}
    fun onSuperHit(move: SuperMove) {}
}

/** [zoneStars]: 0 bis 3 Sterne je Kieferzone, je nachdem, wie lange dort wirklich geschrubbt wurde. */
data class SessionResult(
    val monsters: Int, val zones: List<Boolean>, val zoneStars: List<Int> = zones.map { if (it) 2 else 0 },
    /** Wie oft welches Album-Monster wieder verjagt wurde (Id → Anzahl). */
    val chased: Map<Int, Int> = emptyMap(),
    /** Riesen-Boss dieser Runde (Id) und ob er besiegt wurde. */
    val giant: Int? = null,
    val giantBeaten: Boolean = false,
    /** Vor dem Putzen den Mund ausgespült (gibt einen Extra-Stern). */
    val rinsed: Boolean = false,
) {
    val stars get() = zoneStars.sum()
}

/** Sterne für eine Zone aus dem Anteil der Zeit, in der geschrubbt wurde. Ab 2 Sternen gilt sie als sauber. */
fun starsFor(activeShare: Float): Int = when {
    activeShare >= 0.7f -> 3
    activeShare >= 0.4f -> 2
    activeShare >= 0.15f -> 1
    else -> 0
}

/**
 * Spiellogik des Putz-Bildschirms, unabhängig vom Zeichnen: Countdown, 4 Zonen à ¼ der Zeit,
 * Bakterien fliegen nur, solange wirklich geschrubbt wird, und Dauerschrubben baut eine Combo auf.
 */
class BrushGame(
    val duration: Int,
    private val events: GameEvents,
    /** Album-Monster des Kindes: ein Teil der herausfliegenden Monster sind diese und steigen dadurch auf. */
    private val album: List<Monster> = emptyList(),
    /** Riesen-Boss, der in dieser Runde auftaucht, oder null. */
    val giant: Giant? = null,
    /** Signature-Move des aktuellen Kostüms (leer, wenn es keinen hat). Mehrere: einer nach dem anderen (Testmodus). */
    private val superMoves: List<SuperMove> = emptyList(),
    /** Sekunden Schrubben, bis die Blitz-Leiste voll ist; null = etwa zweimal pro Runde. */
    superSeconds: Float? = null,
    /** Testmodus: die Leiste lädt auch ohne Schrubben. */
    private val superWithoutBrushing: Boolean = false,
) {
    var phase by mutableStateOf(Phase.COUNTDOWN); private set
    var countdown by mutableIntStateOf(3); private set
    var secondsLeft by mutableIntStateOf(duration); private set
    var monsters by mutableIntStateOf(0); private set
    var combo by mutableIntStateOf(1); private set
    var zone by mutableIntStateOf(0); private set
    var idle by mutableStateOf(false); private set
    val zoneDone = mutableStateListOf(false, false, false, false)
    val zoneStars = mutableStateListOf(0, 0, 0, 0)

    /** Wird jedes Bild erhöht, damit die Zeichenfläche neu malt. */
    var frame by mutableLongStateOf(0L); private set

    var elapsed = 0f; private set
    var time = 0f; private set
    val germs = ArrayList<FlyingGerm>()
    val splats = ArrayList<Splat>()

    private val zoneLen = duration / 4f
    private val zoneActive = FloatArray(4)
    private var countdownT = 0f
    private var activeRun = 0f
    private var inactive = 0f
    private var idleHintT = 0f
    private var spawnAcc = 0f

    /** Wie oft welches Album-Monster in dieser Runde verjagt wurde. */
    private val chased = HashMap<Int, Int>()

    // Riesen-Boss: taucht zu Beginn von Zone 2 oder 3 auf; besiegt ist er nach [giantHpMax] Sekunden kräftigem Schrubben
    var giantPhase by mutableStateOf(GiantPhase.WAITING); private set
    val giantHpMax = duration * 0.2f
    var giantHp = giantHpMax; private set
    /** Zeit in der aktuellen Boss-Phase, Treffer-Wackeln (0 bis 1) und Lage auf dem Bildschirm. */
    var giantT = 0f; private set
    var giantHit = 0f; private set
    var giantPos = Offset.Zero; private set
    val shots = ArrayList<Shot>()
    private val giantZone = if (Random.nextBoolean()) 1 else 2
    private var shotAcc = 0f
    private var hitSoundT = 0f

    // Signature-Move: Die Blitz-Leiste füllt sich beim Schrubben (voll nach [superLen] Sekunden), dann macht Bürsti den Move
    /** 0 bis 1; wird jedes Bild gelesen, darum kein Compose-Zustand. */
    var superCharge = 0f; private set
    var superOn by mutableStateOf(false); private set
    var superPose by mutableStateOf(de.putzalarm.app.ui.art.HeroPose.BRUSH); private set
    /** Zeit seit dem Start des Moves. */
    var superT = 0f; private set
    /** Etwa zweimal pro Runde, wenn gut geschrubbt wird. */
    private val superLen = superSeconds ?: maxOf(18f, duration * 0.36f)
    private var superCount = 0
    /** Der Move, der als Nächstes (oder gerade) dran ist. */
    var superMove: SuperMove? = superMoves.firstOrNull(); private set

    val result get() = SessionResult(
        monsters, zoneDone.toList(), zoneStars.toList(), chased.toMap(),
        giant?.id?.takeIf { giantPhase != GiantPhase.WAITING }, giantPhase == GiantPhase.BEATEN,
    )

    /** [intensity]: wie kräftig gerade geschrubbt wird (0 bis 1); davon hängt ab, wie viele Monster herausfliegen. */
    fun step(dt: Float, active: Boolean, intensity: Float, mouth: Offset, unitPx: Float, w: Float, h: Float) {
        time += dt
        when (phase) {
            Phase.COUNTDOWN -> {
                countdownT += dt
                val n = (3 - countdownT.toInt()).coerceAtLeast(0)
                if (n != countdown) { countdown = n; events.onCountdown(n) }
                if (countdownT >= 3.7f) { phase = Phase.RUN; events.onZone(0) }
            }
            Phase.RUN -> {
                elapsed += dt
                val z = (elapsed / zoneLen).toInt().coerceAtMost(3)
                if (z != zone) {
                    closeZone()
                    zone = z
                    events.onZone(z)
                }
                secondsLeft = ceil(duration - elapsed).toInt().coerceAtLeast(0)
                if (active) {
                    zoneActive[zone] += dt
                    activeRun += dt
                    inactive = 0f
                } else {
                    inactive += dt
                    if (inactive > 1f) activeRun = 0f
                }
                val newCombo = 1 + (activeRun / 6f).toInt().coerceAtMost(4)
                if (newCombo > combo) events.onCombo()
                combo = newCombo
                idle = inactive > 3f
                if (idle) {
                    idleHintT += dt
                    if (idleHintT > 6f) { idleHintT = 0f; events.onIdle() }
                } else idleHintT = 4f
                // Jedes herausfliegende Monster zählt. Wie viele es pro Sekunde sind, hängt davon ab, wie kräftig
                // geschrubbt wird (0,6 bis 3 pro Sekunde) und von der Combo; so ist die Zahl jedes Mal anders.
                if (superOn) stepSuper(dt)
                else if (active) {
                    spawnAcc += dt * (0.6f + 2.4f * intensity.coerceIn(0f, 1f)) * (0.8f + 0.12f * combo)
                    while (spawnAcc >= 1f) {
                        spawnAcc -= 1f
                        spawn(mouth, unitPx)
                    }
                }
                chargeSuper(dt, active, intensity, mouth, unitPx, w, h)
                stepGiant(dt, active, mouth, unitPx, w, h)
                if (elapsed >= duration) {
                    if (superOn) endSuper()
                    if (giantPhase == GiantPhase.FIGHT || giantPhase == GiantPhase.ARRIVING) { giantPhase = GiantPhase.ESCAPED; giantT = 0f }
                    closeZone()
                    secondsLeft = 0
                    idle = false
                    // Was am Ende noch fliegt, zählt mit (so bleibt die Zahl wie bisher)
                    monsters += germs.size
                    countOpen = false
                    phase = Phase.DONE
                    events.onFinish()
                }
            }
            Phase.DONE -> if (giantPhase == GiantPhase.BEATEN || giantPhase == GiantPhase.ESCAPED) giantT += dt
        }
        animate(dt, unitPx, w, h)
        frame++
    }

    private fun stepGiant(dt: Float, active: Boolean, mouth: Offset, u: Float, w: Float, h: Float) {
        val g = giant ?: return
        // Er schwebt auf der Seite, auf der das Gesicht gerade nicht ist
        // Links nicht hinter die Zahnkarte (bis ~23,5u); Boss ist h*0,44 breit (Tablet-Test 22.12.2026)
        val leftX = maxOf(w * 0.25f, 23.5f * u + h * 0.22f).coerceAtMost(w * 0.45f)
        val target = Offset(if (mouth.x < w / 2) w * 0.75f else leftX, h * 0.36f)
        giantPos = if (giantPos == Offset.Zero) target else giantPos + (target - giantPos) * (dt * 1.5f).coerceAtMost(1f)
        giantHit = (giantHit - dt * 3f).coerceAtLeast(0f)
        when (giantPhase) {
            GiantPhase.WAITING -> if (zone >= giantZone && elapsed < duration - 8f) {
                giantPhase = GiantPhase.ARRIVING; giantT = 0f; events.onGiantArrive(g)
            }
            GiantPhase.ARRIVING -> { giantT += dt; if (giantT > 1.6f) { giantPhase = GiantPhase.FIGHT; giantT = 0f } }
            GiantPhase.FIGHT -> {
                giantT += dt
                if (active) {
                    giantHp -= dt * (0.85f + 0.15f * combo)
                    // Sterne fliegen vom Mund zum Boss
                    shotAcc += dt
                    if (shotAcc > 0.3f) { shotAcc = 0f; shots += Shot(mouth) }
                }
                if (giantHp <= 0f) { giantHp = 0f; giantPhase = GiantPhase.BEATEN; giantT = 0f; shots.clear(); events.onGiantBeaten(g) }
            }
            GiantPhase.BEATEN, GiantPhase.ESCAPED -> giantT += dt
        }
        val shotIter = shots.iterator()
        while (shotIter.hasNext()) {
            val s = shotIter.next()
            s.t += dt * 2.2f
            if (s.t >= 1f) {
                shotIter.remove()
                giantHit = 1f
                hitSoundT -= 1f
                if (hitSoundT <= 0f) { hitSoundT = 3f; events.onGiantHit() }
            }
        }
    }

    private fun chargeSuper(dt: Float, active: Boolean, intensity: Float, mouth: Offset, u: Float, w: Float, h: Float) {
        val m = superMove ?: return
        if (superOn) return
        // Wer schrubbt, lädt auf. Der Balken sinkt nie (Konni, 01.01.2027).
        // „active“ bleibt nach dem Schrubben schon bei kleinen Bewegungen am Mund an (Reden, Kopf drehen),
        // darum lädt der Balken nur, wenn wirklich geschrubbt wird (Konni, 26.12.2026: stieg auch ohne Putzen).
        // Schon leichtes Schrubben knapp über der Erkennungsschwelle lädt mit voller Geschwindigkeit.
        val scrub = ((intensity - 0.03f) / 0.05f).coerceIn(0f, 1f)
        if (superWithoutBrushing) superCharge = (superCharge + dt / superLen).coerceAtMost(1f)
        else if (active && scrub > 0f) superCharge = (superCharge + dt * scrub / superLen).coerceAtMost(1f)
        if (superCharge >= 1f && elapsed < duration - m.total - 1f && giantPhase != GiantPhase.ARRIVING) startSuper(m, mouth, u, w, h)
    }

    private fun startSuper(m: SuperMove, mouth: Offset, u: Float, w: Float, h: Float) {
        superOn = true
        superT = 0f
        superPose = m.pose(0f)
        // Alle Monster, die gerade fliegen, bleiben erschrocken stehen ...
        for (g in germs) if (!g.blasted && !g.carried && g.vz == 0f) hold(g, g.x, g.y)
        // ... und noch ein ganzer Schwung kommt aus dem Mund und verteilt sich übers Bild
        repeat(12) {
            val g = spawn(mouth, u)
            hold(g, w * (0.1f + Random.nextFloat() * 0.8f), h * (0.14f + Random.nextFloat() * 0.56f))
        }
        events.onSuper(m)
    }

    private fun hold(g: FlyingGerm, x: Float, y: Float) {
        g.held = true
        g.tx = x
        g.ty = y
        g.ph = Random.nextFloat() * 6.28f
        g.delay = Random.nextFloat() * (superMove?.spread ?: 0f)
    }

    private fun stepSuper(dt: Float) {
        val m = superMove ?: return
        val before = superT
        superT += dt
        val p = m.pose(superT)
        if (p != superPose) superPose = p
        if (before < m.hit && superT >= m.hit) {
            // Riesen-Bosse nehmen nur Schaden (ein Viertel), der Move allein besiegt sie nicht
            if (giantPhase == GiantPhase.FIGHT) {
                giantHp = (giantHp - giantHpMax * 0.25f).coerceAtLeast(minOf(giantHp, 1f))
                giantHit = 1f
            }
            events.onSuperHit(m)
        }
        if (superT >= m.hit && m.fate != SuperFate.CARRY) {
            val front = if (m.sweep != 0) m.sweepFront(superT, lastW) else 0f
            for (g in germs) if (g.held) {
                val reached = when {
                    m.sweep > 0 -> g.x < front
                    m.sweep < 0 -> g.x > front
                    else -> superT >= m.hit + g.delay
                }
                if (reached) trigger(g, m)
            }
        }
        if (superT >= m.total) endSuper()
    }

    private fun endSuper() {
        superOn = false
        superCharge = 0f
        superPose = de.putzalarm.app.ui.art.HeroPose.BRUSH
        val left = germs.count { it.held || it.carried || it.sucked }
        germs.removeAll { it.held || it.carried || it.sucked }
        if (countOpen) monsters += left
        superCount++
        if (superMoves.isNotEmpty()) superMove = superMoves[superCount % superMoves.size]
    }

    /** Das Monster wird vom Move getroffen und verschwindet auf die Art des Moves. */
    private fun trigger(g: FlyingGerm, m: SuperMove) {
        g.held = false
        val u = lastU
        val r = Random.nextFloat()
        when (m.fate) {
            SuperFate.UP -> {
                g.blasted = true
                g.vy = -(70f + r * 40f) * u
                g.vx = (g.x - lastW * 0.5f) / lastW * 90f * u + (Random.nextFloat() - 0.5f) * 30f * u
                g.spin = (if (Random.nextBoolean()) -1f else 1f) * (500f + r * 300f)
            }
            SuperFate.OUT -> {
                g.blasted = true
                val from = if (m == SuperMove.MACHT || m == SuperMove.BLITZEBLANK) superHand(this, lastW, lastH, u)
                else m.hero(superT, lastW, lastH, u) - Offset(0f, lastH * 0.3f)
                val dx = g.x - from.x
                val dy = g.y - from.y
                val l = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
                g.vx = dx / l * 130f * u
                g.vy = dy / l * 130f * u
                g.spin = 700f
            }
            SuperFate.FLOAT -> {
                g.blasted = true
                g.floating = true
                g.vx = (Random.nextFloat() - 0.5f) * 20f * u
                g.vy = -(18f + r * 12f) * u
                g.spin = (Random.nextFloat() - 0.5f) * 120f
            }
            SuperFate.POP -> g.pop = true
            SuperFate.SUCK -> { g.sucked = true; g.sx = g.x; g.sy = g.y; g.sT = 0f }
            SuperFate.PUSH -> {
                g.blasted = true
                g.vx = m.sweep * (110f + r * 30f) * u
                g.vy = (Random.nextFloat() * 40f - 30f) * u
                g.spin = 600f * m.sweep
            }
            SuperFate.CARRY -> Unit
        }
    }

    private var lastU = 1f
    private var lastW = 1f
    private var lastH = 1f

    private fun closeZone() {
        zoneStars[zone] = starsFor(zoneActive[zone] / zoneLen)
        zoneDone[zone] = zoneStars[zone] >= 2
    }

    private fun spawn(mouth: Offset, u: Float): FlyingGerm {
        val side = Random.nextFloat() < 0.2f
        val deg = if (side) (if (Random.nextBoolean()) Random.nextFloat() * 35f - 5f else 185f - Random.nextFloat() * 35f)
        else -170f + Random.nextFloat() * 160f
        val a = Math.toRadians(deg.toDouble()).toFloat()
        // Manche fliegen auf die Kamera zu oder nach hinten weg, statt nur zur Seite
        val r = Random.nextFloat()
        val vz = when {
            r < 0.07f -> 1.0f + Random.nextFloat() * 0.5f
            r < 0.17f -> -(0.7f + Random.nextFloat() * 0.4f)
            else -> 0f
        }
        val speed = (26f + Random.nextFloat() * 22f) * u * when { vz > 0f -> 0.6f; vz < 0f -> 0.35f; else -> 1f }
        val scream = if (Random.nextFloat() < 0.35f) pickScream().takeIf { events.onScream(it) } else null
        // „Six seven“ mit den Ärmchen gibt es nur als einfarbiges Bild, darum dann kein gemustertes Album-Monster
        val sixSeven = scream == SixSeven
        // Etwa jedes dritte Monster ist ein alter Bekannter aus dem Album
        val pick = if (album.isNotEmpty() && Random.nextFloat() < 0.35f) album.random().takeIf { !sixSeven || it.pattern == Pattern.PLAIN } else null
        val germ = FlyingGerm(
            x = mouth.x + (Random.nextFloat() - 0.5f) * 3f * u,
            y = mouth.y + (Random.nextFloat() - 0.5f) * 1.5f * u,
            vx = cos(a) * speed, vy = sin(a) * speed,
            rot = Random.nextFloat() * 40f - 20f, spin = Random.nextFloat() * 160f - 80f,
            size = (6f + Random.nextFloat() * 3.5f) * u,
            color = pick?.color ?: GermColors.random(), kind = pick?.kind ?: GermKind.entries.random(), seed = Random.nextFloat() * 6f,
            life = if (vz > 0f) 9f else 1.3f + Random.nextFloat() * 1.1f, scream = scream, vz = vz, album = pick, sixSeven = sixSeven,
        )
        germs += germ
        if (pick != null) chased[pick.id] = (chased[pick.id] ?: 0) + 1
        return germ
    }

    /** Der Zähler zählt ein Monster erst, wenn es weg ist: beim Plopp, aus dem Bild geflogen oder bei der Super-Attacke kaputt (Konni, 26.12.2026). */
    private var countOpen = true

    private fun gone(iter: MutableIterator<FlyingGerm>) {
        iter.remove()
        if (countOpen) monsters++
    }

    private fun animate(dt: Float, u: Float, w: Float, h: Float) {
        lastU = u; lastW = w; lastH = h
        val drag = 1f - 0.7f * dt
        val m = superMove
        val iter = germs.iterator()
        while (iter.hasNext()) {
            val g = iter.next()
            g.age += dt
            if (g.held && m != null) {
                // Hängt erschrocken in der Luft; bei Darth hebt die Macht alle langsam an
                val k = (dt * 5f).coerceAtMost(1f)
                var ty = g.ty
                if ((m == SuperMove.MACHT || m == SuperMove.BLITZEBLANK) && superT > 0.45f) ty -= ((superT - 0.45f) / 1.2f).coerceAtMost(1f) * h * 0.12f
                g.x += (g.tx - g.x) * k
                g.y += (ty - g.y) * k
                g.rot += sin(g.age * 3f + g.ph) * 20f * dt
                if (((m == SuperMove.MACHT || m == SuperMove.BLITZEBLANK) && superT > 0.45f) || (m == SuperMove.FROST && superT > 1.1f)) g.x += sin(g.age * 47f + g.ph) * 0.25f * u
                // Die Welle nimmt jeden mit, den ihre Vorderkante erreicht
                if (m.fate == SuperFate.CARRY && superT > m.hit && g.x < waveFront(superT, w) + w * 0.02f) {
                    g.held = false
                    g.carried = true
                    g.off = w * (0.02f + Random.nextFloat() * 0.16f)
                    g.dy = Random.nextFloat() * h * 0.06f
                }
                continue
            }
            if (g.pop) {
                // Zerplatzt in bunte Tropfen, ab und zu mit PLOPP
                val s = Splat(g.x, g.y, g.color, g.size * g.z * 1.2f, plopp = Random.nextFloat() < 0.25f)
                splats += s
                if (s.plopp) events.onPlopp()
                gone(iter)
                continue
            }
            if (g.sucked) {
                // Wird kleiner und dreht sich in den Fangball hinein
                g.sT += dt
                val k = (g.sT / 0.5f).coerceAtMost(1f)
                val spot = ballSpot(w, h)
                g.x = g.sx + (spot.x - g.sx) * k * k
                g.y = g.sy + (spot.y - g.sy) * k * k
                g.z = 1f - 0.9f * k
                g.rot += 900f * dt
                if (k >= 1f) gone(iter)
                continue
            }
            if (g.carried) {
                g.x = waveFront(superT, w) - g.off
                g.y = waveSurface(g.x, superT, w, h, u) - g.size * 0.3f - g.dy + sin(g.age * 8f) * u
                g.rot += 200f * dt
                if (g.x > w + g.size || !superOn) gone(iter)
                continue
            }
            if (g.blasted) {
                g.x += g.vx * dt
                g.y += g.vy * dt
                g.rot += g.spin * dt
                val sz = g.size * g.z
                if (g.x < -sz || g.x > w + sz || g.y < -sz || g.y > h + sz) gone(iter)
                continue
            }
            g.x += g.vx * dt
            g.y += g.vy * dt
            g.vx *= drag
            g.vy = g.vy * drag + 4f * u * dt
            g.rot += g.spin * dt
            // Perspektive: Größe wächst/schrumpft gleichmäßig, wer näher kommt, driftet auch schneller nach außen
            if (g.vz != 0f) {
                g.z *= 1f + g.vz * dt
                if (g.vz > 0f) { g.vx *= 1f + g.vz * dt * 0.5f; g.vy *= 1f + g.vz * dt * 0.5f }
            }
            val sz = g.size * g.z
            val gone = g.x < -sz || g.x > w + sz || g.y < -sz || g.y > h + sz || g.z < 0.22f
            if (g.vz > 0f && g.z > 4.2f) {
                // Klatscht direkt vor der Kamera an die Scheibe
                splats += Splat(g.x, g.y, g.color, sz.coerceAtMost(22f * u), plopp = true)
                events.onPlopp()
                gone(iter)
            } else if (gone) gone(iter)
            else if (g.age >= g.life) {
                val s = Splat(g.x, g.y, g.color, g.size * g.z, plopp = Random.nextFloat() < 0.4f)
                splats += s
                if (s.plopp) events.onPlopp()
                gone(iter)
            }
        }
        splats.forEach { s -> s.age += dt }
        splats.removeAll { s -> s.age > 0.55f }
    }

    companion object {
        /** Weihnachtsrufe der Monster: nur vom 1. Dezember bis 6. Januar (dann etwa jeder dritte Ruf). */
        val XmasScreams = linkedMapOf(
            "Nicht meine Plätzchen!" to "Nicht meine Plätzchen!",
            "Ich wollte doch nur Lebkuchen!" to "Ich wollte doch nur Lebkuchen!",
            "Der Weihnachtsmann hilft uns bestimmt!" to "Der Weihnachtsmann hilft uns bestimmt!",
            "Mein Lebkuchenhaus!" to "Mein Lebkuchenhaus!",
            "Ich bin doch nur ein Zuckerstern!" to "Ich bin doch nur ein Zucker-Stern!", // zusammen klang es wie „Zug gestern“ (Tablet-Test 22.12.2026)
            "Mir ist kalt! Ich will zurück!" to "Mir ist kalt! Ich will zurück!",
            "Ich schreib dem Christkind einen Brief!" to "Ich schreib dem Christkind einen Brief!",
            "Ho ho ho, nix wie weg!" to "Ho ho ho, nix wie weg!",
            "Mein Schokoladen-Nikolaus!" to "Mein Schokoladen-Nikolaus!",
            "Ich fahr mit dem Schlitten weg!" to "Ich fahr mit dem Schlitten weg!",
            "Schnell, ins Plätzchenglas!" to "Schnell, ins Plätzchenglas!",
            "Rentiere, holt mich hier raus!" to "Rentiere, holt mich hier raus!",
            "Im Schnee ist es auch nicht schön!" to "Im Schnee ist es auch nicht schön!",
            "Ich wollte doch nur\nunterm Tannenbaum wohnen!" to "Ich wollte doch nur unterm Tannenbaum wohnen!",
        )
        /** Was die Monster rufen: Sprechblasen-Text und, wie die Sprachausgabe es sprechen soll (inklusive Weihnachtsrufe). */
        val Screams = linkedMapOf(
            "Hilfe!" to "Hilfe!",
            "Mamaaa!" to "Mamaa!",
            "Aaaah!" to "Aaaaaaa!",
            "Nein, nein, nein!" to "Nein, nein, nein!",
            "Iiiih!" to "Iiiiiii!",
            "Wir hauen ab!" to "Wir hauen ab!",
            "Nicht die Bürste!" to "Nicht die Bürste!",
            "Rettet euch!" to "Rettet euch!",
            "Uaaah!" to "Uaaaaa!",
            "Rette sich, wer kann!" to "Rette sich, wer kann!",
            "Alle raus hier!" to "Alle raus hier!",
            "Die Bürste kommt!" to "Die Bürste kommt!",
            "Ich will zu Mama!" to "Ich will zu Mama!",
            "Schaum! Überall Schaum!" to "Schaum! Überall Schaum!",
            "Oh nein, Zahnpasta!" to "Oh nein, Zahnpasta!",
            "Das kitzelt!" to "Das kitzelt!",
            "Weg hier!" to "Weg hier!",
            "Ich war das nicht!" to "Ich war das nicht!",
            "Nicht so doll!" to "Nicht so doll!",
            "Ich komm wieder!" to "Ich komm wieder!",
            "Wir brauchen Zucker!" to "Wir brauchen Zucker!",
            "Tschüss, Zahn!" to "Tschüss, Zahn!",
            "Mein schönes Versteck!" to "Mein schönes Versteck!",
            "Zu sauber hier!" to "Zu sauber hier!",
            "Ihhhh Zahnpasta!\nDavon wird mir schlecht!\nNix wie weg hier!" to "Iiiiih, Zahnpasta! Davon wird mir schlecht! Nix wie weg hier!",
            "Wer hat das Licht angemacht?" to "Wer hat das Licht angemacht?",
            "Das ist nicht fair!" to "Das ist nicht fair!",
            "Ich bin doch so süß!" to "Ich bin doch so süß!",
            "Igitt, Minze!" to "Igitt, Minze!",
            "Ich hab mich verlaufen!" to "Ich hab mich verlaufen!",
            "Mein Zuckerschloss!" to "Mein Zuckerschloss!",
            "Ich kann nicht schwimmen!" to "Ich kann nicht schwimmen!",
            "Ich wollte nur kuscheln!" to "Ich wollte nur kuscheln!",
            "Wo ist mein Bonbon?" to "Wo ist mein Bonbon?",
            "Abflug!" to "Abflug!",
            "Nicht kitzeln!" to "Nicht kitzeln!",
            "Das sag ich meiner Oma!" to "Das sag ich meiner Oma!",
            "Super Bürsti ist zu stark!" to "Super Bürsti ist zu stark!",
            "Ich hol den Boss!" to "Ich hol den Boss!",
            "So ein Schaumschläger!" to "So ein Schaumschläger!",
            "Ich will nach Hause!" to "Ich will nach Hause!",
            "Mir ist schwindelig!" to "Mir ist schwindelig!",
            "Schnell, versteckt euch!" to "Schnell, versteckt euch!",
            "Schaumparty? Nein danke!" to "Schaumparty? Nein danke!",
            "Meine Frisur!" to "Meine Frisur!",
            "Ich war nur zu Besuch!" to "Ich war nur zu Besuch!",
            "Das war mein Lieblingszahn!" to "Das war mein Lieblingszahn!",
            "Ich komm nie wieder!" to "Ich komm nie wieder!",
            // Neu am 26.11.2026
            "Ich putz mir nie die Zähne!" to "Ich putz mir nie die Zähne!",
            "Mein Zahn, mein Zuhause!" to "Mein Zahn, mein Zuhause!",
            "Ich bin nur ein kleiner Krümel!" to "Ich bin nur ein kleiner Krümel!",
            "Darf ich wenigstens\nmein Gummibärchen mitnehmen?" to "Darf ich wenigstens mein Gummibärchen mitnehmen?",
            "Ich hab doch Hausaufgaben!" to "Ich hab doch Hausaufgaben!",
            "Das ist mein Mittagsschlaf!" to "Das ist mein Mittagsschlaf!",
            "Ich ruf die Zahnfee an!" to "Ich ruf die Zahnfee an!",
            "Bürsti, wir können\ndoch Freunde sein!" to "Bürsti! Wir können doch Freunde sein!", // mit Komma wurde „Bürsti“ verschluckt
            "Ich bin allergisch gegen sauber!" to "Ich bin allergisch gegen sauber!",
            "Mein Pudding wartet auf mich!" to "Mein Pudding wartet auf mich!",
            "Hier riecht es nach Minze, igitt!" to "Hier riecht es nach Minze, igitt!",
            "Ich bin zu jung zum Schrubben!" to "Ich bin zu jung zum Schrubbenn!", // sonst „Schroben“
            "Der hat ja eine Krone auf!" to "Der hat ja eine Krone auf!",
            "Ein Pirat! Alle Mann von Bord!" to "Ein Pirat! Alle Mann von Bord!",
            "Hilfe, ein Zauberer!" to "Hilfe, ein Zauberer!",
            "Hör auf zu tanzen,\ndas macht mir Angst!" to "Hör auf zu tanzen, das macht mir Angst!",
            "Mit Sonnenbrille sieht er\nnoch gefährlicher aus!" to "Mit Sonnenbrille sieht er noch gefährlicher aus!",
            "Ich sag es dem Riesen-Boss!" to "Ich sag es dem Riesen-Boss!",
            "Der Boss ist auch nicht mehr da!" to "Der Boss ist auch nicht mehr da!",
            "Woher kommt dieses Ei?" to "Woher kommt dieses Ei?",
            "Unser Schatz!\nDen kriegst du nicht!" to "Unser Schatz! Den kriegst du nicht!",
            "Ich flieg in die Badewanne!" to "Ich flieg in die Badewanne!",
            "Bis morgen, du Bürste!" to "Bis morgen, du Bürste!",
            "Ich zieh in den Mülleimer!" to "Ich zieh in den Mülleimer!",
            // Neu am 21.12.2026: mit der normalen Monster-Stimme in Lautschrift, „Champa“ wie „Tschampa“
            "Six seven!" to "Sicks sewwen!",
            "Champa Krampa!" to "Tschampa Krampa!",
        ).apply { putAll(XmasScreams); putAll(de.putzalarm.app.Marken.monsterRufe) }
        /** Konni, 2026-12-21: „Six seven“ (mit den Ärmchen) und „Champa Krampa“ kommen zufällig wie alle anderen Rufe. */
        const val SixSeven = "Six seven!"
        private val NormalScreams = Screams.keys.filter { it !in XmasScreams }
        fun pickScream(): String =
            if (de.putzalarm.app.ui.art.isChristmasSeason() && Random.nextFloat() < 0.35f) XmasScreams.keys.random() else NormalScreams.random()
        val ZoneLines = listOf("Los! Erst oben!", "Jetzt die andere Seite oben!", "Jetzt unten!", "Und jetzt die andere Seite unten!")
    }
}
