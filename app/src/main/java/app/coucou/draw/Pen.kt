package app.coucou.draw

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import androidx.core.graphics.ColorUtils
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Smaller letters are too hard to read on a home screen. In dp, like everything here. */
const val SMALLEST = 9.5f

enum class Side { LEFT, MIDDLE }

/** Some lines of text of the same size. [width] is the one of the longest. */
class Block(val size: Float, val lines: List<String>, val step: Float, val width: Float) {
    val height = lines.size * size * step
}

/** Texts whose place is known, to be written once the picture is under them. */
class Texts(val top: Float, val write: () -> Unit)

/** Draws a widget of [w] × [h] dp, whatever its size in pixels. This is what all the styles have in common. */
open class Pen(val canvas: Canvas, val w: Float, val h: Float, val fonts: Fonts, textScale: Float = 1f) {

    /** The words go beside the number rather than under it. */
    val wide = w / h > 1.2f
    val tiny = w < 112

    /** There is only room for the words, without a picture beside them. */
    val bare = wide && (w < 130 || h < 75 && w < 200)

    /** The least space around the words. */
    val edge = if (w < 70) 7f else 10f

    /** The most lines that the words can take without making the number too small. */
    val most = if (h < 75 || !wide && !tiny) 2 else 3

    /** The size of everything, compared with a widget of 2 × 2 cells. */
    val u = min(w / 176, h / (if (wide) 118 else 222))

    /** The size of the small letters. */
    val small = (13.5f * sqrt(min(w / 176, h / 150))).coerceIn(10.5f, 19f) * textScale

    private val paint = Paint()

    // ---- Colours

    fun ink(color: Int, alpha: Float = 1f): Paint = paint.apply {
        reset()
        flags = Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG
        this.color = color
        this.alpha = (Color.alpha(color) * alpha).roundToInt()
    }

    fun ink(shader: Shader): Paint = ink(Color.BLACK).apply { this.shader = shader }

    fun stroke(color: Int, width: Float): Paint = ink(color).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    /** For what is drawn straight on the wallpaper. */
    fun Paint.shadow(blur: Float, down: Float, alpha: Float): Paint = apply { setShadowLayer(blur, 0f, down, Color.BLACK.fade(alpha)) }

