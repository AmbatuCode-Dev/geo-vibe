package io.github.ambatucodedev.betah.ui.search

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.BetahPrimaryButton
import io.github.ambatucodedev.betah.ui.component.PreviewSurface
import io.github.ambatucodedev.betah.ui.component.focusRing
import io.github.ambatucodedev.betah.ui.component.pressedLayer
import io.github.ambatucodedev.betah.ui.format.noResultsBody
import io.github.ambatucodedev.betah.ui.format.nothingNearbyBody
import io.github.ambatucodedev.betah.ui.format.querySummaryLine
import io.github.ambatucodedev.betah.ui.format.requestedAspectLabel
import io.github.ambatucodedev.betah.ui.theme.BetahColors
import io.github.ambatucodedev.betah.ui.theme.BetahSize
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

// Parts of the Hasil screen and its states (Figma 98:182, 108:586, 108:605, 111:715, 111:765).

/** What was searched, with "Ubah" back to Cari. */
@Composable
internal fun QuerySummaryCard(form: SearchForm, aspects: Set<RequestedAspect>, onEdit: () -> Unit) {
    val colors = BetahTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(horizontal = BetahSpacing.lg, vertical = BetahSpacing.md),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (form.text.isNotBlank()) {
            Text(
                text = "“${form.text.trim()}”",
                style = BetahTheme.typography.body,
                color = colors.ink,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        // "Ubah" on the summary line (Figma 98:195), its label flush with the card's padding.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = querySummaryLine(aspects, form.radiusKm, form.price),
                style = BetahTheme.typography.caption,
                color = colors.muted,
                modifier = Modifier.weight(1f)
            )
            Box(Modifier.overhang(horizontal = BetahSpacing.md, vertical = OverhangVertical)) {
                HasilTextButton(text = "Ubah", onClick = onEdit)
            }
        }
    }
}

private val OverhangVertical = 14.dp

/**
 * Lets the content stick out by [horizontal] at the end and [vertical] at the top and bottom
 * without taking that room in the layout. Keeps a 48dp tap area from pushing a short line apart.
 */
private fun Modifier.overhang(horizontal: Dp, vertical: Dp): Modifier = layout { m, c ->
    val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
    val dx = horizontal.roundToPx()
    val dy = vertical.roundToPx()
    val width = (p.width - dx).coerceAtLeast(0)
    val height = (p.height - 2 * dy).coerceAtLeast(0)
    layout(width, height) { p.place(0, -dy) }
}

/** Container and content colors of an [AspectPill]. */
internal data class PillColors(val container: Color, val content: Color)

/** Primary pair, like a selected need chip (Figma 98:182 "Filter"). */
internal fun aspectPillColors(colors: BetahColors): PillColors =
    PillColors(container = colors.amber, content = colors.onAmber)

/** The searched aspects as read-only pills: what the app understood (PRD P0-2). */
@Composable
internal fun AspectPill(aspect: RequestedAspect) {
    val pill = aspectPillColors(BetahTheme.colors)
    Row(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .background(pill.container, CircleShape)
            .padding(start = BetahSpacing.md, end = BetahSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = pill.content,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = requestedAspectLabel(aspect),
            style = BetahTheme.typography.label,
            color = pill.content
        )
    }
}

@Composable
internal fun WeakMatchDivider() {
    val colors = BetahTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = BetahSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Text(
            text = "Kurang cocok",
            style = BetahTheme.typography.label,
            color = colors.muted,
            modifier = Modifier.semantics { heading() }
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.divider)
    }
}

@Composable
internal fun NoticeBanner(notice: SearchNotice) {
    val text = when (notice) {
        SearchNotice.WEATHER_UNAVAILABLE ->
            "Cuaca belum bisa dicek. Peringkat memakai ulasan dan jarak saja."

        SearchNotice.CLASSIFIER_UNAVAILABLE ->
            "Pembaca tulisan gagal dimuat. Hasil hanya memakai tombol kebutuhan."

        SearchNotice.NO_REVIEWS_NEARBY -> return
    }
    val icon = if (notice == SearchNotice.WEATHER_UNAVAILABLE) {
        R.drawable.ic_cloud_off
    } else {
        R.drawable.ic_tune
    }
    NoteBanner(icon, text)
}

/** The search used the area because the phone's position was not available. */
@Composable
internal fun AreaInsteadBanner(text: String) = NoteBanner(R.drawable.ic_location_on, text)

