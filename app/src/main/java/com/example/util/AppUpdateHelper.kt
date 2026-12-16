package com.example.util

import com.example.model.AppUpdateConfig

object AppUpdateHelper {
    private val URL_REGEX = Regex("^https?://[^\\s/$.?#].[^\\s]*$", RegexOption.IGNORE_CASE)

    fun isValidUpdateUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        return clean.length in 10..500 && URL_REGEX.matches(clean)
    }

    fun isUpdateAvailable(
        currentVersionCode: Int,
        currentVersionName: String,
        remote: AppUpdateConfig?
    ): Boolean {
        if (remote == null) return false
        if (remote.latestVersionCode <= 0L) return false
        if (remote.latestVersionName.isBlank()) return false
        if (!isValidUpdateUrl(remote.driveUrl)) return false

        return when {
            remote.latestVersionCode > currentVersionCode.toLong() -> true
            remote.latestVersionCode == currentVersionCode.toLong() ->
                compareVersionNames(remote.latestVersionName, currentVersionName) > 0
            else -> false
        }
    }

    fun versionKey(config: AppUpdateConfig?): String? {
        if (config == null || config.latestVersionCode <= 0L) return null
        val cleanName = config.latestVersionName.trim()
        if (cleanName.isBlank()) return null
        return "${config.latestVersionCode}:$cleanName"
    }

    fun isNewerThanVersionKey(remote: AppUpdateConfig?, dismissedVersionKey: String?): Boolean {
        if (remote == null) return false
        val cleanDismissed = dismissedVersionKey?.trim().orEmpty()
        if (cleanDismissed.isBlank()) return true
        val parts = cleanDismissed.split(':', limit = 2)
        if (parts.size != 2) return true
        val dismissedCode = parts[0].toLongOrNull() ?: return true
        val dismissedName = parts[1]
        return when {
            remote.latestVersionCode > dismissedCode -> true
            remote.latestVersionCode == dismissedCode ->
                compareVersionNames(remote.latestVersionName, dismissedName) > 0
            else -> false
        }
    }

    fun isUpdateBannerVisible(
        currentVersionCode: Int,
        currentVersionName: String,
        remote: AppUpdateConfig?,
        dismissedVersionKey: String?
    ): Boolean {
        if (!isUpdateAvailable(currentVersionCode, currentVersionName, remote)) return false
        return isNewerThanVersionKey(remote, dismissedVersionKey)
    }

    fun compareVersionNames(remoteName: String, currentName: String): Int {
        val left = parseNumericParts(remoteName)
        val right = parseNumericParts(currentName)
        val maxLen = maxOf(left.size, right.size)
        for (i in 0 until maxLen) {
            val l = left.getOrElse(i) { 0 }
            val r = right.getOrElse(i) { 0 }
            if (l != r) return l.compareTo(r)
        }
        return 0
    }

    private fun parseNumericParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return cleaned.split('.', '-', '_')
            .mapNotNull { segment ->
                val digits = segment.takeWhile { it.isDigit() }
                digits.toIntOrNull()
            }
            .ifEmpty { listOf(0) }
    }
}
