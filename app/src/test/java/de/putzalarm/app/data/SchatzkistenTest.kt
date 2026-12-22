package de.putzalarm.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Zweite Runde Kisten-Schätze (21.12.2026): erst ab der nächsten Kiste, nichts geschenkt, alte Schätze bleiben. */
class SchatzkistenTest {
    private val order2 = ChestGear2.reversed().map { it.key }

    @Test
    fun neuesKindBekommtErstDieAltenDannDieNeuen() {
        val c = Child(id = "k", name = "Neu", chestBase2 = 0, chestOrder2 = order2)
        assertEquals(ChestGear, (0 until 4).map { c.chestTreasure(it) })
        assertEquals(ChestGear2.reversed(), (4 until 12).map { c.chestTreasure(it) })
        assertNull(c.chestTreasure(12))
        assertTrue(ChestGear2.none { c.hasGear(it) })
    }

    @Test
    fun werSchonVieleKistenHatBekommtNichtsGeschenkt() {
        // Sieben Kisten offen (alle vier alten Schätze plus drei Mal Sterne), dann kommt das Update
        val c = Child(id = "k", name = "Alt", mapSteps = 7 * MapLen + 3, chestBase2 = 7, chestOrder2 = order2)
        assertTrue(ChestGear.all { c.hasGear(it) })
        assertTrue(ChestGear2.none { c.hasGear(it) })
        assertNull(c.chestTreasure(6))
        assertEquals(ChestGear2.last(), c.chestTreasure(7))
        // Nach der nächsten Kiste ist genau ein neuer Schatz frei
        val danach = c.copy(mapSteps = 8 * MapLen)
        assertEquals(listOf(ChestGear2.last()), ChestGear2.filter { danach.hasGear(it) })
        assertEquals(ChestGear.mapIndexed { i, g -> i to g } + ChestGear2.reversed().mapIndexed { i, g -> 7 + i to g }, danach.chestAll)
    }

    @Test
    fun ohneFestgehaltenenStandGibtEsNochKeineNeuenSchaetze() {
        val c = Child(id = "k", name = "Alt", mapSteps = 20 * MapLen)
        assertTrue(ChestGear2.none { c.hasGear(it) })
        assertNull(c.chestTreasure(10))
        assertFalse(c.chestAll.any { it.second in ChestGear2 })
    }

    @Test
    fun startUebernimmtReihenfolgeNurOhneVerlust() {
        val hier = Child(id = "k", name = "K", mapSteps = 6 * MapLen, chestBase2 = 5, chestOrder2 = order2)
        val gefunden = ChestGear2.filter { hier.hasGear(it) }
        assertEquals(1, gefunden.size)
        // Anderer Startstand würde den gefundenen Schatz wieder wegnehmen: bleibt wie es ist
        val start = Start(Stand(), 0, 0, emptyList(), kisten2 = ChestGear2.map { it.key }, kistenBase2 = 5)
        assertEquals(order2, hier.mitStart(start).chestOrder2)
        // Ohne gefundenen Schatz wird der Startstand übernommen
        val frisch = hier.copy(mapSteps = 5 * MapLen + 2)
        assertEquals(ChestGear2.map { it.key }, frisch.mitStart(start).chestOrder2)
    }
}
