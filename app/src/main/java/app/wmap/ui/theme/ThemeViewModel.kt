package app.wmap.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.wmap.data.ThemeSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ThemeViewModel @Inject constructor(private val settings: ThemeSettings) : ViewModel() {
    /** Null until the setting is read, so that the app never flashes the wrong theme. */
    val theme: StateFlow<AppTheme?> = settings.themeId
        .map(AppThemes::byId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun select(theme: AppTheme) {
        viewModelScope.launch { settings.save(theme.id) }
    }
}
