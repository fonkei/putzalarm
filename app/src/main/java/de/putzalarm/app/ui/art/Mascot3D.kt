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

    private var warm: BuerstiScene? = null

    /** Die beim Start vorgeladene Szene, solange der Ladebildschirm auf sie wartet (bleibt auch nach [takeWarm]). */
    var loading by mutableStateOf<BuerstiScene?>(null)
        private set

    /** Vorladen ging gar nicht: der Ladebildschirm wartet dann nicht. */
    var loadFailed by mutableStateOf(false)
        private set

    /**
     * Lädt die Szene gleich beim App-Start unsichtbar hinter der App (die Seite malt nichts, bis sie auftreten soll).
     * Der erste Bürsti übernimmt sie dann fertig geladen.
     */
    fun prewarm(activity: android.app.Activity, looks: List<Outfit>) {
        if (warm != null || !enabled) return
        runCatching {
            // die Szene zeigt das erste Outfit und übersetzt die Shader für alle anderen gleich mit
            val json = JSONObject((looks.firstOrNull() ?: Outfit()).toJson(null))
                .put("warm", JSONArray(looks.drop(1).map { JSONObject(it.toJson(null)) }))
            val s = BuerstiScene(activity, json.toString())
            val px = (activity.resources.displayMetrics.density * 300).toInt()
            s.web.layoutParams = android.widget.FrameLayout.LayoutParams(px, px * 4 / 3)
            // ganz nach hinten, hinter die Oberfläche der App
            (activity.window.decorView as android.view.ViewGroup).addView(s.web, 0)
            warm = s
            loading = s
        }.onFailure { Log.w(TAG, "Vorladen ging nicht: ${it.message}"); loadFailed = true }
    }

    /**
     * Fertig geladene Szene vom letzten Bildschirm (unsichtbar, malt nichts). Der nächste Bildschirm mit Bürsti
     * übernimmt sie, statt die WebView neu anzulegen und alles neu zu laden (das dauerte auf dem Tablet Sekunden).
     */
    private var spare: BuerstiScene? = null

    /** Wie viele Bildschirme gerade eine Szene zeigen (beim Überblenden kurz zwei). */
    var inUse by mutableStateOf(0)
        private set

    /** Gibt es gleich eine fertige Szene zum Übernehmen? Dann muss der nächste Bürsti nicht lange warten. */
    val hasSpare: Boolean get() = spare != null || inUse > 0

    fun takeWarm(): BuerstiScene? {
        spare?.takeIf { !it.usable }?.let { it.destroy(); spare = null }
        val s = warm?.also { warm = null } ?: spare?.also { spare = null } ?: return null
        (s.web.parent as? android.view.ViewGroup)?.removeView(s.web)
        return s
    }

    internal fun acquired() { inUse++ }

    /** Ein Bildschirm braucht die Szene nicht mehr: unsichtbar aufheben für den nächsten (eine reicht), sonst wegwerfen. */
    internal fun release(s: BuerstiScene) {
        inUse = (inUse - 1).coerceAtLeast(0)
        if (enabled && spare == null && s.usable) {
            s.js("B.hide&&B.hide()")
            // Die WebView zeigt beim Wiederanhängen sonst noch ihr letztes Bild (alter Bildschirm, alte Größe),
            // bevor die Szene neu malt: das blitzte kurz auf. Darum ganz durchsichtig, bis der nächste Auftritt läuft.
            s.web.alpha = 0f
            (s.web.parent as? android.view.ViewGroup)?.removeView(s.web)
            spare = s
        } else {
            s.destroy()
        }
    }

    fun dropWarm() {
        warm?.destroy()
        warm = null
        spare?.destroy()
        spare = null
        loading = null
    }

    /** true, solange Bürsti gleich erst hereinfliegt: so lange wartet seine Begrüßung (siehe [awaitArrival]). */
    var arriving by mutableStateOf(true)

    /** Wartet, bis Bürsti gelandet ist (oder eingeblendet, oder es gibt nur Bilder), höchstens [maxMs]. */
    suspend fun awaitArrival(maxMs: Long = 20000L) {
        val waited = kotlinx.coroutines.withTimeoutOrNull(maxMs) {
            var had = false
            androidx.compose.runtime.snapshotFlow { arriving && enabled }.first { if (it) had = true; !it }
            had
        }
        // nach der Landung kurz durchatmen, dann erst reden
        if (waited == true) delay(500)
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

    /** Bürsti beginnt den „Six seven“-Move; die App lässt ihn das dazu rufen (siehe App). */
    var onSixSeven: (() -> Unit)? = null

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
    put("capePat", capePattern ?: JSONObject.NULL)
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
        // Liegt schon eine fertige Szene bereit (vom letzten Bildschirm), geht es fast sofort weiter
        delay(if (Buersti3D.hasSpare) QuickStartDelayMs else StartDelayMs)
        // Erst wenn der alte Bildschirm sie abgegeben hat (Überblenden vorbei), sonst gäbe es eine zweite WebView
        kotlinx.coroutines.withTimeoutOrNull(2500L) {
            androidx.compose.runtime.snapshotFlow { Buersti3D.inUse }.first { it == 0 }
        }
        withFrameNanos { }
        started = true
    }
    // Beim ersten Auftritt nach dem App-Start bleibt der Platz leer, bis er hereinfliegt
    val first = remember { !Buersti3D.introShown }
    // Liegt die fertige 3D-Szene schon bereit (vom letzten Bildschirm), kein altes Ersatzbild dazwischen zeigen:
    // es sieht anders aus als der 3D-Bürsti und blitzte beim Wechsel kurz auf (Konni, 2026-12-08)
    val reuse = remember { Buersti3D.hasSpare }
    if (started) {
        Mascot3DLive(modifier, pose, look, onTap, fallback, first, reuse)
    } else {
        Box(modifier.aspectRatio(3f / 4f)) {
            if (!first && !reuse) fallback(Modifier.fillMaxSize())
            if (onTap != null) Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { onTap() })
        }
    }
}

