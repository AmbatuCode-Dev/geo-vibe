package io.github.ambatucodedev.betah.core.ml

import android.content.res.AssetManager
import io.github.ambatucodedev.betah.core.model.ModelUnavailableException
import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.TripInput
import java.io.Closeable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Model 2, the trip risk MLP, on LiteRT (PRD 10, P1-6).
 *
 * The model loads on first use. Any load or inference failure, or an output outside `0..1`, is
 * reported as [ModelUnavailableException], and the search then uses the MVP rules instead.
 */
class LiteRtRiskPredictor internal constructor(
    private val assets: RiskModelAssets,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : RiskPredictor,
    Closeable {
    constructor(
        assets: AssetManager,
        dispatcher: CoroutineDispatcher = Dispatchers.Default
    ) : this(AndroidRiskModelAssets(assets), dispatcher)

    private class LoadedModel(val meta: RiskModelMetadata, val runner: RiskModelRunner)

    private val lock = Any()

    @Volatile
    private var closed = false

    private var loaded: LoadedModel? = null

    override suspend fun predict(input: TripInput): Float = withContext(dispatcher) {
        ensureActive()
        synchronized(lock) {
            if (closed) throw ModelUnavailableException("risk model is closed")
            val model = loaded ?: loadLocked()
            try {
                val risk = model.runner.run(model.meta.standardize(input))
                require(risk.isFinite() && risk in 0f..1f) { "risk $risk is outside 0..1" }
                risk
            } catch (e: CancellationException) {
                throw e
            } catch (e: VirtualMachineError) {
                throw e
            } catch (e: Throwable) {
                throw ModelUnavailableException("risk model inference failed", e)
            }
        }
    }

    override fun close() {
        closed = true
        synchronized(lock) {
            val existing = loaded
            loaded = null
            if (existing != null) runCatching { existing.runner.close() }
        }
    }

    private fun loadLocked(): LoadedModel {
        var runner: RiskModelRunner? = null
        try {
            val meta = RiskModelMetaParser.parse(assets.readMeta())
            runner = assets.openRunner()
            return LoadedModel(meta, runner).also { loaded = it }
        } catch (e: CancellationException) {
            runCatching { runner?.close() }
            throw e
        } catch (e: VirtualMachineError) {
            runCatching { runner?.close() }
            throw e
        } catch (e: Throwable) {
            runCatching { runner?.close() }
            throw ModelUnavailableException("risk model could not be loaded", e)
        }
    }
}
