package app.coucou

import org.junit.Assert.assertEquals
import org.junit.Test

class FitTest {
    @Test fun `one line when it is wide enough`() =
        assertEquals(listOf("until Christmas"), fit("until Christmas", 130f, 32f, 18f))

    @Test fun `several lines when it is narrow`() =
        assertEquals(listOf("days", "until", "Christmas"), fit("days until Christmas", 53f, 40f, 18f))

    @Test fun `a number stays with its unit`() =
        assertEquals(listOf("11\u00A0months", "and 29\u00A0days"), fit("11\u00A0months and 29\u00A0days", 130f, 60f, 96f))

    @Test fun `no more than three lines, and no word is lost`() {
        val text = "until the day when all of us finally go to the sea together again"
        for (w in 30..400 step 10) for (h in 10..200 step 10) {
            val lines = fit(text, w.toFloat(), h.toFloat(), 18f)
            assert(lines.size <= 3)
            assertEquals(text, lines.joinToString(" "))
        }
    }

    @Test fun `nothing to write`() = assertEquals(listOf(""), fit("", 100f, 50f, 18f))
}
