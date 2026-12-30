package de.putzalarm.app.data

import de.putzalarm.app.ui.art.Costume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Die zwölf Kostüme vom 21.12.2026 müssen erarbeitet werden und verschieben nichts, was die Kinder schon haben. */
class KostuemeTest {
    private val neu = listOf(
        Costume.ASTRONAUT, Costume.NINJA, Costume.DINO, Costume.ROBOTER, Costume.RITTER, Costume.HAI,
        Costume.MAGIER, Costume.FEUERWEHR, Costume.PHARAO, Costume.EISCREME, Costume.BLITZ, Costume.PILOT,
    )

    @Test
    fun neueKostuemeLiegenUeberDemStandBeimUpdate() {
        for (seed in 1..200) for (stand in listOf(0, 37, 260, 512, 999, 1400)) {
            val list = rewardsFor(seed, 120, remember = false, base2 = 300, base3 = 300, base4 = stand)
            val kost = list.filterIsInstance<CostumeReward>().filter { it.costume in neu }
            assertEquals(12, kost.size)
            assertTrue("seed $seed stand $stand", kost.all { it.stars > stand })
            assertEquals(12, kost.map { it.stars }.toSet().size)
        }
    }

    @Test
    fun bisherigeGewinneBleibenAnIhremPlatz() {
        for (seed in 1..200) {
            val vorher = rewardsFor(seed, 120, remember = false, base2 = 300, base3 = 300, base4 = 2000)
                .filterNot { it is CostumeReward && (it.costume in neu || it.costume in Winter) }
            val nachher = rewardsFor(seed, 120, remember = false, base2 = 300, base3 = 300, base4 = 450)
                .filterNot { it is CostumeReward && (it.costume in neu || it.costume in Winter) }
            assertEquals(vorher, nachher)
        }
    }
}
