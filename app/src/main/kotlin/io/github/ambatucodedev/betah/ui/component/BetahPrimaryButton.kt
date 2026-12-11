package io.github.ambatucodedev.betah.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.ui.theme.BetahSize
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/** The main action of a screen ("button/primary"): a 56dp accent pill, for example "Cari tempat". */
@Composable
fun BetahPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val container = if (enabled) colors.amber else colors.ink.copy(alpha = DISABLED_CONTAINER_ALPHA)
    val content = if (enabled) colors.onAmber else colors.ink.copy(alpha = DISABLED_CONTENT_ALPHA)

    Box(
        modifier = modifier
            .heightIn(min = BetahSize.primaryButtonHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .focusRing(focused, colors.amber, CircleShape)
            .background(container, CircleShape)
            .pressedLayer(pressed, colors.onAmber, CircleShape)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = BetahTheme.typography.label,
            color = content,
            textAlign = TextAlign.Center
        )
    }
}

@BetahPreviews
@Composable
private fun BetahPrimaryButtonPreview() {
    PreviewSurface {
        BetahPrimaryButton("Cari tempat", onClick = {}, modifier = Modifier.fillMaxWidth())
        BetahPrimaryButton(
            text = "Cari tempat",
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            enabled = false
        )
    }
}

@BetahFontScalePreview
@Composable
private fun BetahPrimaryButtonFontScalePreview() {
    PreviewSurface {
        BetahPrimaryButton("Cari tempat", onClick = {}, modifier = Modifier.fillMaxWidth())
    }
}
