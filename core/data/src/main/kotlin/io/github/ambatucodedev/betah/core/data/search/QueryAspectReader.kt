package io.github.ambatucodedev.betah.core.data.search

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.Tokenizer
import kotlinx.coroutines.CancellationException

internal sealed interface AspectReading {
    data class Read(val aspects: Set<RequestedAspect>, val classifierFailed: Boolean) :
        AspectReading

    data object TooLong : AspectReading

    data object NothingRead : AspectReading

    data object ClassifierUnavailable : AspectReading
}

/** Decides which aspects a query asks for, from the buttons and the text (PRD 5.4, P0-2). */
internal class QueryAspectReader(private val classifier: AspectClassifier) {
    suspend fun read(query: SearchQuery): AspectReading {
        val buttons = query.requestedAspects
        if (query.text.isBlank()) return AspectReading.Read(buttons, classifierFailed = false)
        if (Tokenizer.isTooLong(query.text)) return AspectReading.TooLong

        val predictions = try {
            classifier.predict(query.text)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A model failure must not stop the search when buttons were used (PRD 6).
            return if (buttons.isEmpty()) {
                AspectReading.ClassifierUnavailable
            } else {
                AspectReading.Read(buttons, classifierFailed = true)
            }
        }

        val aspects = merge(buttons, fromPredictions(predictions))
        return if (aspects.isEmpty()) {
            AspectReading.NothingRead
        } else {
            AspectReading.Read(aspects, classifierFailed = false)
        }
    }

    companion object {
        /**
         * A positive label is a wish for that aspect. A negative crowd label is a wish for a lively
         * place; other negative labels are not wishes (PRD 5.4).
         */
        fun fromPredictions(predictions: Map<Aspect, AspectPrediction>): Set<RequestedAspect> =
            predictions.mapNotNull { (aspect, prediction) ->
                when (prediction.label) {
                    SentimentLabel.POSITIVE -> RequestedAspect.entries.first {
                        it.aspect == aspect && it.wantedLabel == SentimentLabel.POSITIVE
                    }

                    SentimentLabel.NEGATIVE ->
                        if (aspect == Aspect.CROWD) RequestedAspect.LIVELY else null

                    SentimentLabel.NONE -> null
                }
            }.toSet()

        /** When the text and the buttons disagree on an aspect, the buttons win. */
        fun merge(buttons: Set<RequestedAspect>, fromText: Set<RequestedAspect>) =
            buttons + fromText.filter { text -> buttons.none { it.aspect == text.aspect } }
    }
}
