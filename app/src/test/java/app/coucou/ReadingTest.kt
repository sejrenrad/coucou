package app.coucou

import app.coucou.draw.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReadingTest {
    private fun d(text: String) = LocalDate.parse(text)
    private fun days(n: Int) = Span(n, Measure.DAY)
    private fun until(date: String, yearly: Boolean = false) = Counter(kind = Kind.UNTIL, day = d(date).toEpochDay(), yearly = yearly)
    private fun milestone(date: String, step: Step = Step.YEAR) = Counter(kind = Kind.MILESTONE, day = d(date).toEpochDay(), step = step)

    @Test fun `counts down, says today, then counts from the date`() {
        val c = until("2026-12-25")
        assertEquals(Reading.Until(days(1), d("2026-12-25")), c.read(d("2026-12-24")))
        assertEquals(Reading.Today(d("2026-12-25")), c.read(d("2026-12-25")))
        assertEquals(Reading.Past(days(1), d("2026-12-25")), c.read(d("2026-12-26")))
    }

    @Test fun `a yearly countdown starts again the day after`() {
        val c = until("2020-12-25", yearly = true)
        assertEquals(Reading.Today(d("2026-12-25")), c.read(d("2026-12-25")))
        assertEquals(Reading.Until(days(364), d("2027-12-25")), c.read(d("2026-12-26")))
        assertEquals(d("2020-12-25"), nextYearly(d("2020-12-25"), d("2019-01-01")))
    }

    @Test fun `29 February is the 28th in ordinary years, and comes back in leap years`() {
        assertEquals(d("2027-02-28"), nextYearly(d("2024-02-29"), d("2026-03-01")))
        assertEquals(d("2028-02-29"), nextYearly(d("2024-02-29"), d("2027-03-01")))
        assertEquals(20 to d("2024-02-29"), nextMilestone(d("2004-02-29"), d("2023-06-01"), Step.YEAR))
    }

    @Test fun `20 years of marriage`() {
        val c = milestone("2006-12-27")
        val twenty = Span(20, Measure.YEAR)
        assertEquals(Reading.UntilMilestone(days(1), twenty), c.read(d("2026-12-26")))
        assertEquals(Reading.MilestoneToday(twenty), c.read(d("2026-12-27")))
        assertEquals(Reading.UntilMilestone(days(364), Span(21, Measure.YEAR)), c.read(d("2026-12-28")))
    }

    @Test fun `other milestones`() {
        assertEquals(25 to d("2031-12-27"), nextMilestone(d("2006-12-27"), d("2026-12-28"), Step.YEARS_5))
        assertEquals(100 to d("2026-04-11"), nextMilestone(d("2026-01-01"), d("2026-01-01"), Step.DAYS_100))
        assertEquals(200 to d("2026-07-20"), nextMilestone(d("2026-01-01"), d("2026-04-12"), Step.DAYS_100))
        // The end of a short month does not move the next ones.
        assertEquals(2 to d("2026-03-31"), nextMilestone(d("2026-01-31"), d("2026-03-01"), Step.MONTH))
        assertEquals(
            Reading.MilestoneToday(Span(listOf(Amount(1, Measure.YEAR), Amount(2, Measure.MONTH)))),
            milestone("2025-01-15", Step.MONTH).read(d("2026-03-15")),
        )
    }

    @Test fun `the next milestone is never in the past nor further than one step`() {
        val start = d("2024-01-31")
        for (step in Step.entries) for (i in 0L..1500L) {
            val today = start.plusDays(i)
            val (n, at) = nextMilestone(start, today, step)
            assert(at >= today && n > 0 && n % step.every == 0) { "$step on $today: $n, $at" }
            if (n > step.every) {
                val before = when (step.unit) {
                    Measure.DAY -> start.plusDays((n - step.every).toLong())
                    Measure.MONTH -> start.plusMonths((n - step.every).toLong())
                    Measure.YEAR -> start.plusYears((n - step.every).toLong())
                }
                assert(before < today) { "$step on $today skipped $before" }
            }
        }
    }

    @Test fun `in full`() {
        assertEquals(
            Span(listOf(Amount(19, Measure.YEAR), Amount(11, Measure.MONTH), Amount(29, Measure.DAY))),
            span(d("2006-12-27"), d("2026-12-26"), Writing.FULL),
        )
        assertEquals(Span(listOf(Amount(2, Measure.YEAR), Amount(3, Measure.DAY))), span(d("2024-01-01"), d("2026-01-04"), Writing.FULL))
        assertEquals(days(0), span(d("2026-01-01"), d("2026-01-01"), Writing.FULL))
    }

    @Test fun `rounded`() {
        fun r(from: String, to: String) = span(d(from), d(to), Writing.ROUNDED)
        assertEquals(days(12), r("2026-01-01", "2026-01-13"))
        assertEquals(Span(1, Measure.MONTH), r("2026-01-01", "2026-02-01"))
        assertEquals(Span(3, Measure.MONTH, Nuance.OVER), r("2026-01-01", "2026-04-04"))
        assertEquals(Span(3, Measure.MONTH, Nuance.HALF), r("2026-01-01", "2026-04-16"))
        assertEquals(Span(1, Measure.YEAR, Nuance.ALMOST), r("2026-01-01", "2026-12-28"))
        assertEquals(Span(8, Measure.YEAR), r("2018-05-05", "2026-05-05"))
        assertEquals(Span(1, Measure.YEAR, Nuance.HALF), r("2025-01-01", "2026-07-01"))
        assertEquals(Span(20, Measure.YEAR, Nuance.ALMOST), r("2006-12-27", "2026-12-26"))
    }

    @Test fun `the same day, before or after today`() {
        val today = d("2026-12-26")
        assertEquals(d("2026-06-14"), lastYearly(d("2027-06-14"), today))
        assertEquals(d("2025-12-31"), lastYearly(d("2026-12-31"), today))
        assertEquals(d("2027-01-01"), nextYearly(d("1990-01-01"), today))
        for (date in listOf(today, d("2020-02-29"))) assertEquals(date, lastYearly(date, today))
    }

    @Test fun `how much of the wait is over`() {
        fun of(c: Counter, today: String) = c.progress(d(today))
        // From the day the countdown was made.
        val once = until("2026-12-31").copy(from = d("2026-12-21").toEpochDay())
        assertEquals(Progress(0f, 10), of(once, "2026-12-21"))
        assertEquals(Progress(.5f, 10), of(once, "2026-12-26"))
        assertEquals(Progress(1f, 10), of(once, "2026-12-31"))
        // Then the days since, over a year.
        assertEquals(Progress(1f / 365, 365), of(once, "2027-01-01"))
        // From one Christmas to the next.
        val christmas = until("2020-12-25", yearly = true)
        assertEquals(Progress(1f, 365), of(christmas, "2026-12-25"))
        assertEquals(Progress(1f / 365, 365), of(christmas, "2026-12-26"))
        // From one anniversary to the next.
        val since = Counter(kind = Kind.SINCE, day = d("2020-03-01").toEpochDay())
        assertEquals(Progress(0f, 365), of(since, "2020-03-01"))
        assertEquals(Progress(1f, 365), of(since, "2026-03-01"))
        assertEquals(Progress(1f / 365, 365), of(since, "2026-03-02"))
        // From one milestone to the next.
        val fives = milestone("2006-12-27", Step.YEARS_5)
        assertEquals(Progress(1f, 1826), of(fives, "2026-12-27"))
        assertEquals(Progress(1f / 1826, 1826), of(fives, "2026-12-28"))
    }

    @Test fun `a quarter of a new countdown is already over, and a near day looks near`() {
        val today = d("2026-12-26")
        fun on(day: String) = Counter(day = 0).on(d(day), today).progress(today)
        assertEquals(Progress(.25f, 480), on("2027-12-21"))
        assertEquals(Progress(.9f, 30), on("2026-12-29"))
        assertEquals(Progress(1f, 30), on("2026-12-26"))
        assertEquals(Progress(.8f, 30), newCounter(Kind.UNTIL, today, 0).progress(today))
    }

    @Test fun `progress always goes from 0 to 1, and ends on the day`() {
        for (kind in Kind.entries) for (yearly in listOf(false, true)) for (i in 0L..1200L) {
            val today = d("2024-02-29").plusDays(i)
            val counter = Counter(kind = kind, day = d("2026-02-28").toEpochDay(), yearly = yearly, from = d("2025-01-01").toEpochDay())
            val (part, days) = counter.progress(today)
            assert(part in 0f..1f && days >= 1) { "$kind on $today: $part of $days" }
            val now = counter.read(today)
            if (now is Reading.Today || now is Reading.MilestoneToday) assertEquals(1f, part)
            if (now is Reading.Until || now is Reading.UntilMilestone) assert(part < 1) { "$kind on $today is already over" }
        }
    }

    @Test fun `a new counter already shows something`() {
        val today = d("2026-12-26")
        assertEquals(Reading.Until(days(6), d("2027-01-01")), newCounter(Kind.UNTIL, today, 0).read(today))
        assertEquals(Reading.Since(days(359), d("2026-01-01")), newCounter(Kind.SINCE, today, 1).read(today))
        assertEquals(Reading.UntilMilestone(days(6), Span(1, Measure.YEAR)), newCounter(Kind.MILESTONE, today, 2).read(today))
        assertEquals(Reading.Until(days(365), d("2028-01-01")), newCounter(Kind.UNTIL, d("2027-01-01"), 3).read(d("2027-01-01")))
    }

    @Test fun `letters are black only for those who chose it`() {
        assertTrue((0..200).none { newCounter(Kind.UNTIL, d("2026-12-26"), it).run { style.black(colors) } })
        // The fourth colours of Halo are purple. Those of Circle and Line write in black.
        assertEquals(3, Style.HALO.colorsFor(3))
        assertEquals(0, Style.CIRCLE.colorsFor(3))
        assertEquals(3, Style.LINE.colorsFor(3, inBlack = true))
        assertEquals(1, Style.LINE.colorsFor(1))
    }

    @Test fun `a start date in the future counts as today`() {
        val c = Counter(kind = Kind.SINCE, day = d("2026-05-05").toEpochDay())
        assertEquals(Reading.Since(days(0), d("2026-05-05")), c.read(d("2026-05-01")))
    }
}
