package app.coucou

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import app.coucou.draw.Face
import app.coucou.draw.Family
import app.coucou.draw.Font
import app.coucou.draw.Fonts
import app.coucou.draw.HEIGHT
import app.coucou.draw.Pen
import app.coucou.draw.SETS
import app.coucou.draw.Side
import app.coucou.draw.Style
import app.coucou.draw.WIDTH
import app.coucou.draw.colors
import app.coucou.draw.medal
import app.coucou.draw.picture
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Draws every style, at every size, with everything a widget can say. The pictures are left in app/build/pictures, to be looked at,
 * and the rules that make them easy to read are checked here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PicturesTest {
    private val context = Samples.context("en")
    private val fonts = Fonts.of(context)

    /** From one cell to the whole screen, on phones with small and large cells. */
    private val sizes = listOf(
        WIDTH to HEIGHT, 176f to 103f, 80f to 103f, 130f to 140f, 368f to 222f, 272f to 222f, 368f to 103f, 160f to 160f, 330f to 330f,
        57f to 88f, 110f to 60f, 250f to 60f, 80f to 222f, 368f to 480f,
    )

    /** What was written, and where, in dp. [kept] says which pixels of it stay, when the letters change colour along a curve. */
    private class Written(
        val text: String, val box: RectF, val shown: RectF, val size: Float, val color: Int, val onWallpaper: Boolean, val kept: (Int, Int) -> Boolean,
    )

    /** Remembers the texts, and writes them or not. */
    private class Proof(canvas: Canvas, w: Float, h: Float, fonts: Fonts, val silent: Boolean) : Pen(canvas, w, h, fonts) {
        val texts = mutableListOf<Written>()
        private var kept: (Int, Int) -> Boolean = { _, _ -> true }

        override fun cut(shape: Path, inside: Boolean, draw: () -> Unit) {
            val region = Region().apply { setPath(shape, Region(0, 0, w.toInt(), h.toInt())) }
            val before = kept
            kept = { x, y -> before(x, y) && region.contains(x, y) == inside }
            super.cut(shape, inside, draw)
            kept = before
        }

        @Suppress("DEPRECATION")
        override fun text(text: String, x: Float, y: Float, size: Float, font: Font, color: Int, side: Side, shadow: Boolean) {
            if (!silent) super.text(text, x, y, size, font, color, side, shadow)
            if (text.isBlank()) return
            val ink = font.ink(text)
            val start = if (side == Side.MIDDLE) x - font.width(text) * size / 2 else x
            val box = RectF(start + ink.left * size, y + ink.top * size, start + ink.right * size, y + ink.bottom * size)
            val shown = RectF(Rect().also { canvas.getClipBounds(it) })
            canvas.matrix.run { mapRect(box); mapRect(shown) }
            texts += Written(text, box, shown, size, color, shadow, kept)
        }
    }

    private fun proof(style: Style, set: Int, face: Face, w: Float, h: Float, silent: Boolean = false): Pair<Proof, Bitmap> {
        val bitmap = Bitmap.createBitmap(w.toInt(), h.toInt(), Bitmap.Config.ARGB_8888)
        val pen = Proof(Canvas(bitmap), w, h, fonts, silent)
        style.draw(pen, face, set)
        return pen to bitmap
    }

    private fun report(name: String, problems: List<String>) {
        if (problems.isEmpty()) return
        file("problems-$name.txt").writeText(problems.joinToString("\n"))
        fail("${problems.size} problems:\n" + problems.take(40).joinToString("\n"))
    }

    private fun file(name: String) = File(System.getProperty("pictures") ?: "build/pictures", name).apply { parentFile!!.mkdirs() }

    @Test fun `every text is inside its widget, and no two of them touch`() {
        val problems = mutableListOf<String>()
        for (language in listOf("en", "fr")) for ((id, face) in Samples.faces(language)) for (style in Style.entries) for ((w, h) in sizes) {
            // The shapes of this style leave different rooms.
            for (set in if (style == Style.BLOOM) 0 until SETS else 0..0) {
                val where = "$style $set, ${w.toInt()}×${h.toInt()}, $id in $language"
                val texts = proof(style, set, face, w, h).first.texts.distinctBy { it.text to it.box.toShortString() }
                val corner = if (style.family != Family.PICTURES) 0f else min(30f, min(w, h) * .24f)
                for (t in texts) {
                    val b = t.box
                    if (b.left < -.5f || b.top < -.5f || b.right > w + .5f || b.bottom > h + .5f) problems += "$where: “${t.text}” sticks out, ${b.toShortString()}"
                    for (x in listOf(b.left, b.right)) for (y in listOf(b.top, b.bottom)) {
                        val dx = max(corner - x, x - (w - corner))
                        val dy = max(corner - y, y - (h - corner))
                        if (dx > 0 && dy > 0 && hypot(dx, dy) > corner + .5f) problems += "$where: “${t.text}” is cut by a corner"
                    }
                }
                for (i in texts.indices) for (j in 0 until i) {
                    val a = RectF(texts[i].box).apply { inset(.4f, .4f) }
                    val b = RectF(texts[j].box).apply { inset(.4f, .4f) }
                    if (RectF.intersects(a, b)) problems += "$where: “${texts[j].text}” touches “${texts[i].text}”"
                }
            }
        }
        report("places", problems)
    }

    @Test fun `what is written in a round picture stays inside it`() {
        val problems = mutableListOf<String>()
        for (language in listOf("en", "fr")) for ((id, face) in Samples.faces(language)) for (style in Style.entries.filter { it.family == Family.DIALS }) for ((w, h) in sizes + (46f to 56f)) {
            val pen = proof(style, 0, face, w, h, silent = true).first
            // The glow of the moon takes more room than the shadow of the others.
            val round = if (style == Style.MOON) pen.medal(face, 8f) else pen.medal(face)
            for (t in pen.texts) if (
                hypot(t.box.centerX() - round.x, t.box.centerY() - round.y) < round.radius && max(round.x - t.box.left, t.box.right - round.x) > round.radius
            ) {
                problems += "$style, ${w.toInt()}×${h.toInt()}, $id in $language: “${t.text}” is ${t.box.width().toInt()} dp wide, and the shape ${(2 * round.radius).toInt()}"
            }
        }
        report("round", problems)
    }

    @Test fun `at the usual sizes nothing is cut short, and the number is what one sees first`() {
        val problems = mutableListOf<String>()
        for (language in listOf("en", "fr")) for ((id, face) in Samples.faces(language)) for (style in Style.entries) for ((w, h) in sizes.take(9)) {
            val where = "$style, ${w.toInt()}×${h.toInt()}, $id in $language"
            val texts = proof(style, 0, face, w, h).first.texts
            if (id != "sea" && w > 100 && texts.any { "…" in it.text }) problems += "$where: ${texts.map { it.text }}"
            // The panel of lights draws its number without letters.
            if (style == Style.MATRIX) continue
            val number = texts.filter { it.text == face.number }.maxOfOrNull { it.box.height() } ?: 0f
            val others = texts.filter { it.text != face.number }.maxOfOrNull { it.box.height() } ?: 0f
            if (number < 1.15f * others) problems += "$where: the number is $number dp high, and the words $others dp"
        }
        report("sizes", problems)
    }

    @Test fun `the words can be read on every set of colours`() {
        val problems = mutableListOf<String>()
        val faces = Samples.faces("en").filterKeys { it in listOf("cat", "wedding") }.values
        // Those who choose a style without any background see whether their wallpaper is dark or light.
        for (style in Style.entries.filter { it.family != Family.LINES } - Style.CIRCLE) for (set in 0 until SETS) for (progress in listOf(0f, .35f, .7f, 1f)) for (face in faces)
        // In the landscapes, what is behind the words changes with the size.
        for ((w, h) in if (style == Style.HORIZON) sizes else listOf(sizes[0], sizes[2], sizes[4])) {
            val (pen, picture) = proof(style, set, face.copy(progress = progress), w, h, silent = true)
            for (t in pen.texts) {
                // Without the last pixel on each side: what is averaged under it is not behind the text any more.
                val box = RectF(t.box).apply { inset(1f, 1f) }
                if (t.onWallpaper || !box.intersect(t.shown) || box.width() < 2 || box.height() < 2) continue
                val contrasts = mutableListOf<Double>()
                for (y in box.top.toInt() until box.bottom.toInt() step 2) for (x in box.left.toInt() until box.right.toInt() step 2) {
                    if (x < 1 || y < 1 || x >= picture.width - 1 || y >= picture.height - 1) continue
                    // Not on the edge between the two colours either.
                    if (!t.kept(x, y) || !t.kept(x - 2, y) || !t.kept(x + 2, y) || !t.kept(x, y - 2) || !t.kept(x, y + 2)) continue
                    // The grain changes each pixel: this is the average of nine.
                    var r = 0; var g = 0; var b = 0
                    for (i in -1..1) for (j in -1..1) picture.getPixel(x + i, y + j).let { r += Color.red(it); g += Color.green(it); b += Color.blue(it) }
                    contrasts += ColorUtils.calculateContrast(t.color, Color.rgb(r / 9, g / 9, b / 9))
                }
                if (contrasts.isEmpty()) continue
                // Almost everywhere behind the text, not only on average.
                val contrast = contrasts.sorted()[contrasts.size / 10]
                val needed = if (t.size >= 18.5f) 3.0 else 4.5
                if (contrast < needed) problems += "$style $set, ${w.toInt()}×${h.toInt()}, progress $progress: “${t.text}” has a contrast of %.1f".format(contrast)
            }
        }
        report("contrasts", problems)
    }

    // ---- For the website and the READMEs: tools/site.sh takes these pictures

    @Test fun `strips of a whole wait, in every style`() {
        val left = listOf(30L, 26L, 22L, 18L, 14L, 11L, 8L, 5L, 3L, 1L, 0L)
        val sets = mapOf(
            Style.TIDE to 1, Style.MATRIX to 2, Style.DIAL to 3, Style.MOON to 3, Style.BLOOM to 5,
            Style.LINE to 1, Style.OUTLINE to 1, Style.WAVE to 2, Style.RULER to 1, Style.ORBIT to 1, Style.ECHO to 5, Style.MARGIN to 4, Style.FRAME to 2,
        )
        // Two empty pixels on each side: when a browser shows one day, nothing of the others may appear.
        val scale = 1.5f
        val step = WIDTH * scale + 4
        for ((language, words) in listOf("en" to "the holidays", "fr" to "les vacances")) for (style in Style.entries) {
            val context = Samples.context(language)
            val strip = Bitmap.createBitmap((step * left.size).toInt(), (HEIGHT * scale).toInt(), Bitmap.Config.ARGB_8888)
            left.forEachIndexed { i, days ->
                val day = Samples.today.toEpochDay() + days
                val face = Words(context).face(Counter("site", day = day, words = words, from = day - 30), Samples.today)
                Canvas(strip).drawBitmap(picture(context, face, style, sets[style] ?: 0, WIDTH, HEIGHT, scale), i * step + 2, 0f, null)
            }
            save(strip, "site/strips/$language/${style.name.lowercase()}")
        }
    }

    @Test fun `all the styles together`() {
        for (language in listOf("en", "fr")) {
            val faces = Samples.faces(language)
            fun item(style: Style, set: Int, id: String, progress: Float? = null) =
                Item(style, set, faces.getValue(id).let { if (progress == null) it else it.copy(progress = progress) }, WIDTH, HEIGHT)
            sheet(
                "site/styles-$language", language, 5 * 192 + 16, listOf(
                    listOf(
                        item(Style.HORIZON, 0, "holidays"), item(Style.CIRCLE, 0, "smoking", .7f), item(Style.HALO, 3, "wedding"),
                        item(Style.OUTLINE, 1, "holidays", .62f), item(Style.RING, 0, "unnamed", .75f),
                    ),
                    listOf(
                        item(Style.MOON, 3, "cat", .6f), item(Style.TIDE, 1, "smoking"), item(Style.ORBIT, 1, "house", .42f),
                        item(Style.MOSAIC, 1, "house", .7f), item(Style.RADAR, 0, "holidays", .8f),
                    ),
                    listOf(
                        item(Style.WAVE, 2, "christmas", .6f), item(Style.SEGMENTS, 0, "unnamed", .75f), item(Style.BEADS, 0, "holidays"),
                        item(Style.FRAME, 2, "holidays", .68f), item(Style.HAND, 0, "holidays", .15f),
                    ),
                    listOf(
                        item(Style.ECLIPSE, 0, "cat", .55f), item(Style.CRESCENDO, 0, "holidays", .85f), item(Style.BUBBLE, 0, "holidays", .6f),
                        item(Style.MATRIX, 2, "holidays"), item(Style.RULER, 1, "smoking", .55f),
                    ),
                    listOf(
                        item(Style.BLOOM, 5, "almost"), item(Style.LINE, 1, "christmas", .4f), item(Style.DIAL, 3, "smoking"),
                        item(Style.ECHO, 5, "months", .8f), item(Style.MARGIN, 4, "house", .5f),
                    ),
                ),
                // The sunrise of the website.
                colors(0x262A5A, 0x74386F, 0xB84D3D),
            )
        }
    }

    private fun save(picture: Bitmap, name: String) {
        file("$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    // ---- To be looked at

    private class Item(val style: Style, val set: Int, val face: Face, val w: Float, val h: Float)

    /** Several widgets on a wallpaper. */
    private fun sheet(name: String, language: String, width: Int, rows: List<List<Item>>, wallpaper: IntArray = colors(0x3A5472, 0x8D6F7C)) {
        val gap = 16f
        val scale = 1.5f
        val height = rows.sumOf { row -> (row.maxOf { it.h } + gap).toDouble() }.toFloat() + gap
        val sheet = Bitmap.createBitmap((width * scale).toInt(), (height * scale).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.scale(scale, scale)
        val back = LinearGradient(0f, 0f, width * .4f, height, wallpaper, null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height, 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = back })
        var y = gap
        for (row in rows) {
            var x = gap
            for (item in row) {
                val picture = picture(Samples.context(language), item.face, item.style, item.set, item.w, item.h, scale)
                canvas.drawBitmap(picture, null, RectF(x, y, x + item.w, y + item.h), Paint(Paint.FILTER_BITMAP_FLAG))
                x += item.w + gap
            }
            y += row.maxOf { it.h } + gap
        }
        save(sheet, name)
    }

    @Test fun `sheets of everything a widget can say`() {
        for (language in listOf("en", "fr")) {
            val faces = Samples.faces(language).values.toList()
            Style.entries.chunked(5).forEachIndexed { part, styles ->
                sheet("faces-$language-${part + 1}", language, 2320, styles.map { style -> faces.mapIndexed { i, face -> Item(style, i % SETS, face, WIDTH, HEIGHT) } })
            }
        }
    }

    @Test fun `sheets of all the sizes`() {
        val faces = Samples.faces("fr")
        fun row(style: Style, vararg items: Pair<String, Pair<Float, Float>>) =
            items.mapIndexed { i, (id, size) -> Item(style, (i + style.ordinal) % SETS, faces.getValue(id), size.first, size.second) }
        Style.entries.chunked(2).forEachIndexed { part, styles ->
            sheet("sizes-${part + 1}", "fr", 1230, styles.flatMap { style ->
                val low = 176f to 103f
                val cell = 80f to 103f
                listOf(
                    row(style, "wedding" to low, "christmas" to low, "house" to low, "holidays" to low, "cat" to low, "today" to low),
                    row(style, "wedding" to cell, "christmas" to cell, "house" to cell, "holidays" to cell, "cat" to cell, "today" to cell, "sea" to cell, "half" to (57f to 88f), "christmas" to (110f to 60f), "cat" to (250f to 60f)),
                    row(style, "christmas" to (368f to 222f), "cat" to (272f to 222f), "holidays" to (368f to 103f), "wedding" to (130f to 140f)),
                    row(style, "sea" to (368f to 103f), "holidays" to (160f to 160f), "smoking" to (330f to 330f), "house" to (80f to 222f)),
                )
            })
        }
    }

    @Test fun `sheet of all the colours`() {
        val faces = Samples.faces("en").values.toList()
        for ((part, styles) in Style.entries.chunked(5).withIndex()) {
            sheet("colours-${part + 1}", "en", 6 * 192 + 16, styles.map { style ->
                (0 until SETS).map { set -> Item(style, set, faces[set].copy(progress = (set + 1) / 7f), WIDTH, HEIGHT) }
            })
        }
    }
}
