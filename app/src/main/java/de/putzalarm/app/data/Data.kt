package de.putzalarm.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import de.putzalarm.app.ui.art.GermKind
import de.putzalarm.app.ui.art.Pattern
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.IsoFields
import java.util.UUID

/** Die vier ursprünglichen Formen in ihrer alten Reihenfolge. */
private val OldKinds = listOf(GermKind.BLOB, GermKind.SPIKE, GermKind.BEAN, GermKind.CYCLOPS)

/** Ein Monster aus dem Sammelalbum. */
/** [rare]: seltenes Monster mit Krone, gibt es nur nach sehr gründlichem Putzen. [egg]: schlüpft nur aus dem Überraschungsei. */
data class Monster(
    val id: Int, val name: String, val color: Color, val kind: GermKind, val rare: Boolean = false, val pattern: Pattern = Pattern.PLAIN,
    val egg: Boolean = false,
)

private val Palette = listOf(
    Color(0xFFFF5D8F), Color(0xFF7BDC5A), Color(0xFFFFB627), Color(0xFF5AC8FA),
    Color(0xFFB57BFF), Color(0xFFFF7A5C), Color(0xFF3EE0B0), Color(0xFFFFD23F),
)

/** Farben der Bakterien, die beim Putzen herausfliegen. */
val GermColors = Palette.take(5)

/**
 * Alle Album-Monster. Die Id ist ihr Platz im Album und steht in den gespeicherten Stickern der Kinder:
 * Neue Monster immer nur hinten anhängen, nie umsortieren oder löschen.
 */
val Monsters: List<Monster> = listOf(
    "Zucki", "Säurix", "Klebolf", "Plaquo", "Schmatzi", "Krümel", "Bröselbert", "Kariesto",
    "Schleimi", "Lutschi", "Bonbonix", "Knatschi", "Mampfred", "Kaugummo", "Limonaldo", "Schokolinchen",
    "Gummibärt", "Pommesine", "Klebrina", "Zwickzwack", "Schnuddel", "Fiesling", "Brausebold", "Keksi",
).mapIndexed { i, name ->
    // Die ersten vier Formen, so wie sie vor den neuen Formen verteilt waren
    Monster(i, name, Palette[(i * 3) % Palette.size], OldKinds[i % 4])
} + listOf(
    "König Karius", "Glitzerine", "Baron Bonbon", "Lady Lakritz",
    "Prinz Pudding", "Kaiserin Kandis", "Herzog Honig", "Fürst Fruchtgummi",
).mapIndexed { i, name ->
    Monster(24 + i, name, Palette[(i * 5 + 2) % Palette.size], OldKinds[(i + 1) % 4], rare = true)
} + listOf(
    // Neu im November 2026: Würfel, Sterne, Tropfen, Quallen, dazu gestreift und getupft
    Triple("Würfelwilli", GermKind.CUBE, Pattern.PLAIN),
    Triple("Sternchen-Sepp", GermKind.STAR, Pattern.PLAIN),
    Triple("Tropfi", GermKind.DROP, Pattern.PLAIN),
    Triple("Qualli", GermKind.JELLY, Pattern.PLAIN),
    Triple("Streifi", GermKind.BLOB, Pattern.STRIPES),
    Triple("Tupfine", GermKind.BEAN, Pattern.DOTS),
    Triple("Zebrazahn", GermKind.CUBE, Pattern.STRIPES),
    Triple("Punktepaule", GermKind.STAR, Pattern.DOTS),
    Triple("Klötzchen", GermKind.CUBE, Pattern.DOTS),
    Triple("Zackenzora", GermKind.SPIKE, Pattern.STRIPES),
    Triple("Glibberglotz", GermKind.JELLY, Pattern.STRIPES),
    Triple("Wabbelwilma", GermKind.DROP, Pattern.DOTS),
    Triple("Kringel", GermKind.CYCLOPS, Pattern.STRIPES),
    Triple("Tüpfelbert", GermKind.BLOB, Pattern.DOTS),
    Triple("Streusel", GermKind.STAR, Pattern.STRIPES),
    Triple("Wackelpudding", GermKind.JELLY, Pattern.PLAIN),
    Triple("Brummkreisel", GermKind.CYCLOPS, Pattern.DOTS),
    Triple("Nudelnick", GermKind.BEAN, Pattern.STRIPES),
    Triple("Popcorna", GermKind.SPIKE, Pattern.DOTS),
    Triple("Lollipopp", GermKind.DROP, Pattern.STRIPES),
    Triple("Karamello", GermKind.CUBE, Pattern.PLAIN),
    Triple("Zimtzicke", GermKind.STAR, Pattern.PLAIN),
    Triple("Marmeladus", GermKind.JELLY, Pattern.DOTS),
    Triple("Brezelbär", GermKind.DROP, Pattern.PLAIN),
    Triple("Waffelwolf", GermKind.CUBE, Pattern.STRIPES),
    Triple("Sirupsepp", GermKind.BEAN, Pattern.PLAIN),
    Triple("Honigtropf", GermKind.DROP, Pattern.DOTS),
    Triple("Plätzchen-Paul", GermKind.STAR, Pattern.DOTS),
).mapIndexed { i, (name, kind, pattern) ->
    Monster(32 + i, name, Palette[(i * 3 + 1) % Palette.size], kind, pattern = pattern)
} + listOf(
    Triple("Graf Glitzerstreif", GermKind.JELLY, Pattern.STRIPES),
    Triple("Prinzessin Punkteglanz", GermKind.STAR, Pattern.DOTS),
    Triple("Sultan Sahnetupf", GermKind.DROP, Pattern.DOTS),
    Triple("Zar Zuckerwürfel", GermKind.CUBE, Pattern.STRIPES),
).mapIndexed { i, (name, kind, pattern) ->
    Monster(60 + i, name, Palette[(i * 3 + 4) % Palette.size], kind, rare = true, pattern = pattern)
} + listOf(
    // Neu im November 2026: Schlüpflinge, die es nur im Überraschungsei gibt (Form und Farbe wie in tools/render_extras.js)
    Triple("Schlupfi", GermKind.BLOB, 0),
    Triple("Sternküken", GermKind.STAR, 7),
    Triple("Tröpfchen", GermKind.DROP, 3),
    Triple("Bohnibaby", GermKind.BEAN, 4),
    Triple("Würfelküken", GermKind.CUBE, 6),
    Triple("Wackelbaby", GermKind.JELLY, 1),
    Triple("Pieksküken", GermKind.SPIKE, 2),
    Triple("Guckiküken", GermKind.CYCLOPS, 5),
).mapIndexed { i, (name, kind, c) ->
    Monster(64 + i, name, Palette[c], kind, pattern = Pattern.EGG, egg = true)
} + listOf(
    // 30.12.2026: drei neue Formen (Herz, Wolke, Schneeflocke), Farbe = Palettenplatz wie in der Vorschau
    Monster(72, "Herzi", Palette[0], GermKind.HEART),
    Monster(73, "Wolki", Palette[3], GermKind.CLOUD),
    Monster(74, "Flocki", Palette[6], GermKind.FLAKE),
    Monster(75, "Schmusi", Palette[4], GermKind.HEART, pattern = Pattern.STRIPES),
    Monster(76, "Pustewind", Palette[1], GermKind.CLOUD, pattern = Pattern.STRIPES),
    Monster(77, "Frostfratz", Palette[3], GermKind.FLAKE, pattern = Pattern.STRIPES),
    Monster(78, "Knuddelkrümel", Palette[5], GermKind.HEART, pattern = Pattern.DOTS),
    Monster(79, "Nieselnase", Palette[4], GermKind.CLOUD, pattern = Pattern.DOTS),
    Monster(80, "Glitzerflöckchen", Palette[7], GermKind.FLAKE, pattern = Pattern.DOTS),
    Monster(81, "Herzklopf", Palette[2], GermKind.HEART),
    Monster(82, "Plusterplumps", Palette[7], GermKind.CLOUD),
    Monster(83, "Bibberbert", Palette[1], GermKind.FLAKE),
    Monster(84, "Königin Herzleckerli", Palette[0], GermKind.HEART, rare = true, pattern = Pattern.DOTS),
    Monster(85, "Wolkenkaiser Wattebausch", Palette[6], GermKind.CLOUD, rare = true, pattern = Pattern.STRIPES),
    Monster(86, "Eisprinz Frostzahn", Palette[3], GermKind.FLAKE, rare = true),
    Monster(87, "Fürstin Frostglitzer", Palette[4], GermKind.FLAKE, rare = true, pattern = Pattern.DOTS),
)

