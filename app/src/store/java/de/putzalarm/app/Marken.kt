package de.putzalarm.app

import de.putzalarm.app.data.Child
import de.putzalarm.app.data.CostumeReward
import de.putzalarm.app.ui.art.Costume

/**
 * Playstore-Version (26.12.2026, Bau mit -Pplaystore): ohne die Figuren, die an bekannte Marken erinnern. Auf ihren
 * Gewinn-Plätzen liegen die fünf eigenen Figuren. Gegenstück: app/src/family/java/de/putzalarm/app/Marken.kt
 */
object Marken {
    val ohne: Set<Costume> = setOf(Costume.DARTH, Costume.SPINNE, Costume.FLEDERMAUS, Costume.RIESE, Costume.TRAINER)

    fun statt(c: Costume): Costume = when (c) {
        Costume.DARTH -> Costume.WHITE
        Costume.SPINNE -> Costume.NASHORN
        Costume.FLEDERMAUS -> Costume.WERWOLF
        Costume.RIESE -> Costume.BROCKI
        Costume.TRAINER -> Costume.ZAHNULA
        else -> c
    }

    fun titel(c: Costume, neu: String): String = neu

    val neueKostueme: List<CostumeReward> = emptyList()

    const val RUF_SMASH = ""
    const val RUF_MACHT = ""
    const val RUF_NETZ = ""
    const val RUF_FLEDERMAEUSE = ""
    const val RUF_FANGBALL = ""

    /** Zusätzliche Monster-Rufe (echte Namen: nur in der Familienversion). */
    val monsterRufe: Map<String, String> = emptyMap()

    val lautschrift: Map<String, String> = emptyMap()

    @Suppress("UNUSED_PARAMETER") fun darth(c: Child): List<String> = emptyList()
    @Suppress("UNUSED_PARAMETER") fun fledermaus(c: Child): List<String> = emptyList()
    @Suppress("UNUSED_PARAMETER") fun riese(c: Child): List<String> = emptyList()
    @Suppress("UNUSED_PARAMETER") fun trainer(c: Child): List<String> = emptyList()
}
