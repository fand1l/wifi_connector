package app.wmap.ui.kit.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.UnevenRoundedRectangle
import kotlin.math.roundToInt

private val BarHeight = 52.dp
private val CardRadius = 26.dp

/** Height the tab bar takes at the bottom, with the system navigation under it. */
private val LocalTabBarInset = staticCompositionLocalOf<Dp?> { null }

/** What the glass of the current screen sees through itself. */
private val LocalScreenBackdrop = staticCompositionLocalOf<Backdrop> {
    error("Glass buttons need DesignKit.Screen around them")
}

/**
 * The look of iOS 26. Glass is only on the layer above the content: bars, tabs, floating buttons,
 * sheets and alerts. Lists and cards are plain grouped cells.
 */
object GlassKit : DesignKit {
    override val bssidFont = BssidFont
    override val rowGap = 0.dp

    @Composable
    override fun Root(
        tabs: List<Tab>,
        selected: Int,
        onSelect: (Int) -> Unit,
        content: @Composable () -> Unit,
    ) {
        val backdrop = rememberLayerBackdrop()
        val overlays = remember { OverlayHost() }
        val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val margin = navigation.coerceAtLeast(12.dp) + 4.dp
        CompositionLocalProvider(
            LocalOverlayHost provides overlays,
            LocalTabBarInset provides margin + TabBarHeight,
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            LocalTextStyle provides MaterialTheme.typography.bodyLarge,
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        .background(MaterialTheme.colorScheme.surface),
                ) { content() }
                LiquidTabs(
                    tabs, selected, onSelect, backdrop,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = margin),
                )
                overlays.Content(backdrop)
            }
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
        val backdrop = rememberLayerBackdrop()
        CompositionLocalProvider(LocalScreenBackdrop provides backdrop) {
            Box(
                modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    LargeTitle(
                        title, subtitle,
                        Modifier.offset {
                            IntOffset(0, (barBottom.toPx() + scroll.heightOffset).roundToInt())
                        },
                    )
                    content(PaddingValues(top = top, bottom = bottom))
                }
                ScrollEdge(
                    isTop = true,
                    Modifier.height(barBottom + 20.dp),
                    strength = { scroll.collapsedFraction },
                )
                ScrollEdge(
                    isTop = false,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .height(bottom + 12.dp),
                    strength = { 1f },
                )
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
                GlassIcons(listOf(back), Modifier.align(Alignment.CenterStart))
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
            if (actions.isNotEmpty()) GlassIcons(actions, Modifier.align(Alignment.CenterEnd))
        }
    }

    /** Neighbouring buttons share one piece of glass. */
    @Composable
    private fun GlassIcons(actions: List<IconAction>, modifier: Modifier) {
        val press = rememberLiquidPress()
        Row(
            modifier
                .glass(
                    LocalScreenBackdrop.current,
                    remember { Capsule() },
                    GlassDepth.THIN,
                    press = press,
                )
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
                        .size(if (actions.size == 1) 44.dp else 48.dp, 44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (action.isBusy) {
                        Spinner(22.dp)
                    } else {
                        Icon(painterResource(action.icon), null, Modifier.size(24.dp))
                    }
                }
            }
        }
    }

    /** Content dissolves under a bar instead of meeting its edge. */
    @Composable
    private fun ScrollEdge(isTop: Boolean, modifier: Modifier, strength: () -> Float) {
        val surface = MaterialTheme.colorScheme.surface
        val isSolid = LocalIsGlassSolid.current
        fun fade(color: Color, inner: Float) = if (isTop) {
            Brush.verticalGradient(0f to color, inner to color, 1f to color.copy(alpha = 0f))
        } else {
            Brush.verticalGradient(0f to color.copy(alpha = 0f), 1f - inner to color, 1f to color)
        }
        Box(
            modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = strength() }
                .then(
                    if (isSolid) {
                        Modifier.background(fade(surface, 0.8f))
                    } else {
                        Modifier.drawPlainBackdrop(
                            backdrop = LocalScreenBackdrop.current,
                            shape = { RectangleShape },
                            effects = { blur(5.dp.toPx()) },
                            onDrawSurface = {
                                drawRect(fade(surface, if (isTop) 0.5f else 0f), alpha = 0.9f)
                                drawRect(fade(Color.Black, 0.45f), blendMode = BlendMode.DstIn)
                            },
                        )
                    },
                ),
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
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        val first = if (index == 0) CardRadius else 0.dp
        val last = if (index == count - 1) CardRadius else 0.dp
        val shape = remember(first, last) { UnevenRoundedRectangle(first, first, last, last) }
        Row(
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(scheme.surfaceContainer)
                .then(
                    if (onClick != null) {
                        Modifier.combinedClickable(
                            null, PressShade,
                            onLongClick = onLongClick,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .separator(if (index > 0) 74.dp else null)
                .padding(
                    start = 12.dp,
                    top = 11.dp,
                    bottom = 11.dp,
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
                    tint = scheme.primary,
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
            tint = MaterialTheme.colorScheme.primary,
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
                .clip(remember { RoundedRectangle(CardRadius) })
                .background(scheme.surfaceContainer)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(32.dp), Alignment.Center) {
                    if (icon != null) {
                        val tint = when (tone) {
                            Tone.NEUTRAL, Tone.INFO -> scheme.primary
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
            action.role == ButtonRole.SECONDARY -> scheme.primary.copy(alpha = 0.14f) to scheme.primary
            else -> scheme.onSurface.copy(alpha = 0.07f) to scheme.onSurface
        }
        ButtonBody(
            action, icon, text,
            modifier
                .clip(Capsule())
                .background(fill)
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
            .background(fieldFill())
            .selectableGroup(),
    ) {
        rows.forEachIndexed { index, row ->
            Box(Modifier.separator(if (index > 0) 16.dp else null)) { row() }
        }
    }

    /** Cells on a sheet let its glass through. */
    @Composable
    private fun fieldFill() =
        if (isDarkGlass) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.62f)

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
                color = MaterialTheme.colorScheme.primary,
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
        GroupRow(
            Modifier.toggleable(
                isOn, interactions, null,
                role = Role.Switch,
                onValueChange = onChange,
            ),
        ) {
            TwoLines(title, text)
            LiquidToggle(isOn, isPressed)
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
                tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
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
                    .background(fieldFill())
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
