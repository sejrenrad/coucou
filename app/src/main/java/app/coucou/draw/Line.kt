package app.coucou.draw

import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

/** Thin letters straight on the wallpaper, and a line that gets longer. */
object Line : Art {
    // Letters, line.
    private val sets = listOf(
        colors(0xFFFFFF, 0xFFFFFF),
        colors(0xFFFFFF, 0xFFB347),
        colors(0xFFFFFF, 0x7DF0C8),
        colors(0x101114, 0x101114),
        colors(0xFFFFFF, 0xFF8FB8),
        colors(0xFFFFFF, 0x9DB8FF),
    )

    override fun swatch(set: Int) = sets[set][0] to sets[set][1]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val (letters, line) = sets[set]
        // White letters keep a shadow, in case the wallpaper is light.
        val white = letters == Color.WHITE
        val number = fonts.outfit(200, -.055f)
        val light = fonts.outfit(300)
        val words = fonts.outfit(400)
        val margin = max(5f, 7 * u)
        val long = w - 2 * margin
        val unitSize = (18 * u).coerceIn(12f, 30f)
        val block = fit(face.captions, words, small * 1.12f, long, if (wide && h < 140) 1 else 2)
        val body = number.ink(face.number)
        val label = light.ink(face.unit)
        val before = if (face.before.isEmpty()) 0f else unitSize * 1.25f
        val beside = if (wide && face.unit.isNotEmpty()) (label.width() + .45f) * unitSize else 0f
        val under = if (wide || face.unit.isEmpty()) 0f else unitSize * 1.35f
        val gap = 14 * min(u, 1.3f)
        val size = minOf(
            (long - beside) / body.width(),
            (h - 2 * margin - before - under - gap - block.height) / body.height(),
            (if (wide) 200 else 122) * u,
        )
        val roof = (h - before - body.height() * size - under - gap - block.height) / 2 + before
        val floor = roof + body.height() * size
        val base = roof - body.top * size
        text(face.before, margin, roof - unitSize * .42f, unitSize, light, letters, shadow = white)
        text(face.number, margin - body.left * size, base, size, number, letters, shadow = white)
        if (wide) text(face.unit, margin + body.width() * size + unitSize * (.45f - label.left), base, unitSize, light, letters, shadow = white)
        else text(face.unit, margin, floor + unitSize * 1.15f, unitSize, light, letters, shadow = white)

        val y = floor + under + gap * .62f
        fun bar(length: Float, thick: Float, color: Int, alpha: Float) = canvas.drawRoundRect(
            margin, y - thick / 2, margin + length, y + thick / 2, thick / 2, thick / 2,
            ink(color, alpha).apply { if (white) shadow(2f, 1f, .3f) },
        )
        bar(long, 1.5f, letters, .45f)
        bar(max(3f, long * face.progress), 3f, line, 1f)
        block(block, margin, floor + under + gap, words, letters, shadow = white)
    }
}
