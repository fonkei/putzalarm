package de.putzalarm.app.ui.screens

import de.putzalarm.app.ui.theme.softCard
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import android.media.MediaPlayer
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import de.putzalarm.app.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import de.putzalarm.app.audio.Sfx
import de.putzalarm.app.audio.Voice
import de.putzalarm.app.camera.CameraPreview
import de.putzalarm.app.camera.FaceMotionAnalyzer
import de.putzalarm.app.camera.FaceReading
import de.putzalarm.app.data.Child
import de.putzalarm.app.ui.art.GermImage
import de.putzalarm.app.ui.art.Icon
import de.putzalarm.app.ui.art.IconArt
import de.putzalarm.app.ui.art.JawHud
import de.putzalarm.app.ui.art.HeroPose
import de.putzalarm.app.ui.art.Mascot
import de.putzalarm.app.ui.art.drawGerm
import de.putzalarm.app.ui.art.drawCrown
import de.putzalarm.app.ui.art.drawGiant
import de.putzalarm.app.ui.art.drawStar
import de.putzalarm.app.ui.art.drawToothbrush
import de.putzalarm.app.ui.theme.ComicButton
import de.putzalarm.app.ui.theme.Lilita
import de.putzalarm.app.ui.theme.LocalU
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.comic
import de.putzalarm.app.ui.theme.lilita
import de.putzalarm.app.ui.theme.nunito
import de.putzalarm.app.ui.theme.u
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Der Putz-Bildschirm. Die Frontkamera zeigt das Kind, aus dem erkannten Mund fliegen
 * Bakterien heraus, solange es schrubbt. Ohne Kamera-Erlaubnis läuft eine Variante mit Maskottchen.
 */
