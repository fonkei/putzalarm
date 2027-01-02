package de.putzalarm.app.data

import de.putzalarm.app.Marken
import androidx.compose.ui.graphics.Color
import de.putzalarm.app.ui.art.Costume
import de.putzalarm.app.ui.art.Gear
import de.putzalarm.app.ui.art.GearSlot
import de.putzalarm.app.ui.art.HeroPose
import de.putzalarm.app.ui.art.Outfit

/** Umhangfarben für Super Bürsti; die erste (Pink) hat er von Anfang an. */
val CapeColors = listOf(
    Color(0xFFFF3D7F), Color(0xFF2F6BFF), Color(0xFFFFC928), Color(0xFF4CD964), Color(0xFF9B5BFF), Color(0xFF2A2A3A),
    Color(0xFFFF3B30), Color(0xFFDDE3EC),
    // Neu im November 2026 (nur hinten anhängen, die Nummer ist gespeichert)
    Color(0xFFFF8A00), Color(0xFF00C2C7), Color(0xFFFFA8D2),
    // Neu am 21.12.2026: gemusterte Umhänge (Nummer 11 bis 22, siehe CapePatterns); die Farbe ist ihre Grundfarbe für die
    // alten Bilder ohne 3D
    Color(0xFFFF8A00), Color(0xFF2F4FD8), Color(0xFFFF3D7F), Color(0xFFE8322B), Color(0xFFFFB3D6), Color(0xFF6B7A40),
    Color(0xFF3B1F7A), Color(0xFF4CD9A0), Color(0xFF3EE0B0), Color(0xFFFF9A1F), Color(0xFFE8322B), Color(0xFF2F6BFF),
)
private val CapeWords = listOf("pinker", "blauer", "goldener", "grüner", "lila", "schwarzer", "roter", "silberner", "oranger", "türkiser", "rosa")

/** Muster der Umhänge ab Nummer 11 (Name wie in design/pro/capes.js und capemuster_<name>.webp); null = einfarbig. */
val CapePatterns: List<String?> = List(11) { null } + listOf(
    "regenbogen", "sterne", "streifen", "punkte", "herzen", "tarnmuster", "galaxie", "blumen", "karo", "tiger", "flammen", "blitze",
)
private val PatternSpoken = mapOf(
    "regenbogen" to "ein Regenbogen-Umhang", "sterne" to "ein Sternen-Umhang", "streifen" to "ein bunter Streifen-Umhang",
    "punkte" to "ein Punkte-Umhang", "herzen" to "ein Herzchen-Umhang", "tarnmuster" to "ein Tarn-Umhang",
    "galaxie" to "ein Galaxie-Umhang", "blumen" to "ein Blumen-Umhang", "karo" to "ein bunter Karo-Umhang",
    "tiger" to "ein Tiger-Umhang", "flammen" to "ein Flammen-Umhang", "blitze" to "ein Blitz-Umhang",
)

/** Etwas, das ein Kind mit gesammelten Sternen für Super Bürsti freischaltet. [stars]: ab so vielen Sternen insgesamt. */
sealed interface Reward {
    val stars: Int
    /** So sagt Super Bürsti es an. */
    val spoken: String
}

data class MoveReward(override val stars: Int, val pose: HeroPose, override val spoken: String) : Reward
data class CapeReward(override val stars: Int, val cape: Int) : Reward {
    override val spoken get() = CapePatterns.getOrNull(cape)?.let { PatternSpoken[it] } ?: "ein ${CapeWords[cape]} Umhang"
}
data class CostumeReward(override val stars: Int, val costume: Costume, override val spoken: String) : Reward

/** Hintergrund für den Startbildschirm (siehe [Backdrop]). */
data class BackdropReward(override val stars: Int, val backdrop: Backdrop) : Reward {
    override val spoken get() = backdrop.spoken
}

/** Ein Effekt, der im Ergebnis über den Bildschirm regnet. */
data class EffectReward(override val stars: Int, val effect: Effect) : Reward {
    override val spoken get() = effect.spoken
}

/** Ein Hut, Helm oder eine Brille für Super Bürsti. */
data class GearReward(override val stars: Int, val gear: Gear) : Reward {
    override val spoken get() = gear.spoken
}

