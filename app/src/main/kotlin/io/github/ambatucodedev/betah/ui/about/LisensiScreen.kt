package io.github.ambatucodedev.betah.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.search.SecondaryButton
import io.github.ambatucodedev.betah.ui.search.StateMessage
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/** The full text of one bundled license, readable offline and selectable. */
@Composable
fun LisensiScreen(
    license: AppLicense,
    state: LisensiUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = BetahTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        AboutTopBar(title = license.title, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = BetahSpacing.pageMargin,
                    end = BetahSpacing.pageMargin,
                    bottom = BetahSpacing.xl
                )
        ) {
            when (state) {
                LisensiUiState.Loading -> Text(
                    text = "Memuat lisensi…",
                    style = BetahTheme.typography.body,
                    color = colors.muted,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )

                is LisensiUiState.Loaded -> SelectionContainer {
                    Text(
                        text = state.text,
                        style = BetahTheme.typography.body,
                        color = colors.ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.card, MaterialTheme.shapes.large)
                            .padding(BetahSpacing.lg)
                    )
                }

                LisensiUiState.Failed -> StateMessage(
                    title = "Lisensi belum bisa dibuka",
                    body = "Teks lisensi belum bisa dibuka. Coba lagi sebentar."
                ) {
                    SecondaryButton(text = "Coba lagi", onClick = onRetry)
                }
            }
        }
    }
}

private const val PREVIEW_TEXT =
    "Copyright 2020 The Plus Jakarta Sans Project Authors.\n\nThis Font Software is licensed " +
        "under the SIL Open Font License, Version 1.1."

@BetahPreviews
@Composable
private fun LisensiLoadedPreview() {
    BetahTheme {
        LisensiScreen(AppLicense.PLUS_JAKARTA_SANS, LisensiUiState.Loaded(PREVIEW_TEXT), {}, {})
    }
}

@BetahPreviews
@Composable
private fun LisensiFailedPreview() {
    BetahTheme { LisensiScreen(AppLicense.MATERIAL_SYMBOLS, LisensiUiState.Failed, {}, {}) }
}

@BetahFontScalePreview
@Composable
private fun LisensiFontScalePreview() {
    BetahTheme {
        LisensiScreen(AppLicense.PLUS_JAKARTA_SANS, LisensiUiState.Loaded(PREVIEW_TEXT), {}, {})
    }
}
