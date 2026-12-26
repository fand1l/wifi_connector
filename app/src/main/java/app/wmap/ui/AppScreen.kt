package app.wmap.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import app.wmap.ui.theme.BarEdge
import app.wmap.ui.theme.LocalAppSurfaces

/** @param content fills the whole screen and has to keep the given padding clear of the bars. */
@Composable
fun AppScreen(
    title: String,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
    content: @Composable (PaddingValues) -> Unit,
) {
    val surfaces = LocalAppSurfaces.current
    val barColor = surfaces.barColor(MaterialTheme.colorScheme.surface)
    val scrolledBarColor = surfaces.barColor(MaterialTheme.colorScheme.surfaceContainer)
    surfaces.Frame {
        Scaffold(
            modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                LargeFlexibleTopAppBar(
                    title = { Text(title) },
                    modifier = surfaces.bar(BarEdge.TOP) { scrollBehavior.state.collapsedFraction },
                    subtitle = subtitle?.let { { Text(it) } },
                    navigationIcon = { navigationIcon?.let { surfaces.Controls { it() } } },
                    actions = { actions?.let { surfaces.Controls(it) } },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = barColor,
                        scrolledContainerColor = scrolledBarColor,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
            bottomBar = bottomBar,
        ) { insets ->
            surfaces.Body { content(insets) }
        }
    }
}
