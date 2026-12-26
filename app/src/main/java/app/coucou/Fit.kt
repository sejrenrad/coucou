package app.coucou

/**
 * Cuts [text] into the one, two or three lines that allow the largest letters in a box of this size.
 *
 * Android can shrink a text to its box, but then cuts words in the middle. With the line breaks already
 * in the text and no more lines allowed, it shrinks until every word is whole.
 */
fun fit(text: String, width: Float, height: Float, largest: Float): List<String> {
    val words = text.split(' ').filter { it.isNotEmpty() }
    var best = listOf(words.joinToString(" "))
    var bestSize = 0f
    for (lines in 1..minOf(3, words.size)) {
        val cut = balance(words, lines)
        // A line is about 1.2 times as high as its letters, and a letter a bit more than half as wide.
        val size = minOf(largest, height / (lines * 1.2f), width / (cut.maxOf { it.length } * .56f))
        if (size > bestSize) {
            best = cut
            bestSize = size
        }
    }
    return best
}

/** The [lines] lines whose longest one is the shortest possible. */
private fun balance(words: List<String>, lines: Int): List<String> {
    if (lines == 1) return listOf(words.joinToString(" "))
    return (1..words.size - lines + 1)
        .map { listOf(words.take(it).joinToString(" ")) + balance(words.drop(it), lines - 1) }
        .minBy { cut -> cut.maxOf { it.length } }
}