/** So sagt Super Bürsti ein Ausrüstungsteil an. */
val Gear.spoken: String
    get() = when (this) {
        Gear.PARTY -> "ein Partyhut"
        Gear.COWBOY -> "ein Cowboyhut"
        Gear.WIKINGER -> "ein Wikingerhelm"
        Gear.FEUERWEHR -> "ein Feuerwehrhelm"
        Gear.BAUHELM -> "ein Bauarbeiterhelm"
        Gear.PIRAT -> "ein Piratenhut"
        Gear.KRONE -> "eine goldene Krone"
        Gear.ZAUBERER -> "ein Zauberhut"
        Gear.SONNENBRILLE -> "eine coole Sonnenbrille"
        Gear.HERZBRILLE -> "eine Herzchenbrille"
        Gear.TAUCHER -> "eine Taucherbrille mit Schnorchel"
        Gear.SOMBRERO -> "ein bunter Sombrero"
        Gear.KOCHMUETZE -> "eine Kochmütze"
        Gear.PROPELLER -> "eine Propellermütze"
        Gear.HASENOHREN -> "lustige Hasenohren"
        Gear.DIADEM -> "ein Glitzer-Diadem"
        Gear.STERNBRILLE -> "eine Sternenbrille"
        Gear.NASENBRILLE -> "eine lustige Nasenbrille mit Schnurrbart"
        Gear.AUGENKLAPPE -> "eine Piraten-Augenklappe"
        Gear.PUDELMUETZE -> "eine warme Pudelmütze"
        Gear.OHRENSCHUETZER -> "kuschelige Ohrenschützer"
        Gear.ZYLINDER -> "ein feiner Zylinder"
        Gear.BLUMENKRANZ -> "ein Blumenkranz"
        Gear.DETEKTIV -> "eine Detektivmütze"
        Gear.SKIBRILLE -> "eine Skibrille"
        Gear.BRILLE3D -> "eine 3D-Brille"
        Gear.MONOKEL -> "ein feines Monokel"
    }

/** Ausrüstung, die es nur in den Schatzkisten der Schatzkarte gibt, in dieser Reihenfolge (eine pro Kiste). */
val ChestGear = listOf(Gear.PIRAT, Gear.KRONE, Gear.TAUCHER, Gear.ZAUBERER)

/**
 * Zweite Runde Kisten-Schätze (21.12.2026). Sie liegen in den Kisten ab [Child.chestStart2]: also erst in der nächsten
 * Kiste nach dem Update, auch wer schon viele Kisten geöffnet hat, bekommt sie nicht geschenkt.
 */
val ChestGear2 = listOf(
    Gear.SOMBRERO, Gear.KOCHMUETZE, Gear.PROPELLER, Gear.HASENOHREN, Gear.DIADEM,
    Gear.STERNBRILLE, Gear.NASENBRILLE, Gear.AUGENKLAPPE,
)

/**
 * Dritte Runde Kisten-Schätze (30.12.2026). Sie liegen in den Kisten ab [Child.chestStart3]: nach der zweiten Runde und
 * erst in der nächsten Kiste nach dem Update.
 */
val ChestGear3 = listOf(
    Gear.PUDELMUETZE, Gear.OHRENSCHUETZER, Gear.ZYLINDER, Gear.BLUMENKRANZ, Gear.DETEKTIV,
    Gear.SKIBRILLE, Gear.BRILLE3D, Gear.MONOKEL,
)

/** Super Bürsti erzählt Witze, wenn man ihn antippt. */
data class JokesReward(override val stars: Int) : Reward {
    override val spoken get() = "Super Bürsti kann jetzt Witze erzählen. Tipp ihn mal an"
}

/** Hintergründe für den Start; Reihenfolge = gespeicherte Nummer, nur hinten anhängen. */
enum class Backdrop(val spoken: String) {
    DOTS("die gelben Punkte"), SPACE("der Weltraum-Hintergrund"), SEA("die Unterwasserwelt"),
    JUNGLE("der Dschungel"), RAINBOW("der Regenbogen"),
}

/** Effekte im Ergebnis; Reihenfolge = gespeicherte Nummer, nur hinten anhängen. */
enum class Effect(val spoken: String) {
    NONE(""), CONFETTI("Konfetti zum Feiern"), BUBBLES("Seifenblasen zum Feiern"), STARS("ein Sternenregen zum Feiern"),
}

