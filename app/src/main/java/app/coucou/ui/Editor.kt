package app.coucou.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.coucou.Counter
import app.coucou.CounterWidget
import app.coucou.Kind
import app.coucou.R
import app.coucou.Reading
import app.coucou.Step
import app.coucou.Words
import app.coucou.Writing
import app.coucou.draw.Face
import app.coucou.draw.Family
import app.coucou.draw.HEIGHT
import app.coucou.draw.SETS
import app.coucou.draw.Style
import app.coucou.draw.WIDTH
import app.coucou.lastYearly
import app.coucou.nextYearly
import app.coucou.read
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.min

private const val DAY_MS = 86_400_000L

/** More would be too small to read on a widget. */
private const val MAX_WORDS = 60

/** The widget on the wallpaper, with its styles and its colours; under it, what it counts. */
@OptIn(ExperimentalLayoutApi::class)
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
    val face = remember(context, counter, today) { Words(context).face(counter, today) }
    // The keyboard takes half of the screen: only the essential stays.
    val typing = WindowInsets.isImeVisible
    val share by animateFloatAsState(if (typing) .33f else .46f)

    Panes(
        Modifier.fillMaxSize(), share,
        stage = {
            val pager = rememberPagerState(counter.style.ordinal) { Style.entries.size }
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                    IconButton(onClick = onClose) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back), tint = Color.White) }
                    Families(counter.style.family, pager, Modifier.weight(1f))
                    // The same room on both sides, even when there is nothing to delete yet.
                    if (isNew) Spacer(Modifier.size(48.dp)) else IconButton(onClick = { deleting = true }) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete), tint = Color.White)
                    }
                }
                Looks(counter, face, pager, typing, onChange, Modifier.weight(1f).padding(bottom = 10.dp))
            }
        },
        bar = if (typing) null else ({
            if (choosing) {
                Button(onClick = onSave, Modifier.weight(1f).heightIn(min = 54.dp)) { Text(stringResource(R.string.use)) }
            } else {
                val save: () -> Unit = { onSave(); onClose() }
                val pin: () -> Unit = {
                    onSave()
                    if (CounterWidget.pin(context, counter)) onClose() else byHand = true
                }
                val tall = Modifier.fillMaxHeight().heightIn(min = 54.dp)
                val onHome: @Composable RowScope.() -> Unit = { Text(stringResource(R.string.pin), textAlign = TextAlign.Center) }
                // A new counter is there to become a widget. The others most often already have theirs.
                if (isNew) {
                    OutlinedButton(save, tall) { Text(stringResource(R.string.save)) }
                    Button(pin, tall.weight(1f), content = onHome)
                } else {
                    Button(save, tall) { Text(stringResource(R.string.save)) }
                    OutlinedButton(pin, tall.weight(1f), content = onHome)
                }
            }
        }),
    ) {
        var chosen by rememberSaveable { mutableLongStateOf(counter.day) }
        Kinds(counter.kind) { kind ->
            // The same day, but still to come for a countdown, and already gone for the others.
            val day = LocalDate.ofEpochDay(chosen)
            onChange(counter.copy(kind = kind).on(if (kind == Kind.UNTIL) nextYearly(day, today) else lastYearly(day, today), today))
        }
        DateField(counter, today) {
            chosen = it.toEpochDay()
            onChange(counter.on(it, today))
        }
        WordsField(counter, onChange)
        if (counter.kind == Kind.UNTIL) Yearly(counter, onChange)
        if (counter.kind == Kind.MILESTONE) Steps(counter, onChange)
        Writings(counter, today, onChange)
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

/** Goes straight to the first style of a family. */
@Composable
private fun Families(shown: Family, pager: PagerState, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val style = MaterialTheme.typography.labelLarge
    val names = Family.entries.map { stringResource(it.label) }
    val side = 13.dp
    BoxWithConstraints(modifier, Alignment.Center) {
        // On a narrow phone with big letters, the three names get smaller together, and all stay in sight.
        val measurer = rememberTextMeasurer()
        val long = names.sumOf { measurer.measure(it, style).size.width }
        val room = (maxWidth - side * 2 * names.size) * .98f
        val size = style.fontSize * min(1f, with(LocalDensity.current) { room.toPx() } / long)
        Row(Modifier.selectableGroup()) {
            Family.entries.forEachIndexed { i, family ->
                val selected = family == shown
                Box(
                    Modifier.height(48.dp)
                        .selectable(selected, interactionSource = null, indication = null, role = Role.Tab) {
                            if (!selected) scope.launch { pager.animateScrollToPage(Style.entries.indexOfFirst { it.family == family }) }
                        }
                        .padding(vertical = 7.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = if (selected) .22f else 0f))
                        .padding(horizontal = side),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(names[i], maxLines = 1, style = style, fontSize = size, color = Color.White.copy(alpha = if (selected) 1f else .82f))
                }
            }
        }
    }
}

