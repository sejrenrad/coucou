package app.coucou.draw

import android.graphics.Color
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Sixty ticks that light up around the number. */
object Dial : Art {
    // Dial, ticks to come, ticks gone, letters.
    private val sets = listOf(
        colors(0xF6F4EE, 0xDDD8CB, 0xF0522B, 0x1D1B17),
        colors(0x17181B, 0x33353B, 0xC9F24B, 0xFFFFFF),
        colors(0x1F4DFF, 0x1238D1, 0xFFFFFF, 0xFFFFFF),
        colors(0xFFC832, 0xE9AC0C, 0x3A1D00, 0x3A1D00),
        colors(0x0F5B43, 0x0A4633, 0x9BF0C4, 0xFFFFFF),
        colors(0xF3B6CB, 0xE594B0, 0x8E0F3C, 0x5E0626),
    )

    override fun swatch(set: Int) = sets[set][0] to sets[set][2]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (dial, coming, gone, letters) = sets[set]
        val place = medal(face)
        val r = place.radius
        canvas.drawCircle(place.x, place.y, r, ink(dial).shadow(4f, 1.5f, .3f))
        val lit = max(1, (60 * face.progress).roundToInt())
        for (i in 0 until 60) {
            val angle = i * PI / 30
            val x = sin(angle).toFloat() * r
            val y = -cos(angle).toFloat() * r
            canvas.drawLine(place.x + x * .79f, place.y + y * .79f, place.x + x * .92f, place.y + y * .92f, stroke(if (i < lit) gone else coming, r * .034f))
        }
        // The letters stay inside the ring.
        centre(place.face, place.x, place.y, fonts.outfit(400, -.05f), fonts.outfit(500), r * .95f, letters) { box ->
            hypot(max(place.x - box.left, box.right - place.x), max(place.y - box.top, box.bottom - place.y)) < r * .745f
        }
        place.write()
    }
}

/** A round picture, what is written inside it, and the words that go with it. */
class Medal(val x: Float, val y: Float, val radius: Float, val face: Face, val write: () -> Unit)

/**
 * Finds the place of a round picture, with the words on the wallpaper: under it, or beside it when the widget is wide.
 *
 * @param edge the room for the shadow
 */
fun Pen.medal(face: Face, edge: Float = 4f, inks: Inks = Inks(Color.WHITE, Color.WHITE)): Medal = medal(face, face.captions, edge, inks).let {
    // In a very small one there is only room for the number: its unit goes with the words, or takes their place, and "almost"
    // is left to screen readers.
    if (it.radius >= 30 || face.unit.isEmpty()) it else medal(face.copy(unit = "", before = ""), face.sentences + face.unit, edge, inks)
}

private fun Pen.medal(face: Face, texts: List<String>, edge: Float, inks: Inks): Medal {
    val words = fonts.figtree(600)
    if (wide) {
        val radius = min(h / 2 - edge, w * .32f)
        val left = 2 * (radius + edge) + 9
        val block = fit(texts, words, small * 1.08f, w - left - 2, 3)
        return Medal(radius + edge, h / 2, radius, face) { block(block, left, (h - block.height) / 2, words, inks.letters, shadow = inks.shadow) }
    }
    val block = fit(texts, words, small, w - 4, if (h / w > 1.2f && h > 75) 2 else 1)
    val gap = 6f
    val radius = min(w / 2 - edge, (h - block.height - gap - edge) / 2)
    val top = (h - 2 * radius - gap - block.height) / 2
    return Medal(w / 2, top + radius, radius, face) { block(block, w / 2, top + 2 * radius + gap, words, inks.letters, Side.MIDDLE, inks.shadow) }
}

/** A part of a ring, from its top, whose colour changes along the way. It has a round start; the end is left to the style. */
fun Pen.arc(x: Float, y: Float, radius: Float, thick: Float, part: Float, first: Int, last: Int) {
    canvas.drawCircle(x, y - radius, thick / 2, ink(first))
    canvas.drawArc(x - radius, y - radius, x + radius, y + radius, -90f, 360 * part, false, stroke(last, thick).apply {
        strokeCap = Paint.Cap.BUTT
        shader = sweep(x, y, 0f, 0f to first, part to last, 1f to last)
    })
}
