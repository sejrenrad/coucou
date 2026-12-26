package app.coucou

import org.junit.Assert.assertEquals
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
        assertEquals(Reading.UntilMilestone(days(365), Span(21, Measure.YEAR)), c.read(d("2026-12-28")))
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

    @Test fun `a start date in the future counts as today`() {
        val c = Counter(kind = Kind.SINCE, day = d("2026-05-05").toEpochDay())
        assertEquals(Reading.Since(days(0), d("2026-05-05")), c.read(d("2026-05-01")))
    }
}
