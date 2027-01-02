package de.putzalarm.app.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import de.putzalarm.app.ui.art.Costume
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

/*
 * Den Putzstand eines Kindes zwischen zwei (oder mehr) Tablets teilen, über Firebase (Firestore, Projekt putzalarm-sync).
 *
 * - Ohne Firebase-Bibliothek und ohne Google-Dienste: nur einfache HTTPS-Aufrufe an die Firestore-REST-Schnittstelle.
 * - Hochgeladen werden nur Zahlen (Sterne, Monster-Nummern, Putzzeiten, Kostüm-Auswahl). Name, Alter und Foto bleiben auf dem Tablet.
 * - Pfad: teilen/{code}/geraete/{geraet}. Nur wer den langen Zufallscode kennt, kann lesen oder schreiben (Firestore-Regeln),
 *   Löschen ist dort ganz verboten.
 * - Jedes Tablet schreibt nur sein eigenes Dokument (seinen Beitrag, siehe TeilenKern.kt), nie das der anderen.
 * - Daten der Kinder gehen nie verloren: Ein Abgleich zählt nur dazu (nie weniger Sterne, nie weniger Album-Monster),
 *   und vor dem ersten Koppeln wird kinder.json als Sicherung kopiert.
 */

private const val Basis = "https://firestore.googleapis.com/v1/projects/putzalarm-sync/databases/(default)/documents/teilen"

/**
 * Startstand eines geteilten Kindes: vom Tablet, das das Teilen begonnen hat, inklusive gemeinsamer Reihenfolgen.
 * [base2]: ab welchem Stand die Helden-Anzüge eingereiht werden (siehe placeHeroes), damit sie auf allen Tablets
 * bei denselben Sternen frei werden; -1 = noch unbekannt (Startstand von vor dem 10.12.2026).
 * [base3]: dasselbe für die gemusterten Umhänge (21.12.2026), [base4] für die zwölf neuen Kostüme (21.12.2026),
 * [base5] für die fünf eigenen Figuren (26.12.2026).
 * [kisten2], [kistenBase2]: Reihenfolge und Startkiste der zweiten Runde Kisten-Schätze (21.12.2026); leer bzw. -1 = unbekannt.
 */
data class Start(
    val stand: Stand, val seed: Int, val base: Int, val kisten: List<String>, val base2: Int = -1, val base3: Int = -1, val base4: Int = -1,
    val kisten2: List<String> = emptyList(), val kistenBase2: Int = -1, val base5: Int = -1,
    /** 30.12.2026: sieben neue Kostüme und dritte Runde Kisten-Schätze (wie base5 bzw. kisten2/kistenBase2). */
    val base6: Int = -1, val kisten3: List<String> = emptyList(), val kistenBase3: Int = -1,
)

/** Was dieses Tablet zu einem geteilten Kind weiß. */
data class Geteilt(
    val code: String,
    /** Alles, was auf diesem Tablet seit dem Koppeln dazugekommen ist. */
    val beitrag: Stand = Stand(),
    /** Der Stand des Kindes direkt nach dem letzten Abgleich (daran sieht man, was seitdem neu ist). */
    val zuletzt: Stand = Stand(),
    /** Nur auf dem Tablet, das das Teilen begonnen hat, oder schon vom anderen Tablet geholt. */
    val start: Start? = null,
    /** Ob dieses Tablet den Startstand hochlädt (es hat das Teilen begonnen). */
    val starter: Boolean = false,
    /** Zeitpunkt des letzten geglückten Abgleichs (0 = noch nie) und letzter Fehler. */
    val ok: Long = 0,
    val fehler: String = "",
    /** Wie viele andere Tablets schon dabei sind. */
    val andere: Int = 0,
)

// ---------- Kind ↔ Stand ----------

private val Auswahlen = listOf("costume", "cape", "backdrop", "effect", "hat", "glasses")

