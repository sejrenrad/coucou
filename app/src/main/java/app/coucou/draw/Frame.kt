package app.coucou.draw

import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import kotlin.math.min
import kotlin.math.sqrt

/** A thin frame that closes around the number. */
object Frame : Thin() {
    override fun Pen.draw(face: Face, inks: Inks) {
        val edge = 4 + 2 * min(u, 1.5f)
        val inside = edge + (14 * u).coerceIn(6f, 26f)
        column(
            face, inks, fonts.outfit(200, -.05f), fonts.outfit(400), fonts.outfit(400), unitSize = (17 * u).coerceIn(11f, 28f),
            largest = 120 * u, space = 4 * u, left = inside, right = inside, ends = edge + 3 + 6 * min(u, 1.5f), side = Side.MIDDLE,
        )
        val r = min(30f, min(w, h) * .24f) - 2
        // It starts from the middle of the top.
        val frame = Path().apply {
            fun corner(x: Float, y: Float, from: Float) = arcTo(RectF(x - r, y - r, x + r, y + r), from, 90f)
            moveTo(w / 2, edge)
            corner(w - edge - r, edge + r, -90f)
            corner(w - edge - r, h - edge - r, 0f)
            corner(edge + r, h - edge - r, 90f)
            corner(edge + r, edge + r, 180f)
            close()
        }
        val measure = PathMeasure(frame, false)
        val gone = measure.length * face.progress
        val part = Path().also { measure.getSegment(0f, gone, it, true) }
        val (x, y) = FloatArray(2).also { measure.getPosTan(gone, it, null) }
        canvas.drawPath(frame, inks.shade(stroke(inks.letters.fade(.42f), 1.2f)))
        canvas.drawPath(part, inks.shade(stroke(inks.accent, 2.6f)))
        canvas.drawCircle(x, y, 4.6f * min(1.3f, sqrt(u) + .1f), inks.shade(ink(inks.accent)))
    }
}
