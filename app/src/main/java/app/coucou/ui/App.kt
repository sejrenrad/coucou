package app.coucou.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import app.coucou.Counter
import app.coucou.CounterWidget
import app.coucou.Store
import app.coucou.draw.Face
import app.coucou.draw.HEIGHT
import app.coucou.draw.Style
import app.coucou.draw.WIDTH
import app.coucou.draw.picture
import app.coucou.newCounter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.concurrent.thread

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
        thread { CounterWidget.refreshAll(context.applicationContext) }
    }

    val counter = editing
    Box(Modifier.fillMaxSize().background(Shade)) {
        if (counter == null) {
            Board(
                counters, today,
                choosing = onChosen != null,
                onOpen = { if (onChosen != null) onChosen(it) else editing = it },
                onNew = { kind -> editing = newCounter(kind, today, counters.size) },
            )
        } else {
            BackHandler { editing = null }
            key(counter.id) {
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
    }
}

/** Over the wallpaper, so that the white words of the app can be read on any of them. */
private val Shade = Brush.verticalGradient(0f to Color.Black.copy(alpha = .55f), .3f to Color.Black.copy(alpha = .22f), 1f to Color.Black.copy(alpha = .3f))

/** The picture of a widget of 2 × 2 cells, drawn by the same code as on the home screen. */
@Composable
fun Picture(face: Face, style: Style, colors: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    BoxWithConstraints(modifier.aspectRatio(WIDTH / HEIGHT)) {
        val pixels = constraints.maxWidth
        // The last picture stays until the next one is ready.
        val picture by produceState<ImageBitmap?>(null, context, face, style, colors, pixels) {
            value = withContext(Dispatchers.Default) { picture(context, face, style, colors, WIDTH, HEIGHT, pixels / WIDTH).asImageBitmap() }
        }
        picture?.let { Image(it, contentDescription = null, Modifier.fillMaxSize()) }
    }
}
