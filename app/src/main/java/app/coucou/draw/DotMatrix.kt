package app.coucou.draw

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A panel of small lights, whose last row fills up. */
object DotMatrix : Art {
    // Panel, lights off, lights on and letters, last row.
    private val sets = listOf(
        colors(0x0C0C0D, 0x26262A, 0xFFFFFF, 0xFF3B1F),
        colors(0xECECE8, 0xD9D9D3, 0x151515, 0xFF3B1F),
        colors(0x08261C, 0x123D2E, 0xB9FF5E, 0xFFFFFF),
        colors(0x2A0909, 0x471616, 0xFF7F55, 0xFFE0B0),
        colors(0x0A113D, 0x1A2566, 0x9DBBFF, 0xFFFFFF),
        colors(0xFFD21F, 0xEFBE00, 0x1C1600, 0xE5341D),
    )

    /** Seven rows for each letter. Only the letters that the app writes this way. */
    private val letters = mapOf(
        '0' to "01110 10001 10011 10101 11001 10001 01110",
        '1' to "00100 01100 00100 00100 00100 00100 01110",
        '2' to "01110 10001 00001 00110 01000 10000 11111",
        '3' to "11110 00001 00001 01110 00001 00001 11110",
        '4' to "00010 00110 01010 10010 11111 00010 00010",
        '5' to "11111 10000 11110 00001 00001 10001 01110",
        '6' to "01110 10000 10000 11110 10001 10001 01110",
        '7' to "11111 00001 00010 00100 00100 01000 01000",
        '8' to "01110 10001 10001 01110 10001 10001 01110",
        '9' to "01110 10001 10001 01111 00001 00001 01110",
        '.' to "0 0 0 0 0 0 1",
        ' ' to "00 00 00 00 00 00 00",
        'A' to "01110 10001 10001 11111 10001 10001 10001",
        'C' to "01110 10001 10000 10000 10000 10001 01110",
        'D' to "11110 10001 10001 10001 10001 10001 11110",
        'J' to "00111 00001 00001 00001 00001 10001 01110",
        'O' to "01110 10001 10001 10001 10001 10001 01110",
        'R' to "11110 10001 10001 11110 10100 10010 10001",
        'T' to "11111 00100 00100 00100 00100 00100 00100",
        'U' to "10001 10001 10001 10001 10001 10001 01110",
        'Y' to "10001 10001 01010 00100 00100 00100 00100",
    ).mapValues { (_, rows) -> rows.split(' ') }

    override fun swatch(set: Int) = sets[set][0] to sets[set][2]

    /** Which lights are on, row by row. Large numbers lose the mark of the thousands, which would take too much room. */
    private fun lights(text: String): List<String> {
        val plain = text.uppercase().replace(Regex("(?<=\\d)[\\s,.\u00A0\u202F’](?=\\d{3})"), "").replace(',', '.').replace('\u00A0', ' ')
        val known = plain.mapNotNull(letters::get)
        return List(ROWS) { row -> known.joinToString("0") { it[row] } }
    }

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (panel, off, on, last) = sets[set]
        val margin = (15 * u).coerceIn(edge, 34f)
        val words = fonts.figtree(600)
        val size = small * 1.04f
        // In a low widget, the words go beside the lights.
        val beside = h < 75 && w > 200
        val long = if (beside) w * .45f else w - 2 * margin
        val block = fit(face.sentences, words, size, if (beside) w - long - 3 * margin else long, if (beside || tiny && !wide) 3 else if (wide && h < 140) 1 else 2)
        val above = if (face.before.isEmpty()) 0f else size * 1.35f
        val high = h - 2 * margin - above - if (beside) 0f else block.height + margin * .5f
        val number = lights(face.number)
        // Short numbers do not take the whole width, and there are always two rows more than the letters.
        val step = min(long / max(number[0].length, 13), high / (ROWS + 2))
        val columns = (long / step + .01f).toInt()
        val rows = (high / step + .01f).toInt()
        val left = margin + (long - columns * step) / 2
        val under = max(0, (rows - 1 - ROWS) / 2)
        val gone = max(1, (columns * face.progress).roundToInt())
        canvas.drawColor(panel)
        for (y in 0 until rows) for (x in 0 until columns) {
            val color = when {
                y == rows - 1 -> if (x < gone) last else off
                number.getOrNull(y - under)?.getOrNull(x) == '1' -> on
                else -> off
            }
            canvas.drawCircle(left + (x + .5f) * step, margin + above + (y + .5f) * step, step * .42f, ink(color))
        }
        text(face.before, margin, margin + size * .8f, size, words, on)
        if (beside) block(block, long + 2 * margin, (h - block.height) / 2, words, on)
        else block(block, margin, h - margin - block.height, words, on)
        corners()
    }

    private const val ROWS = 7
}
