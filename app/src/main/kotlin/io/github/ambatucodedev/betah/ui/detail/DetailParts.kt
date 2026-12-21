package io.github.ambatucodedev.betah.ui.detail

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectCount
import io.github.ambatucodedev.betah.core.model.OpenState
import io.github.ambatucodedev.betah.core.model.PlaceResult
import io.github.ambatucodedev.betah.core.model.PriceRange
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.ui.component.focusRing
import io.github.ambatucodedev.betah.ui.component.iconRes
import io.github.ambatucodedev.betah.ui.component.pressedLayer
import io.github.ambatucodedev.betah.ui.format.detailAspectSentence
import io.github.ambatucodedev.betah.ui.format.detailAspectTitle
import io.github.ambatucodedev.betah.ui.format.formatPriceLong
import io.github.ambatucodedev.betah.ui.format.littleDataNote
import io.github.ambatucodedev.betah.ui.format.openStateLabel
import io.github.ambatucodedev.betah.ui.format.priceCheckedLine
import io.github.ambatucodedev.betah.ui.format.segmentFill
import io.github.ambatucodedev.betah.ui.theme.BetahSize
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme
import java.time.LocalDate

/** Price per person and the date it was checked (PRD P0-4). */
@Composable
internal fun PriceCard(range: PriceRange?, checkedAt: LocalDate?) {
    val colors = BetahTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(horizontal = BetahSpacing.lg, vertical = 14.dp),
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
                painter = painterResource(R.drawable.ic_wallet),
                contentDescription = null,
                tint = colors.amberInk,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = range?.let(::formatPriceLong) ?: "Harga belum diketahui",
                style = BetahTheme.typography.title,
                color = colors.ink
            )
            if (range != null && checkedAt != null) {
                Text(
                    text = priceCheckedLine(checkedAt),
                    style = BetahTheme.typography.caption,
                    color = colors.muted
                )
            }
        }
    }
}

/** One aspect: name, sentence, count, and a bar where shape, not only colour, tells the label. */
@Composable
internal fun AspectCard(aspect: Aspect, count: AspectCount) {
    val colors = BetahTheme.colors
    val title = detailAspectTitle(aspect)
    val sentence = detailAspectSentence(aspect, count)
    val note = littleDataNote(count)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(BetahSpacing.lg)
            .clearAndSetSemantics {
                contentDescription = listOfNotNull(title, sentence, note).joinToString(". ")
            },
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BetahSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(aspect.detailIcon()),
                        contentDescription = null,
                        tint = colors.ink,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(text = title, style = BetahTheme.typography.label, color = colors.ink)
                }
                Text(text = sentence, style = BetahTheme.typography.caption, color = colors.muted)
            }
            if (count.hasLittleData) {
                Text(
                    text = "—",
                    style = BetahTheme.typography.numberXl,
                    color = colors.outline,
                    modifier = Modifier.padding(start = BetahSpacing.md)
                )
            } else {
                Row(
                    modifier = Modifier.padding(start = BetahSpacing.md),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = count.positive.toString(),
                        style = BetahTheme.typography.numberXl,
                        color = colors.ink
                    )
                    Text(
                        text = "/${count.total}",
                        style = BetahTheme.typography.title,
                        color = colors.muted,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
        val segments = segmentFill(count)
        if (segments.isNotEmpty() && !count.hasLittleData) SegmentBar(segments)
        if (note != null) {
            Text(
                text = note,
                style = BetahTheme.typography.caption,
                color = colors.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.paper, MaterialTheme.shapes.small)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

/** Filled = positive, hollow outlined = negative (PRD 8: not by colour alone). */
@Composable
private fun SegmentBar(segments: List<Boolean>) {
    val colors = BetahTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        segments.forEach { positive ->
            val shape = RoundedCornerShape(3.dp)
            val base = Modifier
                .weight(1f)
                .height(10.dp)
            Box(
                if (positive) {
                    base.background(colors.positive, shape)
                } else {
                    base.border(1.5.dp, colors.negative, shape)
                }
            )
        }
    }
}

/** Whether the place is open now: a clock and the text, green only while open (Figma 98:288). */
@Composable
internal fun OpenStatus(state: OpenState) {
    val color = if (state == OpenState.OPEN) BetahTheme.colors.positive else BetahTheme.colors.muted
    Row(
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_schedule),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Text(text = openStateLabel(state), style = BetahTheme.typography.caption, color = color)
    }
}

/** The big quote from a real review (PRD P0-6: never invented). */
@Composable
internal fun BigQuote(text: String, isSample: Boolean) {
    val colors = BetahTheme.colors
    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
        Box(
            Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(colors.amber, RoundedCornerShape(2.dp))
        )
        Column(
            modifier = Modifier.padding(start = 14.dp),
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_format_quote),
                contentDescription = null,
                tint = colors.amberInk,
                modifier = Modifier.size(24.dp)
            )
            Text(text = "“$text”", style = BetahTheme.typography.headline, color = colors.ink)
            if (isSample) {
                Text(
                    text = "Ulasan contoh",
                    style = BetahTheme.typography.caption,
                    color = colors.muted
                )
            }
        }
    }
}

