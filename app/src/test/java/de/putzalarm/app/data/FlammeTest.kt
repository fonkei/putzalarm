package de.putzalarm.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FlammeTest {
    private fun ms(d: LocalDate, h: Int) = d.atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun pausenSetzenNichtZurueck() {
        val heute = LocalDate.now()
        val s = listOf(ms(heute.minusDays(10), 8), ms(heute.minusDays(10), 19), ms(heute.minusDays(7), 8), ms(heute.minusDays(2), 19))
        assertEquals(3, Child(id = "k", name = "T", sessions = s).flameDays)
    }

    @Test
    fun zweiTabletsZaehlenEinenTagEinmal() {
        val tag = LocalDate.now().minusDays(1)
        val kind = Child(id = "k", name = "T", sessions = listOf(ms(tag, 8)))
        val m = Stand(emptyMap(), setOf(ms(tag, 19), ms(tag.minusDays(5), 8)), emptyMap())
        assertEquals(2, kind.mit(m).flameDays)
    }

    @Test
    fun altePutzzeitenBleiben() {
        val start = LocalDate.now().minusDays(400)
        val s = (0L until 400L).map { ms(start.plusDays(it), 8) }
        val kind = Child(id = "k", name = "T", sessions = s)
        assertEquals(400, kind.mit(Stand(emptyMap(), emptySet(), emptyMap())).flameDays)
    }
}