@Composable
fun BrushScreen(
    child: Child,
    cameraAllowed: Boolean,
    sensitivity: de.putzalarm.app.data.Sensitivity,
    showMeter: Boolean,
    music: Boolean,
    /** Signature-Moves an (Elternbereich); aus = keine Blitz-Leiste. Das Testprofil hat sie immer. */
    superMoves: Boolean = true,
    voice: Voice,
    sfx: Sfx,
    giant: de.putzalarm.app.data.Giant? = null,
    /** Vorher Mund ausgespült: kommt als Extra-Stern ins Ergebnis. */
    rinsed: Boolean = false,
    onFinished: (SessionResult) -> Unit,
    onQuit: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val finished by rememberUpdatedState(onFinished)
    var cameraOk by remember { mutableStateOf(cameraAllowed) }
    // Elektrische Zahnbürste: zusätzlich die Handerkennung (nur dann, sonst bleibt alles wie bisher)
    val appContext = LocalContext.current.applicationContext
    val analyzer = remember {
        if (!cameraAllowed) null
        else FaceMotionAnalyzer(if (child.electric) de.putzalarm.app.camera.HandDetector(appContext) else null)
    }
    DisposableEffect(Unit) { onDispose { analyzer?.close() } }

    // Signature-Move des Kostüms, das Bürsti gerade trägt (Konni, 21.12.2026).
    // Testmodus nur im Profil „Konni“ (oder „Test“): alle Moves nacheinander, die Leiste ist nach 4 Sekunden voll,
    // auch ohne Schrubben. Dabei wird nichts freigeschaltet oder gespeichert, Bürsti zieht das Kostüm nur für den Move an.
    val superTest = child.name.trim().let { it.equals("Konni", ignoreCase = true) || it.equals("Test", ignoreCase = true) }
    val ownMove = SuperMove.of(de.putzalarm.app.ui.art.LocalOutfit.current.costume)
    // Im Testmodus geht es in der nächsten Runde dort weiter, wo die letzte aufgehört hat (auch nach einem Neustart)
    val testPrefs = LocalContext.current.getSharedPreferences("supermove_test", android.content.Context.MODE_PRIVATE)
    val testMoves = SuperMove.entries.filter { it.costume in de.putzalarm.app.ui.art.Costume.Available }
    val moveList = if (superTest) testMoves.let { all -> val i = testPrefs.getInt("next", 0).mod(all.size); all.drop(i) + all.take(i) }
    else if (superMoves) listOfNotNull(ownMove) else emptyList()
    val game = remember {
        BrushGame(child.brushSeconds, object : GameEvents {
            override fun onCountdown(n: Int) = if (n == 0) sfx.go() else sfx.beep()
            override fun onZone(zone: Int) {
                sfx.ding()
                voice.say(BrushGame.ZoneLines[zone])
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            override fun onScream(text: String): Boolean = sfx.scream(text)
            override fun onPlopp() = sfx.plopp()
            override fun onCombo() = sfx.combo()
            override fun onIdle() = voice.say("Schrubb, schrubb! Die Monster verstecken sich!")
            override fun onFinish() {
                sfx.fanfare()
                voice.say("Fertig! Super geputzt, ${child.name}!")
            }
            override fun onGiantArrive(giant: de.putzalarm.app.data.Giant) {
                sfx.combo()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                voice.say("Achtung! Ein Riesen-Boss! Das ist ${giant.name}! Schrubb ganz kräftig, dann besiegst du ihn!")
            }
            override fun onGiantHit() = sfx.plopp()
            override fun onGiantBeaten(giant: de.putzalarm.app.data.Giant) {
                sfx.fanfare()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                voice.say("Boss besiegt! ${giant.name} ist weg! Du bist der Größte!")
            }
            override fun onSuper(move: SuperMove) {
                if (superTest) testPrefs.edit().putInt("next", (testMoves.indexOf(move) + 1) % testMoves.size).apply()
                sfx.superPower()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                voice.say(move.shout, move.pitch)
            }
            override fun onSuperHit(move: SuperMove) {
                if (move == SuperMove.GEHEUL) sfx.wolfHeul() else sfx.superBoom(if (move == SuperMove.WELLE) 0.8f else 1f)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }, album = child.stickers.mapNotNull { de.putzalarm.app.data.Monsters.getOrNull(it) }, giant = giant,
            superMoves = moveList, superSeconds = if (superTest) 4f else null, superWithoutBrushing = superTest)
    }
    // 20. bis 24. Dezember: Der Weihnachtsschlitten fliegt mehrmals vorbei, der Weihnachtsmann ruft „Ho, ho, ho!“
    val sleigh = remember {
        if (!isSleighTime()) null
        else SleighFlights(child.brushSeconds) { first -> voice.say(if (first) "Ho, ho, ho! Frohe Weihnachten!" else "Ho, ho, ho!", 0.7f) }
    }
    var paused by remember { mutableStateOf(false) }
    // Bilder vorab im Hintergrund entpacken: Boss, Schlitten und das Kostüm des nächsten Signature-Moves.
    // Vorher wurden sie erst beim ersten Zeichnen geladen, das gab Ruckler bis 330 ms (Tablet-Test 22.12.2026).
    val ownCostume = de.putzalarm.app.ui.art.LocalOutfit.current.costume
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            runCatching { de.putzalarm.app.ui.art.Sprites.warmExtras(giant?.id, sleigh != null) }
        }
        var warmed: SuperMove? = null
        while (true) {
            val m = game.superMove
            if (m != null && m != warmed && !game.superOn) {
                val old = warmed
                warmed = m
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    runCatching {
                        if (old != null && old.costume != m.costume && old.costume != ownCostume) {
                            de.putzalarm.app.ui.art.Sprites.dropCostume(old.costume)
                        }
                        val poses = buildSet {
                            add(m.before); add(m.after)
                            if (m == SuperMove.FALLRUECKZIEHER) add(de.putzalarm.app.ui.art.HeroPose.RUN)
                        }
                        de.putzalarm.app.ui.art.Sprites.warmMove(m.costume, poses)
                    }
                }
            }
            delay(400)
        }
    }
    // Lustige Putzmusik, leise unter Ansagen und Monster-Rufen; läuft nur, solange geputzt wird
    val context = LocalContext.current
    val player = remember {
        if (!music) null else MediaPlayer.create(context, R.raw.putzmusik)?.apply {
            isLooping = true
            setVolume(0.3f, 0.3f)
        }
    }
    DisposableEffect(player) { onDispose { player?.release() } }
    LaunchedEffect(game.phase, paused) {
        val p = player ?: return@LaunchedEffect
        if (game.phase == Phase.RUN && !paused) p.start() else if (p.isPlaying) p.pause()
    }
    var viewSize by remember { mutableStateOf(Size.Zero) }
    val track = remember { Tracking() }
    val unitPx = with(LocalDensity.current) { LocalU.current.toPx() }

    BackHandler { paused = true }

    LaunchedEffect(Unit) {
        sfx.beep()
        var last = 0L
        var active = false
        var onTime = 0f
        var offTime = 0f
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                if (paused || viewSize == Size.Zero) return@withFrameNanos
                val w = viewSize.width
                val h = viewSize.height
                val r = analyzer?.latest?.get() ?: FaceReading()
                track.face = r
                val fresh = System.currentTimeMillis() - r.timeMs < 1500
                // Putzen zählt nur mit erkanntem Gesicht und deutlicher Bewegung am Mund,
                // die kurz anhält. So fliegt nichts, wenn das Kind nur still in die Kamera schaut.
                val face = cameraOk && fresh && r.hasFace
                // Elektrische Zahnbürste: Eine Hand am Mund zählt wie kräftiges Schrubben (Schrubben zählt auch weiter)
                val hand = child.electric && face && r.handAtMouth
                onTime = if (face && (hand || r.motion > sensitivity.on)) onTime + dt else 0f
                offTime = if (!face || (!hand && r.motion < sensitivity.off)) offTime + dt else 0f
                active = when {
                    !cameraOk -> true
                    !active -> onTime > 0.25f
                    else -> offTime < 0.6f
                }
                track.active = active
                val target = if (cameraOk && fresh && r.hasFace) toView(r, w, h) else Offset(w / 2, h * 0.55f)
                val m = track.mouth
                track.mouth = if (m == Offset.Zero) target else m + (target - m) * 0.35f
                // Elektrisch gleichmäßig mittelstark: so viele Monster wie bei ordentlichem Schrubben, und die
                // Attacken-Leiste lädt in voller Geschwindigkeit (BrushGame.chargeSuper), solange die Hand am Mund ist
                val intensity = if (!cameraOk) 0.5f else if (hand) max(ElectricIntensity, r.strength) else if (face) r.strength else 0f
                game.step(dt, active, intensity, track.mouth, unitPx, w, h)
                if (game.phase == Phase.RUN) sleigh?.step(game.elapsed)
            }
        }
    }
    LaunchedEffect(game.phase) {
        if (game.phase == Phase.DONE) {
            delay(2600)
            // Den Schluss-Spruch ausreden lassen, bevor das Ergebnis kommt (höchstens 8 Sekunden warten)
            var waited = 0
            while (voice.speaking && waited < 8000) { delay(100); waited += 100 }
            delay(300)
            finished(game.result.copy(rinsed = rinsed))
        }
    }

    Box(Modifier.fillMaxSize().background(M.Cream)) {
        if (cameraOk && analyzer != null) {
            CameraPreview(Modifier.fillMaxSize(), analyzer = analyzer, onError = { cameraOk = false })
        } else {
            DottedBackground(M.Cream) {
                Mascot(Modifier.align(Alignment.Center).fillMaxSize(0.62f), pose = HeroPose.FLEX)
            }
        }
        GameLayer(
            game, track, cameraOk, if (showMeter) sensitivity else null,
            Modifier.fillMaxSize().onSizeChanged { viewSize = Size(it.width.toFloat(), it.height.toFloat()) }.graphicsLayer {
                // Nach dem Hulk-Aufprall wackelt alles (nur Spiel-Ebene, das Kamerabild bleibt ruhig)
                @Suppress("UNUSED_VARIABLE") val tick = game.frame
                val o = superShake(game, unitPx)
                translationX = o.x
                translationY = o.y
            },
        )
        SuperHero(game, unitPx)
        sleigh?.let { SleighLayer(it) }
        Hud(game, Modifier.fillMaxSize(), cameraOk, onPause = { paused = true })
        if (game.phase == Phase.COUNTDOWN) CountdownOverlay(game.countdown)
        if (game.phase == Phase.DONE) DoneOverlay()
        if (paused) PauseOverlay(onResume = { paused = false }, onQuit = { voice.stop(); onQuit() })
    }
}

