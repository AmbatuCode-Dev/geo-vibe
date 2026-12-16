package io.github.ambatucodedev.betah.core.ml

import io.github.ambatucodedev.betah.core.model.TripInput
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class RiskModelMetaJson(
    @SerialName("model_version") val modelVersion: String,
    val features: List<String>,
    val mean: List<Float>,
    val std: List<Float>
)

/** Version and the training mean and standard deviation used to standardize inputs (PRD 10). */
internal class RiskModelMetadata(
    val modelVersion: String,
    private val mean: FloatArray,
    private val std: FloatArray
) {
    /** [TripInput] in [RiskModelSpec.FEATURES] order, as `(x - mean) / std` in float32. */
    fun standardize(input: TripInput): FloatArray {
        val raw = floatArrayOf(
            input.distanceKm.toFloat(),
            input.hour.toFloat(),
            if (input.isHoliday) 1f else 0f,
            input.rainMmPerHour.toFloat(),
            input.temperatureC.toFloat()
        )
        return FloatArray(raw.size) { (raw[it] - mean[it]) / std[it] }
    }
}

internal object RiskModelMetaParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): RiskModelMetadata {
        val raw = json.decodeFromString(RiskModelMetaJson.serializer(), text)
        require(raw.modelVersion.isNotBlank()) { "model_version is blank" }
        require(raw.features == RiskModelSpec.FEATURES) {
            "features ${raw.features} != ${RiskModelSpec.FEATURES}"
        }
        require(raw.mean.size == RiskModelSpec.FEATURE_COUNT) {
            "expected ${RiskModelSpec.FEATURE_COUNT} means, got ${raw.mean.size}"
        }
        require(raw.std.size == RiskModelSpec.FEATURE_COUNT) {
            "expected ${RiskModelSpec.FEATURE_COUNT} standard deviations, got ${raw.std.size}"
        }
        require(raw.mean.all { it.isFinite() }) { "mean has a non-finite value" }
        require(raw.std.all { it.isFinite() && it > 0f }) { "std must be finite and positive" }
        return RiskModelMetadata(raw.modelVersion, raw.mean.toFloatArray(), raw.std.toFloatArray())
    }
}
