package io.github.ambatucodedev.betah.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/**
 * The "Contoh" tag ("tag/contoh"). Required wherever a fictional place (`PlaceResult.isSample`) is
 * shown: card, detail and map (PRD 8).
 */
@Composable
fun SampleTag(modifier: Modifier = Modifier) {
    Text(
        text = "Contoh",
        style = BetahTheme.typography.caption,
        color = BetahTheme.colors.amberInk,
        modifier = modifier
            .background(BetahTheme.colors.amberSoft, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@BetahPreviews
@Composable
private fun SampleTagPreview() {
    PreviewSurface { SampleTag() }
}
