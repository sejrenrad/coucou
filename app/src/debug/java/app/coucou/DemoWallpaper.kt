package app.coucou

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import app.coucou.draw.colors
import app.coucou.draw.linear

/** Gives the emulator a quiet wallpaper, for the screenshots: adb shell am broadcast -n app.coucou/.DemoWallpaper */
class DemoWallpaper : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val (night, dusk, dawn) = colors(0x22304E, 0x75607C, 0xD99A80)
        val picture = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        Canvas(picture).drawPaint(Paint(Paint.DITHER_FLAG).apply { shader = linear(0f, 0f, 420f, 2400f, 0f to night, .58f to dusk, 1f to dawn) })
        WallpaperManager.getInstance(context).setBitmap(picture)
    }
}
