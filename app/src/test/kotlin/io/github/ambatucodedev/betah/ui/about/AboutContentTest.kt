package io.github.ambatucodedev.betah.ui.about

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutContentTest {

    @Test
    fun fromIdMatchesName() {
        assertEquals(AppLicense.MATERIAL_SYMBOLS, AppLicense.fromId("MATERIAL_SYMBOLS"))
    }

    @Test
    fun unknownIdIsNull() {
        assertNull(AppLicense.fromId("HILANG"))
    }

    @Test
    fun versionLabelShowsName() {
        assertEquals("Versi 0.1.0", versionLabel("0.1.0"))
    }

    @Test
    fun versionLabelHiddenWhenMissing() {
        assertNull(versionLabel(null))
        assertNull(versionLabel(" "))
    }

    @Test
    fun everyLicenseAssetHasItsFullText() {
        AppLicense.entries.forEach {
            val file = File("src/main/assets/${it.assetPath}")
            assertTrue(it.assetPath, file.isFile)
            // The shortest of the bundled texts, the OFL, is about 4 KB.
            assertTrue("${it.assetPath} is too short", file.readText().trim().length > 3_000)
        }
    }
}