/** Album-Monster werden größer, je öfter man sie wieder verjagt: ab so vielen Malen gibt es Stufe 2, 3, 4 und 5. */
val LevelSteps = listOf(3, 8, 15, 25)
const val MaxLevel = 5

/** Stufe eines Monsters (1 bis 5) nach [chased]-mal Verjagen. */
fun monsterLevel(chased: Int): Int = 1 + LevelSteps.count { chased >= it }

/** Riesen-Bosse: tauchen ab und zu mitten beim Putzen auf (an jedem Tag) und werden mit kräftigem Schrubben besiegt. */
data class Giant(val id: Int, val name: String)

/** Reihenfolge = Bildnummer (giant_<id>_f0) und gespeicherte Siege; nur hinten anhängen. */
val Giants = listOf(
    Giant(0, "Bonbon-Bulle"), Giant(1, "Schoko-Flatterich"), Giant(2, "Zacken-Zyklop"), Giant(3, "Kaugummi-Kaiser"),
    Giant(4, "Krakenkrümel"), Giant(5, "Lakritz-Drache"), Giant(6, "Karamell-König"), Giant(7, "Limo-Teufelchen"),
    // Neu im Dezember 2026
    Giant(8, "Zuckerwatte-Zottel"), Giant(9, "Streusel-Stinker"), Giant(10, "Cola-Kribbler"), Giant(11, "Pudding-Prinz"),
    Giant(12, "Keks-Krawallo"), Giant(13, "Brause-Brüller"), Giant(14, "Zuckerstangen-Zyklop"), Giant(15, "Sahne-Schreck"),
    // 30.12.2026: Winter-Bosse
    Giant(16, "Yeti-Zottel"), Giant(17, "Eiszapfen-Igel"), Giant(18, "Schneeball-Schorsch"), Giant(19, "Mützen-Muffel"),
    Giant(20, "Herzbrecher"), Giant(21, "Frost-Flocke"), Giant(22, "Donner-Wolke"), Giant(23, "Kakao-Klops"),
)

/** Bonus-Sterne für einen besiegten Riesen-Boss. */
const val GiantStars = 3

/** Felder auf der Schatzkarte; auf dem letzten steht die Schatzkiste. Jedes Putzen ist ein Feld weiter. */
const val MapLen = 10

/** Bonus-Sterne aus einer Schatzkiste, wenn es keine Kisten-Ausrüstung mehr gibt. */
const val ChestStars = 10