/** Swipe to change the style, like the face of a watch. */
@Composable
private fun Looks(counter: Counter, face: Face, pager: PagerState, small: Boolean, onChange: (Counter) -> Unit, modifier: Modifier) {
    val latest by rememberUpdatedState(counter)
    val change by rememberUpdatedState(onChange)
    val scope = rememberCoroutineScope()
    // The colours that were chosen last: they come back with the styles that can have them.
    var chosen by rememberSaveable { mutableIntStateOf(counter.colors) }
    var inBlack by rememberSaveable { mutableStateOf(counter.style.black(counter.colors)) }
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.collect { page ->
            val style = Style.entries[page]
            if (style != latest.style) change(latest.copy(style = style, colors = style.colorsFor(chosen, inBlack)))
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val width = minOf(maxHeight * (WIDTH / HEIGHT), maxWidth * .6f)
            // When the keyboard opens on a phone on its side, there is no room left for a moment. Pages without any width
            // would lose their place, and the style would change by itself.
            if (width > 24.dp) HorizontalPager(
                pager, Modifier.fillMaxSize(), PaddingValues(horizontal = (maxWidth - width) / 2), beyondViewportPageCount = 1,
                // A quick swipe goes through several styles.
                flingBehavior = PagerDefaults.flingBehavior(pager, PagerSnapDistance.atMost(4)),
            ) { page ->
                val style = Style.entries[page]
                val name = stringResource(style.label)
                Picture(
                    face, style, style.colorsFor(chosen, inBlack),
                    Modifier
                        .graphicsLayer {
                            // The neighbours step back.
                            val away = abs(pager.currentPage - page + pager.currentPageOffsetFraction).coerceAtMost(1f)
                            scaleX = 1 - .16f * away
                            scaleY = scaleX
                            alpha = 1 - .3f * away
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .semantics { contentDescription = "$name. ${face.spoken}" }
                        .clickable { scope.launch { pager.animateScrollToPage(page) } },
                )
            }
        }
        if (!small) {
            Text(
                stringResource(counter.style.label), Modifier.padding(top = 8.dp),
                color = Color.White, style = MaterialTheme.typography.titleMedium,
            )
            Swatches(counter) { set ->
                chosen = set
                inBlack = counter.style.black(set)
                onChange(counter.copy(colors = set))
            }
        }
    }
}

@Composable
private fun Swatches(counter: Counter, onChoose: (Int) -> Unit) = Row(Modifier.selectableGroup()) {
    repeat(SETS) { set ->
        val (one, other) = counter.style.swatch(set)
        val name = stringResource(R.string.colors, set + 1, SETS)
        val selected = counter.colors == set
        Box(
            Modifier.size(48.dp).clip(CircleShape)
                .selectable(selected, role = Role.RadioButton) { onChoose(set) }
                .semantics { contentDescription = name }
                .drawBehind {
                    val radius = 13.dp.toPx()
                    drawCircle(Color(one), radius)
                    drawArc(Color(other), -45f, 180f, useCenter = true, topLeft = center - Offset(radius, radius), size = Size(2 * radius, 2 * radius))
                    drawCircle(Color.White.copy(alpha = .7f), radius, style = Stroke(1.dp.toPx()))
                    if (selected) drawCircle(Color.White, radius + 5.dp.toPx(), style = Stroke(2.5.dp.toPx()))
                },
        )
    }
}

