package app.coucou

import android.content.Context
import android.content.res.Configuration
import app.coucou.draw.Face
import org.robolectric.RuntimeEnvironment
import java.time.LocalDate
import java.util.Locale

/** Invented counters, that say everything a widget can say. */
object Samples {
    val today: LocalDate = LocalDate.parse("2026-12-26")

    fun context(language: String): Context = RuntimeEnvironment.getApplication().let { app ->
        app.createConfigurationContext(Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) })
    }

    private fun day(text: String) = LocalDate.parse(text).toEpochDay()

    fun counters(french: Boolean) = listOf(
        Counter("wedding", Kind.MILESTONE, day("2006-12-27"), if (french) "de mariage" else "of marriage"),
        Counter("christmas", Kind.UNTIL, day("2020-12-25"), if (french) "Noël" else "Christmas", yearly = true),
        Counter("house", Kind.SINCE, day("2018-11-14"), if (french) "dans cette maison" else "in this house", writing = Writing.ROUNDED),
        Counter("holidays", Kind.UNTIL, day("2027-02-11"), if (french) "les vacances" else "the holidays", from = day("2026-08-27")),
        Counter("smoking", Kind.SINCE, day("2026-05-28"), if (french) "sans fumer" else "without smoking"),
        Counter("cat", Kind.SINCE, day("2023-08-15"), if (french) "avec Olive le chat" else "with Olive the cat", writing = Writing.FULL),
        Counter("sea", Kind.SINCE, day("2006-12-26"), if (french) "depuis que nous avons décidé de partir vivre à la mer" else "since we decided to go and live by the sea"),
        Counter("today", Kind.UNTIL, day("2026-12-26"), if (french) "le grand départ" else "the big move", from = day("2026-10-01")),
        Counter("almost", Kind.SINCE, day("2025-01-20"), if (french) "de guitare" else "of guitar", writing = Writing.ROUNDED),
        Counter("half", Kind.SINCE, day("2018-06-20"), if (french) "à Lisbonne" else "in Lisbon", writing = Writing.ROUNDED),
        Counter("months", Kind.SINCE, day("2024-08-26"), if (french) "de jardinage" else "of gardening", writing = Writing.FULL),
        Counter("unnamed", Kind.UNTIL, day("2027-03-31"), "", from = day("2026-12-20")),
    )

    fun faces(language: String): Map<String, Face> {
        val words = Words(context(language))
        return counters(language == "fr").associate { it.id to words.face(it, today) }
    }
}
