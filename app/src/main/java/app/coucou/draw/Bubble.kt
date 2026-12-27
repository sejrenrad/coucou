package app.coucou.draw

import android.graphics.Path
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** A ball that fills up, with small waves. */
object Bubble : Art {
    // Ball, water, the wave behind it, letters above the water, letters in it.
    private val sets = listOf(
        colors(0xE4F1FF, 0x1D6BFF, 0x4FA3FF, 0x0A2C7A, 0xFFFFFF),
        colors(0xFFE5EC, 0xE01E56, 0xFF7A9C, 0x6E0828, 0xFFFFFF),
        colors(0x1A1C22, 0xC8FF3D, 0x4F7016, 0xFFFFFF, 0x18230A),
        colors(0xFFF0CF, 0xFF9D0A, 0xFFC65A, 0x6E3400, 0x3D1B00),
        colors(0xE9E2FF, 0x6A3DFF, 0xA184FF, 0x270C7C, 0xFFFFFF),
        colors(0xD9F5EC, 0x00806A, 0x4BC2A4, 0x004234, 0xFFFFFF),
    )

    override fun swatch(set: Int) = sets[set][1] to sets[set][0]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (ball, water, behind, above, under) = sets[set]
        val place = medal(face)
        val x = place.x
        val y = place.y
        val r = place.radius
        val inner = r * .9f
        val full = face.progress >= 1
        val level = if (full) y - inner - 9 else y + inner - 2 * inner * max(.03f, face.progress)
        val high = if (full) 0f else inner * .05f
        fun wave(phase: Float, lower: Float) = Path().apply {
            moveTo(x - inner - 2, y + inner + 2)
            var at = -inner - 2
            while (at <= inner + 2) {
                lineTo(x + at, level + lower + high * sin(at / inner * PI * 1.35 + phase).toFloat())
                at += 1.5f
            }
            lineTo(x + inner + 4, y + inner + 2)
            close()
        }
        val front = wave(0f, inner * .03f)
        canvas.drawCircle(x, y, r, ink(ball).shadow(4f, 1.5f, .3f))
        cut(Path().apply { addCircle(x, y, inner, Path.Direction.CW) }) {
            canvas.drawPath(wave(2.6f, -inner * .035f), ink(behind))
            canvas.drawPath(front, ink(water))
        }
        fun letters(color: Int) = centre(place.face, x, y, fonts.gabarito(700, -.04f), fonts.gabarito(700), r, color) { box ->
            hypot(max(x - box.left, box.right - x), max(y - box.top, box.bottom - y)) < r * .8f
        }
        cut(front, inside = false) { letters(above) }
        cut(front) { letters(under) }
        place.write()
    }
}
