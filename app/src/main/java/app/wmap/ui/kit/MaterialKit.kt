package app.wmap.ui.kit

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wmap.R
import app.wmap.ui.SignalBars

/** Material 3 Expressive. */
object MaterialKit : DesignKit {
    override val bssidFont = FontFamily.Monospace
    override val rowGap = 2.dp
    override val hasAccessory = false

    // The default of AnimatedContent.
    override fun tabTransition() =
        fadeIn(tween(220, 90)) + scaleIn(tween(220, 90), 0.92f) togetherWith fadeOut(tween(90))

    @Composable
    override fun Root(
        tabs: List<Tab>,
        selected: Int,
        onSelect: (Int) -> Unit,
        accessory: IconAction,
        content: @Composable () -> Unit,
    ) = Surface(color = MaterialTheme.colorScheme.surface, content = content)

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
        Scaffold(
            modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surface,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                LargeFlexibleTopAppBar(
                    title = { Text(title) },
                    subtitle = subtitle?.let { { Text(it) } },
                    navigationIcon = {
                        if (onBack != null) {
                            BarButton(
                                IconAction(
                                    R.drawable.ic_arrow_back,
                                    stringResource(R.string.back),
                                    onClick = onBack,
                                ),
                            )
                        }
                    },
                    actions = { actions.forEach { BarButton(it) } },
                    scrollBehavior = scrollBehavior,
                )
            },
            bottomBar = {
                if (bottomBar != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = bottomBar,
                    )
                }
            },
            content = content,
        )
    }

    @Composable
    private fun BarButton(action: IconAction) {
        IconButton(action.onClick, enabled = !action.isBusy) {
            if (action.isBusy) {
                LoadingIndicator(Modifier.size(32.dp))
            } else {
                Icon(painterResource(action.icon), action.label)
            }
        }
    }

    @Composable
    override fun Header(text: String, modifier: Modifier) = Text(
        text,
        modifier = modifier
            .padding(start = 8.dp, top = 20.dp, bottom = 8.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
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
        val shapes = ListItemDefaults.segmentedShapes(index, count)
        val colors = ListItemDefaults.segmentedColors(
            containerColor = if (isCurrent) scheme.primaryContainer else scheme.surfaceContainer,
        )
        if (onClick == null) {
            SegmentedListItem(
                shapes = shapes,
                modifier = modifier,
                colors = colors,
                leadingContent = leading,
                supportingContent = supporting,
                content = title,
            )
        } else {
            SegmentedListItem(
                onClick = onClick,
                shapes = shapes,
                modifier = modifier,
                colors = colors,
                onLongClick = onLongClick,
                leadingContent = leading,
                trailingContent = details?.let {
                    {
                        IconButton(it.onClick) {
                            Icon(painterResource(R.drawable.ic_more_vert), it.label)
                        }
                    }
                },
                supportingContent = supporting,
                content = title,
            )
        }
    }

    @Composable
    override fun Signal(rssiDbm: Int) = SignalBars(rssiDbm)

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
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = when (tone) {
                Tone.NEUTRAL -> scheme.surfaceContainer
                Tone.INFO -> scheme.secondaryContainer
                Tone.SUCCESS -> scheme.primaryContainer
                Tone.ERROR -> scheme.errorContainer
            },
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) {
                        Icon(painterResource(icon), null, Modifier.size(28.dp))
                    } else {
                        LoadingIndicator()
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        if (text != null) Text(text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (actions.isNotEmpty() || content != null) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        if (content != null) {
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                content = content,
                            )
                        }
                        actions.forEach { Button(it, Modifier.align(Alignment.Bottom), null) }
                    }
                }
            }
        }
    }

    @Composable
    override fun Button(action: Action, modifier: Modifier, icon: Int?) {
        val content = @Composable {
            if (icon != null) Icon(painterResource(icon), null, Modifier.padding(end = 8.dp))
            Text(action.label, textAlign = TextAlign.Center)
        }
        when (action.role) {
            ButtonRole.MAIN -> Button(action.onClick, modifier, action.isEnabled) { content() }
            ButtonRole.SECONDARY ->
                FilledTonalButton(action.onClick, modifier, action.isEnabled) { content() }
            ButtonRole.PLAIN -> TextButton(action.onClick, modifier, action.isEnabled) { content() }
        }
    }

    @Composable
    override fun FloatingButton(action: Action) = Button(
        onClick = action.onClick,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        enabled = action.isEnabled,
    ) {
        Text(
            action.label,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }

    @Composable
    override fun Sheet(
        title: String,
        onDismiss: () -> Unit,
        content: @Composable ColumnScope.() -> Unit,
    ) = ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            content()
        }
    }

    @Composable
    override fun Dialog(
        title: String,
        text: String,
        confirm: Action,
        dismiss: Action,
        content: @Composable () -> Unit,
    ) = AlertDialog(
        onDismissRequest = dismiss.onClick,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(text)
                content()
            }
        },
        confirmButton = {
            TextButton(confirm.onClick, enabled = confirm.isEnabled) { Text(confirm.label) }
        },
        dismissButton = { TextButton(dismiss.onClick) { Text(dismiss.label) } },
    )

    @Composable
    override fun Group(rows: List<@Composable () -> Unit>) =
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { it() }
        }

    @Composable
    override fun PropertyRow(label: String, value: String) =
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(value)
        }

    @Composable
    override fun BssidRow(bssid: String, copy: IconAction) =
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                bssid,
                modifier = Modifier.weight(1f),
                fontFamily = bssidFont,
                style = MaterialTheme.typography.titleLarge,
            )
            BarButton(copy)
        }

    @Composable
    override fun FieldRow(label: String, state: TextFieldState) =
        OutlinedTextField(
            state = state,
            label = { Text(label) },
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
        )

    @Composable
    override fun SwitchRow(
        title: String,
        text: String,
        isOn: Boolean,
        onChange: (Boolean) -> Unit,
    ) = Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(isOn, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(isOn, onCheckedChange = null)
    }

    @Composable
    override fun OptionRow(title: String, text: String, isSelected: Boolean, onSelect: () -> Unit) =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .selectable(isSelected, role = Role.RadioButton, onClick = onSelect)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(isSelected, onClick = null)
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

    @Composable
    override fun PasswordField(state: TextFieldState, label: String) =
        OutlinedSecureTextField(state = state, label = { Text(label) })
}
