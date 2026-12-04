package de.putzalarm.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
    newVoices: Boolean = true,
    onNewVoices: (Boolean) -> Unit = {},
    rinse: Boolean = true,
    onRinse: (Boolean) -> Unit = {},
    /** Kind, dessen Start gerade lädt: sein Profilbild bekommt einen drehenden Ring. */
    opening: String? = null,
) {
    DottedBackground {
        Row(Modifier.align(Alignment.TopEnd).padding(3.5.u), horizontalArrangement = Arrangement.spacedBy(1.4.u)) {
            if (editMode) {
                // Mundspülen vor und Ausspucken nach dem Putzen; aus = Ablauf wie früher
                ComicButton({ onRinse(!rinse) }, bg = if (rinse) M.Ink else Color.White, radius = 3.u, border = 0.45.u, shadow = 0.6.u, padding = 1.2.u) {
                    BasicText(if (rinse) "Mundspülen an" else "Mundspülen aus", style = lilita(2.4, if (rinse) M.Yellow else M.Ink))
                }
                ComicButton(onDoneEditing, bg = M.Ink, radius = 3.u, border = 0.45.u, shadow = 0.6.u, padding = 1.2.u) {
                    BasicText("Fertig", style = lilita(2.4, M.Yellow))
                }
            } else {
                ComicButton(onParents, bg = Color.White, radius = 3.u, border = 0.45.u, shadow = 0.6.u, padding = 1.2.u) {
                    BasicText("Eltern", style = lilita(2.4))
                }
            }
        }
        Column(
            Modifier.fillMaxSize().padding(top = 7.u),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(if (editMode) "Welches Kind bearbeiten?" else "Wer putzt?", style = lilita(7, align = TextAlign.Center))
            Spacer(Modifier.height(4.u))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 5.u, vertical = 1.u),
                horizontalArrangement = Arrangement.spacedBy(2.6.u),
            ) {
                for (c in children) {
                    ProfileCard(onClick = { onPick(c) }) {
                        Box {
                            ChildAvatar(c, photoDir, 16.u)
                            if (c.id == opening) LoadingRing(Modifier.matchParentSize())
                            if (editMode) {
                                Box(Modifier.align(Alignment.BottomEnd).size(5.u).comic(M.Pink, 5.u, 0.45.u).padding(1.u)) {
                                    IconArt(Icon.PENCIL, color = Color.White)
                                }
                            }
                        }
                        BasicText(c.name, style = lilita(4, align = TextAlign.Center), maxLines = 1)
                        val streak = c.streak
                        BasicText(if (streak == 1) "1 Tag" else "$streak Tage", style = nunito(1.6, M.Pink))
                    }
                }
                AddCard(onAdd)
            }
            if (children.isEmpty()) {
                Spacer(Modifier.height(2.u))
                BasicText("Tippe auf das Plus, um das erste Kind anzulegen.", style = nunito(2.2))
            }
        }
        if (children.isEmpty() && !editMode) Mascot(Modifier.align(Alignment.BottomStart).padding(start = 4.u).width(22.u))
        if (editMode) DetectionSettings(sensitivity, onSensitivity, showMeter, onShowMeter, music, onMusic, newVoices, onNewVoices, Modifier.align(Alignment.BottomCenter).padding(bottom = 3.5.u))
    }
}