/** Der Fortschritt des Kindes als Zahlen (ohne Name, Alter, Foto). */
fun Child.stand(): Stand {
    val z = mutableMapOf<String, Long>()
    z["st"] = stars.toLong()
    z["mo"] = monsters.toLong()
    z["ms"] = mapSteps.toLong()
    for ((id, n) in chases) z["c.$id"] = n.toLong()
    for (id in stickers.toSet()) z["a.$id"] = 1L
    for ((id, n) in bossWins.groupingBy { it }.eachCount()) z["bw.$id"] = n.toLong()
    for ((id, n) in giantWins.groupingBy { it }.eachCount()) z["gw.$id"] = n.toLong()
    if (bossWeek.isNotEmpty()) z["b.$bossWeek"] = bossDamage.toLong()
    val w = mapOf(
        "costume" to costume, "cape" to cape.toString(), "backdrop" to backdrop.toString(),
        "effect" to effect.toString(), "hat" to hat, "glasses" to glasses,
    ).mapValues { Wahl(it.value, 0) }
    return Stand(z, sessions.toSet(), w)
}

/** Liste so auffüllen, dass jede Id mindestens so oft vorkommt wie in [m] gezählt (Reihenfolge bleibt, Neues hinten). */
private fun auffuellen(liste: List<Int>, m: Stand, prefix: String): List<Int> {
    val da = liste.groupingBy { it }.eachCount()
    val neu = m.z.filterKeys { it.startsWith(prefix) }
        .mapNotNull { (k, v) -> k.removePrefix(prefix).toIntOrNull()?.let { it to (v - (da[it] ?: 0)) } }
        .filter { it.second > 0 }.sortedBy { it.first }
        .flatMap { (id, n) -> List(n.toInt()) { id } }
    return liste + neu
}

/**
 * Den gemeinsamen Stand [m] auf das Kind legen. Zähler nehmen immer das Größere (nie weniger als vorher),
 * Album-Monster und Siege kommen dazu, Putzzeiten werden vereinigt, Auswahlen kommen aus [m].
 */
