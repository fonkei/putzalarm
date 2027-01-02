package de.putzalarm.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.keyframes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.graphicsLayer
import de.putzalarm.app.data.Child
import de.putzalarm.app.ui.art.Icon
import de.putzalarm.app.ui.art.IconArt
import de.putzalarm.app.data.Sensitivity
import de.putzalarm.app.ui.art.HeroPose
import de.putzalarm.app.ui.art.Mascot
import de.putzalarm.app.ui.theme.ComicButton
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.comic
import de.putzalarm.app.ui.theme.lilita
import de.putzalarm.app.ui.theme.nunito
import de.putzalarm.app.ui.theme.u
import de.putzalarm.app.ui.theme.ParentBackground
import de.putzalarm.app.ui.theme.ParentInk
import de.putzalarm.app.ui.theme.Pic
import de.putzalarm.app.ui.theme.PicArt
import de.putzalarm.app.ui.theme.softCard
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.BoxScope
import java.io.File

/** „Wer putzt?“: Das Kind tippt auf sein eigenes Foto. Im Elternmodus öffnet ein Tipp den Editor. */
@Composable
fun ProfilePickerScreen(
    children: List<Child>,
    photoDir: File,
    editMode: Boolean,
    onPick: (Child) -> Unit,
    onAdd: () -> Unit,
    onParents: () -> Unit,
    onDoneEditing: () -> Unit,
    sensitivity: Sensitivity = Sensitivity.NORMAL,
    onSensitivity: (Sensitivity) -> Unit = {},
    showMeter: Boolean = false,
    onShowMeter: (Boolean) -> Unit = {},
    music: Boolean = true,
    onMusic: (Boolean) -> Unit = {},
    superMoves: Boolean = true,
    onSuperMoves: (Boolean) -> Unit = {},
    rinse: Boolean = true,
    onRinse: (Boolean) -> Unit = {},
    /** Kind, dessen Start gerade lädt: sein Profilbild bekommt einen drehenden Ring. */
    opening: String? = null,
) {
    // Kinder sehen den gelben Grund, der Elternbereich ist dunkel (nur dort steht Text)
    PickerBackground(editMode) {
        if (editMode) {
            // Elternbereich: Titel links, nur „Fertig“ rechts (die Einstellungen stehen gesammelt unten)
            Row(
                Modifier.align(Alignment.TopStart).fillMaxWidth().padding(horizontal = 4.u, vertical = 3.u),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconArt(Icon.LOCK, Modifier.size(3.6.u), color = M.Yellow)
                Spacer(Modifier.width(1.4.u))
                BasicText("Elternbereich", style = lilita(4.6, Color.White), modifier = Modifier.weight(1f))
                ComicButton(onDoneEditing, bg = Color(0xFF3EE0B0), radius = 3.u, border = 0.45.u, shadow = 0.6.u, padding = 1.2.u) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.8.u), modifier = Modifier.padding(horizontal = 1.4.u)) {
                        IconArt(Icon.CHECK, Modifier.size(2.6.u), color = Color.White)
                        BasicText("Fertig", style = lilita(2.6, Color.White))
                    }
                }
            }
        } else {
            // Wie im Entwurf: Strahlen hinter den Karten und ein dezentes Schloss für die Eltern (ohne Text)
            de.putzalarm.app.ui.theme.HeroGlow(de.putzalarm.app.data.Backdrop.DOTS, Modifier.align(Alignment.TopCenter).offset(y = (-10).u).size(60.u))
            Box(
                Modifier.align(Alignment.TopEnd).padding(3.u).size(6.u).background(M.Ink.copy(alpha = 0.12f), CircleShape)
                    .clickable(remember { MutableInteractionSource() }, null, onClick = onParents).padding(1.4.u),
            ) { IconArt(Icon.LOCK, Modifier.fillMaxSize(), color = M.Ink.copy(alpha = 0.7f)) }
        }
        Column(
            Modifier.fillMaxSize().padding(top = if (editMode) 10.u else 0.u),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (editMode) Arrangement.Top else Arrangement.Center,
        ) {
            if (editMode) {
                BasicText("Kind antippen zum Bearbeiten, Plus für ein neues Kind", style = nunito(1.9, Color.White.copy(alpha = 0.7f)))
                Spacer(Modifier.height(1.6.u))
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 5.u, vertical = 1.u),
                horizontalArrangement = Arrangement.spacedBy(2.6.u),
            ) {
                children.forEach { c ->
                    val loading = c.id == opening
                    ProfileCard(onClick = { onPick(c) }, held = loading, colors = profileColors(c.cardColor), parents = editMode, top = {
                        Box(if (editMode) Modifier else Modifier.fillMaxSize()) {
                            // Kinder: Foto oder Monster füllt den farbigen Kopf der Karte; Eltern: kleiner Kreis
                            if (editMode) ChildAvatar(c, photoDir, 11.u)
                            else if (loading) HopGlow { ChildPicture(c, photoDir, Modifier.fillMaxSize()) }
                            else ChildPicture(c, photoDir, Modifier.fillMaxSize())
                            if (editMode) {
                                Box(Modifier.align(Alignment.BottomEnd).size(5.u).comic(M.Pink, 5.u, 0.45.u).padding(1.u)) {
                                    IconArt(Icon.PENCIL, color = Color.White)
                                }
                            }
                        }
                    }) {
                        BasicText(c.name, style = lilita(if (editMode) 2.8 else 3.8, if (editMode) Color.White else M.Ink, TextAlign.Center), maxLines = 1)
                        // Flamme mit allen geputzten Tagen, wie oben rechts auf dem Start-Bildschirm, als kleine rosa Pille
                        Row(
                            if (editMode) Modifier else Modifier.background(Color(0xFFFFE6EF), RoundedCornerShape(2.u)).padding(horizontal = 1.2.u, vertical = 0.3.u),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.5.u),
                        ) {
                            PicArt(Pic.FLAME, Modifier.size(2.6.u))
                            BasicText("${c.flameDays}", style = lilita(2.4, if (editMode) Color(0xFFFF8FB1) else M.Pink))
                        }
                    }
                }
                AddCard(onAdd, if (editMode) Color.White else M.Ink, small = editMode)
            }
            if (children.isEmpty()) {
                Spacer(Modifier.height(2.u))
                BasicText("Tippe auf das Plus, um das erste Kind anzulegen.", style = nunito(2.2, if (editMode) Color.White else M.Ink))
            }
        }
        if (editMode) ParentSettings(
            sensitivity, onSensitivity, showMeter, onShowMeter, music, onMusic, rinse, onRinse, superMoves, onSuperMoves,
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 6.u, end = 6.u, bottom = 3.4.u),
        )
    }
}

