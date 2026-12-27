package app.coucou.draw

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** A mark that moves along a ruler. */
object Ruler : Thin() {
    override fun Pen.draw(face: Face, inks: Inks) {
        val number = fonts.figtree(300, -.05f)
        val body = number.ink(face.number)
        val k = min(u, 1.5f)
        val high = 20 * k
        val below = high + 12 * k
        val spot = place(face, inks, fonts.figtree(500), body, 130 * u, below = below, space = 8 * k)
        text(face.number, spot.x, spot.y, spot.scale, number, inks.letters, shadow = inks.shadow)

        val y = spot.y + body.bottom * spot.scale + below
        val long = w - 2 * margin
        val count = 10 * max(1, (long / max(3f, 4.6f * k) / 10).roundToInt())
        val here = (count * face.progress).roundToInt()
        for (i in 0..count) if (i != here) {
            val x = margin + long * i / count
            val part = if (i % 10 == 0) .8f else if (i % 5 == 0) .58f else .38f
            canvas.drawLine(x, y, x, y - high * part, inks.shade(stroke(inks.letters.fade(if (i < here) .95f else .42f), 1.1f * sqrt(k))))
        }
        val x = margin + long * here / count
        canvas.drawLine(x, y + high * .12f, x, y - high, inks.shade(stroke(inks.accent, 2.8f * sqrt(k))))
    }
}
