package io.github.ambatucodedev.betah.core.ml

import android.content.res.AssetManager
import java.io.Closeable

internal interface AspectModelAssets {
    fun readMeta(): String

    fun readVocab(): String

    fun openRunner(): AspectModelRunner
}

internal interface AspectModelRunner : Closeable {
    fun run(tokens: IntArray): FloatArray
}

internal class AndroidAspectModelAssets(
    private val assets: AssetManager,
    private val modelAsset: String = AspectModelSpec.MODEL_ASSET,
    private val vocabAsset: String = AspectModelSpec.VOCAB_ASSET,
    private val metaAsset: String = AspectModelSpec.META_ASSET
) : AspectModelAssets {
    override fun readMeta(): String = readTextAsset(metaAsset)

    override fun readVocab(): String = readTextAsset(vocabAsset)

    override fun openRunner(): AspectModelRunner = CompiledModelRunner.open(assets, modelAsset)

    private fun readTextAsset(path: String): String =
        assets.open(path).bufferedReader().use { it.readText() }
}

internal class CompiledModelRunner private constructor(private val model: LiteRtModel) :
    AspectModelRunner {
    override fun run(tokens: IntArray): FloatArray {
        require(tokens.size == AspectModelSpec.MAX_TOKENS) {
            "expected ${AspectModelSpec.MAX_TOKENS} tokens, got ${tokens.size}"
        }
        model.input.writeInt(tokens)
        model.run()
        return model.output.readFloat()
    }

    override fun close() = model.close()

    companion object {
        fun open(assets: AssetManager, modelAsset: String): CompiledModelRunner =
            CompiledModelRunner(LiteRtModel.open(assets, modelAsset))
    }
}
