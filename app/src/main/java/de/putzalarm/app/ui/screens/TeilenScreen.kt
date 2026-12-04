package de.putzalarm.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import de.putzalarm.app.camera.CameraPreview
import de.putzalarm.app.data.Child
import de.putzalarm.app.data.Teilen
import de.putzalarm.app.data.codeAus
import de.putzalarm.app.data.codeLesbar
import de.putzalarm.app.ui.art.Icon
import de.putzalarm.app.ui.theme.ComicButton
import de.putzalarm.app.ui.theme.M
import de.putzalarm.app.ui.theme.comic
import de.putzalarm.app.ui.theme.lilita
import de.putzalarm.app.ui.theme.nunito
import de.putzalarm.app.ui.theme.u
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Elternbereich: den Fortschritt eines Kindes mit einem anderen Tablet teilen (z. B. bei Mama und bei Papa).
 * Hier darf Text stehen, die Kinder sehen diesen Bildschirm nicht.
 */
@Composable
fun TeilenScreen(child: Child, teilen: Teilen, onBack: () -> Unit) {
    val context = LocalContext.current
    val g = teilen.von(child.id)
    var scanning by remember { mutableStateOf(false) }
    var eingabe by remember { mutableStateOf("") }
    var frage by remember { mutableStateOf<String?>(null) } // Code, für den noch gefragt wird: zusammenzählen oder übernehmen?
    var busy by remember { mutableStateOf(false) }
    var meldung by remember { mutableStateOf<String?>(null) }
    var askEnd by remember { mutableStateOf(false) }

    fun koppeln(code: String, zusammen: Boolean) {
        frage = null
        busy = true
        meldung = null
        teilen.koppeln(child.id, code, zusammen) { fehler -> busy = false; meldung = fehler }
    }

    fun codeDa(text: String) {
        val code = codeAus(text)
        if (code == null) { meldung = "Das ist kein gültiger Code. Er hat 32 Zeichen."; return }
        val hatFortschritt = child.stars > 0 || child.sessions.isNotEmpty() || child.stickers.isNotEmpty()
        if (hatFortschritt) frage = code else koppeln(code, zusammen = false)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) scanning = true }

    if (scanning) {
        QrScanner(onCode = { scanning = false; codeDa(it) }, onCancel = { scanning = false })
        return
    }
    BackHandler(onBack = onBack)

    Box(Modifier.fillMaxSize().background(M.Blue)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 5.u, vertical = 4.u)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(Icon.BACK, onBack, size = 6.u)
                Spacer(Modifier.width(2.u))
                BasicText("${child.name}: mit anderem Tablet teilen", style = lilita(4.4, Color.White), modifier = Modifier.weight(1f))
                BasicText("Elternbereich", style = nunito(1.8, M.Yellow), modifier = Modifier.comic(M.Ink, 3.u, 0.u).padding(horizontal = 1.8.u, vertical = 0.6.u))
            }
            Spacer(Modifier.height(3.u))
            if (g != null) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.u)) {
                    // Links: QR-Code zum Scannen mit dem anderen Tablet
                    Column(Modifier.width(34.u).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(32.u).comic(Color.White, 2.u, 0.5.u).padding(1.6.u)) { QrBild("putzalarm:${g.code}") }
                        Spacer(Modifier.height(1.5.u))
                        BasicText(codeLesbar(g.code), style = nunito(1.7, Color.White, align = TextAlign.Center))
                    }
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(1.6.u)) {
                        BasicText("Geteilt ✓", style = lilita(4, M.Mint))
                        BasicText(
                            "Sterne, Album-Monster, Schatzkarte, Bosse und Putztage werden mit den anderen Tablets zusammengezählt. " +
                                "Name und Foto bleiben auf diesem Tablet.",
                            style = nunito(1.9, Color.White, FontWeight.Bold),
                        )
                        BasicText(status(g.ok, g.andere, g.fehler, teilen.laeuft), style = nunito(2, M.Yellow))
                        BasicText(
                            "So kommt das andere Tablet dazu: Dort das Kind anlegen (oder öffnen), im Elternbereich auf „Teilen“ tippen " +
                                "und „Code scannen“ wählen. Dann diesen QR-Code vor die Kamera halten, oder ein Foto davon auf dem Handy. " +
                                "Oder den Code verschicken und dort einfügen.",
                            style = nunito(1.7, Color.White, FontWeight.Bold),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(1.6.u)) {
                            Knopf("Jetzt abgleichen") { teilen.abgleichen() }
                            Knopf("Code verschicken") {
                                val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, "Putzalarm-Code zum Teilen (im Elternbereich unter „Teilen“ einfügen): putzalarm:${g.code}")
                                context.startActivity(Intent.createChooser(send, "Code verschicken"))
                            }
                        }
                        Knopf(if (askEnd) "Wirklich beenden? Nochmal tippen" else "Teilen auf diesem Tablet beenden", bg = if (askEnd) M.Pink else Color.White) {
                            if (askEnd) { teilen.beenden(child.id); askEnd = false } else askEnd = true
                        }
                        BasicText("Beim Beenden bleibt der Fortschritt hier so, wie er ist.", style = nunito(1.5, Color.White.copy(alpha = 0.8f), FontWeight.Bold))
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(1.8.u)) {
                    BasicText(
                        "Putzt ${child.name} auch auf einem anderen Tablet? Dann könnt ihr den Fortschritt teilen: Sterne, Album-Monster, " +
                            "Schatzkarte, Bosse und Putztage werden zusammengezählt, auch wenn auf beiden Tablets geputzt wird, bevor sie sich abgleichen. " +
                            "Nur Zahlen gehen ins Internet (Google Firebase, Frankfurt). Name und Foto bleiben auf diesem Tablet.",
                        style = nunito(1.9, Color.White, FontWeight.Bold),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.u), verticalAlignment = Alignment.CenterVertically) {
                        Knopf("Hier starten und Code zeigen", bg = M.Yellow) { teilen.beginnen(child.id) }
                        BasicText("oder", style = nunito(1.9, Color.White))
                        Knopf("Code vom anderen Tablet scannen", bg = M.Yellow) {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) scanning = true
                            else permission.launch(Manifest.permission.CAMERA)
                        }
                    }
                    BasicText("…oder einen verschickten Code einfügen:", style = nunito(1.8, Color.White))
                    Row(horizontalArrangement = Arrangement.spacedBy(1.6.u), verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = eingabe,
                            onValueChange = { eingabe = it.take(120) },
                            singleLine = true,
                            textStyle = nunito(2.2),
                            cursorBrush = SolidColor(M.Pink),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
                            modifier = Modifier.weight(1f).comic(Color.White, 2.u, 0.5.u).padding(horizontal = 2.u, vertical = 1.2.u),
                        )
                        Knopf("Koppeln") { codeDa(eingabe) }
                    }
                    if (busy) BasicText("Verbinde …", style = nunito(2, M.Yellow))
                }
            }
            meldung?.let { BasicText(it, style = nunito(1.9, M.Yellow)) }
        }

        // Nachfrage: Das Kind hat hier schon Fortschritt
        frage?.let { code ->
            Box(Modifier.fillMaxSize().background(M.Ink.copy(alpha = 0.75f)).clickable { frage = null }, contentAlignment = Alignment.Center) {
                Column(
                    Modifier.width(80.u).comic(Color.White, 3.u, 0.6.u, 1.u).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {}.padding(4.u),
                    verticalArrangement = Arrangement.spacedBy(2.u),
                ) {
                    BasicText("${child.name} hat auf diesem Tablet schon Fortschritt", style = lilita(3.4))
                    BasicText(
                        "Zusammenzählen: Was hier gesammelt wurde, kommt zum Stand vom anderen Tablet dazu.\n" +
                            "Übernehmen: Hier gilt danach der Stand vom anderen Tablet. Der bisherige Stand hier wird vorher gesichert.",
                        style = nunito(1.8, weight = FontWeight.Bold),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.u)) {
                        Knopf("Zusammenzählen", bg = M.Yellow) { koppeln(code, zusammen = true) }
                        Knopf("Übernehmen") { koppeln(code, zusammen = false) }
                        Knopf("Abbrechen") { frage = null }
                    }
                }
            }
        }
    }
}