/** Pro Putzrunde gibt es bis zu 12 Sterne, so kommt etwa alle ein bis zwei Tage etwas Neues. */
private val RewardDecl: List<Reward> = listOf(
    MoveReward(10, HeroPose.MOONWALK, "der Moonwalk"),
    CapeReward(20, 1),
    MoveReward(35, HeroPose.KARATE, "Karate-Kicks"),
    CostumeReward(50, Costume.CHROM, "der glänzende Chrom-Anzug"),
    CapeReward(70, 2),
    MoveReward(90, HeroPose.ROBOT, "der Roboter-Tanz"),
    MoveReward(115, HeroPose.GUITAR, "die Luftgitarre"),
    CapeReward(140, 3),
    CostumeReward(170, Costume.NEON, "der leuchtende Neon-Anzug"),
    MoveReward(200, HeroPose.SPIN, "die Pirouette"),
    CapeReward(235, 4),
    MoveReward(270, HeroPose.FLY, "das Fliegen"),
    CapeReward(310, 5),
    // Ab hier neu im November 2026: noch mehr verschiedene Gewinne
    BackdropReward(330, Backdrop.SPACE),
    JokesReward(360),
    EffectReward(380, Effect.CONFETTI),
    CostumeReward(400, Marken.statt(Costume.DARTH), Marken.titel(Costume.DARTH, "White Bürsti mit Super-Zahnbürste")),
    BackdropReward(440, Backdrop.SEA),
    EffectReward(480, Effect.BUBBLES),
    CapeReward(520, 6),
    BackdropReward(560, Backdrop.JUNGLE),
    EffectReward(600, Effect.STARS),
    CapeReward(650, 7),
    BackdropReward(700, Backdrop.RAINBOW),
    // Neu im November 2026: Hüte, Brillen, neue Moves, Kostüme und Umhänge (auch dazwischen; wer schon so viele
    // Sterne hat, findet sie gleich frei im Schrank)
    GearReward(25, Gear.PARTY),
    MoveReward(60, HeroPose.FLOSS, "der Zahnseide-Tanz"),
    GearReward(80, Gear.SONNENBRILLE),
    MoveReward(125, HeroPose.DAB, "der Dab"),
    GearReward(155, Gear.COWBOY),
    MoveReward(185, HeroPose.CHICKEN, "der Hühnertanz"),
    GearReward(250, Gear.HERZBRILLE),
    MoveReward(290, HeroPose.HULA, "der Hula-Tanz"),
    GearReward(345, Gear.WIKINGER),
    CostumeReward(420, Costume.FEUER, "der feuerrote Anzug"),
    MoveReward(460, HeroPose.STOMP, "das Monster-Stampfen"),
    GearReward(540, Gear.FEUERWEHR),
    MoveReward(580, HeroPose.RUN, "das Rennen"),
    GearReward(620, Gear.BAUHELM),
    CapeReward(680, 8),
    CostumeReward(750, Costume.EIS, "der glitzernde Eis-Anzug"),
    CapeReward(820, 9),
    CapeReward(900, 10),
    // Neu im Dezember 2026: fünf neue Anzüge (noch vor dem ersten Mischen dazugekommen, darum mit gemischt)
    CostumeReward(130, Costume.FUSSBALL, "der Fußball-Anzug"),
    CostumeReward(320, Marken.statt(Costume.SPINNE), Marken.titel(Costume.SPINNE, "das Nashorn Rumms")),
    CostumeReward(500, Costume.BALLERINA, "das Ballerina-Kostüm"),
    CostumeReward(720, Costume.EINHORN, "das Einhorn-Kostüm"),
    CostumeReward(960, Costume.WEIHNACHT, "das Weihnachtsmann-Kostüm"),
    // Zweite Runde Dezember 2026: drei Helden-Anzüge (nicht gemischt; wer beim Update schon mehr Sterne hatte, siehe placeHeroes)
    CostumeReward(610, Marken.statt(Costume.FLEDERMAUS), Marken.titel(Costume.FLEDERMAUS, "Werwolf Wuffi")),
    CostumeReward(790, Marken.statt(Costume.RIESE), Marken.titel(Costume.RIESE, "der Fels-Riese Brocki")),
    CostumeReward(1000, Marken.statt(Costume.TRAINER), Marken.titel(Costume.TRAINER, "Graf Zahnula, der freundliche Vampir")),
    // 21.12.2026: zwölf gemusterte Umhänge (nicht gemischt; Reihenfolge je Kind und Einreihen über den Stand beim Update,
    // siehe placeCapes). Index 50 bis 61.
    CapeReward(45, 11), CapeReward(105, 12), CapeReward(165, 13), CapeReward(215, 14), CapeReward(280, 15), CapeReward(340, 16),
    CapeReward(410, 17), CapeReward(470, 18), CapeReward(530, 19), CapeReward(630, 20), CapeReward(770, 21), CapeReward(860, 22),
    // 21.12.2026: zwölf neue Kostüme (nicht gemischt; Reihenfolge je Kind und Einreihen über den Stand beim Update,
    // siehe placeCostumes4). Index 62 bis 73.
    CostumeReward(75, Costume.ASTRONAUT, "der Astronauten-Anzug"),
    CostumeReward(150, Costume.NINJA, "der Ninja-Anzug"),
    CostumeReward(240, Costume.DINO, "das Dino-Kostüm"),
    CostumeReward(300, Costume.ROBOTER, "das Roboter-Kostüm"),
    CostumeReward(380, Costume.RITTER, "die Ritter-Rüstung"),
    CostumeReward(450, Costume.HAI, "das Hai-Kostüm"),
    CostumeReward(560, Costume.MAGIER, "das Zauberer-Kostüm"),
    CostumeReward(650, Costume.FEUERWEHR, "der Feuerwehr-Anzug"),
    CostumeReward(740, Costume.PHARAO, "das Pharao-Kostüm"),
    CostumeReward(840, Costume.EISCREME, "das Eiscreme-Kostüm"),
    CostumeReward(940, Costume.BLITZ, "der Blitz-Held-Anzug"),
    CostumeReward(1080, Costume.PILOT, "der Weltraum-Piloten-Anzug"),
    // Neue Gewinne nur hier unten anhängen: sie werden nicht gemischt (siehe MixedCount), damit sich bei den Kindern
    // die gemischte Reihenfolge der bisherigen Gewinne nicht verschiebt.
) + Marken.neueKostueme + // 26.12.2026: die fünf eigenen Figuren (nur Familienversion), Index ab 74, siehe placeCostumes5
    NeueKostueme6 // 30.12.2026: sieben neue Kostüme, siehe placeCostumes6

