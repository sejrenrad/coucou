package app.coucou

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.hypot

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconTest {
    private val icon = Samples.context("en").getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable
    private val oneColor = icon.monochrome!!

    /** The icon is 108 dp wide, and each phone cuts it in its own shape: only a circle of 66 dp in the middle is always in sight. */
    @Test fun `no phone cuts the bird`() {
        val scale = 4
        for (layer in listOf(icon.foreground, oneColor)) {
            val picture = Bitmap.createBitmap(108 * scale, 108 * scale, Bitmap.Config.ARGB_8888)
            Canvas(picture).draw(layer, picture.width)
            var farthest = 0f
            for (y in 0 until picture.height) for (x in 0 until picture.width) if (Color.alpha(picture.getPixel(x, y)) > 60) {
                farthest = maxOf(farthest, hypot(x + .5f - picture.width / 2, y + .5f - picture.height / 2) / scale)
            }
            assertTrue("The drawing goes $farthest dp away from the middle", farthest in 28f..33.2f)
        }
    }

    /** Leaves app/build/pictures/icon.png, to be looked at: on phones that show squares or circles, and with the colours of the wallpaper. */
    @Test fun `the icon on several phones`() {
        val sheet = Bitmap.createBitmap(1500, 340, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.rgb(125, 133, 150))
        var x = 20f
        fun show(size: Int, corner: Float, back: Int? = null, front: Int = 0) {
            canvas.save()
            canvas.translate(x, 20f)
            canvas.clipPath(Path().apply { addRoundRect(0f, 0f, size.toFloat(), size.toFloat(), size * corner, size * corner, Path.Direction.CW) })
            // What is in sight is the middle, 72 dp of the 108.
            canvas.translate(-size / 4f, -size / 4f)
            if (back == null) {
                canvas.draw(icon.background, size * 3 / 2)
                canvas.draw(icon.foreground, size * 3 / 2)
            } else {
                canvas.drawColor(back)
                canvas.draw(oneColor.mutate().apply { setTint(front) }, size * 3 / 2)
            }
            canvas.restore()
            x += size + 20
        }
        show(300, .25f)
        show(300, .5f)
        for (size in listOf(108, 72, 48)) show(size, .5f)
        show(200, .5f, Color.rgb(220, 225, 255), Color.rgb(56, 68, 122))
        show(200, .25f, Color.rgb(42, 49, 82), Color.rgb(197, 207, 255))
        File(System.getProperty("pictures") ?: "build/pictures", "icon.png").apply { parentFile?.mkdirs() }
            .outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun Canvas.draw(layer: Drawable, size: Int) {
        layer.setBounds(0, 0, size, size)
        layer.draw(this)
    }
}
