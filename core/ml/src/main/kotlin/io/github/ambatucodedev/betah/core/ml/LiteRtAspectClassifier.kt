package io.github.ambatucodedev.betah.core.ml

import android.content.res.AssetManager
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.ModelUnavailableException
import io.github.ambatucodedev.betah.core.model.Tokenizer
import io.github.ambatucodedev.betah.core.model.Vocabulary
import java.io.Closeable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * On-device LiteRT implementation of [AspectClassifier] (PRD 9.3, 9.4, 9.6).
 *
 * Loads the model bundle lazily on first inference so failures are reported as
 * [ModelUnavailableException] rather than crashing application startup.
 */
class LiteRtAspectClassifier internal constructor(
    private val assets: AspectModelAssets,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : AspectClassifier,
    Closeable {
    constructor(
        assets: AssetManager,
        dispatcher: CoroutineDispatcher = Dispatchers.Default
    ) : this(AndroidAspectModelAssets(assets), dispatcher)

    private class LoadedModel(
        val meta: AspectModelMetadata,
        val vocabulary: Vocabulary,
        val runner: AspectModelRunner
    )

    private val lock = Any()

    @Volatile
    private var closed = false

    @Volatile
    private var loaded: LoadedModel? = null

    @Volatile
    private var cachedVersion: String? = null

    override val modelVersion: String
        get() = cachedVersion ?: if (closed) {
            UNAVAILABLE_VERSION
        } else {
            synchronized(lock) {
                cachedVersion ?: runCatching {
                    AspectModelMetaParser.parse(assets.readMeta()).modelVersion
                }.getOrNull()?.also { cachedVersion = it } ?: UNAVAILABLE_VERSION
            }
        }

    override suspend fun predict(text: String): Map<Aspect, AspectPrediction> =
        withContext(dispatcher) {
            ensureActive()
            synchronized(lock) {
                if (closed) throw ModelUnavailableException("aspect classifier is closed")
                val model = loaded ?: loadLocked()
                try {
                    val tokens = Tokenizer.encode(text, model.vocabulary)
                    val probabilities = model.runner.run(tokens)
                    AspectOutputDecoder.decode(probabilities, model.meta.thresholds)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: VirtualMachineError) {
                    throw e
                } catch (e: Throwable) {
                    throw ModelUnavailableException("aspect classifier inference failed", e)
                }
            }
        }

    override fun close() {
        closed = true
        synchronized(lock) {
            val existing = loaded
            loaded = null
            if (existing != null) {
                runCatching { existing.runner.close() }
            }
        }
    }

    private fun loadLocked(): LoadedModel {
        var runner: AspectModelRunner? = null
        try {
            val meta = AspectModelMetaParser.parse(assets.readMeta())
            val vocabulary = Vocabulary.parse(assets.readVocab())
            require(vocabulary.size == meta.vocabSize) {
                "vocab.txt has ${vocabulary.size} entries, expected ${meta.vocabSize}"
            }
            runner = assets.openRunner()
            cachedVersion = meta.modelVersion
            return LoadedModel(meta, vocabulary, runner).also { loaded = it }
        } catch (e: CancellationException) {
            runCatching { runner?.close() }
            throw e
        } catch (e: VirtualMachineError) {
            runCatching { runner?.close() }
            throw e
        } catch (e: Throwable) {
            runCatching { runner?.close() }
            throw ModelUnavailableException("aspect classifier model could not be loaded", e)
        }
    }

    private companion object {
        const val UNAVAILABLE_VERSION = "unavailable"
    }
}
