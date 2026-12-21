package io.github.ambatucodedev.betah.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.UserReview
import io.github.ambatucodedev.betah.ui.review.DeleteReviewDialog
import io.github.ambatucodedev.betah.ui.review.ReviewLabelChip
import io.github.ambatucodedev.betah.ui.review.TextAction
import io.github.ambatucodedev.betah.ui.review.cardAspects
import io.github.ambatucodedev.betah.ui.review.savedOnLabel
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme
import java.time.ZoneId

/**
 * The user's own review on Detail (PRD P1-5, Figma 120:1137): "Tulis ulasan" without one, the
 * Ulasanmu card with one, and nothing while it loads or when it could not be read.
 */
@Composable
internal fun OwnReviewSection(
    state: OwnReviewState,
    onWriteReview: () -> Unit,
    onDelete: () -> Unit
) {
    when (state) {
        OwnReviewState.Loading, OwnReviewState.Failed -> Unit

        OwnReviewState.None -> OutlineIconButton(
            text = "Tulis ulasan",
            icon = R.drawable.ic_format_quote,
            onClick = onWriteReview
        )

        is OwnReviewState.Present -> OwnReviewCard(state.review, onEdit = onWriteReview, onDelete)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnReviewCard(review: UserReview, onEdit: () -> Unit, onDelete: () -> Unit) {
    val colors = BetahTheme.colors
    var deleteOpen by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(
                start = BetahSpacing.lg,
                end = BetahSpacing.lg,
                top = BetahSpacing.lg,
                bottom = BetahSpacing.xs
            ),
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)
    ) {
        Text(
            text = "Ulasanmu",
            style = BetahTheme.typography.title,
            color = colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "${savedOnLabel(review.savedAt, ZoneId.systemDefault())} · cuma di HP ini",
            style = BetahTheme.typography.caption,
            color = colors.muted
        )
        Text(text = review.text, style = BetahTheme.typography.body, color = colors.ink)
        val chips = review.sentences.flatMap { sentence ->
            cardAspects(sentence).map { aspect -> sentence to aspect }
        }
        if (chips.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)
            ) {
                chips.forEach { (sentence, aspect) ->
                    ReviewLabelChip(aspect, sentence, onClick = null)
                }
            }
        }
        Row(
            modifier = Modifier.align(Alignment.End),
            horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
        ) {
            TextAction(text = "Edit", color = colors.ink, onClick = onEdit)
            TextAction(text = "Hapus", color = colors.negative, onClick = { deleteOpen = true })
        }
    }
    if (deleteOpen) {
        DeleteReviewDialog(
            onConfirm = {
                deleteOpen = false
                onDelete()
            },
            onDismiss = { deleteOpen = false }
        )
    }
}
