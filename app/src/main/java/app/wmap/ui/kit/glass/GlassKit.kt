package app.wmap.ui.kit.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wmap.R
import app.wmap.ui.kit.Action
import app.wmap.ui.kit.ButtonRole
import app.wmap.ui.kit.DesignKit
import app.wmap.ui.kit.IconAction
import app.wmap.ui.kit.Tab
import app.wmap.ui.kit.Tone
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlin.math.roundToInt

private val BarHeight = 52.dp
private val CardRadius = 26.dp

/** The connected point is brighter than its neighbours. */
private const val CURRENT_FILL = 0.66f

/** Height the tab bar takes at the bottom, with the system navigation under it. */
private val LocalTabBarInset = staticCompositionLocalOf<Dp?> { null }

/** The wallpaper alone: what plates on the scrolling content see through themselves. */
private val LocalWallpaper = staticCompositionLocalOf<Backdrop> {
    error("Glass plates need DesignKit.Root around them")
}

/** True inside cards, sheets and alerts: glass is never put on glass. */
internal val LocalIsOnGlass = staticCompositionLocalOf { false }

/** What the floating glass of the current screen sees through itself. */
private val LocalScreenBackdrop = staticCompositionLocalOf<Backdrop> {
    error("Glass buttons need DesignKit.Screen around them")
}

/**
 * The look of iOS 26: plates of clear glass on a bright wallpaper, and bars, tabs, sheets and
 * alerts of glass that float above them and bend what is under their rims.
 */
object GlassKit : DesignKit {
    override val bssidFont = BssidFont
    override val rowGap = 8.dp
    override val hasAccessory = true

    override fun tabTransition() = fadeIn(tween(200)) togetherWith fadeOut(tween(160))

