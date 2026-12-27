package app.coucou.draw

import kotlin.math.max
import kotlin.math.min

/** A line in the margin, that rises along the text. */
object Margin : Thin() {
    override fun Pen.draw(face: Face, inks: Inks) {
        val place = column(
            face, inks, fonts.serif, fonts.serifItalic, fonts.figtree(500),
            unitSize = (27 * u).coerceIn(15f, 44f), largest = 170 * u, space = 6 * min(u, 1.5f), left = margin + 13 * min(u, 1.5f) + 3,
        )
        val x = margin + 1
        val top = max(2f, place.top - 2)
        val bottom = min(h - 2, place.bottom + 2)
        canvas.drawLine(x, top, x, bottom, inks.shade(stroke(inks.letters.fade(.42f), 1.3f)))
        canvas.drawLine(x, bottom - max(.1f, (bottom - top) * face.progress), x, bottom, inks.shade(stroke(inks.accent, 3f)))
    }
}