    /** Erases what is already there instead of covering it. */
    fun Paint.clear(): Paint = apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }

    /** A light film grain over what is already there, or only over a round picture: the colours look printed. */
    fun grain(strength: Float, round: Medal? = null) {
        val shader = BitmapShader(GRAIN, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        shader.setLocalMatrix(Matrix().apply { setScale(.6f, .6f) })
        val paint = ink(shader).apply {
            alpha = (strength * 255).roundToInt()
            xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
        }
        if (round == null) canvas.drawRect(0f, 0f, w, h, paint) else canvas.drawCircle(round.x, round.y, round.radius - .4f, paint)
    }

    /** Keeps only what is drawn inside a shape, or outside it. The edges are smooth, when those of a clip would have steps. */
    open fun cut(shape: Path, inside: Boolean = true, draw: () -> Unit) {
        val layer = canvas.saveLayer(null, null)
        draw()
        val rest = Path(shape).apply { fillType = if (inside) Path.FillType.INVERSE_WINDING else Path.FillType.WINDING }
        canvas.drawPath(rest, ink(Color.BLACK).clear())
        canvas.restoreToCount(layer)
    }

    /** Rounds the corners of a picture that fills the whole widget. */
    fun corners() {
        val radius = min(30f, min(w, h) * .24f)
        val outside = Path().apply {
            addRoundRect(0f, 0f, w, h, radius, radius, Path.Direction.CW)
            fillType = Path.FillType.INVERSE_WINDING
        }
        canvas.drawPath(outside, ink(Color.BLACK).clear())
    }

    // ---- Texts

    /** One line, with its baseline at [y]. */
    open fun text(text: String, x: Float, y: Float, size: Float, font: Font, color: Int, side: Side = Side.LEFT, shadow: Boolean = false) {
        if (text.isEmpty()) return
        val paint = font.dress(ink(color), size)
        if (shadow) paint.shadow(3f, 1f, .5f)
        canvas.drawText(text, if (side == Side.MIDDLE) x - font.width(text) * size / 2 else x, y, paint)
    }

    fun block(block: Block, x: Float, top: Float, font: Font, color: Int, side: Side = Side.LEFT, shadow: Boolean = false) =
        block.lines.forEachIndexed { i, line ->
            text(line, x, top + block.size * (.95f + block.step * i), block.size, font, color, side, shadow)
        }

    /**
     * The first of these texts that fits in the box, as big as it can be: one line less is worth slightly smaller letters.
     * If none fits, the last one is cut short.
     */
    fun fit(texts: List<String>, font: Font, largest: Float, width: Float, lines: Int, step: Float = 1.2f): Block {
        val biggest = max(largest, SMALLEST)
        fun block(size: Float, cut: List<String>) = Block(size, cut, step, (cut.maxOfOrNull(font::width) ?: 0f) * size)
        for (text in texts) {
            val sizes = (1..lines).mapNotNull { largestFor(text, font, biggest, width, it) }
            val size = sizes.firstOrNull { it >= biggest * .88f } ?: sizes.maxOrNull() ?: continue
            return block(size, balance(text, font, width / size, wrap(text, font, width / size).size))
        }
        val room = width / SMALLEST
        val cut = wrap(texts.last(), font, room)
        val kept = if (cut.size > lines) cut.take(lines - 1) + cut.drop(lines - 1).joinToString(" ") else cut
        return block(SMALLEST, kept.map { shorten(it, font, room) })
    }

    private fun largestFor(text: String, font: Font, biggest: Float, width: Float, lines: Int): Float? =
        (generateSequence(biggest) { it - .5f }.takeWhile { it > SMALLEST } + SMALLEST).firstOrNull { size ->
            val cut = wrap(text, font, width / size)
            cut.size <= lines && cut.all { font.width(it) * size <= width }
        }

    /**
     * The number at the bottom left, its unit beside it, and the words under them. Beside a small number the unit could not be
     * read: it goes with the words. Everything is written upwards from [bottom], and never higher than [top].
     */
    fun stack(
        face: Face, x: Float, bottom: Float, width: Float, top: Float, color: Int,
        number: Font, unit: Font, words: Font, size: Float, unitPart: Float, small: Float = this.small,
    ): Texts {
        val body = number.ink(face.number)
        val label = unit.ink(face.unit)
        val deep = number.depth(face.number)
        val gap = small * .3f
        // A 1 is so thin that the same space beside it looks smaller.
        val space = if (face.number.endsWith('1')) .25f else .16f
        val beforeSize = if (face.before.isEmpty()) 0f else small
        fun plan(texts: List<String>, beside: Float): Pair<Block, Float> {
            val block = fit(texts, words, small, width, most)
            val room = bottom - block.height - gap - beforeSize * 1.3f - top
            return block to minOf(size, room / (deep - body.top), width / (body.width() + beside))
        }
        val together = plan(face.sentences, 0f)
        val beside = plan(face.captions, space + label.width() * unitPart)
        val apart = face.unit.isNotEmpty() && beside.second * unitPart >= 11 && beside.second >= together.second * .8f
        val (block, big) = if (apart) beside else together
        val base = bottom - block.height - gap - deep * big
        val roof = base + body.top * big
        return Texts(roof - beforeSize * 1.3f) {
            block(block, x, bottom - block.height, words, color)
            text(face.number, x - body.left * big + small * .05f, base, big, number, color)
            if (apart) text(face.unit, x + (body.width() + space) * big - label.left * big * unitPart, base, big * unitPart, unit, color)
            text(face.before, x, roof - beforeSize * .45f, beforeSize, unit, color)
        }
    }

    /** The number around a point, with its unit under it, as big as [holds] allows: it says whether a box is inside the shape. */
    fun centre(
        face: Face, x: Float, y: Float, number: Font, unit: Font, largest: Float, color: Int, shadow: Boolean = false, holds: (RectF) -> Boolean,
    ) {
        val body = number.ink(face.number)
        val unitSize = if (face.unit.isEmpty()) 0f else max(SMALLEST, largest * .27f)
        val beforeSize = if (face.before.isEmpty()) 0f else max(SMALLEST, largest * .25f)
        var size = largest
        var roof: Float
        do {
            size *= .97f
            roof = y - (body.height() * size + unitSize * 1.1f - beforeSize * 1.35f) / 2
            fun box(text: String, base: Float, letters: Float) = unit.ink(text).let {
                RectF(x - it.width() * letters / 2, base + it.top * letters, x + it.width() * letters / 2, base + it.bottom * letters)
            }
            val inside = holds(RectF(x - body.width() * size / 2, roof, x + body.width() * size / 2, roof + body.height() * size)) &&
                (unitSize == 0f || holds(box(face.unit, roof + body.height() * size + unitSize * 1.02f, unitSize))) &&
                (beforeSize == 0f || holds(box(face.before, roof - beforeSize * .55f, beforeSize)))
        } while (!inside && size > largest * .3f)
        text(face.before, x, roof - beforeSize * .55f, beforeSize, unit, color, Side.MIDDLE, shadow)
        text(face.number, x - body.centerX() * size, roof - body.top * size, size, number, color, shadow = shadow)
        text(face.unit, x, roof + body.height() * size + unitSize * 1.02f, unitSize, unit, color, Side.MIDDLE, shadow)
    }

    private companion object {
        val GRAIN: Bitmap by lazy {
            val dice = Dice(7)
            val pixels = IntArray(160 * 160) {
                val v = ((.5f + (dice.next() + dice.next() + dice.next() - 1.5f) * .6f).coerceIn(0f, 1f) * 255).toInt()
                Color.rgb(v, v, v)
            }
            Bitmap.createBitmap(pixels, 160, 160, Bitmap.Config.ARGB_8888)
        }
    }
}

