package de.putzalarm.app.ui.art

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.json.JSONObject

/**
 * Der neue Super Bürsti als echte 3D-Figur (Skelett, sprechendes Gesicht, Stoff-Umhang).
 * Die Szene liegt in assets/buersti (gebaut mit design/pro/build.py) und läuft in einer durchsichtigen WebView.
 */
object Buersti3D {
    /** false, wenn das Gerät kein 3D kann oder zu langsam ist: dann zeigt die App wieder die fertigen Bilder. */
    var enabled by mutableStateOf(true)

    /** Ist Bürsti seit dem App-Start bzw. Kinderwechsel schon hereingeflogen? Danach blendet er nur sanft ein. */
    var introShown = false

    /** Das Kind, für das er zuletzt hereingeflogen ist (Kinderwechsel = neuer Reinflug). */
    var lastChild: Any? = null

    /** true, solange Bürsti gleich erst hereinfliegt: so lange wartet seine Begrüßung (siehe [awaitArrival]). */
    var arriving by mutableStateOf(true)

    /** Wartet, bis Bürsti gelandet ist (oder eingeblendet, oder es gibt nur Bilder), höchstens [maxMs]. */
    suspend fun awaitArrival(maxMs: Long = 20000L) {
        kotlinx.coroutines.withTimeoutOrNull(maxMs) {
            androidx.compose.runtime.snapshotFlow { arriving && enabled }.first { !it }
        }
    }
}

/** Beim ersten Mal so lange ohne Ersatzbild warten; lädt die Szene länger, steht doch erst das Bild da. */
private const val FirstWaitMs = 15000L

/** Sprachausgabe -> Mund von Bürsti. [de.putzalarm.app.audio.Voice] meldet, was gerade gesprochen wird. */
object BuerstiBus {
    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableListOf<(String) -> Unit>()

    fun listen(l: (String) -> Unit): () -> Unit {
        listeners += l
        return { listeners -= l }
    }

    /** Spricht Bürsti gerade? Die fertigen Bilder bewegen dann den Mund. */
    var talking by mutableStateOf(false)
        private set

    /** Der Satz, der gerade läuft: so kann ein 3D-Bürsti, der erst mittendrin fertig geladen ist, noch mitsprechen. */
    var current: String? = null
        private set

    private fun send(js: String) = main.post { listeners.toList().forEach { it(js) } }

    /** Ein Stück Text beginnt; [durMs] ist die Länge einer Aufnahme (0 = Gerätestimme, die Wortgrenzen meldet). */
    fun segment(text: String, durMs: Int = 0) {
        val js = "B.say(${JSONObject.quote(text)},$durMs)"
        main.post { talking = true; current = js }
        send(js)
    }

    /** Die Gerätestimme beginnt das Wort an Stelle [start] im zuletzt gemeldeten Text. */
    fun range(start: Int) = send("B.range($start)")

    fun end() {
        main.post { talking = false; current = null }
        send("B.end()")
    }
}

private const val TAG = "Buersti3D"

private fun Outfit.toJson(pose: HeroPose?) = JSONObject().apply {
    put("costume", costume.key)
    put("cape", String.format("#%06X", cape.toArgb() and 0xFFFFFF))
    put("hat", gear.firstOrNull { it.slot == GearSlot.HAT }?.key ?: JSONObject.NULL)
    put("glasses", gear.firstOrNull { it.slot == GearSlot.GLASSES }?.key ?: JSONObject.NULL)
    put("moves", JSONArray(moves.ifEmpty { HeroPose.Basic }.map { it.key }))
    put("pose", pose?.key ?: JSONObject.NULL)
}.toString()

/**
 * Bürsti in 3D. Die Szene lädt unsichtbar; ist sie fertig, fliegt er beim ersten Mal nach dem App-Start herein,
 * sonst blendet er sanft über [fallback] (die alten Bilder) ein.
 * Antippen geht an die App ([onTap]) und lässt ihn eine neue Bewegung machen.
 */
@Composable
fun Mascot3D(
    modifier: Modifier,
    pose: HeroPose?,
    look: Outfit,
    onTap: (() -> Unit)?,
    fallback: @Composable (Modifier) -> Unit,
) {
    // Die WebView anzulegen hält das Tablet kurz an. Darum erst, wenn der Bildschirmwechsel vorbei ist:
    // bis dahin steht Bürsti als fertiges Bild da, und Überblenden und Lade-Hüpfen laufen flüssig.
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(StartDelayMs)
        withFrameNanos { }
        started = true
    }
    // Beim ersten Auftritt nach dem App-Start bleibt der Platz leer, bis er hereinfliegt
    val first = remember { !Buersti3D.introShown }
    if (started) {
        Mascot3DLive(modifier, pose, look, onTap, fallback, first)
    } else {
        Box(modifier.aspectRatio(3f / 4f)) {
            if (!first) fallback(Modifier.fillMaxSize())
            if (onTap != null) Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { onTap() })
        }
    }
}

