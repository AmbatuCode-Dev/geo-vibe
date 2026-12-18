package io.github.ambatucodedev.betah.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.Area
import io.github.ambatucodedev.betah.core.model.RequestedAspect
import io.github.ambatucodedev.betah.core.model.SearchQuery
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahChip
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.BetahPrimaryButton
import io.github.ambatucodedev.betah.ui.component.BetahSegmented
import io.github.ambatucodedev.betah.ui.component.CupIllustration
import io.github.ambatucodedev.betah.ui.component.focusRing
import io.github.ambatucodedev.betah.ui.component.iconRes
import io.github.ambatucodedev.betah.ui.component.pressedLayer
import io.github.ambatucodedev.betah.ui.format.LocationMessage
import io.github.ambatucodedev.betah.ui.format.budgetHelperText
import io.github.ambatucodedev.betah.ui.format.cariLocationTitle
import io.github.ambatucodedev.betah.ui.format.chipLabel
import io.github.ambatucodedev.betah.ui.format.crowdLabel
import io.github.ambatucodedev.betah.ui.format.formatRadius
import io.github.ambatucodedev.betah.ui.format.locationMessage
import io.github.ambatucodedev.betah.ui.format.locationName
import io.github.ambatucodedev.betah.ui.format.priceFieldLabel
import io.github.ambatucodedev.betah.ui.theme.BetahSize
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme
import java.time.Instant

/** The search screen (Figma 98:128). Stateless: the state and the actions come from the NavHost. */
@Composable
fun CariScreen(
    state: SearchUiState,
    onTextChange: (String) -> Unit,
    onToggleAspect: (RequestedAspect) -> Unit,
    onCrowdChange: (Crowd) -> Unit,
    onRadiusChange: (Double) -> Unit,
    onAreaSelect: (String) -> Unit,
    onPriceChange: (PricePreset) -> Unit,
    onRetryAreas: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    simulatedArea: Area? = null,
    onOpenSimulasi: () -> Unit = {},
    onOpenTentang: () -> Unit = {},
    isLocationAllowed: () -> Boolean = { true },
    onUseLocation: () -> Unit = {},
    onOpenAppSettings: () -> Unit = {}
) {
    var showAreas by rememberSaveable { mutableStateOf(false) }
    var showPrices by rememberSaveable { mutableStateOf(false) }
    val form = state.form

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BetahTheme.colors.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BetahSpacing.pageMargin, vertical = SectionGap),
        verticalArrangement = Arrangement.spacedBy(SectionGap)
    ) {
        Greeting()
        LocationCard(
            state = state,
            simulatedArea = simulatedArea,
            // While Simulasi picks the location, the area list would only be overridden.
            onChangeArea = { if (simulatedArea != null) onOpenSimulasi() else showAreas = true },
            onRetryAreas = onRetryAreas,
            onRadiusChange = onRadiusChange,
            onUseLocation = onUseLocation,
            onOpenAppSettings = onOpenAppSettings
        )
        if (state.cariError == CariError.CLASSIFIER_UNAVAILABLE) ClassifierWarning()
        NeedsField(form = form, error = state.cariError, onTextChange = onTextChange)
        AspectChips(form = form, error = state.cariError, onToggleAspect = onToggleAspect)
        Section(title = "Suasana", spacing = ChipSectionGap) {
            BetahSegmented(
                options = Crowd.entries,
                selected = form.crowd,
                onSelect = onCrowdChange,
                label = ::crowdLabel
            )
        }
        Section(title = "Budget per orang") {
            BudgetField(price = form.price, onClick = { showPrices = true })
            Text(
                text = budgetHelperText(),
                style = BetahTheme.typography.caption,
                color = BetahTheme.colors.muted
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BetahPrimaryButton(
                text = if (state.isSearchingFromCari) "Lagi nyari…" else "Cari tempat",
                onClick = onSearch,
                enabled = state.canSubmit,
                modifier = Modifier.fillMaxWidth()
            )
            TentangLink(onClick = onOpenTentang)
        }
    }

    val areas = state.areas
    if (showAreas && areas is AreasState.Ready) {
        AreaPickerSheet(
            areas = areas.areas,
            selectedId = form.areaId.takeUnless { form.useGps },
            onSelect = onAreaSelect,
            onDismiss = { showAreas = false },
            onOpenSimulasi = onOpenSimulasi,
            location = LocationChoice(
                selected = form.useGps,
                asksFirst = !isLocationAllowed(),
                onSelect = onUseLocation
            )
        )
    }
    if (showPrices) {
        PricePickerSheet(
            selected = form.price,
            onSelect = onPriceChange,
            onDismiss = { showPrices = false }
        )
    }
}

