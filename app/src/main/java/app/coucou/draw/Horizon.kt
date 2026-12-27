package app.coucou.draw

import android.graphics.Color
import android.graphics.Path
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** The sun rises over a small landscape. */
object Horizon : Art {

    private class Scene(
        /** From top to bottom. */
        val sky: IntArray,
        val sun: Int,
        val glow: Int,
        val letters: Int,
        val swatch: Pair<Int, Int>,
        /** Where the sun comes out, compared with the height of the widget. */
        val ground: Float = .7f,
        /** What is in front of the sky. Everything is [k] times the size it has in a widget of 2 × 2 cells. */
        val land: Pen.(k: Float, dice: Dice, sun: Float) -> Unit,
    )

    private val scenes = listOf(
        Scene(colors(0xFBAE62, 0xFF9678, 0xEF7090), rgb(0xFFF4D0), rgb(0xFFDF9A), rgb(0x43102F), rgb(0xFF9678) to rgb(0x7E2D68)) { k, dice, _ -> dawn(k, dice) },
        Scene(colors(0x0A1238, 0x1D3370, 0x6283BF), rgb(0xF6F2DF), rgb(0xA9C1F0), Color.WHITE, rgb(0x1D3370) to rgb(0xF0F4FC)) { k, dice, _ -> snow(k, dice) },
        Scene(colors(0x86C8EA, 0xBFE3EA, 0xF6F0CB), rgb(0xFFF9DF), rgb(0xFFF3B8), rgb(0x0F3648), rgb(0x86C8EA) to rgb(0x2F7A52)) { k, dice, _ -> countryside(k, dice) },
        Scene(colors(0x5FC0DB, 0xA2DCE0, 0xFDE6B4), rgb(0xFFF9E2), rgb(0xFFF0BC), rgb(0x06304A), rgb(0x6FC8DD) to rgb(0x0C5F86), .67f) { k, dice, sun -> sea(k, dice, sun) },
        Scene(colors(0x12343D, 0x2A6C69, 0xB8D3A0), rgb(0xFBF3CB), rgb(0xE7EDB0), Color.WHITE, rgb(0x4C9183) to rgb(0x0B2E30)) { k, dice, _ -> forest(k, dice) },
        Scene(colors(0x33256B, 0x84458C, 0xF09A7C), rgb(0xFFEBC9), rgb(0xFFC79A), Color.WHITE, rgb(0xE58A80) to rgb(0x33256B)) { k, dice, _ -> dusk(k, dice) },
    )

    override fun swatch(set: Int) = scenes[set].swatch

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val scene = scenes[set]
        val letters = scene.letters
        val k = min(w / 176, h / 190).coerceIn(.5f, 2.4f)
        val margin = (15 * min(w / 176, h / (if (wide) 110 else 200))).coerceIn(11f, 34f)
        val number = fonts.youngSerif
        val words = fonts.figtree(700)
        val sun = (15 * k).coerceIn(8f, 30f)
        val sunX = w - margin - sun - 3 * k
        val room = if (tiny) w - 2 * margin else if (wide) w * .62f - margin else sunX - sun - margin - 9 * k

        val block = fit(face.sentences, words, small, room, if (tiny) 2 else 3)
        val beforeSize = if (face.before.isEmpty()) 0f else small
        val body = number.ink(face.number)
        val roof = margin + beforeSize * 1.35f
        val share = if (wide) .92f else if (tiny) .74f else .62f
        val size = minOf(
            60 * min(w / 176, h / (if (wide) 112 else 190)),
            room / body.width(),
            (h * share - roof - 5 * k - block.height) / body.height(),
        )
        val floor = roof + body.height() * size + 5 * k

