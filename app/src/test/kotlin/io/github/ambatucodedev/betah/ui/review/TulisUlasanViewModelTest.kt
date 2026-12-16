package io.github.ambatucodedev.betah.ui.review

import androidx.lifecycle.SavedStateHandle
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.ReviewDraft
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.UserReview
import io.github.ambatucodedev.betah.core.model.UserReviews
import io.github.ambatucodedev.betah.core.testing.FakeAspectClassifier
import io.github.ambatucodedev.betah.core.testing.FakeUserReviews
import io.github.ambatucodedev.betah.ui.search.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TulisUlasanViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val placeId = "kopi-teduh"
    private val classifier = FakeAspectClassifier(
        predictions = mapOf(Aspect.WIFI to AspectPrediction(SentimentLabel.POSITIVE, 0.9f))
    )
    private val fake = FakeUserReviews(classifier)
    private val reviews = Recording(fake)

    /** Counts analyses and can make each call fail. */
    private class Recording(private val inner: UserReviews) : UserReviews by inner {
        val analyzed = mutableListOf<String>()
        var failGet = false
        var failSave = false
        var failDelete = false
        var saveMillis = 0L

        override suspend fun analyze(placeId: String, text: String): ReviewDraft {
            analyzed += text
            return inner.analyze(placeId, text)
        }

        override suspend fun get(placeId: String): UserReview? {
            if (failGet) throw IllegalStateException("db")
            return inner.get(placeId)
        }

        override suspend fun save(draft: ReviewDraft): UserReview {
            delay(saveMillis)
            if (failSave) throw IllegalStateException("db")
            return inner.save(draft)
        }

        override suspend fun delete(placeId: String) {
            if (failDelete) throw IllegalStateException("db")
            inner.delete(placeId)
        }
    }

    private fun viewModel(saved: SavedStateHandle = SavedStateHandle()) =
        TulisUlasanViewModel(placeId, reviews, saved, debounceMillis = 1_000)

    private val TulisUlasanViewModel.editing: TulisUlasanUiState.Editing
        get() = uiState.value as TulisUlasanUiState.Editing

    private fun TestScope.events(vm: TulisUlasanViewModel): List<TulisUlasanEvent> {
        val out = mutableListOf<TulisUlasanEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(out) }
        return out
    }

    private suspend fun storeReview(text: String = "Wifinya kencang."): UserReview {
        val draft = fake.analyze(placeId, text)
        return fake.save(
            draft.copy(
                sentences = draft.sentences.mapIndexed { i, s ->
                    if (i == 0) s.withCorrection(Aspect.CROWD, SentimentLabel.POSITIVE) else s
                }
            )
        )
    }

    @Test
    fun newReviewStartsEmpty() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val e = vm.editing
        assertEquals("", e.text)
        assertTrue(e.sentences.isEmpty())
        assertNull(e.savedAt)
        assertFalse(e.canSave)
        assertFalse(e.dirty)
    }

    @Test
    fun editLoadsSavedReview() = runTest(mainRule.dispatcher) {
        val stored = storeReview()
        val vm = viewModel()
        advanceUntilIdle()
        val e = vm.editing
        assertEquals(stored.text, e.text)
        assertEquals(stored.sentences, e.sentences)
        assertEquals(stored.sentences, e.saved)
        assertEquals(stored.savedAt, e.savedAt)
        assertFalse(e.dirty)
        assertTrue(e.canSave)
        assertTrue(reviews.analyzed.isEmpty())
    }

    @Test
    fun loadFailureShowsLoadFailedThenRetry() = runTest(mainRule.dispatcher) {
        storeReview()
        reviews.failGet = true
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(TulisUlasanUiState.LoadFailed, vm.uiState.value)
        reviews.failGet = false
        vm.onRetryLoad()
        advanceUntilIdle()
        assertTrue(vm.editing.savedAt != null)
    }

    @Test
    fun analyzesOneSecondAfterTyping() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("Wifinya kencang.")
        advanceTimeBy(999)
        runCurrent()
        assertTrue(vm.editing.sentences.isEmpty())
        assertFalse(vm.editing.canSave)
        advanceTimeBy(2)
        runCurrent()
        val e = vm.editing
        assertEquals(1, e.sentences.size)
        assertEquals(SentimentLabel.POSITIVE, e.sentences[0].label(Aspect.WIFI))
        assertTrue(e.canSave)
        assertTrue(e.dirty)
    }

    @Test
    fun typingAgainRestartsTheWait() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("Wifi")
        advanceTimeBy(500)
        vm.onTextChange("Wifinya kencang.")
        advanceUntilIdle()
        assertEquals(listOf("Wifinya kencang."), reviews.analyzed)
    }

    @Test
    fun cannotSaveWhileTextIsAhead() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("Wifinya kencang.")
        advanceUntilIdle()
        vm.onTextChange("Wifinya kencang. Sepi juga.")
        runCurrent()
        assertFalse(vm.editing.canSave)
        advanceUntilIdle()
        assertTrue(vm.editing.canSave)
        assertEquals(2, vm.editing.sentences.size)
    }

    @Test
    fun keepsCorrectionsOfUnchangedSentences() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("Sepi. Wifi lambat.")
        advanceUntilIdle()
        vm.onCorrect(0, Aspect.CROWD, SentimentLabel.POSITIVE)
        vm.onCorrect(1, Aspect.WIFI, SentimentLabel.NEGATIVE)
        vm.onTextChange("Sepi. Wifi lambat banget.")
        advanceUntilIdle()
        val e = vm.editing
        assertEquals(SentimentLabel.POSITIVE, e.sentences[0].corrected[Aspect.CROWD])
        assertTrue(e.sentences[1].corrected.isEmpty())
    }

    @Test
    fun tooLongTextIsNotAnalyzed() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("a".repeat(1001))
        advanceUntilIdle()
        assertTrue(vm.editing.tooLong)
        assertFalse(vm.editing.canSave)
        assertTrue(reviews.analyzed.isEmpty())
    }

    @Test
    fun blankTextClearsSentences() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("Wifinya kencang.")
        advanceUntilIdle()
        vm.onTextChange("   ")
        advanceUntilIdle()
        assertTrue(vm.editing.sentences.isEmpty())
        assertFalse(vm.editing.canSave)
        assertEquals(1, reviews.analyzed.size)
    }

    @Test
    fun modelUnavailableIsReported() = runTest(mainRule.dispatcher) {
        classifier.unavailable = true
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("Wifinya kencang.")
        advanceUntilIdle()
        val e = vm.editing
        assertFalse(e.modelAvailable)
        assertEquals(1, e.sentences.size)
        assertTrue(e.sentences[0].predicted.isEmpty())
    }

    @Test
    fun dirtyAfterTypingNotAfterUndo() = runTest(mainRule.dispatcher) {
        storeReview("Wifinya kencang.")
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("Wifinya kencang banget.")
        advanceTimeBy(500)
        assertTrue(vm.editing.dirty)
        // Undone before the AI reads again: nothing was re-analysed, the correction stays.
        vm.onTextChange("Wifinya kencang.")
        advanceUntilIdle()
        assertFalse(vm.editing.dirty)
        assertTrue(reviews.analyzed.isEmpty())
        assertTrue(vm.editing.canSave)
    }

    @Test
    fun saveStoresCorrectionsAndFinishes() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        val events = events(vm)
        advanceUntilIdle()
        vm.onTextChange("Wifinya lambat.")
        advanceUntilIdle()
        vm.onCorrect(0, Aspect.WIFI, SentimentLabel.NEGATIVE)
        assertFalse(vm.finished.value)
        vm.onSave()
        advanceUntilIdle()
        val stored = fake.reviews.getValue(placeId)
        assertEquals(SentimentLabel.NEGATIVE, stored.sentences[0].corrected[Aspect.WIFI])
        assertTrue(vm.finished.value)
        assertTrue(events.isEmpty())
    }

    @Test
    fun saveFailureKeepsTextAndSignals() = runTest(mainRule.dispatcher) {
        reviews.failSave = true
        val vm = viewModel()
        val events = events(vm)
        advanceUntilIdle()
        vm.onTextChange("Wifinya lambat.")
        advanceUntilIdle()
        vm.onSave()
        advanceUntilIdle()
        assertEquals(listOf(TulisUlasanEvent.SAVE_FAILED), events)
        assertEquals("Wifinya lambat.", vm.editing.text)
        assertFalse(vm.editing.busy)
        assertTrue(vm.editing.canSave)
        assertFalse(vm.finished.value)

        reviews.failSave = false
        vm.onSave()
        advanceUntilIdle()
        assertTrue(vm.finished.value)
    }

    @Test
    fun editsWhileSavingAreIgnored() = runTest(mainRule.dispatcher) {
        reviews.saveMillis = 1_000
        reviews.failSave = true
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTextChange("Wifinya lambat.")
        advanceUntilIdle()
        vm.onSave()
        runCurrent()
        assertTrue(vm.editing.busy)
        vm.onTextChange("Wifinya lambat. Sepi.")
        vm.onCorrect(0, Aspect.WIFI, SentimentLabel.NEGATIVE)
        advanceUntilIdle()
        // What was sent to storage is still what the form shows.
        assertEquals("Wifinya lambat.", vm.editing.text)
        assertTrue(vm.editing.sentences[0].corrected.isEmpty())
        assertTrue(vm.editing.canSave)
    }

    @Test
    fun deleteRemovesAndFinishes() = runTest(mainRule.dispatcher) {
        storeReview()
        val vm = viewModel()
        advanceUntilIdle()
        vm.onDelete()
        advanceUntilIdle()
        assertNull(fake.reviews[placeId])
        assertTrue(vm.finished.value)
    }

    @Test
    fun deleteFailureSignals() = runTest(mainRule.dispatcher) {
        storeReview()
        reviews.failDelete = true
        val vm = viewModel()
        val events = events(vm)
        advanceUntilIdle()
        vm.onDelete()
        advanceUntilIdle()
        assertTrue(fake.reviews.containsKey(placeId))
        assertEquals(listOf(TulisUlasanEvent.DELETE_FAILED), events)
        assertFalse(vm.editing.busy)
        assertFalse(vm.finished.value)
    }

    @Test
    fun keepsTextAfterProcessDeath() = runTest(mainRule.dispatcher) {
        val saved = SavedStateHandle()
        val first = viewModel(saved)
        advanceUntilIdle()
        first.onTextChange("Wifinya kencang.")
        advanceUntilIdle()

        // A new view model with the same handle stands in for the restored process.
        val restored =
            viewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any>(it) }))
        advanceUntilIdle()
        val e = restored.editing
        assertEquals("Wifinya kencang.", e.text)
        assertTrue(e.dirty)
        assertEquals(1, e.sentences.size)
        assertTrue(e.canSave)
    }

    @Test
    fun keepsEditedTextOfStoredReviewAfterProcessDeath() = runTest(mainRule.dispatcher) {
        val stored = storeReview("Wifinya kencang.")
        val saved = SavedStateHandle()
        val first = viewModel(saved)
        advanceUntilIdle()
        first.onTextChange("Wifinya kencang. Sepi.")
        advanceUntilIdle()

        val restored =
            viewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any>(it) }))
        advanceUntilIdle()
        val e = restored.editing
        assertEquals("Wifinya kencang. Sepi.", e.text)
        assertEquals(stored.savedAt, e.savedAt)
        assertTrue(e.dirty)
    }
}
