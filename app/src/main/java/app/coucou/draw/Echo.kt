package app.coucou.draw

import android.graphics.Color
import android.graphics.Paint
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** The outline of the number, that spreads around it like an echo. */
object Echo : Thin() {
    override fun Pen.draw(face: Face, inks: Inks) {
        val number = fonts.outfit(600, .02f)
        val thick = 1.25f * min(1.3f, sqrt(u))
        // How far it goes on the last day. A small widget has fewer outlines, and they leave most of the room to the number.
        val reach = (if (tiny) .12f else .19f) * min(w, h * if (wide) .55f else .75f)
        val most = (reach / max(2.6f, 4.6f * min(1.1f * u, 1.6f))).toInt().coerceIn(2, 6)
        val step = reach / most
        val outlines = 1 + ((most - 1) * face.progress).roundToInt()
        val spot = place(face, inks, fonts.outfit(500), number.ink(face.number), 150 * u, around = outlines * step + thick, side = Side.MIDDLE)
        fun write(paint: Paint) = canvas.drawText(face.number, spot.x, spot.y, number.dress(paint, spot.scale))
        val layer = canvas.saveLayer(null, null)
        // From the largest to the smallest: each one erases what is inside it.
        for (i in outlines downTo 1) {
            val line = stroke(inks.accent.fade(1 - .8f * (i - 1) / most), 2 * i * step + thick)
            write(if (i == outlines) inks.shade(line) else line)
            write(stroke(Color.BLACK, 2 * i * step - thick).apply { style = Paint.Style.FILL_AND_STROKE }.clear())
        }
        canvas.restoreToCount(layer)
        text(face.number, spot.x, spot.y, spot.scale, number, inks.letters, shadow = inks.shadow)
    }
}
