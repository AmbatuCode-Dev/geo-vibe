package io.github.ambatucodedev.betah.ui.about

/** Lines indented at least this far are a centered title, so their breaks are kept. */
private const val CENTERED_INDENT = 16

/** An all-caps first line up to this long is a heading, like "DISCLAIMER". */
private const val HEADING_MAX_LENGTH = 40

/**
 * Undoes the fixed-width wrapping of a plain-text license, so the text reflows to the screen
 * and the font size instead of breaking mid-sentence.
 *
 * Paragraphs (separated by blank lines) stay apart. Inside one, wrapped lines are joined with a
 * space and their indent is dropped. An all-caps heading that opens a paragraph and paragraphs
 * whose lines are all centered keep their breaks. Separator lines of dashes are dropped: wider
 * than a phone screen, they would wrap into a second line of dashes.
 */
fun reflowLicense(text: String): String =
    paragraphs(text.lines()).joinToString("\n\n", transform = ::reflowParagraph)

private fun paragraphs(lines: List<String>): List<List<String>> {
    val result = mutableListOf<List<String>>()
    var current = mutableListOf<String>()
    for (line in lines) {
        if (line.isBlank() || line.trim().isSeparator()) {
            if (current.isNotEmpty()) result += current
            current = mutableListOf()
        } else {
            current += line
        }
    }
    if (current.isNotEmpty()) result += current
    return result
}

private fun reflowParagraph(lines: List<String>): String {
    if (lines.all { it.indent() >= CENTERED_INDENT }) return lines.joinToString("\n") { it.trim() }
    val out = mutableListOf<String>()
    val joined = StringBuilder()
    fun flush() {
        if (joined.isNotEmpty()) out += joined.toString()
        joined.clear()
    }
    lines.forEachIndexed { index, raw ->
        val line = raw.trim()
        val standalone = index == 0 && lines.size > 1 && line.isHeading()
        if (standalone) {
            flush()
            out += line
        } else {
            if (joined.isNotEmpty()) joined.append(' ')
            joined.append(line)
        }
    }
    flush()
    return out.joinToString("\n")
}

private fun String.indent(): Int = indexOfFirst { !it.isWhitespace() }

private fun String.isSeparator(): Boolean = all { it == '-' || it == '=' }

private fun String.isHeading(): Boolean =
    length <= HEADING_MAX_LENGTH && any { it.isLetter() } && none { it.isLowerCase() }