/** Elternbereich: wie leicht Schrubben erkannt wird, eine Messanzeige zum Ausprobieren und die Musik. */
@Composable
private fun DetectionSettings(
    sensitivity: Sensitivity,
    onSensitivity: (Sensitivity) -> Unit,
    showMeter: Boolean,
    onShowMeter: (Boolean) -> Unit,
    music: Boolean,
    onMusic: (Boolean) -> Unit,
    newVoices: Boolean,
    onNewVoices: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.padding(bottom = 0.7.u).comic(Color.White, 3.u, 0.5.u, 0.7.u).padding(horizontal = 2.u, vertical = 1.2.u),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.2.u),
    ) {
        BasicText("Putzerkennung", style = lilita(2.4))
        for (s in Sensitivity.entries) {
            val on = s == sensitivity
            ComicButton({ onSensitivity(s) }, bg = if (on) M.Ink else Color.White, radius = 3.u, border = 0.4.u, shadow = 0.5.u, padding = 1.u) {
                BasicText(s.label, style = lilita(2.2, if (on) M.Yellow else M.Ink))
            }
        }
        Spacer(Modifier.width(1.5.u))
        ComicButton({ onShowMeter(!showMeter) }, bg = if (showMeter) M.Ink else Color.White, radius = 3.u, border = 0.4.u, shadow = 0.5.u, padding = 1.u) {
            BasicText(if (showMeter) "Messanzeige an" else "Messanzeige aus", style = lilita(2.2, if (showMeter) M.Yellow else M.Ink))
        }
        ComicButton({ onMusic(!music) }, bg = if (music) M.Ink else Color.White, radius = 3.u, border = 0.4.u, shadow = 0.5.u, padding = 1.u) {
            BasicText(if (music) "Musik an" else "Musik aus", style = lilita(2.2, if (music) M.Yellow else M.Ink))
        }
        ComicButton({ onNewVoices(!newVoices) }, bg = if (newVoices) M.Ink else Color.White, radius = 3.u, border = 0.4.u, shadow = 0.5.u, padding = 1.u) {
            BasicText(if (newVoices) "Stimmen neu" else "Stimmen alt", style = lilita(2.2, if (newVoices) M.Yellow else M.Ink))
        }
    }
}

@Composable
private fun ProfileCard(onClick: () -> Unit, content: @Composable () -> Unit) {
    ComicButton(onClick, Modifier.width(21.u), bg = Color.White, radius = 3.u, border = 0.6.u, shadow = 1.u, padding = 2.u) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.8.u)) { content() }
    }
}

@Composable
private fun AddCard(onAdd: () -> Unit) {
    Column(
        Modifier
            .width(21.u)
            .border(BorderStroke(0.6.u, M.Ink), RoundedCornerShape(3.u))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onAdd)
            .padding(2.u),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(0.8.u),
    ) {
        Box(Modifier.size(16.u).border(BorderStroke(0.6.u, M.Ink), CircleShape), contentAlignment = Alignment.Center) {
            BasicText("+", style = lilita(9))
        }
        BasicText("Neu", style = lilita(4))
        BasicText(" ", style = nunito(1.6))
    }
}

/** Drehender bunter Ring um das Profilbild: „Ich lade, gleich geht's los.“ Ohne Text. */
@Composable
private fun LoadingRing(modifier: Modifier) {
    val spin = rememberInfiniteTransition(label = "laden")
    val turn by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "drehen")
    Canvas(modifier.graphicsLayer { rotationZ = turn }) {
        val w = size.minDimension * 0.09f
        val inset = w / 2
        val box = Size(size.width - w, size.height - w)
        drawCircle(Color.White.copy(alpha = 0.45f), size.minDimension / 2)
        drawArc(M.Yellow, 0f, 120f, false, Offset(inset, inset), box, style = Stroke(w, cap = StrokeCap.Round))
        drawArc(M.Pink, 180f, 120f, false, Offset(inset, inset), box, style = Stroke(w, cap = StrokeCap.Round))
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
    DottedBackground(M.Blue) {
        RoundIconButton(Icon.CLOSE, onCancel, Modifier.align(Alignment.TopStart).padding(3.u))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("Elternbereich", style = nunito(2.2, M.Yellow), modifier = Modifier.comic(M.Ink, 3.u, 0.u).padding(horizontal = 2.u, vertical = 0.6.u))
            Spacer(Modifier.height(2.u))
            BasicText(task.first, style = lilita(8, Color.White))
            Spacer(Modifier.height(1.u))
            BasicText(if (wrong) "Nicht ganz. Neue Aufgabe!" else "Bitte die richtige Zahl antippen.", style = nunito(2, Color.White))
            Spacer(Modifier.height(3.u))
            Row(horizontalArrangement = Arrangement.spacedBy(3.u)) {
                for (o in task.third) {
                    ComicButton(
                        onClick = {
                            if (o == task.second) onPass() else { wrong = true; round++ }
                        },
                        modifier = Modifier.width(14.u),
                        bg = Color.White,
                    ) { BasicText("$o", style = lilita(6, align = TextAlign.Center)) }
                }
            }
        }
        Mascot(Modifier.align(Alignment.BottomEnd).padding(end = 4.u).width(16.u).offset(y = 2.u), pose = HeroPose.FLEX)
    }
}
