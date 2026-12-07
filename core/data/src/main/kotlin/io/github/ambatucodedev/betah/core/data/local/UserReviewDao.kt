package io.github.ambatucodedev.betah.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class UserReviewDao {
    @Query("SELECT * FROM reviews WHERE place_id = :placeId")
    abstract suspend fun review(placeId: String): ReviewEntity?

    @Query("SELECT * FROM review_sentences WHERE review_id = :reviewId ORDER BY sentence_id")
    abstract suspend fun sentences(reviewId: Long): List<ReviewSentenceEntity>

    @Query("SELECT * FROM review_aspects WHERE review_id = :reviewId")
    abstract suspend fun aspects(reviewId: Long): List<ReviewAspectEntity>

    /** Replaces the review of the same place with [review] and its rows, in one transaction. */
    @Transaction
    open suspend fun replace(
        review: ReviewEntity,
        sentences: List<ReviewSentenceEntity>,
        aspects: List<ReviewAspectEntity>
    ): Long {
        delete(review.placeId)
        val id = insertReview(review.copy(id = 0))
        insertSentences(sentences.map { it.copy(reviewId = id) })
        insertAspects(aspects.map { it.copy(reviewId = id) })
        return id
    }

    /** Deletes the review of [placeId] with its sentences and corrections. */
    @Transaction
    open suspend fun delete(placeId: String) {
        val id = review(placeId)?.id ?: return
        deleteAspects(id)
        deleteSentences(id)
        deleteReview(id)
    }

    @Insert
    protected abstract suspend fun insertReview(review: ReviewEntity): Long

    @Insert
    protected abstract suspend fun insertSentences(sentences: List<ReviewSentenceEntity>)

    @Insert
    protected abstract suspend fun insertAspects(aspects: List<ReviewAspectEntity>)

    @Query("DELETE FROM review_aspects WHERE review_id = :reviewId")
    protected abstract suspend fun deleteAspects(reviewId: Long)

    @Query("DELETE FROM review_sentences WHERE review_id = :reviewId")
    protected abstract suspend fun deleteSentences(reviewId: Long)

    @Query("DELETE FROM reviews WHERE id = :reviewId")
    protected abstract suspend fun deleteReview(reviewId: Long)
}
