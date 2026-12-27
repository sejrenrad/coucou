package app.coucou.draw

import android.graphics.Path
import android.graphics.Region
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** A cut-out shape that opens from its heart. */
object Bloom : Art {
    // Shape, heart, letters.
    private val sets = listOf(
        colors(0xFFC61A, 0xFFDF73, 0x472900),
        colors(0x0E6B4A, 0x1C8F66, 0xF2FFE6),
        colors(0xFF6B47, 0xFF9476, 0x430C03),
        colors(0x3654F4, 0x5F7CFF, 0xFFFFFF),
        colors(0xB4DE55, 0xD0F085, 0x1C3604),
        colors(0xEF97D0, 0xFBC3E6, 0x4A0838),
    )

    /** One for each set, with a radius of 100. */
    private val shapes: List<Path> by lazy {
        listOf(
            petals(8, .085f),
            petals(14, .045f),
            shape("M-86 94V-8A86 86 0 0 1 86 -8V66Q86 94 58 94H-58Q-86 94 -86 66Z"),
            petals(5, .12f),
            shape("M-88 -48Q-88 -88 -48 -88H9A79 79 0 0 1 88 -9V48Q88 88 48 88H-9A79 79 0 0 1 -88 9Z"),
            petals(4, .15f),
        )
    }

    /** The same ones, to know what is inside. */
    private val insides by lazy { shapes.map { path -> Region().apply { setPath(path, Region(-100, -100, 100, 100)) } } }

    /** How much lower the number goes in each shape. */
    private val lower = floatArrayOf(0f, 0f, .05f, .03f, 0f, 0f)

    private fun petals(count: Int, depth: Float) = Path().apply {
        for (i in 0 until 240) {
            val angle = i * PI / 120
            val radius = 100 * (1 - depth + depth * cos(count * angle))
            val x = (radius * sin(angle)).toFloat()
            val y = -(radius * cos(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    override fun swatch(set: Int) = sets[set][0] to sets[set][1]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (color, heart, letters) = sets[set]
        val place = medal(face)
        val r = place.radius
        fun shape(size: Float, paint: android.graphics.Paint) {
            canvas.save()
            canvas.translate(place.x, place.y)
            canvas.scale(size / 100, size / 100)
            canvas.drawPath(shapes[set], paint)
            canvas.restore()
        }
        // The blur of a shadow is measured before the shape is scaled.
        shape(r, ink(color).shadow(400 / r, 150 / r, .3f))
        shape(r * (.5f + .38f * face.progress), ink(heart))
        fun inside(x: Float, y: Float) = insides[set].contains(((x - place.x) * 100 / r).roundToInt(), ((y - place.y) * 100 / r).roundToInt())
        val edge = r * .05f
        centre(place.face, place.x, place.y + r * lower[set], fonts.gabarito(800, -.035f), fonts.gabarito(700), r * 1.06f, letters) { box ->
            listOf(box.left - edge, box.centerX(), box.right + edge).all { x ->
                listOf(box.top - edge, box.centerY(), box.bottom + edge).all { y -> inside(x, y) }
            }
        }
        place.write()
    }
}
