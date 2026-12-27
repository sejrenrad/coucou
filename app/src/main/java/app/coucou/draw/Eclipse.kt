package app.coucou.draw

import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.core.graphics.ColorUtils
import kotlin.math.min

/** Two discs come from the edges, and meet on the day. */
object Eclipse : Art {
    // Background, first disc, second disc, letters.
    private val sets = listOf(
        colors(0xFFEDE8, 0xFF6A88, 0x4B7BFF, 0x1C1440),
        colors(0xE6F4EE, 0xFFC72E, 0x19A79E, 0x0A2C29),
        colors(0xFFEBD9, 0xFF7A2E, 0xFF5C9E, 0x470920),
        colors(0xECEBFF, 0x5FD3B0, 0x8474FF, 0x16113D),
        colors(0x141414, 0xFF4322, 0xFFC9B8, 0xFFFFFF),
        colors(0xEFEEEA, 0x141414, 0xBDB9AE, 0x141414),
    )

    override fun swatch(set: Int) = sets[set][1] to sets[set][2]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (back, first, second, letters) = sets[set]
        // On paper the colours mix like inks, in the dark like lights.
        val blend = PorterDuffXfermode(if (ColorUtils.calculateLuminance(back) < .5) PorterDuff.Mode.SCREEN else PorterDuff.Mode.MULTIPLY)
        fun disc(x: Float, y: Float, radius: Float, color: Int) = canvas.drawCircle(x, y, radius, ink(color).apply { xfermode = blend })
        fun written(width: Float, top: Float, size: Float, margin: Float) = stack(
            face, margin, h - margin + 1, width, top, letters,
            number = fonts.outfit(500, -.045f), unit = fonts.outfit(500), words = fonts.figtree(600), size = size, unitPart = .34f,
        )

        val margin = (15 * u).coerceIn(edge, 34f)
        val away = 1 - face.progress
        canvas.drawColor(back)
        val texts = if (bare) {
            written(w - 2 * margin, margin * .8f, 65 * u, margin)
        } else if (wide) {
            val radius = min(h * .32f, w * .2f)
            val x = w - radius - margin * 1.15f
            disc(x, h / 2, radius, first)
            disc(x + away * (radius * 1.35f + margin * 1.15f), h / 2, radius, second)
            written(x - radius - margin * 2, margin * .8f, 65 * u, margin)
        } else {
            written(w - 2 * margin, h * .3f, 62 * u, margin).also {
                val room = it.top - margin * 1.4f
                val radius = min(w * .31f, room / 2)
                val y = margin * .8f + room / 2
                disc(w / 2 * (1 - away), y, radius, first)
                disc(w / 2 * (1 + away), y, radius, second)
            }
        }
        grain(.2f)
        texts.write()
        corners()
    }
}
