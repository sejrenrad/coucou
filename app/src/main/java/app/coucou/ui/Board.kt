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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.coucou.Counter
import app.coucou.Kind
import app.coucou.R
import app.coucou.Words
import java.time.LocalDate

@StringRes
fun Kind.title() = when (this) {
    Kind.UNTIL -> R.string.kind_until
    Kind.SINCE -> R.string.kind_since
    Kind.MILESTONE -> R.string.kind_milestone
}

@StringRes
fun Kind.example() = when (this) {
    Kind.UNTIL -> R.string.kind_until_example
    Kind.SINCE -> R.string.kind_since_example
    Kind.MILESTONE -> R.string.kind_milestone_example
}

/** All the counters, looking like their widgets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Board(counters: List<Counter>, today: LocalDate, choosing: Boolean, onOpen: (Counter) -> Unit, onNew: (Kind) -> Unit) {
    var settings by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (choosing) R.string.choose_counter else R.string.app_name)) },
                actions = {
                    if (!choosing) IconButton(onClick = { settings = true }) {
                        Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings))
                    }
                },
            )
        },
        floatingActionButton = {
            if (counters.isNotEmpty()) ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.new_counter)) },
                icon = { Icon(painterResource(R.drawable.ic_add), null) },
                onClick = { onNew(Kind.UNTIL) },
            )
        },
    ) { inside ->
        if (counters.isEmpty()) {
            Empty(onNew, Modifier.padding(inside))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                modifier = Modifier.fillMaxSize().padding(inside),
                // Room at the bottom for the button.
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(counters, key = { it.id }) { Tile(it, today) { onOpen(it) } }
            }
        }
    }
    if (settings) SettingsDialog { settings = false }
}

@Composable
private fun Tile(counter: Counter, today: LocalDate, onClick: () -> Unit) {
    val context = LocalContext.current
    val spoken = remember(context, counter, today) { Words(context).phrase(counter, today).spoken }
    Box(Modifier.fillMaxWidth().height(100.dp)) {
        WidgetFace(counter, today, Modifier.fillMaxSize())
        // Above the widget, whose views would keep the touches for themselves.
        Box(
            Modifier.matchParentSize().clip(RoundedCornerShape(16.dp))
                .semantics { contentDescription = spoken }
                .clickable(onClick = onClick),
        )
    }
}

@Composable
private fun Empty(onNew: (Kind) -> Unit, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.empty_text), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Kind.entries.forEach { kind ->
            Surface(
                onClick = { onNew(kind) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(kind.title()), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(kind.example()), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SettingsDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column {
                // Older versions of Android have one language for all the apps.
                if (Build.VERSION.SDK_INT >= 33) {
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                        }
                    }) { Text(stringResource(R.string.change_language)) }
                }
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sejrenrad.github.io/coucou/"))) }
                }) { Text(stringResource(R.string.website)) }
                Text(stringResource(R.string.version, version), Modifier.padding(12.dp, 8.dp))
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.ok)) } },
    )
}
