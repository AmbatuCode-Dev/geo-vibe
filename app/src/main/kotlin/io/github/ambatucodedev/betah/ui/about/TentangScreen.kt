package io.github.ambatucodedev.betah.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.SampleTag
import io.github.ambatucodedev.betah.ui.component.focusRing
import io.github.ambatucodedev.betah.ui.component.pressedLayer
import io.github.ambatucodedev.betah.ui.search.BackButton
import io.github.ambatucodedev.betah.ui.search.clickableNoRipple
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/**
 * The Tentang screen, opened from Cari: what Betah is, how honest its data is, the OpenStreetMap
 * and Open-Meteo attribution (PRD 13), the bundled asset licenses and the app version.
 *
 * [version] is the ready label from [versionLabel]; `null` hides the row.
 */
@Composable
fun TentangScreen(
    version: String?,
    onBack: () -> Unit,
    onOpenLicense: (AppLicense) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = BetahTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        AboutTopBar(title = "Tentang Betah", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = BetahSpacing.pageMargin,
                    end = BetahSpacing.pageMargin,
                    bottom = BetahSpacing.xl
                ),
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.xl)
        ) {
            Text(text = ABOUT_INTRO, style = BetahTheme.typography.bodyLg, color = colors.ink)
            Section("Soal data") {
                InfoRow(leading = { SampleTag() }, text = ABOUT_SAMPLE)
                RowDivider()
                InfoRow(leading = { RowIcon(R.drawable.ic_science) }, text = ABOUT_SIMULATION)
                RowDivider()
                InfoRow(leading = { RowIcon(R.drawable.ic_cloud_off) }, text = ABOUT_OFFLINE)
            }
            Section("Sumber data") {
                SourceRow(OSM_ATTRIBUTION, OSM_LICENSE)
                RowDivider()
                SourceRow(OPEN_METEO_ATTRIBUTION, OPEN_METEO_LICENSE)
            }
            Section("Lisensi") {
                AppLicense.entries.forEachIndexed { index, license ->
                    if (index > 0) RowDivider()
                    LicenseRow(license) { onOpenLicense(license) }
                }
            }
            if (version != null) {
                Text(text = version, style = BetahTheme.typography.caption, color = colors.muted)
            }
        }
    }
}

/** Back button and screen title, shared by Tentang and Lisensi. */
@Composable
internal fun AboutTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.padding(BetahSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.xs)
    ) {
        BackButton(onBack)
        Text(
            text = title,
            style = BetahTheme.typography.title,
            color = BetahTheme.colors.ink,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun Section(title: String, rows: @Composable () -> Unit) {
    val colors = BetahTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(BetahSpacing.md)) {
        Text(
            text = title,
            style = BetahTheme.typography.label,
            color = colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(colors.card)
        ) {
            rows()
        }
    }
}

@Composable
private fun InfoRow(leading: @Composable () -> Unit, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(BetahSpacing.lg)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Box(Modifier.padding(top = 2.dp)) { leading() }
        Text(
            text = text,
            style = BetahTheme.typography.body,
            color = BetahTheme.colors.ink,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun RowIcon(iconRes: Int) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = BetahTheme.colors.ink,
        modifier = Modifier.size(20.dp)
    )
}

@Composable
private fun SourceRow(attribution: String, license: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(BetahSpacing.lg)
            .semantics(mergeDescendants = true) {}
    ) {
        Text(text = attribution, style = BetahTheme.typography.label, color = BetahTheme.colors.ink)
        Text(text = license, style = BetahTheme.typography.caption, color = BetahTheme.colors.muted)
    }
}

@Composable
private fun LicenseRow(license: AppLicense, onClick: () -> Unit) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(0.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickableNoRipple(interactionSource, Role.Button, onClick)
            .focusRing(focused, colors.amber, shape)
            .pressedLayer(pressed, colors.ink, shape)
            .padding(horizontal = BetahSpacing.lg, vertical = BetahSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = license.title, style = BetahTheme.typography.label, color = colors.ink)
            Text(
                text = license.licenseName,
                style = BetahTheme.typography.caption,
                color = colors.muted
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier
                .size(20.dp)
                .rotate(180f)
        )
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = BetahTheme.colors.divider,
        modifier = Modifier.padding(horizontal = BetahSpacing.lg)
    )
}

@BetahPreviews
@Composable
private fun TentangPreview() {
    BetahTheme { TentangScreen(version = "Versi 0.1.0", onBack = {}, onOpenLicense = {}) }
}

@BetahFontScalePreview
@Composable
private fun TentangFontScalePreview() {
    BetahTheme { TentangScreen(version = "Versi 0.1.0", onBack = {}, onOpenLicense = {}) }
}
