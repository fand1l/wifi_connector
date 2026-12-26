package app.wmap.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.wmap.ui.kit.Action
import app.wmap.ui.kit.LocalDesignKit
import app.wmap.ui.kit.Tone

/** @param icon null shows progress instead. */
@Composable
fun Notice(
    title: String,
    @DrawableRes icon: Int?,
    modifier: Modifier = Modifier,
    text: String? = null,
    tone: Tone = Tone.INFO,
    actions: List<Action> = emptyList(),
    content: (@Composable ColumnScope.() -> Unit)? = null,
) = LocalDesignKit.current.Card(title, modifier, tone, text, icon, actions, content)
