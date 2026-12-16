package io.github.ambatucodedev.betah.core.ml

/** Asset names and tensor shapes of the aspect classifier (PRD 9.3, 9.4, 9.6). */
object AspectModelSpec {
    const val MODEL_ASSET = "aspect_classifier.tflite"
    const val VOCAB_ASSET = "vocab.txt"
    const val META_ASSET = "model_meta.json"

    /** Input is int32 `[1, MAX_TOKENS]`. */
    const val MAX_TOKENS = 32

    /** Output is float32 `[1, ASPECT_COUNT, LABEL_COUNT]`. */
    const val ASPECT_COUNT = 5
    const val LABEL_COUNT = 3
}

/** Asset names and tensor shapes of the trip risk model (PRD 10). */
object RiskModelSpec {
    const val MODEL_ASSET = "route_risk.tflite"
    const val META_ASSET = "risk_meta.json"

    /** Input is float32 `[1, FEATURE_COUNT]`, output is float32 `[1, 1]`. */
    const val FEATURE_COUNT = 5

    /** Feature order of the input tensor, the same as `FEATURES` in `ml/src/geovibe_ml/risk.py`. */
    val FEATURES = listOf(
        "distance_km",
        "hour",
        "is_holiday",
        "rain_mm_per_hour",
        "temperature_c"
    )
}
