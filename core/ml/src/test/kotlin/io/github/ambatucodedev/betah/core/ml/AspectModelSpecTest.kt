package io.github.ambatucodedev.betah.core.ml

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class AspectModelSpecTest {
    @Test
    fun outputAxesMatchDomainEnums() {
        assertEquals(Aspect.entries.size, AspectModelSpec.ASPECT_COUNT)
        assertEquals(SentimentLabel.entries.size, AspectModelSpec.LABEL_COUNT)
    }
}