/** Kleines Gesicht für die Messanzeige (Kreis mit Augen und Mund). */
internal fun DrawScope.drawFaceMark(c: Offset, r: Float, color: Color) {
    drawCircle(color, r, c)
    drawCircle(M.Ink, r * 0.14f, c + Offset(-r * 0.36f, -r * 0.2f))
    drawCircle(M.Ink, r * 0.14f, c + Offset(r * 0.36f, -r * 0.2f))
    drawArc(M.Ink, 20f, 140f, false, c + Offset(-r * 0.45f, -r * 0.25f), Size(r * 0.9f, r * 0.8f), style = Stroke(r * 0.14f, cap = StrokeCap.Round))
}

/** Kleine Hand für die Messanzeige: Handfläche, vier Finger und Daumen; [crossed] = rot durchgestrichen. */
internal fun DrawScope.drawHandMark(c: Offset, r: Float, color: Color, crossed: Boolean = false) {
    val fw = r * 0.34f
    for (i in 0 until 4) {
        val x = c.x - r * 0.56f + i * r * 0.37f
        val len = if (i == 1 || i == 2) r * 1.05f else r * 0.85f
        drawLine(color, Offset(x, c.y), Offset(x, c.y - len), fw, StrokeCap.Round)
    }
    drawLine(color, Offset(c.x - r * 0.5f, c.y + r * 0.35f), Offset(c.x - r * 1.0f, c.y - r * 0.15f), fw, StrokeCap.Round)
    drawRoundRect(color, Offset(c.x - r * 0.72f, c.y - r * 0.15f), Size(r * 1.44f, r * 1.05f), CornerRadius(r * 0.4f))
    if (crossed) drawLine(Color.White, c + Offset(-r, r), c + Offset(r, -r * 1.1f), r * 0.2f, StrokeCap.Round)
}

/** Wie stark eine Hand am Mund mit elektrischer Zahnbürste zählt (0 bis 1, wie [FaceReading.strength]). */
private const val ElectricIntensity = 0.5f

