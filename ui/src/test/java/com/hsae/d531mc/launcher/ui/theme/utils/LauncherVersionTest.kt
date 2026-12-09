package com.hsae.d531mc.launcher.ui.theme.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherVersionTest {
    @Test fun readsInstalledVersionAndReleaseTag() {
        val expected = LauncherVersion(1, 2, 1)
        for (value in listOf("Launcher_Touka_Edition_v1.2.1", "v1.2.1", "1.2.1", " v1.2.1 ")) {
            assertEquals(value, expected, LauncherVersion.parse(value))
        }
        assertEquals("v1.2.1", expected.toString())
    }

    @Test fun rejectsMissingMalformedAndPrereleaseVersions() {
        for (value in listOf(null, "", "latest", "v1.2", "v1.2.3.4", "v1x2x3",
            "v-1.2.3", "v1.2.3-beta", "unrelated-v1.2.3", "v999999999999.0.0")) {
            assertNull(value, LauncherVersion.parse(value))
        }
    }

    @Test fun comparesAllThreeSegmentsNumerically() {
        assertTrue(LauncherVersion(1, 10, 0) > LauncherVersion(1, 2, 99))
        assertTrue(LauncherVersion(2, 0, 0) > LauncherVersion(1, 99, 99))
        assertTrue(LauncherVersion(1, 2, 10) > LauncherVersion(1, 2, 9))
        assertTrue(LauncherVersion(1, 1, 99) < LauncherVersion(1, 2, 0))
        assertEquals(0, LauncherVersion(1, 2, 1).compareTo(LauncherVersion(1, 2, 1)))
    }
}
