package app.coucou.draw

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.StringRes
import app.coucou.R
import kotlin.math.roundToInt

/** How many sets of colours each style has. */
const val SETS = 6

/** The size of a widget of 2 × 2 cells on most phones, in dp. */
const val WIDTH = 176f
const val HEIGHT = 222f

/** One way of drawing a counter. Each has its own way of showing that the day is coming. */
interface Art {
    fun draw(pen: Pen, face: Face, set: Int)

    /** Two colours that stand for a set in the app. */
    fun swatch(set: Int): Pair<Int, Int>
}

/** The names are saved on the phone: renaming one loses the counters that use it. A new counter takes the next style in this order. */
enum class Style(@StringRes val label: Int, private val art: Art) : Art by art {
    HORIZON(R.string.style_horizon, Horizon),
    HALO(R.string.style_halo, Halo),
    MOSAIC(R.string.style_mosaic, Mosaic),
    TIDE(R.string.style_tide, Tide),
    BEADS(R.string.style_beads, Beads),
    ECLIPSE(R.string.style_eclipse, Eclipse),
    DIAL(R.string.style_dial, Dial),
    MATRIX(R.string.style_matrix, DotMatrix),
    BLOOM(R.string.style_bloom, Bloom),
    LINE(R.string.style_line, Line),
}

/** The picture of a widget of [width] × [height] dp, with [scale] pixels for each dp. */
fun picture(context: Context, face: Face, style: Style, set: Int, width: Float, height: Float, scale: Float): Bitmap {
    val bitmap = Bitmap.createBitmap((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(bitmap.width / width, bitmap.height / height)
    // Those who need bigger letters get them, as far as a widget has room for them.
    val letters = context.resources.configuration.fontScale.coerceIn(1f, 1.3f)
    style.draw(Pen(canvas, width, height, Fonts.of(context), letters), face, set.coerceIn(0, SETS - 1))
    return bitmap
}
