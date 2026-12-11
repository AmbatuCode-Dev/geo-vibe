package io.github.ambatucodedev.betah.ui.about

import org.junit.Assert.assertEquals
import org.junit.Test

class LicenseReflowTest {

    @Test
    fun joinsWrappedLinesIntoOneParagraph() {
        assertEquals(
            "The goals of the Open Font License are to stimulate worldwide development.",
            reflowLicense(
                "The goals of the Open Font License are to stimulate worldwide\n" +
                    "development."
            )
        )
    }

    @Test
    fun keepsBlankLineBetweenParagraphs() {
        assertEquals("Satu dua.\n\nTiga empat.", reflowLicense("Satu\ndua.\n\n\nTiga\nempat.\n"))
    }

    @Test
    fun dropsIndentOfHangingParagraphs() {
        assertEquals(
            "(a) You must give any other recipients a copy of this License; and",
            reflowLicense(
                "      (a) You must give any other recipients\n" +
                    "          a copy of this License; and"
            )
        )
    }

    @Test
    fun keepsHeadingOnItsOwnLine() {
        assertEquals(
            "DISCLAIMER\nTHE FONT SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND.",
            reflowLicense(
                "DISCLAIMER\nTHE FONT SOFTWARE IS PROVIDED \"AS IS\",\nWITHOUT WARRANTY OF ANY KIND."
            )
        )
    }

    @Test
    fun dropsSeparatorLines() {
        assertEquals(
            "Intro.\n\nSIL OPEN FONT LICENSE Version 1.1\n\nPREAMBLE",
            reflowLicense("Intro.\n\n-----\nSIL OPEN FONT LICENSE Version 1.1\n-----\n\nPREAMBLE")
        )
    }

    @Test
    fun keepsCenteredTitleLines() {
        assertEquals(
            "Apache License\nVersion 2.0, January 2004",
            reflowLicense(
                "                                 Apache License\n" +
                    "                           Version 2.0, January 2004"
            )
        )
    }
}
