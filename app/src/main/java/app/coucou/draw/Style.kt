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

    /** Whether a set writes in black straight on the wallpaper. */
    fun black(set: Int) = false
}

enum class Family(@StringRes val label: Int) {
    /** They fill the widget. */
    PICTURES(R.string.family_pictures),

    /** Round ones, with the words on the wallpaper. */
    DIALS(R.string.family_dials),

    /** Straight on the wallpaper. */
    LINES(R.string.family_lines),
}

/** The names are saved on the phone: renaming one loses the counters that use it. Those of a family are side by side in the editor. */
enum class Style(@StringRes val label: Int, val family: Family, private val art: Art) : Art by art {
    HORIZON(R.string.style_horizon, Family.PICTURES, Horizon),
    HALO(R.string.style_halo, Family.PICTURES, Halo),
    MOSAIC(R.string.style_mosaic, Family.PICTURES, Mosaic),
    TIDE(R.string.style_tide, Family.PICTURES, Tide),
    BEADS(R.string.style_beads, Family.PICTURES, Beads),
    ECLIPSE(R.string.style_eclipse, Family.PICTURES, Eclipse),
    MATRIX(R.string.style_matrix, Family.PICTURES, DotMatrix),
    CIRCLE(R.string.style_circle, Family.DIALS, Circle),
    DIAL(R.string.style_dial, Family.DIALS, Dial),
    RING(R.string.style_ring, Family.DIALS, Ring),
    RADAR(R.string.style_radar, Family.DIALS, Radar),
    MOON(R.string.style_moon, Family.DIALS, Moon),
    BUBBLE(R.string.style_bubble, Family.DIALS, Bubble),
    HAND(R.string.style_hand, Family.DIALS, Hand),
    SEGMENTS(R.string.style_segments, Family.DIALS, Segments),
    BLOOM(R.string.style_bloom, Family.DIALS, Bloom),
    LINE(R.string.style_line, Family.LINES, Line),
    CRESCENDO(R.string.style_crescendo, Family.LINES, Crescendo),
    OUTLINE(R.string.style_outline, Family.LINES, Outline),
    WAVE(R.string.style_wave, Family.LINES, Wave),
    RULER(R.string.style_ruler, Family.LINES, Ruler),
    ORBIT(R.string.style_orbit, Family.LINES, Orbit),
    ECHO(R.string.style_echo, Family.LINES, Echo),
    MARGIN(R.string.style_margin, Family.LINES, Margin),
    FRAME(R.string.style_frame, Family.LINES, Frame);

    /** The set of a counter that comes to this style. Most wallpapers would hide black letters: they are only for those who chose them. */
    fun colorsFor(chosen: Int, inBlack: Boolean = false) = if (black(chosen) && !inBlack) 0 else chosen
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