/** Die sieben Kostüme vom 30.12.2026 (in beiden Versionen). Einreihen je Kind über den Stand beim Update, siehe placeCostumes6. */
private val NeueKostueme6: List<CostumeReward>
    get() = listOf(
        CostumeReward(95, Costume.SCHNEEMANN, "der Schneemann"),
        CostumeReward(205, Costume.PINGUIN, "das Pinguin-Kostüm"),
        CostumeReward(360, Costume.DRACHE, "das Drachen-Kostüm"),
        CostumeReward(490, Costume.BIENE, "das Bienen-Kostüm"),
        CostumeReward(640, Costume.POLIZEI, "die Polizei-Uniform"),
        CostumeReward(810, Costume.LOEWE, "das Löwen-Kostüm"),
        CostumeReward(990, Costume.RENNFAHRER, "der Rennfahrer-Anzug"),
    )

/** Alle Gewinne nach Sternen sortiert, in der Grund-Reihenfolge. */
val Rewards: List<Reward> = RewardDecl.sortedBy { it.stars }

/** So viele der ersten Gewinne in [RewardDecl] werden je Kind gemischt. Nie ändern (sonst mischt es bei den Kindern anders). */
private const val MixedCount = 47
private val Mixable: Set<Reward> = RewardDecl.take(MixedCount).toSet()
/** Die fünf Anzüge vom Dezember 2026: Wer beim Update schon mehr Sterne hatte, bekommt sie nicht geschenkt, sondern sie rücken über seine Sterne. */
private val LateCostumes: Set<Reward> = RewardDecl.subList(42, 47).toSet()
/** Die drei Helden-Anzüge der zweiten Dezember-Runde (Fledermaus-Held, grüner Riese, Monster-Trainer). */
private val HeroCostumes: Set<Reward> = RewardDecl.subList(47, 50).toSet()
/** Die zwölf gemusterten Umhänge vom 21.12.2026. */
private val PatternCapes: List<Reward> = RewardDecl.subList(50, 62)
private val PatternCapeSet: Set<Reward> = PatternCapes.toSet()
/** Die zwölf Kostüme vom 21.12.2026 (Astronaut bis Weltraum-Pilot). */
private val NewCostumes4: List<Reward> = RewardDecl.subList(62, 74)
private val NewCostume4Set: Set<Reward> = NewCostumes4.toSet()
/** Die fünf eigenen Figuren vom 26.12.2026 (nur Familienversion; in der Playstore-Version leer). */
private val NewCostumes5: List<Reward> = Marken.neueKostueme
private val NewCostumes6: List<Reward> = NeueKostueme6
private val NewCostume6Set: Set<Reward> = NewCostumes6.toSet()
private val NewCostume5Set: Set<Reward> = NewCostumes5.toSet()
/** Alle Gewinne bis zu den Helden-Anzügen: daraus wird wie bisher gemischt, damit sich dort nichts verschiebt. */
private val OldRewards: List<Reward> = Rewards.filterNot { it in PatternCapeSet || it in NewCostume4Set || it in NewCostume5Set || it in NewCostume6Set }

/** Derselbe Gewinn, nur bei einer anderen Sternzahl. */
private fun Reward.at(stars: Int): Reward = when (this) {
    is MoveReward -> copy(stars = stars)
    is CapeReward -> copy(stars = stars)
    is CostumeReward -> copy(stars = stars)
    is BackdropReward -> copy(stars = stars)
    is EffectReward -> copy(stars = stars)
    is GearReward -> copy(stars = stars)
    is JokesReward -> this
}

/** Gewinne, deren Reihenfolge je Kind gemischt wird (jede Art für sich: Anzüge unter Anzügen, Umhänge unter Umhängen ...). */
private val Shuffled = listOf(MoveReward::class, CapeReward::class, CostumeReward::class, BackdropReward::class, EffectReward::class, GearReward::class)

/**
 * Die Gewinne für ein Kind mit Zufallszahl [seed]: Die Sternzahlen bleiben, aber welcher Anzug (welcher Umhang usw.)
 * an welcher Stelle kommt, ist je Kind gemischt. Alles bis [base] Sterne bleibt wie bisher, damit niemand etwas verliert.
 * [seed] 0 = die feste Grund-Reihenfolge.
 */
