package io.github.ambatucodedev.betah.ui.review

import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.ReviewDraft
import io.github.ambatucodedev.betah.core.model.ReviewSentence
import io.github.ambatucodedev.betah.core.model.SentimentLabel
import io.github.ambatucodedev.betah.ui.format.aspectName
import io.github.ambatucodedev.betah.ui.format.monthShort
import java.time.Instant
import java.time.ZoneId

/** "positif" / "negatif", "sepi" / "rame" for Suasana, and "tidak dibahas" (design v2, Copy). */
fun reviewLabelText(aspect: Aspect, label: SentimentLabel): String = when (label) {
    SentimentLabel.POSITIVE -> if (aspect == Aspect.CROWD) "sepi" else "positif"
    SentimentLabel.NEGATIVE -> if (aspect == Aspect.CROWD) "rame" else "negatif"
    SentimentLabel.NONE -> "tidak dibahas"
}

/**
 * The chips on Tulis Ulasan: every aspect with a label, plus aspects the user corrected to
 * "tidak dibahas", so that correction can be undone.
 */
fun shownAspects(sentence: ReviewSentence): List<Aspect> = Aspect.entries.filter {
    sentence.label(it) != SentimentLabel.NONE || it in sentence.corrected
}

/** The chips on the Ulasanmu card: only aspects with a label. */
fun cardAspects(sentence: ReviewSentence): List<Aspect> =
    Aspect.entries.filter { sentence.label(it) != SentimentLabel.NONE }

/** The aspects "Tambah aspek yang terlewat" offers for [sentence]. */
fun missingAspects(sentence: ReviewSentence): List<Aspect> =
    Aspect.entries - shownAspects(sentence).toSet()

/**
 * Moves the user's corrections onto a fresh analysis: a new sentence takes the corrections of the
 * first unused old sentence with the same trimmed text, so editing one sentence keeps the
 * corrections of the others.
 */
fun carryCorrections(
    previous: List<ReviewSentence>,
    next: List<ReviewSentence>
): List<ReviewSentence> {
    val unused = previous.toMutableList()
    return next.map { sentence ->
        val match = unused.firstOrNull { it.text.trim() == sentence.text.trim() }
        if (match == null) {
            sentence
        } else {
            unused.remove(match)
            sentence.copy(corrected = match.corrected)
        }
    }
}

/**
 * "Kamu koreksi · tebakan AI: rame", or "Koreksimu tersimpan · …" when [savedLabel] (the label of
 * the same sentence in the stored review) is the label shown now; `null` without a correction.
 */
fun correctionNote(aspect: Aspect, sentence: ReviewSentence, savedLabel: SentimentLabel?): String? {
    if (!sentence.isCorrected(aspect)) return null
    val guess = reviewLabelText(aspect, aiLabel(aspect, sentence))
    val lead = if (savedLabel == sentence.label(aspect)) "Koreksimu tersimpan" else "Kamu koreksi"
    return "$lead · tebakan AI: $guess"
}

/** What TalkBack reads for one chip: "Wifi, negatif, dikoreksi, tebakan AI positif". */
fun chipDescription(aspect: Aspect, sentence: ReviewSentence): String {
    val base = "${aspectName(aspect)}, ${reviewLabelText(aspect, sentence.label(aspect))}"
    if (!sentence.isCorrected(aspect)) return base
    return "$base, dikoreksi, tebakan AI ${reviewLabelText(aspect, aiLabel(aspect, sentence))}"
}

/** "2 Des 2026", the day the review was saved, in [zone]. */
fun savedOnLabel(savedAt: Instant, zone: ZoneId): String {
    val date = savedAt.atZone(zone).toLocalDate()
    return "${date.dayOfMonth} ${monthShort(date.month)} ${date.year}"
}

/** "123/1000" under the review field. */
fun counterLabel(length: Int): String = "$length/${ReviewDraft.MAX_TEXT_LENGTH}"

private fun aiLabel(aspect: Aspect, sentence: ReviewSentence): SentimentLabel =
    sentence.predicted[aspect]?.label ?: SentimentLabel.NONE

/**
 * Names one label of one sentence by the sentence's text, not its position, so the open label
 * choices stay with their sentence after the AI reads the text again. Equal sentences are told
 * apart by their order.
 */
fun labelKey(sentences: List<ReviewSentence>, index: Int, aspect: Aspect): String {
    val text = sentences[index].text.trim()
    val earlier = sentences.take(index).count { it.text.trim() == text }
    return "${aspect.name}:$earlier:$text"
}

/** Index of the first sentence whose trimmed text is [text], or `null` once it is gone. */
fun sentenceIndexOf(sentences: List<ReviewSentence>, text: String): Int? =
    sentences.indexOfFirst { it.text.trim() == text.trim() }.takeIf { it >= 0 }
