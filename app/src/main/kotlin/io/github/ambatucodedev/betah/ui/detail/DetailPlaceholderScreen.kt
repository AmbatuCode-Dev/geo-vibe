package io.github.ambatucodedev.betah.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.search.BackButton
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/** Stands in for the Detail screen until it is built in the next PR. */
@Composable
fun DetailPlaceholderScreen(placeName: String?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BetahTheme.colors.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BetahSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onBack)
        }
        Column(
            modifier = Modifier.padding(horizontal = BetahSpacing.pageMargin),
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)
        ) {
            Text(
                text = placeName ?: "Detail tempat",
                style = BetahTheme.typography.headline,
                color = BetahTheme.colors.ink,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Detail lengkap menyusul.",
                style = BetahTheme.typography.body,
                color = BetahTheme.colors.muted
            )
        }
    }
}

@BetahPreviews
@Composable
private fun DetailPlaceholderPreview() {
    BetahTheme { DetailPlaceholderScreen(placeName = "Kopi Senja Tebet", onBack = {}) }
}

@BetahFontScalePreview
@Composable
private fun DetailPlaceholderFontScalePreview() {
    BetahTheme { DetailPlaceholderScreen(placeName = "Kopi Senja Tebet", onBack = {}) }
}