    @Composable
    override fun Root(
        tabs: List<Tab>,
        selected: Int,
        onSelect: (Int) -> Unit,
        accessory: IconAction,
        content: @Composable () -> Unit,
    ) {
        val backdrop = rememberLayerBackdrop()
        val wallpaper = rememberLayerBackdrop()
        val overlays = remember { OverlayHost() }
        val density = LocalDensity.current
        val fold = remember(density) { TabBarFold(density) }
        LaunchedEffect(selected) { fold.unfold() }
        val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val margin = navigation.coerceAtLeast(12.dp) + 4.dp
        CompositionLocalProvider(
            LocalGlassLight provides rememberTiltLight(),
            LocalWallpaper provides wallpaper,
            LocalOverlayHost provides overlays,
            LocalTabBarInset provides margin + TabBarHeight,
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            LocalTextStyle provides MaterialTheme.typography.bodyLarge,
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop),
                ) {
                    Wallpaper(Modifier.layerBackdrop(wallpaper))
                    Box(Modifier.nestedScroll(fold)) { content() }
                }
                GlassTabBar(
                    tabs, selected, onSelect, fold, backdrop,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = margin),
                ) { GlassIcons(listOf(accessory), backdrop, GlassDepth.REGULAR, null, it) }
                overlays.Content(backdrop)
            }
        }
    }

    @Composable
    private fun Wallpaper(modifier: Modifier) {
        if (LocalIsGlassSolid.current) {
            Box(
                modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            )
        } else {
            Image(
                painterResource(
                    if (isDarkGlass) R.drawable.glass_wallpaper_dark else R.drawable.glass_wallpaper,
                ),
                contentDescription = null,
                modifier = modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }

    @Composable
    override fun Screen(
        title: String,
        snackbar: SnackbarHostState,
        modifier: Modifier,
        subtitle: String?,
        onBack: (() -> Unit)?,
        actions: List<IconAction>,
        bottomBar: (@Composable ColumnScope.() -> Unit)?,
        content: @Composable (PaddingValues) -> Unit,
    ) {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        val scroll = scrollBehavior.state
        val density = LocalDensity.current
        val titlePx = with(density) {
            (if (subtitle != null) 41.sp.toPx() + 20.sp.toPx() else 41.sp.toPx()) + 12.dp.toPx()
        }
        SideEffect { scroll.heightOffsetLimit = -titlePx }
        val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val barBottom = statusBar + BarHeight
        val top = barBottom + with(density) { (titlePx + scroll.heightOffset).toDp() }
        val tabBar = LocalTabBarInset.current
            ?: WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        var bottomBarPx by remember { mutableIntStateOf(0) }
        val bottom = tabBar +
            if (bottomBar != null) with(density) { bottomBarPx.toDp() } + 12.dp else 12.dp
        val screen = rememberLayerBackdrop()
        val bounce = remember { Bounce() }
        val overscroll = remember { BounceFactory(bounce) }
        val backdrop = rememberCombinedBackdrop(LocalWallpaper.current, screen)
        CompositionLocalProvider(
            LocalScreenBackdrop provides backdrop,
            LocalOverscrollFactory provides overscroll,
        ) {
            Box(
                modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(screen)
                        .dissolveUnderBars(
                            top = barBottom,
                            bottom = bottom,
                            collapsed = { scroll.collapsedFraction },
                        ),
                ) {
                    LargeTitle(
                        title, subtitle,
                        Modifier.offset {
                            val pulled = bounce.offset.coerceAtLeast(0f)
                            IntOffset(0, (barBottom.toPx() + scroll.heightOffset + pulled).roundToInt())
                        },
                    )
                    content(PaddingValues(top = top, bottom = bottom))
                }
                TopBar(
                    title, subtitle,
                    onBack = onBack.takeIf { LocalTabBarInset.current == null },
                    actions,
                    isTitleShown = scroll.collapsedFraction > 0.7f,
                    Modifier
                        .padding(top = statusBar)
                        .height(BarHeight),
                )
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = tabBar + 12.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SnackbarHost(snackbar) { Toast(it.visuals.message) }
                    if (bottomBar != null) {
                        Column(
                            Modifier.onSizeChanged { bottomBarPx = it.height },
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            content = bottomBar,
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun LargeTitle(title: String, subtitle: String?, modifier: Modifier) =
        Column(modifier.padding(horizontal = 20.dp)) {
            Text(
                title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.displaySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

    @Composable
    private fun TopBar(
        title: String,
        subtitle: String?,
        onBack: (() -> Unit)?,
        actions: List<IconAction>,
        isTitleShown: Boolean,
        modifier: Modifier,
    ) {
        val backdrop = LocalScreenBackdrop.current
        val titleAlpha by animateFloatAsState(if (isTitleShown) 1f else 0f, label = "title")
        Box(
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            if (onBack != null) {
                val back = IconAction(
                    R.drawable.ic_chevron_left,
                    stringResource(R.string.back),
                    onClick = onBack,
                )
                GlassIcons(
                    listOf(back), backdrop, GlassDepth.THIN, 44.dp,
                    Modifier.align(Alignment.CenterStart),
                )
            }
            Column(
                Modifier
                    .align(Alignment.Center)
                    .graphicsLayer { alpha = titleAlpha }
                    // The large title already says the same.
                    .clearAndSetSemantics {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            if (actions.isNotEmpty()) {
                GlassIcons(
                    actions, backdrop, GlassDepth.THIN, 44.dp,
                    Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }

    /** Neighbouring buttons share one piece of glass. */
    /** @param height null fills the place given by the parent. */
    @Composable
    private fun GlassIcons(
        actions: List<IconAction>,
        backdrop: Backdrop,
        depth: GlassDepth,
        height: Dp?,
        modifier: Modifier = Modifier,
    ) {
        val press = rememberLiquidPress()
        Row(
            modifier
                .glass(backdrop, remember { Capsule() }, depth, press = press)
                .then(press.gesture),
        ) {
            actions.forEach { action ->
                Box(
                    Modifier
                        .clickable(
                            null, null,
                            enabled = !action.isBusy,
                            role = Role.Button,
                            onClick = action.onClick,
                        )
                        .semantics { contentDescription = action.label }
                        .then(
                            if (height == null) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier.size(if (actions.size == 1) height else height + 4.dp, height)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (action.isBusy) {
                        Spinner(24.dp)
                    } else {
                        Icon(painterResource(action.icon), null, Modifier.size(26.dp))
                    }
                }
            }
        }
    }

    /** Content melts into the wallpaper under a bar instead of meeting its edge. */
    private fun Modifier.dissolveUnderBars(
        top: Dp,
        bottom: Dp,
        collapsed: () -> Float,
    ) = this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            // The large title starts right under the bar and must not fade before it moves.
            val hidden = Color.Black.copy(alpha = 1f - collapsed())
            drawRect(
                Brush.verticalGradient(
                    0f to hidden,
                    (top - 12.dp).toPx() / size.height to hidden,
                    (top + 16.dp).toPx() / size.height to Color.Black,
                    1f - bottom.toPx() / size.height to Color.Black,
                    // Still visible under the tabs: glass over nothing does not look like glass.
                    1f to Color.Black.copy(alpha = 0.15f),
                ),
                blendMode = BlendMode.DstIn,
            )
        }

    @Composable
    private fun Toast(message: String) = Text(
        message,
        modifier = Modifier
            .glass(LocalScreenBackdrop.current, remember { RoundedRectangle(22.dp) }, GlassDepth.THICK)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )

    @Composable
    override fun Header(text: String, modifier: Modifier) = Text(
        text,
        modifier = modifier
            .padding(start = 16.dp, top = 22.dp, bottom = 8.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )

    @Composable
    override fun ListRow(
        index: Int,
        count: Int,
        modifier: Modifier,
        isCurrent: Boolean,
        onClick: (() -> Unit)?,
        onLongClick: (() -> Unit)?,
        details: IconAction?,
        leading: @Composable () -> Unit,
        supporting: @Composable () -> Unit,
        title: @Composable () -> Unit,
    ) {
        val scheme = MaterialTheme.colorScheme
        val shape = remember { RoundedRectangle(CardRadius) }
        val interactions = remember { MutableInteractionSource() }
        val press = rememberLiquidPress()
        LaunchedEffect(press, interactions) { press.follow(interactions) }
        Row(
            modifier
                .fillMaxWidth()
                .glass(
                    LocalWallpaper.current, shape, GlassDepth.PLATE,
                    fill = if (isCurrent && !isDarkGlass) CURRENT_FILL else Float.NaN,
                    press = press,
                )
                .clip(shape)
                .then(
                    if (onClick != null) {
                        Modifier.combinedClickable(
                            interactions, null,
                            onLongClick = onLongClick,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(
                    start = 12.dp,
                    top = 12.dp,
                    bottom = 12.dp,
                    end = if (details != null) 4.dp else 16.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.widthIn(min = 52.dp), Alignment.Center) { leading() }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                CompositionLocalProvider(
                    LocalTextStyle provides MaterialTheme.typography.bodyLarge,
                    LocalContentColor provides scheme.onSurface,
                    content = title,
                )
                CompositionLocalProvider(
                    LocalTextStyle provides MaterialTheme.typography.bodyMedium,
                    LocalContentColor provides scheme.onSurfaceVariant,
                    content = supporting,
                )
            }
            if (isCurrent) {
                Icon(
                    painterResource(R.drawable.ic_check_bold), null,
                    Modifier.size(22.dp),
                    tint = scheme.secondary,
                )
            }
            if (details != null) InlineIcon(details)
        }
    }

    @Composable
    private fun InlineIcon(action: IconAction) = Box(
        Modifier
            .clip(Capsule())
            .clickable(null, PressShade, role = Role.Button, onClick = action.onClick)
            .size(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(action.icon), action.label,
            Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.secondary,
        )
    }

    @Composable
    private fun Modifier.separator(start: Dp?): Modifier {
        if (start == null) return this
        val color = MaterialTheme.colorScheme.outlineVariant
        return drawBehind {
            val inset = start.toPx()
            drawRect(
                color,
                topLeft = Offset(inset, 0f),
                size = Size(size.width - inset - 16.dp.toPx(), 0.75.dp.toPx()),
            )
        }
    }

    @Composable
    override fun Signal(rssiDbm: Int) = WifiFan(rssiDbm)

    @Composable
    override fun Card(
        title: String,
        modifier: Modifier,
        tone: Tone,
        text: String?,
        icon: Int?,
        actions: List<Action>,
        content: (@Composable ColumnScope.() -> Unit)?,
    ) {
        val scheme = MaterialTheme.colorScheme
        Column(
            modifier
                .fillMaxWidth()
                .glass(
                    LocalWallpaper.current,
                    remember { RoundedRectangle(CardRadius) },
                    GlassDepth.PLATE,
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CompositionLocalProvider(LocalIsOnGlass provides true) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(32.dp), Alignment.Center) {
                        if (icon != null) {
                            val tint = when (tone) {
                                Tone.NEUTRAL, Tone.INFO -> scheme.secondary
                                Tone.SUCCESS -> successColor(isDarkGlass)
                                Tone.ERROR -> scheme.error
                            }
                            Icon(painterResource(icon), null, Modifier.size(28.dp), tint)
                        } else {
                            Spinner()
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        if (text != null) {
                            Text(
                                text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (content != null) {
                    Column(Modifier.padding(start = 46.dp), content = content)
                }
                if (actions.isNotEmpty()) ButtonRow(actions)
            }
        }
    }

    @Composable
    private fun ButtonRow(actions: List<Action>) =
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            actions.forEach { Button(it, Modifier.weight(1f), null) }
        }

    @Composable
    override fun Button(action: Action, modifier: Modifier, icon: Int?) {
        val scheme = MaterialTheme.colorScheme
        val (fill, text) = when {
            !action.isEnabled -> scheme.onSurface.copy(alpha = 0.06f) to
                scheme.onSurface.copy(alpha = 0.35f)
            action.role == ButtonRole.MAIN -> scheme.primary to scheme.onPrimary
            action.role == ButtonRole.SECONDARY -> cellFill() to scheme.onSurface
            else -> scheme.onSurface.copy(alpha = 0.08f) to scheme.onSurface
        }
        ButtonBody(
            action, icon, text,
            modifier
                .then(
                    if (LocalIsOnGlass.current) {
                        Modifier
                            .clip(Capsule())
                            .background(fill)
                    } else {
                        Modifier
                            .glass(
                                LocalWallpaper.current,
                                remember { Capsule() },
                                GlassDepth.PLATE,
                                tint = if (action.isEnabled && action.role == ButtonRole.MAIN) {
                                    scheme.primary
                                } else {
                                    Color.Unspecified
                                },
                            )
                            .clip(Capsule())
                    },
                )
                .clickable(
                    null, PressShade,
                    enabled = action.isEnabled,
                    role = Role.Button,
                    onClick = action.onClick,
                )
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }

    @Composable
    private fun ButtonBody(action: Action, icon: Int?, color: Color, modifier: Modifier) = Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.size(22.dp), color)
        Text(
            action.label,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            textAlign = TextAlign.Center,
        )
    }

    @Composable
    override fun FloatingButton(action: Action) {
        val scheme = MaterialTheme.colorScheme
        val press = rememberLiquidPress()
        ButtonBody(
            action, null,
            if (action.isEnabled) scheme.onPrimary else scheme.onSurface.copy(alpha = 0.4f),
            Modifier
                .fillMaxWidth()
                .glass(
                    LocalScreenBackdrop.current,
                    remember { Capsule() },
                    GlassDepth.REGULAR,
                    tint = if (action.isEnabled) scheme.primary else Color.Unspecified,
                    press = press.takeIf { action.isEnabled },
                )
                .then(press.gesture)
                .clickable(
                    null, null,
                    enabled = action.isEnabled,
                    role = Role.Button,
                    onClick = action.onClick,
                )
                .heightIn(min = 54.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        )
    }

    @Composable
    override fun Sheet(
        title: String,
        onDismiss: () -> Unit,
        content: @Composable ColumnScope.() -> Unit,
    ) = ShowOverlay { backdrop, isOpen, onClosed ->
        GlassSheet(title, backdrop, isOpen, onDismiss, onClosed, content)
    }

    @Composable
    override fun Dialog(
        title: String,
        text: String,
        confirm: Action,
        dismiss: Action,
        content: @Composable () -> Unit,
    ) = ShowOverlay { backdrop, isOpen, onClosed ->
        GlassAlert(
            title, text, backdrop, isOpen,
            onDismiss = dismiss.onClick,
            onClosed = onClosed,
            buttons = { ButtonRow(listOf(dismiss, confirm)) },
            content = content,
        )
    }

    @Composable
    override fun Group(rows: List<@Composable () -> Unit>) = Column(
        Modifier
            .clip(remember { RoundedRectangle(22.dp) })
            .background(cellFill())
            .selectableGroup(),
    ) {
        rows.forEachIndexed { index, row ->
            Box(Modifier.separator(if (index > 0) 16.dp else null)) { row() }
        }
    }

    /** Whatever lies on glass lets it through; glass is never put on glass. */
    @Composable
    private fun cellFill() = when {
        LocalIsGlassSolid.current -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        isDarkGlass -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.5f)
    }

    @Composable
    private fun GroupRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
        Row(
            modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )

    @Composable
    override fun PropertyRow(label: String, value: String) = GroupRow {
        Text(label, Modifier.weight(1f))
        Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    @Composable
    override fun BssidRow(bssid: String, copy: IconAction) = GroupRow {
        Text(bssid, Modifier.weight(1f), fontFamily = bssidFont, fontSize = 19.sp)
        InlineIcon(copy)
    }

    @Composable
    override fun FieldRow(label: String, state: TextFieldState) = GroupRow {
        Text(label, Modifier.clearAndSetSemantics {})
        BasicTextField(
            state,
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = label },
            textStyle = LocalTextStyle.current.copy(
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.End,
            ),
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        )
    }

    @Composable
    override fun SwitchRow(
        title: String,
        text: String,
        isOn: Boolean,
        onChange: (Boolean) -> Unit,
    ) {
        val interactions = remember { MutableInteractionSource() }
        val isPressed by interactions.collectIsPressedAsState()
        val place = if (isOn) 1f else 0f
        val lens = rememberLiquidLens(place, LensMotion.Switch)
        LaunchedEffect(isPressed, isOn) { if (isPressed) lens.press() else lens.release(place) }
        val travel = with(LocalDensity.current) { ToggleTravel.toPx() }
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        GroupRow(
            Modifier
                .draggable(
                    rememberDraggableState { delta ->
                        lens.follow((lens.target + delta / travel).coerceIn(0f, 1f))
                    },
                    Orientation.Horizontal,
                    onDragStarted = { lens.press() },
                    onDragStopped = {
                        val isNowOn = lens.target > 0.5f
                        lens.release(if (isNowOn) 1f else 0f)
                        if (isNowOn != isOn) onChange(isNowOn)
                    },
                    reverseDirection = isRtl,
                )
                .toggleable(
                    isOn, interactions, null,
                    role = Role.Switch,
                    onValueChange = onChange,
                ),
        ) {
            TwoLines(title, text)
            LiquidToggle(lens)
        }
    }

    @Composable
    override fun OptionRow(title: String, text: String, isSelected: Boolean, onSelect: () -> Unit) =
        GroupRow(
            Modifier.selectable(
                isSelected, null, PressShade,
                role = Role.RadioButton,
                onClick = onSelect,
            ),
        ) {
            TwoLines(title, text)
            Icon(
                painterResource(R.drawable.ic_check_bold), null,
                Modifier.size(22.dp),
                tint = if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
            )
        }

    @Composable
    private fun RowScope.TwoLines(title: String, text: String) = Column(Modifier.weight(1f)) {
        Text(title)
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    @Composable
    override fun PasswordField(state: TextFieldState, label: String) = BasicSecureTextField(
        state,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorator = { field ->
            Box(
                Modifier
                    .clip(remember { RoundedRectangle(16.dp) })
                    .background(cellFill())
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty()) {
                    Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                field()
            }
        },
    )
}