@Composable
private fun NoteBanner(@DrawableRes icon: Int, text: String) {
    val colors = BetahTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.amberSoft, MaterialTheme.shapes.large)
            .padding(BetahSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(20.dp)
        )
        Text(text = text, style = BetahTheme.typography.body, color = colors.ink)
    }
}

/** Simulasi's offline mode is on (Figma "Keadaan · offline"). */
@Composable
internal fun OfflineBanner() {
    val colors = BetahTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.inkRaised, MaterialTheme.shapes.large)
            .padding(BetahSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cloud_off),
            contentDescription = null,
            tint = colors.card,
            modifier = Modifier.size(24.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Kamu sedang offline",
                style = BetahTheme.typography.label,
                color = colors.card
            )
            Text(
                text = "Pencarian tetap jalan dari data di HP.",
                style = BetahTheme.typography.caption,
                color = colors.onInkMuted
            )
        }
    }
}

/** Shown above OpenStreetMap places that have no reviews (Figma 111:765). */
@Composable
internal fun NoReviewsIntro(onSwitchArea: () -> Unit) {
    val colors = BetahTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(BetahSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Text(
            text = "Di sekitar sini belum ada ulasan",
            style = BetahTheme.typography.title,
            color = colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Ini tempat dari OpenStreetMap, jadi belum bisa dinilai colokan atau " +
                "suasananya. Mau pindah ke area yang sudah ada ulasannya?",
            style = BetahTheme.typography.body,
            color = colors.muted
        )
        BetahPrimaryButton(
            text = "Pindah ke area pilot",
            onClick = onSwitchArea,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun NoReviewsFootnote() {
    Text(
        text = "Diurutkan dari yang terdekat. Tanpa skor dan tanpa bukti ulasan; data dari " +
            "OpenStreetMap.",
        style = BetahTheme.typography.caption,
        color = BetahTheme.colors.muted
    )
}

/** Nothing matched (Figma 108:586). */
@Composable
internal fun NoResultsState(
    form: SearchForm,
    withoutPriceFilter: Boolean,
    onSearchWithoutPrice: () -> Unit,
    onEdit: () -> Unit
) {
    StateMessage(
        title = "Belum ada tempat yang cocok",
        body = noResultsBody(form.radiusKm, form.price, withoutPriceFilter)
    ) {
        if (withoutPriceFilter) {
            BetahPrimaryButton(
                text = "Coba tanpa filter harga",
                onClick = onSearchWithoutPrice,
                modifier = Modifier.fillMaxWidth()
            )
        }
        SecondaryButton(text = "Ubah pencarian", onClick = onEdit)
    }
}

/**
 * Whether the search from the phone's position found no place at all in the radius. A larger radius
 * or other needs would not help then; an area with data does.
 */
internal fun isNothingNearby(result: ResultState.Done, locationSimulated: Boolean): Boolean =
    result.outcome == SearchOutcome.NoResults(withoutPriceFilter = false) &&
        result.position != null &&
        !locationSimulated

/** The user is somewhere Betah has no data for (Figma 265:1579). */
@Composable
internal fun NothingNearbyState(
    areaNames: List<String>,
    onSwitchArea: () -> Unit,
    onEdit: () -> Unit
) {
    StateMessage(title = "Di sekitarmu belum ada tempat", body = nothingNearbyBody(areaNames)) {
        BetahPrimaryButton(
            text = "Pindah ke area pilot",
            onClick = onSwitchArea,
            modifier = Modifier.fillMaxWidth()
        )
        SecondaryButton(text = "Ubah pencarian", onClick = onEdit)
    }
}

/** The bundled data could not be read (Figma 108:605). */
@Composable
internal fun DataUnavailableState(onRetry: () -> Unit, onBack: () -> Unit) {
    StateMessage(
        eyebrow = "Data rusak",
        title = "Data tempat gagal dimuat",
        body = "Data di dalam aplikasi tidak bisa dibaca. Muat ulang dulu; kebutuhan yang kamu " +
            "tulis tetap tersimpan."
    ) {
        BetahPrimaryButton(
            text = "Muat ulang",
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth()
        )
        SecondaryButton(text = "Kembali ke Cari", onClick = onBack)
    }
}

@Composable
internal fun LoadingMessage() {
    Text(
        text = "Lagi baca kebutuhanmu dan nyari tempat…",
        style = BetahTheme.typography.body,
        color = BetahTheme.colors.muted,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}

/** A placeholder the size of a [io.github.ambatucodedev.betah.ui.component.ResultCard]. */
@Composable
internal fun SkeletonCard() {
    val colors = BetahTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(BetahSpacing.lg)
            .clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeletonBar(width = 28.dp, height = 40.dp)
            Column(verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)) {
                SkeletonBar(width = 160.dp, height = 20.dp)
                SkeletonBar(width = 200.dp, height = 12.dp)
            }
        }
        SkeletonBar(width = 220.dp, height = 14.dp)
        SkeletonBar(width = 180.dp, height = 14.dp)
    }
}

@Composable
private fun SkeletonBar(width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier
            .width(width)
            .height(height)
            .background(BetahTheme.colors.divider, MaterialTheme.shapes.extraSmall)
    )
}

