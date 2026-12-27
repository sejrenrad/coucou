package app.coucou.draw

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A bead for each day, and today's in another colour. */
object Beads : Art {
    // Background, days to come, days gone and letters, today.
    private val sets = listOf(
        colors(0x101113, 0x33353A, 0xF5F5F2, 0xFF5B2E),
        colors(0xF3F3F0, 0xD3D3CD, 0x17181A, 0xFF4A1C),
        colors(0x1636E0, 0x4460F2, 0xFFFFFF, 0xFFE14D),
        colors(0x0F3B2B, 0x2A5C48, 0xDDF4BB, 0xFF9BC2),
        colors(0xF7C5D2, 0xE9A0B4, 0x7A0F2E, 0xFFFFFF),
        colors(0xFFD84A, 0xE8B818, 0x2B2100, 0xE5341D),
    )

    override fun swatch(set: Int) = sets[set][0] to sets[set][3]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (back, coming, gone, today) = sets[set]
        val margin = (16 * u).coerceIn(edge, 36f)
        val left = if (wide) w * .52f else margin
        val texts = stack(
            face, margin, h - margin + 1, if (wide && !bare) left - margin * 1.9f else w - 2 * margin, if (wide) margin * .8f else h * .3f, gone,
            number = fonts.outfit(500, -.045f), unit = fonts.outfit(500), words = fonts.figtree(600),
            size = if (wide) 57 * u else 50 * u, unitPart = .38f,
        )
        val long = w - left - margin
        val room = if (wide) h - 2 * margin else texts.top - margin * 1.9f
        canvas.drawColor(back)

        // One bead for a day, or for a week, or for a month: the first that makes beads big enough to be seen.
        var beads = 0
        var columns = 0
        for (days in floatArrayOf(1f, 7f, 30.44f)) {
            beads = max(2, (face.days / days).roundToInt())
            columns = (2..80).firstOrNull { ceil(beads / it.toFloat()) * long / it <= room + .5f } ?: 0
            if (columns > 0 && long / columns >= 5.4f) break
        }
        if (!bare && columns > 0 && long / columns >= 4f) {
            val step = long / columns
            val top = if (wide) (h - ceil(beads / columns.toFloat()) * step) / 2 else margin
            val now = min(beads - 1, (beads * face.progress).toInt())
            for (i in 0 until beads) {
                val x = left + (i % columns + .5f) * step
                val y = top + (i / columns + .5f) * step
                when {
                    face.progress >= 1 -> canvas.drawCircle(x, y, step * .34f, ink(today))
                    i != now -> canvas.drawCircle(x, y, step * .34f, ink(if (i < now) gone else coming))
                    else -> canvas.drawCircle(x, y, step * if (step > 14) .42f else .56f, ink(today))
                }
            }
        }
        texts.write()
        corners()
    }
}
