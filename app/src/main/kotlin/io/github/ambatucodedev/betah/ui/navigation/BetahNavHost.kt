package io.github.ambatucodedev.betah.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.withStateAtLeast
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.ambatucodedev.betah.BetahApplication
import io.github.ambatucodedev.betah.ui.about.AppLicense
import io.github.ambatucodedev.betah.ui.about.LisensiScreen
import io.github.ambatucodedev.betah.ui.about.LisensiViewModel
import io.github.ambatucodedev.betah.ui.about.TentangScreen
import io.github.ambatucodedev.betah.ui.about.appVersionName
import io.github.ambatucodedev.betah.ui.about.versionLabel
import io.github.ambatucodedev.betah.ui.component.SimulationRibbon
import io.github.ambatucodedev.betah.ui.detail.DetailScreen
import io.github.ambatucodedev.betah.ui.detail.DetailUiState
import io.github.ambatucodedev.betah.ui.detail.DetailViewModel
import io.github.ambatucodedev.betah.ui.detail.openRoute
import io.github.ambatucodedev.betah.ui.format.areaInsteadNote
import io.github.ambatucodedev.betah.ui.format.simulationSummary
import io.github.ambatucodedev.betah.ui.review.TulisUlasanEvent
import io.github.ambatucodedev.betah.ui.review.TulisUlasanScreen
import io.github.ambatucodedev.betah.ui.review.TulisUlasanViewModel
import io.github.ambatucodedev.betah.ui.search.CariScreen
import io.github.ambatucodedev.betah.ui.search.HasilScreen
import io.github.ambatucodedev.betah.ui.search.SearchViewModel
import io.github.ambatucodedev.betah.ui.search.openAppSettings
import io.github.ambatucodedev.betah.ui.search.rememberLocationRequest
import io.github.ambatucodedev.betah.ui.simulation.SimulasiScreen
import io.github.ambatucodedev.betah.ui.simulation.SimulasiViewModel
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

/**
 * Cari → Hasil → Detail → Tulis Ulasan, with Simulasi reachable from Cari, Hasil and Detail, and
 * Tentang → Lisensi from Cari. One [SearchViewModel] serves both search screens. While Simulation
 * is on, its ribbon sits above every screen (PRD P0-8).
 */
