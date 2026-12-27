package app.coucou.draw

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** A beam of light that goes once around. */
object Radar : Art {
    // Before the beam, after it, the beam, letters.
    private val sets = listOf(
        colors(0x0B0F3A, 0x3A2BC4, 0xD3226E, 0xFFFFFF),
        colors(0xFFF3D6, 0xFFCB5C, 0xFF8A3C, 0x3B1600),
        colors(0x03231F, 0x0B5C4C, 0x0C7F56, 0xFFFFFF),
        colors(0xE4F4FF, 0x9FD0FF, 0x7FA2FF, 0x0B1D5C),
        colors(0x0B0C0E, 0x3A3D45, 0x70747E, 0xFFFFFF),
        colors(0xFFEAF2, 0xFFB3D0, 0xFF85A8, 0x4A0822),
    )

    override fun swatch(set: Int) = sets[set][1] to sets[set][2]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (before, after, beam, letters) = sets[set]
        val place = medal(face)
        val x = place.x
        val y = place.y
        val r = place.radius
        canvas.drawCircle(x, y, r, ink(before).shadow(4f, 1.5f, .3f))
        // The last stop makes the edge of the beam smooth.
        val light = sweep(x, y, 360 * face.progress, 0f to before, .22f to mix(before, after, .3f), .61f to after, .999f to beam, 1f to before)
        canvas.drawCircle(x, y, r, ink(light))
        grain(.22f, place)
        for (ring in listOf(.98f, .66f)) canvas.drawCircle(x, y, r * ring, stroke(letters.fade(.16f), .8f))
        val dx = sin(2 * PI * face.progress).toFloat() * r
        val dy = -cos(2 * PI * face.progress).toFloat() * r
        canvas.drawLine(x + dx * .8f, y + dy * .8f, x + dx * .96f, y + dy * .96f, stroke(letters, max(1.6f, r * .03f)))
        centre(place.face, x, y, fonts.outfit(300, -.05f), fonts.outfit(500), r * 1.02f, letters) { box ->
            hypot(max(x - box.left, box.right - x), max(y - box.top, box.bottom - y)) < r * .76f
        }
        place.write()
    }
}