fun rewardsFor(seed: Int, base: Int, remember: Boolean = true, base2: Int = -1, base3: Int = -1, base4: Int = -1, base5: Int = -1, base6: Int = -1): List<Reward> {
    if (seed == 0) return Rewards
    fun make() = placeCostumes6(placeCostumes5(placeCostumes4(placeCapes(swapWished(placeHeroes(mixRewards(seed, base), seed, base2), seed), seed, base3), seed, base4), seed, base5), seed, base6)
    if (!remember) return make()
    return rewardCache.getOrPut(listOf(seed, base, base2, base3, base4, base5, base6)) { make() }
}

/**
 * Die sieben Kostüme vom 30.12.2026: wie [placeCostumes5] je Kind gemischt; Plätze, die beim Update schon unter den Sternen
 * des Kindes lagen ([base6]), rücken darüber: ab der nächsten vollen 50 (+40) etwa alle 50 Sterne eines.
 */
private fun placeCostumes6(list: List<Reward>, seed: Int, base6: Int): List<Reward> {
    var x = seed.toLong() * 1103515245L + 12345L
    fun next(bound: Int): Int {
        x = x * 6364136223846793005L + 1442695040888963407L
        return ((x ushr 33) % bound).toInt()
    }
    val slots = NewCostumes6.map { it.stars }
    val order = NewCostumes6.toMutableList()
    for (i in order.size - 1 downTo 1) {
        val j = next(i + 1)
        val t = order[i]; order[i] = order[j]; order[j] = t
    }
    val late = { s: Int -> base6 >= 0 && s <= base6 }
    val taken = list.map { it.stars }.toMutableSet()
    val start = (maxOf(base6, 0) / 50 + 1) * 50 + 40
    var moved = 0
    val placed = order.mapIndexed { i, r ->
        var s = slots[i]
        if (late(s)) s = start + 50 * moved++
        while (s in taken) s += 5
        taken += s
        r.at(s)
    }
    return (list + placed).sortedBy { it.stars }
}

/**
 * Die fünf eigenen Figuren vom 26.12.2026 (nur Familienversion): wie [placeCostumes4] je Kind gemischt, und Plätze, die beim
 * Update schon unter den Sternen des Kindes lagen ([base5]), rücken darüber: ab der nächsten vollen 50 (+30) etwa alle
 * 50 Sterne eine. So muss sich jedes Kind die neuen Figuren erst verdienen.
 */
private fun placeCostumes5(list: List<Reward>, seed: Int, base5: Int): List<Reward> {
    if (NewCostumes5.isEmpty()) return list
    var x = seed.toLong() * 22695477L + 7919L
    fun next(bound: Int): Int {
        x = x * 6364136223846793005L + 1442695040888963407L
        return ((x ushr 33) % bound).toInt()
    }
    val slots = NewCostumes5.map { it.stars }
    val order = NewCostumes5.toMutableList()
    for (i in order.size - 1 downTo 1) {
        val j = next(i + 1)
        val t = order[i]; order[i] = order[j]; order[j] = t
    }
    val late = { s: Int -> base5 >= 0 && s <= base5 }
    val taken = list.map { it.stars }.toMutableSet()
    val start = (maxOf(base5, 0) / 50 + 1) * 50 + 30
    var moved = 0
    val placed = order.mapIndexed { i, r ->
        var s = slots[i]
        if (late(s)) s = start + 50 * moved++
        while (s in taken) s += 5
        taken += s
        r.at(s)
    }
    return (list + placed).sortedBy { it.stars }
}

/**
 * Die zwölf Kostüme vom 21.12.2026: welches Kostüm auf welchem Platz liegt, ist je Kind gemischt. Plätze, die beim
 * Update schon unter den Sternen des Kindes lagen ([base4]), rücken darüber: ab der nächsten vollen 50 (+20) etwa alle
 * 45 Sterne eines. So muss sich jedes Kind die neuen Kostüme erst verdienen. Die Plätze der bisherigen Gewinne bleiben.
 */
private fun placeCostumes4(list: List<Reward>, seed: Int, base4: Int): List<Reward> {
    var x = seed.toLong() * 69069L + 4093L
    fun next(bound: Int): Int {
        x = x * 6364136223846793005L + 1442695040888963407L
        return ((x ushr 33) % bound).toInt()
    }
    val slots = NewCostumes4.map { it.stars }
    val order = NewCostumes4.toMutableList()
    for (i in order.size - 1 downTo 1) {
        val j = next(i + 1)
        val t = order[i]; order[i] = order[j]; order[j] = t
    }
    val late = { s: Int -> base4 >= 0 && s <= base4 }
    val taken = list.map { it.stars }.toMutableSet()
    val start = (maxOf(base4, 0) / 50 + 1) * 50 + 20
    var moved = 0
    val placed = order.mapIndexed { i, r ->
        var s = slots[i]
        if (late(s)) s = start + 45 * moved++
        while (s in taken) s += 5
        taken += s
        r.at(s)
    }
    return (list + placed).sortedBy { it.stars }
}

