package io.github.ambatucodedev.betah.ui.about

import android.content.res.AssetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Reads a bundled license text. Throws [IOException] when the file can't be read. */
fun interface LicenseTextSource {
    suspend fun read(assetPath: String): String
}

/** Reads license texts from the APK's assets, off the main thread. */
class AssetLicenseTextSource(private val assets: AssetManager) : LicenseTextSource {
    override suspend fun read(assetPath: String): String = withContext(Dispatchers.IO) {
        assets.open(assetPath).bufferedReader().use { it.readText() }
    }
}

sealed interface LisensiUiState {
    data object Loading : LisensiUiState

    data class Loaded(val text: String) : LisensiUiState

    data object Failed : LisensiUiState
}

/** Loads the full text of one bundled license for the Lisensi screen. */
class LisensiViewModel(private val license: AppLicense, private val source: LicenseTextSource) :
    ViewModel() {

    private val _uiState = MutableStateFlow<LisensiUiState>(LisensiUiState.Loading)
    val uiState: StateFlow<LisensiUiState> = _uiState.asStateFlow()

    private var job: Job? = null

    init {
        load()
    }

    fun onRetry() = load()

    private fun load() {
        job?.cancel()
        _uiState.value = LisensiUiState.Loading
        job = viewModelScope.launch {
            _uiState.value = try {
                LisensiUiState.Loaded(reflowLicense(source.read(license.assetPath)))
            } catch (_: IOException) {
                LisensiUiState.Failed
            }
        }
    }

    companion object {
        fun factory(license: AppLicense): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                LisensiViewModel(license, AssetLicenseTextSource(this[APPLICATION_KEY]!!.assets))
            }
        }
    }
}