/** Wird pro Bild beschrieben und nur beim Zeichnen gelesen, damit nicht jedes Bild neu komponiert wird. */
private class Tracking {
    var face = FaceReading()
    var mouth = Offset.Zero
    var active = false
}

/** Rechnet Mund-Koordinaten aus dem Kamerabild auf den Bildschirm um (Füllen + Spiegeln wie die Vorschau). */
private fun toView(r: FaceReading, w: Float, h: Float): Offset = toViewPoint(r, r.mouthX, r.mouthY, w, h)

/** Wie [toView], für einen beliebigen Punkt (normiert im aufrechten Kamerabild). */
private fun toViewPoint(r: FaceReading, x: Float, y: Float, w: Float, h: Float): Offset {
    val iw = r.imageW.toFloat()
    val ih = r.imageH.toFloat()
    val sc = max(w / iw, h / ih)
    val dx = (w - iw * sc) / 2
    val dy = (h - ih * sc) / 2
    return Offset(w - (x * iw * sc + dx), y * ih * sc + dy)
}

@Composable
private fun GameLayer(game: BrushGame, track: Tracking, cameraOk: Boolean, meter: de.putzalarm.app.data.Sensitivity?, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val errorStyle = TextStyle(fontSize = with(LocalDensity.current) { (LocalU.current * 1.3f).toSp() }, color = Color.White)
    // Kontur und Füllung getrennt messen: TextMeasurer legt Layouts, die sich nur in Farbe oder Stift unterscheiden,
    // im Zwischenspeicher zusammen. Dann teilen sie sich den Stift, und auf dem Tablet kam die Füllung als Kontur heraus.
    val outlineMeasurer = rememberTextMeasurer()
    val unit = LocalU.current
    val density = LocalDensity.current
    val bubbleStyle = TextStyle(fontFamily = Lilita, fontSize = with(density) { (unit * 2.1f).toSp() }, color = Color(0xFF2A1033))
    val ploppStyle = TextStyle(fontFamily = Lilita, fontSize = with(density) { (unit * 3.4f).toSp() }, color = M.Yellow)
    val ploppOutline = ploppStyle.copy(color = M.Ink, drawStyle = Stroke(with(density) { (unit * 0.7f).toPx() }))
    // Comic-Wort beim Signature-Move (z. B. „SMASH!“)
    val superStyle = TextStyle(fontFamily = de.putzalarm.app.ui.theme.Bangers, fontSize = with(density) { (unit * 17f).toSp() }, color = Color(0xFF7BDC5A))
    val superOutline = superStyle.copy(color = M.Ink, drawStyle = Stroke(with(density) { (unit * 2.4f).toPx() }, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    Canvas(modifier) {
        @Suppress("UNUSED_VARIABLE") val tick = game.frame
        val face = track.face
        val mouth = track.mouth
        val u = unit.toPx()
        // Rahmen um den erkannten Mund nur mit Messanzeige (zum Prüfen der Erkennung), sonst stört er nur
        if (meter != null && cameraOk && face.hasFace && game.phase != Phase.DONE) drawMouthBrackets(mouth, face, u)
        for (s in game.splats) {
            val k = s.age / 0.55f
            for ((a, dist, r) in s.drops) {
                val d = s.size * dist * (0.3f + k)
                drawCircle(s.color, s.size * r * (1f - k * 0.6f), Offset(s.x + kotlin.math.cos(a) * d, s.y + sin(a) * d), alpha = 1f - k)
            }
            if (s.plopp) {
                val layout = outlineMeasurer.measure("PLOPP!", ploppOutline)
                val tl = Offset(s.x - layout.size.width / 2, s.y - layout.size.height / 2 - k * 2 * u)
                drawText(layout, color = M.Ink, topLeft = tl, alpha = 1f - k, drawStyle = ploppOutline.drawStyle)
                drawText(measurer.measure("PLOPP!", ploppStyle), color = M.Yellow, topLeft = tl, alpha = 1f - k, drawStyle = androidx.compose.ui.graphics.drawscope.Fill)
            }
        }
        drawSuperBack(game, u)
        // Weiter hinten zuerst, damit die nahen Monster vorne drüber fliegen
        for (g in game.germs.sortedBy { it.z }) {
            val pop = (g.age / 0.25f).coerceAtMost(1f)
            val grow = if (pop < 1f) pop * 1.15f else 1f + 0.15f * (1f - ((g.age - 0.25f) / 0.2f).coerceIn(0f, 1f))
            drawGerm(
                Offset(g.x, g.y), g.size * g.z * grow, g.color, g.kind, g.seed, g.rot,
                wiggle = sin(g.age * if (g.sixSeven) 13f else 18f), look = sin(g.age * 7f), pattern = g.pattern, sixSeven = g.sixSeven,
            )
            // Alte Bekannte aus dem Album: seltene tragen ihre Krone auch beim Wegfliegen
            if (g.album?.rare == true) {
                val sz = g.size * g.z * grow
                // Die Krone dreht sich mit dem Monster mit
                rotate(g.rot, Offset(g.x, g.y)) { drawCrown(Offset(g.x, g.y - sz * 0.62f), sz * 0.42f) }
            }
        }
        drawGiantLayer(game, u, size.height)
        // Sprechblasen erst nach allen Monstern und dem Boss malen, sonst verdeckt das nächste Monster die Schrift
        // (Tablet-Test 22.12.2026). Die Blase bleibt ganz im Bild.
        for (g in game.germs) {
            if (g.scream != null && g.age in 0.05f..1.1f) {
                val layout = measurer.measure(g.scream, bubbleStyle)
                val pw = layout.size.width + 1.8f * u
                val ph = layout.size.height + 1f * u
                var x = (g.x - pw / 2).coerceIn(u, (size.width - pw - u).coerceAtLeast(u))
                val y = (g.y - g.size * g.z * 0.6f - ph).coerceAtLeast(u)
                // Nicht unter die Anzeigen (zweiter Tablet-Test 22.12.2026: „…stark!“ steckte halb unter dem Gebiss-Kasten).
                // Gebiss-Kasten links mittig (bis 21,5 u breit, etwa ±8 u hoch), Zähler oben links, Uhr und Leiste oben rechts.
                val mid = size.height / 2
                if (y < mid + 8.5f * u && y + ph > mid - 8.5f * u) x = max(x, 22.5f * u)
                if (y < 10f * u) x = max(x, 19f * u)
                if (y < 22f * u) x = min(x, size.width - 20f * u - pw)
                x = x.coerceAtLeast(u)
                val tl = Offset(x, y)
                drawRoundRect(Color.Black.copy(alpha = 0.18f), tl + Offset(0f, 0.3f * u), Size(pw, ph), CornerRadius(1.2f * u))
                drawRoundRect(Color.White, tl, Size(pw, ph), CornerRadius(1.2f * u))
                drawText(layout, topLeft = tl + Offset(0.9f * u, 0.5f * u))
            }
        }
        drawSuperFront(game, u) { w, c -> outlineMeasurer.measure(w, superOutline) to measurer.measure(w, superStyle.copy(color = c)) }
        // Hinweis, wenn das Kind aufhört zu schrubben: eine wackelnde Bürste neben dem Mund
        // Nicht während des Signature-Moves: da lag sie sonst mitten auf Super Bürsti (Tablet-Test 22.12.2026)
        if (game.idle && game.phase == Phase.RUN && !game.superOn) {
            val wob = sin(game.time * 14f) * 1.2f * u
            translate(mouth.x + 9 * u + wob, mouth.y + 2 * u) {
                scale(u / 9f, u / 9f, Offset.Zero) { rotate(-20f, Offset.Zero) { drawToothbrush() } }
            }
        }
        // Messanzeige für Eltern: Balken = Bewegung am Mund, Strich = Schwelle, Punkt oben = Gesicht erkannt
        if (meter != null) {
            // Rechts neben dem Gebiss-Kasten (der links mittig sitzt: 3,5 u Rand + 18 u breit), damit er den Balken nicht verdeckt
            val bx = 23.5f * u
            val bh = 22f * u
            val top = size.height / 2 - bh / 2
            val bwid = 2.2f * u
            drawRoundRect(Color.Black.copy(alpha = 0.45f), Offset(bx, top), Size(bwid, bh), CornerRadius(0.6f * u))
            val lv = face.motion.coerceIn(0f, 1f)
            drawRoundRect(if (track.active) M.Mint else M.Pink, Offset(bx, top + bh * (1f - lv)), Size(bwid, bh * lv), CornerRadius(0.6f * u))
            val ty = top + bh * (1f - meter.on)
            drawLine(Color.White, Offset(bx - 0.6f * u, ty), Offset(bx + bwid + 0.6f * u, ty), 0.35f * u)
            // Oben ein Gesicht: grün = Gesicht erkannt, rot = keins
            drawFaceMark(Offset(bx + bwid / 2, top - 2.2f * u), 1.5f * u, if (face.hasFace) M.Mint else Color.Red)
            // Unten (nur elektrische Zahnbürste) eine Hand: gelb = Hand am Mund, grau = Erkennung läuft, aber keine Hand
            // am Mund, blass blinkend = Erkennung lädt noch, rot durchgestrichen = Erkennung ausgefallen
            face.handStatus?.let { st ->
                val c = Offset(bx + bwid / 2, top + bh + 2.4f * u)
                when {
                    st == de.putzalarm.app.camera.HandDetector.Status.FAILED -> drawHandMark(c, 1.6f * u, Color.Red, crossed = true)
                    st == de.putzalarm.app.camera.HandDetector.Status.STARTING ->
                        drawHandMark(c, 1.6f * u, Color.White.copy(alpha = 0.25f + 0.25f * sin(game.time * 6f)))
                    face.handAtMouth -> drawHandMark(c, 1.6f * u, M.Yellow)
                    else -> drawHandMark(c, 1.6f * u, Color(0xFFB4B4C4))
                }
                // Ausgefallen: den genauen Fehler klein darunter, damit man ihn ohne PC ablesen kann
                face.handError?.let { err ->
                    val layout = measurer.measure(
                        err, errorStyle,
                        constraints = androidx.compose.ui.unit.Constraints(maxWidth = (40f * u).toInt()),
                    )
                    drawRect(Color.Black.copy(alpha = 0.6f), Offset(bx - 0.5f * u, c.y + 2.2f * u), Size(layout.size.width + u, layout.size.height + 0.6f * u))
                    drawText(layout, topLeft = Offset(bx, c.y + 2.5f * u))
                }
                // Gestrichelter Rahmen = Bereich, in dem die Hand zählt
                if (face.hasFace && st == de.putzalarm.app.camera.HandDetector.Status.RUNNING) {
                    val (x0, y0, x1, y1) = de.putzalarm.app.camera.HandDetector.searchBox(face.mouthX, face.mouthY, face.faceW, face.faceH)
                    val a = toViewPoint(face, x0, y0, size.width, size.height)
                    val b = toViewPoint(face, x1, y1, size.width, size.height)
                    drawRect(
                        if (face.handAtMouth) M.Yellow else Color.White.copy(alpha = 0.6f),
                        Offset(min(a.x, b.x), min(a.y, b.y)), Size(kotlin.math.abs(b.x - a.x), kotlin.math.abs(b.y - a.y)),
                        style = Stroke(0.3f * u, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(u, 0.7f * u))),
                    )
                }
            }
        }
        // Comic-Rahmen
        val bw = 1.6f * u
        drawRoundRect(M.Yellow, Offset(bw / 2, bw / 2), Size(size.width - bw, size.height - bw), CornerRadius(2f * u), style = Stroke(bw))
        drawRoundRect(M.Ink, Offset(bw, bw), Size(size.width - 2 * bw, size.height - 2 * bw), CornerRadius(1.2f * u), style = Stroke(0.5f * u))
    }
}

/** Der große Super Bürsti beim Signature-Move: springt ins Bild und macht seinen Kostüm-Move. */
@Composable
private fun SuperHero(game: BrushGame, unitPx: Float) {
    val m = game.superMove ?: return
    if (!game.superOn) return
    // Bürsti trägt beim Move das Kostüm des Moves (im Testmodus auch eins, das das Kind noch nicht hat; nichts wird gespeichert)
    val own = de.putzalarm.app.ui.art.LocalOutfit.current
    val look = if (own.costume == m.costume) own else own.copy(costume = m.costume, gear = emptyList())
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        // Neu aufbauen bei jedem Bewegungswechsel, damit ein ruhiges Bild immer dasselbe ist
        androidx.compose.runtime.key(game.superPose) { Mascot(
            Modifier.align(Alignment.TopStart).fillMaxHeight(SuperMove.HeroHeight).graphicsLayer {
                @Suppress("UNUSED_VARIABLE") val tick = game.frame
                val p = m.hero(game.superT, w, h, unitPx)
                val o = superShake(game, unitPx)
                translationX = p.x - size.width / 2 + o.x
                translationY = p.y - size.height + o.y
                rotationZ = m.heroRotation(game.superT)
                alpha = if (m.heroVisible(game.superT)) 1f else 0f
            },
            pose = game.superPose,
            outfit = look,
            // Karate hat nur vier weit auseinanderliegende Bilder, das ruckelt groß im Bild: dann ein ruhiges Wurf-Bild
            still = game.superPose == HeroPose.KARATE,
            // Wie beim Putzen sonst auch: fertige Bilder, damit Kamera und Erkennung flüssig bleiben
            live3D = false,
        ) }
    }
}