private fun status(ok: Long, andere: Int, fehler: String, laeuft: Boolean): String {
    val wann = if (ok == 0L) "noch nie" else {
        val t = Instant.ofEpochMilli(ok).atZone(ZoneId.systemDefault())
        val tag = when (t.toLocalDate()) {
            LocalDate.now() -> "heute"
            LocalDate.now().minusDays(1) -> "gestern"
            else -> t.format(DateTimeFormatter.ofPattern("d.M."))
        }
        "$tag um ${t.format(DateTimeFormatter.ofPattern("HH:mm"))} Uhr"
    }
    val wer = when (andere) {
        0 -> "Noch kein anderes Tablet gekoppelt."
        1 -> "1 anderes Tablet ist gekoppelt."
        else -> "$andere andere Tablets sind gekoppelt."
    }
    val f = if (fehler.isNotEmpty()) " ($fehler, es wird später nochmal versucht)" else ""
    return (if (laeuft) "Gleiche gerade ab … " else "Zuletzt abgeglichen: $wann$f. ") + wer
}

@Composable
private fun Knopf(text: String, bg: Color = Color.White, onClick: () -> Unit) {
    ComicButton(onClick, bg = bg, radius = 2.u, border = 0.45.u, shadow = 0.6.u, padding = 1.2.u) {
        BasicText(text, style = lilita(2.4))
    }
}

