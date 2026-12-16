package io.github.ambatucodedev.betah.ui.review

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.ReviewSentence
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.BetahPrimaryButton
import io.github.ambatucodedev.betah.ui.component.SampleTag
import io.github.ambatucodedev.betah.ui.component.focusRing
import io.github.ambatucodedev.betah.ui.component.pressedLayer
import io.github.ambatucodedev.betah.ui.format.aspectName
import io.github.ambatucodedev.betah.ui.search.BackButton
import io.github.ambatucodedev.betah.ui.search.SecondaryButton
import io.github.ambatucodedev.betah.ui.search.StateMessage
import io.github.ambatucodedev.betah.ui.search.clickableNoRipple
import io.github.ambatucodedev.betah.ui.theme.BetahSize
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme
import java.time.Instant
import java.time.ZoneId

/**
 * Tulis ulasan / Edit ulasan (PRD P1-5, Figma 115:893 and 118:1174): the user writes a review, the
 * AI labels each sentence, and the user corrects labels before saving. All of it stays on the phone.
 */
@Composable
fun TulisUlasanScreen(
    placeName: String,
    isSample: Boolean,
    state: TulisUlasanUiState,
    onTextChange: (String) -> Unit,
    onCorrect: (Int, Aspect, SentimentLabel) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onRetryLoad: () -> Unit,
    onClose: () -> Unit,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val colors = BetahTheme.colors
    val editing = state as? TulisUlasanUiState.Editing
    val dirty = editing?.dirty == true
    var discardOpen by rememberSaveable { mutableStateOf(false) }
    val leave = { if (dirty) discardOpen = true else onClose() }
    BackHandler(enabled = dirty) { discardOpen = true }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(Modifier.fillMaxSize()) {
            Header(
                placeName = placeName,
                isSample = isSample,
                savedAt = editing?.savedAt,
                onBack = leave
            )
            when (state) {
                TulisUlasanUiState.Loading -> Text(
                    text = "Membuka ulasanmu…",
                    style = BetahTheme.typography.caption,
                    color = colors.muted,
                    modifier = Modifier
                        .padding(BetahSpacing.pageMargin)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )

                TulisUlasanUiState.LoadFailed -> Box(Modifier.padding(BetahSpacing.pageMargin)) {
                    StateMessage(
                        title = "Ulasanmu belum bisa dibuka",
                        body = "Coba lagi sebentar."
                    ) {
                        SecondaryButton(text = "Coba lagi", onClick = onRetryLoad)
                    }
                }

                is TulisUlasanUiState.Editing -> Form(
                    state = state,
                    onTextChange = onTextChange,
                    onCorrect = onCorrect,
                    onSave = onSave,
                    onCancel = leave,
                    onDelete = onDelete
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (discardOpen) {
        DiscardDialog(
            onDiscard = {
                discardOpen = false
                onClose()
            },
            onDismiss = { discardOpen = false }
        )
    }
}

@Composable
private fun Header(placeName: String, isSample: Boolean, savedAt: Instant?, onBack: () -> Unit) {
    val colors = BetahTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = BetahSpacing.xs, end = BetahSpacing.pageMargin, top = BetahSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.xs)
    ) {
        BackButton(onBack)
        Column(Modifier.weight(1f)) {
            Text(
                text = if (savedAt == null) "Tulis ulasan" else "Edit ulasan",
                style = BetahTheme.typography.title,
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = if (savedAt == null) {
                    placeName
                } else {
                    "$placeName · disimpan ${savedOnLabel(savedAt, ZoneId.systemDefault())}"
                },
                style = BetahTheme.typography.caption,
                color = colors.muted
            )
        }
        if (isSample) SampleTag()
    }
}

@Composable
private fun Form(
    state: TulisUlasanUiState.Editing,
    onTextChange: (String) -> Unit,
    onCorrect: (Int, Aspect, SentimentLabel) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = BetahTheme.colors
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var deleteOpen by rememberSaveable { mutableStateOf(false) }
    // The open label choices, as a [labelKey] so they survive rotation and a new AI reading.
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    // Corrections of the stored review, matched to the current sentences by text.
    val savedCorrections = carryCorrections(
        state.saved,
        state.sentences.map { it.copy(corrected = emptyMap()) }
    ).map { it.corrected }
    val isEdit = state.savedAt != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = BetahSpacing.pageMargin,
                end = BetahSpacing.pageMargin,
                top = BetahSpacing.sm,
                bottom = BetahSpacing.xl
            ),
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.lg)
    ) {
        PrivacyNote()
        ReviewField(
            text = state.text,
            tooLong = state.tooLong,
            reading = state.reading,
            busy = state.busy,
            onTextChange = onTextChange
        )

        Column(verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)) {
            Text(
                text = "Dibaca AI per kalimat",
                style = BetahTheme.typography.headline,
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Ketuk label kalau tebakannya salah. " +
                    "Koreksimu disimpan terpisah dari tebakan AI.",
                style = BetahTheme.typography.body,
                color = colors.muted
            )
        }

        if (!state.modelAvailable) ModelBanner()

        state.sentences.forEachIndexed { index, sentence ->
            SentenceCard(
                number = index + 1,
                sentence = sentence,
                savedCorrections = savedCorrections.getOrElse(index) { emptyMap() },
                expandedAspect = shownAspects(sentence)
                    .firstOrNull { labelKey(state.sentences, index, it) == expanded },
                onChipClick = { aspect ->
                    val key = labelKey(state.sentences, index, aspect)
                    expanded = if (expanded == key) null else key
                },
                onSelect = { aspect, label ->
                    onCorrect(index, aspect, label)
                    expanded = null
                }
            )
        }

        if (state.sentences.any { missingAspects(it).isNotEmpty() }) {
            TextAction(text = "+ Tambah aspek yang terlewat", color = colors.ink) {
                sheetOpen = true
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BetahPrimaryButton(
                text = if (isEdit) "Simpan perubahan" else "Simpan ulasan",
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(text = "Batal", onClick = onCancel)
            if (isEdit) {
                TextAction(text = "Hapus ulasan", color = colors.negative) {
                    if (!state.busy) deleteOpen = true
                }
            }
        }
    }

    if (sheetOpen) {
        AddAspectSheet(
            sentences = state.sentences,
            onPick = onCorrect,
            onDismiss = { sheetOpen = false }
        )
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

@Composable
private fun PrivacyNote() {
    val colors = BetahTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(BetahSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cloud_off),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = "Ulasanmu cuma disimpan di HP ini dan tidak mengubah skor tempat. " +
                "Bisa diedit atau dihapus kapan saja.",
            style = BetahTheme.typography.caption,
            color = colors.ink
        )
    }
}

