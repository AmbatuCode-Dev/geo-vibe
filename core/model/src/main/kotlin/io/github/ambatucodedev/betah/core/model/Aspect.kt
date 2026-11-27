package io.github.ambatucodedev.betah.core.model

/**
 * Review aspects scored by the app.
 *
 * The declaration order is the aspect axis of the classifier output (PRD 9.4) and must not change
 * without retraining the model. [key] is the column name used in the labelled CSV and
 * `model_meta.json`.
 */
enum class Aspect(val key: String) {
    POWER_OUTLET("colokan"),
    WIFI("wifi"),
    PRICE("harga"),
    CROWD("keramaian"),
    PARKING("parkir")
}

/**
 * Per-aspect label predicted for one sentence.
 *
 * The declaration order is the label axis of the classifier output (PRD 9.4). For [Aspect.CROWD],
 * [POSITIVE] means quiet (PRD 5.4).
 */
enum class SentimentLabel(val key: String) {
    NONE("none"),
    NEGATIVE("neg"),
    POSITIVE("pos")
}
