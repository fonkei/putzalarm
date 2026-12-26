package de.putzalarm.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import de.putzalarm.app.camera.CameraPreview
import de.putzalarm.app.camera.importProfilePhoto
import de.putzalarm.app.camera.newImageCapture
import de.putzalarm.app.camera.takeProfilePhoto
import de.putzalarm.app.data.AvatarMonsters
import de.putzalarm.app.data.Child
import de.putzalarm.app.ui.art.GermImage
import de.putzalarm.app.ui.art.Icon
import de.putzalarm.app.ui.art.IconArt
import de.putzalarm.app.ui.theme.ComicButton
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.comic
import de.putzalarm.app.ui.theme.lilita
import de.putzalarm.app.ui.theme.nunito
import de.putzalarm.app.ui.theme.u
import java.io.File

/** Kind anlegen oder bearbeiten: Name, Alter und Foto (oder ein Monster als Bild). */
@Composable
fun EditChildScreen(
    initial: Child?,
    photoDir: File,
    onSave: (Child) -> Unit,
    onDelete: (Child) -> Unit,
    onCancel: () -> Unit,
    /** Mit einem anderen Tablet teilen (speichert vorher die Änderungen). */
    onShare: (Child) -> Unit = {},
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var age by remember { mutableStateOf(initial?.age ?: 5) }
    var photo by remember { mutableStateOf(initial?.photo) }
    var avatar by remember { mutableStateOf(initial?.avatar ?: 0) }
    var cardColor by remember { mutableStateOf(initial?.cardColor ?: -1) }
    var electric by remember { mutableStateOf(initial?.electric ?: false) }
    var capturing by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }

    // Aufgenommene, aber nicht gespeicherte Fotos wieder wegräumen.
    fun replacePhoto(new: String?) {
        val old = photo
        if (old != null && old != initial?.photo) File(photoDir, old).delete()
        photo = new
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) capturing = true }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) importProfilePhoto(context, uri, photoDir)?.let { replacePhoto(it) }
    }

    if (capturing) {
        PhotoCapture(photoDir, onDone = { new -> capturing = false; if (new != null) replacePhoto(new) }, onCancel = { capturing = false })
        return
    }
    BackHandler { replacePhoto(initial?.photo); onCancel() }

    de.putzalarm.app.ui.theme.ParentBackground {
        Row(Modifier.fillMaxSize().padding(horizontal = 5.u, vertical = 4.u)) {
            // Links: Foto
            Column(Modifier.width(36.u).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RoundIconButton(Icon.CLOSE, { replacePhoto(initial?.photo); onCancel() }, size = 6.u)
                    Spacer(Modifier.width(2.u))
                    BasicText(if (initial == null) "Neues Kind" else "Kind ändern", style = lilita(5, Color.White))
                }
                Spacer(Modifier.height(3.u))
                Box(contentAlignment = Alignment.BottomEnd) {
                    ChildAvatar(photo, avatar, photoDir, 24.u, border = 0.9.u)
                    Box(
                        Modifier.size(7.u).comic(M.Pink, 7.u, 0.6.u).clickable { startCapture(context, permission) { capturing = true } }.padding(1.5.u),
                    ) { IconArt(Icon.CAMERA, color = Color.White) }
                }
                Spacer(Modifier.height(2.5.u))
                Row(horizontalArrangement = Arrangement.spacedBy(1.4.u)) {
                    SmallButton("Foto", Icon.CAMERA) { startCapture(context, permission) { capturing = true } }
                    SmallButton("Galerie", Icon.GALLERY) {
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
                Spacer(Modifier.height(2.u))
                BasicText("…oder ein Monster als Bild:", style = nunito(1.7, Color.White))
                Spacer(Modifier.height(1.u))
                Row(horizontalArrangement = Arrangement.spacedBy(1.u)) {
                    AvatarMonsters.forEachIndexed { i, m ->
                        val sel = photo == null && avatar == i
                        Box(
                            Modifier
                                .size(5.u)
                                .scale(if (sel) 1.18f else 1f)
                                .background(if (sel) Color.White else Color.White.copy(alpha = 0.12f), CircleShape)
                                .clickable { avatar = i; replacePhoto(null) },
                            contentAlignment = Alignment.Center,
                        ) { GermImage(m.color, m.kind, Modifier.fillMaxWidth(0.82f)) }
                    }
                }
            }
            Spacer(Modifier.width(5.u))
            // Rechts: Formular
            // Eng gesetzt, damit alles auch mit der Zahnbürsten-Wahl in die Höhe passt (1 u ≈ 1/64 der Höhe)
            Column(Modifier.weight(1f).fillMaxHeight()) {
                val label = nunito(1.8, Color.White.copy(alpha = 0.7f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    BasicText("Name", style = label, modifier = Modifier.weight(1f))
                    BasicText("Elternbereich", style = nunito(1.9, M.Ink), modifier = Modifier.background(M.Yellow, RoundedCornerShape(3.u)).padding(horizontal = 1.6.u, vertical = 0.4.u))
                }
                Spacer(Modifier.height(0.6.u))
                BasicTextField(
                    value = name,
                    onValueChange = { name = it.take(16) },
                    singleLine = true,
                    textStyle = lilita(4.0),
                    cursorBrush = SolidColor(M.Pink),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(2.u)).padding(horizontal = 2.u, vertical = 0.9.u),
                )
                Spacer(Modifier.height(1.6.u))
                // Putzdauer rechts neben „Alter“ in derselben Zeile (spart eine Zeile Höhe)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    BasicText("Alter", style = label)
                    Spacer(Modifier.width(2.u))
                    BasicText(
                        if (age <= 3) "Putzdauer: 90 Sekunden" else "Putzdauer: 2 Minuten",
                        style = nunito(1.6, Color.White.copy(alpha = 0.85f), weight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
                    )
                }
                Spacer(Modifier.height(0.6.u))
                Row(horizontalArrangement = Arrangement.spacedBy(1.u)) {
                    for (a in 3..9) {
                        val sel = age == a
                        Box(
                            Modifier
                                .size(5.4.u)
                                .background(if (sel) M.Blue else Color.White.copy(alpha = 0.12f), CircleShape)
                                .clickable { age = a },
                            contentAlignment = Alignment.Center,
                        ) { BasicText(if (a == 9) "9+" else "$a", style = lilita(2.8, Color.White)) }
                    }
                }
                Spacer(Modifier.height(1.6.u))
                // Farbe hinter dem Profilbild in der Profilauswahl; die erste ist die einheitliche Standardfarbe
                BasicText("Farbe hinter dem Bild", style = label)
                Spacer(Modifier.height(0.6.u))
                Row(horizontalArrangement = Arrangement.spacedBy(1.u)) {
                    (listOf(-1) + ProfileColors.indices).forEach { i ->
                        val sel = cardColor == i
                        Box(
                            Modifier.size(5.4.u)
                                .border(if (sel) 0.5.u else 0.u, if (sel) Color.White else Color.Transparent, CircleShape)
                                .padding(if (sel) 0.6.u else 0.u)
                                .background(androidx.compose.ui.graphics.Brush.verticalGradient(profileColors(i)), CircleShape)
                                .clickable { cardColor = i },
                        )
                    }
                }
                Spacer(Modifier.height(1.6.u))
                // Elektrische Zahnbürste: dann zählt die Hand am Mund statt Schrubben (jederzeit umstellbar).
                // Zwei große Knöpfe, die Auswahl ist blau mit weißem Rand und Haken.
                BasicText("Zahnbürste", style = label)
                Spacer(Modifier.height(0.6.u))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.4.u)) {
                    listOf(false to "Handzahnbürste", true to "Elektrisch").forEach { (value, text) ->
                        val sel = electric == value
                        Box(
                            Modifier
                                .weight(1f)
                                .height(6.u)
                                .border(if (sel) 0.5.u else 0.u, if (sel) Color.White else Color.Transparent, RoundedCornerShape(3.u))
                                .background(if (sel) M.Blue else Color.White.copy(alpha = 0.12f), RoundedCornerShape(3.u))
                                .clickable { electric = value },
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(if (sel) "✓ $text" else text, style = lilita(2.5, Color.White.copy(alpha = if (sel) 1f else 0.75f), TextAlign.Center), maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(2.u), verticalAlignment = Alignment.CenterVertically) {
                    if (initial != null) {
                        RoundIconButton(Icon.TRASH, { askDelete = true }, bg = if (askDelete) M.Pink else Color.White, tint = if (askDelete) Color.White else M.Ink)
                        ComicButton(
                            onClick = { onShare(initial.copy(name = name.trim().ifEmpty { "Kind" }, age = age, photo = photo, avatar = avatar, cardColor = cardColor, electric = electric)) },
                            bg = Color.White,
                        ) { BasicText("Teilen", style = lilita(3.6, M.Ink, TextAlign.Center)) }
                    }
                    ComicButton(
                        onClick = {
                            val base = initial ?: Child()
                            onSave(base.copy(name = name.trim().ifEmpty { "Kind" }, age = age, photo = photo, avatar = avatar, cardColor = cardColor, electric = electric))
                        },
                        modifier = Modifier.weight(1f),
                    ) { BasicText("Speichern", style = lilita(3.6, Color.White, TextAlign.Center)) }
                }
            }
        }
        if (askDelete && initial != null) {
            Box(Modifier.fillMaxSize().background(M.Ink.copy(alpha = 0.7f)).clickable { askDelete = false }, contentAlignment = Alignment.Center) {
                Column(
                    Modifier.comic(Color.White, 3.u, 0.6.u, 1.u).padding(4.u),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.u),
                ) {
                    BasicText("${initial.name} wirklich löschen?", style = lilita(4))
                    BasicText("Fortschritt und Sticker gehen dabei verloren.", style = nunito(2))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.u)) {
                        ComicButton({ askDelete = false }, bg = Color.White) { BasicText("Behalten", style = lilita(3)) }
                        ComicButton({ onDelete(initial) }) { BasicText("Löschen", style = lilita(3, Color.White)) }
                    }
                }
            }
        }
    }
}

