package de.putzalarm.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Prüft, dass beim Teilen zwischen zwei Tablets nichts verloren geht und nichts doppelt zählt. */
class TeilenTest {
    private fun kind() = Child(id = "k", name = "Test", stars = 100, stickers = listOf(3), sessions = listOf(1L), mapSteps = 9)

    /** Ein Tablet: Änderung seit dem letzten Abgleich an den Beitrag hängen, gemeinsamen Stand bilden, aufs Kind legen. */
    private class Tablet(var kind: Child, val start: Stand) {
        var beitrag = Stand()
        var zuletzt = kind.stand()
        fun abgleichen(andere: List<Stand>, zeit: Long) {
            beitrag = beitrag.dazu(aenderung(kind.stand(), zuletzt, zeit))
            kind = kind.mit(gemeinsam(start, listOf(beitrag) + andere))
            zuletzt = kind.stand()
        }
    }

    @Test
    fun beidePutzenVorDemAbgleich() {
        val start = kind().stand()
        val papa = Tablet(kind(), start)
        val mama = Tablet(kind(), start)
        papa.kind = papa.kind.copy(stars = 112, stickers = listOf(3, 5), sessions = listOf(1L, 10L), mapSteps = 10)
        mama.kind = mama.kind.copy(stars = 107, stickers = listOf(3, 5), sessions = listOf(1L, 20L), mapSteps = 10, costume = "eis")
        papa.abgleichen(listOf(mama.beitrag), 50)
        mama.abgleichen(listOf(papa.beitrag), 60)
        papa.abgleichen(listOf(mama.beitrag), 70)
        for (t in listOf(papa, mama)) {
            assertEquals(119, t.kind.stars)
            assertEquals(11, t.kind.mapSteps)
            assertEquals(listOf(3, 5), t.kind.stickers)
            assertEquals(listOf(1L, 10L, 20L), t.kind.sessions)
            assertEquals("eis", t.kind.costume)
        }
        // Noch mehrmals abgleichen ohne Neues: bleibt gleich
        repeat(3) { papa.abgleichen(listOf(mama.beitrag), 80L + it); mama.abgleichen(listOf(papa.beitrag), 90L + it) }
        assertEquals(119, papa.kind.stars)
        assertEquals(119, mama.kind.stars)
    }

    @Test
    fun nieWeniger() {
        // Auch wenn der gemeinsame Stand kleiner wäre, verliert das Kind hier nichts.
        val c = kind().mit(Stand(mapOf("st" to 5L)))
        assertEquals(100, c.stars)
        assertEquals(listOf(3), c.stickers)
    }

    @Test
    fun codes() {
        val c = neuerCode()
        assertEquals(CodeLaenge, c.length)
        assertEquals(c, codeAus("putzalarm:$c"))
        assertEquals(c, codeAus(codeLesbar(c).uppercase()))
        assertNull(codeAus("hallo"))
        assertTrue(aenderung(Stand(mapOf("st" to 5L)), Stand(mapOf("st" to 9L)), 1).z.isEmpty())
    }

    /** Helden-Anzüge: das andere Tablet übernimmt den Helden-Stand vom Start-Tablet, sperrt dabei aber nie etwas wieder. */
    @Test
    fun heldenAnzuegeGleichOhneWiederSperren() {
        val frei = { c: Child -> de.putzalarm.app.ui.art.Costume.entries.filter { c.stars >= c.costumeStars(it) }.toSet() }
        // Viele Sterne: alles frei, der Stand vom Start-Tablet wird übernommen
        val viel = Child(id = "k", stars = 5000, rewardSeed = 21, rewardBase = 300, rewardBase2 = 400)
        assertEquals(900, viel.mitStart(Start(Stand(), 21, 300, emptyList(), 900)).rewardBase2)
        // Für jeden Stand: was frei war, bleibt frei; und übernommen wird nur, wenn das gilt
        for (stars in 0..1400 step 10) for (eigen in listOf(0, 300, 600, 900)) for (start2 in listOf(-1, 0, 300, 600, 900, 1200)) {
            val c = Child(id = "k", stars = stars, rewardSeed = 21, rewardBase = 300, rewardBase2 = eigen)
            val n = c.mitStart(Start(Stand(), 21, 300, emptyList(), start2))
            assertTrue("$stars $eigen $start2", frei(n).containsAll(frei(c)))
            assertTrue(n.rewardBase2 == eigen || n.rewardBase2 == start2)
        }
        // Alter Startstand ohne Helden-Stand ändert nichts
        assertEquals(600, Child(id = "k", stars = 700, rewardSeed = 21, rewardBase = 300, rewardBase2 = 600)
            .mitStart(Start(Stand(), 21, 300, emptyList())).rewardBase2)
    }
}
