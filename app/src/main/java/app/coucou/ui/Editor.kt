package app.coucou.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.coucou.Counter
import app.coucou.CounterWidget
import app.coucou.Kind
import app.coucou.R
import app.coucou.Reading
import app.coucou.Step
import app.coucou.Tint
import app.coucou.Words
import app.coucou.Writing
import app.coucou.read
import java.time.LocalDate

private const val DAY_MS = 86_400_000L

/** More would be too small to read on a widget. */
private const val MAX_WORDS = 60

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Editor(
    counter: Counter,
    today: LocalDate,
    isNew: Boolean,
    choosing: Boolean,
    onChange: (Counter) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var deleting by rememberSaveable { mutableStateOf(false) }
    var byHand by rememberSaveable { mutableStateOf(false) }
    val spoken = remember(context, counter, today) { Words(context).phrase(counter, today).spoken }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (isNew) R.string.new_counter else R.string.edit_counter)) },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
                },
                actions = {
                    if (!isNew) IconButton(onClick = { deleting = true }) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete))
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp, 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                ) {
                    if (choosing) {
                        Button(onClick = onSave) { Text(stringResource(R.string.use)) }
                    } else {
                        OutlinedButton(onClick = { onSave(); onClose() }) { Text(stringResource(R.string.save)) }
                        Button(onClick = {
                            onSave()
                            if (CounterWidget.pin(context, counter)) onClose() else byHand = true
                        }) { Text(stringResource(R.string.pin)) }
                    }
                }
            }
        },
    ) { inside ->
        Column(Modifier.fillMaxSize().padding(inside).consumeWindowInsets(inside).imePadding()) {
            // Stays in sight while everything below changes it.
            Box(
                Modifier.fillMaxWidth().padding(16.dp, 4.dp, 16.dp, 12.dp).semantics(mergeDescendants = true) { contentDescription = spoken },
                contentAlignment = Alignment.Center,
            ) { WidgetFace(counter, today, Modifier.size(190.dp, 100.dp)) }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Kinds(counter, today, onChange)
                DateField(counter, today, onChange)
                WordsField(counter, onChange)
                if (counter.kind == Kind.UNTIL) Yearly(counter, onChange)
                if (counter.kind == Kind.MILESTONE) Steps(counter, onChange)
                Writings(counter, today, onChange)
                Tints(counter, onChange)
            }
        }
    }

    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text(stringResource(R.string.delete_title)) },
        text = { Text(stringResource(R.string.delete_text)) },
        confirmButton = { TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.cancel)) } },
    )
    if (byHand) AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.pin_by_hand_title)) },
        text = { Text(stringResource(R.string.pin_by_hand)) },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.ok)) } },
    )
}

@Composable
private fun Title(text: Int) = Text(stringResource(text), style = MaterialTheme.typography.titleMedium)

/** One line of a list where only one can be chosen. */
@Composable
private fun Choice(selected: Boolean, title: String, detail: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RadioButton(selected, onClick = null)
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Kinds(counter: Counter, today: LocalDate, onChange: (Counter) -> Unit) = Column(Modifier.selectableGroup()) {
    Kind.entries.forEach { kind ->
        Choice(counter.kind == kind, stringResource(kind.title()), stringResource(kind.example())) {
            // Counting from a date only makes sense once it has come.
            val day = if (kind == Kind.UNTIL) counter.day else minOf(counter.day, today.toEpochDay())
            onChange(counter.copy(kind = kind, day = day))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(counter: Counter, today: LocalDate, onChange: (Counter) -> Unit) {
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }
    val future = counter.kind == Kind.UNTIL
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Title(if (future) R.string.date else R.string.date_start)
        OutlinedButton(onClick = { picking = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(remember(context, counter.day) { Words(context).date(counter.date) })
        }
    }
    if (picking) {
        // The calendar works in UTC, whatever the time zone of the phone.
        val state = rememberDatePickerState(
            initialSelectedDateMillis = counter.day * DAY_MS,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = future || utcTimeMillis <= today.toEpochDay() * DAY_MS
                override fun isSelectableYear(year: Int) = future || year <= today.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(counter.copy(day = Math.floorDiv(it, DAY_MS))) }
                    picking = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun WordsField(counter: Counter, onChange: (Counter) -> Unit) {
    val until = counter.kind == Kind.UNTIL
    OutlinedTextField(
        value = counter.words,
        onValueChange = { onChange(counter.copy(words = it.replace('\n', ' ').take(MAX_WORDS))) },
        label = { Text(stringResource(if (until) R.string.words_until else R.string.words_since)) },
        placeholder = { Text(stringResource(if (until) R.string.words_until_hint else R.string.words_since_hint)) },
        supportingText = if (until) null else ({ Text(stringResource(R.string.words_since_help)) }),
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Yearly(counter: Counter, onChange: (Counter) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(counter.yearly, role = Role.Switch) { onChange(counter.copy(yearly = it)) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Title(R.string.yearly)
            Text(
                stringResource(R.string.yearly_help),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(counter.yearly, onCheckedChange = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Steps(counter: Counter, onChange: (Counter) -> Unit) = Column {
    Title(R.string.milestones)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Step.entries.forEach { step ->
            FilterChip(counter.step == step, onClick = { onChange(counter.copy(step = step)) }, label = { Text(stringResource(step.label)) })
        }
    }
}

/** Each way of writing shows what it gives with the chosen date. */
@Composable
private fun Writings(counter: Counter, today: LocalDate, onChange: (Counter) -> Unit) = Column(Modifier.selectableGroup()) {
    val context = LocalContext.current
    val words = remember(context) { Words(context) }
    Title(R.string.writing)
    Writing.entries.forEach { writing ->
        val title = when (writing) {
            Writing.DAYS -> R.string.writing_days
            Writing.FULL -> R.string.writing_full
            Writing.ROUNDED -> R.string.writing_rounded
        }
        val span = when (val now = counter.copy(writing = writing).read(today)) {
            is Reading.Until -> now.span
            is Reading.Past -> now.span
            is Reading.Since -> now.span
            is Reading.UntilMilestone -> now.span
            is Reading.MilestoneToday, is Reading.Today -> null
        }
        Choice(counter.writing == writing, stringResource(title), span?.let(words::text) ?: stringResource(R.string.today)) {
            onChange(counter.copy(writing = writing))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tints(counter: Counter, onChange: (Counter) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Title(R.string.color)
    FlowRow(
        Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tint.entries.forEach { tint ->
            val selected = counter.tint == tint
            val name = stringResource(tint.label)
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .border(if (selected) 3.dp else 0.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                    .selectable(selected, role = Role.RadioButton) { onChange(counter.copy(tint = tint)) }
                    .semantics { contentDescription = name }
                    .padding(6.dp).clip(CircleShape).background(Color(tint.back))
                    // The lightest and the darkest colours would melt into the page.
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
        }
    }
}