private fun startCapture(context: android.content.Context, permission: androidx.activity.result.ActivityResultLauncher<String>, go: () -> Unit) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) go()
    else permission.launch(Manifest.permission.CAMERA)
}

@Composable
private fun SmallButton(label: String, icon: Icon, onClick: () -> Unit) {
    ComicButton(onClick, bg = Color.White, radius = 2.u, border = 0.45.u, shadow = 0.6.u, padding = 1.u) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.8.u)) {
            IconArt(icon, Modifier.size(3.u))
            BasicText(label, style = lilita(2.4))
        }
    }
}

/** Kamera mit Kreis-Maske für ein sauberes Profilbild. */
@Composable
private fun PhotoCapture(photoDir: File, onDone: (String?) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val capture = remember { newImageCapture() }
    var busy by remember { mutableStateOf(false) }
    BackHandler(onBack = onCancel)
    Box(Modifier.fillMaxSize().background(M.Ink)) {
        CameraPreview(Modifier.fillMaxSize(), imageCapture = capture, onError = { onDone(null) })
        val yellow = M.Yellow
        val dash = 2.u
        Canvas(Modifier.fillMaxSize().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
            val r = size.height * 0.36f
            val c = Offset(size.width / 2, size.height * 0.42f)
            drawRect(M.Ink.copy(alpha = 0.72f))
            drawCircle(Color.Black, r, c, blendMode = BlendMode.Clear)
            drawCircle(yellow, r, c, style = Stroke(width = r * 0.03f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), dash.toPx() * 0.6f))))
        }
        RoundIconButton(Icon.CLOSE, onCancel, Modifier.align(Alignment.TopStart).padding(3.u))
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.u), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("Gesicht in den Kreis", style = lilita(3.2, Color.White))
            Spacer(Modifier.height(1.5.u))
            Box(
                Modifier
                    .size(10.u)
                    .background(if (busy) M.Gum else M.Pink, CircleShape)
                    .border(0.9.u, Color.White, CircleShape)
                    .clickable(remember { MutableInteractionSource() }, null, enabled = !busy) {
                        busy = true
                        takeProfilePhoto(context, capture, photoDir) { onDone(it) }
                    },
            )
        }
    }
}
