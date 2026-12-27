package app.coucou

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WordsTest {
    private fun spoken(language: String) = Samples.faces(language).mapValues { it.value.spoken }

    @Test fun `in English`() = assertEquals(
        mapOf(
            "wedding" to "1 day until 20 years of marriage",
            "christmas" to "364 days until Christmas",
            "house" to "over 8 years in this house",
            "holidays" to "47 days until the holidays",
            "smoking" to "212 days without smoking",
            "cat" to "3 years, 4 months and 11 days with Olive the cat",
            "sea" to "7,305 days since we decided to go and live by the sea",
            "today" to "the big move, today!",
            "almost" to "almost 2 years of guitar",
            "half" to "8.5 years in Lisbon",
            "months" to "2 years and 4 months of gardening",
            "unnamed" to "95 days until March 31, 2027",
        ),
        spoken("en"),
    )

    @Test fun `in French`() = assertEquals(
        mapOf(
            "wedding" to "1 jour avant 20 ans de mariage",
            "christmas" to "364 jours avant Noël",
            "house" to "plus de 8 ans dans cette maison",
            "holidays" to "47 jours avant les vacances",
            "smoking" to "212 jours sans fumer",
            "cat" to "3 ans, 4 mois et 11 jours avec Olive le chat",
            "sea" to "7 305 jours depuis que nous avons décidé de partir vivre à la mer",
            "today" to "le grand départ, aujourd’hui !",
            "almost" to "presque 2 ans de guitare",
            "half" to "8,5 ans à Lisbonne",
            "months" to "2 ans et 4 mois de jardinage",
            "unnamed" to "95 jours avant le 31 mars 2027",
        ),
        spoken("fr").mapValues { it.value.replace('\u00A0', ' ') },
    )

    @Test fun `one and a half is a plural in English only`() {
        fun unit(language: String) = Words(Samples.context(language)).text(Span(1, Measure.YEAR, Nuance.HALF)).replace('\u00A0', ' ')
        assertEquals("1.5 years", unit("en"))
        assertEquals("1,5 an", unit("fr"))
    }

    @Test fun `a phone in another language gets English`() =
        assertEquals("95 days until March 31, 2027", Samples.faces("de").getValue("unnamed").spoken)
}