@Composable
private fun PickerBackground(parents: Boolean, content: @Composable BoxScope.() -> Unit) {
    if (parents) ParentBackground(content) else DottedBackground(content = content)
}

/** Elternbereich: wie leicht Schrubben erkannt wird, eine Messanzeige zum Ausprobieren und die Musik. */
@Composable
private fun ParentSettings(
    sensitivity: Sensitivity,
    onSensitivity: (Sensitivity) -> Unit,
    showMeter: Boolean,
    onShowMeter: (Boolean) -> Unit,
    music: Boolean,
    onMusic: (Boolean) -> Unit,
    rinse: Boolean,
    onRinse: (Boolean) -> Unit,
    superMoves: Boolean,
    onSuperMoves: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(2.6.u)).padding(horizontal = 2.u, vertical = 1.8.u),
        verticalArrangement = Arrangement.spacedBy(1.4.u),
    ) {
        // Putzerkennung: ein Schalter mit drei Stufen
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingIcon(SettingKind.BRUSH)
            Spacer(Modifier.width(1.4.u))
            BasicText("Putzerkennung", style = lilita(2.4, Color.White), modifier = Modifier.width(18.u), maxLines = 1)
            Row(
                Modifier.weight(1f).background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(2.u)).padding(0.4.u),
                horizontalArrangement = Arrangement.spacedBy(0.4.u),
            ) {
                Sensitivity.entries.forEachIndexed { i, s ->
                    val on = s == sensitivity
                    Box(
                        Modifier.weight(1f).height(4.u)
                            .background(if (on) M.Yellow else Color.Transparent, RoundedCornerShape(1.6.u))
                            .clickable(remember { MutableInteractionSource() }, null) { onSensitivity(s) },
                        contentAlignment = Alignment.Center,
                    ) { BasicText(s.label, style = lilita(2.2, if (on) ParentInk else Color.White)) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(1.4.u)) {
            SettingToggle(SettingKind.MUSIC, "Musik", music, { onMusic(!music) }, Modifier.weight(1f))
            // Mundspülen vor und Ausspucken nach dem Putzen; aus = Ablauf wie früher
            SettingToggle(SettingKind.RINSE, "Mundspülen", rinse, { onRinse(!rinse) }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(1.4.u)) {
            // Signature-Moves der Kostüme beim Putzen (Blitz-Leiste)
            SettingToggle(SettingKind.SUPER, "Super-Moves", superMoves, { onSuperMoves(!superMoves) }, Modifier.weight(1f))
            SettingToggle(SettingKind.METER, "Messanzeige", showMeter, { onShowMeter(!showMeter) }, Modifier.weight(1f))
        }
    }
}

private fun segmentShape(i: Int, n: Int): androidx.compose.ui.graphics.Shape = when (i) {
    0 -> RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
    n - 1 -> RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
    else -> RoundedCornerShape(0.dp)
}

private enum class SettingKind { BRUSH, MUSIC, RINSE, METER, SUPER }

/** Kleine Bildchen im Stil der App für die Einstellungen. */
@Composable
private fun SettingIcon(kind: SettingKind, modifier: Modifier = Modifier) {
    // Wie im Entwurf: Bildchen auf einem weißen, abgerundeten Feld
    Canvas(modifier.size(3.6.u).background(Color.White, RoundedCornerShape(1.u)).padding(0.5.u)) {
        val w = size.width
        val ink = M.Ink
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        when (kind) {
            SettingKind.BRUSH -> {
                rotate(-35f) {
                    drawRoundRect(M.Blue, androidx.compose.ui.geometry.Offset(w * 0.42f, w * 0.38f), androidx.compose.ui.geometry.Size(w * 0.16f, w * 0.62f), androidx.compose.ui.geometry.CornerRadius(w * 0.08f))
                    drawRoundRect(M.Mint, androidx.compose.ui.geometry.Offset(w * 0.36f, w * 0.0f), androidx.compose.ui.geometry.Size(w * 0.28f, w * 0.4f), androidx.compose.ui.geometry.CornerRadius(w * 0.1f))
                    drawRoundRect(ink, androidx.compose.ui.geometry.Offset(w * 0.36f, w * 0.0f), androidx.compose.ui.geometry.Size(w * 0.28f, w * 0.4f), androidx.compose.ui.geometry.CornerRadius(w * 0.1f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.06f))
                }
            }
            SettingKind.MUSIC -> {
                drawLine(ink, androidx.compose.ui.geometry.Offset(w * 0.42f, w * 0.75f), androidx.compose.ui.geometry.Offset(w * 0.42f, w * 0.15f), stroke.width, androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(ink, androidx.compose.ui.geometry.Offset(w * 0.42f, w * 0.15f), androidx.compose.ui.geometry.Offset(w * 0.8f, w * 0.3f), stroke.width, androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(M.Pink, w * 0.16f, androidx.compose.ui.geometry.Offset(w * 0.3f, w * 0.78f))
                drawCircle(ink, w * 0.16f, androidx.compose.ui.geometry.Offset(w * 0.3f, w * 0.78f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.06f))
            }
            SettingKind.RINSE -> {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.5f, w * 0.05f)
                    cubicTo(w * 0.7f, w * 0.35f, w * 0.82f, w * 0.5f, w * 0.82f, w * 0.64f)
                    cubicTo(w * 0.82f, w * 0.84f, w * 0.68f, w * 0.96f, w * 0.5f, w * 0.96f)
                    cubicTo(w * 0.32f, w * 0.96f, w * 0.18f, w * 0.84f, w * 0.18f, w * 0.64f)
                    cubicTo(w * 0.18f, w * 0.5f, w * 0.3f, w * 0.35f, w * 0.5f, w * 0.05f)
                    close()
                }
                drawPath(p, Color(0xFF5AC8FA))
                drawPath(p, ink, style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.07f))
            }
            SettingKind.SUPER -> {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.62f, w * 0.02f); lineTo(w * 0.18f, w * 0.56f); lineTo(w * 0.48f, w * 0.56f)
                    lineTo(w * 0.36f, w * 0.98f); lineTo(w * 0.84f, w * 0.4f); lineTo(w * 0.54f, w * 0.4f); close()
                }
                drawPath(p, M.Yellow)
                drawPath(p, ink, style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.06f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
            SettingKind.METER -> {
                val bw = w * 0.2f
                listOf(0.45f, 0.7f, 0.95f).forEachIndexed { i, h ->
                    val x = w * 0.08f + i * (bw + w * 0.1f)
                    val col = listOf(M.Mint, M.Yellow, M.Pink)[i]
                    drawRect(col, androidx.compose.ui.geometry.Offset(x, w * (1f - h)), androidx.compose.ui.geometry.Size(bw, w * h))
                    drawRect(ink, androidx.compose.ui.geometry.Offset(x, w * (1f - h)), androidx.compose.ui.geometry.Size(bw, w * h), style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.06f))
                }
            }
        }
    }
}

