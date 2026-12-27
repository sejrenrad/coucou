package app.coucou.draw

import kotlin.math.roundToInt

/** Letters that get bolder every day. */
object Crescendo : Thin() {
    override fun Pen.draw(face: Face, inks: Inks) {
        val number = fonts.outfit(100 + 20 * (40 * face.progress).roundToInt(), -.045f)
        val words = fonts.outfit(300 + 100 * (3 * face.progress).roundToInt())
        val spot = place(face, inks, words, number.ink(face.number), 190 * u)
        text(face.number, spot.x, spot.y, spot.scale, number, inks.accent, shadow = inks.shadow)
    }
}
