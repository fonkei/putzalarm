package de.putzalarm.app.data

/*
 * Kern des Abgleichs zwischen zwei Tablets (z. B. Papa und Mama), ganz ohne Android, damit er sich leicht prüfen lässt.
 *
 * Idee: Jedes Tablet schreibt nur auf, was bei ihm NEU dazugekommen ist (sein "Beitrag"), zum Beispiel
 * "+12 Sterne, Monster 7 gefunden, am 4.12. um 19:02 geputzt". Der gemeinsame Stand ist dann:
 *     Startstand (vom Tablet, das das Teilen begonnen hat) + Beitrag Tablet 1 + Beitrag Tablet 2 + ...
 * Zähler werden addiert, Putzzeiten vereinigt, und bei Auswahlen (Kostüm, Hut ...) gewinnt die jüngste.
 * So geht nichts verloren, auch wenn das Kind auf beiden Tablets putzt, bevor sie sich wieder abgleichen.
 */

/** Eine Auswahl (z. B. Kostüm "gold") und wann sie getroffen wurde (0 = Startstand). */
data class Wahl(val wert: String, val zeit: Long)

/** Fortschritt als reine Zahlen: Zähler (Schlüssel → Anzahl), Putzzeiten und Auswahlen. */
data class Stand(
    val z: Map<String, Long> = emptyMap(),
    val s: Set<Long> = emptySet(),
    val w: Map<String, Wahl> = emptyMap(),
) {
    fun leer() = z.values.all { it == 0L } && s.isEmpty() && w.isEmpty()
}

/** Höchstens so viele Putzzeiten hebt ein Beitrag auf (etwa ein halbes Jahr bei zweimal am Tag). */
const val BeitragPutzzeiten = 400

/** Zwei Stände zusammenzählen: Zähler addieren, Putzzeiten vereinigen, bei Auswahlen gewinnt die jüngere. */
operator fun Stand.plus(o: Stand): Stand {
    val z2 = z.toMutableMap()
    for ((k, v) in o.z) z2[k] = (z2[k] ?: 0L) + v
    val w2 = w.toMutableMap()
    for ((k, v) in o.w) {
        val alt = w2[k]
        if (alt == null || v.zeit > alt.zeit || (v.zeit == alt.zeit && v.wert > alt.wert)) w2[k] = v
    }
    return Stand(z2, s + o.s, w2)
}

/**
 * Was seit [vorher] auf diesem Tablet dazugekommen ist. Zähler zählen nur nach oben (weniger wird nie
 * weitergegeben, so kann ein Abgleich nie etwas wegnehmen), neue Putzzeiten kommen dazu, und geänderte
 * Auswahlen bekommen die Zeit [jetzt].
 */
fun aenderung(neu: Stand, vorher: Stand, jetzt: Long): Stand {
    val z = neu.z.mapNotNull { (k, v) -> (v - (vorher.z[k] ?: 0L)).takeIf { it > 0 }?.let { k to it } }.toMap()
    val s = neu.s - vorher.s
    val w = neu.w.filter { (k, v) -> vorher.w[k]?.wert != v.wert }.mapValues { (_, v) -> Wahl(v.wert, jetzt) }
    return Stand(z, s, w)
}

/** Neuen Teil an den eigenen Beitrag hängen; sehr alte Putzzeiten fallen weg, damit er nicht endlos wächst. */
fun Stand.dazu(neu: Stand): Stand = (this + neu).let { it.copy(s = it.s.sorted().takeLast(BeitragPutzzeiten).toSet()) }

/** Der gemeinsame Stand: Startstand plus alle Beiträge. */
fun gemeinsam(start: Stand, beitraege: List<Stand>): Stand = beitraege.fold(start) { a, b -> a + b }

/** Ein langer Zufallscode ohne verwechselbare Zeichen (kein 0/o, 1/l/i). 32 Zeichen ≈ 155 Bit, nicht zu erraten. */
const val CodeZeichen = "abcdefghjkmnpqrstuvwxyz23456789"
const val CodeLaenge = 32

fun neuerCode(rnd: java.security.SecureRandom = java.security.SecureRandom(), laenge: Int = CodeLaenge): String =
    (1..laenge).map { CodeZeichen[rnd.nextInt(CodeZeichen.length)] }.joinToString("")

/** Liest einen Code aus QR-Inhalt oder eingefügtem Text ("putzalarm:abcd efgh ..."); null, wenn keiner drin ist. */
fun codeAus(text: String): String? {
    val roh = text.trim().removePrefix("putzalarm:").lowercase().filter { it in CodeZeichen }
    return roh.takeIf { it.length == CodeLaenge }
}

/** Code in Vierergruppen zum Abtippen. */
fun codeLesbar(code: String) = code.chunked(4).joinToString(" ")
