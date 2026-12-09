package io.github.ambatucodedev.betah.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.ambatucodedev.betah.core.model.SearchOutcome
import io.github.ambatucodedev.betah.ui.detail.DetailPlaceholderScreen
import io.github.ambatucodedev.betah.ui.search.CariScreen
import io.github.ambatucodedev.betah.ui.search.HasilScreen
import io.github.ambatucodedev.betah.ui.search.ResultState
import io.github.ambatucodedev.betah.ui.search.SearchViewModel

/** Cari → Hasil → Detail. One [SearchViewModel] serves both search screens. */
@Composable
fun BetahNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.navigateToHasil.collect {
            navController.navigate(HasilRoute) { launchSingleTop = true }
        }
    }

    NavHost(navController = navController, startDestination = CariRoute, modifier = modifier) {
        composable<CariRoute> {
            CariScreen(
                state = state,
                onTextChange = viewModel::onTextChange,
                onToggleAspect = viewModel::onToggleAspect,
                onCrowdChange = viewModel::onCrowdChange,
                onRadiusChange = viewModel::onRadiusChange,
                onAreaSelect = viewModel::onAreaSelect,
                onPriceChange = viewModel::onPriceChange,
                onRetryAreas = viewModel::onRetryAreas,
                onSearch = viewModel::onSearch
            )
        }
        composable<HasilRoute> { entry ->
            LaunchedEffect(Unit) { viewModel.onHasilShown() }
            HasilScreen(
                form = state.form,
                result = state.result,
                areas = state.areas,
                selectedAreaId = state.form.areaId,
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
                }
            )
        }
        composable<DetailRoute> { entry ->
            val placeId = entry.toRoute<DetailRoute>().placeId
            val outcome = (state.result as? ResultState.Done)?.outcome as? SearchOutcome.Results
            DetailPlaceholderScreen(
                placeName = outcome?.places?.firstOrNull { it.id == placeId }?.name,
                onBack = { entry.ifResumed { navController.popBackStack() } }
            )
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
