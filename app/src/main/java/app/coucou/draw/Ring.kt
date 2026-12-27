package app.coucou.draw

import android.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** A thick ring that closes, on a disc. */
object Ring : Art {
    // Disc, what is still to come, the start and the end of the ring, letters.
    private val sets = listOf(
        colors(0x121215, 0x2B2024, 0xFF2E6E, 0xFFA04A, 0xFFFFFF),
        colors(0xFFFFFF, 0xE9ECF7, 0x2D6BFF, 0xA05CFF, 0x14173C),
        colors(0x0D1613, 0x1B2E26, 0x00C98D, 0xD2FF52, 0xFFFFFF),
        colors(0xFFF3E0, 0xF6DFBF, 0xFF9A1F, 0xFF3B1F, 0x3C1500),
        colors(0x191341, 0x2C2466, 0x8159FF, 0x5FE3FF, 0xFFFFFF),
        colors(0xF4F4F2, 0xDFDFDB, 0x151517, 0x151517, 0x151517),
    )

    override fun swatch(set: Int) = if (sets[set][2] == sets[set][3]) sets[set][2] to sets[set][0] else sets[set][2] to sets[set][3]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (disc, coming, first, last, letters) = sets[set]
        val place = medal(face)
        val x = place.x
        val y = place.y
        val r = place.radius
        val middle = r * .815f
        val thick = r * .17f
        val part = face.progress.coerceIn(.0005f, 1f)
        canvas.drawCircle(x, y, r, ink(disc).shadow(4f, 1.5f, .3f))
        canvas.drawCircle(x, y, middle, stroke(coming, thick))
        arc(x, y, middle, thick, part, first, last)
        // Once around, the end of the ring is above its start: its shadow says so.
        val endX = x + middle * sin(2 * PI * part).toFloat()
        val endY = y - middle * cos(2 * PI * part).toFloat()
        val ring = Path().apply {
            addCircle(x, y, middle + thick / 2, Path.Direction.CW)
            addCircle(x, y, middle - thick / 2, Path.Direction.CCW)
        }
        cut(ring) { canvas.drawCircle(endX, endY, thick / 2, ink(last).shadow(r * .045f, 0f, .55f)) }
        canvas.drawCircle(endX, endY, thick * .2f, ink(disc))

        centre(place.face, x, y, fonts.outfit(500, -.05f), fonts.outfit(500), r * .9f, letters) { box ->
            hypot(max(x - box.left, box.right - x), max(y - box.top, box.bottom - y)) < r * .7f
        }
        place.write()
    }
}
