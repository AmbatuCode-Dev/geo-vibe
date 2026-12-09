package io.github.ambatucodedev.betah.ui.simulation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.testing.SampleData
import io.github.ambatucodedev.betah.ui.component.BetahChip
import io.github.ambatucodedev.betah.ui.component.BetahFontScalePreview
import io.github.ambatucodedev.betah.ui.component.BetahPreviews
import io.github.ambatucodedev.betah.ui.component.BetahPrimaryButton
import io.github.ambatucodedev.betah.ui.component.BetahSegmented
import io.github.ambatucodedev.betah.ui.format.dayLong
import io.github.ambatucodedev.betah.ui.format.formatClock
import io.github.ambatucodedev.betah.ui.search.AreasState
import io.github.ambatucodedev.betah.ui.search.BackButton
import io.github.ambatucodedev.betah.ui.search.HasilTextButton
import io.github.ambatucodedev.betah.ui.search.SecondaryButton
import io.github.ambatucodedev.betah.ui.theme.BetahSpacing
import io.github.ambatucodedev.betah.ui.theme.BetahTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

/** The Simulasi screen (Figma "Simulasi", PRD P0-8). Changes apply only on "Terapkan". */
@Composable
fun SimulasiScreen(
    state: SimulasiUiState,
    onBack: () -> Unit,
    onArea: (String?) -> Unit,
    onTime: (LocalDateTime?) -> Unit,
    onWeather: (WeatherChoice) -> Unit,
    onRain: (Int) -> Unit,
    onOffline: (Boolean) -> Unit,
    onRetryAreas: () -> Unit,
    onApply: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = BetahTheme.colors
    val draft = state.draft
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier.padding(BetahSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BetahSpacing.xs)
        ) {
            BackButton(onBack)
            Text(
                text = "Simulasi",
                style = BetahTheme.typography.title,
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
        }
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
            Text(
                text = "Ganti kondisi buat demo. Selama aktif, semua layar diberi pita " +
                    "Simulasi sampai kamu reset.",
                style = BetahTheme.typography.body,
                color = colors.muted
            )
            Group("Lokasi") { LocationChoices(draft.areaId, state.areas, onArea, onRetryAreas) }
            Group("Hari & jam") { TimeCard(draft.time, onTime) }
            Group("Cuaca") { WeatherChoices(draft, onWeather, onRain) }
            Group("Koneksi") { OfflineRow(draft.offline, onOffline) }
            Column(verticalArrangement = Arrangement.spacedBy(BetahSpacing.md)) {
                BetahPrimaryButton(
                    text = "Terapkan",
                    onClick = onApply,
                    modifier = Modifier.fillMaxWidth()
                )
                SecondaryButton(text = "Reset ke kondisi asli", onClick = onReset)
            }
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(BetahSpacing.md)) {
        Text(
            text = title,
            style = BetahTheme.typography.label,
            color = BetahTheme.colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocationChoices(
    areaId: String?,
    areas: AreasState,
    onArea: (String?) -> Unit,
    onRetry: () -> Unit
) {
    val colors = BetahTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)
    ) {
        BetahChip(
            label = "Pakai lokasi di Cari",
            selected = areaId == null,
            onClick = { onArea(null) }
        )
        if (areas is AreasState.Ready) {
            areas.areas.forEach { area ->
                BetahChip(
                    label = area.name,
                    selected = area.id == areaId,
                    onClick = { onArea(area.id) },
                    icon = R.drawable.ic_location_on
                )
            }
        }
    }
    when (areas) {
        AreasState.Loading ->
            Text("Memuat area…", style = BetahTheme.typography.body, color = colors.muted)

        AreasState.Failed -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Daftar area gagal dimuat.",
                style = BetahTheme.typography.body,
                color = colors.muted,
                modifier = Modifier.weight(1f)
            )
            HasilTextButton("Coba lagi", onRetry, description = "Coba lagi muat area")
        }

        is AreasState.Ready -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeCard(time: LocalDateTime?, onTime: (LocalDateTime?) -> Unit) {
    val colors = BetahTheme.colors
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var pickedDate by rememberSaveable { mutableStateOf<Long?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, MaterialTheme.shapes.large)
            .padding(start = BetahSpacing.lg, top = BetahSpacing.md, bottom = BetahSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_schedule),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = time?.let { "${dayLong(it.dayOfWeek)}, ${formatClock(it.toLocalTime())}" }
                    ?: "Pakai jam HP",
                style = BetahTheme.typography.title,
                color = colors.ink
            )
            Text(
                text = "Dipakai buat status buka dan risiko perjalanan",
                style = BetahTheme.typography.caption,
                color = colors.muted
            )
        }
        HasilTextButton("Ganti", { pickingDate = true }, description = "Ganti hari dan jam")
    }

    if (pickingDate) {
        val initial = (time ?: LocalDateTime.now()).toLocalDate()
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC)
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickedDate = dateState.selectedDateMillis
                    pickingDate = false
                }) { Text("Lanjut") }
            },
            dismissButton = {
                TextButton(onClick = { pickingDate = false }) { Text("Batal") }
            }
        ) { DatePicker(state = dateState) }
    }

    pickedDate?.let { millis ->
        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
        val initial = time?.toLocalTime() ?: LocalTime.of(14, 0)
        val timeState = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickedDate = null },
            title = { Text("Pilih jam") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    onTime(LocalDateTime.of(date, LocalTime.of(timeState.hour, timeState.minute)))
                    pickedDate = null
                }) { Text("Pakai") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onTime(null)
                    pickedDate = null
                }) { Text("Pakai jam HP") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeatherChoices(
    draft: SimulasiDraft,
    onWeather: (WeatherChoice) -> Unit,
    onRain: (Int) -> Unit
) {
    val colors = BetahTheme.colors
    BetahSegmented(
        options = WeatherChoice.entries,
        selected = draft.weather,
        onSelect = onWeather,
        label = ::weatherLabel
    )
    if (draft.weather == WeatherChoice.RAIN) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.card, MaterialTheme.shapes.large)
                .padding(BetahSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(BetahSpacing.sm)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Curah hujan",
                    style = BetahTheme.typography.body,
                    color = colors.ink,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${draft.rainMm} mm/jam",
                    style = BetahTheme.typography.title,
                    color = colors.amberInk
                )
            }
            val sliderColors = SliderDefaults.colors(
                thumbColor = colors.amber,
                activeTrackColor = colors.amber,
                inactiveTrackColor = colors.divider
            )
            Slider(
                value = draft.rainMm.toFloat(),
                onValueChange = { onRain(Math.round(it)) },
                valueRange = MIN_RAIN_MM.toFloat()..MAX_RAIN_MM.toFloat(),
                steps = MAX_RAIN_MM - MIN_RAIN_MM - 1,
                colors = sliderColors,
                modifier = Modifier.semantics { stateDescription = "${draft.rainMm} mm per jam" },
                thumb = {
                    Box(
                        Modifier
                            .size(20.dp)
                            .background(colors.amber, CircleShape)
                    )
                },
                track = { sliderState ->
                    SliderDefaults.Track(
                        sliderState = sliderState,
                        modifier = Modifier.height(4.dp),
                        colors = sliderColors,
                        drawStopIndicator = null,
                        drawTick = { _, _ -> },
                        thumbTrackGapSize = 0.dp
                    )
                }
            )
            Row {
                Text(
                    text = "$MIN_RAIN_MM",
                    style = BetahTheme.typography.caption,
                    color = colors.muted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$MAX_RAIN_MM mm/jam",
                    style = BetahTheme.typography.caption,
                    color = colors.muted
                )
            }
        }
    }
    Text(
        text = "\"Tak ada\" meniru cuaca yang gagal dimuat: risiko dihitung 0,5 dan hasil diberi " +
            "label cuaca tidak tersedia.",
        style = BetahTheme.typography.caption,
        color = colors.muted
    )
}