/** So lange nach dem Erscheinen eines Bildschirms wartet der 3D-Bürsti, bevor seine WebView entsteht. */
private const val StartDelayMs = 900L

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility", "JavascriptInterface")
@Composable
private fun Mascot3DLive(
    modifier: Modifier,
    pose: HeroPose?,
    look: Outfit,
    onTap: (() -> Unit)?,
    fallback: @Composable (Modifier) -> Unit,
    first: Boolean,
) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    var flying by remember { mutableStateOf(false) }
    // Ersatzbild unter der (noch unsichtbaren) Szene: sofort, außer beim ersten Mal (dann erst nach FirstWaitMs)
    var placeholder by remember { mutableStateOf(!first) }
    LaunchedEffect(Unit) {
        if (!placeholder) {
            delay(FirstWaitMs)
            if (!ready) { placeholder = true; Buersti3D.arriving = false }
        }
    }
    val placeholderAlpha by animateFloatAsState(if (ready) 0f else 1f, tween(350), label = "buersti")
    val web = remember {
        val t0 = android.os.SystemClock.uptimeMillis()
        WebView(context).also { Log.i(Tempo.TAG, "WebView angelegt in ${android.os.SystemClock.uptimeMillis() - t0} ms") }.apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            // ohne feste Größe meldet die WebView der Seite 0 px Höhe und Bürsti wird unsichtbar gezeichnet
            layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
            settings.javaScriptEnabled = true
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            // Berührungen gehen an die App, nicht an die Szene
            setOnTouchListener { _, _ -> true }
            // Meldungen der Szene landen im Geräteprotokoll (adb logcat -s Buersti3D)
            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                    Log.i(TAG, "${m.message()} (${m.lineNumber()})")
                    return true
                }
            }
            Log.i(TAG, "WebView ${WebView.getCurrentWebViewPackage()?.versionName}")
            // Testversionen: vom PC aus per chrome://inspect hineinschauen
            if (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) WebView.setWebContentsDebuggingEnabled(true)
            addJavascriptInterface(object {
                @JavascriptInterface fun landed() { Log.i(TAG, "gelandet"); post { Buersti3D.arriving = false } }
                @JavascriptInterface fun ready() { Log.i(TAG, "bereit"); post { ready = true } }
                @JavascriptInterface fun fail() { Log.w(TAG, "kein WebGL"); post { Buersti3D.enabled = false } }
                @JavascriptInterface fun slow() { Log.w(TAG, "zu langsam"); post { Buersti3D.enabled = false } }
                @JavascriptInterface fun log(msg: String) { Log.i(TAG, msg) }
            }, "Android")
            loadUrl("file:///android_asset/buersti/index.html#" + Uri.encode(look.toJson(pose)))
        }
    }
    LaunchedEffect(ready, look, pose) {
        if (ready) web.evaluateJavascript("B.set(${look.toJson(pose)})", null)
    }
    // Die Szene hat unsichtbar fertig geladen: beim ersten Mal fliegt Bürsti herein, sonst blendet er über das Bild
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        val fly = !placeholder && !Buersti3D.introShown
        Buersti3D.introShown = true
        if (!fly) Buersti3D.arriving = false else flying = true
        web.evaluateJavascript("B.intro('${if (fly) "fly" else "fade"}')", null)
    }
    // Läuft schon ein Satz (z. B. die Begrüßung, während die Szene noch lud), steigt der Mund gleich ein;
    // die nächsten Wortgrenzen der Stimme bringen ihn auf die richtige Stelle
    LaunchedEffect(ready) {
        if (ready) BuerstiBus.current?.let { web.evaluateJavascript(it, null) }
    }
    DisposableEffect(web) {
        val off = BuerstiBus.listen { js -> if (ready) web.evaluateJavascript(js, null) }
        onDispose {
            off()
            // verschwindet er mitten im Flug (oder vorher, beim ersten Mal), soll niemand auf ihn warten
            if (flying || first) Buersti3D.arriving = false
            web.stopLoading()
            web.destroy()
        }
    }
    Box(modifier.aspectRatio(3f / 4f)) {
        if (placeholder && placeholderAlpha > 0f) fallback(Modifier.fillMaxSize().alpha(placeholderAlpha))
        AndroidView({ web }, Modifier.fillMaxSize())
        if (onTap != null) {
            Box(
                Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {
                    if (ready) web.evaluateJavascript("B.poke()", null)
                    onTap()
                },
            )
        }
    }
}
