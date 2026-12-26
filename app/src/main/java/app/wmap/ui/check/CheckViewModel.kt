package app.wmap.ui.check

import android.net.Network
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.wmap.check.InternetResult
import app.wmap.check.NetworkProbe
import app.wmap.check.Speed
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CheckUiState(
    /** Null while the check is running. */
    val internet: InternetResult? = null,
    val speed: Speed = Speed(),
    val isMeasuringSpeed: Boolean = false,
    /** Null until a measurement has run to the end. */
    val speedOutcome: Boolean? = null,
) {
    val speedFailed: Boolean get() = speedOutcome == false
}

@HiltViewModel
class CheckViewModel @Inject constructor(private val probe: NetworkProbe) : ViewModel() {
    private val _uiState = MutableStateFlow(CheckUiState())
    val uiState: StateFlow<CheckUiState> = _uiState.asStateFlow()

    private var internetJob: Job? = null
    private var speedJob: Job? = null

    /** Results belong to one network, so a new one starts from scratch. */
    fun onNetworkChanged(network: Network?) {
        speedJob?.cancel()
        _uiState.value = CheckUiState()
        if (network != null) checkInternet(network) else internetJob?.cancel()
    }

    fun checkInternet(network: Network) {
        internetJob?.cancel()
        _uiState.update { it.copy(internet = null) }
        internetJob = viewModelScope.launch {
            val result = probe.checkInternet(network)
            _uiState.update { it.copy(internet = result) }
        }
    }

    fun measureSpeed(network: Network) {
        speedJob?.cancel()
        _uiState.update { it.copy(speed = Speed(), isMeasuringSpeed = true, speedOutcome = null) }
        speedJob = viewModelScope.launch {
            probe.measureSpeed(network)
                .catch { error ->
                    if (error !is IOException) throw error
                    _uiState.update { it.copy(speedOutcome = false) }
                }
                .collect { speed -> _uiState.update { it.copy(speed = speed) } }
            _uiState.update {
                it.copy(isMeasuringSpeed = false, speedOutcome = it.speedOutcome ?: true)
            }
        }
    }

    fun stopSpeed() {
        speedJob?.cancel()
        _uiState.update { it.copy(isMeasuringSpeed = false) }
    }
}
