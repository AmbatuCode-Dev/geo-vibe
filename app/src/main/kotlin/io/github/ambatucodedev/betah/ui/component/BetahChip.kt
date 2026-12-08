package io.github.ambatucodedev.betah.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

private val ChipHeight = 40.dp
private val ChipIconSize = 18.dp

/**
 * A need chip ("chip/kebutuhan" in Figma). Looks 40dp tall and taps at 48dp. When selected it is
 * filled with the accent and shows a check, so the state is never shown by colour alone.
 *
 * @param icon Shown before the label while not selected; the check replaces it when selected.
 */
@Composable
fun BetahChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true
) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val container = when {
        selected && enabled -> colors.amber
        selected -> colors.ink.copy(alpha = DISABLED_CONTAINER_ALPHA)
        else -> colors.card
    }
    val content = when {
        !enabled -> colors.ink.copy(alpha = DISABLED_CONTENT_ALPHA)
        selected -> colors.onAmber
        else -> colors.ink
    }
    val border = when {
        selected -> null
        enabled -> colors.outline
        else -> colors.ink.copy(alpha = DISABLED_CONTAINER_ALPHA)
    }
    val leadingIcon = if (selected) R.drawable.ic_check else icon

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onClick() }
            )
            .focusRing(focused, colors.amber, CircleShape)
            .heightIn(min = ChipHeight)
            .background(container, CircleShape)
            .then(if (border != null) Modifier.border(1.dp, border, CircleShape) else Modifier)
            .pressedLayer(pressed, if (selected) colors.onAmber else colors.ink, CircleShape)
            .padding(start = if (leadingIcon != null) 12.dp else 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                painter = painterResource(leadingIcon),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(ChipIconSize)
            )
        }
        Text(text = label, style = BetahTheme.typography.label, color = content)
    }
}

@BetahPreviews
@Composable
private fun BetahChipPreview() {
    PreviewSurface {
        val power = RequestedAspect.POWER_OUTLET.iconRes()
        val wifi = RequestedAspect.WIFI.iconRes()
        BetahChip("Colokan", selected = false, onClick = {}, icon = power)
        BetahChip("Colokan", selected = true, onClick = {}, icon = power)
        BetahChip("Murah menurut ulasan", selected = false, onClick = {})
        BetahChip("Wifi kencang", selected = false, onClick = {}, icon = wifi, enabled = false)
        BetahChip("Wifi kencang", selected = true, onClick = {}, enabled = false)
    }
}

@BetahFontScalePreview
@Composable
private fun BetahChipFontScalePreview() {
    PreviewSurface {
        BetahChip("Parkir", selected = true, onClick = {}, icon = RequestedAspect.PARKING.iconRes())
    }
}