@Composable
private fun Title(text: Int) = Text(
    stringResource(text), Modifier.padding(start = 4.dp, top = 6.dp),
    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun Kinds(chosen: Kind, onChoose: (Kind) -> Unit) = Row(
    Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceContainer).padding(4.dp).selectableGroup(),
) {
    Kind.entries.forEach { kind ->
        val selected = kind == chosen
        Box(
            Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp).clip(CircleShape)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                .selectable(selected, role = Role.RadioButton) { if (!selected) onChoose(kind) }
                .padding(8.dp, 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(kind.title()), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(counter: Counter, today: LocalDate, onPick: (LocalDate) -> Unit) {
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }
    val future = counter.kind == Kind.UNTIL
    Field(onClick = { picking = true }) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(if (future) R.string.date else R.string.date_start),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(remember(context, counter.day) { Words(context).date(counter.date) }, style = MaterialTheme.typography.bodyLarge)
        }
        Icon(painterResource(R.drawable.ic_calendar), null)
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
                    state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, DAY_MS))) }
                    picking = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        ) {
            // A phone on its side is not high enough for the whole calendar: it only keeps the days, and they scroll.
            val scroll = Modifier.verticalScroll(rememberScrollState())
            if (LocalConfiguration.current.screenHeightDp >= 560) DatePicker(state, modifier = scroll)
            else DatePicker(state, modifier = scroll, title = null, headline = null, showModeToggle = false)
        }
    }
}

@Composable
private fun WordsField(counter: Counter, onChange: (Counter) -> Unit) {
    val until = counter.kind == Kind.UNTIL
    val back = MaterialTheme.colorScheme.surfaceContainer
    TextField(
        value = counter.words,
        onValueChange = { onChange(counter.copy(words = it.replace('\n', ' ').take(MAX_WORDS))) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(if (until) R.string.words_until else R.string.words_since)) },
        placeholder = { Text(stringResource(if (until) R.string.words_until_hint else R.string.words_since_hint)) },
        supportingText = if (until) null else ({ Text(stringResource(R.string.words_since_help)) }),
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
        shape = FieldShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = back, unfocusedContainerColor = back,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun Yearly(counter: Counter, onChange: (Counter) -> Unit) =
    Surface(Modifier.fillMaxWidth(), shape = FieldShape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.toggleable(counter.yearly, role = Role.Switch) { onChange(counter.copy(yearly = it)) }.padding(18.dp, 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.yearly), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.yearly_help),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            FilterChip(
                counter.step == step, onClick = { onChange(counter.copy(step = step)) },
                label = { Text(stringResource(step.label)) }, shape = CircleShape,
            )
        }
    }
}

/** Each way of writing shows what it gives with the chosen date. */
@Composable
private fun Writings(counter: Counter, today: LocalDate, onChange: (Counter) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val context = LocalContext.current
    val words = remember(context) { Words(context) }
    Title(R.string.writing)
    Surface(Modifier.fillMaxWidth(), shape = FieldShape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.selectableGroup()) {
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
                val selected = counter.writing == writing
                Row(
                    Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton) { onChange(counter.copy(writing = writing)) }
                        .heightIn(min = 56.dp).padding(18.dp, 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(span?.let(words::text) ?: stringResource(R.string.today), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(title), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) Icon(painterResource(R.drawable.ic_check), null) else Spacer(Modifier.size(24.dp))
                }
            }
        }
    }
}
