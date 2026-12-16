package io.github.ambatucodedev.betah.core.ml

import android.content.res.AssetManager
import java.io.Closeable

internal interface RiskModelAssets {
    fun readMeta(): String

    fun openRunner(): RiskModelRunner
}

internal interface RiskModelRunner : Closeable {
    /** Standardized features in, risk out. */
    fun run(features: FloatArray): Float
}

internal class AndroidRiskModelAssets(
    private val assets: AssetManager,
    private val modelAsset: String = RiskModelSpec.MODEL_ASSET,
    private val metaAsset: String = RiskModelSpec.META_ASSET
) : RiskModelAssets {
    override fun readMeta(): String = assets.open(metaAsset).bufferedReader().use { it.readText() }

    override fun openRunner(): RiskModelRunner = CompiledRiskModelRunner.open(assets, modelAsset)
}

internal class CompiledRiskModelRunner private constructor(private val model: LiteRtModel) :
    RiskModelRunner {
    override fun run(features: FloatArray): Float {
        require(features.size == RiskModelSpec.FEATURE_COUNT) {
            "expected ${RiskModelSpec.FEATURE_COUNT} features, got ${features.size}"
        }
        model.input.writeFloat(features)
        model.run()
        val output = model.output.readFloat()
        require(output.size == 1) { "expected 1 output value, got ${output.size}" }
        return output[0]
    }

    override fun close() = model.close()

    companion object {
        fun open(assets: AssetManager, modelAsset: String): CompiledRiskModelRunner =
            CompiledRiskModelRunner(LiteRtModel.open(assets, modelAsset))
    }
}
