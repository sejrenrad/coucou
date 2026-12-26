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
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.ZoneId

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
            // The size of the widget when the phone is upright, in dp.
            val size = manager.getAppWidgetOptions(widget)
            val width = size.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: 150
            val height = size.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 80
            val open = if (counter != null) {
                Intent(context, MainActivity::class.java).putExtra(COUNTER, counter.id)
            } else {
                Intent(context, SetupActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget)
            }
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val views = face(context, counter, LocalDate.now(), width.toFloat(), height.toFloat())
            views.setOnClickPendingIntent(
                R.id.widget,
                PendingIntent.getActivity(context, widget, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            manager.updateAppWidget(widget, views)
        }

        /** Asks the launcher to place a widget with this counter. False if this launcher cannot. */
        fun pin(context: Context, counter: Counter): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val placed = Intent(context, CounterWidget::class.java).setAction(PINNED).putExtra(COUNTER, counter.id)
            // Mutable: Android adds the number of the new widget to it.
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            return manager.requestPinAppWidget(
                ComponentName(context, CounterWidget::class.java), null,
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

private val BIG = intArrayOf(R.id.big1, R.id.big2, R.id.big3)
private val SMALL = intArrayOf(R.id.small1, R.id.small2, R.id.small3)

/** Draws a widget of this size, in dp. The app shows the same views, so what you see there is what you get. */
fun face(context: Context, counter: Counter?, today: LocalDate, width: Float, height: Float): RemoteViews {
    // The margins and the shares of the height are those of the two layouts.
    val narrow = width < 100
    val tight = narrow || height < 70
    val margin = if (tight) 16 else 20
    val share = if (tight) .45f else .6f
    val views = RemoteViews(context.packageName, if (tight) R.layout.widget_tight else R.layout.widget)
    val tint = counter?.tint ?: Tint.COWSLIP
    val phrase = counter?.let { Words(context).phrase(it, today, narrow) }
        ?: Phrase(context.getString(R.string.app_name), context.getString(R.string.widget_empty))
    val inside = width - margin
    val high = height - margin
    views.setInt(R.id.back, "setColorFilter", tint.back)
    views.write(BIG, fit(phrase.big, inside, high * share, 96f), tint.text)
    views.write(SMALL, fit(phrase.small, inside, high * (1 - share), 18f), tint.text)
    return views
}

/** One text view for each number of lines, because old versions of Android cannot change that from here. */
private fun RemoteViews.write(ids: IntArray, lines: List<String>, color: Int) = ids.forEachIndexed { i, id ->
    val used = i == lines.size - 1
    setViewVisibility(id, if (used) View.VISIBLE else View.GONE)
    setTextViewText(id, if (used) lines.joinToString("\n") else "")
    setTextColor(id, color)
}
