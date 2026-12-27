package app.coucou.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Widgets on the wallpaper, and a sheet with everything else under them, or beside them when the screen is wide.
 *
 * @param share the part of the height that the widgets take
 * @param bar the buttons at the bottom of the sheet, always in sight
 */
@Composable
fun Panes(
    modifier: Modifier = Modifier,
    share: Float = .45f,
    stage: @Composable () -> Unit,
    bar: @Composable (RowScope.() -> Unit)? = null,
    sheet: @Composable ColumnScope.() -> Unit,
) = BoxWithConstraints(modifier) {
    val high = maxHeight
    if (maxWidth > high && maxWidth >= 600.dp) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(.45f).fillMaxHeight().inside(WindowInsetsSides.Vertical + WindowInsetsSides.Start)) { stage() }
            Sheet(
                RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp), WindowInsetsSides.Vertical + WindowInsetsSides.End,
                Modifier.weight(.55f).fillMaxHeight(), bar, sheet,
            )
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(high * share).inside(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)) { stage() }
            Sheet(
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                Modifier.weight(1f).fillMaxWidth(), bar, sheet,
            )
        }
    }
}

/** Away from the bars of the phone and from the keyboard. */
@Composable
private fun Modifier.inside(sides: WindowInsetsSides) = windowInsetsPadding(WindowInsets.safeDrawing.only(sides))

@Composable
private fun Sheet(
    shape: Shape, sides: WindowInsetsSides, modifier: Modifier,
    bar: @Composable (RowScope.() -> Unit)?, content: @Composable ColumnScope.() -> Unit,
) = Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surface) {
    Column(Modifier.inside(sides)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp, 22.dp, 20.dp, 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), content = content,
        )
        if (bar != null) Row(
            Modifier.fillMaxWidth().padding(20.dp, 10.dp, 20.dp, 12.dp).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp), content = bar,
        )
    }
}

val FieldShape = RoundedCornerShape(18.dp)

/** A line of a sheet that can be touched. */
@Composable
fun Field(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) =
    Surface(onClick, Modifier.fillMaxWidth(), shape = FieldShape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.heightIn(min = 58.dp).padding(18.dp, 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), content = content,
        )
    }