/** "Tentang Betah" under the search button (Figma 98:179), with a 48dp tap area. */
@Composable
private fun TentangLink(onClick: () -> Unit) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickableNoRipple(interactionSource, Role.Button, onClick)
            .focusRing(focused, colors.amber, MaterialTheme.shapes.small)
            .pressedLayer(pressed, colors.ink, MaterialTheme.shapes.small)
            .padding(horizontal = BetahSpacing.md)
    ) {
        Text(text = "Tentang Betah", style = BetahTheme.typography.label, color = colors.muted)
    }
}

@Composable
private fun Greeting() {
    // The cup sits beside the greeting (Figma 98:131), so the heading wraps to two lines.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.xs)
        ) {
            Text(
                text = "Halo, mau kerja atau nongkrong?",
                style = BetahTheme.typography.caption,
                color = BetahTheme.colors.muted
            )
            Text(
                text = "Mau betah di mana hari ini?",
                style = BetahTheme.typography.headline,
                color = BetahTheme.colors.ink,
                modifier = Modifier.semantics { heading() }
            )
        }
        CupIllustration()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationCard(
    state: SearchUiState,
    simulatedArea: Area?,
    onChangeArea: () -> Unit,
    onRetryAreas: () -> Unit,
    onRadiusChange: (Double) -> Unit,
    onUseLocation: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val colors = BetahTheme.colors
    val typography = BetahTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.inkRaised, MaterialTheme.shapes.large)
            .padding(BetahSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.lg)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(colors.accentOnDark, CircleShape)
                    .padding(BetahSpacing.sm)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_location_on),
                    contentDescription = null,
                    tint = colors.ink,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = cariLocationTitle(simulatedArea),
                    style = typography.caption,
                    color = colors.onInkMuted
                )
                val areaText = when {
                    simulatedArea != null -> simulatedArea.name
                    state.areas is AreasState.Loading -> "Memuat area…"
                    state.areas is AreasState.Failed -> "Daftar area gagal dimuat."
                    else -> locationName(state.gps, state.selectedArea?.name) ?: "Belum ada area"
                }
                Text(text = areaText, style = typography.label, color = colors.card)
            }
            when {
                simulatedArea != null -> DarkTextButton("Ubah", onChangeArea)
                state.areas is AreasState.Failed -> DarkTextButton("Coba lagi", onRetryAreas)
                state.areas is AreasState.Ready -> DarkTextButton("Ubah", onChangeArea)
            }
        }
        val message = state.selectedArea?.let { locationMessage(state.gps, it.name) }
        // A simulated location wins over GPS, so what happened to GPS does not matter then.
        if (message != null && simulatedArea == null) {
            LocationMessageBox(
                message = message,
                onAction = if (message.opensSettings) onOpenAppSettings else onUseLocation
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Radius pencarian",
                style = typography.body,
                color = colors.onInkMuted,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatRadius(state.form.radiusKm),
                style = typography.title,
                color = colors.accentOnDark
            )
        }
        val sliderColors = SliderDefaults.colors(
            thumbColor = colors.accentOnDark,
            activeTrackColor = colors.accentOnDark,
            inactiveTrackColor = colors.ink
        )
        Column {
            Slider(
                value = state.form.radiusKm.toFloat(),
                onValueChange = { onRadiusChange(it.toDouble()) },
                valueRange = SearchForm.MIN_RADIUS_KM.toFloat()..SearchForm.MAX_RADIUS_KM.toFloat(),
                steps = RADIUS_STEPS,
                colors = sliderColors,
                modifier = Modifier.semantics {
                    stateDescription = formatRadius(state.form.radiusKm)
                },
                // Figma 98:147: a 24dp round thumb on a 4dp track, without step dots.
                thumb = {
                    Box(
                        Modifier
                            .size(SliderThumbSize)
                            .background(colors.accentOnDark, CircleShape)
                    )
                },
                track = { sliderState ->
                    SliderDefaults.Track(
                        sliderState = sliderState,
                        modifier = Modifier.height(SliderTrackHeight),
                        colors = sliderColors,
                        drawStopIndicator = null,
                        drawTick = { _, _ -> },
                        thumbTrackGapSize = 0.dp
                    )
                }
            )
            Row {
                Text(
                    text = formatRadius(SearchForm.MIN_RADIUS_KM),
                    style = typography.caption,
                    color = colors.onInkMuted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatRadius(SearchForm.MAX_RADIUS_KM),
                    style = typography.caption,
                    color = colors.onInkMuted
                )
            }
        }
    }
}

