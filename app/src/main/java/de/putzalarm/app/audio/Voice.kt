package de.putzalarm.app.audio

import android.content.Context
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import de.putzalarm.app.ui.art.BuerstiBus
import java.io.File
import java.util.Locale

/**
 * Sprachansagen. Feste Sätze kommen als fertige Aufnahmen aus assets/stimme (erzeugt mit
 * tools/stimme_saetze.py z. B. mit VoiceStudio), alles andere, z. B. Namen und Zahlen, spricht die Android-Sprachsynthese.
 * Fehlen die Aufnahmen, spricht die Sprachsynthese alles wie früher. Ersetzt Text für Kinder, die noch nicht lesen.
 * Bürsti behält die in Android eingestellte Stimme, außer sie ist erkennbar eine Frau: dann nimmt er eine männliche
 * deutsche Stimme, wenn das Gerät eine hat; sonst mit der eingestellten Stimme, eine Frauenstimme etwas tiefer. Fehlt die Sprachsynthese, bleibt die App stumm.
 */
class Voice(context: Context) : TextToSpeech.OnInitListener {
    private var ready = false
    private val assets = context.applicationContext.assets
    private val main = Handler(Looper.getMainLooper())

    /**
     * Rolle -> (normalisierter Satz -> Asset-Pfad). Leer, wenn es keine Aufnahmen gibt.
     * assets/stimme: feste Sätze (im Repo). assets/stimme_privat: Sätze mit den Namen der Kinder,
     * nur im Build auf dem PC (steht in .gitignore). Für andere Namen spricht die Gerätestimme.
     */
    private val recorded: Map<String, Map<String, String>> by lazy {
        val all = mutableMapOf<String, MutableMap<String, String>>()
        for (base in listOf("stimme", "stimme_privat")) runCatching {
            val o = org.json.JSONObject(assets.open("$base/index.json").bufferedReader().use { it.readText() })
            o.keys().asSequence().filter { it != "_meta" }.forEach { role ->
                val r = o.getJSONObject(role)
                val m = all.getOrPut(role) { mutableMapOf() }
                r.keys().forEach { m[it] = "$base/" + r.getString(it) }
            }
        }
        all
    }