/** Eine Einstellung zum An- und Ausschalten: Bildchen, Name und Schiebeschalter; die ganze Kachel ist antippbar. */
@Composable
private fun SettingToggle(kind: SettingKind, label: String, on: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(2.u))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onToggle)
            .padding(horizontal = 1.4.u, vertical = 1.u),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.2.u),
    ) {
        SettingIcon(kind)
        BasicText(label, style = lilita(2.2, Color.White), modifier = Modifier.weight(1f), maxLines = 1)
        Box(
            Modifier.width(6.u).height(3.4.u).background(if (on) Color(0xFF3EE0B0) else Color.White.copy(alpha = 0.25f), CircleShape)
                .padding(0.4.u),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.size(2.6.u).background(Color.White, CircleShape))
        }
    }
}

/** Karte im Entwurf: oben ein farbiger Bereich mit Bild, unten Name und Flamme. */
@Composable
private fun ProfileCard(
    onClick: () -> Unit, held: Boolean = false, colors: List<Color> = ProfileDefaultColors,
    /** Elternbereich: kleine durchscheinende Karte auf dunklem Grund. */
    parents: Boolean = false,
    top: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    if (parents) {
        Column(
            Modifier.width(17.u).background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(2.6.u))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onClick).padding(1.4.u),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.4.u),
        ) {
            top()
            content()
        }
        return
    }
    ComicButton(
        onClick, Modifier.width(19.u).height(35.u), bg = Color.White, radius = 3.6.u, border = 0.32.u, shadow = 1.u,
        padding = 0.u, held = held, gloss = false,
    ) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(3.6.u)), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.fillMaxWidth().weight(0.62f).background(Brush.verticalGradient(colors)),
                contentAlignment = Alignment.Center,
            ) { top() }
            Column(
                Modifier.fillMaxWidth().weight(0.38f).background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF3ECFF)))).padding(bottom = 1.2.u),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.4.u, Alignment.CenterVertically),
            ) { content() }
        }
    }
}

