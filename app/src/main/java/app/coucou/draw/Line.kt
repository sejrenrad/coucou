package app.coucou.draw

import kotlin.math.max
import kotlin.math.min

/** Thin letters, and a line that gets longer. */
object Line : Thin() {
    override fun Pen.draw(face: Face, inks: Inks) {
        val gap = 14 * min(u, 1.3f)
        val place = column(
            face, inks, fonts.outfit(200, -.055f), fonts.outfit(300), fonts.outfit(400),
            unitSize = (18 * u).coerceIn(12f, 30f), largest = (if (wide) 200 else 122) * u, space = gap,
        )
        val y = place.floor + gap * .62f
        val long = w - 2 * margin
        fun bar(length: Float, thick: Float, color: Int) =
            canvas.drawRoundRect(margin, y - thick / 2, margin + length, y + thick / 2, thick / 2, thick / 2, inks.shade(ink(color)))
        bar(long, 1.5f, inks.letters.fade(.45f))
        bar(max(3f, long * face.progress), 3f, inks.accent)
    }
}