/** The dashed box that explains why the route button is off for a sample place. */
@Composable
internal fun SampleRouteNote() {
    val colors = BetahTheme.colors
    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .dashedBorder(colors.outline, dash)
            .padding(horizontal = 14.dp, vertical = BetahSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_directions),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = "Tombol rute dimatikan karena ini tempat Contoh, biar nggak ada yang " +
                "berangkat ke alamat fiktif.",
            style = BetahTheme.typography.caption,
            color = colors.muted
        )
    }
}

private fun Modifier.dashedBorder(color: Color, dash: PathEffect): Modifier = drawBehind {
    val radius = 12.dp.toPx()
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = 1.dp.toPx(), pathEffect = dash)
    )
}

/**
 * An outlined pill button with an icon. [looksDisabled] dims it; [onClick] `null` makes it
 * disabled for TalkBack too.
 */
@Composable
internal fun OutlineIconButton(
    text: String,
    @DrawableRes icon: Int,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    looksDisabled: Boolean = false,
    stateText: String? = null
) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val clickable = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = onClick
        ).then(
            // A button that only looks disabled still says why, since TalkBack cannot see the dim.
            if (stateText != null) Modifier.semantics { stateDescription = stateText } else Modifier
        )
    } else {
        // Merged so TalkBack reads the label as one disabled button, like the clickable variant.
        Modifier.semantics(mergeDescendants = true) {
            role = Role.Button
            disabled()
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BetahSize.primaryButtonHeight)
            .alpha(if (looksDisabled || onClick == null) DISABLED_ALPHA else 1f)
            .then(clickable)
            .focusRing(focused, colors.amber, CircleShape)
            .border(1.5.dp, colors.ink, CircleShape)
            .pressedLayer(pressed, colors.ink, CircleShape)
            .padding(horizontal = BetahSpacing.xl, vertical = BetahSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = text,
            style = BetahTheme.typography.label,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
    }
}

/** The quote to show big: the place's own, else the first aspect quote in Detail order. */
internal fun bigQuoteOf(place: PlaceResult, quotes: Map<Aspect, String>, order: List<Aspect>) =
    place.quote ?: order.firstNotNullOfOrNull { quotes[it] }

@DrawableRes
internal fun Aspect.detailIcon(): Int = when (this) {
    Aspect.POWER_OUTLET -> RequestedAspect.POWER_OUTLET.iconRes()
    Aspect.CROWD -> RequestedAspect.QUIET.iconRes()
    Aspect.WIFI -> RequestedAspect.WIFI.iconRes()
    Aspect.PARKING -> RequestedAspect.PARKING.iconRes()
    Aspect.PRICE -> RequestedAspect.PRICE.iconRes()
}

private const val DISABLED_ALPHA = 0.38f
