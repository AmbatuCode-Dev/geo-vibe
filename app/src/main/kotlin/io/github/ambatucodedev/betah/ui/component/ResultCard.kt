package io.github.ambatucodedev.betah.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.core.model.OpenState
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.TravelAdvice
import io.github.ambatucodedev.betah.ui.format.evidenceLine
import io.github.ambatucodedev.betah.ui.format.placeMetaLine
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/**
 * One ranked result ("card/tempat"): rank, name, sample tag, distance · open state · price, the
 * evidence for each searched aspect, and a real review quote when there is one. The whole card opens
 * the place.
 */
@Composable
fun ResultCard(
    rank: Int,
    place: PlaceResult,
    searchedAspects: Set<RequestedAspect>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = BetahTheme.colors
    val typography = BetahTheme.typography
    val shape = MaterialTheme.shapes.large
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .focusRing(focused, colors.amber, shape)
            .background(colors.card, shape)
            .pressedLayer(pressed, colors.ink, shape)
            .padding(BetahSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)) {
            Text(text = rank.toString(), style = typography.numberXl, color = colors.ink)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BetahSpacing.xs)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = place.name,
                        style = typography.title,
                        color = colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (place.isSample) SampleTag()
                }
                Text(text = placeMetaLine(place), style = typography.caption, color = colors.muted)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (place.aspects.isEmpty()) {
                Text(text = "Belum ada ulasan", style = typography.body, color = colors.muted)
            } else {
                RequestedAspect.entries.filter { it in searchedAspects }.forEach { requested ->
                    val line = evidenceLine(place, requested) ?: return@forEach
                    EvidenceRow(requested, line)
                }
            }
        }

        place.quote?.let { Quote(it) }
    }
}

@Composable
private fun EvidenceRow(requested: RequestedAspect, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(requested.iconRes()),
            contentDescription = null,
            tint = BetahTheme.colors.ink,
            modifier = Modifier.size(18.dp)
        )
        Text(text = text, style = BetahTheme.typography.body, color = BetahTheme.colors.ink)
    }
}

@Composable
private fun Quote(text: String) {
    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(BetahTheme.colors.amber)
        )
        Text(
            text = "“$text”",
            style = BetahTheme.typography.body,
            color = BetahTheme.colors.ink,
            modifier = Modifier.padding(start = BetahSpacing.md)
        )
    }
}

private fun previewPlace(
    name: String = "Kopi Teduh",
    aspects: Map<Aspect, AspectCount> = mapOf(
        Aspect.POWER_OUTLET to AspectCount(8, 2),
        Aspect.CROWD to AspectCount(7, 2)
    ),
    quote: String? = "Colokan ada di tiap meja, enak buat kerja lama.",
    openState: OpenState = OpenState.OPEN,
    isSample: Boolean = true
) = PlaceResult(
    id = name,
    name = name,
    location = GeoPoint(-6.226, 106.858),
    distanceKm = 0.6,
    score = if (aspects.isEmpty()) null else 0.86f,
    isWeakMatch = false,
    aspects = aspects,
    quote = quote,
    priceRange = PriceRange(25_000, 40_000),
    priceCheckedAt = null,
    openState = openState,
    isSample = isSample,
    risk = 0.2f,
    travelAdvice = TravelAdvice.WALK
)

private val PreviewSearched = setOf(RequestedAspect.POWER_OUTLET, RequestedAspect.QUIET)

@BetahPreviews
@Composable
private fun ResultCardPreview() {
    PreviewSurface {
        ResultCard(1, previewPlace(), PreviewSearched, onClick = {})
        ResultCard(
            rank = 3,
            place = previewPlace(
                name = "Kedai Pojok",
                aspects = mapOf(
                    Aspect.POWER_OUTLET to AspectCount(2, 0),
                    Aspect.CROWD to AspectCount(2, 6)
                ),
                quote = null,
                openState = OpenState.UNKNOWN
            ),
            searchedAspects = setOf(RequestedAspect.LIVELY, RequestedAspect.POWER_OUTLET),
            onClick = {}
        )
    }
}

@BetahPreviews
@Composable
private fun ResultCardEdgeCasesPreview() {
    PreviewSurface {
        ResultCard(
            rank = 1,
            place = previewPlace(
                name = "Warung Kopi",
                aspects = emptyMap(),
                quote = null,
                isSample = false
            ),
            searchedAspects = PreviewSearched,
            onClick = {}
        )
        ResultCard(
            rank = 2,
            place = previewPlace(
                name = "Kedai Kopi dan Ruang Kerja Bersama Paling Nyaman se-Jakarta Selatan"
            ),
            searchedAspects = PreviewSearched,
            onClick = {}
        )
    }
}

@BetahFontScalePreview
@Composable
private fun ResultCardFontScalePreview() {
    PreviewSurface {
        ResultCard(1, previewPlace(), PreviewSearched, onClick = {})
    }
}