@Composable
private fun ReviewField(
    text: String,
    tooLong: Boolean,
    reading: Boolean,
    busy: Boolean,
    onTextChange: (String) -> Unit
) {
    val colors = BetahTheme.colors
    // The field keeps its own copy: text that comes back through the view model can arrive a frame
    // late, and the keyboard then drops or repeats letters. Read again when [busy] changes, because
    // the view model ignores typing while it saves.
    var typed by remember(busy) { mutableStateOf(text) }
    Column(verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)) {
        Text(text = "Ulasanmu", style = BetahTheme.typography.label, color = colors.ink)
        OutlinedTextField(
            value = typed,
            onValueChange = {
                typed = it
                onTextChange(it)
            },
            readOnly = busy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FieldMinHeight),
            textStyle = BetahTheme.typography.bodyLg,
            isError = tooLong,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.card,
                unfocusedContainerColor = colors.card,
                errorContainerColor = colors.card,
                focusedBorderColor = colors.amber,
                unfocusedBorderColor = colors.outline,
                errorBorderColor = colors.negative,
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink,
                errorTextColor = colors.ink,
                cursorColor = colors.amber,
                errorCursorColor = colors.negative
            )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm)) {
            Box(Modifier.weight(1f)) {
                Text(
                    text = if (tooLong) "Kepanjangan. Maksimal 1000 karakter." else "",
                    style = BetahTheme.typography.caption,
                    color = colors.negative,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                // Not a live region: it comes and goes on every pause in typing.
                if (reading) {
                    Text(
                        text = "AI lagi baca…",
                        style = BetahTheme.typography.caption,
                        color = colors.muted
                    )
                }
            }
            Text(
                text = counterLabel(typed.length),
                style = BetahTheme.typography.caption,
                color = if (tooLong) colors.negative else colors.muted
            )
        }
    }
}

@Composable
private fun ModelBanner() {
    val colors = BetahTheme.colors
    Text(
        text = "AI belum bisa baca ulasanmu. Pilih aspeknya sendiri lewat Tambah aspek.",
        style = BetahTheme.typography.body,
        color = colors.onWarningContainer,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.warningContainer, MaterialTheme.shapes.medium)
            .padding(BetahSpacing.md)
            .semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceCard(
    number: Int,
    sentence: ReviewSentence,
    savedCorrections: Map<Aspect, SentimentLabel>,
    expandedAspect: Aspect?,
    onChipClick: (Aspect) -> Unit,
    onSelect: (Aspect, SentimentLabel) -> Unit
) {
    val colors = BetahTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(BetahSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm)) {
            Text(text = "$number", style = BetahTheme.typography.label, color = colors.muted)
            Text(
                text = sentence.text.trim(),
                style = BetahTheme.typography.body,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
        }
        val aspects = shownAspects(sentence)
        if (aspects.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm)) {
                aspects.forEach { aspect ->
                    ReviewLabelChip(
                        aspect = aspect,
                        sentence = sentence,
                        onClick = { onChipClick(aspect) },
                        expanded = aspect == expandedAspect
                    )
                }
            }
        }
        aspects.forEach { aspect ->
            val note = correctionNote(aspect, sentence, savedCorrections[aspect])
            if (note != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BetahSpacing.xs)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = colors.ink,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (aspects.size > 1) "${aspectName(aspect)}: $note" else note,
                        style = BetahTheme.typography.caption,
                        color = colors.ink
                    )
                }
            }
        }
        if (expandedAspect != null) {
            LabelChoices(
                aspect = expandedAspect,
                selected = sentence.label(expandedAspect),
                onSelect = { onSelect(expandedAspect, it) }
            )
        }
    }
}

