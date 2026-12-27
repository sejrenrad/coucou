package app.coucou.draw

import kotlin.math.min

/** The second colour rises like the tide, through a number that fills the widget. */
object Tide : Art {
    // Before the tide, after it. Each one is also the colour of the letters on the other.
    private val sets = listOf(
        colors(0xFFDCE3, 0xC40F35),
        colors(0xCFE0FF, 0x1537E6),
        colors(0xF4E06D, 0x5C0F2B),
        colors(0xCDE7A5, 0x12402D),
        colors(0xFF7A3D, 0x2B0B3F),
        colors(0xF1EFEA, 0x121212),
    )

    override fun swatch(set: Int) = sets[set][1] to sets[set][0]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (dry, wet) = sets[set]
        val flat = w / h > 2.4f || h < 75
        val margin = (13 * u).coerceIn(edge, 30f)
        val words = fonts.anybody(95, 700)
        val size = small * 1.1f
        val side = if (!flat) 0f else if (w < 150) w * .45f else w * .38f
        val lines = if (flat) ((h - margin) / (size * STEP)).toInt().coerceIn(1, 4) else 3
        val block = fit(face.sentences, words, size, if (flat) side - margin else w - 2 * margin, lines, STEP)
        val long = w - 2 * margin - side
        val beforeSize = if (face.before.isEmpty()) 0f else min(size, long / words.width(face.before))
        val floor = h - margin - if (flat) 0f else block.height + margin * .55f
        val room = floor - margin - beforeSize * 1.25f

        // The number fills its box: with wider letters first, then with taller ones.
        fun font(step: Int) = fonts.anybody(50 + 5 * step, 900, .03f)
        var low = 0
        var high = 20
        while (low < high) {
            val step = (low + high + 1) / 2
            val body = font(step).ink(face.number)
            if (body.width() / body.height() <= long / room) low = step else high = step - 1
        }
        val number = font(low)
        val body = number.ink(face.number)
        val big = min(long / body.width(), room / body.height())
        val taller = (room / (body.height() * big)).coerceAtMost(1.9f)
        val wider = if (low == 20) 1f else (long / (body.width() * big)).coerceAtMost(1.1f)

        val blockTop = if (flat) (h - block.height) / 2 else h - margin - block.height
        fun layer(from: Float, to: Float, back: Int, letters: Int) {
            canvas.save()
            canvas.clipRect(0f, from, w, to)
            canvas.drawColor(back)
            text(face.before, margin, floor - body.height() * big * taller - beforeSize * .4f, beforeSize, words, letters)
            block(block, if (flat) w - side else margin, blockTop, words, letters)
            canvas.translate(margin, floor)
            canvas.scale(wider, taller)
            text(face.number, -body.left * big, -body.bottom * big, big, number, letters)
            canvas.restore()
        }
        // The small letters could not be read with the tide across them: it stops between two lines.
        val beforeTop = floor - body.height() * big * taller - beforeSize * 1.2f
        val written = List(block.lines.size) { blockTop + block.size * (block.step * it + .1f) to blockTop + block.size * (block.step * (it + 1) + .1f) } +
            listOf(beforeTop to beforeTop + beforeSize * 1.1f)
        val level = if (face.progress >= 1) 0f else (h * (1 - face.progress)).coerceIn(5f, h - 5).let { level ->
            written.find { level > it.first && level < it.second }?.let { if (level - it.first < it.second - level) it.first else it.second } ?: level
        }
        layer(0f, level, dry, wet)
        layer(level, h, wet, dry)
        corners()
    }

    /** Between two lines of words, compared with the size of the letters. */
    private const val STEP = 1.16f
}
