package app.coucou

import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

// What a counter says on a given day, without any words: see Words.kt for the text.

data class Amount(val n: Int, val unit: Measure)

enum class Nuance { EXACT, OVER, HALF, ALMOST }

/** A length of time, ready to be written. Only an exact one can have several parts. */
data class Span(val parts: List<Amount>, val nuance: Nuance = Nuance.EXACT) {
    constructor(n: Int, unit: Measure, nuance: Nuance = Nuance.EXACT) : this(listOf(Amount(n, unit)), nuance)
}

sealed interface Reading {
    data class Until(val span: Span, val target: LocalDate) : Reading
    data class Today(val target: LocalDate) : Reading
    /** A countdown whose date has passed. */
    data class Past(val span: Span, val target: LocalDate) : Reading
    data class Since(val span: Span, val start: LocalDate) : Reading
    data class UntilMilestone(val span: Span, val milestone: Span) : Reading
    data class MilestoneToday(val milestone: Span) : Reading
}

fun Counter.read(today: LocalDate): Reading = when (kind) {
    Kind.UNTIL -> {
        val target = if (yearly) nextYearly(date, today) else date
        when {
            target > today -> Reading.Until(span(today, target, writing), target)
            target == today -> Reading.Today(target)
            else -> Reading.Past(span(target, today, writing), target)
        }
    }
    Kind.SINCE -> Reading.Since(span(minOf(date, today), today, writing), date)
    Kind.MILESTONE -> {
        val (n, at) = nextMilestone(date, today, step)
        val milestone = when (step.unit) {
            Measure.MONTH -> Span(listOf(Amount(n / 12, Measure.YEAR), Amount(n % 12, Measure.MONTH)).filter { it.n > 0 })
            else -> Span(n, step.unit)
        }
        if (at == today) Reading.MilestoneToday(milestone) else Reading.UntilMilestone(span(today, at, writing), milestone)
    }
}

/** How much of the wait is over: [part] goes from 0 to 1, over so many [days]. */
data class Progress(val part: Float, val days: Int)

/**
 * A countdown fills up from the day it was made, or from the last time if it comes back every year. A milestone fills up from the
 * one before. What has no end fills up every year, from one anniversary to the next.
 */
fun Counter.progress(today: LocalDate): Progress {
    val (start, end) = when (kind) {
        Kind.UNTIL -> when {
            yearly -> nextYearly(date, today).let { it.minusYears(1) to it }
            date >= today -> LocalDate.ofEpochDay(from) to date
            else -> yearOf(date, today)
        }
        Kind.SINCE -> yearOf(minOf(date, today), today)
        Kind.MILESTONE -> {
            val (n, at) = nextMilestone(date, today, step)
            date.plus((n - step.every).toLong(), step.unit.chrono) to at
        }
    }
    val days = maxOf(1, ChronoUnit.DAYS.between(start, end).toInt())
    val part = if (end == today) 1f else ChronoUnit.DAYS.between(start, today).toFloat() / days
    return Progress(part.coerceIn(0f, 1f), days)
}

/** The year under way since [start], from one anniversary to the next. On an anniversary, the year that has just ended. */
private fun yearOf(start: LocalDate, today: LocalDate): Pair<LocalDate, LocalDate> {
    val n = ChronoUnit.YEARS.between(start, today)
    return if (n > 0 && start.plusYears(n) == today) start.plusYears(n - 1) to today else start.plusYears(n) to start.plusYears(n + 1)
}

/** The same day, this year or last year. */
fun lastYearly(date: LocalDate, today: LocalDate): LocalDate {
    if (date <= today) return date
    val thisYear = date.minusYears((date.year - today.year).toLong())
    return if (thisYear <= today) thisYear else date.minusYears((date.year - today.year + 1).toLong())
}

/** The same day, this year or next. 29 February falls on the 28th in ordinary years. */
fun nextYearly(date: LocalDate, today: LocalDate): LocalDate {
    if (date >= today) return date
    val thisYear = date.plusYears((today.year - date.year).toLong())
    return if (thisYear >= today) thisYear else date.plusYears((today.year - date.year + 1).toLong())
}

/** The first milestone from [today] on: its number of units, and its date. The start itself is not one. */
fun nextMilestone(start: LocalDate, today: LocalDate, step: Step): Pair<Int, LocalDate> {
    val unit = step.unit.chrono
    // Always counted from the start: adding month after month would drift after a short month.
    var n = maxOf(1L, unit.between(start, today) / step.every) * step.every
    while (start.plus(n, unit) < today) n += step.every
    return n.toInt() to start.plus(n, unit)
}

fun span(from: LocalDate, to: LocalDate, writing: Writing): Span {
    val days = ChronoUnit.DAYS.between(from, to).toInt()
    val p = Period.between(from, to)
    return when (writing) {
        Writing.DAYS -> Span(days, Measure.DAY)
        Writing.FULL -> Span(
            listOf(Amount(p.years, Measure.YEAR), Amount(p.months, Measure.MONTH), Amount(p.days, Measure.DAY))
                .filter { it.n > 0 }.ifEmpty { listOf(Amount(0, Measure.DAY)) },
        )
        Writing.ROUNDED -> when {
            p.years > 0 -> rounded(p.years, Measure.YEAR, from.plusYears(p.years.toLong()), from.plusYears(p.years + 1L), to)
            p.months > 0 -> rounded(p.months, Measure.MONTH, from.plusMonths(p.months.toLong()), from.plusMonths(p.months + 1L), to)
            else -> Span(days, Measure.DAY)
        }
    }
}

/** [n] units were complete at [before], and one more will be at [after]. */
private fun rounded(n: Int, unit: Measure, before: LocalDate, after: LocalDate, to: LocalDate): Span {
    val part = ChronoUnit.DAYS.between(before, to).toDouble() / ChronoUnit.DAYS.between(before, after)
    return when {
        part <= 0 -> Span(n, unit)
        part < .25 -> Span(n, unit, Nuance.OVER)
        part < .75 -> Span(n, unit, Nuance.HALF)
        unit == Measure.MONTH && n == 11 -> Span(1, Measure.YEAR, Nuance.ALMOST)
        else -> Span(n + 1, unit, Nuance.ALMOST)
    }
}
