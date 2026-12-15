package io.github.ambatucodedev.betah.core.ml

import android.content.res.AssetManager
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.TensorBuffer
import java.io.Closeable

/** A LiteRT model from the assets with one input and one output tensor, run on the CPU. */
internal class LiteRtModel private constructor(
    private val model: CompiledModel,
    val input: TensorBuffer,
    val output: TensorBuffer
) : Closeable {
    private val inputs = listOf(input)
    private val outputs = listOf(output)

    fun run() = model.run(inputs, outputs)

    override fun close() {
        runCatching { input.close() }
        runCatching { output.close() }
        runCatching { model.close() }
    }

    companion object {
        fun open(assets: AssetManager, modelAsset: String): LiteRtModel {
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
                return LiteRtModel(model, inputBuffers.single(), outputBuffers.single())
            } catch (t: Throwable) {
                (inputBuffers + outputBuffers).forEach { runCatching { it.close() } }
                runCatching { model.close() }
                throw t
            }
        }
    }
}
