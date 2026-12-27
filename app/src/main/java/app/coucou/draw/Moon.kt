package app.coucou.draw

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/** From the new moon to the full moon. */
object Moon : Art {
    // In the dark, in the light. Each one is also the colour of the letters on the other.
    private val sets = listOf(
        colors(0x1A2038, 0xF6EBCB),
        colors(0x3A0D1C, 0xFF9273),
        colors(0x111113, 0xFFC83A),
        colors(0x241052, 0xDCC6FF),
        colors(0x0C2E2A, 0xBDF3D0),
        colors(0x102F92, 0xE9F1FF),
    )

    /** Where the craters are, and their size, on a moon with a radius of 1. */
    private val craters = listOf(
        Triple(-.42f, -.5f, .2f), Triple(.3f, -.62f, .13f), Triple(.62f, -.18f, .17f), Triple(-.68f, .08f, .13f), Triple(-.3f, .62f, .22f),
        Triple(.38f, .6f, .15f), Triple(.72f, .32f, .09f), Triple(-.02f, -.82f, .08f), Triple(-.72f, -.28f, .07f), Triple(.08f, .84f, .08f),
    )

    override fun swatch(set: Int) = sets[set][0] to sets[set][1]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (dark, light) = sets[set]
        // Its glow needs more room than a shadow.
        val place = medal(face, 8f)
        val x = place.x
        val y = place.y
        val r = place.radius
        val lit = lit(x, y, r, face.progress.coerceIn(.012f, 1f))
        fun craters(color: Int, alpha: Float) {
            for ((left, top, size) in craters) {
                canvas.drawCircle(x + left * r, y + top * r, size * r, ink(color, alpha))
                canvas.drawCircle(x + (left + .02f) * r, y + (top + .025f) * r, size * r * .8f, ink(color, alpha))
            }
        }
        canvas.drawCircle(x, y, r - .3f, ink(dark).apply { setShadowLayer(4 + 5 * face.progress, 0f, 0f, light.fade(.2f + .35f * face.progress)) })
        craters(mix(dark, light, .5f), .1f)
        canvas.drawPath(lit, ink(light))
        cut(lit) { craters(mix(light, dark, .35f), .2f) }
        grain(.2f, place)
        fun letters(color: Int) = centre(place.face, x, y, fonts.outfit(600, -.05f), fonts.outfit(600), r * .98f, color) { box ->
            hypot(max(x - box.left, box.right - x), max(y - box.top, box.bottom - y)) < r * .84f
        }
        cut(lit, inside = false) { letters(light) }
        cut(lit) { letters(dark) }
        place.write()
    }

    /** The side in the light: half of the disc, with what the shadow leaves or takes. */
    private fun lit(x: Float, y: Float, r: Float, part: Float) = Path().apply {
        val edge = max(.01f, r * abs(1 - 2 * part))
        arcTo(RectF(x - r, y - r, x + r, y + r), -90f, 180f)
        arcTo(RectF(x - edge, y - r, x + edge, y + r), 90f, if (part < .5f) -180f else 180f)
        close()
        transform(Matrix().apply { setRotate(-20f, x, y) })
    }
}