/** Why the phone's position is not used, with the way out (Figma 265:1429). */
@Composable
private fun LocationMessageBox(message: LocationMessage, onAction: () -> Unit) {
    val colors = BetahTheme.colors
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.ink, shape)
            // In dark mode the box and the card around it are the same color.
            .then(
                if (colors.ink == colors.inkRaised) {
                    Modifier.border(1.dp, colors.outline, shape)
                } else {
                    Modifier
                }
            )
            .padding(start = 14.dp, top = BetahSpacing.md, end = 14.dp)
    ) {
        Text(
            text = message.text,
            style = BetahTheme.typography.body,
            color = colors.card,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        DarkTextButton(
            text = if (message.opensSettings) "Buka pengaturan" else "Coba lagi",
            onClick = onAction,
            // Lines up the label, not the edge of its tap area, with the text above.
            modifier = Modifier.offset(x = -BetahSpacing.sm)
        )
    }
}

/** A text button on the dark location card, with a 48dp tap area. */
@Composable
private fun DarkTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = BetahSize.minTouchTarget)
            .clickableNoRipple(interactionSource, Role.Button, onClick)
            .focusRing(focused, colors.accentOnDark, MaterialTheme.shapes.small)
            .pressedLayer(pressed, colors.card, MaterialTheme.shapes.small)
            .padding(horizontal = BetahSpacing.sm)
    ) {
        Text(text = text, style = BetahTheme.typography.label, color = colors.accentOnDark)
    }
}

@Composable
private fun ClassifierWarning() {
    val colors = BetahTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.warningContainer, MaterialTheme.shapes.medium)
            .padding(BetahSpacing.lg)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .background(colors.warning, CircleShape)
        ) {
            Text(text = "!", style = BetahTheme.typography.label, color = colors.onWarning)
        }
        Column(verticalArrangement = Arrangement.spacedBy(BetahSpacing.xs)) {
            Text(
                text = "Pembaca tulisan gagal dimuat",
                style = BetahTheme.typography.label,
                color = colors.onWarningContainer
            )
            Text(
                text = "Pakai tombol kebutuhan dulu. Tulisanmu tetap disimpan dan bisa dibaca " +
                    "lagi nanti.",
                style = BetahTheme.typography.body,
                color = colors.onWarningContainer
            )
        }
    }
}

