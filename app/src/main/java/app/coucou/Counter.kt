package app.coucou

import androidx.annotation.StringRes
import app.coucou.draw.SETS
import app.coucou.draw.Style
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

// The names of these enums are saved on the phone: renaming one loses the counters that use it.

enum class Kind { UNTIL, SINCE, MILESTONE }

/** How a length of time is written: 7304 days, 19 years 11 months and 30 days, or almost 20 years. */
enum class Writing { DAYS, FULL, ROUNDED }

enum class Measure(val chrono: ChronoUnit) { DAY(ChronoUnit.DAYS), MONTH(ChronoUnit.MONTHS), YEAR(ChronoUnit.YEARS) }

/** The milestones to wait for: one every [every] units. */
enum class Step(val every: Int, val unit: Measure, @StringRes val label: Int) {
    YEAR(1, Measure.YEAR, R.string.step_year),
    YEARS_5(5, Measure.YEAR, R.string.step_years_5),
    YEARS_10(10, Measure.YEAR, R.string.step_years_10),
    MONTH(1, Measure.MONTH, R.string.step_month),
    DAYS_100(100, Measure.DAY, R.string.step_days_100),
    DAYS_1000(1000, Measure.DAY, R.string.step_days_1000),
}

/**
 * What one or several widgets show.
 *
 * [words] follow the number: "Christmas" for [Kind.UNTIL] (the app adds "until"), "of marriage" for the others.
 */
@Serializable
data class Counter(
    val id: String = UUID.randomUUID().toString(),
    val kind: Kind = Kind.UNTIL,
    /** The date, as a number of days since 1970. */
    val day: Long,
    val words: String = "",
    /** Only for [Kind.UNTIL]: starts again every year. */
    val yearly: Boolean = false,
    /** Only for [Kind.MILESTONE]. */
    val step: Step = Step.YEAR,
    val writing: Writing = Writing.DAYS,
    /** Only for [Kind.UNTIL]: the day when the wait began, for the pictures, which show how much of it is over. */
    val from: Long = day,
    val style: Style = Style.HORIZON,
    /** The number of the set of colours, among those of the style. */
    val colors: Int = 0,
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(day)

    /** Counts to or from another day. */
    fun on(day: LocalDate, today: LocalDate) = copy(day = day.toEpochDay(), from = begun(day, today).toEpochDay())
}

/**
 * When a wait that is written down [today] is taken to have begun. A quarter of it is already over, and it lasts at least a month:
 * each style shows at once what it does, and a day that is near looks near.
 */
private fun begun(day: LocalDate, today: LocalDate): LocalDate =
    minOf(day.minusDays(30), today.minusDays(ChronoUnit.DAYS.between(today, day) / 3))

/**
 * A new counter, with a date that already gives something to look at. Each one takes a style from another family: with steps of 17
 * among the 25 styles, none comes back before all the others have had their turn.
 */
fun newCounter(kind: Kind, today: LocalDate, others: Int): Counter {
    val january = today.withDayOfYear(1)
    val day = if (kind == Kind.UNTIL) january.plusYears(1) else january
    val style = Style.entries[others * 17 % Style.entries.size]
    return Counter(
        kind = kind,
        day = day.toEpochDay(),
        from = begun(day, today).toEpochDay(),
        style = style,
        colors = style.colorsFor(others % SETS),
    )
}
