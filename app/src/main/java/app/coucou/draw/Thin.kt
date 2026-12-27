package app.coucou.draw

import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.max

/** The colours of what is drawn straight on the wallpaper. */
class Inks(val letters: Int, val accent: Int) {
    /** White letters keep a shadow, in case the wallpaper is light. */
    val shadow = letters == Color.WHITE

    fun shade(paint: Paint): Paint = paint.apply { if (shadow) setShadowLayer(2f, 0f, 1f, Color.BLACK.fade(.35f)) }
}

/** What is drawn straight on the wallpaper, with nothing behind it. */
abstract class Thin : Art {
    // Letters, second colour. The fourth set is for light wallpapers.
    protected open val sets = listOf(
        colors(0xFFFFFF, 0xFFFFFF),
        colors(0xFFFFFF, 0xFFB347),
        colors(0xFFFFFF, 0x7DF0C8),
        colors(0x101114, 0x101114),
        colors(0xFFFFFF, 0xFF8FB8),
        colors(0xFFFFFF, 0x9DB8FF),
    )

    final override fun swatch(set: Int) = sets[set][0] to sets[set][1]

    final override fun black(set: Int) = sets[set][0] != Color.WHITE

    final override fun draw(pen: Pen, face: Face, set: Int) = pen.draw(face, Inks(sets[set][0], sets[set][1]))

    protected abstract fun Pen.draw(face: Face, inks: Inks)

    protected val Pen.margin get() = max(5f, 7 * u)

    /** Where the origin of a picture goes, and its scale. For a number: the start of its line, and the size of its letters. */
    protected class Spot(val x: Float, val y: Float, val scale: Float)

    /** A low widget has one line of words, and a narrow one has three, when the number still has enough room. */
    private val Pen.lines get() = if (wide && h < 140) 1 else if (tiny && h > 95) 3 else 2

    /**
     * Writes the words, and finds the place of the number: as big as it can be above them, or beside them in a long and low widget.
     *
     * @param shape what the number covers, or another picture instead of it, before it is scaled
     * @param around the room for what is drawn around it, whatever its scale
     * @param below the height of what is drawn under it
     * @param space above the words
     */
    protected fun Pen.place(
        face: Face, inks: Inks, words: Font, shape: RectF, largest: Float,
        around: Float = 0f, below: Float = 0f, space: Float = 7 * u, side: Side = Side.LEFT,
    ): Spot {
        val middle = side == Side.MIDDLE
        val flat = w / h > 2.4f
        val long = w - 2 * margin
        val gap = max(9f, 12 * u)
        val largestWords = small * if (tiny) 1f else 1.1f
        val beforeSize = if (face.before.isEmpty()) 0f else small * 1.2f
        val above = beforeSize * 1.3f
        val under = if (flat) null else fit(face.sentences, words, largestWords, long, lines)
        val low = below + if (under == null) 0f else space + under.height
        val scale = minOf(
            ((if (flat) long * .5f else long) - 2 * around) / shape.width(),
            (h - 2 * margin - above - low - 2 * around) / shape.height(),
            largest,
        )
        val width = shape.width() * scale + 2 * around
        val height = shape.height() * scale + 2 * around
        val top = (h - above - height - low) / 2 + above
        val block = under ?: fit(face.sentences, words, largestWords, long - width - gap, most)
        val left = if (!middle) margin else if (flat) max(margin, (w - width - gap - block.width) / 2) else (w - width) / 2
        text(face.before, if (middle) left + width / 2 else left, top - beforeSize * .45f, beforeSize, words, inks.letters, side, inks.shadow)
        if (flat) block(block, left + width + gap, top + (height - block.height) / 2, words, inks.letters, shadow = inks.shadow)
        else block(block, if (middle) w / 2 else left, top + height + below + space, words, inks.letters, side, inks.shadow)
        return Spot(left + around - shape.left * scale, top + around - shape.top * scale, scale)
    }

    /** The heights of what is written: its top, the bottom of the number and of its unit, and the bottom of the words. */
    protected class Column(val top: Float, val floor: Float, val bottom: Float)

    /**
     * Writes everything in the middle of the height. The unit has larger letters than the words: it is under the number, or beside it
     * if the widget is wide.
     *
     * @param space between the number and the words, for what the style draws there
     * @param ends the least room above and under all this
     */
    protected fun Pen.column(
        face: Face, inks: Inks, number: Font, unit: Font, words: Font, unitSize: Float, largest: Float, space: Float,
        left: Float = margin, right: Float = margin, ends: Float = margin, side: Side = Side.LEFT,
    ): Column {
        val middle = side == Side.MIDDLE
        val x = if (middle) w / 2 else left
        val long = w - left - right
        val block = fit(face.captions, words, small * 1.12f, long, lines)
        val body = number.ink(face.number)
        val label = unit.ink(face.unit)
        val before = if (face.before.isEmpty()) 0f else unitSize * 1.25f
        val beside = if (wide && face.unit.isNotEmpty()) (label.width() + .45f) * unitSize else 0f
        val under = if (wide || face.unit.isEmpty()) 0f else unitSize * 1.35f
        val low = under + space + block.height
        val size = minOf((long - beside) / body.width(), (h - 2 * ends - before - low) / body.height(), largest)
        // Few letters go down to the end of the last line.
        val top = (h - before - body.height() * size - low + block.size * .2f) / 2
        val roof = top + before
        val floor = roof + body.height() * size
        val base = roof - body.top * size
        val start = if (middle) (w - body.width() * size - beside) / 2 else left
        text(face.before, x, roof - unitSize * .42f, unitSize, unit, inks.letters, side, inks.shadow)
        text(face.number, start - body.left * size, base, size, number, inks.letters, shadow = inks.shadow)
        if (wide) text(face.unit, start + body.width() * size + unitSize * (.45f - label.left), base, unitSize, unit, inks.letters, shadow = inks.shadow)
        else text(face.unit, x, floor + unitSize * 1.15f, unitSize, unit, inks.letters, side, inks.shadow)
        block(block, x, floor + under + space, words, inks.letters, side, inks.shadow)
        return Column(top, floor + under, floor + low)
    }
}
