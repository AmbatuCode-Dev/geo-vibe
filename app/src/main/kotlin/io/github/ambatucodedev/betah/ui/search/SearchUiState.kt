package io.github.ambatucodedev.betah.ui.search

import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.SearchOutcome

sealed interface AreasState {
    data object Loading : AreasState

    data class Ready(val areas: List<Area>) : AreasState

    data object Failed : AreasState
}

/** Search problems about the text. They stay on Cari so the text is never lost (PRD 6). */
enum class CariError {
    NO_ASPECT,
    TOO_LONG,
    CLASSIFIER_UNAVAILABLE
}

sealed interface ResultState {
    data object Idle : ResultState

    /** Hasil is searching by itself: after process death, a retry, or "tanpa filter harga". */
    data object Loading : ResultState

    /**
     * @property form The form the search used, for the query summary on Hasil.
     * @property position The phone's position the search used; `null` when it used an area. Detail
     * measures from it too, so both screens show the same distance.
     */
    data class Done(
        val outcome: SearchOutcome,
        val form: SearchForm,
        val position: GeoPoint? = null
    ) : ResultState
}

/**
 * @property lostPosition The last search wanted the phone's position but had to use the area. Hasil
 * and Detail say so: after process death the user never saw the message on Cari.
 */
data class SearchUiState(
    val form: SearchForm = SearchForm(),
    val areas: AreasState = AreasState.Loading,
    val cariError: CariError? = null,
    val isSearchingFromCari: Boolean = false,
    val result: ResultState = ResultState.Idle,
    val gps: GpsState = GpsState.Off,
    val lostPosition: Boolean = false
) {
    val selectedArea: Area?
        get() = (areas as? AreasState.Ready)?.areas?.firstOrNull { it.id == form.areaId }

    val canSubmit: Boolean
        get() = form.canSubmit && selectedArea != null && !isSearchingFromCari &&
            gps != GpsState.Locating
}
