package app.coucou.draw

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** Twelve blocks that light up, like the hours. */
object Segments : Art {
    // Disc, blocks to come, letters, then the colours from the first block to the last one.
    private val sets = listOf(
        colors(0x131316, 0x2C2C31, 0xFFFFFF, 0xFFD43A, 0xFF8A2B, 0xFF3E5F, 0xC637F2, 0x6A5BFF),
        colors(0xF5F3EE, 0xE0DCD2, 0x17172B, 0x0FA3B1, 0x2F6BFF, 0x7A3CFF),
        colors(0x0B2A24, 0x174037, 0xFFFFFF, 0xF6FF8C, 0x7CF0A5, 0x28D0C2),
        colors(0x2A0F3D, 0x43235B, 0xFFFFFF, 0xFFB36B, 0xFF6FA3, 0xC78BFF),
        colors(0xFFFFFF, 0xE9E9EC, 0x1B1B1F, 0xFF5A36, 0xFF5A36),
        colors(0x1531D1, 0x3450E8, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF),
    )

    override fun swatch(set: Int) = sets[set].let { if (it[3] == it.last()) it[3] to it[0] else it[3] to it[it.size - 2] }

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (disc, coming, letters) = sets[set]
        val scale = sets[set].drop(3)
        val place = medal(face)
        val r = place.radius
        fun oval(part: Float) = RectF(place.x - r * part, place.y - r * part, place.x + r * part, place.y + r * part)
        canvas.drawCircle(place.x, place.y, r, ink(disc).shadow(4f, 1.5f, .3f))
        val lit = max(1, (COUNT * face.progress).roundToInt())
        for (i in 0 until COUNT) {
            val at = i / (COUNT - 1f) * (scale.size - 1)
            val low = at.toInt().coerceAtMost(scale.size - 2)
            val color = if (i < lit) mix(scale[low], scale[low + 1], at - low) else coming
            val from = i * 360f / COUNT - 90 + GAP
            val block = Path().apply {
                arcTo(oval(.9f), from, 360f / COUNT - 2 * GAP)
                arcTo(oval(.7f), from + 360f / COUNT - 2 * GAP - 1, -(360f / COUNT - 2 * GAP - 2))
                close()
            }
            // The round line around it softens its corners.
            canvas.drawPath(block, stroke(color, r * .05f).apply { style = Paint.Style.FILL_AND_STROKE })
        }
        centre(place.face, place.x, place.y, fonts.outfit(600, -.05f), fonts.outfit(600), r * .84f, letters) { box ->
            hypot(max(place.x - box.left, box.right - place.x), max(place.y - box.top, box.bottom - place.y)) < r * .64f
        }
        place.write()
    }

    private const val COUNT = 12

    /** Half of the space between two blocks, in degrees. */
    private const val GAP = 4.3f
}