fun Child.mit(m: Stand): Child {
    fun n(k: String, lokal: Int) = maxOf(lokal.toLong(), m.z[k] ?: 0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val chases2 = chases.toMutableMap()
    for ((k, v) in m.z) if (k.startsWith("c.")) k.removePrefix("c.").toIntOrNull()?.let { id -> chases2[id] = n(k, chases[id] ?: 0) }
    val neueSticker = m.z.filter { (k, v) -> k.startsWith("a.") && v > 0 }.keys
        .mapNotNull { it.removePrefix("a.").toIntOrNull() }.filter { it !in stickers && Monsters.getOrNull(it) != null }.sorted()
    val woche = weekKey()
    val schaden = maxOf(bossDamageNow.toLong(), m.z["b.$woche"] ?: 0L).toInt()
    fun wahl(k: String, alt: String) = m.w[k]?.wert ?: alt
    fun wahlInt(k: String, alt: Int) = m.w[k]?.wert?.toIntOrNull() ?: alt
    return copy(
        stars = n("st", stars),
        monsters = n("mo", monsters),
        mapSteps = n("ms", mapSteps),
        chases = chases2,
        stickers = stickers + neueSticker,
        bossWins = auffuellen(bossWins, m, "bw."),
        giantWins = auffuellen(giantWins, m, "gw."),
        bossWeek = if (schaden > 0 || bossWeek == woche) woche else bossWeek,
        bossDamage = if (schaden > 0 || bossWeek == woche) schaden else bossDamage,
        sessions = (sessions.toSet() + m.s).sorted().takeLast(MaxSessions),
        costume = wahl("costume", costume),
        cape = wahlInt("cape", cape),
        backdrop = wahlInt("backdrop", backdrop),
        effect = wahlInt("effect", effect),
        hat = wahl("hat", hat),
        glasses = wahl("glasses", glasses),
    )
}

/** Gemeinsame Reihenfolgen (Sterne-Gewinne, Schatzkisten) vom Startstand, damit auf allen Tablets dasselbe freigeschaltet ist. */
fun Child.mitStart(start: Start): Child {
    var c = this
    if (start.seed != 0) c = c.copy(rewardSeed = start.seed, rewardBase = start.base)
    if (start.kisten.isNotEmpty()) c = c.copy(chestOrder = start.kisten)
    // Helden-Anzüge an dieselben Stellen wie auf dem Start-Tablet, aber nur, wenn dabei nichts wieder gesperrt wird,
    // was hier schon frei ist (sonst beim nächsten Abgleich nochmal versuchen, wenn genug Sterne da sind).
    if (start.base2 >= 0 && start.base2 != c.rewardBase2) {
        val vorher = c
        val nachher = c.copy(rewardBase2 = start.base2)
        val frei = Costume.entries.filter { vorher.stars >= vorher.costumeStars(it) }
        if (frei.all { nachher.stars >= nachher.costumeStars(it) }) c = nachher
    }
    // Gemusterte Umhänge genauso
    if (start.base3 >= 0 && start.base3 != c.rewardBase3) {
        val vorher = c
        val nachher = c.copy(rewardBase3 = start.base3)
        val frei = CapeColors.indices.filter { vorher.stars >= vorher.capeStars(it) }
        if (frei.all { nachher.stars >= nachher.capeStars(it) }) c = nachher
    }
    // Die zwölf neuen Kostüme genauso
    if (start.base4 >= 0 && start.base4 != c.rewardBase4) {
        val vorher = c
        val nachher = c.copy(rewardBase4 = start.base4)
        val frei = Costume.entries.filter { vorher.stars >= vorher.costumeStars(it) }
        if (frei.all { nachher.stars >= nachher.costumeStars(it) }) c = nachher
    }
    // Die fünf eigenen Figuren genauso, aber nur einen höheren Stand (2.1.2027: ein niedrigerer würde Kostüme auf einmal schenken)
    if (start.base5 > c.rewardBase5) {
        val vorher = c
        val nachher = c.copy(rewardBase5 = start.base5)
        val frei = Costume.entries.filter { vorher.stars >= vorher.costumeStars(it) }
        if (frei.all { nachher.stars >= nachher.costumeStars(it) }) c = nachher
    }
    // Zweite Runde Kisten-Schätze genauso: übernehmen, solange kein hier schon gefundener Schatz wieder verschwindet
    if (start.kisten2.isNotEmpty() && start.kistenBase2 >= 0 &&
        (start.kisten2 != c.chestOrder2 || start.kistenBase2 != c.chestBase2)
    ) {
        val vorher = c
        val nachher = c.copy(chestOrder2 = start.kisten2, chestBase2 = start.kistenBase2)
        if (ChestGear2.filter { vorher.hasGear(it) }.all { nachher.hasGear(it) }) c = nachher
    }
    // 30.12.2026: sieben neue Kostüme und dritte Runde Kisten-Schätze genauso (Kostüme wie oben nur einen höheren Stand)
    if (start.base6 > c.rewardBase6) {
        val vorher = c
        val nachher = c.copy(rewardBase6 = start.base6)
        val frei = Costume.entries.filter { vorher.stars >= vorher.costumeStars(it) }
        if (frei.all { nachher.stars >= nachher.costumeStars(it) }) c = nachher
    }
    if (start.kisten3.isNotEmpty() && start.kistenBase3 >= 0 &&
        (start.kisten3 != c.chestOrder3 || start.kistenBase3 != c.chestBase3)
    ) {
        val vorher = c
        val nachher = c.copy(chestOrder3 = start.kisten3, chestBase3 = start.kistenBase3)
        if (ChestGear3.filter { vorher.hasGear(it) }.all { nachher.hasGear(it) }) c = nachher
    }
    return c
}

/** Das Kind ohne Fortschritt (Name, Alter, Foto bleiben): Grundlage für "Stand vom anderen Tablet übernehmen". */
fun Child.ohneFortschritt(): Child = Child(id = id, name = name, age = age, photo = photo, avatar = avatar, eggTimer = eggTimer, giantTimer = giantTimer, rewardBase2 = rewardBase2, rewardBase3 = rewardBase3, rewardBase4 = rewardBase4, rewardBase5 = rewardBase5, chestOrder2 = chestOrder2, chestBase2 = chestBase2, rewardBase6 = rewardBase6, chestOrder3 = chestOrder3, chestBase3 = chestBase3, kostuemFix = kostuemFix, electric = electric)

// ---------- JSON ----------

private fun Stand.json(): JSONObject = JSONObject()
    .put("z", JSONObject().apply { z.forEach { (k, v) -> put(k, v) } })
    .put("s", JSONArray(s.sorted()))
    .put("w", JSONObject().apply { w.forEach { (k, v) -> put(k, JSONArray().put(v.wert).put(v.zeit)) } })

private fun JSONObject?.stand(): Stand {
    if (this == null) return Stand()
    val zo = optJSONObject("z")
    val z = zo?.keys()?.asSequence()?.associateWith { zo.optLong(it) } ?: emptyMap()
    val sa = optJSONArray("s")
    val s = if (sa == null) emptySet() else (0 until sa.length()).map { sa.getLong(it) }.toSet()
    val wo = optJSONObject("w")
    val w = wo?.keys()?.asSequence()?.mapNotNull { k -> wo.optJSONArray(k)?.let { a -> k to Wahl(a.optString(0), a.optLong(1)) } }?.toMap() ?: emptyMap()
    return Stand(z, s, w)
}

private fun Start.json(): JSONObject = JSONObject().put("stand", stand.json()).put("seed", seed).put("base", base).put("kisten", JSONArray(kisten))
    .put("base2", base2).put("base3", base3).put("base4", base4).put("kisten2", JSONArray(kisten2)).put("kistenBase2", kistenBase2).put("base5", base5)
    .put("base6", base6).put("kisten3", JSONArray(kisten3)).put("kistenBase3", kistenBase3)

private fun JSONObject?.start(): Start? {
    if (this == null || !has("stand")) return null
    val k = optJSONArray("kisten")
    val k2 = optJSONArray("kisten2")
    val k3 = optJSONArray("kisten3")
    return Start(
        optJSONObject("stand").stand(), optInt("seed"), optInt("base"), if (k == null) emptyList() else (0 until k.length()).map { k.getString(it) },
        optInt("base2", -1), optInt("base3", -1), optInt("base4", -1),
        if (k2 == null) emptyList() else (0 until k2.length()).map { k2.getString(it) }, optInt("kistenBase2", -1), optInt("base5", -1),
        optInt("base6", -1), if (k3 == null) emptyList() else (0 until k3.length()).map { k3.getString(it) }, optInt("kistenBase3", -1),
    )
}

private fun Geteilt.json(): JSONObject = JSONObject()
    .put("code", code).put("beitrag", beitrag.json()).put("zuletzt", zuletzt.json())
    .put("start", start?.json() ?: JSONObject.NULL).put("starter", starter)
    .put("ok", ok).put("fehler", fehler).put("andere", andere)

private fun JSONObject.geteilt(): Geteilt = Geteilt(
    code = getString("code"),
    beitrag = optJSONObject("beitrag").stand(),
    zuletzt = optJSONObject("zuletzt").stand(),
    start = optJSONObject("start").start(),
    starter = optBoolean("starter"),
    ok = optLong("ok"),
    fehler = optString("fehler"),
    andere = optInt("andere"),
)

// ---------- Teilen ----------

class Teilen(context: Context, private val store: ProfileStore) {
    private val dir = context.filesDir
    private val file = File(dir, "teilen.json")
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val prefs = context.getSharedPreferences("teilen", Context.MODE_PRIVATE)

    /** Eigene, zufällige Kennung dieses Tablets (bleibt für immer gleich). */
    val geraet: String = prefs.getString("geraet", null) ?: neuerCode(laenge = 20).also { prefs.edit().putString("geraet", it).apply() }

    /** Geteilte Kinder (Kind-Id → Wissen), für die Anzeige im Elternbereich. */
    var kinder by mutableStateOf(laden())
        private set

    /** Läuft gerade ein Abgleich? */
    var laeuft by mutableStateOf(false)
        private set

    private var wendeAn = false
    private val spaeter = Runnable { abgleichen() }

    init {
        // Nach jeder Änderung (z. B. fertig geputzt) kurz danach abgleichen, aber nicht nach eigenen Abgleich-Änderungen.
        store.onSaved = {
            if (!wendeAn && kinder.isNotEmpty()) {
                main.removeCallbacks(spaeter)
                main.postDelayed(spaeter, 3000)
            }
        }
    }

    fun von(childId: String): Geteilt? = kinder[childId]

    /** Teilen beginnen: neuer Code, der jetzige Stand wird zum gemeinsamen Startstand. */
    fun beginnen(childId: String) {
        val c = store.get(childId) ?: return
        val st = c.stand()
        val g = Geteilt(code = neuerCode(), zuletzt = st, start = Start(st, c.rewardSeed, c.rewardBase, c.chestOrder, c.rewardBase2, c.rewardBase3, c.rewardBase4, c.chestOrder2, c.chestBase2, c.rewardBase5, c.rewardBase6, c.chestOrder3, c.chestBase3), starter = true)
        speichern(kinder + (childId to g))
        abgleichen()
    }

    /**
     * Mit dem Code eines anderen Tablets koppeln. [zusammenzaehlen]: Der bisherige Fortschritt hier kommt zum gemeinsamen
     * dazu; sonst wird der gemeinsame Stand übernommen. In beiden Fällen wird vorher kinder.json gesichert.
     * [fertig] bekommt null bei Erfolg, sonst einen Fehlertext.
     */
    fun koppeln(childId: String, code: String, zusammenzaehlen: Boolean, fertig: (String?) -> Unit) {
        if (laeuft) { fertig("Bitte kurz warten, es wird gerade abgeglichen."); return }
        laeuft = true
        io.execute {
            val fehler = try {
                val docs = holen(code)
                val start = docs.firstNotNullOfOrNull { it.second.optJSONObject("start").start() }
                if (start == null) "Diesen Code gibt es nicht. Ist auf dem anderen Tablet das Teilen eingeschaltet und war es online?"
                else {
                    aufMain {
                        sichern()
                        val c = store.get(childId)
                        // War dieses Tablet schon einmal mit diesem Code gekoppelt? Dann seinen alten Beitrag weiterführen.
                        val frueher = docs.firstOrNull { it.first == geraet }?.second?.optJSONObject("beitrag").stand()
                        if (c != null) {
                            if (zusammenzaehlen) {
                                // Alles Bisherige gilt beim ersten Abgleich als neu und kommt dazu (außer es war schon
                                // früher einmal gekoppelt, dann steckt es schon im alten Beitrag und würde doppelt zählen).
                                val vorher = if (frueher.leer()) Stand() else c.stand()
                                speichern(kinder + (childId to Geteilt(code = code, beitrag = frueher, start = start, zuletzt = vorher)))
                            } else {
                                // Gleich den gemeinsamen Stand übernehmen (der alte steht in der Sicherung).
                                val m = gemeinsam(start.stand, docs.map { it.second.optJSONObject("beitrag").stand() })
                                val neu = c.ohneFortschritt().mit(m).mitStart(start)
                                speichern(kinder + (childId to Geteilt(code = code, beitrag = frueher, start = start, zuletzt = neu.stand())))
                                anwenden(neu)
                            }
                        }
                    }
                    null
                }
            } catch (e: Exception) {
                "Keine Verbindung. Ist das Tablet im Internet?"
            }
            main.post {
                laeuft = false
                nochmal = false
                fertig(fehler)
                if (fehler == null) abgleichen()
            }
        }
    }

    /** Teilen für dieses Kind beenden. Der Fortschritt bleibt hier, wie er ist. */
    fun beenden(childId: String) = speichern(kinder - childId)

    /** Alle geteilten Kinder abgleichen (im Hintergrund; Fehler landen still in [Geteilt.fehler]). */
    fun abgleichen() {
        if (kinder.isEmpty()) return
        if (laeuft) { nochmal = true; return }
        laeuft = true
        io.execute {
            try {
                for (id in kinder.keys.toList()) einKind(id)
            } finally {
                main.post {
                    laeuft = false
                    // Kam während des Abgleichs noch etwas dazu (z. B. gerade fertig geputzt)? Dann gleich nochmal.
                    if (nochmal) { nochmal = false; abgleichen() }
                }
            }
        }
    }
    private var nochmal = false

    /** Ein Kind abgleichen (läuft im Hintergrund-Thread, Änderungen am Kind auf dem Hauptthread). */
    private fun einKind(id: String) {
        // 1. Was ist hier neu? An den eigenen Beitrag hängen und merken (vor dem Hochladen).
        var g: Geteilt? = null
        aufMain {
            val c = store.get(id)
            val alt0 = kinder[id]
            if (c == null || alt0 == null) { if (alt0 != null) speichern(kinder - id); return@aufMain }
            val st = c.stand()
            // Startstand von früher ohne Helden-Stand? Das Start-Tablet trägt seinen eigenen nach (ändert hier nichts).
            val alt1 = if (alt0.starter && alt0.start != null && alt0.start.base2 < 0 && c.rewardBase2 >= 0)
                alt0.copy(start = alt0.start.copy(base2 = c.rewardBase2)) else alt0
            // Ebenso den Stand für die gemusterten Umhänge
            val alt2 = if (alt1.starter && alt1.start != null && alt1.start.base3 < 0 && c.rewardBase3 >= 0)
                alt1.copy(start = alt1.start.copy(base3 = c.rewardBase3)) else alt1
            // und für die zwölf neuen Kostüme
            val alt3 = if (alt2.starter && alt2.start != null && alt2.start.base4 < 0 && c.rewardBase4 >= 0)
                alt2.copy(start = alt2.start.copy(base4 = c.rewardBase4)) else alt2
            // Ebenso die zweite Runde Kisten-Schätze (Reihenfolge und Startkiste)
            val alt4 = if (alt3.starter && alt3.start != null && alt3.start.kistenBase2 < 0 && c.chestBase2 >= 0 && c.chestOrder2.isNotEmpty())
                alt3.copy(start = alt3.start.copy(kisten2 = c.chestOrder2, kistenBase2 = c.chestBase2)) else alt3
            // und für die fünf eigenen Figuren (26.12.2026)
            val alt5 = if (alt4.starter && alt4.start != null && alt4.start.base5 < c.rewardBase5)
                alt4.copy(start = alt4.start.copy(base5 = c.rewardBase5)) else alt4
            // und für die sieben Kostüme und die dritte Runde Kisten-Schätze (30.12.2026)
            val alt6 = if (alt5.starter && alt5.start != null && alt5.start.base6 < c.rewardBase6)
                alt5.copy(start = alt5.start.copy(base6 = c.rewardBase6)) else alt5
            val alt = if (alt6.starter && alt6.start != null && alt6.start.kistenBase3 < 0 && c.chestBase3 >= 0 && c.chestOrder3.isNotEmpty())
                alt6.copy(start = alt6.start.copy(kisten3 = c.chestOrder3, kistenBase3 = c.chestBase3)) else alt6
            g = alt.copy(beitrag = alt.beitrag.dazu(aenderung(st, alt.zuletzt, System.currentTimeMillis())), zuletzt = st)
            speichern(kinder + (id to g!!))
        }
        val mein = g ?: return
        try {
            // 2. Eigenen Beitrag hochladen, dann alle holen
            schreiben(mein.code, JSONObject()
                .put("v", 1).put("zeit", System.currentTimeMillis())
                .put("beitrag", mein.beitrag.json())
                .apply { if (mein.starter && mein.start != null) put("start", mein.start.json()) })
            val docs = holen(mein.code)
            val andere = docs.filter { it.first != geraet }
            // Die anderen Tablets nehmen immer den aktuellen Startstand vom Start-Tablet (er kann z. B. den Helden-Stand nachtragen).
            val start = if (mein.starter) mein.start
                else docs.firstNotNullOfOrNull { it.second.optJSONObject("start").start() } ?: mein.start
            // 3. Gemeinsamen Stand bilden und aufs Kind legen
            aufMain {
                val c = store.get(id) ?: return@aufMain
                val jetzt = kinder[id] ?: return@aufMain
                // Was ist in der Zwischenzeit (während des Hochladens) noch dazugekommen? Kommt beim nächsten Mal mit hoch.
                val st = c.stand()
                val beitrag = jetzt.beitrag.dazu(aenderung(st, jetzt.zuletzt, System.currentTimeMillis()))
                if (start == null) {
                    speichern(kinder + (id to jetzt.copy(beitrag = beitrag, zuletzt = st, fehler = "Startstand fehlt noch")))
                    return@aufMain
                }
                val m = gemeinsam(start.stand, listOf(beitrag) + andere.map { it.second.optJSONObject("beitrag").stand() })
                val neu = c.mit(m).mitStart(start)
                // Erst das Wissen speichern, dann das Kind: Bricht es dazwischen ab, wird nichts doppelt gezählt.
                speichern(kinder + (id to jetzt.copy(
                    beitrag = beitrag, zuletzt = neu.stand(), start = start,
                    ok = System.currentTimeMillis(), fehler = "", andere = andere.size,
                )))
                if (neu != c) anwenden(neu)
            }
        } catch (e: Exception) {
            aufMain { kinder[id]?.let { speichern(kinder + (id to it.copy(fehler = "Kein Internet"))) } }
        }
    }

    private fun anwenden(c: Child) {
        wendeAn = true
        try { store.upsert(c) } finally { wendeAn = false }
    }

    /** Vor dem ersten Koppeln: kinder.json mit Zeitstempel daneben kopieren (wird nie gelöscht). */
    private fun sichern() {
        val f = File(dir, "kinder.json")
        if (f.exists()) runCatching { f.copyTo(File(dir, "kinder.vor-teilen-${System.currentTimeMillis()}.json"), overwrite = false) }
    }

    /** Block auf dem Hauptthread ausführen und warten (alle Änderungen an Kindern passieren dort). */
    private fun aufMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) { block(); return }
        val fertig = CountDownLatch(1)
        var fehler: Throwable? = null
        main.post { try { block() } catch (e: Throwable) { fehler = e } finally { fertig.countDown() } }
        fertig.await()
        fehler?.let { throw it }
    }

    // ---------- Netz ----------

    private fun schreiben(code: String, daten: JSONObject) {
        val body = JSONObject().put("fields", JSONObject().put("daten", JSONObject().put("stringValue", daten.toString())))
        val con = URL("$Basis/$code/geraete/$geraet").openConnection() as HttpURLConnection
        try {
            con.requestMethod = "POST"
            con.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            con.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            con.connectTimeout = 15000
            con.readTimeout = 20000
            con.doOutput = true
            con.outputStream.use { it.write(body.toString().toByteArray()) }
            val code2 = con.responseCode
            if (code2 !in 200..299) throw java.io.IOException("HTTP $code2")
            con.inputStream.use { it.readBytes() }
        } finally {
            con.disconnect()
        }
    }

    /** Alle Geräte-Dokumente unter diesem Code: (Geräte-Id, Daten). */
    private fun holen(code: String): List<Pair<String, JSONObject>> {
        val con = URL("$Basis/$code/geraete?pageSize=50").openConnection() as HttpURLConnection
        try {
            con.connectTimeout = 15000
            con.readTimeout = 20000
            val rc = con.responseCode
            if (rc !in 200..299) throw java.io.IOException("HTTP $rc")
            val text = con.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            val arr = JSONObject(text).optJSONArray("documents") ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                val d = arr.getJSONObject(i)
                val id = d.optString("name").substringAfterLast('/')
                val daten = d.optJSONObject("fields")?.optJSONObject("daten")?.optString("stringValue")
                runCatching { id to JSONObject(daten ?: "") }.getOrNull()
            }
        } finally {
            con.disconnect()
        }
    }

    // ---------- Datei ----------

    private fun laden(): Map<String, Geteilt> = try {
        if (!file.exists()) emptyMap() else {
            val o = JSONObject(file.readText()).getJSONObject("kinder")
            o.keys().asSequence().associateWith { o.getJSONObject(it).geteilt() }
        }
    } catch (e: Exception) {
        // Kaputt? Beiseitelegen statt überschreiben; der Fortschritt selbst steht ja in kinder.json.
        runCatching { file.copyTo(File(dir, "teilen.kaputt-${System.currentTimeMillis()}.json"), overwrite = false) }
        emptyMap()
    }

    private fun speichern(neu: Map<String, Geteilt>) {
        kinder = neu
        val o = JSONObject().put("v", 1).put("kinder", JSONObject().apply { neu.forEach { (k, v) -> put(k, v.json()) } })
        val tmp = File(dir, "teilen.json.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(o.toString().toByteArray())
            out.fd.sync()
        }
        if (!tmp.renameTo(file)) {
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }
}
