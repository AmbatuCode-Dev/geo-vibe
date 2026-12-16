package io.github.ambatucodedev.betah.ui.detail

import io.github.ambatucodedev.betah.core.model.PlaceDetail
import io.github.ambatucodedev.betah.core.model.Weather

sealed interface DetailUiState {
    data object Loading : DetailUiState

    /**
     * @property offline Comes from the query, so Simulasi's offline mode disables the route button.
     * @property weather The weather the trip risk was computed with; `null` hides the weather line.
     */
    data class Loaded(val detail: PlaceDetail, val offline: Boolean, val weather: Weather? = null) :
        DetailUiState

    data object NotFound : DetailUiState

    /** The bundled data could not be read (PRD 6: show the error and a retry). */
    data object Failed : DetailUiState

    /** No search to see the place from, for example a restored form that cannot be searched. */
    data object NoQuery : DetailUiState
}