/** Was eine Putzrunde gebracht hat (für den Ergebnis-Bildschirm). */
data class SessionOutcome(
    /** Neuer Album-Sticker (normal oder selten). */
    val sticker: Int? = null,
    /** Schlüpfling aus dem Überraschungsei; [eggStars] > 0, wenn es schon alle gab und das Ei Sterne enthielt. */
    val egg: Int? = null,
    val eggStars: Int = 0,
    /** Album-Monster, die eine Stufe aufgestiegen sind: Id und neue Stufe. */
    val levelUps: List<Pair<Int, Int>> = emptyList(),
    /** Schritte auf der Schatzkarte vor dieser Runde. */
    val mapBefore: Int = 0,
    /** Nummer der Schatzkiste, die diesmal aufging (0 = erste), sonst null; [chestStars] > 0 bei Sternen statt Ausrüstung. */
    val chest: Int? = null,
    val chestStars: Int = 0,
    /** Alle Sterne dieser Runde: Zonen-Sterne plus Boni. */
    val starsTotal: Int = 0,
)

/**
 * Boss-Monster der Woche: dieselben Monster wie die Riesen-Bosse ([Giants], gleiche Bilder).
 * Besiegt wird einer mit den Sternen der Woche; danach kommt gleich der nächste dran.
 * Gespeicherte Siege (bossWins) sind Ids aus [Giants].
 */
typealias Boss = Giant

val Bosses: List<Boss> get() = Giants

/** Lebenspunkte eines Bosses: zweimal am Tag gut putzen schafft ihn in etwa fünf Tagen, einmal am Tag reicht nicht. */
const val BossHp = 80

/** Höchstens so viele Putzzeiten je Kind merken (vorher 200, das hätte die Flamme nach gut drei Monaten gekürzt). 20000 reicht für Jahrzehnte. */
const val MaxSessions = 20000

/** Kennung der laufenden Woche, z. B. "2026-44". */
fun weekKey(day: LocalDate = LocalDate.now()): String =
    "${day.get(IsoFields.WEEK_BASED_YEAR)}-${day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"

/** Der [k]-te Boss dieser Woche (0 = der erste; nach jedem Sieg kommt der nächste). */
fun bossOfWeek(k: Int = 0, day: LocalDate = LocalDate.now()): Boss =
    Bosses[(day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) + k) % Bosses.size]

/** So viele Sterne (von 12) braucht eine Putzrunde, damit ein seltenes Monster ins Album kommt. */
const val RareStars = 11

/** Monster, die Kinder statt eines Fotos als Profilbild nehmen können. */
val AvatarMonsters = listOf(0, 3, 4, 1, 2, 5).map { Monsters[it] }