    /** Die Gerätestimme. Kann einmal auf die Google-Sprachausgabe wechseln, wenn nur diese eine männliche deutsche Stimme hat. */
    private var tts = TextToSpeech(context.applicationContext, this)
    private val appContext = context.applicationContext
    private var probe: TextToSpeech? = null
    /** Stimmlage der Gerätestimme; tiefer, wenn es nur eine Frauenstimme gibt (Ersatzlösung). */
    private var basePitch = 1f
    private var closed = false

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS || closed) return
        val r = tts.setLanguage(Locale.GERMANY)
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) return
        // Bürsti ist ein Mann: eine männliche deutsche Stimme wird automatisch genommen, egal was in den
        // Android-Einstellungen gewählt ist (bei Mama ist dort z. B. eine Frauenstimme eingestellt).
        if (keptSystem(tts) == null && pickMale(tts) == null && tts.defaultEngine != GOOGLE && runCatching { tts.engines.any { it.name == GOOGLE } }.getOrDefault(false)) {
            // Die eingestellte Sprachausgabe (z. B. Samsung) hat keinen Mann: schauen, ob Googles eine hat.
            // Bis die Antwort da ist (höchstens 4 s), wird nichts eingestellt, damit die Rufe nicht doppelt entstehen.
            var settled = false
            val fallback = Runnable { if (!settled && !closed) { settled = true; probe?.shutdown(); probe = null; finishInit() } }
            probe = TextToSpeech(appContext, { st ->
                main.post {
                    if (settled || closed) { if (closed) runCatching { probe?.shutdown() }; return@post }
                    settled = true
                    val g = probe
                    probe = null
                    if (g != null && st == TextToSpeech.SUCCESS &&
                        g.setLanguage(Locale.GERMANY).let { it != TextToSpeech.LANG_MISSING_DATA && it != TextToSpeech.LANG_NOT_SUPPORTED } &&
                        pickMale(g) != null
                    ) {
                        val old = tts
                        tts = g
                        runCatching { old.shutdown() }
                    } else runCatching { g?.shutdown() }
                    finishInit()
                }
            }, GOOGLE)
            main.postDelayed(fallback, 4000)
            return
        }
        finishInit()
    }

    /** Stimme wählen, Stimmlage setzen, Zuhörer anmelden: ab jetzt spricht die App. */
    private fun finishInit() {
        val de = germanVoices(tts)
        val system = runCatching { tts.defaultVoice }.getOrNull()?.takeIf { it.locale.language == "de" }
        // Sonst beste Stimme: höchste Qualität, lokal installierte vor Netzwerk-Stimmen, de-DE vor anderen deutschen
        val best = de.maxWithOrNull(ranking)
        // Ist in Android schon eine Stimme eingestellt, die keine erkennbare Frau ist, bleibt sie (z. B. auf dem Huawei).
        val male = keptSystem(tts) ?: pickMale(tts)
        speakVoice = male ?: system ?: best
        // Ersatzlösung ohne Männerstimme: die vorhandene Stimme etwas tiefer, wenn sie sicher eine Frau ist.
        basePitch = if (male == null && speakVoice?.let { gender(it) } == FEMALE) 0.8f else 1f
        // Monster-Rufe: genau wie vor der Männerstimmen-Auswahl (Google „dea“/„deb“, sonst eine andere als Bürsti).
        // Nicht an die Geschlechter-Erkennung anpassen: Konni gefallen die Rufe so, wie sie waren.
        monsterVoice = (de.filter { "-dea-" in it.name || "-deb-" in it.name }.maxByOrNull { if (it.isNetworkConnectionRequired) 0 else 1 }
            ?: best.takeIf { it != speakVoice }
            ?: de.firstOrNull { it != speakVoice }) ?: speakVoice
        englishVoice = pickEnglish(tts)
        ready = true
        speakVoice?.let { tts.voice = it }
        restoreVoice()
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                // Bürstis Mund: der Text dieses Stücks beginnt jetzt
                if (utteranceId != null && utteranceId.startsWith("seg")) segText.remove(utteranceId)?.let { BuerstiBus.segment(it) }
            }
            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                if (utteranceId == "seg$segId") BuerstiBus.range(start)
            }
            override fun onDone(utteranceId: String?) = done(utteranceId)
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = done(utteranceId)
        })
        pendingClips?.invoke()
        pendingClips = null
    }

    private var pendingClips: (() -> Unit)? = null
    private var speakVoice: android.speech.tts.Voice? = null
    private var monsterVoice: android.speech.tts.Voice? = null
    /** Für englische Rufe wie „Six seven“ (siehe [English]); null, wenn das Gerät keine englische Stimme hat. */
    private var englishVoice: android.speech.tts.Voice? = null

    @Volatile
    private var rendering = false
    @Volatile
    private var renderDone: ((String) -> Unit)? = null

    private fun done(id: String?) {
        if (id == null) return
        if (id.startsWith("clip")) renderDone?.invoke(id)
        else if (id.startsWith("seg")) main.post { if (id == "seg$segId") next() }
    }

    /**
     * Spricht die Monster-Rufe einmal mit hoher Stimme in Dateien, damit sie danach
     * sofort und überlappend als Sound abgespielt werden können.
     */
    fun renderScreams(dir: File, phrases: Map<String, String>, onClip: (String, File) -> Unit) {
        val job = {
            dir.mkdirs()
            // Schon gesprochene Rufe bleiben von Start zu Start liegen; neu gesprochen wird nur, was fehlt.
            // Der Dateiname hängt an Text, Stimme und Stimmlage, damit Änderungen neu gesprochen werden.
            val tag = "${monsterVoice?.name}|1.45|0.92"
            val todo = mutableMapOf<String, Pair<String, File>>()
            // Englische Rufe spricht die englische Stimme (oder, ohne sie, die deutsche mit Lautschrift)
            fun english(spoken: String) = English[norm(spoken)]
            fun said(spoken: String) = english(spoken)?.let { if (englishVoice != null) spoken else it } ?: spoken
            fun tagOf(spoken: String) = if (english(spoken) != null) "${englishVoice?.name}|1.45|0.92" else tag
            phrases.forEach { (shown, spoken) ->
                // Fertige Aufnahmen (mehrere ängstliche Stimmen) haben Vorrang vor der Gerätestimme
                val recs = recorded.filterKeys { it.startsWith("monster") }.values.mapNotNull { it[norm(spoken)] }
                val files = recs.mapNotNull { name ->
                    runCatching {
                        val f = File(dir, "el_" + name.replace('/', '_'))
                        if (f.length() < 500) assets.open(name).use { inp -> f.outputStream().use { inp.copyTo(it) } }
                        f
                    }.getOrNull()
                }
                // Die alte Gerätestimme entsteht trotzdem, damit man im Elternbereich zurückschalten kann
                files.forEach { onClip(shown, it) }
                val file = File(dir, "ruf_${"${said(spoken)}|${tagOf(spoken)}".hashCode().toUInt()}.wav")
                if (file.length() > 1000) onClip(shown, file) else todo["clip${todo.size}"] = shown to file
            }
            if (todo.isNotEmpty()) {
                val lastId = "clip${todo.size - 1}"
                renderDone = { id ->
                    todo[id]?.let { (shown, file) -> if (file.length() > 1000) onClip(shown, file) }
                    if (id == lastId) rendering = false
                }
                // Kleine, hohe Stimme, aber natürliche Betonung; die Stimmlage variiert beim Abspielen.
                rendering = true
                tts.setPitch(1.45f)
                tts.setSpeechRate(0.92f)
                todo.forEach { (id, v) ->
                    val spoken = phrases.getValue(v.first)
                    ((if (english(spoken) != null) englishVoice else null) ?: monsterVoice)?.let { tts.voice = it }
                    tts.synthesizeToFile(said(spoken), Bundle(), v.second, id)
                }
                restoreVoice()
            }
        }
        if (ready) job() else pendingClips = job
    }

    private fun restoreVoice() {
        speakVoice?.let { tts.voice = it }
        tts.setPitch(basePitch)
        tts.setSpeechRate(0.95f)
    }

    /** Ein Stück einer Ansage: Aufnahme (Datei) oder Gerätestimme, dazu der gesprochene Text für Bürstis Mund. */
    private class Seg(val clip: Boolean, val what: String, val text: String, val english: Boolean = false)

    private val queue = ArrayDeque<Seg>()
    private val segText = java.util.concurrent.ConcurrentHashMap<String, String>()
    private var player: MediaPlayer? = null
    private var segId = 0
    private var sayPitch = 1f

    /**
     * Ansage. Unterbricht, was gerade läuft. [role] wählt die aufgenommene Stimme ("buersti" oder "darth");
     * [pitch] gilt für die Teile, die die Gerätestimme spricht.
     */
    fun say(text: String, pitch: Float = 1f, role: String = "buersti") {
        halt()
        sayPitch = pitch
        val rec = recorded[role].orEmpty()
        val segs = mutableListOf<Seg>()
        var special = false
        fun speak(t: String) {
            val last = segs.lastOrNull()
            if (last != null && !last.clip && !last.english) segs[segs.size - 1] = Seg(false, last.what + " " + t, last.text + " " + t) else segs += Seg(false, t, t)
        }
        for (sen in sentences(text)) {
            // Englisches wie „Six seven!“ mit englischer Stimme (ohne sie deutsch in Lautschrift)
            val de = English[norm(sen)]
            if (de != null) { special = true; segs += Seg(false, if (englishVoice != null) sen else de, sen, english = englishVoice != null); continue }
            val whole = rec[norm(sen)]
            if (whole != null) { segs += Seg(true, whole, sen); continue }
            for (p in parts(sen)) rec[norm(p)]?.let { segs += Seg(true, it, p) } ?: fit(p.split(' ').filter { it.isNotBlank() }, rec, segs, ::speak)
        }
        if (segs.none { it.clip } && !special) {
            // Keine Aufnahme dabei: wie früher alles in einem Rutsch mit der Gerätestimme
            if (!ready) return
            queue += Seg(false, text, text)
        } else queue += segs
        next()
    }

    /**
     * Satzteil ohne eigene Aufnahme, z. B. "Hallo Maja!": vorn und hinten das längste aufgenommene Stück
     * nehmen ("Hallo"), nur der Rest (der Name, eine Zahl) geht an die Gerätestimme.
     */
    private fun fit(words: List<String>, rec: Map<String, String>, segs: MutableList<Seg>, speak: (String) -> Unit) {
        if (words.isEmpty()) return
        fun clip(ws: List<String>) = norm(ws.joinToString(" ")).takeIf { it.isNotEmpty() }?.let { rec[it] }
        fun seg(path: String, ws: List<String>) = Seg(true, path, ws.joinToString(" "))
        clip(words)?.let { segs += seg(it, words); return }
        for (i in words.size - 1 downTo 1) clip(words.subList(0, i))?.let { segs += seg(it, words.subList(0, i)); fit(words.subList(i, words.size), rec, segs, speak); return }
        for (i in 1 until words.size) clip(words.subList(i, words.size))?.let {
            val tail = seg(it, words.subList(i, words.size))
            fit(words.subList(0, i), rec, segs, speak); segs += tail; return
        }
        speak(words.joinToString(" "))
    }

    private fun next() {
        val seg = queue.removeFirstOrNull() ?: run { BuerstiBus.end(); return }
        val what = seg.what
        val id = ++segId
        if (seg.clip) {
            val ok = runCatching {
                assets.openFd(what).use { fd ->
                    player = MediaPlayer().apply {
                        setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                        setOnCompletionListener { it.release(); if (player === it) player = null; if (id == segId) next() }
                        prepare()
                        start()
                        BuerstiBus.segment(seg.text, duration)
                    }
                }
            }.isSuccess
            if (!ok) next()
        } else {
            if (!ready) { next(); return }
            // Während die Monster-Rufe noch entstehen, nicht dazwischenfunken, sondern hinten anstellen.
            if (sayPitch != 1f) tts.setPitch(sayPitch * basePitch)
            segText["seg$id"] = seg.text
            if (seg.english) englishVoice?.let { tts.voice = it }
            tts.speak(what, if (rendering) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH, null, "seg$id")
            if (seg.english) speakVoice?.let { tts.voice = it }
            if (sayPitch != 1f) tts.setPitch(basePitch)
        }
    }

    private fun halt() {
        queue.clear()
        segText.clear()
        BuerstiBus.end()
        segId++
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
        if (ready && !rendering) tts.stop()
    }

    /** Spricht gerade etwas (z. B. der Schluss-Spruch)? */
    val speaking: Boolean get() = queue.isNotEmpty() || player != null || (ready && tts.isSpeaking)

    fun stop() {
        halt()
        if (ready) tts.stop()
    }

    fun shutdown() {
        closed = true
        halt()
        probe?.shutdown()
        probe = null
        tts.shutdown()
    }

    companion object {
        private const val GOOGLE = "com.google.android.tts"
        private const val MALE = 1
        private const val FEMALE = 2

        private val ranking = compareBy<android.speech.tts.Voice> { it.quality }
            .thenBy { if (it.isNetworkConnectionRequired) 0 else 1 }
            .thenBy { if (it.locale.country == "DE") 1 else 0 }

        /**
         * Englische Sätze (normalisiert) -> so spricht sie die deutsche Stimme, falls es keine englische gibt.
         * „Six seven“ (Konni, 21.12.2026) klingt nur mit englischer Stimme richtig.
         */
        val English = mapOf("six seven" to "Sicks sewen!")

        /** Englische Stimme: installierte vor Netzwerk-Stimmen, Männer (Google en-US iom/iol/tpd, en-GB rjs) vor anderen, USA vor anderen. */
        private fun pickEnglish(t: TextToSpeech) = runCatching {
            t.voices?.filter { it.locale.language == "en" && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
        }.getOrNull().orEmpty().maxWithOrNull(
            compareBy<android.speech.tts.Voice> { if (it.isNetworkConnectionRequired) 0 else 1 }
                .thenBy { if (Regex("-x-(iom|iol|tpd|rjs)(-|$)").containsMatchIn(it.name.lowercase(Locale.ROOT)) || gender(it) == MALE) 1 else 0 }
                .thenBy { if (it.locale.country == "US") 1 else 0 }
                .thenBy { it.quality }
        )

        /** Installierte deutsche Stimmen einer Sprachausgabe. */
        private fun germanVoices(t: TextToSpeech) = runCatching {
            t.voices?.filter { it.locale.language == "de" && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
        }.getOrNull().orEmpty()

        /** Die in Android eingestellte deutsche Stimme, solange sie nicht sicher eine Frau ist; sonst null. */
        private fun keptSystem(t: TextToSpeech) = runCatching { t.defaultVoice }.getOrNull()
            ?.takeIf { it.locale.language == "de" && gender(it) != FEMALE && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }

        /** Beste männliche deutsche Stimme, lokale vor Netzwerk-Stimmen; null, wenn keine erkennbar ist. */
        private fun pickMale(t: TextToSpeech) = germanVoices(t).filter { gender(it) == MALE }
            .maxWithOrNull(compareBy<android.speech.tts.Voice> { if (it.isNetworkConnectionRequired) 0 else 1 }.then(ranking))

        /**
         * Android verrät das Geschlecht einer Stimme nicht. Bekannt: Google de-de-x-deb und -deg sind Männer,
         * -dea und -nfh Frauen; Samsung nennt Stimmen …SMTm… / …SMTf…; manche Hersteller schreiben male/female in Name oder Merkmale.
         */
        private fun gender(v: android.speech.tts.Voice): Int {
            val n = v.name.lowercase(Locale.ROOT)
            val f = (v.features ?: emptySet<String>()).joinToString(" ").lowercase(Locale.ROOT)
            return when {
                Regex("-x-(deb|deg)(-|$)").containsMatchIn(n) -> MALE
                Regex("-x-(dea|nfh)(-|$)").containsMatchIn(n) -> FEMALE
                "smtm" in n -> MALE
                "smtf" in n -> FEMALE
                "female" in n || "female" in f || "frau" in n -> FEMALE
                "male" in n || "male" in f || "mann" in n -> MALE
                else -> 0
            }
        }

        // Gleiche Regeln wie tools/stimme_saetze.py (sentences, parts, norm)
        private val Sentence = Regex("[^.!?]+[.!?]*")
        private val Part = Regex("[^,:]+[,:]*")
        fun norm(s: String) = s.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N} ]"), " ").replace(Regex(" +"), " ").trim()
        fun sentences(t: String) = Sentence.findAll(t).map { it.value.trim() }.filter { norm(it).isNotEmpty() }.toList()
        fun parts(t: String) = Part.findAll(t).map { it.value.trim() }.filter { norm(it).isNotEmpty() }.toList()
    }
}
