package app.coucou

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import app.coucou.draw.HEIGHT
import app.coucou.draw.Style
import app.coucou.draw.WIDTH
import app.coucou.draw.picture
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min
import kotlin.math.sqrt

class CounterWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            NEW_DAY, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> refreshAll(context)
            // The launcher has just placed the widget asked for by pin().
            PINNED -> {
                val widget = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                val counter = intent.getStringExtra(COUNTER)
                if (widget != AppWidgetManager.INVALID_APPWIDGET_ID && counter != null) {
                    Store(context).show(widget, counter)
                    refresh(context, widget)
                }
            }
        }
    }

    // Also called after a restart of the phone, which forgets the alarms.
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refreshAll(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = refresh(context, id)

    override fun onDeleted(context: Context, ids: IntArray) = Store(context).let { store -> ids.forEach(store::forget) }

    companion object {
        const val COUNTER = "counter"
        private const val NEW_DAY = "app.coucou.NEW_DAY"
        private const val PINNED = "app.coucou.PINNED"

        fun refreshAll(context: Context) {
            val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, CounterWidget::class.java))
            ids.forEach { refresh(context, it) }
            if (ids.isNotEmpty()) wakeAtMidnight(context)
        }

        fun refresh(context: Context, widget: Int) {
            val manager = AppWidgetManager.getInstance(context)
            val counter = Store(context).shownBy(widget)
            val open = if (counter != null) {
                Intent(context, MainActivity::class.java).putExtra(COUNTER, counter.id)
            } else {
                Intent(context, SetupActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget)
            }
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val tap = PendingIntent.getActivity(context, widget, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val options = manager.getAppWidgetOptions(widget)
            fun dp(option: String, otherwise: Float) = options.getInt(option).takeIf { it > 0 }?.toFloat() ?: otherwise
            fun sized(size: Pair<Float, Float>) = views(context, counter, LocalDate.now(), size.first, size.second)
                .apply { setOnClickPendingIntent(android.R.id.background, tap) }
            // The size of a widget changes when the home screen turns with the phone.
            val upright = dp(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, WIDTH) to dp(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, HEIGHT)
            val lying = dp(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, WIDTH) to dp(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, HEIGHT)
            manager.updateAppWidget(widget, if (lying == upright) sized(upright) else RemoteViews(sized(lying), sized(upright)))
        }

        /** Asks the launcher to place a widget with this counter. False if this launcher cannot. */
        fun pin(context: Context, counter: Counter): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val placed = Intent(context, CounterWidget::class.java).setAction(PINNED).putExtra(COUNTER, counter.id)
            // Mutable: Android adds the number of the new widget to it.
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            // The launcher shows this widget when it asks for a confirmation.
            val preview = Bundle().apply {
                putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, views(context, counter, LocalDate.now(), WIDTH, HEIGHT))
            }
            return manager.requestPinAppWidget(
                ComponentName(context, CounterWidget::class.java), preview,
                PendingIntent.getBroadcast(context, counter.id.hashCode(), placed, flags),
            )
        }

        /** Not an exact alarm, and it does not wake a sleeping phone: the widget only has to be right when someone looks. */
        private fun wakeAtMidnight(context: Context) {
            val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val intent = Intent(context, CounterWidget::class.java).setAction(NEW_DAY)
            context.getSystemService(AlarmManager::class.java).setWindow(
                AlarmManager.RTC, midnight + 500, 10 * 60_000L,
                PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
        }
    }
}

/** A widget of this size, in dp: one picture, and its words for screen readers. */
private fun views(context: Context, counter: Counter?, today: LocalDate, width: Float, height: Float): RemoteViews {
    val words = Words(context)
    val face = if (counter == null) words.emptyFace() else words.face(counter, today)
    // Android refuses widgets whose pictures take more memory than one and a half times the screen.
    val screen = context.resources.displayMetrics
    val scale = min(screen.density, sqrt(screen.widthPixels * screen.heightPixels * .5f / (width * height)))
    return RemoteViews(context.packageName, R.layout.widget).apply {
        setImageViewBitmap(
            android.R.id.background,
            picture(context, face, counter?.style ?: Style.HALO, counter?.colors ?: 3, width, height, scale),
        )
        setContentDescription(android.R.id.background, face.spoken)
    }
}
