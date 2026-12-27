package app.coucou.draw

import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

/** A halo of light that grows. */
object Halo : Art {
    // Outside, ring, middle, heart, letters.
    private val sets = listOf(
        colors(0xFBDCC8, 0xFF5A36, 0xFFB066, 0xFFEBA6, 0x4A1006),
        colors(0xD3E8F6, 0x3B7BFF, 0x93CBFF, 0xE4FFF6, 0x0A1B52),
        colors(0xFBD0DD, 0xEE2C63, 0xFF9AA0, 0xFFE3CF, 0x47031A),
        colors(0x0F0C2B, 0x8E3DFF, 0x4A1E9E, 0x1B1246, 0xFFFFFF),
        colors(0xDFEBC9, 0x2BA86E, 0xA3DB8E, 0xFBFBB8, 0x08261A),
        colors(0xE9DEFB, 0x8F5EFF, 0xDDA5FF, 0xFFE9F3, 0x260B57),
    )

    override fun swatch(set: Int) = sets[set][1] to sets[set][if (sets[set][4] == Color.WHITE) 0 else 2]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (outside, ring, middle, heart, letters) = sets[set]
        val margin = (14 * u).coerceIn(edge, 34f)
        val unitSize = if (face.unit.isEmpty()) 0f else (24 * u).coerceIn(13f, 40f)
        val beforeSize = if (face.before.isEmpty()) 0f else (20 * u).coerceIn(12f, 34f)
        val words = fonts.figtree(600)
        val body = fonts.serif.ink(face.number)
        val size: Float
        val x: Float
        val y: Float
        // Where the outside comes back behind the words, which must stay easy to read.
        var veil = .62f to 1f
        val write: () -> Unit
        if (wide) {
            size = min(w * .44f / body.width(), (h - 2 * margin - beforeSize * 1.3f) / body.height())
            val gap = max(10f, 14 * u)
            val column = max(body.width() * size, fonts.serifItalic.width(face.before) * beforeSize)
            val block = fit(face.captions, words, small, w - 2 * margin - column - gap, most)
            // The number and the words together are in the middle of the widget.
            val beside = max(block.width, fonts.serifItalic.width(face.unit) * unitSize * 1.12f)
            val start = max(margin, (w - column - gap - beside) / 2)
            x = start + column / 2
            y = h / 2 + beforeSize * .6f
            val left = start + column + gap
            veil = (left - gap) / w to min(1f, (left + beside * .4f) / w)
            val top = (h - block.height - unitSize * 1.15f) / 2
            write = {
                text(face.unit, left, top + unitSize * .85f, unitSize * 1.12f, fonts.serifItalic, letters)
                block(block, left, top + unitSize * 1.15f, words, letters)
            }
        } else {
            val block = fit(face.captions, words, small, w - 2 * margin, 2)
            val low = h - margin * .85f - block.height
            val top = margin * 1.1f + beforeSize * 1.3f
            val bottom = low - unitSize * 1.15f
            size = minOf((w - 2 * margin) / body.width(), (bottom - top) / body.height(), 150 * u)
            veil = min(.62f, (low - unitSize * 2) / h) to min(1f, (low + block.height) / h)
            x = w / 2
            y = (top + bottom) / 2
            write = {
                text(face.unit, x, low - unitSize * .28f, unitSize, fonts.serifItalic, letters, Side.MIDDLE)
                block(block, x, low, words, letters, Side.MIDDLE)
            }
        }
        val reach = (.42f + .34f * face.progress) * max(if (wide) w * .6f else w * 1.2f, h)
        canvas.drawPaint(
            ink(radial(x, y, reach, 0f to heart, .26f to mix(heart, middle, .35f), .44f to middle, .62f to ring, .8f to mix(ring, outside, .62f), 1f to outside)),
        )
        canvas.drawPaint(
            ink(linear(0f, 0f, if (wide) w else 0f, if (wide) 0f else h, veil.first to outside.fade(0f), veil.second to outside.fade(.78f))),
        )
        grain(.3f)
        text(face.number, x - body.centerX() * size, y - body.centerY() * size, size, fonts.serif, letters)
        text(face.before, x, y - body.height() * size / 2 - beforeSize * .42f, beforeSize, fonts.serifItalic, letters, Side.MIDDLE)
        write()
        corners()
    }
}