/**
 * Die gemusterten Umhänge (21.12.2026): welches Muster auf welchem Platz liegt, ist je Kind gemischt. Plätze, die beim
 * Update schon unter den Sternen des Kindes lagen ([base3]), rücken darüber: ab der nächsten vollen 50 etwa alle 40 Sterne
 * einer. So muss sich jedes Kind die neuen Umhänge erst verdienen. Die Plätze der bisherigen Gewinne ändern sich nicht.
 */
private fun placeCapes(list: List<Reward>, seed: Int, base3: Int): List<Reward> {
    var x = seed.toLong() * 40503L + 977L
    fun next(bound: Int): Int {
        x = x * 6364136223846793005L + 1442695040888963407L
        return ((x ushr 33) % bound).toInt()
    }
    val slots = PatternCapes.map { it.stars }
    val order = PatternCapes.toMutableList()
    for (i in order.size - 1 downTo 1) {
        val j = next(i + 1)
        val t = order[i]; order[i] = order[j]; order[j] = t
    }
    val late = { s: Int -> base3 >= 0 && s <= base3 }
    val taken = (list.map { it.stars } + slots.filterNot(late)).toMutableSet()
    val start = (maxOf(base3, 0) / 50 + 1) * 50
    var moved = 0
    val placed = order.mapIndexed { i, r ->
        var s = slots[i]
        if (late(s)) {
            s = start + 40 * moved++
            while (s in taken) s += 5
            taken += s
        }
        r.at(s)
    }
    return (list + placed).sortedBy { it.stars }
}

/**
 * Wünsche der Eltern: bei einem Kind (erkannt an seiner Zufallszahl, die auch geteilte Tablets gemeinsam haben)
 * tauschen zwei Anzüge ihre Plätze. Nur für Anzüge, die das Kind beim Eintragen noch nicht hatte.
 * 2026-12-08: Darth Bürsti kommt vor dem Spinnen-Held (beide lagen über dem damaligen Stand).
 */
private val WishSwaps: Map<Int, List<Pair<Costume, Costume>>> = mapOf(21 to listOf(Costume.SPINNE to Costume.DARTH))

private fun swapWished(list: List<Reward>, seed: Int): List<Reward> {
    var out = list
    for ((a, b) in WishSwaps[seed].orEmpty()) {
        val ra = out.filterIsInstance<CostumeReward>().firstOrNull { it.costume == a } ?: continue
        val rb = out.filterIsInstance<CostumeReward>().firstOrNull { it.costume == b } ?: continue
        out = out.map { if (it == ra) ra.copy(stars = rb.stars) else if (it == rb) rb.copy(stars = ra.stars) else it }.sortedBy { it.stars }
    }
    return out
}

/**
 * Die Helden-Anzüge, die beim Update schon unter den Sternen des Kindes ([base2]) lagen, rücken darüber:
 * ab der nächsten vollen 50 etwa alle 45 Sterne einer, in je Kind anderer Reihenfolge. Auf 50 gerundet, damit zwei
 * Tablets mit fast gleichem Stand (geteiltes Kind) dieselben Plätze haben.
 */
private fun placeHeroes(list: List<Reward>, seed: Int, base2: Int): List<Reward> {
    if (base2 < 0) return list
    val late = list.filter { it in HeroCostumes && it.stars <= base2 }
    if (late.isEmpty()) return list
    val rot = Math.floorMod(seed, late.size)
    val order = late.drop(rot) + late.take(rot)
    val rest = list - late.toSet()
    val taken = rest.map { it.stars }.toMutableSet()
    val start = (base2 / 50 + 1) * 50 + 30
    val moved = order.mapIndexed { i, r ->
        var s = start + 45 * i
        while (s in taken) s += 5
        taken += s
        r.at(s)
    }
    return (rest + moved).sortedBy { it.stars }
}

private fun mixRewards(seed: Int, base: Int): List<Reward> {
    // Eigener, fester Zufallsgenerator (nicht der von Kotlin), damit dieselbe Zahl auch nach Updates genau gleich mischt.
    // Sonst könnte sich nach einem Update ändern, was ein Kind schon gewonnen hat.
    var x = seed.toLong() * 2654435761L + 1442695040888963407L
    fun next(bound: Int): Int {
        x = x * 6364136223846793005L + 1442695040888963407L
        return ((x ushr 33) % bound).toInt()
    }
    // Neue Anzüge, die unter den Sternen beim Update lägen, bekommen neue Plätze darüber (etwa alle 45 Sterne einer)
    val late = OldRewards.filter { it in LateCostumes && it.stars <= base }
    val taken = OldRewards.map { it.stars }.toMutableSet()
    val moved = late.mapIndexed { i, r ->
        var s = base + 30 + 45 * i
        while (s in taken) s += 5
        taken += s
        r.at(s)
    }
    val src = (OldRewards - late.toSet() + moved).sortedBy { it.stars }
    val mixes = { r: Reward -> (r in Mixable || r in moved) && Shuffled.any { it.isInstance(r) } && r.stars > base }
    val out = src.filterNot(mixes).toMutableList()
    for (kind in Shuffled) {
        val open = src.filter { mixes(it) && kind.isInstance(it) }
        val mixed = open.toMutableList()
        for (i in mixed.size - 1 downTo 1) {
            val j = next(i + 1)
            val t = mixed[i]; mixed[i] = mixed[j]; mixed[j] = t
        }
        open.forEachIndexed { i, r -> out += mixed[i].at(r.stars) }
    }
    return out.sortedBy { it.stars }
}
private val rewardCache = java.util.concurrent.ConcurrentHashMap<List<Int>, List<Reward>>()

