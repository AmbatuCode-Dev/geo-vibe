package io.github.ambatucodedev.betah.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/** Previews a component in the light and the dark Warm & Cozy theme. */
@Preview(name = "Terang", group = "Tema")
@Preview(name = "Gelap", group = "Tema", uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class BetahPreviews

/** Previews a component at 200% font scale, to check that nothing is clipped. */
@Preview(name = "Huruf 200%", group = "Aksesibilitas", fontScale = 2f, widthDp = 360)
annotation class BetahFontScalePreview

/** The theme and page background a preview sits on. */
@Composable
internal fun PreviewSurface(content: @Composable ColumnScope.() -> Unit) {
    BetahTheme {
        Column(
            modifier = Modifier
                .background(BetahTheme.colors.paper)
                .padding(BetahSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.md),
            content = content
        )
    }
}