/** Der Riesen-Boss: fliegt ein, wackelt, blitzt bei Treffern rot, hat einen Lebensbalken und zerplatzt in Sterne. */
private fun DrawScope.drawGiantLayer(game: BrushGame, u: Float, h: Float) {
    val g = game.giant ?: return
    val phase = game.giantPhase
    if (phase == GiantPhase.WAITING) return
    val t = game.giantT
    val base = game.giantPos
    val size = h * 0.44f
    // Sterne vom Mund zum Boss (in einem Bogen)
    for (s in game.shots) {
        val k = s.t
        val p = Offset(s.from.x + (base.x - s.from.x) * k, s.from.y + (base.y - s.from.y) * k - sin(k * 3.1416f) * 8f * u)
        drawStar(p, (2.6f + 1.4f * k) * u)
    }
    when (phase) {
        GiantPhase.ARRIVING -> {
            // Kommt von oben herab und landet mit einem Hopser
            val k = (t / 1.2f).coerceIn(0f, 1f)
            val ease = 1f - (1f - k) * (1f - k) * (1f - k)
            val y = base.y - (1f - ease) * h * 0.7f
            val squash = if (t in 1.2f..1.6f) 1f - 0.18f * sin((t - 1.2f) / 0.4f * 3.1416f) else 1f
            drawGiant(g.id, Offset(base.x, y), size, frame = ((game.time * 4).toInt() and 1), squash = squash)
        }
        GiantPhase.FIGHT -> {
            val shake = game.giantHit * sin(game.time * 60f) * 1.2f * u
            val bob = sin(game.time * 2.4f) * 1.2f * u
            drawGiant(
                g.id, Offset(base.x + shake, base.y + bob), size, frame = ((game.time * 3).toInt() and 1),
                rotation = sin(game.time * 1.7f) * 5f, hit = game.giantHit,
            )
            // Lebensbalken über dem Boss
            val bw = size * 0.7f
            val bh = 2.2f * u
            val tl = Offset(base.x - bw / 2, base.y - size * 0.55f)
            val left = (game.giantHp / game.giantHpMax).coerceIn(0f, 1f)
            drawRoundRect(Color(0xFFE9DCFF), tl, Size(bw, bh), CornerRadius(bh / 2))
            drawRoundRect(if (left > 0.3f) Color(0xFFFF3B30) else Color(0xFFFFB627), tl, Size(bw * left.coerceAtLeast(0.05f), bh), CornerRadius(bh / 2))
            drawRoundRect(M.Ink, tl, Size(bw, bh), CornerRadius(bh / 2), style = Stroke(0.45f * u))
        }
        GiantPhase.BEATEN -> {
            // Dreht sich, schrumpft und zerplatzt in einen Sternenregen
            val k = (t / 0.9f).coerceIn(0f, 1f)
            if (k < 1f) drawGiant(g.id, base, size * (1f - k), rotation = k * 540f, hit = 1f - k)
            val burst = (t / 1.6f).coerceIn(0f, 1f)
            if (burst < 1f) for (i in 0 until 14) {
                val a = i / 14f * 6.283f
                val r = size * (0.15f + 0.75f * burst)
                drawStar(Offset(base.x + kotlin.math.cos(a) * r, base.y + sin(a) * r), (3.6f - 1.5f * burst) * u, alpha = 1f - burst)
            }
        }
        GiantPhase.ESCAPED -> {
            // Haut nach oben ab
            if (t < 1.4f) drawGiant(g.id, Offset(base.x, base.y - t * t * h * 0.6f), size, frame = ((game.time * 6).toInt() and 1), rotation = sin(game.time * 9f) * 8f)
        }
        GiantPhase.WAITING -> Unit
    }
}

