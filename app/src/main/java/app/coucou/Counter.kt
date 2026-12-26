package app.coucou

import androidx.annotation.StringRes
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.UUID

// The names of these enums are saved on the phone: renaming one loses the counters that use it.

enum class Kind { UNTIL, SINCE, MILESTONE }

/** How a length of time is written: 7304 days, 19 years 11 months and 30 days, or almost 20 years. */
enum class Writing { DAYS, FULL, ROUNDED }

enum class Measure { DAY, MONTH, YEAR }

/** The milestones to wait for: one every [every] units. */
enum class Step(val every: Int, val unit: Measure, @StringRes val label: Int) {
    YEAR(1, Measure.YEAR, R.string.step_year),
    YEARS_5(5, Measure.YEAR, R.string.step_years_5),
    YEARS_10(10, Measure.YEAR, R.string.step_years_10),
    MONTH(1, Measure.MONTH, R.string.step_month),
    DAYS_100(100, Measure.DAY, R.string.step_days_100),
    DAYS_1000(1000, Measure.DAY, R.string.step_days_1000),
}

enum class Tint(val back: Int, val text: Int, @StringRes val label: Int) {
    COWSLIP(0xFFF6C945.toInt(), 0xFF2E2503.toInt(), R.string.tint_cowslip),
    LEAF(0xFF2C5A45.toInt(), 0xFFF1F7EF.toInt(), R.string.tint_leaf),
    SKY(0xFFBFDDEA.toInt(), 0xFF10303D.toInt(), R.string.tint_sky),
    ROSE(0xFFF3BFC0.toInt(), 0xFF47161D.toInt(), R.string.tint_rose),
    BRICK(0xFFA9412B.toInt(), 0xFFFFF3EC.toInt(), R.string.tint_brick),
    LILAC(0xFFD2C7EE.toInt(), 0xFF2A1F47.toInt(), R.string.tint_lilac),
    CREAM(0xFFFBF5E6.toInt(), 0xFF2D2A20.toInt(), R.string.tint_cream),
    NIGHT(0xFF20262E.toInt(), 0xFFEEF1F4.toInt(), R.string.tint_night),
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
    val tint: Tint = Tint.COWSLIP,
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(day)
}