@Composable
private fun NeedsField(form: SearchForm, error: CariError?, onTextChange: (String) -> Unit) {
    val colors = BetahTheme.colors
    val message = when {
        error == CariError.TOO_LONG ->
            "Terlalu panjang buat dipahami. Ringkas jadi kebutuhan utamanya aja, misal " +
                "“tenang, colokan, wifi kencang”."

        error == CariError.NO_ASPECT ->
            "Belum ketangkep kebutuhanmu dari tulisan itu. Pilih minimal satu kebutuhan di " +
                "bawah; tulisanmu tetap disimpan."

        form.isTextTooLong -> "Maksimal 200 karakter. Ringkas dulu ya."

        error == CariError.CLASSIFIER_UNAVAILABLE -> "Sementara belum bisa dibaca"

        else -> null
    }
    val isError = (message != null && error != CariError.CLASSIFIER_UNAVAILABLE) ||
        form.isTextTooLong
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        errorContainerColor = colors.card,
        focusedBorderColor = colors.amber,
        unfocusedBorderColor = colors.outline,
        errorBorderColor = colors.negative,
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        errorTextColor = colors.ink,
        focusedPlaceholderColor = colors.muted,
        unfocusedPlaceholderColor = colors.muted,
        cursorColor = colors.amber
    )
    val interactionSource = remember { MutableInteractionSource() }
    Section(title = "Ceritain kebutuhanmu") {
        // The counter sits inside the box, bottom right (Figma 98:156). The text keeps clear of it.
        Box(Modifier.fillMaxWidth()) {
            BasicTextField(
                value = form.text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = InputMinHeight),
                textStyle = BetahTheme.typography.body.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.amber),
                interactionSource = interactionSource,
                decorationBox = { innerTextField ->
                    OutlinedTextFieldDefaults.DecorationBox(
                        value = form.text,
                        innerTextField = innerTextField,
                        enabled = true,
                        singleLine = false,
                        visualTransformation = VisualTransformation.None,
                        interactionSource = interactionSource,
                        isError = isError,
                        placeholder = {
                            Text(
                                text = "Contoh: tempat tenang buat kerja 3 jam, butuh colokan",
                                style = BetahTheme.typography.body
                            )
                        },
                        colors = fieldColors,
                        contentPadding = PaddingValues(
                            start = BetahSpacing.lg,
                            top = BetahSpacing.lg,
                            end = BetahSpacing.lg,
                            bottom = CounterClearance
                        ),
                        container = {
                            OutlinedTextFieldDefaults.Container(
                                enabled = true,
                                isError = isError,
                                interactionSource = interactionSource,
                                colors = fieldColors,
                                shape = MaterialTheme.shapes.medium
                            )
                        }
                    )
                }
            )
            Text(
                text = "${form.text.length}/${SearchQuery.MAX_TEXT_LENGTH}",
                style = BetahTheme.typography.caption,
                color = if (form.isTextTooLong) colors.negative else colors.muted,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = BetahSpacing.lg, bottom = BetahSpacing.lg)
            )
        }
        if (message != null) {
            Text(
                text = message,
                style = BetahTheme.typography.caption,
                color = if (isError) colors.negative else colors.muted,
                modifier = Modifier
                    .padding(horizontal = BetahSpacing.lg)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AspectChips(
    form: SearchForm,
    error: CariError?,
    onToggleAspect: (RequestedAspect) -> Unit
) {
    val mustPick = error == CariError.NO_ASPECT || error == CariError.CLASSIFIER_UNAVAILABLE
    Section(
        title = if (mustPick) "Pilih kebutuhan" else "Atau pilih kebutuhan",
        spacing = ChipSectionGap
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            CHIP_ASPECTS.forEach { aspect ->
                BetahChip(
                    label = chipLabel(aspect),
                    selected = aspect in form.chipAspects,
                    onClick = { onToggleAspect(aspect) },
                    icon = aspect.iconRes()
                )
            }
        }
    }
}

@Composable
private fun BudgetField(price: PricePreset, onClick: () -> Unit) {
    val colors = BetahTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BetahSize.minTouchTarget)
            .clickableNoRipple(interactionSource, Role.Button, onClick)
            .focusRing(focused, colors.amber, shape)
            .background(colors.card, shape)
            .border(1.dp, colors.outline, shape)
            .pressedLayer(pressed, colors.ink, shape)
            .padding(horizontal = BetahSpacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm)
    ) {
        Text(
            text = priceFieldLabel(price),
            style = BetahTheme.typography.bodyLg,
            color = colors.ink,
            modifier = Modifier.weight(1f)
        )
        Text(text = "Ganti", style = BetahTheme.typography.label, color = colors.amberInk)
    }
}

