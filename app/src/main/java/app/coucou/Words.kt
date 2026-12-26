package app.coucou

import android.content.Context
import android.content.res.Configuration
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** The two texts of a widget: "1 day", then "until 20 years of marriage". */
data class Phrase(val big: String, val small: String) {
    val spoken get() = "$big $small".replace(NBSP, ' ')
}

/** Never cut a line between a number and its unit. */
private const val NBSP = '\u00A0'

class Words(context: Context) {
    private val locale: Locale = context.resources.configuration.locales[0].let { phone ->
        val ours = context.getString(R.string.language)
        // A phone in a language the app does not speak must not get, say, a German date in an English sentence.
        if (phone.language == ours) phone else Locale.forLanguageTag(ours)
    }
    private val res = context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(locale) }).resources
    private val numbers = NumberFormat.getIntegerInstance(locale)

    /** In a [narrow] widget, only the number is big: "364", then "days until Christmas". */
    fun phrase(counter: Counter, today: LocalDate, narrow: Boolean = false): Phrase {
        val name = counter.words.trim()
        return when (val now = counter.read(today)) {
            is Reading.Until -> phrase(now.span, named(R.string.until, name, R.string.until_date, now.target), narrow)
            is Reading.Past -> phrase(now.span, named(R.string.since, name, R.string.since_date, now.target), narrow)
            is Reading.Today -> Phrase(res.getString(R.string.today), name.ifEmpty { date(now.target) })
            is Reading.Since -> phrase(now.span, name.ifEmpty { res.getString(R.string.since_date, date(now.start)) }, narrow)
            is Reading.UntilMilestone -> phrase(now.span, res.getString(R.string.until, "${text(now.milestone)} $name".trim()), narrow)
            is Reading.MilestoneToday -> phrase(
                now.milestone,
                if (name.isEmpty()) res.getString(R.string.milestone_today) else res.getString(R.string.milestone_today_named, name),
                narrow,
            )
        }
    }

    private fun phrase(span: Span, rest: String, narrow: Boolean): Phrase {
        val only = span.parts.singleOrNull()
        if (narrow && only != null && span.nuance == Nuance.EXACT) return Phrase(numbers.format(only.n), "${unit(only)} $rest")
        return Phrase(text(span).replaceFirstChar { it.titlecase(locale) }, rest)
    }

    private fun named(named: Int, name: String, dated: Int, date: LocalDate) =
        if (name.isEmpty()) res.getString(dated, date(date)) else res.getString(named, name)

    fun date(date: LocalDate): String = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))

    fun text(span: Span): String {
        val first = span.parts.first()
        return when (span.nuance) {
            Nuance.EXACT -> {
                val parts = span.parts.map(::amount)
                if (parts.size == 1) parts[0] else res.getString(R.string.and, parts.dropLast(1).joinToString(", "), parts.last())
            }
            Nuance.OVER -> res.getString(R.string.over, amount(first))
            Nuance.ALMOST -> res.getString(R.string.almost, amount(first))
            Nuance.HALF -> res.getQuantityString(
                if (first.unit == Measure.YEAR) R.plurals.years_half else R.plurals.months_half, first.n, numbers.format(first.n),
            )
        }
    }

    private fun amount(a: Amount) = "${numbers.format(a.n)}$NBSP${unit(a)}"

    private fun unit(a: Amount) = res.getQuantityString(
        when (a.unit) {
            Measure.DAY -> R.plurals.days
            Measure.MONTH -> R.plurals.months
            Measure.YEAR -> R.plurals.years
        },
        a.n,
    )
}