/**
 * true, während der Bildschirm gerade ausgeblendet wird (Bildschirmwechsel). Die WebView macht das Ausblenden der
 * Oberfläche nicht mit, darum blendet Bürsti sich dann selbst aus, statt bis zum Schluss voll dazustehen und zu verschwinden.
 */
val LocalScreenLeaving = androidx.compose.runtime.compositionLocalOf { false }

/** So lange nach dem Erscheinen eines Bildschirms wartet der 3D-Bürsti, bevor seine WebView entsteht. */
private const val StartDelayMs = 900L

/** Dasselbe, wenn die Szene vom letzten Bildschirm schon fertig bereitliegt. */
private const val QuickStartDelayMs = 150L

/**
 * Eine WebView mit der 3D-Szene. Sie kann schon beim App-Start im Hintergrund laden ([Buersti3D.prewarm]):
 * das erste Laden (vor allem das Übersetzen der Shader) dauert auf dem Tablet viele Sekunden.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility", "JavascriptInterface")
class BuerstiScene(context: android.content.Context, json: String) {
    private val main = Handler(Looper.getMainLooper())
    var ready by mutableStateOf(false)
        private set

    /** Wie weit die Shader übersetzt sind (0..1), für den Ladebildschirm. */
    var progress by mutableStateOf(0f)
        private set
    val web: WebView

    init {
        val t0 = android.os.SystemClock.uptimeMillis()
        web = WebView(context).also { Log.i(Tempo.TAG, "WebView angelegt in ${android.os.SystemClock.uptimeMillis() - t0} ms") }.apply {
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
                @JavascriptInterface fun landed() { Log.i(TAG, "gelandet"); main.post { Buersti3D.arriving = false } }
                @JavascriptInterface fun progress(f: Float) { main.post { this@BuerstiScene.progress = f } }
                @JavascriptInterface fun ready() { Log.i(TAG, "bereit"); main.post { ready = true } }
                @JavascriptInterface fun fail() { Log.w(TAG, "kein WebGL"); main.post { Buersti3D.enabled = false } }
                @JavascriptInterface fun slow() { Log.w(TAG, "zu langsam"); main.post { Buersti3D.enabled = false } }
                @JavascriptInterface fun log(msg: String) { Log.i(TAG, msg) }
                @JavascriptInterface fun sixSeven() { main.post { BuerstiBus.onSixSeven?.invoke() } }
            }, "Android")
            loadUrl("file:///android_asset/buersti/index.html#" + Uri.encode(json))
        }
    }

    fun js(code: String) = web.evaluateJavascript(code, null)

    private var destroyed = false

    /** Noch brauchbar: nicht weggeworfen, und das Fenster, zu dem sie gehört, gibt es noch. */
    val usable: Boolean
        get() = !destroyed && (web.context as? android.app.Activity)?.let { it.isFinishing || it.isDestroyed } != true

    fun destroy() {
        if (destroyed) return
        destroyed = true
        (web.parent as? android.view.ViewGroup)?.removeView(web)
        web.stopLoading()
        web.destroy()
    }
}