/** QR-Code als schwarze Quadrate auf weißem Grund. */
@Composable
private fun QrBild(text: String, modifier: Modifier = Modifier) {
    val matrix = remember(text) {
        QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, mapOf(com.google.zxing.EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, com.google.zxing.EncodeHintType.MARGIN to 1))
    }
    Canvas(modifier.fillMaxSize().aspectRatio(1f)) {
        val n = matrix.width
        val cell = size.minDimension / n
        drawRect(Color.White)
        for (y in 0 until n) for (x in 0 until n) {
            if (matrix[x, y]) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
        }
    }
}

/** Kamera, die nach einem Putzalarm-QR-Code sucht. */
@Composable
private fun QrScanner(onCode: (String) -> Unit, onCancel: () -> Unit) {
    var found by remember { mutableStateOf(false) }
    val main = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val analyzer = remember {
        val reader = QRCodeReader()
        val hints = mapOf(DecodeHintType.TRY_HARDER to true, DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE))
        ImageAnalysis.Analyzer { image: ImageProxy ->
            try {
                val plane = image.planes[0]
                val buf = plane.buffer
                val data = ByteArray(buf.remaining()).also { buf.get(it) }
                val src = PlanarYUVLuminanceSource(data, plane.rowStride, image.height, 0, 0, image.width, image.height, false)
                val text = try {
                    reader.decode(BinaryBitmap(HybridBinarizer(src)), hints).text
                } catch (e: Exception) {
                    // Vielleicht ein gespiegeltes Bild (Foto vom Handy-Bildschirm) oder hell auf dunkel
                    try { reader.decode(BinaryBitmap(HybridBinarizer(src.invert())), hints).text } catch (e2: Exception) { null }
                } finally {
                    reader.reset()
                }
                if (text != null && codeAus(text) != null) main.post { if (!found) { found = true; onCode(text) } }
            } catch (e: Exception) {
                // nächstes Bild
            } finally {
                image.close()
            }
        }
    }
    BackHandler(onBack = onCancel)
    Box(Modifier.fillMaxSize().background(M.Ink)) {
        CameraPreview(Modifier.fillMaxSize(), analyzer = analyzer, onError = onCancel)
        RoundIconButton(Icon.CLOSE, onCancel, Modifier.align(Alignment.TopStart).padding(3.u))
        BasicText(
            "QR-Code vom anderen Tablet (oder ein Foto davon) vor die Kamera halten",
            style = lilita(3, Color.White, TextAlign.Center),
            modifier = Modifier.align(Alignment.BottomCenter).padding(4.u).comic(M.Ink.copy(alpha = 0.7f), 2.u, 0.u).padding(1.5.u),
        )
    }
}
