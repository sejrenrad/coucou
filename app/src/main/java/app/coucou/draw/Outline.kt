package app.coucou.draw

import android.graphics.Color
import android.graphics.Paint
import kotlin.math.max
import kotlin.math.min

/** The outline of a number, that fills up. */
object Outline : Thin() {
    override fun Pen.draw(face: Face, inks: Inks) {
        val number = fonts.outfit(700, -.02f)
        val body = number.ink(face.number)
        val line = max(1.2f, 1.7f * min(u, 1.5f))
        val spot = place(face, inks, fonts.outfit(500), body, 190 * u, around = line, space = 8 * u)
        fun write(paint: Paint) = canvas.drawText(face.number, spot.x, spot.y, number.dress(paint, spot.scale))
        text(face.number, spot.x, spot.y, spot.scale, number, inks.letters.fade(.13f))
        // A stroke is on both sides of an outline: only the outer half stays, for the lines that cross inside a digit not to show.
        val layer = canvas.saveLayer(null, null)
        write(inks.shade(stroke(inks.letters, 2 * line)))
        write(ink(Color.BLACK).clear())
        canvas.restoreToCount(layer)
        canvas.save()
        val left = spot.x + body.left * spot.scale - line
        canvas.clipRect(0f, 0f, left + (body.width() * spot.scale + 2 * line) * face.progress, h)
        write(inks.shade(stroke(inks.accent, 2 * line)).apply { style = Paint.Style.FILL_AND_STROKE })
        canvas.restore()
    }
}
