package app.coucou.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.coucou.Counter
import app.coucou.Kind
import app.coucou.R
import app.coucou.Words
import app.coucou.Writing
import app.coucou.draw.Style
import java.time.LocalDate

@StringRes
fun Kind.title() = when (this) {
    Kind.UNTIL -> R.string.kind_until
    Kind.SINCE -> R.string.kind_since
    Kind.MILESTONE -> R.string.kind_milestone
}

/** All the counters, as they look on the home screen. */
@Composable
fun Board(counters: List<Counter>, today: LocalDate, choosing: Boolean, onOpen: (Counter) -> Unit, onNew: (Kind) -> Unit) {
    var settings by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(if (choosing) R.string.choose_counter else R.string.app_name)
    if (counters.isEmpty()) {
        Empty(today, onNew, Modifier.fillMaxSize()) { Header(title, choosing) { settings = true } }
    } else {
        val direction = LocalLayoutDirection.current
        val edges = WindowInsets.safeDrawing.asPaddingValues()
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    16.dp + edges.calculateLeftPadding(direction), edges.calculateTopPadding(),
                    16.dp + edges.calculateRightPadding(direction),
                    // Room for the button.
                    96.dp + edges.calculateBottomPadding(),
                ),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { Header(title, choosing) { settings = true } }
                items(counters, key = { it.id }) { counter ->
                    val context = LocalContext.current
                    val face = remember(context, counter, today) { Words(context).face(counter, today) }
                    Picture(
                        face, counter.style, counter.colors,
                        Modifier.clip(RoundedCornerShape(28.dp)).semantics { contentDescription = face.spoken }.clickable { onOpen(counter) },
                    )
                }
            }
            // Round, and in this corner: most widgets have no words there.
            FloatingActionButton(
                onClick = { onNew(Kind.UNTIL) },
                Modifier.align(Alignment.BottomEnd).padding(end = edges.calculateEndPadding(direction), bottom = edges.calculateBottomPadding())
                    .padding(20.dp).size(64.dp),
                shape = CircleShape,
                containerColor = Color.White,
                contentColor = Color(0xFF17181C),
            ) { Icon(painterResource(R.drawable.ic_add), stringResource(R.string.new_counter), Modifier.size(28.dp)) }
        }
    }
    if (settings) SettingsDialog { settings = false }
}

@Composable
private fun Header(title: String, choosing: Boolean, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(4.dp, 12.dp, 0.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).semantics { heading() }, color = Color.White, style = titleStyle())
        if (!choosing) IconButton(onClick = onSettings) {
            Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings), tint = Color.White)
        }
    }
}

/** The first thing one sees: what the widgets can look like, and the three ways to count. */
@Composable
private fun Empty(today: LocalDate, onNew: (Kind) -> Unit, modifier: Modifier, header: @Composable () -> Unit) {
    val context = LocalContext.current
    val hint = stringResource(R.string.words_until_hint)
    val place = stringResource(R.string.sample_since)
    val wedding = stringResource(R.string.words_since_hint)
    val samples = remember(context, today) {
        val words = Words(context)
        listOf(
            Counter("1", Kind.UNTIL, today.plusDays(12).toEpochDay(), hint, from = today.minusDays(28).toEpochDay()),
            Counter("2", Kind.SINCE, today.minusYears(8).toEpochDay(), place, writing = Writing.FULL),
            Counter("3", Kind.MILESTONE, today.plusDays(1).minusYears(20).toEpochDay(), wedding),
        ).associate { it.kind to words.face(it, today) }
    }
    Panes(
        modifier,
        stage = {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                header()
                Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-18).dp), verticalAlignment = Alignment.CenterVertically) {
                        Picture(samples.getValue(Kind.UNTIL), Style.HORIZON, 0, Modifier.weight(1f, fill = false).rotate(-7f))
                        Picture(samples.getValue(Kind.MILESTONE), Style.HALO, 3, Modifier.weight(1.12f, fill = false).zIndex(1f))
                        // A round one: its words are not under the one in the middle.
                        Picture(samples.getValue(Kind.SINCE), Style.BLOOM, 4, Modifier.weight(1f, fill = false).rotate(7f))
                    }
                }
            }
        },
        sheet = {
            Text(stringResource(R.string.empty_title), Modifier.semantics { heading() }, style = titleStyle())
            Text(stringResource(R.string.empty_text), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kind.entries.forEach { kind ->
                    Field(onClick = { onNew(kind) }) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(kind.title()), style = MaterialTheme.typography.titleMedium)
                            Text(samples.getValue(kind).spoken, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                        Icon(painterResource(R.drawable.ic_next), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
    )
}

@Composable
private fun SettingsDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Older versions of Android have one language for all the apps.
                if (Build.VERSION.SDK_INT >= 33) {
                    Field(onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                        }
                    }) { Text(stringResource(R.string.change_language), Modifier.weight(1f)) }
                }
                Field(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sejrenrad.github.io/coucou/"))) }
                }) { Text(stringResource(R.string.website), Modifier.weight(1f)) }
                Text(stringResource(R.string.version, version), Modifier.padding(top = 8.dp))
                Text(stringResource(R.string.fonts), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.ok)) } },
    )
}
