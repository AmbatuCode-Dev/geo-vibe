package io.github.ambatucodedev.betah.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.ReviewSentence
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.ui.component.BetahSegmented
import io.github.ambatucodedev.betah.ui.component.focusRing
import io.github.ambatucodedev.betah.ui.component.pressedLayer
import io.github.ambatucodedev.betah.ui.detail.detailIcon
import io.github.ambatucodedev.betah.ui.format.aspectName
import io.github.ambatucodedev.betah.ui.search.BetahSheet
import io.github.ambatucodedev.betah.ui.search.PickerList
import io.github.ambatucodedev.betah.ui.search.PickerRow
import io.github.ambatucodedev.betah.ui.search.clickableNoRipple
import io.github.ambatucodedev.betah.ui.theme.BetahSize
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/**
 * One aspect label of a sentence: icon, aspect name, a shape marker (filled dot = positive, ring =
 * negative) and the label text, so the label never depends on colour alone. A corrected label gets
 * the soft accent background. Tappable when [onClick] is set; it then keeps a 48dp touch target and
 * tells TalkBack whether its label choices are open ([expanded]).
 */
@Composable
internal fun ReviewLabelChip(
    aspect: Aspect,
    sentence: ReviewSentence,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    expanded: Boolean = false
) {
    val colors = BetahTheme.colors
    val label = sentence.label(aspect)
    val corrected = sentence.isCorrected(aspect)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val description = chipDescription(aspect, sentence)
    val clickable = if (onClick != null) {
        Modifier.clickableNoRipple(interactionSource, Role.Button, onClick)
    } else {
        Modifier
    }
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .heightIn(min = if (onClick != null) BetahSize.minTouchTarget else 0.dp)
            .then(clickable)
            .clearAndSetSemantics {
                contentDescription = description
                if (onClick != null) {
                    role = Role.Button
                    val toggle = {
                        onClick()
                        true
                    }
                    if (expanded) collapse(action = toggle) else expand(action = toggle)
                }
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BetahSpacing.xs),
            modifier = Modifier
                .focusRing(focused, colors.amber, CircleShape)
                .background(if (corrected) colors.amberSoft else colors.card, CircleShape)
                .border(1.dp, colors.outline, CircleShape)
                .pressedLayer(pressed, colors.ink, CircleShape)
                .padding(horizontal = BetahSpacing.md, vertical = 6.dp)
        ) {
            Icon(
                painter = painterResource(aspect.detailIcon()),
                contentDescription = null,
                tint = colors.ink,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = aspectName(aspect),
                style = BetahTheme.typography.caption,
                color = colors.ink
            )
            LabelMarker(label)
            Text(
                text = reviewLabelText(aspect, label) +
                    if (corrected && onClick == null) " · dikoreksi" else "",
                style = BetahTheme.typography.label,
                color = colors.ink
            )
        }
    }
}

/** Filled dot for positive, ring for negative, nothing for "tidak dibahas". */
@Composable
private fun LabelMarker(label: SentimentLabel) {
    val colors = BetahTheme.colors
    when (label) {
        SentimentLabel.POSITIVE -> Box(
            Modifier
                .size(8.dp)
                .background(colors.positive, CircleShape)
        )

        SentimentLabel.NEGATIVE -> Box(
            Modifier
                .size(8.dp)
                .border(1.5.dp, colors.negative, CircleShape)
        )

        SentimentLabel.NONE -> Unit
    }
}

/** The three labels for one aspect of one sentence, the chosen one with a check. */
@Composable
internal fun LabelChoices(
    aspect: Aspect,
    selected: SentimentLabel,
    onSelect: (SentimentLabel) -> Unit,
    modifier: Modifier = Modifier
) {
    BetahSegmented(
        options = LABEL_ORDER,
        selected = selected,
        onSelect = onSelect,
        label = { reviewLabelText(aspect, it).replaceFirstChar(Char::uppercase) },
        modifier = modifier
    )
}

/**
 * "Tambah aspek yang terlewat": pick a sentence (skipped when only one can take an aspect), then
 * an aspect the sentence does not show yet, then its label. Reports the pick as a correction.
 */
@Composable
internal fun AddAspectSheet(
    sentences: List<ReviewSentence>,
    onPick: (sentenceIndex: Int, aspect: Aspect, label: SentimentLabel) -> Unit,
    onDismiss: () -> Unit
) {
    val open = sentences.indices.filter { missingAspects(sentences[it]).isNotEmpty() }
    // The pick is kept by sentence text, not position: the AI may re-read the text while the sheet
    // is open (or the process may restore it), and an index would then point at another sentence.
    var pickedText by rememberSaveable { mutableStateOf<String?>(null) }
    var aspect by rememberSaveable { mutableStateOf<Aspect?>(null) }
    if (open.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val picked = pickedText?.let { sentenceIndexOf(sentences, it) }
    BetahSheet(onDismiss = onDismiss) {
        val index = picked ?: open.singleOrNull()
        val chosen = aspect
        when {
            index == null -> PickerList(title = "Pilih kalimat") {
                open.forEach { i ->
                    PickerRow(
                        label = "${i + 1}. ${sentences[i].text.trim()}",
                        selected = false,
                        onClick = {
                            pickedText = sentences[i].text
                            aspect = null
                        }
                    )
                }
            }

            chosen == null -> PickerList(title = "Pilih aspek") {
                missingAspects(sentences[index]).forEach { a ->
                    PickerRow(label = aspectName(a), selected = false, onClick = { aspect = a })
                }
            }

            else -> PickerList(title = "${aspectName(chosen)}: pilih label") {
                LABEL_ORDER.filter { it != SentimentLabel.NONE }.forEach { label ->
                    PickerRow(
                        label = reviewLabelText(chosen, label).replaceFirstChar(Char::uppercase),
                        selected = false,
                        onClick = {
                            onPick(index, chosen, label)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

/** "Buang tulisan?" when leaving with unsaved changes. */
@Composable
internal fun DiscardDialog(onDiscard: () -> Unit, onDismiss: () -> Unit) {
    BetahAlert(
        title = "Buang tulisan?",
        body = "Tulisanmu belum disimpan.",
        dismissLabel = "Lanjut nulis",
        confirmLabel = "Buang",
        onConfirm = onDiscard,
        onDismiss = onDismiss
    )
}

/** "Hapus ulasan ini?", used by Tulis Ulasan (Edit) and the Ulasanmu card on Detail. */
@Composable
internal fun DeleteReviewDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    BetahAlert(
        title = "Hapus ulasan ini?",
        body = "Ulasan dan koreksimu dihapus dari HP ini dan tidak bisa dikembalikan. " +
            "Skor tempat tidak berubah.",
        dismissLabel = "Batal",
        confirmLabel = "Hapus",
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
private fun BetahAlert(
    title: String,
    body: String,
    dismissLabel: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = BetahTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = { Text(title, style = BetahTheme.typography.title) },
        text = { Text(body, style = BetahTheme.typography.body) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, style = BetahTheme.typography.label, color = colors.negative)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, style = BetahTheme.typography.label, color = colors.ink)
            }
        }
    )
}

private val LABEL_ORDER =
    listOf(SentimentLabel.POSITIVE, SentimentLabel.NEGATIVE, SentimentLabel.NONE)