/** How far a big text goes under its line, because of a J or of a comma. The round digits only just do: they do not count. */
fun Font.depth(text: String): Float = ink(text).bottom.takeIf { it > .04f } ?: 0f

/** Cuts a text into lines of this width. A no-break space is never cut. */
internal fun wrap(text: String, font: Font, width: Float): List<String> {
    val lines = mutableListOf<String>()
    for (word in text.split(' ').filter { it.isNotEmpty() }) {
        val longer = if (lines.isEmpty()) word else "${lines.last()} $word"
        if (lines.isNotEmpty() && font.width(longer) <= width) lines[lines.lastIndex] = longer else lines += word
    }
    return lines
}

/** The same number of lines, but of about the same length: no word is left alone on the last one. */
private fun balance(text: String, font: Font, width: Float, lines: Int): List<String> {
    if (lines < 2) return wrap(text, font, width)
    var low = 0f
    var high = width
    repeat(8) {
        val middle = (low + high) / 2
        val cut = wrap(text, font, middle)
        if (cut.size <= lines && cut.all { font.width(it) <= middle }) high = middle else low = middle
    }
    return wrap(text, font, high)
}

private fun shorten(line: String, font: Font, width: Float): String {
    if (font.width(line) <= width) return line
    var n = line.length
    while (n > 1 && font.width(line.take(n).trimEnd(' ', ',') + "…") > width) n--
    return line.take(n).trimEnd(' ', ',') + "…"
}

// ---- Colours and shapes

fun Int.fade(alpha: Float) = ColorUtils.setAlphaComponent(this, (alpha * 255).roundToInt())

fun mix(a: Int, b: Int, part: Float) = ColorUtils.blendARGB(a, b, part)

/** Opaque colours, written like on the web. */
fun colors(vararg rgb: Int) = IntArray(rgb.size) { rgb[it] or Color.BLACK }

fun linear(x0: Float, y0: Float, x1: Float, y1: Float, vararg stops: Pair<Float, Int>): Shader = LinearGradient(
    x0, y0, x1, y1, IntArray(stops.size) { stops[it].second }, FloatArray(stops.size) { stops[it].first }, Shader.TileMode.CLAMP,
)

fun radial(x: Float, y: Float, radius: Float, vararg stops: Pair<Float, Int>): Shader = RadialGradient(
    x, y, radius, IntArray(stops.size) { stops[it].second }, FloatArray(stops.size) { stops[it].first }, Shader.TileMode.CLAMP,
)

/** Colours that turn clockwise around a point, from this angle: in degrees, and 0 is the top. */
fun sweep(x: Float, y: Float, from: Float, vararg stops: Pair<Float, Int>): Shader =
    SweepGradient(x, y, IntArray(stops.size) { stops[it].second }, FloatArray(stops.size) { stops[it].first })
        .apply { setLocalMatrix(Matrix().apply { setRotate(from - 90, x, y) }) }

/** A shape written like in an SVG file. */
fun shape(svg: String): Path = PathParser().parsePathString(svg).toPath().asAndroidPath()

/** Always the same numbers for the same [seed], between 0 and 1. */
class Dice(private var seed: Int) {
    fun next(): Float {
        seed += 0x6D2B79F5
        var t = (seed xor (seed ushr 15)) * (1 or seed)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL) / 4294967296f
    }

    fun next(until: Int) = (next() * until).toInt().coerceAtMost(until - 1)
}
