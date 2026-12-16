package io.github.ambatucodedev.betah.ui.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ambatucodedev.betah.BetahApplication
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.ReviewDraft
import io.github.ambatucodedev.betah.core.model.ReviewSentence
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.UserReviews
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface TulisUlasanUiState {
    data object Loading : TulisUlasanUiState

    /** The stored review could not be read; no form, so nothing can overwrite it. */
    data object LoadFailed : TulisUlasanUiState

    data class Editing(
        val text: String,
        val sentences: List<ReviewSentence>,
        /** Sentences of the stored review; empty in New mode. */
        val saved: List<ReviewSentence>,
        /** When the stored review was saved; non-null means Edit mode. */
        val savedAt: Instant?,
        val modelAvailable: Boolean,
        /** The AI is reading the text now. */
        val reading: Boolean,
        val tooLong: Boolean,
        val canSave: Boolean,
        /** Text or corrections differ from what was opened. */
        val dirty: Boolean,
        /** A save or delete is running. */
        val busy: Boolean
    ) : TulisUlasanUiState
}

enum class TulisUlasanEvent { SAVE_FAILED, DELETE_FAILED }

/**
 * Writes or edits the user's review of one place (PRD P1-5). The AI reads the text
 * [debounceMillis] after typing stops; corrections of sentences that did not change are kept.
 */
class TulisUlasanViewModel(
    private val placeId: String,
    private val reviews: UserReviews,
    private val savedState: SavedStateHandle,
    private val debounceMillis: Long = 1_000
) : ViewModel() {

    private data class Form(
        val text: String = "",
        val sentences: List<ReviewSentence> = emptyList(),
        /** The text [sentences] were read from. */
        val draftText: String = "",
        val modelVersion: String? = null,
        val modelAvailable: Boolean = true,
        val reading: Boolean = false,
        val busy: Boolean = false
    )

    private val state = MutableStateFlow<TulisUlasanUiState>(TulisUlasanUiState.Loading)
    val uiState: StateFlow<TulisUlasanUiState> = state.asStateFlow()

    private val eventChannel = Channel<TulisUlasanEvent>(Channel.BUFFERED)
    val events: Flow<TulisUlasanEvent> = eventChannel.receiveAsFlow()

    private val finishedState = MutableStateFlow(false)

    /**
     * The review was saved or deleted, so the screen should close. State rather than an event: a
     * rotation, or a snackbar still on screen, cannot lose or delay it.
     */
    val finished: StateFlow<Boolean> = finishedState.asStateFlow()

    private var form = Form()
    private var initialText = ""
    private var initialCorrections: List<Map<Aspect, SentimentLabel>> = emptyList()
    private var saved: List<ReviewSentence> = emptyList()
    private var savedAt: Instant? = null

    private var loadJob: Job? = null
    private var readJob: Job? = null

    init {
        load()
    }

    fun onRetryLoad() = load()

    fun onTextChange(text: String) {
        // While a save or delete runs the form is frozen, or the edit would be lost on close.
        if (state.value !is TulisUlasanUiState.Editing || form.busy) return
        readJob?.cancel()
        form = form.copy(text = text, reading = false)
        savedState[TEXT_KEY] = text
        when {
            text.isBlank() -> form = form.copy(sentences = emptyList(), draftText = text)

            text.length > ReviewDraft.MAX_TEXT_LENGTH || text == form.draftText -> Unit

            else -> readJob = viewModelScope.launch {
                delay(debounceMillis)
                read(text)
            }
        }
        publish()
    }

    fun onCorrect(sentenceIndex: Int, aspect: Aspect, label: SentimentLabel) {
        if (form.busy) return
        val sentence = form.sentences.getOrNull(sentenceIndex) ?: return
        val aiLabel = sentence.predicted[aspect]?.label ?: SentimentLabel.NONE
        val updated = if (label == aiLabel) {
            sentence.copy(corrected = sentence.corrected - aspect)
        } else {
            sentence.withCorrection(aspect, label)
        }
        form = form.copy(
            sentences = form.sentences.toMutableList().also { it[sentenceIndex] = updated }
        )
        publish()
    }

    fun onSave() {
        val current = state.value as? TulisUlasanUiState.Editing ?: return
        if (!current.canSave) return
        form = form.copy(busy = true)
        publish()
        viewModelScope.launch {
            try {
                reviews.save(ReviewDraft(placeId, form.text, form.sentences, form.modelVersion))
                finishedState.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                form = form.copy(busy = false)
                publish()
                eventChannel.send(TulisUlasanEvent.SAVE_FAILED)
            }
        }
    }

    fun onDelete() {
        if (state.value !is TulisUlasanUiState.Editing || form.busy) return
        form = form.copy(busy = true)
        publish()
        viewModelScope.launch {
            try {
                reviews.delete(placeId)
                finishedState.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                form = form.copy(busy = false)
                publish()
                eventChannel.send(TulisUlasanEvent.DELETE_FAILED)
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        state.value = TulisUlasanUiState.Loading
        loadJob = viewModelScope.launch {
            val review = try {
                reviews.get(placeId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                state.value = TulisUlasanUiState.LoadFailed
                return@launch
            }
            form = if (review == null) {
                Form()
            } else {
                Form(
                    text = review.text,
                    sentences = review.sentences,
                    draftText = review.text,
                    modelVersion = review.modelVersion,
                    modelAvailable = review.modelVersion != null || review.sentences.isEmpty()
                )
            }
            initialText = form.text
            initialCorrections = form.sentences.map { it.corrected }
            saved = review?.sentences.orEmpty()
            savedAt = review?.savedAt
            publish()
            // Text typed before the process died wins over the stored review; it reads as unsaved.
            savedState.get<String>(TEXT_KEY)?.takeIf { it != form.text }?.let(::onTextChange)
        }
    }

    private suspend fun read(text: String) {
        form = form.copy(reading = true)
        publish()
        try {
            val draft = reviews.analyze(placeId, text)
            form = form.copy(
                sentences = carryCorrections(form.sentences, draft.sentences),
                draftText = text,
                modelVersion = draft.modelVersion,
                modelAvailable = draft.modelVersion != null,
                reading = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The contract says analyze does not throw for model failures; anything else keeps
            // the earlier sentences and asks the user to label by hand.
            form = form.copy(modelAvailable = false, reading = false)
        }
        publish()
    }

    private fun publish() {
        val f = form
        val tooLong = f.text.length > ReviewDraft.MAX_TEXT_LENGTH
        state.value = TulisUlasanUiState.Editing(
            text = f.text,
            sentences = f.sentences,
            saved = saved,
            savedAt = savedAt,
            modelAvailable = f.modelAvailable,
            reading = f.reading,
            tooLong = tooLong,
            canSave = f.text.isNotBlank() && !tooLong && !f.reading && f.draftText == f.text &&
                !f.busy,
            dirty = f.text != initialText || f.sentences.map { it.corrected } != initialCorrections,
            busy = f.busy
        )
    }

    companion object {
        internal const val TEXT_KEY = "tulis_ulasan_text"

        fun factory(placeId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BetahApplication).container
                TulisUlasanViewModel(placeId, container.userReviews, createSavedStateHandle())
            }
        }
    }
}
