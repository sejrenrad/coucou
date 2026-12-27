package app.coucou

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.coucou.ui.App
import app.coucou.ui.CoucouTheme
import java.time.LocalDate
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(LocalDate.now())

    /** The counter of the widget that was tapped, until the app has opened it. */
    private var tapped by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overWallpaper()
        if (savedInstanceState == null) tapped = intent.getStringExtra(CounterWidget.COUNTER)
        setContent {
            CoucouTheme { App(today, tapped, onOpened = { tapped = null }) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        tapped = intent.getStringExtra(CounterWidget.COUNTER)
    }

    override fun onResume() {
        super.onResume()
        today = LocalDate.now()
        // Drawing many widgets takes a moment.
        thread { CounterWidget.refreshAll(applicationContext) }
    }
}

/** Chooses the counter of one widget. */
class SetupActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overWallpaper()
        val widget = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widget == AppWidgetManager.INVALID_APPWIDGET_ID) return finish()
        val store = Store(this)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget)
        // Leaving without a choice removes a new widget, but not one that already shows a counter.
        setResult(if (store.shownBy(widget) == null) Activity.RESULT_CANCELED else Activity.RESULT_OK, result)
        setContent {
            CoucouTheme {
                App(LocalDate.now(), onChosen = { counter ->
                    store.show(widget, counter.id)
                    CounterWidget.refresh(this, widget)
                    // The others can wait.
                    thread { CounterWidget.refreshAll(applicationContext) }
                    setResult(Activity.RESULT_OK, result)
                    finish()
                })
            }
        }
    }
}

/** The top of the app is a darkened wallpaper: the clock and the icons of the status bar are always white. */
private fun ComponentActivity.overWallpaper() = enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