data class Child(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val age: Int = 5,
    val photo: String? = null,
    val avatar: Int = 0,
    val stickers: List<Int> = emptyList(),
    val monsters: Int = 0,
    val sessions: List<Long> = emptyList(),
    /** Alle je gesammelten Sterne (0 bis 3 pro Kieferzone und Putzrunde). */
    val stars: Int = 0,
    /** Gewähltes Kostüm und Umhang von Super Bürsti (siehe Rewards.kt). */
    val costume: String = "gold",
    val cape: Int = 0,
    /** Schaden am Boss in der Woche [bossWeek] (= Sterne dieser Woche) und alle besiegten Bosse (Ids, je Woche einer). */
    val bossWeek: String = "",
    val bossDamage: Int = 0,
    val bossWins: List<Int> = emptyList(),
    /** Gewählter Hintergrund und Ergebnis-Effekt (Nummern aus Backdrop und Effect). */
    val backdrop: Int = 0,
    val effect: Int = 0,
    /** Neu im November 2026 (alle mit Standardwert, alte Profile laden unverändert): */
    /** Wie oft jedes Album-Monster schon wieder verjagt wurde (Id → Anzahl); davon hängt seine Stufe ab. */
    val chases: Map<Int, Int> = emptyMap(),
    /** Putzrunden seit dem letzten Überraschungsei. */
    val eggTimer: Int = 0,
    /** Alle Schritte auf der Schatzkarte (ein Schritt je Putzrunde, seit es die Karte gibt). */
    val mapSteps: Int = 0,
    /** Putzrunden seit dem letzten Riesen-Boss und alle besiegten Riesen-Bosse (Ids). */
    val giantTimer: Int = 0,
    val giantWins: List<Int> = emptyList(),
    /** Getragener Hut und getragene Brille (Gear-Key, leer = keins). */
    val hat: String = "",
    val glasses: String = "",
    /** Eigene Reihenfolge der Schätze in den Schatzkisten (Gear-Keys), damit jedes Kind etwas anderes findet. */
    val chestOrder: List<String> = emptyList(),
    /**
     * Eigene Reihenfolge der Sterne-Gewinne (Anzüge, Umhänge, Moves ...): Zufallszahl zum Mischen (0 = noch keine)
     * und bis zu welcher Sternzahl alles wie früher bleibt (was das Kind damals schon hatte).
     */
    val rewardSeed: Int = 0,
    val rewardBase: Int = 0,
    /** Sterne beim Update mit den drei Helden-Anzügen (Dezember 2026, zweite Runde); -1 = noch nicht festgehalten. */
    val rewardBase2: Int = -1,
    /** Sterne beim Update mit den gemusterten Umhängen (21.12.2026); -1 = noch nicht festgehalten. */
    val rewardBase3: Int = -1,
    /** Sterne beim Update mit den zwölf neuen Kostümen (21.12.2026, Astronaut bis Weltraum-Pilot); -1 = noch nicht festgehalten. */
    val rewardBase4: Int = -1,
    /** Sterne beim Update mit den fünf eigenen Figuren (26.12.2026, White Bürsti bis Graf Zahnula); -1 = noch nicht festgehalten. */
    val rewardBase5: Int = -1,
    /** Farbe hinter dem Profilbild (Index in ProfileColors); -1 = einheitliche Standardfarbe (Dezember 2026). */
    val cardColor: Int = -1,
    /**
     * Zweite Runde Kisten-Schätze (21.12.2026, ChestGear2): eigene Reihenfolge und wie viele Kisten das Kind beim Update
     * schon offen hatte (-1 = noch nicht festgehalten). Die neuen Schätze liegen erst in den Kisten danach.
     */
    val chestOrder2: List<String> = emptyList(),
    val chestBase2: Int = -1,
    /** Sterne beim Update mit den sieben Kostümen vom 30.12.2026 (Schneemann bis Rennfahrer); -1 = noch nicht festgehalten. */
    val rewardBase6: Int = -1,
    /** Dritte Runde Kisten-Schätze (30.12.2026, ChestGear3): eigene Reihenfolge und Kisten beim Update (wie chestOrder2/chestBase2). */
    val chestOrder3: List<String> = emptyList(),
    val chestBase3: Int = -1,
    /**
     * Einmalige Korrektur vom 2.1.2027 (0 = noch nicht geprüft): Wer beim Update noch nicht den Stand vom anderen Tablet hatte,
     * bekam danach mehrere neue Kostüme auf einmal. Die rücken dann wieder über die jetzigen Sterne.
     */
    val kostuemFix: Int = 0,
    /**
     * Putzt mit einer elektrischen Zahnbürste (26.12.2026). Dann wird nicht geschrubbt: Es zählt als Putzen, solange
     * eine Hand am Mund ist. Standard false = Handzahnbürste, wie bisher.
     */
    val electric: Boolean = false,
) {
    /** Geöffnete Schatzkisten und das Feld auf der aktuellen Karte (0 bis MapLen - 1). */
    val chests: Int get() = mapSteps / MapLen
    val mapField: Int get() = mapSteps % MapLen

    fun level(monsterId: Int): Int = monsterLevel(chases[monsterId] ?: 0)

    /** Welcher Riesen-Boss als Nächstes kommt: der am seltensten besiegte (bei Gleichstand der erste). */
    val nextGiant: Giant get() = Giants.minBy { g -> giantWins.count { it == g.id } * 100 + g.id }

    /** Ob in der nächsten Putzrunde ein Riesen-Boss auftaucht: spätestens nach drei Runden ohne, sonst etwa jedes dritte Mal. */
    fun rollGiant(): Giant? = if (giantTimer >= 3 || kotlin.random.Random.nextFloat() < 0.3f) nextGiant else null

    /** Schaden am Boss dieser Woche; in einer neuen Woche fängt es bei 0 an. */
    val bossDamageNow: Int get() = if (bossWeek == weekKey()) bossDamage else 0
    /** Wie viele Bosse diese Woche schon besiegt sind; der nächste steht schon bereit. */
    val bossesBeatenNow: Int get() = bossDamageNow / BossHp
    val currentBoss: Boss get() = bossOfWeek(bossesBeatenNow)
    /** Lebensbalken des aktuellen Bosses: 1 = voll. */
    val bossLeft: Float get() = 1f - (bossDamageNow % BossHp).toFloat() / BossHp
    /** Wie oft dieses Boss-Monster besiegt wurde, als Boss der Woche und als Riesen-Boss beim Putzen zusammen. */
    fun bossWinsOf(id: Int): Int = bossWins.count { it == id } + giantWins.count { it == id }

    private val days: Set<LocalDate>
        get() = sessions.map { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }.toSet()

    /**
     * Flamme: an wie vielen Tagen insgesamt geputzt wurde (2.1.2027, Konnis Wunsch). Ein Tag ohne Putzen setzt nichts
     * zurück, z. B. wenn ein Kind bei jemandem ohne Tablet ist. Ein Tag zählt einmal, auch bei mehreren Runden oder
     * Runden auf zwei Tablets (Abgleich). Dafür dürfen alte Putzzeiten nie weggekürzt werden, siehe MaxSessions.
     */
    val flameDays: Int get() = days.size

    /** Für Mo bis So der laufenden Woche: wurde an dem Tag geputzt? */
    val week: List<Boolean>
        get() {
            val d = days
            val monday = LocalDate.now().with(DayOfWeek.MONDAY)
            return (0L until 7L).map { monday.plusDays(it) in d }
        }

    /** Für Mo bis So der laufenden Woche: morgens (vor 15 Uhr) und abends geputzt? (Sonne und Mond auf dem Start) */
    val weekSlots: List<DaySlots>
        get() {
            val monday = LocalDate.now().with(DayOfWeek.MONDAY)
            val times = sessions.map { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) }
            return (0L until 7L).map { i ->
                val day = monday.plusDays(i)
                val hours = times.filter { it.toLocalDate() == day }.map { it.hour }
                DaySlots(hours.any { it < 15 }, hours.any { it >= 15 })
            }
        }

    /** Putzdauer in Sekunden. Die Kleinsten starten mit 90 Sekunden. */
    val brushSeconds: Int get() = if (age <= 3) 90 else 120
}

/** Hält die Kinderprofile als JSON-Datei im App-Speicher. Nichts verlässt das Gerät. */
/** Wie leicht Schrubben erkannt wird. [on]: Bewegung, ab der es losgeht; [off]: darunter hört es auf. */
enum class Sensitivity(val label: String, val on: Float, val off: Float) {
    EASY("Locker", 0.12f, 0.05f), NORMAL("Normal", 0.2f, 0.09f), STRICT("Streng", 0.32f, 0.15f)
}

