package app.coucou.draw

/**
 * What a widget says, cut into the pieces that each style places in its own way:
 * 3 · years · 4 months and 11 days · with Olive the cat.
 */
data class Face(
    /** "364", "8.5", or a word on the day itself: "Today". */
    val number: String,
    val unit: String = "",
    /** "over" or "almost". */
    val before: String = "",
    /** The smaller units, if there are any: "4 months and 11 days". */
    val rest: String = "",
    /** All the units, as they follow the number in a sentence: "years, 4 months and 11 days". */
    val units: String = unit,
    val words: String = "",
    /** The whole sentence, for screen readers. */
    val spoken: String = "",
    /** 0 at the start of the wait, 1 on the day. */
    val progress: Float = 1f,
    /** How many days the wait lasts. */
    val days: Int = 365,
    /** Gives each counter its own picture, always the same. */
    val seed: Int = 0,
) {
    /** What goes with the number when its unit is elsewhere. If the first one is too long, there is the second. */
    val captions get() = listOf("$rest $words".trim(), words).distinct()

    /** The same, with the unit. */
    val sentences get() = listOf("$units $words".trim(), "$unit $words".trim()).distinct()
}
