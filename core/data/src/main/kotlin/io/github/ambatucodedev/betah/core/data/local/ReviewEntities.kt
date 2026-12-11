package io.github.ambatucodedev.betah.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * The user's own reviews (PRD 12.1 `reviews`, P1-5). Bundled reviews are not stored here; see
 * docs/adr/0005. One review per place.
 */
@Entity(tableName = "reviews", indices = [Index(value = ["place_id"], unique = true)])
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "place_id") val placeId: String,
    val text: String,
    val source: String = SOURCE_USER,
    /** Epoch milliseconds of the last save. */
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "is_user") val isUser: Boolean = true,
    @ColumnInfo(name = "consent_ref") val consentRef: String? = null,
    val license: String? = null
) {
    companion object {
        const val SOURCE_USER = "user"
    }
}

/** The sentences of a review, in order. A quote or a label always refers to one sentence. */
@Entity(tableName = "review_sentences", primaryKeys = ["review_id", "sentence_id"])
data class ReviewSentenceEntity(
    @ColumnInfo(name = "review_id") val reviewId: Long,
    @ColumnInfo(name = "sentence_id") val sentenceId: Int,
    val text: String
)

/**
 * One aspect of one sentence (PRD 12.1 `review_aspects`). [label] is the model's prediction and
 * never changes; [correctedLabel] is the user's correction, stored separately (P1-5). Both use the
 * label keys `none`, `neg`, and `pos`.
 */
@Entity(tableName = "review_aspects", primaryKeys = ["review_id", "sentence_id", "aspect"])
data class ReviewAspectEntity(
    @ColumnInfo(name = "review_id") val reviewId: Long,
    @ColumnInfo(name = "sentence_id") val sentenceId: Int,
    val aspect: String,
    /** `null` when the model could not be loaded. */
    val label: String?,
    @ColumnInfo(name = "corrected_label") val correctedLabel: String?,
    val confidence: Float?,
    @ColumnInfo(name = "model_version") val modelVersion: String?
)
