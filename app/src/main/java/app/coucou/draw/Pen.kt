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

/** Some lines of text of the same size. */
class Block(val size: Float, val lines: List<String>, val step: Float) {
    val height = lines.size * size * step
}

/** Texts whose place is known, to be written once the picture is under them. */
class Texts(val top: Float, val write: () -> Unit)

/** Draws a widget of [w] × [h] dp, whatever its size in pixels. This is what all the styles have in common. */
open class Pen(val canvas: Canvas, val w: Float, val h: Float, val fonts: Fonts, textScale: Float = 1f) {

    /** The words go beside the number rather than under it. */
    val wide = w / h > 1.2f
    val tiny = w < 112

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

    /** A light film grain over what is already there: the colours look printed. */
    fun grain(strength: Float) {
        val shader = BitmapShader(GRAIN, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        shader.setLocalMatrix(Matrix().apply { setScale(.6f, .6f) })
        canvas.drawRect(0f, 0f, w, h, ink(shader).apply {
            alpha = (strength * 255).roundToInt()
            xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
        })
    }

    /** Rounds the corners of a picture that fills the whole widget. */
    fun corners() {
        val radius = min(30f, min(w, h) * .24f)
        val outside = Path().apply {
            addRoundRect(0f, 0f, w, h, radius, radius, Path.Direction.CW)
            fillType = Path.FillType.INVERSE_WINDING
        }
        canvas.drawPath(outside, ink(Color.BLACK).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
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

    /** The first of these texts that fits in the box, as big as it can be. If none does, the last one is cut short. */
    fun fit(texts: List<String>, font: Font, largest: Float, width: Float, lines: Int, step: Float = 1.2f): Block {
        for (text in texts) {
            var size = max(largest, SMALLEST)
            while (size >= SMALLEST) {
                val cut = wrap(text, font, width / size)
                if (cut.size <= lines && cut.all { font.width(it) * size <= width }) return Block(size, balance(text, font, width / size, cut.size), step)
                size -= .5f
            }
        }
        val room = width / SMALLEST
        val cut = wrap(texts.last(), font, room)
        val kept = if (cut.size > lines) cut.take(lines - 1) + cut.drop(lines - 1).joinToString(" ") else cut
        return Block(SMALLEST, kept.map { shorten(it, font, room) }, step)
    }

    /**
     * The number at the bottom left, its unit beside it, and the words under them. Without enough room, the unit goes under the
     * number. Everything is written upwards from [bottom], and never higher than [top].
     */
    fun stack(
        face: Face, x: Float, bottom: Float, width: Float, top: Float, color: Int,
        number: Font, unit: Font, words: Font, size: Float, unitPart: Float, small: Float = this.small, lines: Int = if (wide) 3 else 2,
    ): Texts {
        val block = fit(face.captions, words, small, width, lines)
        val floor = bottom - block.height - small * .3f
        val body = number.ink(face.number)
        val deep = number.depth(face.number)
        val unitSize = small * 1.2f
        val above = if (face.before.isEmpty()) 0f else .44f
        val beside = if (face.unit.isEmpty()) 0f else GAP + unit.width(face.unit) * unitPart
        val high = deep - body.top + above
        var big = min(size, (floor - top) / high)
        val fitting = width / (body.width() + beside)
        val under = beside > 0 && (tiny || wide) && fitting < big * .8f
        big = if (under) minOf(big, width / body.width(), (floor - top - unitSize * 1.15f) / high) else min(big, fitting)
        val base = floor - deep * big - if (under) unitSize * 1.15f else 0f
        val roof = base + body.top * big
        val beforeSize = min(small * 1.15f, big * .36f)
        return Texts(if (above == 0f) roof else roof - beforeSize * 1.25f) {
            block(block, x, bottom - block.height, words, color)
            text(face.number, x - body.left * big + small * .05f, base, big, number, color)
            if (under) text(face.unit, x, floor - unitSize * .22f, unitSize, unit, color)
            else text(face.unit, x + (body.width() + GAP) * big, base, big * unitPart, unit, color)
            text(face.before, x, roof - beforeSize * .45f, beforeSize, unit, color)
        }
    }

    /** The number with its unit under it, around a point. */
    fun centre(face: Face, x: Float, y: Float, width: Float, number: Font, unit: Font, largest: Float, color: Int) {
        val body = number.ink(face.number)
        val size = min(largest, width / body.width())
        val unitSize = if (face.unit.isEmpty()) 0f else max(SMALLEST, largest * .27f)
        val beforeSize = if (face.before.isEmpty()) 0f else max(SMALLEST, largest * .25f)
        val top = y - (body.height() * size + unitSize * 1.1f + beforeSize * 1.35f) / 2
        val roof = top + beforeSize * 1.35f
        text(face.before, x, top + beforeSize * .8f, beforeSize, unit, color, Side.MIDDLE)
        text(face.number, x - body.centerX() * size, roof - body.top * size, size, number, color)
        text(face.unit, x, roof + body.height() * size + unitSize * 1.02f, unitSize, unit, color, Side.MIDDLE)
    }

    private companion object {
        /** Between a number and its unit, compared with the size of the number. */
        const val GAP = .14f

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

/** How far a big text goes under its line. The comma of 7,304 does not count, and neither do the round digits, which only just do. */
fun Font.depth(text: String): Float = ink(text.filter(Char::isLetterOrDigit)).bottom.takeIf { it > .04f } ?: 0f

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
