package io.github.ambatucodedev.betah.ui.detail

import androidx.compose.runtime.Composable
import io.github.ambatucodedev.betah.core.model.TravelAdvice
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.PreviewSurface
import io.github.ambatucodedev.betah.ui.simulation.SUNNY
import io.github.ambatucodedev.betah.ui.simulation.rainy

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
