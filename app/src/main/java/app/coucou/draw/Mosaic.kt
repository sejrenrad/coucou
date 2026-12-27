package app.coucou.draw

import android.graphics.Path
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Geometric tiles that take their colours one by one. */
object Mosaic : Art {
    // Four colours for the tiles, the first one also for the letters, then the background.
    private val sets = listOf(
        colors(0xF3EDE2, 0xE8452C, 0x1D4FB8, 0xF6B92B, 0x15171C),
        colors(0xF6EFE6, 0x2C8A60, 0xF59BBB, 0xF7CC45, 0x0E2E22),
        colors(0xFFF3E6, 0x1793BC, 0xF56A4C, 0xF9C66F, 0x0D2B40),
        colors(0xECE9FF, 0x4D55F5, 0xFF7D8C, 0xFFD166, 0x14163A),
        colors(0xF4F1EA, 0xB23A62, 0xF08A4B, 0xC8D6A0, 0x2A1420),
        colors(0xF2F2F2, 0x5A5A5A, 0xA9A9A9, 0xFF4B26, 0x0E0E0E),
    )

    /** On a tile of 100 × 100. */
    private val motifs: List<Path> by lazy {
        listOf(
            "M0 0A100 100 0 0 1 100 100L0 100Z",
            "M14 50A36 36 0 1 1 86 50A36 36 0 1 1 14 50Z",
            "M0 0H100A50 50 0 0 1 0 0ZM0 50H100A50 50 0 0 1 0 50Z",
            "M0 0A100 100 0 0 1 100 100A100 100 0 0 1 0 0Z",
            "M0 0H100L0 100Z",
            "M0 100A100 100 0 0 1 100 0V33A67 67 0 0 0 33 100ZM64 100A36 36 0 0 1 100 64V100Z",
            "M0 0H50A50 50 0 0 1 0 50ZM100 100H50A50 50 0 0 1 100 50Z",
        ).map(::shape)
    }

    override fun swatch(set: Int) = sets[set][1] to sets[set][3]

    override fun draw(pen: Pen, face: Face, set: Int) = with(pen) {
        val palette = sets[set]
        val light = palette[0]
        val back = palette[4]
        val margin = (14 * u).coerceIn(edge, 32f)
        fun written(width: Float, top: Float) = stack(
            face, margin, h - margin + 1, width, top, light,
            number = fonts.jost(600, -.04f), unit = fonts.jost(500), words = fonts.jost(500),
            size = if (wide) 61 * u else 58 * u, unitPart = .36f, small = small * 1.08f,
        )

        val columns: Int
        val rows: Int
        val side: Float
        // Where the first row begins: above the widget when only a part of it can be seen.
        var top = 0f
        val texts: Texts
        if (bare) {
            texts = written(w - 2 * margin, margin * .8f)
            columns = 0
            rows = 0
            side = 0f
        } else if (wide) {
            rows = if (h > 170) 4 else 3
            side = h / rows
            columns = max(1, (w * .44f / side).roundToInt())
            texts = written(w - columns * side - margin * 1.8f, margin * .8f)
        } else {
            texts = written(w - 2 * margin, h * .26f)
            columns = if (tiny) 3 else 4
            side = w / columns
            val room = texts.top - margin * .7f
            rows = max(1, ceil(room / side - .3f).toInt())
            top = min(0f, room - rows * side)
        }

        val dice = Dice(face.seed)
        val turns = FloatArray(columns * rows) { dice.next() }
        val lit = turns.indices.sortedBy { turns[it] }.take(max(1, (turns.size * face.progress).roundToInt())).toSet()
        canvas.drawColor(back)
        var last = -1
        for (i in turns.indices) {
            // Never the same motif twice in a row.
            val motif = dice.next(motifs.size).let { if (it == last) (it + 3) % motifs.size else it }
            last = motif
            val turned = dice.next(4) * 90f
            val under = dice.next(4)
            val over = (under + 1 + dice.next(3)) % 4
            canvas.save()
            canvas.translate(w - (columns - i % columns) * side, top + i / columns * side)
            canvas.scale(side / 100, side / 100)
            // A little larger than its place: no thin line between two tiles.
            canvas.drawRect(0f, 0f, 100.6f, 100.6f, ink(if (i in lit) palette[under] else mix(back, light, .075f)))
            canvas.rotate(turned, 50f, 50f)
            canvas.drawPath(motifs[motif], ink(if (i in lit) palette[over] else mix(back, light, .19f)))
            canvas.restore()
        }
        texts.write()
        corners()
    }
}
