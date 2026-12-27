package app.coucou.draw

import android.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** Only a ring that closes, straight on the wallpaper. */
object Circle : Art {
    // Letters, the start and the end of the ring. The fourth set is for light wallpapers.
    private val sets = listOf(
        colors(0xFFFFFF, 0x2F7BFF, 0x5CC8FF),
        colors(0xFFFFFF, 0xFF9A1F, 0xFFD84A),
        colors(0xFFFFFF, 0x17C98B, 0x9BF58A),
        colors(0x101114, 0x0B57E3, 0x2F9BFF),
        colors(0xFFFFFF, 0xFF3D6E, 0xFF9A8A),
        colors(0xFFFFFF, 0xFFFFFF, 0xFFFFFF),
    )

    override fun swatch(set: Int) = sets[set][0] to sets[set][1]

    override fun black(set: Int) = sets[set][0] != Color.WHITE

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (letters, first, last) = sets[set]
        val inks = Inks(letters, first)
        val place = medal(face, inks = inks)
        val r = place.radius
        val thick = max(2.4f, r * .085f)
        val middle = r - thick / 2
        val part = face.progress.coerceIn(.0005f, 1f)
        // What is still to come has a little of the colour too: from the first day on, the ring is blue, or orange.
        canvas.drawCircle(place.x, place.y, middle, inks.shade(stroke(mix(letters, first, .4f).fade(.38f), thick)))
        arc(place.x, place.y, middle, thick, part, first, last)
        val turn = 2 * PI * part
        canvas.drawCircle(place.x + middle * sin(turn).toFloat(), place.y - middle * cos(turn).toFloat(), thick / 2, ink(last))
        centre(place.face, place.x, place.y, fonts.outfit(400, -.05f), fonts.outfit(500), r * 1.06f, letters, inks.shadow) { box ->
            hypot(max(place.x - box.left, box.right - place.x), max(place.y - box.top, box.bottom - place.y)) < r * .84f
        }
        place.write()
    }
}
