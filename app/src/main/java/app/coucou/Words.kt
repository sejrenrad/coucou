package app.coucou

import android.content.Context
import android.content.res.Configuration
import app.coucou.draw.Face
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Never cut a line between a number and its unit. */
private const val NBSP = '\u00A0'

/** The narrow one, which French uses in large numbers and which most typefaces do not have. */
private const val NARROW = '\u202F'

/** Puts into words what a counter says, in the language of the phone. */
class Words(context: Context) {
    private val locale: Locale = context.resources.configuration.locales[0].let { phone ->
        val ours = context.getString(R.string.language)
        // A phone in a language the app does not speak must not get, say, a German date in an English sentence.
        if (phone.language == ours) phone else Locale.forLanguageTag(ours)
    }
    private val res = context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(locale) }).resources
    private val whole = NumberFormat.getIntegerInstance(locale)
    private val halves = NumberFormat.getNumberInstance(locale).apply { minimumFractionDigits = 1; maximumFractionDigits = 1 }

    /** What the widgets of this counter say today. */
    fun face(counter: Counter, today: LocalDate): Face {
        val name = counter.words.trim()
        val face = when (val now = counter.read(today)) {
            is Reading.Until -> face(now.span, named(R.string.until, name, R.string.until_date, now.target))
            is Reading.Past -> face(now.span, named(R.string.since, name, R.string.since_date, now.target))
            is Reading.Since -> face(now.span, name.ifEmpty { res.getString(R.string.since_date, date(now.start)) })
            is Reading.UntilMilestone -> face(now.span, res.getString(R.string.until, "${text(now.milestone)} $name".trim()))
            is Reading.MilestoneToday -> face(
                now.milestone,
                if (name.isEmpty()) res.getString(R.string.milestone_today) else res.getString(R.string.milestone_today_named, name),
            )
            is Reading.Today -> name.ifEmpty { date(now.target) }.let {
                Face(number = res.getString(R.string.the_day), words = it, spoken = res.getString(R.string.milestone_today_named, it))
            }
        }
        val (part, days) = counter.progress(today)
        return face.copy(progress = part, days = days, seed = counter.id.hashCode())
    }

    /** The picture of a widget that shows no counter. */
    fun emptyFace(): Face {
        val name = res.getString(R.string.app_name)
        val words = res.getString(R.string.widget_empty)
        return Face(number = name, words = words, spoken = "$name. $words", progress = .6f)
    }

    private fun named(named: Int, name: String, dated: Int, date: LocalDate) =
        if (name.isEmpty()) res.getString(dated, date(date)) else res.getString(named, name)

    private fun face(span: Span, words: String): Face {
        val first = span.parts.first()
        val half = span.nuance == Nuance.HALF
        val unit = unit(first, half)
        val rest = span.parts.drop(1).map { "${number(it.n)}$NBSP${unit(it)}" }
        val more = when (rest.size) {
            0 -> ""
            1 -> res.getString(R.string.and_one, rest[0])
            else -> res.getString(R.string.and, rest.dropLast(1).joinToString(", "), rest.last())
        }
        return Face(
            number = if (half) halves.format(first.n + .5).printable() else number(first.n),
            unit = unit,
            before = when (span.nuance) {
                Nuance.OVER -> res.getString(R.string.over)
                Nuance.ALMOST -> res.getString(R.string.almost)
                else -> ""
            },
            rest = more,
            units = when (rest.size) {
                0 -> unit
                1 -> "$unit $more"
                else -> "$unit, $more"
            },
            words = words,
        ).let { it.copy(spoken = "${text(it)} $words".trim().replace(NBSP, ' ')) }
    }

    /** "19 years, 11 months and 29 days", "almost 20 years", "8.5 years". */
    fun text(span: Span): String = text(face(span, ""))

    private fun text(face: Face) = "${face.before} ${face.number}$NBSP${face.units}".trim()

    fun date(date: LocalDate): String = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)).printable()

    private fun number(n: Int) = whole.format(n).printable()

    private fun String.printable() = replace(NARROW, NBSP)

    private fun unit(a: Amount, half: Boolean = false) = res.getQuantityString(
        when (a.unit) {
            Measure.DAY -> R.plurals.days
            Measure.MONTH -> R.plurals.months
            Measure.YEAR -> R.plurals.years
        },
        // One and a half is a plural in English, but not in French.
        if (half) maxOf(a.n, res.getInteger(R.integer.one_and_a_half)) else a.n,
    )
}
