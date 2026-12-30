package de.putzalarm.app.data

import de.putzalarm.app.Marken
import de.putzalarm.app.ui.art.Costume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Die fünf eigenen Figuren vom 26.12.2026: in der Familienversion zusätzlich und erst über dem Stand beim Update,
 * ohne dass sich bei den bisherigen Gewinnen etwas verschiebt; in der Playstore-Version auf den Plätzen der Marken-Kostüme.
 */
class EigeneFigurenTest {
    private val neu = listOf(Costume.WHITE, Costume.NASHORN, Costume.WERWOLF, Costume.BROCKI, Costume.ZAHNULA)

    @Test
    fun jedeFigurGibtEsGenauEinmal() {
        for (seed in 0..100) {
            val kost = rewardsFor(seed, 120, remember = false, base2 = 300, base3 = 300, base4 = 300, base5 = 500)
                .filterIsInstance<CostumeReward>()
            for (c in neu) assertEquals("seed $seed $c", 1, kost.count { it.costume == c })
            for (c in Marken.ohne) assertEquals("seed $seed $c", 0, kost.count { it.costume == c })
        }
    }

    @Test
    fun neueFigurenLiegenUeberDemStandBeimUpdate() {
        if (Marken.neueKostueme.isEmpty()) return // Playstore-Version: keine zusätzlichen Gewinne
        for (seed in 1..200) for (stand in listOf(0, 37, 260, 512, 999, 1400)) {
            val kost = rewardsFor(seed, 120, remember = false, base2 = 300, base3 = 300, base4 = 300, base5 = stand)
                .filterIsInstance<CostumeReward>().filter { it.costume in neu }
            assertTrue("seed $seed stand $stand", kost.all { it.stars > stand })
        }
    }

    @Test
    fun bisherigeGewinneBleibenAnIhremPlatz() {
        for (seed in 1..200) {
            val ohne = { base5: Int ->
                rewardsFor(seed, 120, remember = false, base2 = 300, base3 = 300, base4 = 450, base5 = base5)
                    .filterNot { it is CostumeReward && it.costume in neu && Marken.neueKostueme.isNotEmpty() }
                    .filterNot { it is CostumeReward && it.costume in Winter }
            }
            assertEquals(ohne(2000), ohne(300))
        }
    }
}
