package app.wmap.ui.kit.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import app.wmap.R
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Sheets and alerts live in the window of the app, above everything: a separate window could not
 * refract what is under it. They stay here until their closing animation ends.
 */
@Stable
class OverlayHost {
    private val overlays = mutableStateListOf<Overlay>()

    internal fun add(overlay: Overlay) = overlays.add(overlay)

    @Composable
    fun Content(backdrop: Backdrop) = overlays.forEach { overlay ->
        key(overlay) {
            overlay.content?.invoke(backdrop, overlay.isOpen) { overlays.remove(overlay) }
        }
    }
}

internal typealias OverlayContent =
    @Composable (backdrop: Backdrop, isOpen: Boolean, onClosed: () -> Unit) -> Unit

@Stable
internal class Overlay {
    var isOpen by mutableStateOf(true)
    var content by mutableStateOf<OverlayContent?>(null)
}

val LocalOverlayHost = staticCompositionLocalOf<OverlayHost> {
    error("Sheets and dialogs need DesignKit.Root around them")
}

/** Shows [content] above the app for as long as this call stays in the composition. */
@Composable
internal fun ShowOverlay(content: OverlayContent) {
    val host = LocalOverlayHost.current
    val overlay = remember(host) { Overlay() }
    SideEffect { overlay.content = content }
    DisposableEffect(host) {
        host.add(overlay)
        onDispose { overlay.isOpen = false }
    }
}

@Composable
private fun Scrim(isOpen: Boolean, progress: () -> Float, onDismiss: () -> Unit) {
    val label = stringResource(R.string.connect_dismiss)
    val strength = if (isDarkGlass) 0.35f else 0.14f
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black, alpha = strength * progress().coerceIn(0f, 1f)) }
            .semantics { contentDescription = label }
            .clickable(null, null, enabled = isOpen, onClick = onDismiss),
    )
}

@Composable
internal fun GlassSheet(
    title: String,
    backdrop: Backdrop,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    val stretch = with(LocalDensity.current) { 55.dp.toPx() }
    val drag = remember { SheetDrag(scope, stretch) { dismiss() } }
    val shape = remember { RoundedRectangle(38.dp) }
    LaunchedEffect(isOpen, drag.height > 0) {
        if (drag.height > 0) {
            if (isOpen) drag.open() else { drag.close(); onClosed() }
        }
    }
    BackHandler(isOpen) { dismiss() }
    Box(Modifier.fillMaxSize()) {
        Scrim(isOpen, { drag.progress }, { dismiss() })
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .imePadding()
                .padding(8.dp)
                .widthIn(max = 560.dp)
                .onSizeChanged { drag.height = it.height }
                .offset { IntOffset(0, drag.offset.roundToInt()) }
                .graphicsLayer { alpha = if (drag.isPlaced) 1f else 0f }
                .glass(backdrop, shape, GlassDepth.THICK)
                .semantics { paneTitle = title }
                .nestedScroll(drag)
                .draggable(
                    rememberDraggableState { drag.moveBy(it) },
                    Orientation.Vertical,
                    onDragStopped = { drag.settle(it) },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                LocalIsOnGlass provides true,
                // The sheet itself follows the finger past the edge of its content.
                LocalOverscrollFactory provides null,
            ) {
                Box(
                    Modifier
                        .padding(top = 6.dp)
                        .size(36.dp, 5.dp)
                        .clip(Capsule())
                        .background(LocalContentColor.current.copy(alpha = 0.25f)),
                )
                Row(
                    Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CloseButton { dismiss() }
                    Text(
                        title,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.size(44.dp))
                }
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit) = Box(
    Modifier
        .clip(Capsule())
        .background(LocalContentColor.current.copy(alpha = 0.08f))
        .clickable(null, PressShade, role = Role.Button, onClick = onClick)
        .size(44.dp),
    contentAlignment = Alignment.Center,
) {
    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.connect_dismiss))
}

/** Lets the sheet be pulled down by its header or by content that is already scrolled to the top. */
@Stable
private class SheetDrag(
    private val scope: CoroutineScope,
    private val maxStretch: Float,
    private val onDismiss: () -> Unit,
) : NestedScrollConnection {
    private val position = Animatable(0f)
    var height by mutableIntStateOf(0)
    var isPlaced by mutableStateOf(false)
        private set

    val offset get() = position.value
    val progress get() = if (isPlaced && height > 0) 1f - offset / height else 0f

    suspend fun open() {
        if (!isPlaced) {
            position.snapTo(height.toFloat())
            isPlaced = true
        }
        position.animateTo(0f, iosSpring(0.335f, 0.8f, 0.5f))
    }

    suspend fun close() {
        position.animateTo(height + 100f, iosSpring(0.335f, 1f, 1f))
    }

    fun moveBy(delta: Float) {
        // Upwards the sheet has nowhere to go and only gives a little.
        val resistance = if (offset < 0f || offset + delta < 0f) {
            (1f + offset.coerceAtMost(0f) / maxStretch).coerceIn(0f, 1f)
        } else {
            1f
        }
        scope.launch { position.snapTo(offset + delta * resistance) }
    }

    fun settle(velocity: Float) {
        // Where the sheet would stop by itself decides, so a short flick is enough.
        if (offset + velocity * 0.25f > height / 2f) {
            onDismiss()
        } else {
            scope.launch { position.animateTo(0f, iosSpring(0.335f, 0.8f, 0.5f), velocity) }
        }
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y >= 0f || offset <= 0f) return Offset.Zero
        val used = available.y.coerceAtLeast(-offset)
        moveBy(used)
        return Offset(0f, used)
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
        moveBy(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (offset <= 0f) return Velocity.Zero
        settle(available.y)
        return available
    }
}

@Composable
internal fun GlassAlert(
    title: String,
    text: String,
    backdrop: Backdrop,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    buttons: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val shape = remember { RoundedRectangle(34.dp) }
    LaunchedEffect(isOpen) {
        progress.animateTo(if (isOpen) 1f else 0f, iosSpring(0.275f, 1f))
        if (!isOpen) onClosed()
    }
    BackHandler(isOpen) { onDismiss() }
    Box(Modifier.fillMaxSize()) {
        Scrim(isOpen, { progress.value }, onDismiss)
        Column(
            Modifier
                .align(Alignment.Center)
                .imePadding()
                .padding(24.dp)
                .widthIn(max = 320.dp)
                .graphicsLayer {
                    alpha = (2f * progress.value).coerceIn(0f, 1f)
                    val scale = 1.16f - 0.16f * progress.value
                    scaleX = scale
                    scaleY = scale
                }
                .glass(backdrop, shape, GlassDepth.THICK)
                // Taps between the buttons must not reach the scrim and close the alert.
                .pointerInput(Unit) { detectTapGestures {} }
                .semantics { paneTitle = title }
                .padding(20.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                LocalIsOnGlass provides true,
            ) {
                Column(
                    Modifier.padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        title,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                content()
                buttons()
            }
        }
    }
}