private fun DrawScope.drawMouthBrackets(mouth: Offset, face: FaceReading, u: Float) {
    val w = max(14f * u, face.faceW * size.width * 0.75f)
    val h = w * 0.62f
    val l = mouth.x - w / 2
    val t = mouth.y - h / 2
    val arm = 2.4f * u
    val sw = 0.5f * u
    val c = Color.White.copy(alpha = 0.9f)
    for ((x, sx) in listOf(l to 1f, l + w to -1f)) for ((y, sy) in listOf(t to 1f, t + h to -1f)) {
        drawLine(c, Offset(x, y), Offset(x + sx * arm, y), sw, StrokeCap.Round)
        drawLine(c, Offset(x, y), Offset(x, y + sy * arm), sw, StrokeCap.Round)
    }
}

@Composable
private fun Hud(game: BrushGame, modifier: Modifier, cameraOk: Boolean, onPause: () -> Unit) {
    Box(modifier.padding(3.5.u)) {
        // Punkte
        Row(
            Modifier.align(Alignment.TopStart).padding(bottom = 0.55.u).comic(Color.White, 5.u, 0.32.u, 0.55.u).padding(start = 0.8.u, end = 2.2.u, top = 0.6.u, bottom = 0.6.u),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.u),
        ) {
            GermImage(Color(0xFF7BDC5A), de.putzalarm.app.ui.art.GermKind.BLOB, Modifier.size(5.4.u), seed = 3f)
            BasicText("${game.monsters}", style = lilita(4.6))
        }
        // Timer
        Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.CenterHorizontally) {
            TimerRing(game, Modifier.size(14.u))
            if (game.superMove != null) {
                Spacer(Modifier.height(1.2.u))
                Canvas(Modifier.size(16.u, 3.u)) {
                    @Suppress("UNUSED_VARIABLE") val tick = game.frame
                    drawSuperMeter(game)
                }
            }
            Spacer(Modifier.height(2.u))
            ComboBadge(game.combo)
        }
        // Gebiss mit aktiver Zone
        Box(
            Modifier.align(Alignment.CenterStart).width(18.u).padding(bottom = 0.55.u).comic(Color.White, 3.u, 0.32.u, 0.55.u).padding(1.2.u),
        ) {
            JawHud(if (game.phase == Phase.DONE) -1 else game.zone, game.zoneDone, Modifier.fillMaxWidth())
        }
        // Super Bürsti feuert unten rechts an und jubelt bei jeder Combo und am Ende
        var cheer by remember { mutableStateOf(false) }
        LaunchedEffect(game.combo) {
            if (game.combo >= 2) { cheer = true; delay(1600); cheer = false }
        }
        // Während des Signature-Moves steht Bürsti groß im Bild (SuperHero), hier unten ist er dann weg
        if (game.phase != Phase.COUNTDOWN && !game.superOn) {
            Mascot(
                Modifier.align(Alignment.BottomEnd).fillMaxHeight(0.36f).offset(x = 3.u, y = 2.u),
                pose = when {
                    cheer || game.phase == Phase.DONE || game.giantPhase == GiantPhase.BEATEN -> HeroPose.JUBEL
                    game.giantPhase == GiantPhase.FIGHT -> HeroPose.BOX
                    else -> HeroPose.BRUSH
                },
                // Beim Putzen läuft die Kamera: Bürsti als fertige Bilder, damit Kamerabild und Erkennung flüssig bleiben
                live3D = !cameraOk,
            )
        }
        if (game.phase == Phase.RUN) {
            RoundIconButton(Icon.PAUSE, onPause, Modifier.align(Alignment.BottomStart), size = 6.u)
        }
    }
}

