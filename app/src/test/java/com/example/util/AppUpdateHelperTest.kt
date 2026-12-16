package com.example.util

import com.example.model.AppUpdateConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateHelperTest {

    @Test
    fun versionKey_returnsFormattedCodeAndName_orNullWhenInvalid() {
        assertNull(AppUpdateHelper.versionKey(null))
        assertNull(AppUpdateHelper.versionKey(AppUpdateConfig(latestVersionCode = 0L, latestVersionName = "1.0")))
        assertNull(AppUpdateHelper.versionKey(AppUpdateConfig(latestVersionCode = 2L, latestVersionName = "  ")))
        assertEquals(
            "2:1.1.0",
            AppUpdateHelper.versionKey(
                AppUpdateConfig(latestVersionCode = 2L, latestVersionName = " 1.1.0 ")
            )
        )
    }

    @Test
    fun isUpdateBannerVisible_respectsDismissedVersionUntilNewerVersionArrives() {
        val v110 = AppUpdateConfig(
            latestVersionCode = 2L,
            latestVersionName = "1.1.0",
            driveUrl = "https://drive.google.com/file/d/abc/view"
        )
        val v111SameCode = AppUpdateConfig(
            latestVersionCode = 2L,
            latestVersionName = "1.1.1",
            driveUrl = "https://drive.google.com/file/d/def/view"
        )
        val v120HigherCode = AppUpdateConfig(
            latestVersionCode = 3L,
            latestVersionName = "1.2.0",
            driveUrl = "https://drive.google.com/file/d/ghi/view"
        )

        // Not dismissed yet -> visible
        assertTrue(AppUpdateHelper.isUpdateBannerVisible(1, "1.0.0", v110, null))

        // Dismissed for v1.1.0 (build 2) -> hidden for same version
        val dismissedKey = AppUpdateHelper.versionKey(v110)
        assertFalse(AppUpdateHelper.isUpdateBannerVisible(1, "1.0.0", v110, dismissedKey))

        // Older than dismissed -> still hidden
        val v105 = v110.copy(latestVersionCode = 1L, latestVersionName = "1.0.5")
        assertFalse(AppUpdateHelper.isUpdateBannerVisible(1, "1.0.0", v105, dismissedKey))

        // Newer versionName at same build code -> visible again
        assertTrue(AppUpdateHelper.isUpdateBannerVisible(1, "1.0.0", v111SameCode, dismissedKey))

        // Higher build code -> visible again
        assertTrue(AppUpdateHelper.isUpdateBannerVisible(1, "1.0.0", v120HigherCode, dismissedKey))

        // Already installed >= server version -> never visible
        assertFalse(AppUpdateHelper.isUpdateBannerVisible(3, "1.2.0", v120HigherCode, null))

        // Remote removed (null) -> hidden
        assertFalse(AppUpdateHelper.isUpdateBannerVisible(1, "1.0.0", null, null))
    }
}