@Composable
private fun AddCard(onAdd: () -> Unit, ink: Color = M.Ink, small: Boolean = false) {
    val r = 3.6.u
    val w = 0.32.u
    Box(
        Modifier
            .width(if (small) 17.u else 19.u).height(if (small) 19.u else 35.u)
            .background(Color.White.copy(alpha = if (ink == M.Ink) 0.4f else 0.08f), RoundedCornerShape(r))
            .drawBehind {
                drawRoundRect(
                    ink.copy(alpha = 0.6f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(w.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(w.toPx() * 4, w.toPx() * 3))),
                )
            }
            .clickable(remember { MutableInteractionSource() }, null, onClick = onAdd),
        contentAlignment = Alignment.Center,
    ) {
        BasicText("+", style = lilita(12, ink.copy(alpha = 0.45f)))
    }
}

/**
 * Während der Startbildschirm lädt: Das Profilbild hüpft und leuchtet sanft (Karte bleibt eingedrückt). Ohne Text.
 * Die Bewegung läuft nur auf der eigenen Ebene, so bleibt sie auch auf dem älteren Tablet ruhig.
 */
@Composable
private fun HopGlow(content: @Composable () -> Unit) {
    val anim = rememberInfiniteTransition(label = "laden")
    val hop by anim.animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes { durationMillis = 1000; 0f at 0; 0f at 150; 1f at 500 using FastOutSlowInEasing; 0f at 900 using LinearOutSlowInEasing }),
        label = "huepfen",
    )
    val glow by anim.animateFloat(0f, 1f, infiniteRepeatable(tween(500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "leuchten")
    val lift = 1.4.u
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize().graphicsLayer { scaleX = 1.2f + 0.1f * glow; scaleY = 1.2f + 0.1f * glow; alpha = 0.4f + 0.6f * glow }) {
            drawCircle(Brush.radialGradient(0.6f to Color.White, 1f to Color.White.copy(alpha = 0f)), size.minDimension / 2)
        }
        Box(
            Modifier.graphicsLayer {
                translationY = -lift.toPx() * hop
                // kurz zusammengedrückt beim Abspringen, gestreckt in der Luft
                val squash = if (hop < 0.05f) 0.04f else -0.03f * hop
                scaleX = 1f + squash
                scaleY = 1f - squash
                transformOrigin = TransformOrigin(0.5f, 1f)
            },
        ) { content() }
    }
}

