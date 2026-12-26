package app.coucou

import android.content.Context
import androidx.core.content.edit
import kotlinx.serialization.json.Json

/** The counters, and which one each widget shows. Everything stays in the private folder of the app. */
class Store(context: Context) {
    private val counters = context.getSharedPreferences("counters", Context.MODE_PRIVATE)
    private val widgets = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    fun all(): List<Counter> = counters.getString("all", null)?.let { json.decodeFromString<List<Counter>>(it) } ?: emptyList()

    fun save(counter: Counter) {
        val all = all()
        write(if (all.any { it.id == counter.id }) all.map { if (it.id == counter.id) counter else it } else all + counter)
    }

    fun delete(counter: Counter) = write(all().filter { it.id != counter.id })

    private fun write(all: List<Counter>) = counters.edit { putString("all", json.encodeToString(all)) }

    /** The counter of a widget, or null if none was chosen or if it was deleted. */
    fun shownBy(widget: Int): Counter? = widgets.getString("$widget", null)?.let { id -> all().find { it.id == id } }

    fun show(widget: Int, counterId: String) = widgets.edit { putString("$widget", counterId) }

    fun forget(widget: Int) = widgets.edit { remove("$widget") }

    companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
