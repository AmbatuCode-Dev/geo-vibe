package io.github.ambatucodedev.betah.location

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FirstFoundTest {

    private fun after(ms: Long, answer: String?): suspend () -> String? = {
        delay(ms)
        answer
    }

    @Test
    fun takesTheFastestAnswer() = runTest {
        assertEquals("network", firstFound(listOf(after(1_000, "gps"), after(100, "network"))))
        assertEquals(100, elapsed())
    }

    @Test
    fun skipsEmptyAnswers() = runTest {
        assertEquals("gps", firstFound(listOf(after(10, null), after(100, "gps"))))
    }

    @Test
    fun nothingToAskFindsNothing() = runTest {
        assertNull(firstFound(emptyList<suspend () -> String?>()))
        assertEquals(0, elapsed())
    }

    @Test
    fun allEmptyFindsNothing() = runTest {
        assertNull(firstFound(listOf(after(10, null), after(20, null))))
    }

    @Test
    fun aFailingProviderDoesNotStopTheOthers() = runTest {
        val refused: suspend () -> String? = {
            throw SecurityException("needs the fine permission")
        }
        assertEquals("network", firstFound(listOf(refused, after(100, "network"))))
    }

    private fun TestScope.elapsed(): Int = currentTime.toInt()
}