@Composable
private fun OfflineRow(offline: Boolean, onOffline: (Boolean) -> Unit) {
    val colors = BetahTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(colors.card, MaterialTheme.shapes.large)
            .toggleable(value = offline, role = Role.Switch, onValueChange = onOffline)
            .padding(BetahSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BetahSpacing.md)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cloud_off),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(24.dp)
        )
        Column(Modifier.weight(1f)) {
            Text("Mode offline", style = BetahTheme.typography.label, color = colors.ink)
            Text(
                text = "Cuaca dan rute Maps dimatikan. Pencarian tetap jalan.",
                style = BetahTheme.typography.caption,
                color = colors.muted
            )
        }
        Switch(
            checked = offline,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.amber,
                checkedThumbColor = colors.onAmber
            )
        )
    }
}

private fun weatherLabel(choice: WeatherChoice): String = when (choice) {
    WeatherChoice.LIVE -> "Asli"
    WeatherChoice.SUNNY -> "Cerah"
    WeatherChoice.RAIN -> "Hujan"
    WeatherChoice.UNAVAILABLE -> "Tak ada"
}

// Previews

@Composable
private fun SimulasiPreview(state: SimulasiUiState) {
    BetahTheme {
        SimulasiScreen(state, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

private val filled = SimulasiUiState(
    draft = SimulasiDraft(
        areaId = "tebet",
        time = LocalDateTime.of(LocalDate.of(2026, 12, 12), LocalTime.of(14, 0)),
        weather = WeatherChoice.RAIN,
        offline = true
    ),
    areas = AreasState.Ready(SampleData.areas)
)

@BetahPreviews
@Composable
private fun SimulasiDefaultPreview() =
    SimulasiPreview(SimulasiUiState(SimulasiDraft(), AreasState.Ready(SampleData.areas)))

@BetahPreviews
@Composable
private fun SimulasiFilledPreview() = SimulasiPreview(filled)

@BetahPreviews
@Composable
private fun SimulasiAreasLoadingPreview() = SimulasiPreview(SimulasiUiState(SimulasiDraft()))

@BetahPreviews
@Composable
private fun SimulasiAreasFailedPreview() =
    SimulasiPreview(SimulasiUiState(SimulasiDraft(), AreasState.Failed))

@BetahFontScalePreview
@Composable
private fun SimulasiFontScalePreview() = SimulasiPreview(filled)