/** Elternbereich-Sperre: eine kleine Rechenaufgabe, die Kinder im Vorschulalter noch nicht lösen. */
@Composable
fun ParentGateScreen(onPass: () -> Unit, onCancel: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableStateOf(false) }
    val task = remember(round) {
        val a = (3..9).random()
        val b = (3..9).random()
        val right = a * b
        val options = (setOf(right) + generateSequence { right + listOf(-10, -6, -3, 3, 4, 7, 9).random() }.filter { it > 0 && it != right }.distinct().take(2)).shuffled()
        Triple("$a × $b = ?", right, options)
    }
    ParentBackground {
        RoundIconButton(Icon.CLOSE, onCancel, Modifier.align(Alignment.TopStart).padding(3.u))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.u)) {
                IconArt(Icon.LOCK, Modifier.size(3.u), color = M.Yellow)
                BasicText("Elternbereich", style = nunito(2.2, M.Yellow))
            }
            Spacer(Modifier.height(2.u))
            BasicText(task.first, style = lilita(8, Color.White))
            Spacer(Modifier.height(1.u))
            BasicText(if (wrong) "Nicht ganz. Neue Aufgabe!" else "Bitte die richtige Zahl antippen.", style = nunito(2, Color.White.copy(alpha = 0.8f)))
            Spacer(Modifier.height(3.u))
            Row(horizontalArrangement = Arrangement.spacedBy(3.u)) {
                for (o in task.third) {
                    ComicButton(
                        onClick = {
                            if (o == task.second) onPass() else { wrong = true; round++ }
                        },
                        modifier = Modifier.width(14.u),
                        bg = Color.White,
                    ) { BasicText("$o", style = lilita(6, ParentInk, TextAlign.Center)) }
                }
            }
        }
    }
}
