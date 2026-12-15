package com.example.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ThemeMode(val labelId: String) {
    SYSTEM("Otomatis Sistem"),
    DARK("Mode Gelap"),
    LIGHT("Mode Terang");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class MainTab(val labelId: String, val testTag: String) {
    HOME("Beranda", "dock_tab_home"),
    FINANCE("Kas", "dock_tab_finance"),
    SCAN("Scan", "dock_scan_qr_button"),
    POLLS("Polling", "dock_tab_polls"),
    AGENDA("Agenda", "dock_tab_agenda")
}

enum class ExportFormat(val extension: String, val mimeType: String, val labelId: String) {
    PDF("pdf", "application/pdf", "Dokumen PDF"),
    CSV("csv", "text/csv", "Spreadsheet CSV"),
    XLSX(
        "xlsx",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "Excel (.xlsx)"
    )
}

enum class ExportTarget {
    FINANCE,
    ATTENDANCE,
    AUDIT_LOGS,
    MEMBERS,
    MEMBER_CSV_TEMPLATE
}

data class NotificationDeepLink(
    val category: NotificationCategory,
    val referenceId: String = "",
    val fallbackTitle: String = "",
    val fallbackBody: String = "",
    val timestampMillis: Long = 0L
)