/** Ob an einem Tag morgens (vor 15 Uhr) und abends geputzt wurde. */
data class DaySlots(val morning: Boolean, val evening: Boolean)

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("einstellungen", Context.MODE_PRIVATE)

    /** Empfindlichkeit der Putzerkennung (Elternbereich). */
    var sensitivity by mutableStateOf(
        Sensitivity.entries.getOrElse(prefs.getInt("empfindlichkeit", Sensitivity.NORMAL.ordinal)) { Sensitivity.NORMAL },
    )
        private set

    /** Zeigt beim Putzen eine kleine Messanzeige, um die Erkennung zu prüfen. */
    var showMeter by mutableStateOf(prefs.getBoolean("messanzeige", false))
        private set

    /** Lustige Musik beim Putzen. */
    var music by mutableStateOf(prefs.getBoolean("musik", true))
        private set

    /** Mundspülen vor dem Putzen und Ausspucken danach (mit Extra-Stern). Aus = Ablauf wie früher. */
    var rinse by mutableStateOf(prefs.getBoolean("mundspuelen", true))
        private set

    /** Signature-Moves der Kostüme beim Putzen (Blitz-Leiste); aus = Putzen wie früher (Konni, 21.12.2026). */
    var superMoves by mutableStateOf(prefs.getBoolean("signature_moves", true))
        private set

    fun updateSuperMoves(on: Boolean) {
        superMoves = on
        prefs.edit().putBoolean("signature_moves", on).apply()
    }

    fun updateRinse(on: Boolean) {
        rinse = on
        prefs.edit().putBoolean("mundspuelen", on).apply()
    }

    fun updateMusic(on: Boolean) {
        music = on
        prefs.edit().putBoolean("musik", on).apply()
    }

    fun updateSensitivity(s: Sensitivity) {
        sensitivity = s
        prefs.edit().putInt("empfindlichkeit", s.ordinal).apply()
    }

    fun updateShowMeter(on: Boolean) {
        showMeter = on
        prefs.edit().putBoolean("messanzeige", on).apply()
    }

    private val file = File(context.filesDir, "kinder.json")
    private val backup = File(context.filesDir, "kinder.sicherung.json")
    val photoDir = File(context.filesDir, "fotos").apply { mkdirs() }

    /** Ob beim Laden neue Schatz-Reihenfolgen vergeben wurden (muss vor [children] stehen, wegen der Reihenfolge beim Anlegen). */
    private var chestOrdersAdded = false

    var children by mutableStateOf(withChestOrders(load()))
        private set

    /**
     * Tages-Sicherungen: der Stand vom Anfang jedes Tages, die letzten [KeepDays] Tage. Einmal im App-Speicher und
     * einmal in Android/data/de.putzalarm.app/files/sicherungen, das der PC per adb pull abholen kann.
     */
    private val dailyDirs = listOfNotNull(
        File(context.filesDir, "sicherungen"),
        runCatching { context.getExternalFilesDir("sicherungen") }.getOrNull(),
    )

    init {
        // Neu vergebene Schatz-Reihenfolgen gleich festhalten, damit sie beim nächsten Start dieselben sind
        if (chestOrdersAdded) save()
        dailyBackup()
    }

    /**
     * Legt die Sicherung für heute an, falls es noch keine gibt (also mit dem Stand vor der ersten Änderung des Tages),
     * und räumt nur alte Tages-Sicherungen in diesem Ordner weg. Andere Sicherungen werden nie angefasst.
     */
    private fun dailyBackup() {
        if (parse(file) == null) return
        val name = "kinder-${LocalDate.now()}.json"
        for (dir in dailyDirs) runCatching {
            dir.mkdirs()
            val target = File(dir, name)
            if (!target.exists()) {
                val tmp = File(dir, "$name.tmp")
                file.copyTo(tmp, overwrite = true)
                if (!tmp.renameTo(target)) { tmp.copyTo(target, overwrite = true); tmp.delete() }
            }
            dir.listFiles { f -> DailyName.matches(f.name) }.orEmpty()
                .sortedByDescending { it.name }.drop(KeepDays).forEach { it.delete() }
        }
        // Fotos der Kinder auch nach draußen, damit eine Sicherung vom PC vollständig ist (nur fehlende kopieren)
        dailyDirs.getOrNull(1)?.let { ext ->
            runCatching {
                val fotos = File(ext, "fotos").apply { mkdirs() }
                photoDir.listFiles().orEmpty().filter { it.isFile }.forEach { f ->
                    val t = File(fotos, f.name)
                    if (!t.exists() || t.length() != f.length()) f.copyTo(t, overwrite = true)
                }
            }
        }
    }

    fun get(id: String): Child? = children.firstOrNull { it.id == id }

    /** Wird nach jedem Speichern der Kinder aufgerufen (z. B. damit geteilte Kinder abgeglichen werden). */
    var onSaved: (() -> Unit)? = null

    fun upsert(child0: Child) {
        val others = children.filter { it.id != child0.id }
        val child = (if (child0.chestOrder.isEmpty()) chestOrderFor(child0, others) else child0)
            .let { if (it.rewardSeed == 0) rewardOrderFor(it, others) else it }
            .let { if (it.rewardBase2 < 0) it.copy(rewardBase2 = it.stars) else it }
            .let { if (it.rewardBase3 < 0) it.copy(rewardBase3 = it.stars) else it }
            .let { if (it.rewardBase4 < 0) it.copy(rewardBase4 = it.stars) else it }
            .let { if (it.rewardBase5 < 0) it.copy(rewardBase5 = it.stars) else it }
            .let { if (!hasValidOrder2(it)) chestOrder2For(it, others) else it }
            .let { if (it.chestBase2 < 0) it.copy(chestBase2 = it.chests) else it }
            .let { if (it.rewardBase6 < 0) it.copy(rewardBase6 = it.stars) else it }
            .let { if (!hasValidOrder3(it)) chestOrder3For(it, others) else it }
            .let { if (it.chestBase3 < 0) it.copy(chestBase3 = it.chests) else it }
            .let { if (it.kostuemFix < 1) it.copy(kostuemFix = 1) else it }
        val old = get(child.id)
        if (old?.photo != null && old.photo != child.photo) File(photoDir, old.photo).delete()
        children = if (old == null) children + child else children.map { if (it.id == child.id) child else it }
        save()
    }

    fun delete(id: String) {
        get(id)?.photo?.let { File(photoDir, it).delete() }
        children = children.filterNot { it.id == id }
        save()
    }

    /**
     * Trägt eine fertige Putzrunde ein: Sticker, Überraschungsei, Monster-Stufen, Schatzkarte, Riesen-Boss und Sterne.
     * [zoneStars]: Sterne aus den Kieferzonen, [chased]: wie oft welches Album-Monster verjagt wurde,
     * [giant]: Riesen-Boss dieser Runde (oder null) und ob er besiegt wurde. Boni wie Kisten-Ausrüstung schaltet die Karte frei.
     */
    fun recordSession(
        id: String, monstersChased: Int, zoneStars: Int,
        chased: Map<Int, Int> = emptyMap(), giant: Int? = null, giantBeaten: Boolean = false,
        /** Extra-Sterne, z. B. 1 fürs Mundausspülen vor dem Putzen. */
        bonusStars: Int = 0,
    ): SessionOutcome? {
        val c = get(id) ?: return null
        // Nach sehr gründlichem Putzen gibt es ein seltenes Monster, sonst ein normales (Schlüpflinge nur aus dem Ei)
        val (rare, normal) = Monsters.filterNot { it.id in c.stickers || it.egg }.partition { it.rare }
        val fresh = (if (zoneStars >= RareStars) rare.randomOrNull() ?: normal.randomOrNull() else normal.randomOrNull())?.id
        // Überraschungsei: etwa jede vierte Runde, spätestens nach fünf Runden ohne
        val eggNow = c.eggTimer >= 4 || kotlin.random.Random.nextFloat() < 0.2f
        val eggMonster = if (eggNow) Monsters.filter { it.egg && it.id !in c.stickers }.randomOrNull()?.id else null
        val eggStars = if (eggNow && eggMonster == null) 5 else 0
        // Monster-Stufen
        val chases = c.chases.toMutableMap()
        val ups = mutableListOf<Pair<Int, Int>>()
        for ((mid, n) in chased) {
            if (n <= 0) continue
            val before = monsterLevel(chases[mid] ?: 0)
            chases[mid] = (chases[mid] ?: 0) + n
            val after = monsterLevel(chases[mid]!!)
            if (after > before) ups += mid to after
        }
        // Schatzkarte: ein Feld weiter; auf dem letzten Feld geht die Kiste auf
        val steps = c.mapSteps + 1
        val chest = if (steps % MapLen == 0) steps / MapLen - 1 else null
        val chestStars = if (chest != null && c.chestTreasure(chest) == null) ChestStars else 0
        val giantStars = if (giant != null && giantBeaten) GiantStars else 0
        val total = zoneStars + giantStars + eggStars + chestStars + bonusStars
        upsert(
            c.copy(
                monsters = c.monsters + monstersChased,
                stars = c.stars + total,
                bossWeek = weekKey(),
                bossDamage = c.bossDamageNow + total,
                bossWins = c.bossWins + (c.bossDamageNow / BossHp until (c.bossDamageNow + total) / BossHp).map { bossOfWeek(it).id },
                sessions = (c.sessions + System.currentTimeMillis()).takeLast(MaxSessions),
                stickers = c.stickers + listOfNotNull(fresh, eggMonster),
                chases = chases,
                eggTimer = if (eggNow) 0 else c.eggTimer + 1,
                mapSteps = steps,
                giantTimer = if (giant != null) 0 else c.giantTimer + 1,
                giantWins = if (giant != null && giantBeaten) c.giantWins + giant else c.giantWins,
            ),
        )
        return SessionOutcome(fresh, eggMonster, eggStars, ups, c.mapSteps, chest, chestStars, total)
    }

    /**
     * Lädt die Profile. Ist die Datei kaputt, kommt die Sicherung von vor dem letzten Speichern dran;
     * die kaputte Datei wird nie überschrieben, sondern mit Zeitstempel beiseitegelegt.
     */
    /** Gibt jedem Kind ohne eigene Schatz-Reihenfolge eine, die sich von denen der anderen Kinder möglichst unterscheidet. */
    private fun withChestOrders(list: List<Child>): List<Child> {
        val done = mutableListOf<Child>()
        for (c in list) {
            if (hasValidOrder(c)) done += c
            else {
                chestOrdersAdded = true
                done += chestOrderFor(c, done + list.filter { hasValidOrder(it) })
            }
        }
        // Dann die Reihenfolge der Sterne-Gewinne
        val all = done.toMutableList()
        for (i in all.indices) if (all[i].rewardSeed == 0) {
            chestOrdersAdded = true
            all[i] = rewardOrderFor(all[i], all.filterIndexed { k, o -> k != i && o.rewardSeed != 0 })
        }
        // Stand fürs Einreihen der neuen Helden-Anzüge festhalten (wer schon viele Sterne hat, bekommt sie nicht geschenkt)
        for (i in all.indices) if (all[i].rewardBase2 < 0) {
            chestOrdersAdded = true
            all[i] = all[i].copy(rewardBase2 = all[i].stars)
        }
        // Ebenso für die gemusterten Umhänge (21.12.2026)
        for (i in all.indices) if (all[i].rewardBase3 < 0) {
            chestOrdersAdded = true
            all[i] = all[i].copy(rewardBase3 = all[i].stars)
        }
        // Ebenso für die zwölf neuen Kostüme (21.12.2026)
        for (i in all.indices) if (all[i].rewardBase4 < 0) {
            chestOrdersAdded = true
            all[i] = all[i].copy(rewardBase4 = all[i].stars)
        }
        // Ebenso für die fünf eigenen Figuren (26.12.2026)
        for (i in all.indices) if (all[i].rewardBase5 < 0) {
            chestOrdersAdded = true
            all[i] = all[i].copy(rewardBase5 = all[i].stars)
        }
        // Zweite Runde Kisten-Schätze (21.12.2026): eigene Reihenfolge, und erst ab der nächsten Kiste
        for (i in all.indices) if (!hasValidOrder2(all[i])) {
            chestOrdersAdded = true
            all[i] = chestOrder2For(all[i], all.filterIndexed { k, o -> k != i && hasValidOrder2(o) })
        }
        for (i in all.indices) if (all[i].chestBase2 < 0) {
            chestOrdersAdded = true
            all[i] = all[i].copy(chestBase2 = all[i].chests)
        }
        // 30.12.2026: sieben neue Kostüme und dritte Runde Kisten-Schätze, genauso
        for (i in all.indices) if (all[i].rewardBase6 < 0) {
            chestOrdersAdded = true
            all[i] = all[i].copy(rewardBase6 = all[i].stars)
        }
        for (i in all.indices) if (!hasValidOrder3(all[i])) {
            chestOrdersAdded = true
            all[i] = chestOrder3For(all[i], all.filterIndexed { k, o -> k != i && hasValidOrder3(o) })
        }
        for (i in all.indices) if (all[i].chestBase3 < 0) {
            chestOrdersAdded = true
            all[i] = all[i].copy(chestBase3 = all[i].chests)
        }
        // 2.1.2027: neue Kostüme, die auf einmal frei wurden, wieder zum Freispielen machen (einmalig je Kind)
        for (i in all.indices) if (all[i].kostuemFix < 1) {
            chestOrdersAdded = true
            all[i] = all[i].kostuemeKorrigiert().copy(kostuemFix = 1)
        }
        return all
    }

    /**
     * Mischt die Sterne-Gewinne für [c]: Was es bis jetzt hat, bleibt. Von vielen Zufallszahlen nehmen wir die, bei der
     * an den kommenden Stellen möglichst selten dasselbe liegt wie bei den [others] (z. B. ein anderer Anzug als nächster).
     */
    private fun rewardOrderFor(c: Child, others: List<Child>): Child {
        val base = c.stars
        val theirs = others.map { o -> o.rewards.associateBy { it.stars } }
        val seed = (1..200).map { kotlin.random.Random.nextInt(1, Int.MAX_VALUE) }.minBy { s ->
            rewardsFor(s, base, remember = false).filter { it.stars > base }.sumOf { r -> theirs.count { it[r.stars] == r } }
        }
        return c.copy(rewardSeed = seed, rewardBase = base)
    }

    private fun hasValidOrder(c: Child) = c.chestOrder.sorted() == ChestGear.map { it.key }.sorted()
    private fun hasValidOrder2(c: Child) = c.chestOrder2.sorted() == ChestGear2.map { it.key }.sorted()
    private fun hasValidOrder3(c: Child) = c.chestOrder3.sorted() == ChestGear3.map { it.key }.sorted()

    /** Wie [chestOrder2For], für die dritte Runde Kisten-Schätze (30.12.2026). */
    private fun chestOrder3For(c: Child, others: List<Child>): Child {
        val keys = ChestGear3.map { it.key }
        val taken = others.map { it.chestOrder3 }.filter { it.isNotEmpty() }
        val best = List(300) { keys.shuffled() }
            .minBy { o -> taken.sumOf { t -> o.indices.sumOf { i -> if (t.getOrNull(i) == o[i]) keys.size - i else 0 } } }
        return c.copy(chestOrder3 = best)
    }

    /**
     * Reihenfolge der zweiten Runde Kisten-Schätze für [c]: von vielen zufälligen die, bei der an den ersten Stellen
     * möglichst selten derselbe Schatz liegt wie bei den [others] (Geschwister sollen anderes finden).
     */
    private fun chestOrder2For(c: Child, others: List<Child>): Child {
        val keys = ChestGear2.map { it.key }
        val taken = others.map { it.chestOrder2 }.filter { it.isNotEmpty() }
        val best = List(300) { keys.shuffled() }
            .minBy { o -> taken.sumOf { t -> o.indices.sumOf { i -> if (t.getOrNull(i) == o[i]) keys.size - i else 0 } } }
        return c.copy(chestOrder2 = best)
    }

    /**
     * Wählt die Reihenfolge der Kisten-Schätze für [c]: Schon geöffnete Kisten behalten ihren Schatz,
     * und an jeder Stelle soll möglichst ein anderer Schatz liegen als bei den [others].
     */
    private fun chestOrderFor(c: Child, others: List<Child>): Child {
        val keys = ChestGear.map { it.key }
        val fixed = keys.take(c.chests.coerceAtMost(keys.size))
        fun perms(rest: List<String>): List<List<String>> = if (rest.isEmpty()) listOf(emptyList()) else rest.flatMap { k -> perms(rest - k).map { listOf(k) + it } }
        val options = perms(keys - fixed.toSet()).map { fixed + it }.shuffled()
        val taken = others.map { it.chestOrder }.filter { it.isNotEmpty() }
        val best = options.minBy { o -> taken.sumOf { t -> o.indices.sumOf { i -> if (t.getOrNull(i) == o[i]) keys.size - i else 0 } } }
        return c.copy(chestOrder = best)
    }

    private fun load(): List<Child> {
        if (!file.exists() && !backup.exists()) return emptyList()
        parse(file)?.let { return it }
        if (file.exists()) file.copyTo(File(file.parentFile, "kinder.kaputt-${System.currentTimeMillis()}.json"), overwrite = false)
        return parse(backup) ?: emptyList()
    }

    private fun parse(f: File): List<Child>? = try {
        if (!f.exists()) null else {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Child(
                    id = o.getString("id"),
                    name = o.optString("name"),
                    age = o.optInt("age", 5),
                    photo = o.optString("photo").takeIf { it.isNotEmpty() },
                    avatar = o.optInt("avatar"),
                    stickers = o.optJSONArray("stickers").ints(),
                    monsters = o.optInt("monsters"),
                    sessions = o.optJSONArray("sessions").longs(),
                    stars = o.optInt("stars"),
                    costume = o.optString("costume", "gold"),
                    cape = o.optInt("cape"),
                    bossWeek = o.optString("bossWeek"),
                    bossDamage = o.optInt("bossDamage"),
                    bossWins = o.optJSONArray("bossWins").ints(),
                    backdrop = o.optInt("backdrop"),
                    effect = o.optInt("effect"),
                    chases = o.optJSONObject("chases").intMap(),
                    eggTimer = o.optInt("eggTimer"),
                    mapSteps = o.optInt("mapSteps"),
                    giantTimer = o.optInt("giantTimer"),
                    giantWins = o.optJSONArray("giantWins").ints(),
                    hat = o.optString("hat"),
                    glasses = o.optString("glasses"),
                    chestOrder = o.optJSONArray("chestOrder").strings(),
                    rewardSeed = o.optInt("rewardSeed"),
                    rewardBase = o.optInt("rewardBase"),
                    rewardBase2 = o.optInt("rewardBase2", -1),
                    rewardBase3 = o.optInt("rewardBase3", -1),
                    rewardBase4 = o.optInt("rewardBase4", -1),
                    rewardBase5 = o.optInt("rewardBase5", -1),
                    cardColor = o.optInt("cardColor", -1),
                    chestOrder2 = o.optJSONArray("chestOrder2").strings(),
                    chestBase2 = o.optInt("chestBase2", -1),
                    rewardBase6 = o.optInt("rewardBase6", -1),
                    chestOrder3 = o.optJSONArray("chestOrder3").strings(),
                    chestBase3 = o.optInt("chestBase3", -1),
                    // Ohne rewardBase6 in der Datei lief das Update vom 30.12. auf diesem Tablet nie: dann gab es hier auch keinen
                    // Sprung, und nach und nach Verdientes darf die Korrektur nicht sperren (gleich als erledigt markieren).
                    kostuemFix = o.optInt("kostuemFix", if (o.has("rewardBase6")) 0 else 1),
                    electric = o.optBoolean("elektrisch", false),
                )
            }
        }
    } catch (e: Exception) {
        null
    }

    /**
     * Speichert sicher: erst die bisherige, lesbare Datei als Sicherung kopieren, dann in eine Zwischendatei
     * schreiben, auf die Platte zwingen und erst dann umbenennen. So geht nie mehr als die letzte Änderung verloren.
     * Neue Felder kommen immer mit Standardwert dazu, alte werden nie umbenannt (sonst wären Daten weg).
     */
    private fun save() {
        val arr = JSONArray()
        for (c in children) {
            arr.put(
                JSONObject()
                    .put("id", c.id).put("name", c.name).put("age", c.age)
                    .put("photo", c.photo ?: "").put("avatar", c.avatar)
                    .put("stickers", JSONArray(c.stickers)).put("monsters", c.monsters)
                    .put("sessions", JSONArray(c.sessions))
                    .put("stars", c.stars)
                    .put("costume", c.costume).put("cape", c.cape)
                    .put("bossWeek", c.bossWeek).put("bossDamage", c.bossDamage).put("bossWins", JSONArray(c.bossWins))
                    .put("backdrop", c.backdrop).put("effect", c.effect)
                    .put("chases", JSONObject().apply { c.chases.forEach { (k, v) -> put(k.toString(), v) } })
                    .put("eggTimer", c.eggTimer).put("mapSteps", c.mapSteps)
                    .put("giantTimer", c.giantTimer).put("giantWins", JSONArray(c.giantWins))
                    .put("hat", c.hat).put("glasses", c.glasses).put("chestOrder", JSONArray(c.chestOrder))
                    .put("rewardSeed", c.rewardSeed).put("rewardBase", c.rewardBase)
                    .put("rewardBase2", c.rewardBase2).put("rewardBase3", c.rewardBase3)
                    .put("rewardBase4", c.rewardBase4).put("rewardBase5", c.rewardBase5)
                    .put("cardColor", c.cardColor)
                    .put("chestOrder2", JSONArray(c.chestOrder2)).put("chestBase2", c.chestBase2)
                    .put("rewardBase6", c.rewardBase6).put("chestOrder3", JSONArray(c.chestOrder3)).put("chestBase3", c.chestBase3).put("kostuemFix", c.kostuemFix)
                    .put("elektrisch", c.electric),
            )
        }
        // Tages-Sicherung vor der ersten Änderung des Tages (auch wenn die App über Nacht offen war)
        dailyBackup()
        synchronized(this) {
            if (parse(file) != null) file.copyTo(backup, overwrite = true)
            val tmp = File(file.parentFile, file.name + ".tmp")
            FileOutputStream(tmp).use { out ->
                out.write(arr.toString().toByteArray())
                out.fd.sync()
            }
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }
        onSaved?.invoke()
    }
}

/** So viele Tages-Sicherungen bleiben liegen. */
private const val KeepDays = 14
private val DailyName = Regex("kinder-\\d{4}-\\d{2}-\\d{2}\\.json")

private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }

private fun JSONArray?.ints(): List<Int> = if (this == null) emptyList() else (0 until length()).map { getInt(it) }
private fun JSONObject?.intMap(): Map<Int, Int> =
    if (this == null) emptyMap() else keys().asSequence().mapNotNull { k -> k.toIntOrNull()?.let { it to optInt(k) } }.toMap()
private fun JSONArray?.longs(): List<Long> = if (this == null) emptyList() else (0 until length()).map { getLong(it) }
