package app.coucou.ui

import android.view.View
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import app.coucou.Counter
import app.coucou.CounterWidget
import app.coucou.Store
import app.coucou.face
import java.time.LocalDate

/** Survives a rotation of the phone. An empty text stands for no counter. */
private val CounterSaver = Saver<Counter?, String>(
    save = { if (it == null) "" else Store.json.encodeToString(it) },
    restore = { if (it.isEmpty()) null else Store.json.decodeFromString<Counter>(it) },
)

/**
 * The whole app: the board of counters, or the editor of one of them.
 *
 * @param tapped the counter to open, when the app is opened from a widget
 * @param onChosen set when the app is opened to choose what a widget shows
 */
@Composable
fun App(today: LocalDate, tapped: String? = null, onOpened: () -> Unit = {}, onChosen: ((Counter) -> Unit)? = null) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var counters by remember { mutableStateOf(store.all()) }
    var editing by rememberSaveable(stateSaver = CounterSaver) { mutableStateOf<Counter?>(null) }

    LaunchedEffect(tapped) {
        if (tapped != null) {
            store.all().find { it.id == tapped }?.let { editing = it }
            onOpened()
        }
    }

    fun changed() {
        counters = store.all()
        CounterWidget.refreshAll(context)
    }

    val counter = editing
    if (counter == null) {
        Board(
            counters, today,
            choosing = onChosen != null,
            onOpen = { if (onChosen != null) onChosen(it) else editing = it },
            onNew = { kind -> editing = Counter(kind = kind, day = today.toEpochDay()) },
        )
    } else {
        BackHandler { editing = null }
        Editor(
            counter, today,
            isNew = counters.none { it.id == counter.id },
            choosing = onChosen != null,
            onChange = { editing = it },
            onSave = {
                store.save(counter)
                changed()
                onChosen?.invoke(counter)
            },
            onDelete = {
                store.delete(counter)
                changed()
                editing = null
            },
            onClose = { editing = null },
        )
    }
}

/** The real widget, drawn at the size of this box. */
@Composable
fun WidgetFace(counter: Counter, today: LocalDate, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val context = LocalContext.current
        val views = remember(context, counter, today, maxWidth, maxHeight) {
            face(context, counter, today, maxWidth.value, maxHeight.value)
        }
        AndroidView(
            factory = { FrameLayout(it).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS } },
            update = { box ->
                box.removeAllViews()
                box.addView(views.apply(box.context, box))
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