@Composable
private fun Mascot3DLive(
    modifier: Modifier,
    pose: HeroPose?,
    look: Outfit,
    onTap: (() -> Unit)?,
    fallback: @Composable (Modifier) -> Unit,
    first: Boolean,
    reuse: Boolean = false,
) {
    val context = LocalContext.current
    val leaving = LocalScreenLeaving.current
    val leavingNow by androidx.compose.runtime.rememberUpdatedState(leaving)
    // die beim App-Start vorgeladene Szene übernehmen, sonst eine neue laden
    val scene = remember { Buersti3D.takeWarm() ?: BuerstiScene(context, look.toJson(pose)) }
    val web = scene.web
    val ready = scene.ready
    var flying by remember { mutableStateOf(false) }
    var introDone by remember { mutableStateOf(false) }
    // Ersatzbild unter der (noch unsichtbaren) Szene: sofort, außer beim ersten Mal (dann erst nach FirstWaitMs)
    var placeholder by remember { mutableStateOf(!first && !reuse) }
    LaunchedEffect(Unit) {
        if (!placeholder) {
            // Sollte die übernommene Szene doch nicht bereit sein, kommt das Ersatzbild nach kurzer Zeit
            delay(if (reuse && !first) 1500L else FirstWaitMs)
            if (!scene.ready) { placeholder = true; Buersti3D.arriving = false }
        }
    }
    // Ersatzbild blendet aus, während Bürsti einblendet (auch bei einer übernommenen, schon fertigen Szene)
    val placeholderFade = remember { androidx.compose.animation.core.Animatable(1f) }
    val placeholderAlpha = placeholderFade.value
    LaunchedEffect(ready, look, pose) {
        if (ready) web.evaluateJavascript("B.set(${look.toJson(pose)})", null)
    }
    // Die Szene hat unsichtbar fertig geladen: beim ersten Mal fliegt Bürsti herein, sonst blendet er über das Bild
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        // Erst auftreten, wenn die WebView auf diesem Bildschirm ihre neue Größe hat (eine übernommene Szene kommt
        // von einem anders großen Bildschirm); sonst taucht Bürsti kurz in der alten Größe auf und springt dann
        var frames = 0
        var lastSize = -1L
        while (frames < 30) {
            withFrameNanos { }
            frames++
            val size = web.width.toLong() shl 32 or web.height.toLong()
            if (web.isAttachedToWindow && web.width > 0 && !web.isLayoutRequested && size == lastSize) break
            lastSize = size
        }
        // auch wenn es so lange gedauert hat, dass schon das Bild dastand: er fliegt trotzdem herein
        val fly = !Buersti3D.introShown
        Buersti3D.introShown = true
        if (!fly) Buersti3D.arriving = false else flying = true
        web.evaluateJavascript("B.intro('${if (fly) "fly" else if (reuse) "show" else "fade"}')", null)
        if (web.alpha < 1f) {
            // Szene ist jetzt unsichtbar (Canvas durchsichtig) und malt neu: ein paar Bilder warten, dann die WebView zeigen;
            // Bürsti blendet dann über die Szene selbst ein
            repeat(2) { withFrameNanos { } }
            delay(50)
            if (!leavingNow) web.alpha = 1f
        }
        introDone = true
        placeholderFade.animateTo(0f, tween(350))
    }
    // Läuft schon ein Satz (z. B. die Begrüßung, während die Szene noch lud), steigt der Mund gleich ein;
    // die nächsten Wortgrenzen der Stimme bringen ihn auf die richtige Stelle
    LaunchedEffect(ready) {
        if (ready) BuerstiBus.current?.let { web.evaluateJavascript(it, null) }
    }
    LaunchedEffect(leaving) {
        // Wechsel abgebrochen (gleich wieder zurück): wieder zeigen
        if (!leaving) { if (introDone) web.alpha = 1f; return@LaunchedEffect }
        val from = web.alpha
        val t0 = withFrameNanos { it }
        while (true) {
            val k = ((withFrameNanos { it } - t0) / 200_000_000f).coerceAtMost(1f)
            web.alpha = from * (1f - k)
            if (k >= 1f) break
        }
    }
    DisposableEffect(web) {
        Buersti3D.acquired()
        val off = BuerstiBus.listen { js -> if (scene.ready) web.evaluateJavascript(js, null) }
        onDispose {
            off()
            // verschwindet er mitten im Flug (oder vorher, beim ersten Mal), soll niemand auf ihn warten
            if (flying || first) Buersti3D.arriving = false
            // nicht wegwerfen: der nächste Bildschirm übernimmt die fertige Szene
            Buersti3D.release(scene)
        }
    }
    Box(modifier.aspectRatio(3f / 4f)) {
        if (placeholder && placeholderAlpha > 0f) fallback(Modifier.fillMaxSize().alpha(placeholderAlpha))
        AndroidView({ (web.parent as? android.view.ViewGroup)?.removeView(web); web }, Modifier.fillMaxSize())
        if (onTap != null) {
            Box(
                Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {
                    if (scene.ready) web.evaluateJavascript("B.poke()", null)
                    onTap()
                },
            )
        }
    }
}