/** Die Gewinne in der Reihenfolge dieses Kindes. */
val Child.rewards: List<Reward>
    get() {
        val list = rewardsFor(rewardSeed, rewardBase, base2 = rewardBase2, base3 = rewardBase3, base4 = rewardBase4, base5 = rewardBase5, base6 = rewardBase6)
        if (!isChristmasYet()) return list
        // Ab Heiligabend 2026 hat jedes Kind den Weihnachtsmann-Anzug, auch wenn es ihn noch nicht verdient hat (bleibt danach frei)
        return list.map { if (it is CostumeReward && it.costume == Costume.WEIHNACHT && it.stars > 0) it.copy(stars = 0) else it }
            .sortedBy { it.stars }
    }

private val ChristmasEve: java.time.LocalDate = java.time.LocalDate.of(2026, 12, 24)
private fun isChristmasYet(): Boolean = !java.time.LocalDate.now().isBefore(ChristmasEve)

/**
 * Einmalige Korrektur (Konni, 1.1.2027: "Die neuen Kostüme waren jetzt auf einmal bei den Kindern da"): Lag der Stand beim
 * Update unter dem vom anderen Tablet, kamen beim nächsten Abgleich mehrere neue Kostüme auf einmal. Sind von einer Runde
 * (fünf eigene Figuren, sieben Winter-Kostüme) zwei oder mehr über ihrem Stand schon frei, rückt die ganze Runde wieder
 * über die jetzigen Sterne. Einzelne, nach und nach verdiente Kostüme bleiben.
 */
fun Child.kostuemeKorrigiert(): Child {
    fun frei(runde: List<Reward>, base: Int, c: Child) =
        runde.filterIsInstance<CostumeReward>().count { r -> c.costumeStars(r.costume).let { it > base && it <= c.stars } }
    var c = this
    if (c.rewardBase5 >= 0 && frei(NewCostumes5, c.rewardBase5, c) >= 2) c = c.copy(rewardBase5 = c.stars)
    if (c.rewardBase6 >= 0 && frei(NewCostumes6, c.rewardBase6, c) >= 2) c = c.copy(rewardBase6 = c.stars)
    return c
}

/** Sterne, ab denen ein Kostüm, ein Umhang oder ein Move für dieses Kind frei ist (0 = von Anfang an). */
fun Child.costumeStars(c: Costume) = rewards.filterIsInstance<CostumeReward>().firstOrNull { it.costume == c }?.stars ?: 0
fun Child.capeStars(i: Int) = rewards.filterIsInstance<CapeReward>().firstOrNull { it.cape == i }?.stars ?: 0
fun Child.moveStars(p: HeroPose) = rewards.filterIsInstance<MoveReward>().firstOrNull { it.pose == p }?.stars ?: 0
fun Child.backdropStars(b: Backdrop) = rewards.filterIsInstance<BackdropReward>().firstOrNull { it.backdrop == b }?.stars ?: 0
fun Child.effectStars(e: Effect) = rewards.filterIsInstance<EffectReward>().firstOrNull { it.effect == e }?.stars ?: 0
/** Ausrüstung: Kisten-Teile sind mit der passenden Schatzkiste frei, die übrigen ab ihren Sternen. */
fun Child.gearStars(g: Gear) = rewards.filterIsInstance<GearReward>().firstOrNull { it.gear == g }?.stars ?: 0
/** Die Kisten-Schätze in der Reihenfolge dieses Kindes. */
val Child.chestGear: List<Gear>
    get() = chestOrder.mapNotNull { Gear.of(it) }.takeIf { it.toSet() == ChestGear.toSet() && it.size == ChestGear.size } ?: ChestGear
/** Die zweite Runde Kisten-Schätze in der Reihenfolge dieses Kindes. */
val Child.chestGear2: List<Gear>
    get() = chestOrder2.mapNotNull { Gear.of(it) }.takeIf { it.toSet() == ChestGear2.toSet() && it.size == ChestGear2.size } ?: ChestGear2
