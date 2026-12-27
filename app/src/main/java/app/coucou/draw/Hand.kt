package app.coucou.draw

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A watch with a single hand, that goes once around. The number is its counterweight. */
object Hand : Art {
    // Dial, marks, hand, letters.
    private val sets = listOf(
        colors(0xF7F5EF, 0x26241F, 0xFF5A1F, 0x26241F),
        colors(0x16171A, 0xF2F2F0, 0xFFD02E, 0xFFFFFF),
        colors(0xD8E3DC, 0x17342B, 0xE5341D, 0x17342B),
        colors(0x12275E, 0xE9EEFF, 0xFF8A5C, 0xFFFFFF),
        colors(0xF3C6CF, 0x5A0E26, 0xB3123E, 0x5A0E26),
        colors(0xF2B632, 0x2C1B00, 0xFFFFFF, 0x2C1B00),
    )

    override fun swatch(set: Int) = sets[set][0] to sets[set][2]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (dial, marks, hand, letters) = sets[set]
        val place = medal(face)
        val r = place.radius
        val number = fonts.jost(500, -.04f)
        val unit = fonts.jost(500)
        /** A line of the dial, at this part of a turn: from and to are parts of the radius. */
        fun line(turn: Double, from: Float, to: Float, color: Int, width: Float, raised: Boolean = false) {
            val dx = sin(2 * PI * turn).toFloat() * r
            val dy = -cos(2 * PI * turn).toFloat() * r
            val paint = stroke(color, width).apply { if (raised) shadow(2f, 1f, .35f) }
            canvas.drawLine(place.x + dx * from, place.y + dy * from, place.x + dx * to, place.y + dy * to, paint)
        }
        canvas.drawCircle(place.x, place.y, r, ink(dial).shadow(4f, 1.5f, .3f))
        for (i in 0 until 60) {
            if (i % 5 == 0) line(i / 60.0, .82f, .93f, marks, r * .022f)
            else if (r > 34) line(i / 60.0, .885f, .93f, marks.fade(.55f), r * .011f)
        }
        val turn = face.progress.toDouble()
        val spot = balance(place.face, r, turn, number, unit)
        if (spot == null) {
            // In the middle, and only the end of the hand is in sight.
            val inside = if (r < 48) .74f else .62f
            centre(place.face, place.x, place.y, number, unit, r * .9f, letters) { box ->
                hypot(max(place.x - box.left, box.right - place.x), max(place.y - box.top, box.bottom - place.y)) < r * inside
            }
            line(turn, inside + .04f, .92f, hand, r * .065f, raised = true)
        } else {
            val (size, away) = spot
            val x = place.x - sin(2 * PI * turn).toFloat() * away
            val y = place.y + cos(2 * PI * turn).toFloat() * away
            centre(place.face, x, y, number, unit, size, letters) { true }
            line(turn, 0f, .77f, hand, r * .05f, raised = true)
            canvas.drawCircle(place.x, place.y, r * .065f, ink(hand))
        }
        place.write()
    }

    /** The size of the number on the other side of the hand, and how far from the axis it goes. None if it would be too small. */
    private fun Pen.balance(face: Face, r: Float, turn: Double, number: Font, unit: Font): Pair<Float, Float>? {
        if (r < 48 || face.unit.isEmpty() || face.before.isNotEmpty()) return null
        val body = number.ink(face.number)
        val label = unit.ink(face.unit)
        val dx = max(.001f, abs(sin(2 * PI * turn).toFloat()))
        val dy = max(.001f, abs(cos(2 * PI * turn).toFloat()))
        val axis = r * .12f
        return generateSequence(r * .62f) { it * .97f }.takeWhile { it > r * .36f }.firstNotNullOfOrNull { size ->
            val small = max(SMALLEST, size * .27f)
            val a = max(body.width() * size, label.width() * small) / 2
            val b = (body.height() * size + small * 1.1f) / 2
            val away = min((a + axis) / dx, (b + axis) / dy)
            if (hypot(away * dx + a, away * dy + b) < r * .79f) size to away else null
        }
    }
}