@Composable
private fun TimerRing(game: BrushGame, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE") val tick = game.frame
            val s = size.width / 100f
            // Glanz-Comic-Uhr: dunkler Schatten, weißes Zifferblatt, zarte Spur, grüner Ring
            drawCircle(M.Ink, 46f * s, Offset(50f * s, 53f * s))
            drawCircle(Color.White, 46f * s)
            drawCircle(M.Ink, 46f * s, style = Stroke(3f * s))
            drawCircle(Color(0xFFEFE6F7), 40f * s, style = Stroke(9f * s))
            val left = if (game.phase == Phase.COUNTDOWN) 1f else (1f - game.elapsed / game.duration).coerceIn(0f, 1f)
            if (left > 0f) {
                drawArc(Color(0xFF3EE0B0), -90f, 360f * left, false, Offset(10f * s, 10f * s), Size(80f * s, 80f * s), style = Stroke(9f * s, cap = StrokeCap.Round))
            }
        }
        val t = game.secondsLeft
        BasicText(
            if (game.phase == Phase.DONE) "Fertig!" else "${t / 60}:${(t % 60).toString().padStart(2, '0')}",
            style = lilita(if (game.phase == Phase.DONE) 3 else 4.4, align = TextAlign.Center),
        )
    }
}

@Composable
private fun ComboBadge(combo: Int) {
    val bump = remember { Animatable(1f) }
    LaunchedEffect(combo) {
        if (combo >= 2) {
            bump.snapTo(1.5f)
            bump.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
        }
    }
    if (combo < 2) return
    // Wie im Entwurf: kleiner rosa Glanz-Chip „×3“ ohne Wort
    Box(Modifier.scale(bump.value).padding(bottom = 0.55.u).comic(M.Pink, 5.u, 0.32.u, 0.55.u, gloss = true).padding(horizontal = 1.6.u, vertical = 0.4.u)) {
        BasicText("×$combo", style = lilita(3, Color.White))
    }
}