/** Ab welcher Kiste (Nummer ab 0) die zweite Runde Schätze liegt; Int.MAX_VALUE = noch nicht festgehalten. */
val Child.chestStart2: Int get() = if (chestBase2 < 0) Int.MAX_VALUE else maxOf(ChestGear.size, chestBase2)
/** Die dritte Runde Kisten-Schätze (30.12.2026) in der Reihenfolge dieses Kindes. */
val Child.chestGear3: List<Gear>
    get() = chestOrder3.mapNotNull { Gear.of(it) }.takeIf { it.toSet() == ChestGear3.toSet() && it.size == ChestGear3.size } ?: ChestGear3
/** Ab welcher Kiste die dritte Runde liegt: nach der zweiten Runde, frühestens in der nächsten Kiste nach dem Update. */
val Child.chestStart3: Int get() = if (chestBase3 < 0 || chestBase2 < 0) Int.MAX_VALUE else maxOf(chestStart2 + ChestGear2.size, chestBase3)
/** Der Schatz in Kiste Nummer [i] (ab 0), oder null, wenn darin Sterne liegen. */
fun Child.chestTreasure(i: Int): Gear? = when {
    i < 0 -> null
    i < ChestGear.size -> chestGear[i]
    i >= chestStart2 && i - chestStart2 < ChestGear2.size -> chestGear2[i - chestStart2]
    i >= chestStart3 && i - chestStart3 < ChestGear3.size -> chestGear3[i - chestStart3]
    else -> null
}
/** In welcher Kiste (Nummer ab 0) [g] liegt, oder -1, wenn es kein Kisten-Schatz ist. */
fun Child.chestSlot(g: Gear): Int = chestGear.indexOf(g).takeIf { it >= 0 }
    ?: chestGear2.indexOf(g).takeIf { it >= 0 && chestBase2 >= 0 }?.let { chestStart2 + it }
    ?: chestGear3.indexOf(g).takeIf { it >= 0 && chestStart3 != Int.MAX_VALUE }?.let { chestStart3 + it }
    ?: if (g in ChestGear2 || g in ChestGear3) Int.MAX_VALUE else -1
/** Alle Kisten-Schätze mit ihrer Kisten-Nummer (ab 0): die alten vier, dann die neuen acht (ohne festgehaltenen Stand nur die vier). */
val Child.chestAll: List<Pair<Int, Gear>>
    get() = chestGear.mapIndexed { i, g -> i to g } +
        (if (chestBase2 < 0) emptyList() else chestGear2.mapIndexed { i, g -> chestStart2 + i to g }) +
        if (chestStart3 == Int.MAX_VALUE) emptyList() else chestGear3.mapIndexed { i, g -> chestStart3 + i to g }
fun Child.hasGear(g: Gear): Boolean = chestSlot(g).let { i -> if (i >= 0) chests > i else stars >= gearStars(g) }
/** Zieht [g] an (ersetzt den Hut bzw. die Brille). */
fun Child.wearing(g: Gear): Child = if (g.slot == GearSlot.HAT) copy(hat = g.key) else copy(glasses = g.key)
val Child.hasJokes get() = stars >= (Rewards.filterIsInstance<JokesReward>().firstOrNull()?.stars ?: 0)

/** Gewählter Hintergrund und Effekt, wenn schon frei (sonst die Grundeinstellung). */
val Child.backdropNow: Backdrop
    get() = Backdrop.entries.getOrNull(backdrop)?.takeIf { stars >= backdropStars(it) } ?: Backdrop.DOTS
val Child.effectNow: Effect
    get() = Effect.entries.getOrNull(effect)?.takeIf { stars >= effectStars(it) } ?: Effect.NONE

/** Nummer des getragenen Umhangs, wenn schon frei (sonst der pinke vom Anfang). */
val Child.capeNow: Int get() = cape.takeIf { it in CapeColors.indices && stars >= capeStars(it) } ?: 0

/** Was beim Sprung von [before] auf [after] Sterne für dieses Kind neu dazukommt. */
fun Child.newRewards(before: Int, after: Int) = rewards.filter { it.stars in (before + 1)..after }

fun Child.nextReward() = rewards.firstOrNull { it.stars > stars }

/** So sieht Super Bürsti für dieses Kind aus: gewähltes Kostüm und Umhang (wenn frei) und alle freien Moves. */
val Child.outfit: Outfit
    get() {
        val suit = Costume.Available.firstOrNull { it.key == this.costume }?.takeIf { stars >= costumeStars(it) } ?: Costume.GOLD
        val capeIdx = capeNow
        val gear = listOfNotNull(Gear.of(hat)?.takeIf { it.slot == GearSlot.HAT }, Gear.of(glasses)?.takeIf { it.slot == GearSlot.GLASSES })
            .filter { hasGear(it) }
        return Outfit(suit, CapeColors[capeIdx], HeroPose.Selectable.filter { stars >= moveStars(it) }, gear, CapePatterns.getOrNull(capeIdx))
    }