/** A text-only action with a 48dp touch target, such as "Hapus ulasan". */
@Composable
internal fun TextAction(text: String, color: Color, onClick: () -> Unit) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(BetahSpacing.sm)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .heightIn(min = BetahSize.minTouchTarget)
            .clickableNoRipple(interactionSource, Role.Button, onClick)
            .focusRing(focused, colors.amber, shape)
            .pressedLayer(pressed, colors.ink, shape)
            .padding(horizontal = BetahSpacing.xs)
    ) {
        Text(text = text, style = BetahTheme.typography.label, color = color)
    }
}

private val FieldMinHeight = 112.dp

// Previews

private fun previewSentence(
    text: String,
    predicted: Map<Aspect, SentimentLabel>,
    corrected: Map<Aspect, SentimentLabel> = emptyMap()
) = ReviewSentence(
    text = text,
    predicted = predicted.mapValues { AspectPrediction(it.value, 0.9f) },
    corrected = corrected
)

private val previewSentences = listOf(
    previewSentence(
        "Colokan ada di tiap meja.",
        mapOf(Aspect.POWER_OUTLET to SentimentLabel.POSITIVE)
    ),
    previewSentence("Wifinya lambat pas sore.", mapOf(Aspect.WIFI to SentimentLabel.NEGATIVE)),
    previewSentence(
        "Tempatnya sepi, enak buat fokus.",
        mapOf(Aspect.CROWD to SentimentLabel.NEGATIVE),
        corrected = mapOf(Aspect.CROWD to SentimentLabel.POSITIVE)
    )
)

private fun previewEditing(
    text: String = previewSentences.joinToString(" ") { it.text },
    sentences: List<ReviewSentence> = previewSentences,
    savedAt: Instant? = null,
    modelAvailable: Boolean = true,
    tooLong: Boolean = false
) = TulisUlasanUiState.Editing(
    text = text,
    sentences = sentences,
    saved = if (savedAt != null) sentences else emptyList(),
    savedAt = savedAt,
    modelAvailable = modelAvailable,
    reading = false,
    tooLong = tooLong,
    canSave = !tooLong && text.isNotBlank(),
    dirty = false,
    busy = false
)

@Composable
private fun PreviewScreen(state: TulisUlasanUiState, isSample: Boolean = true) {
    BetahTheme {
        TulisUlasanScreen(
            placeName = "Kopi Teduh",
            isSample = isSample,
            state = state,
            onTextChange = {},
            onCorrect = { _, _, _ -> },
            onSave = {},
            onDelete = {},
            onRetryLoad = {},
            onClose = {},
            snackbar = remember { SnackbarHostState() }
        )
    }
}

@BetahPreviews
@Composable
private fun TulisUlasanEmptyPreview() {
    PreviewScreen(previewEditing(text = "", sentences = emptyList()))
}

@BetahPreviews
@Composable
private fun TulisUlasanSentencesPreview() {
    PreviewScreen(previewEditing())
}

@BetahFontScalePreview
@Composable
private fun TulisUlasanFontScalePreview() {
    PreviewScreen(previewEditing())
}

@BetahPreviews
@Composable
private fun EditUlasanPreview() {
    PreviewScreen(previewEditing(savedAt = Instant.parse("2026-12-02T03:00:00Z")))
}

@BetahPreviews
@Composable
private fun TulisUlasanModelUnavailablePreview() {
    PreviewScreen(
        previewEditing(
            sentences = previewSentences.map {
                it.copy(predicted = emptyMap(), corrected = emptyMap())
            },
            modelAvailable = false
        )
    )
}

@BetahPreviews
@Composable
private fun TulisUlasanTooLongPreview() {
    PreviewScreen(previewEditing(text = "a".repeat(1001), sentences = emptyList(), tooLong = true))
}

@BetahPreviews
@Composable
private fun TulisUlasanLoadFailedPreview() {
    PreviewScreen(TulisUlasanUiState.LoadFailed, isSample = false)
}
