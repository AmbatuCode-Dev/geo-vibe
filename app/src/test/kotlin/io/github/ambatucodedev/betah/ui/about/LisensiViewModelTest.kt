package io.github.ambatucodedev.betah.ui.about

import io.github.ambatucodedev.betah.ui.search.MainDispatcherRule
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LisensiViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun loadsText() = runTest(mainRule.dispatcher) {
        val vm = LisensiViewModel(AppLicense.PLUS_JAKARTA_SANS) { "isi" }
        advanceUntilIdle()
        assertEquals(LisensiUiState.Loaded("isi"), vm.uiState.value)
    }

    @Test
    fun loadedTextIsReflowed() = runTest(mainRule.dispatcher) {
        val vm = LisensiViewModel(AppLicense.PLUS_JAKARTA_SANS) { "satu\ndua" }
        advanceUntilIdle()
        assertEquals(LisensiUiState.Loaded("satu dua"), vm.uiState.value)
    }

    @Test
    fun readsTheLicenseAsset() = runTest(mainRule.dispatcher) {
        var asked: String? = null
        LisensiViewModel(AppLicense.MATERIAL_SYMBOLS) {
            asked = it
            ""
        }
        advanceUntilIdle()
        assertEquals("licenses/material_symbols_APACHE-2.0.txt", asked)
    }

    @Test
    fun failureShowsFailedThenRetryLoads() = runTest(mainRule.dispatcher) {
        var broken = true
        val vm = LisensiViewModel(AppLicense.PLUS_JAKARTA_SANS) {
            if (broken) throw IOException("hilang") else "isi"
        }
        advanceUntilIdle()
        assertEquals(LisensiUiState.Failed, vm.uiState.value)

        broken = false
        vm.onRetry()
        assertEquals(LisensiUiState.Loading, vm.uiState.value)
        advanceUntilIdle()
        assertEquals(LisensiUiState.Loaded("isi"), vm.uiState.value)
    }
}
