package io.github.ambatucodedev.betah.ui.detail

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.SearchNotice
import io.github.ambatucodedev.betah.core.model.TravelAdvice
import io.github.ambatucodedev.betah.core.model.Weather
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.PreviewSurface
import io.github.ambatucodedev.betah.ui.format.riskLine
import io.github.ambatucodedev.betah.ui.format.travelAdviceTitle
import io.github.ambatucodedev.betah.ui.format.weatherLine
import io.github.ambatucodedev.betah.ui.simulation.SUNNY
import io.github.ambatucodedev.betah.ui.simulation.rainy
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/**
 * One way to get there, with the weather and the trip risk behind it (PRD P1-4, Figma
 * "card/saran-berangkat").
 *
 * @param weather `null` hides the weather line.
 * @param weatherKnown `false` when the risk was computed without weather.
 */
@Composable
internal fun TravelAdviceCard(place: PlaceResult, weather: Weather?, weatherKnown: Boolean) {
    val colors = BetahTheme.colors
    val title = travelAdviceTitle(place.travelAdvice)
    val weatherText = weatherLine(weather, place.travelAdvice, place.distanceKm)
    val riskText = riskLine(place.risk, weatherKnown)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(horizontal = BetahSpacing.lg, vertical = 14.dp)
            .clearAndSetSemantics {
                contentDescription = listOfNotNull(title, weatherText, riskText).joinToString(". ")
            },
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(colors.amberSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(place.travelAdvice.icon()),
                contentDescription = null,
                tint = colors.amberInk,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = BetahTheme.typography.title, color = colors.ink)
            if (weatherText != null) {
                Text(text = weatherText, style = BetahTheme.typography.body, color = colors.ink)
            }
            Text(text = riskText, style = BetahTheme.typography.caption, color = colors.muted)
        }
    }
}

/** The banners Detail shows, in order. Missing weather is told by [TravelAdviceCard] instead. */
internal fun detailBanners(notices: Set<SearchNotice>): List<SearchNotice> =
    (notices - SearchNotice.WEATHER_UNAVAILABLE).sortedBy { it.ordinal }

@DrawableRes
internal fun TravelAdvice.icon(): Int = when (this) {
    TravelAdvice.WALK -> R.drawable.ic_directions_walk
    TravelAdvice.MOTORBIKE -> R.drawable.ic_two_wheeler
    TravelAdvice.PUBLIC_TRANSPORT -> R.drawable.ic_directions_bus
    TravelAdvice.POSTPONE -> R.drawable.ic_schedule
}

// Previews

private fun previewPlace(advice: TravelAdvice, risk: Float, km: Double) =
    SampleData.quietCafe.copy(travelAdvice = advice, risk = risk, distanceKm = km)

@BetahPreviews
@Composable
private fun TravelAdviceCardPreview() = PreviewSurface {
    TravelAdviceCard(previewPlace(TravelAdvice.WALK, 0.2f, 0.6), SUNNY, true)
    TravelAdviceCard(previewPlace(TravelAdvice.MOTORBIKE, 0.2f, 2.1), SUNNY, true)
    TravelAdviceCard(previewPlace(TravelAdvice.PUBLIC_TRANSPORT, 0.4f, 4.2), SUNNY, true)
    TravelAdviceCard(previewPlace(TravelAdvice.PUBLIC_TRANSPORT, 0.5f, 2.1), rainy(5), true)
    TravelAdviceCard(previewPlace(TravelAdvice.POSTPONE, 0.8f, 4.2), rainy(5), true)
    TravelAdviceCard(previewPlace(TravelAdvice.MOTORBIKE, 0.5f, 2.1), null, false)
}

@BetahFontScalePreview
@Composable
private fun TravelAdviceCardFontScalePreview() = PreviewSurface {
    TravelAdviceCard(previewPlace(TravelAdvice.POSTPONE, 0.8f, 4.2), rainy(5), true)
}
