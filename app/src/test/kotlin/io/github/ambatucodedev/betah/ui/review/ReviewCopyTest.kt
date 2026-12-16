package io.github.ambatucodedev.betah.ui.review

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.Aspect.CROWD
import io.github.ambatucodedev.betah.core.model.Aspect.PRICE
import io.github.ambatucodedev.betah.core.model.Aspect.WIFI
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.ReviewSentence
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.core.model.SentimentLabel.NEGATIVE
import io.github.ambatucodedev.betah.core.model.SentimentLabel.NONE
import io.github.ambatucodedev.betah.core.model.SentimentLabel.POSITIVE
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewCopyTest {

    private fun s(
        text: String,
        predicted: Map<Aspect, SentimentLabel> = emptyMap(),
        corrected: Map<Aspect, SentimentLabel> = emptyMap()
    ) = ReviewSentence(
        text = text,
        predicted = predicted.mapValues { AspectPrediction(it.value, 0.9f) },
        corrected = corrected
    )

    @Test
    fun labelTexts() {
        assertEquals("positif", reviewLabelText(WIFI, POSITIVE))
        assertEquals("negatif", reviewLabelText(WIFI, NEGATIVE))
        assertEquals("sepi", reviewLabelText(CROWD, POSITIVE))
        assertEquals("rame", reviewLabelText(CROWD, NEGATIVE))
        assertEquals("tidak dibahas", reviewLabelText(PRICE, NONE))
    }

    @Test
    fun shownIncludesCorrectedToNone() {
        val x = s(
            "Wifi oke.",
            predicted = mapOf(WIFI to POSITIVE),
            corrected = mapOf(WIFI to NONE, CROWD to NEGATIVE)
        )
        assertEquals(listOf(WIFI, CROWD), shownAspects(x))
        assertEquals(listOf(CROWD), cardAspects(x))
        assertEquals(listOf(Aspect.POWER_OUTLET, PRICE, Aspect.PARKING), missingAspects(x))
    }

    @Test
    fun carriesCorrectionsOfUnchangedSentences() {
        val old = listOf(
            s("Sepi.", corrected = mapOf(CROWD to POSITIVE)),
            s("Wifi lambat.", corrected = mapOf(WIFI to NEGATIVE))
        )
        val new = listOf(s(" Sepi. "), s("Wifi lambat banget."))
        val out = carryCorrections(old, new)
        assertEquals(mapOf(CROWD to POSITIVE), out[0].corrected)
        assertEquals(emptyMap<Aspect, SentimentLabel>(), out[1].corrected)
        assertEquals(" Sepi. ", out[0].text)
    }

    @Test
    fun carriesDuplicatesInOrder() {
        val old = listOf(s("Enak."), s("Enak.", corrected = mapOf(PRICE to POSITIVE)))
        val out = carryCorrections(old, listOf(s("Enak."), s("Enak.")))
        assertEquals(emptyMap<Aspect, SentimentLabel>(), out[0].corrected)
        assertEquals(mapOf(PRICE to POSITIVE), out[1].corrected)
    }

    @Test
    fun correctionNotes() {
        val x =
            s("Rame.", predicted = mapOf(CROWD to NEGATIVE), corrected = mapOf(CROWD to POSITIVE))
        assertEquals("Kamu koreksi · tebakan AI: rame", correctionNote(CROWD, x, savedLabel = null))
        assertEquals(
            "Koreksimu tersimpan · tebakan AI: rame",
            correctionNote(CROWD, x, savedLabel = POSITIVE)
        )
        assertNull(correctionNote(CROWD, s("Rame.", predicted = mapOf(CROWD to NEGATIVE)), null))
        assertEquals(
            "Kamu koreksi · tebakan AI: tidak dibahas",
            correctionNote(WIFI, s("x.", corrected = mapOf(WIFI to POSITIVE)), null)
        )
    }

    @Test
    fun chipDescriptions() {
        assertEquals(
            "Wifi, negatif",
            chipDescription(WIFI, s("x.", predicted = mapOf(WIFI to NEGATIVE)))
        )
        assertEquals(
            "Wifi, negatif, dikoreksi, tebakan AI positif",
            chipDescription(
                WIFI,
                s("x.", predicted = mapOf(WIFI to POSITIVE), corrected = mapOf(WIFI to NEGATIVE))
            )
        )
    }

    @Test
    fun savedDateAndCounter() {
        assertEquals(
            "2 Des 2026",
            savedOnLabel(Instant.parse("2026-12-01T18:00:00Z"), ZoneId.of("Asia/Jakarta"))
        )
        assertEquals("0/1000", counterLabel(0))
        assertEquals("1001/1000", counterLabel(1001))
    }

    @Test
    fun findsPickedSentenceByTextAfterShift() {
        val now = listOf(s("Baru."), s("Sepi."), s("Wifi lambat."))
        assertEquals(2, sentenceIndexOf(now, "Wifi lambat."))
        assertEquals(1, sentenceIndexOf(now, " Sepi. "))
    }

    @Test
    fun noPickedSentenceWhenItsTextIsGone() {
        assertNull(sentenceIndexOf(listOf(s("Sepi.")), "Wifi lambat."))
        assertNull(sentenceIndexOf(emptyList(), "Sepi."))
    }

    @Test
    fun labelKeyFollowsItsSentence() {
        val before = listOf(s("Sepi."), s("Wifi lambat."))
        val after = listOf(s("Baru."), s("Sepi. "), s("Wifi lambat."))
        val key = labelKey(before, 1, WIFI)
        assertEquals(key, labelKey(after, 2, WIFI))
        assertNotEquals(key, labelKey(after, 1, WIFI))
        assertNotEquals(key, labelKey(before, 1, CROWD))
    }

    @Test
    fun labelKeyTellsEqualSentencesApart() {
        val twice = listOf(s("Sepi."), s("Sepi."))
        assertNotEquals(labelKey(twice, 0, CROWD), labelKey(twice, 1, CROWD))
    }
}
