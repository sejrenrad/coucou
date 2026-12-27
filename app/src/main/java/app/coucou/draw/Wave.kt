package app.coucou.draw

import android.graphics.Path
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A line under the number: the days that are gone make waves. */
object Wave : Thin() {
    override fun Pen.draw(face: Face, inks: Inks) {
        val number = fonts.jost(300, -.04f)
        val body = number.ink(face.number)
        val k = min(u, 1.6f)
        val high = 4.2f * k
        val below = 2 * high + 8.5f * u
        val spot = place(face, inks, fonts.jost(500), body, 150 * u, below = below, space = 8.5f * u)
        text(face.number, spot.x, spot.y, spot.scale, number, inks.letters, shadow = inks.shadow)

        val y = spot.y + body.bottom * spot.scale + below - high
        val thick = max(1.6f, 2.6f * min(u, 1.5f))
        val long = w - 2 * margin
        val gone = max(thick, long * face.progress)
        val wave = Path().apply {
            moveTo(margin, y)
            var x = 0f
            while (x < gone) {
                x = min(gone, x + 1)
                // It starts and ends on the line.
                lineTo(margin + x, y - high * minOf(1f, x / 10, (gone - x) / 10) * sin(2 * PI * x / (17 * k)).toFloat())
            }
        }
        canvas.drawPath(wave, inks.shade(stroke(inks.accent, thick)))
        val coming = margin + gone + 6 * min(u, 1.3f)
        if (margin + long - coming > 4) canvas.drawLine(coming, y, margin + long, y, inks.shade(stroke(inks.letters.fade(.45f), thick)))
    }
}
