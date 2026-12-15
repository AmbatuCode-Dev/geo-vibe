package io.github.ambatucodedev.betah.ui.detail

import io.github.ambatucodedev.betah.core.model.UserReview

/** The user's own review of the place on Detail (PRD P1-5). */
sealed interface OwnReviewState {
    data object Loading : OwnReviewState

    /** No review yet: Detail offers "Tulis ulasan". */
    data object None : OwnReviewState

    data class Present(val review: UserReview) : OwnReviewState

    /** The review could not be read; Detail shows neither the card nor the button. */
    data object Failed : OwnReviewState
}