@Composable
internal fun StateMessage(
    title: String,
    body: String,
    eyebrow: String? = null,
    actions: @Composable () -> Unit
) {
    val colors = BetahTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(BetahSpacing.xl)
            .semantics(mergeDescendants = false) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        if (eyebrow != null) {
            Text(text = eyebrow, style = BetahTheme.typography.caption, color = colors.negative)
        }
        Text(
            text = title,
            style = BetahTheme.typography.title,
            color = colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Text(text = body, style = BetahTheme.typography.body, color = colors.muted)
        Column(
            modifier = Modifier.padding(top = BetahSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            actions()
        }
    }
}

@Composable
internal fun SecondaryButton(text: String, onClick: () -> Unit) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BetahSize.primaryButtonHeight)
            .clickableNoRipple(interactionSource, Role.Button, onClick)
            .focusRing(focused, colors.amber, CircleShape)
            .border(1.dp, colors.outline, CircleShape)
            .pressedLayer(pressed, colors.ink, CircleShape)
            .padding(horizontal = BetahSpacing.xl, vertical = BetahSpacing.sm)
    ) {
        Text(text = text, style = BetahTheme.typography.label, color = colors.ink)
    }
}

/** A text action with a 48dp tap area, such as "Ubah". */
@Composable
internal fun HasilTextButton(
    text: String,
    onClick: () -> Unit,
    description: String = "$text pencarian"
) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = BetahSize.minTouchTarget)
            .clickableNoRipple(interactionSource, Role.Button, onClick)
            .focusRing(focused, colors.amber, MaterialTheme.shapes.small)
            .pressedLayer(pressed, colors.ink, MaterialTheme.shapes.small)
            .padding(horizontal = BetahSpacing.md)
            .semantics { contentDescription = description }
    ) {
        Text(text = text, style = BetahTheme.typography.label, color = colors.amberInk)
    }
}

// Previews

private val previewForm = SearchForm(
    text = "Tempat tenang buat kerja 3 jam, butuh colokan",
    chipAspects = setOf(RequestedAspect.POWER_OUTLET),
    crowd = Crowd.QUIET,
    price = PricePreset.FROM_25K_TO_50K
)

@BetahPreviews
@Composable
private fun HasilPartsPreview() {
    PreviewSurface {
        QuerySummaryCard(previewForm, previewForm.requestedAspects, onEdit = {})
        Row(horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm)) {
            AspectPill(RequestedAspect.POWER_OUTLET)
            AspectPill(RequestedAspect.QUIET)
        }
        WeakMatchDivider()
        NoticeBanner(SearchNotice.WEATHER_UNAVAILABLE)
        NoticeBanner(SearchNotice.CLASSIFIER_UNAVAILABLE)
        SkeletonCard()
    }
}

@BetahPreviews
@Composable
private fun HasilMessagesPreview() {
    PreviewSurface {
        NoResultsState(previewForm, withoutPriceFilter = true, onSearchWithoutPrice = {
        }, onEdit = {})
        NothingNearbyState(listOf("Tebet", "Rawamangun"), onSwitchArea = {}, onEdit = {})
        DataUnavailableState(onRetry = {}, onBack = {})
        NoReviewsIntro(onSwitchArea = {})
    }
}

@BetahFontScalePreview
@Composable
private fun HasilPartsFontScalePreview() {
    PreviewSurface {
        QuerySummaryCard(previewForm, previewForm.requestedAspects, onEdit = {})
        NoResultsState(previewForm, withoutPriceFilter = true, onSearchWithoutPrice = {
        }, onEdit = {})
    }
}