@Composable
private fun CountdownOverlay(n: Int) {
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(n) {
        pop.snapTo(0.4f)
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val text = if (n == 0) "Los!" else "$n"
        Box(Modifier.scale(pop.value)) {
            BasicText(text, style = lilita(22, M.Ink).copy(drawStyle = Stroke(with(LocalDensity.current) { 1.6.u.toPx() })))
            BasicText(text, style = lilita(22, if (n == 0) M.Pink else M.Yellow))
        }
    }
}

@Composable
private fun DoneOverlay() {
    val pop = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow)) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.scale(pop.value).rotate(-6f)) {
            BasicText("Super!", style = lilita(16, M.Ink).copy(drawStyle = Stroke(with(LocalDensity.current) { 1.4.u.toPx() })))
            BasicText("Super!", style = lilita(16, M.Yellow))
        }
    }
}

@Composable
private fun PauseOverlay(onResume: () -> Unit, onQuit: () -> Unit) {
    Box(Modifier.fillMaxSize().background(M.Ink.copy(alpha = 0.75f)), contentAlignment = Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.u), verticalAlignment = Alignment.CenterVertically) {
            ComicButton(onQuit, Modifier.size(14.u, 15.u), bg = Color.White, radius = 14.u, padding = 3.5.u) {
                IconArt(Icon.HOME, Modifier.fillMaxSize())
            }
            ComicButton(onResume, Modifier.size(22.u, 23.u), radius = 22.u, padding = 5.u) {
                IconArt(Icon.PLAY, Modifier.fillMaxSize(), color = Color.White)
            }
        }
    }
}