        // In a small widget the sun stays under the words.
        val low = h * scene.ground - sun * .15f
        val high = if (tiny) min(low, floor + block.height + sun + 3) else margin + sun + k
        val sunY = low + (high - low) * face.progress
        val (top, middle, bottom) = scene.sky
        canvas.drawPaint(ink(linear(0f, 0f, 0f, h, 0f to top, .45f to middle, .8f to bottom)))
        canvas.drawCircle(
            sunX, sunY, sun * 3.6f,
            ink(radial(sunX, sunY, sun * 3.6f, 0f to scene.glow.fade(.75f), .35f to scene.glow.fade(.3f), 1f to scene.glow.fade(0f))),
        )
        canvas.drawCircle(sunX, sunY, sun, ink(scene.sun))
        scene.land(this, k, Dice(face.seed * 7 + set), sunX)
        // In a wide widget the words are over the land: a mist comes from the left.
        if (wide) canvas.drawPaint(ink(linear(0f, 0f, w, 0f, 0f to middle.fade(.86f), .5f to middle.fade(.66f), .82f to middle.fade(0f))))
        grain(.16f)
        text(face.before, margin, margin + beforeSize * .8f, beforeSize, words, letters)
        text(face.number, margin - body.left * size, roof - body.top * size, size, number, letters)
        block(block, margin, floor, words, letters)
        corners()
    }

    // ---- The landscapes

    private fun Pen.dawn(k: Float, dice: Dice) {
        fill(peaks(dice, h * .66f, h * .16f, 46 * k), h * .53f, 0xCF5583, 0xDC7683)
        fill(peaks(dice, h * .76f, h * .15f, 46 * k), h * .64f, 0x8E3570, 0xB04A78)
        if (!wide && !tiny) for ((x, y, size) in listOf(Triple(0f, 0f, 1f), Triple(13f, -6f, .8f), Triple(22f, -3f, .7f))) {
            figure(w * .4f + x * k, h * .55f + y * k, k * size) { drawPath(BIRD, stroke(rgb(0x4A1A4E), 1.5f / size)) }
        }
        fill(hills(dice, h * .87f, h * .045f, 170 * k), h * .78f, 0x5A2158, 0x6E2B62)
        fill(hills(dice, h * .97f, h * .03f, 170 * k), h * .91f, 0x34123F, 0x3E174A)
    }

    private fun Pen.snow(k: Float, dice: Dice) {
        stars(dice, 900f, .58f, k)
        fill(peaks(dice, h * .7f, h * .19f, 50 * k), h * .55f, 0x7E9BD0, 0xA9BFE4)
        fill(hills(dice, h * .8f, h * .035f, 190 * k), h * .73f, 0xC2D2EE, 0xD9E4F6)
        fir(w - 62 * k, h * .86f, 22 * k, 0x4C6EA9)
        fir(w - 22 * k, h * .87f, 34 * k, 0x2B4C88)
        fir(w - 44 * k, h * .9f, 42 * k, 0x1B3567)
        fill(hills(dice, h * .91f, h * .025f, 210 * k), 0f, 0xF5F8FE, 0xF5F8FE)
    }

    private fun Pen.countryside(k: Float, dice: Dice) {
        fill(hills(dice, h * .68f, h * .044f, 180 * k), h * .6f, 0x7DB389, 0x8FC08E)
        fill(hills(dice, h * .78f, h * .044f, 180 * k), h * .7f, 0x4F9767, 0x5FA76E)
        fill(hills(dice, h * .855f, h * .03f, 230 * k), 0f, 0x2F7A52, 0x2F7A52)
        figure(w - 48 * k, h * .86f, k) {
            val red = rgb(0xC04A34)
            drawPath(WALLS, ink(rgb(0xFFF7E8)))
            drawRect(7f, -33f, 12f, -23f, ink(red))
            drawPath(ROOF, stroke(red, 5f))
            drawPath(DOOR, ink(red))
            for (x in floatArrayOf(-11.5f, 6.5f)) drawRoundRect(x, -13f, x + 5, -8f, 1f, 1f, ink(rgb(0xFFC94D)))
            for ((x, radius) in listOf(26f to 15f, -30f to 11f, 38f to 9f)) drawCircle(x, -radius * .55f, radius, ink(rgb(0x1F5F40)))
        }
        fill(hills(dice, h * .93f, h * .022f, 200 * k), 0f, 0x1E5A3D, 0x1E5A3D)
    }

    private fun Pen.sea(k: Float, dice: Dice, sun: Float) {
        val y = h * .67f
        canvas.drawRect(0f, y, w, h, ink(linear(0f, y, 0f, h, 0f to rgb(0x1B8FB3), 1f to rgb(0x0A4E74))))
        for (i in 0 until 6) {
            val long = (24 - i * 2.6f) * k * (.7f + dice.next() * .5f)
            val x = sun - long / 2 + (dice.next() - .5f) * 6 * k
            val top = y + (5 + i * 7.5f) * k
            canvas.drawRoundRect(x, top, x + long, top + 1.8f * k, k, k, ink(rgb(0xFFF3C8), .75f - i * .09f))
        }
        figure(if (wide) w * .73f else w * .36f, y + 13 * k, k) {
            drawPath(MAINSAIL, ink(Color.WHITE))
            drawPath(JIB, ink(rgb(0xFFE3D3)))
            drawPath(HULL, ink(rgb(0xE4553A)))
        }
        canvas.drawPath(hills(dice, h * .9f, h * .014f, 60 * k), ink(rgb(0x0C6E93), .75f))
        fill(hills(dice, h * .95f, h * .014f, 74 * k), 0f, 0x083F61, 0x083F61)
    }

    private fun Pen.forest(k: Float, dice: Dice) {
        for ((base, tree, color) in listOf(Triple(.7f, 20, 0x6FA58C), Triple(.78f, 28, 0x3F7F70), Triple(.88f, 38, 0x1E5450), Triple(1f, 52, 0x0B2E30))) {
            fill(hills(dice, h * base, h * .02f, 170 * k), 0f, color, color)
            var x = -6 * k
            while (x < w + 10 * k) {
                val size = tree * k * (.65f + dice.next() * .6f)
                // A clearing in front, to see further.
                if (base < 1 || x < w * .2f || x > w * .55f) fir(x, h * base + 4 * k, size, color)
                x += tree * k * (.34f + dice.next() * .42f)
            }
        }
    }

    private fun Pen.dusk(k: Float, dice: Dice) {
        stars(dice, 2600f, .38f, k)
        fill(hills(dice, h * .72f, h * .06f, 170 * k), h * .62f, 0xA2568F, 0xC7748D)
        fill(hills(dice, h * .8f, h * .048f, 170 * k), h * .72f, 0x6C3576, 0x8A4680)
        val night = ink(rgb(0x241239))
        val y = h * .885f
        canvas.drawPath(Path().apply { moveTo(0f, h); lineTo(0f, y + 6 * k); quadTo(w / 2, y - 3 * k, w, y); lineTo(w, h); close() }, night)
        figure(w - 44 * k, y + 3 * k, k) {
            drawPath(CAT, ink(rgb(0x241239)))
            drawPath(TAIL, stroke(rgb(0x241239), 3.6f))
        }
    }

    private fun Pen.stars(dice: Dice, spread: Float, sky: Float, k: Float) = repeat((w * h / spread).roundToInt()) {
        canvas.drawCircle(dice.next() * w, dice.next() * h * sky, (.5f + dice.next() * .8f) * sqrt(k), ink(Color.WHITE, .35f + dice.next() * .6f))
    }

    private fun Pen.fir(x: Float, y: Float, size: Float, color: Int) = figure(x, y, size) { drawPath(FIR, ink(rgb(color))) }

    /** Draws something small with its foot on this point. */
    private fun Pen.figure(x: Float, y: Float, size: Float, draw: android.graphics.Canvas.() -> Unit) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(size, size)
        canvas.draw()
        canvas.restore()
    }

    private fun Pen.fill(land: Path, top: Float, light: Int, deep: Int) =
        canvas.drawPath(land, ink(linear(0f, top, 0f, h, 0f to rgb(light), 1f to rgb(deep))))

    private fun Pen.hills(dice: Dice, base: Float, high: Float, wave: Float) = Path().apply {
        val turn = 2 * PI.toFloat() / wave
        val (a, b, c) = List(3) { dice.next() * 9 }
        moveTo(0f, h)
        var x = 0f
        while (x <= w + 3) {
            lineTo(x, base - high * (.6f * sin(x * turn + a) + .28f * sin(x * turn * 2.1f + b) + .12f * sin(x * turn * 4.3f + c)))
            x += 3
        }
        lineTo(x, h)
        close()
    }

    private fun Pen.peaks(dice: Dice, base: Float, high: Float, step: Float) = Path().apply {
        moveTo(0f, h)
        lineTo(0f, base - high * dice.next() * .5f)
        var x = 0f
        var up = true
        while (x < w) {
            x += step * (.55f + dice.next() * .7f)
            lineTo(x, base - high * if (up) .6f + dice.next() * .5f else dice.next() * .22f)
            up = !up
        }
        lineTo(x, h)
        close()
    }

    private fun rgb(color: Int) = color or Color.BLACK

    private val BIRD by lazy { shape("M0 0q3.2 -3.4 5 0q1.8 -3.4 5 0") }
    private val FIR by lazy { shape("M0 -1L.2 -.62H.11L.29 -.3H.16L.37 0H-.37L-.16 -.3H-.29L-.11 -.62H-.2Z") }
    private val WALLS by lazy { shape("M-15 0V-17L0 -29L15 -17V0Z") }
    private val ROOF by lazy { shape("M-19.5 -14.5L0 -31L19.5 -14.5") }
    private val DOOR by lazy { shape("M-4 0V-9A4 4 0 0 1 4 -9V0Z") }
    private val MAINSAIL by lazy { shape("M1 -6V-38C12 -30 18 -18 18 -6Z") }
    private val JIB by lazy { shape("M-2 -6V-31C-9 -24 -13 -15 -13 -6Z") }
    private val HULL by lazy { shape("M-18 -3H22C20 4 15 7 9 7H-6C-12 7 -16 3 -18 -3Z") }
    private val CAT by lazy {
        shape("M-11 0C-14 -13 -9 -23 -3 -26C-6 -29 -7 -33 -6.5 -40L-1 -36.5C.5 -37 3.5 -37 5 -36.5L10.5 -40C11 -33 10 -29 7 -26C13 -22 16 -12 14 0Z")
    }
    private val TAIL by lazy { shape("M12 -2C22 -1 27 -8 25 -16C24 -20 19 -20 19.5 -16.5") }
}
