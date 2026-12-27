package app.coucou.draw

import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** A planet goes once around the number: it comes from behind it, passes in front of it, and goes back. */
object Orbit : Thin() {
    // Black on black, the planet could not be seen in front of the number.
    override val sets = super.sets.map { if (it[0] == Color.WHITE) it else colors(0x101114, 0xF0522B) }

    override fun Pen.draw(face: Face, inks: Inks) {
        val number = fonts.outfit(300, -.055f)
        val body = number.ink(face.number)
        val k = sqrt(u)
        val spot = place(face, inks, fonts.outfit(400), RectF(-ACROSS, -UP, ACROSS, UP), 1000f, around = 6 * k, side = Side.MIDDLE)
        val r = spot.scale
        val tilt = Matrix().apply {
            setRotate(TILT)
            postTranslate(spot.x, spot.y)
        }
        val turn = 360 * face.progress
        /** A part of the orbit, in degrees from its top, and what the planet has done of it. */
        fun arc(from: Float, to: Float) = Path().apply {
            arcTo(RectF(-r, -r * FLAT, r, r * FLAT), from - 90, to - from, true)
            transform(tilt)
        }
        fun line(from: Float, to: Float) {
            canvas.drawPath(arc(from, to), inks.shade(stroke(inks.letters.fade(.5f), 1.2f * k)))
            if (turn > from) canvas.drawPath(arc(from, min(turn, to)), inks.shade(stroke(inks.accent, 2.4f * k)))
        }
        val angle = 2 * PI * face.progress
        val (x, y) = floatArrayOf(r * sin(angle).toFloat(), -r * FLAT * cos(angle).toFloat()).also { tilt.mapPoints(it) }
        // Bigger when it is near, and small enough in a tiny widget to leave the number in sight.
        val unit = min(k, r / 62)
        val planet = (5.5f + 2 * (1 - cos(angle).toFloat())) * unit
        val near = turn > 90 && turn < 270

        line(0f, 90f)
        line(270f, 360f)
        if (!near) canvas.drawCircle(x, y, planet, inks.shade(ink(inks.accent)))
        // A long number stays above the front of the orbit, which would cut the feet of its last digit,
        // and one with a comma even higher: 8,5 must not look like 85.
        val (wide, high) = if (face.number.length < 3) 1.32f to 0f else if (face.number[face.number.length - 2] in ".,") 1.08f to .11f else 1.2f to .05f
        val size = min(wide * r / body.width(), 1.1f * r / body.height())
        val middle = spot.y - high * r
        // What passes in front of the number is cut out of it, to be seen even in the same colour.
        val layer = canvas.saveLayer(null, null)
        text(face.number, spot.x - body.centerX() * size, middle - body.centerY() * size, size, number, inks.letters, shadow = inks.shadow)
        canvas.drawPath(arc(90f, 270f), stroke(Color.BLACK, 3.8f * k).clear())
        if (turn > 90) canvas.drawPath(arc(90f, min(turn, 270f)), stroke(Color.BLACK, 5 * k).clear())
        if (near) canvas.drawCircle(x, y, planet + 2 * unit, ink(Color.BLACK).clear())
        canvas.restoreToCount(layer)
        line(90f, 270f)
        if (near) canvas.drawCircle(x, y, planet, inks.shade(ink(inks.accent)))
    }

    /** How flat the orbit is, and how much it leans, in degrees. */
    private const val FLAT = .44f
    private const val TILT = -22f

    /** Half of the width and of the height that this takes, for an orbit with a radius of 1. */
    private const val ACROSS = .942f
    private const val UP = .554f
}
