package io.github.ambatucodedev.betah.core.ml

import android.content.res.AssetManager
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.TensorBuffer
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

internal class CompiledModelRunner private constructor(
    private val model: CompiledModel,
    private val inputBuffers: List<TensorBuffer>,
    private val outputBuffers: List<TensorBuffer>
) : AspectModelRunner {
    override fun run(tokens: IntArray): FloatArray {
        require(tokens.size == AspectModelSpec.MAX_TOKENS) {
            "expected ${AspectModelSpec.MAX_TOKENS} tokens, got ${tokens.size}"
        }
        inputBuffers.first().writeInt(tokens)
        model.run(inputBuffers, outputBuffers)
        return outputBuffers.first().readFloat()
    }

    override fun close() {
        closeAll(inputBuffers)
        closeAll(outputBuffers)
        runCatching { model.close() }
    }

    companion object {
        fun open(assets: AssetManager, modelAsset: String): CompiledModelRunner {
            val model = CompiledModel.create(
                assets,
                modelAsset,
                CompiledModel.Options(Accelerator.CPU)
            )
            var inputBuffers: List<TensorBuffer> = emptyList()
            var outputBuffers: List<TensorBuffer> = emptyList()
            try {
                inputBuffers = model.createInputBuffers()
                require(inputBuffers.size == 1) {
                    "expected 1 input tensor, got ${inputBuffers.size}"
                }
                outputBuffers = model.createOutputBuffers()
                require(outputBuffers.size == 1) {
                    "expected 1 output tensor, got ${outputBuffers.size}"
                }
                return CompiledModelRunner(model, inputBuffers, outputBuffers)
            } catch (t: Throwable) {
                closeAll(inputBuffers)
                closeAll(outputBuffers)
                runCatching { model.close() }
                throw t
            }
        }

        private fun closeAll(buffers: List<TensorBuffer>) {
            for (buffer in buffers) {
                runCatching { buffer.close() }
            }
        }
    }
}