@Composable
fun BetahNavHost(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = (context.applicationContext as BetahApplication).container.simulationStore
    val simulation by store.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val areaInsteadNote = areaInsteadNote(state, locationSimulated = simulation.area != null)

    LaunchedEffect(viewModel) {
        viewModel.navigateToHasil.collect {
            navController.navigate(HasilRoute) { launchSingleTop = true }
        }
    }

    // Paper behind the NavHost: screens cross-fade, and the window behind them is ink.
    Column(modifier.background(BetahTheme.colors.paper)) {
        if (simulation.isActive) {
            Box(
                Modifier
                    .background(BetahTheme.colors.amberSoft)
                    // Sides too: in landscape the navigation bar would otherwise cover Reset.
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
            ) {
                SimulationRibbon(simulationSummary(simulation), onReset = store::reset)
            }
        }
        NavHost(
            navController = navController,
            startDestination = CariRoute,
            // The ribbon already sits below the status bar.
            modifier = Modifier
                .weight(1f)
                .then(
                    if (simulation.isActive) {
                        Modifier.consumeWindowInsets(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            composable<CariRoute> { entry ->
                val requestLocation = rememberLocationRequest(viewModel::onPermissionResult)
                // The permission may have been turned on in the phone's settings.
                LifecycleResumeEffect(viewModel) {
                    viewModel.onCariShown()
                    onPauseOrDispose { }
                }
                CariScreen(
                    state = state,
                    onTextChange = viewModel::onTextChange,
                    onToggleAspect = viewModel::onToggleAspect,
                    onCrowdChange = viewModel::onCrowdChange,
                    onRadiusChange = viewModel::onRadiusChange,
                    onAreaSelect = viewModel::onAreaSelect,
                    onPriceChange = viewModel::onPriceChange,
                    onRetryAreas = viewModel::onRetryAreas,
                    onSearch = viewModel::onSearch,
                    simulatedArea = simulation.area,
                    onOpenSimulasi = {
                        entry.ifResumed { navController.navigate(SimulasiRoute) }
                    },
                    onOpenTentang = { entry.ifResumed { navController.navigate(TentangRoute) } },
                    isLocationAllowed = viewModel::isLocationAllowed,
                    onUseLocation = {
                        if (viewModel.isLocationAllowed()) {
                            viewModel.onUseLocation()
                        } else {
                            requestLocation()
                        }
                    },
                    onOpenAppSettings = { openAppSettings(context) }
                )
            }
            composable<HasilRoute> { entry ->
                LaunchedEffect(Unit) { viewModel.onHasilShown() }
                HasilScreen(
                    form = state.form,
                    result = state.result,
                    areas = state.areas,
                    selectedAreaId = state.form.areaId.takeUnless { state.form.useGps },
                    onBack = { entry.ifResumed { navController.popBackStack() } },
                    onOpenPlace = { placeId ->
                        entry.ifResumed { navController.navigate(DetailRoute(placeId)) }
                    },
                    onSearchWithoutPrice = viewModel::onSearchWithoutPrice,
                    onRetrySearch = viewModel::onRetrySearch,
                    onSwitchArea = { areaId ->
                        entry.ifResumed {
                            viewModel.onAreaSelect(areaId)
                            navController.popBackStack(CariRoute, inclusive = false)
                        }
                    },
                    offline = simulation.offline,
                    locationSimulated = simulation.area != null,
                    onOpenSimulasi = {
                        entry.ifResumed { navController.navigate(SimulasiRoute) }
                    },
                    areaInsteadNote = areaInsteadNote
                )
            }
            composable<DetailRoute> { entry ->
                val placeId = entry.toRoute<DetailRoute>().placeId
                val detailViewModel: DetailViewModel = viewModel(
                    factory = DetailViewModel.factory(placeId, viewModel::detailQuery)
                )
                val detailState by detailViewModel.uiState.collectAsStateWithLifecycle()
                if (detailState == DetailUiState.NoQuery) {
                    // Waits out an enter or pop transition instead of dropping the pop for good.
                    LaunchedEffect(entry) {
                        entry.lifecycle.withStateAtLeast(Lifecycle.State.RESUMED) {
                            navController.popBackStack(CariRoute, inclusive = false)
                        }
                    }
                }
                val ownReview by detailViewModel.ownReview.collectAsStateWithLifecycle()
                // Each time Detail comes back: the weather may have changed since, and Tulis Ulasan
                // may have changed the own review.
                LifecycleResumeEffect(detailViewModel) {
                    detailViewModel.refresh()
                    detailViewModel.refreshOwnReview()
                    onPauseOrDispose { }
                }
                DetailScreen(
                    state = detailState,
                    onBack = { entry.ifResumed { navController.popBackStack() } },
                    onRetry = detailViewModel::onRetry,
                    onOpenSimulasi = {
                        entry.ifResumed { navController.navigate(SimulasiRoute) }
                    },
                    onOpenRoute = { place -> openRoute(context, place) },
                    ownReview = ownReview,
                    onWriteReview = {
                        val place = (detailState as? DetailUiState.Loaded)?.detail?.place
                        if (place != null) {
                            entry.ifResumed {
                                navController.navigate(
                                    TulisUlasanRoute(place.id, place.name, place.isSample)
                                )
                            }
                        }
                    },
                    onDeleteOwnReview = detailViewModel::onDeleteOwnReview,
                    reviewDeleteFailed = detailViewModel.reviewEvents,
                    areaInsteadNote = areaInsteadNote
                )
            }
            composable<TulisUlasanRoute> { entry ->
                val route = entry.toRoute<TulisUlasanRoute>()
                val tulisViewModel: TulisUlasanViewModel =
                    viewModel(factory = TulisUlasanViewModel.factory(route.placeId))
                val tulisState by tulisViewModel.uiState.collectAsStateWithLifecycle()
                val snackbar = remember { SnackbarHostState() }
                val finished by tulisViewModel.finished.collectAsStateWithLifecycle()
                if (finished) {
                    // Waits out a transition; after a rotation the new composition tries again.
                    LaunchedEffect(entry) {
                        entry.lifecycle.withStateAtLeast(Lifecycle.State.RESUMED) {
                            navController.popBackStack()
                        }
                    }
                }
                LaunchedEffect(tulisViewModel) {
                    tulisViewModel.events.collect { event ->
                        when (event) {
                            TulisUlasanEvent.SAVE_FAILED ->
                                snackbar.showSnackbar("Ulasan belum tersimpan. Coba lagi.")

                            TulisUlasanEvent.DELETE_FAILED ->
                                snackbar.showSnackbar("Ulasan belum terhapus. Coba lagi.")
                        }
                    }
                }
                TulisUlasanScreen(
                    placeName = route.placeName,
                    isSample = route.isSample,
                    state = tulisState,
                    onTextChange = tulisViewModel::onTextChange,
                    onCorrect = tulisViewModel::onCorrect,
                    onSave = tulisViewModel::onSave,
                    onDelete = tulisViewModel::onDelete,
                    onRetryLoad = tulisViewModel::onRetryLoad,
                    onClose = { entry.ifResumed { navController.popBackStack() } },
                    snackbar = snackbar
                )
            }
            composable<SimulasiRoute> { entry ->
                val simulasiViewModel: SimulasiViewModel =
                    viewModel(factory = SimulasiViewModel.Factory)
                val simulasiState by simulasiViewModel.uiState.collectAsStateWithLifecycle()
                SimulasiScreen(
                    state = simulasiState,
                    onBack = { entry.ifResumed { navController.popBackStack() } },
                    onArea = simulasiViewModel::onArea,
                    onTime = simulasiViewModel::onTime,
                    onWeather = simulasiViewModel::onWeather,
                    onRain = simulasiViewModel::onRain,
                    onOffline = simulasiViewModel::onOffline,
                    onRetryAreas = simulasiViewModel::onRetryAreas,
                    onApply = {
                        entry.ifResumed {
                            simulasiViewModel.onApply()
                            navController.popBackStack()
                        }
                    },
                    onReset = {
                        entry.ifResumed {
                            simulasiViewModel.onReset()
                            navController.popBackStack()
                        }
                    }
                )
            }
            composable<TentangRoute> { entry ->
                TentangScreen(
                    version = remember(context) { versionLabel(appVersionName(context)) },
                    onBack = { entry.ifResumed { navController.popBackStack() } },
                    onOpenLicense = { license ->
                        entry.ifResumed { navController.navigate(LisensiRoute(license.name)) }
                    }
                )
            }
            composable<LisensiRoute> { entry ->
                val license = AppLicense.fromId(entry.toRoute<LisensiRoute>().licenseId)
                if (license == null) {
                    // A restored back stack can name a license this build no longer ships.
                    LaunchedEffect(entry) {
                        entry.lifecycle.withStateAtLeast(Lifecycle.State.RESUMED) {
                            navController.popBackStack(TentangRoute, inclusive = false)
                        }
                    }
                } else {
                    val lisensiViewModel: LisensiViewModel =
                        viewModel(factory = LisensiViewModel.factory(license))
                    val lisensiState by lisensiViewModel.uiState.collectAsStateWithLifecycle()
                    LisensiScreen(
                        license = license,
                        state = lisensiState,
                        onBack = { entry.ifResumed { navController.popBackStack() } },
                        onRetry = lisensiViewModel::onRetry
                    )
                }
            }
        }
    }
}

/**
 * Taps on a screen that is already leaving are dropped. Without this, a quick second tap on
 * back pops Cari too and leaves an empty window.
 */
private inline fun NavBackStackEntry.ifResumed(action: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) action()
}
