package app.coucou.draw

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.util.LruCache
import java.util.concurrent.ConcurrentHashMap

/** The typefaces of the widgets. One file holds all the weights, and all the widths, of a typeface. */
class Fonts private constructor(private val assets: AssetManager) {
    private val ready = ConcurrentHashMap<String, Font>()

    val serif get() = font("instrument-serif", spacing = -.035f)
    val serifItalic get() = font("instrument-serif-italic")
    val youngSerif get() = font("young-serif", spacing = -.02f, features = "'lnum'")
    fun figtree(weight: Int, spacing: Float = 0f) = font("figtree", "'wght' $weight", spacing)
    fun outfit(weight: Int, spacing: Float = 0f) = font("outfit", "'wght' $weight", spacing)
    fun jost(weight: Int, spacing: Float = 0f) = font("jost", "'wght' $weight", spacing)
    fun gabarito(weight: Int, spacing: Float = 0f) = font("gabarito", "'wght' $weight", spacing)
    fun anybody(width: Int, weight: Int, spacing: Float = 0f) = font("anybody", "'wdth' $width, 'wght' $weight", spacing)

    private fun font(file: String, axes: String? = null, spacing: Float = 0f, features: String? = null) =
        ready.getOrPut("$file $axes $spacing") {
            val typeface = Typeface.Builder(assets, "fonts/$file.ttf").apply { if (axes != null) setFontVariationSettings(axes) }.build()
            Font(typeface ?: Typeface.DEFAULT, spacing, features)
        }

    companion object {
        @Volatile private var fonts: Fonts? = null

        fun of(context: Context): Fonts = fonts ?: Fonts(context.applicationContext.assets).also { fonts = it }
    }
}

/** A typeface at one weight. All its measures are for letters of size 1. */
class Font(private val typeface: Typeface, private val spacing: Float, private val features: String?) {
    private val ruler = dress(Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG), RULER)
    private val widths = LruCache<String, Float>(500)

    fun dress(paint: Paint, size: Float): Paint = paint.also {
        it.typeface = typeface
        it.textSize = size
        it.letterSpacing = spacing
        it.fontFeatureSettings = features
    }

    @Synchronized
    fun width(text: String): Float = widths[text] ?: (ruler.measureText(text) / RULER).also { widths.put(text, it) }

    /** What the letters really cover, without the margins that a typeface leaves around them. 0 is the start of the line. */
    @Synchronized
    fun ink(text: String): RectF {
        val box = Rect()
        ruler.getTextBounds(text, 0, text.length, box)
        return RectF(box.left / RULER, box.top / RULER, box.right / RULER, box.bottom / RULER)
    }

    private companion object {
        const val RULER = 200f
    }
}