@Composable
internal fun Section(
    title: String,
    spacing: androidx.compose.ui.unit.Dp = BetahSpacing.sm,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        Text(
            text = title,
            style = BetahTheme.typography.label,
            color = BetahTheme.colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

private val SectionGap = 20.dp
private val ChipSectionGap = 10.dp
private val InputMinHeight = 112.dp

/** Room below the text for the counter: its line plus the gap above and below it. */
private val CounterClearance = 48.dp
private val SliderThumbSize = 24.dp
private val SliderTrackHeight = 4.dp

/** 0,5 to 5 km in 0,5 km steps: 10 values, so 8 steps between the ends. */
private const val RADIUS_STEPS = 8

// Previews

private val readyState = SearchUiState(
    form = SearchForm(areaId = "tebet"),
    areas = AreasState.Ready(SampleData.areas)
)

private val longText = "Aku mau cari tempat yang tenang buat ngerjain skripsi seharian dari pagi " +
    "sampai sore, kalau bisa ada colokan di tiap meja, wifi kencang, makanan berat, musholla, " +
    "parkir motor luas, dan nggak terlalu mahal ya"

@Composable
private fun CariPreview(state: SearchUiState, simulatedArea: Area? = null) {
    BetahTheme {
        CariScreen(
            state = state,
            onTextChange = {},
            onToggleAspect = {},
            onCrowdChange = {},
            onRadiusChange = {},
            onAreaSelect = {},
            onPriceChange = {},
            onRetryAreas = {},
            onSearch = {},
            simulatedArea = simulatedArea
        )
    }
}

@BetahPreviews
@Composable
private fun CariNormalPreview() {
    CariPreview(
        readyState.copy(
            form = readyState.form.copy(
                chipAspects = setOf(RequestedAspect.POWER_OUTLET),
                crowd = Crowd.QUIET,
                price = PricePreset.FROM_25K_TO_50K
            )
        )
    )
}

@BetahPreviews
@Composable
private fun CariAreasLoadingPreview() {
    CariPreview(SearchUiState())
}

@BetahPreviews
@Composable
private fun CariAreasFailedPreview() {
    CariPreview(SearchUiState(areas = AreasState.Failed))
}

@BetahPreviews
@Composable
private fun CariNoAspectPreview() {
    CariPreview(
        readyState.copy(
            form = readyState.form.copy(text = "pengen tempat yang enak aja deh"),
            cariError = CariError.NO_ASPECT
        )
    )
}

@BetahPreviews
@Composable
private fun CariTooLongPreview() {
    CariPreview(
        readyState.copy(
            form = readyState.form.copy(text = longText.take(196)),
            cariError = CariError.TOO_LONG
        )
    )
}

@BetahPreviews
@Composable
private fun CariOver200Preview() {
    CariPreview(readyState.copy(form = readyState.form.copy(text = longText + " banget sih")))
}

@BetahPreviews
@Composable
private fun CariClassifierPreview() {
    CariPreview(
        readyState.copy(
            form = readyState.form.copy(text = "Tempat tenang buat kerja 3 jam, butuh colokan"),
            cariError = CariError.CLASSIFIER_UNAVAILABLE
        )
    )
}

@BetahPreviews
@Composable
private fun CariSearchingPreview() {
    CariPreview(
        readyState.copy(form = readyState.form.copy(text = "sepi"), isSearchingFromCari = true)
    )
}

private val previewPosition = GpsState.Found(SampleData.tebet.center, Instant.EPOCH)

@BetahPreviews
@Composable
private fun CariLocatingPreview() {
    CariPreview(readyState.copy(gps = GpsState.Locating))
}

@BetahPreviews
@Composable
private fun CariLastKnownLocationPreview() {
    CariPreview(readyState.copy(gps = previewPosition.copy(isLastKnown = true)))
}

@BetahPreviews
@Composable
private fun CariLocationDeniedPreview() {
    CariPreview(readyState.copy(gps = GpsState.Failed(GpsFailure.DENIED_FOR_GOOD)))
}

@BetahFontScalePreview
@Composable
private fun CariLocationNotFoundFontScalePreview() {
    CariPreview(readyState.copy(gps = GpsState.Failed(GpsFailure.NOT_FOUND)))
}

@BetahFontScalePreview
@Composable
private fun CariFontScalePreview() {
    CariNormalPreview()
}

@BetahFontScalePreview
@Composable
private fun CariTooLongFontScalePreview() {
    CariTooLongPreview()
}

@Preview(name = "Layar penuh", heightDp = 1200)
@Composable
private fun CariFullHeightPreview() {
    CariNormalPreview()
}

@BetahPreviews
@Composable
private fun CariSimulatedPreview() {
    CariPreview(readyState, simulatedArea = SampleData.rawamangun)
}
