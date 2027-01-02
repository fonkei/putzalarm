package de.putzalarm.app.data

import de.putzalarm.app.ui.art.Costume
import de.putzalarm.app.ui.art.GermKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Die sieben Kostüme vom 30.12.2026 (auch in den anderen Kostüm-Tests ausgenommen, weil sie zuletzt eingereiht werden). */
val Winter = setOf(Costume.SCHNEEMANN, Costume.PINGUIN, Costume.DRACHE, Costume.BIENE, Costume.POLIZEI, Costume.LOEWE, Costume.RENNFAHRER)

/** 30.12.2026: sieben Kostüme, dritte Runde Kisten-Schätze, neue Monster und Bosse; nichts geschenkt, nichts verloren. */
class WinterTest {
    private val order3 = ChestGear3.reversed().map { it.key }

    @Test
    fun neueKostuemeGibtEsGenauEinmalUndUeberDemStand() {
        for (seed in 1..200) for (stand in listOf(-1, 0, 37, 260, 512, 999, 1400, 3000)) {
            val kost = rewardsFor(seed, 120, remember = false, base2 = 300, base3 = 300, base4 = 300, base5 = 300, base6 = stand)
                .filterIsInstance<CostumeReward>()
            for (c in Winter) assertEquals("seed $seed $c", 1, kost.count { it.costume == c })
            if (stand >= 0) assertTrue("seed $seed stand $stand", kost.filter { it.costume in Winter }.all { it.stars > stand })
        }
    }

    @Test
    fun bisherigeGewinneBleibenAnIhremPlatz() {
        for (seed in 1..200) {
            val ohne = { base6: Int ->
                rewardsFor(seed, 120, remember = false, base2 = 300, base3 = 300, base4 = 450, base5 = 500, base6 = base6)
                    .filterNot { it is CostumeReward && it.costume in Winter }
            }
            assertEquals(ohne(-1), ohne(300))
            assertEquals(ohne(-1), ohne(2500))
        }
    }

    @Test
    fun dritteKistenRundeKommtNachDerZweitenUndNieGeschenkt() {
        // Neues Kind: 4 alte, 8 aus Runde zwei, dann 8 aus Runde drei
        val c = Child(id = "k", name = "Neu", chestBase2 = 0, chestOrder2 = ChestGear2.map { it.key }, chestBase3 = 0, chestOrder3 = order3)
        assertEquals(ChestGear3.reversed(), (12 until 20).map { c.chestTreasure(it) })
        assertNull(c.chestTreasure(20))
        assertTrue(ChestGear3.none { c.hasGear(it) })
        // Wer beim Update schon 15 Kisten offen hatte, findet die neuen erst ab der nächsten Kiste
        val alt = Child(id = "a", name = "Alt", mapSteps = 15 * MapLen + 2, chestBase2 = 3, chestOrder2 = ChestGear2.map { it.key }, chestBase3 = 15, chestOrder3 = order3)
        assertTrue(ChestGear2.all { alt.hasGear(it) })
        assertTrue(ChestGear3.none { alt.hasGear(it) })
        assertEquals(ChestGear3.last(), alt.chestTreasure(15))
        val danach = alt.copy(mapSteps = 16 * MapLen)
        assertEquals(listOf(ChestGear3.last()), ChestGear3.filter { danach.hasGear(it) })
        // Ohne festgehaltenen Stand gibt es sie noch nicht
        val ohne = Child(id = "o", name = "O", mapSteps = 30 * MapLen, chestBase2 = 0, chestOrder2 = ChestGear2.map { it.key })
        assertTrue(ChestGear3.none { ohne.hasGear(it) })
    }

    @Test
    fun startUebernimmtDritteRundeNurOhneVerlust() {
        val hier = Child(id = "k", name = "K", mapSteps = 13 * MapLen, chestBase2 = 0, chestOrder2 = ChestGear2.map { it.key }, chestBase3 = 12, chestOrder3 = order3)
        assertEquals(1, ChestGear3.count { hier.hasGear(it) })
        val start = Start(Stand(), 0, 0, emptyList(), kisten3 = ChestGear3.map { it.key }, kistenBase3 = 12)
        assertEquals(order3, hier.mitStart(start).chestOrder3)
        val frisch = hier.copy(mapSteps = 12 * MapLen + 2)
        assertEquals(ChestGear3.map { it.key }, frisch.mitStart(start).chestOrder3)
    }

    @Test
    fun neueMonsterUndBosseHaengenNurHintenAn() {
        assertEquals(88, Monsters.size)
        Monsters.forEachIndexed { i, m -> assertEquals(i, m.id) }
        assertEquals(setOf(GermKind.HEART, GermKind.CLOUD, GermKind.FLAKE), Monsters.drop(72).map { it.kind }.toSet())
        assertEquals(4, Monsters.drop(72).count { it.rare })
        assertEquals(24, Giants.size)
        Giants.forEachIndexed { i, g -> assertEquals(i, g.id) }
    }

    /** 2.1.2027: Adrian bekam nach dem Update sieben neue Kostüme auf einmal (Stand beim Update 1060, danach 1206 Sterne; hier 1300, damit es auch in der Playstore-Version mehrere sind). */
    private val adrian = Child(id = "a", name = "A", stars = 1300, rewardSeed = 21, rewardBase = 186, rewardBase2 = 314, rewardBase3 = 864,
        rewardBase4 = 864, rewardBase5 = 992, rewardBase6 = 1060)
    // Die fünf eigenen Figuren sind nur in der Familienversion eine eigene Runde (in der Playstore-Version liegen sie auf alten Plätzen)
    private val neu12 = Winter + (if (Costume.DARTH in Costume.Available) setOf(Costume.WHITE, Costume.NASHORN, Costume.WERWOLF, Costume.BROCKI, Costume.ZAHNULA) else emptySet())

    @Test
    fun aufEinmalFreieKostuemeRueckenWiederNachOben() {
        assertTrue(neu12.count { adrian.stars >= adrian.costumeStars(it) } >= 2)
        val k = adrian.kostuemeKorrigiert()
        assertTrue(neu12.none { k.stars >= k.costumeStars(it) })
        // Alles andere bleibt frei wie vorher
        val alt = Costume.entries.filter { it !in neu12 && adrian.stars >= adrian.costumeStars(it) }
        assertTrue(alt.all { k.stars >= k.costumeStars(it) })
        assertEquals(k, k.kostuemeKorrigiert())
    }

    @Test
    fun einzelnVerdientesKostuemBleibt() {
        // Profil mit einem nach und nach verdienten Kostüm der fünf eigenen Figuren
        val c = Child(id = "k", name = "K", stars = 274, rewardSeed = 1845958638, rewardBase = 14, rewardBase2 = 14, rewardBase3 = 71,
            rewardBase4 = 71, rewardBase5 = 193, rewardBase6 = 274)
        assertEquals(c, c.kostuemeKorrigiert())
    }

    @Test
    fun startMitNiedrigeremStandSchenktNichts() {
        val k = adrian.kostuemeKorrigiert()
        val s = Start(Stand(), 21, 186, emptyList(), base5 = 992, base6 = 1060)
        assertEquals(k.rewardBase5, k.mitStart(s).rewardBase5)
        assertEquals(k.rewardBase6, k.mitStart(s).rewardBase6)
    }
}
