package com.example.util

import com.example.model.AppUpdateConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateHelperTest {

    @Test
    fun isValidUpdateUrl_acceptsDriveAndHttpsUrls_rejectsInvalid() {
        assertTrue(AppUpdateHelper.isValidUpdateUrl("https://drive.google.com/file/d/123456/view?usp=sharing"))
        assertTrue(AppUpdateHelper.isValidUpdateUrl("http://drive.google.com/uc?id=12345"))
        assertFalse(AppUpdateHelper.isValidUpdateUrl(""))
        assertFalse(AppUpdateHelper.isValidUpdateUrl("drive.google.com/file/d/123"))
        assertFalse(AppUpdateHelper.isValidUpdateUrl("https://"))
        assertFalse(AppUpdateHelper.isValidUpdateUrl("ftp://drive.google.com/apk"))
    }

    @Test
    fun compareVersionNames_handlesMultiSegmentVersions() {
        assertTrue(AppUpdateHelper.compareVersionNames("1.1.0", "1.0") > 0)
        assertTrue(AppUpdateHelper.compareVersionNames("v2.0", "1.9.9") > 0)
        assertEquals(0, AppUpdateHelper.compareVersionNames("1.0.0", "1.0"))
        assertTrue(AppUpdateHelper.compareVersionNames("1.0", "1.2") < 0)
    }

    @Test
    fun isUpdateAvailable_checksVersionCodeNameAndUrl() {
        val driveUrl = "https://drive.google.com/file/d/abc123/view"
        val higherCode = AppUpdateConfig(
            latestVersionCode = 2L,
            latestVersionName = "1.1",
            driveUrl = driveUrl
        )
        assertTrue(AppUpdateHelper.isUpdateAvailable(1, "1.0", higherCode))

        val sameCodeHigherName = AppUpdateConfig(
            latestVersionCode = 1L,
            latestVersionName = "1.0.1",
            driveUrl = driveUrl
        )
        assertTrue(AppUpdateHelper.isUpdateAvailable(1, "1.0", sameCodeHigherName))

        val sameVersion = AppUpdateConfig(
            latestVersionCode = 1L,
            latestVersionName = "1.0",
            driveUrl = driveUrl
        )
        assertFalse(AppUpdateHelper.isUpdateAvailable(1, "1.0", sameVersion))

        val olderVersion = AppUpdateConfig(
            latestVersionCode = 1L,
            latestVersionName = "1.0",
            driveUrl = driveUrl
        )
        assertFalse(AppUpdateHelper.isUpdateAvailable(2, "2.0", olderVersion))

        val invalidUrl = higherCode.copy(driveUrl = "not-a-url")
        assertFalse(AppUpdateHelper.isUpdateAvailable(1, "1.0", invalidUrl))
        assertFalse(AppUpdateHelper.isUpdateAvailable(1, "1.0", null))
    }
}
