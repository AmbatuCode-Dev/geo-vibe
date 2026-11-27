package io.github.ambatucodedev.betah

import io.github.ambatucodedev.betah.core.model.SearchQuery
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Test

class AppContainerTest {
    @Test
    fun providesSearchPlaces() = runTest {
        assertNotNull(AppContainer().searchPlaces(SearchQuery()))
    }
}
