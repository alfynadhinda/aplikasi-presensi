package com.example.util

import com.example.model.UserRole
import java.util.Locale

data class CsvValidMemberRow(
    val rowNumber: Int,
    val username: String,
    val fullName: String,
    val role: UserRole,
    val passwordFromCsv: String?
)

data class CsvSkippedRow(
    val rowNumber: Int,
    val username: String,
    val reason: String
)

data class CsvImportParseResult(
    val validRows: List<CsvValidMemberRow>,
    val skippedRows: List<CsvSkippedRow>,
    val delimiterUsed: Char = ',',
    val headerError: String? = null
)

object MemberCsvParser {
    private val USERNAME_REGEX = Regex("^[a-z0-9._\\-]{3,32}$")

    fun parse(
        rawText: String,
        existingUsernames: Set<String>
    ): CsvImportParseResult {
        val cleanedText = rawText.removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace("\r", "\n")

        val rawLines = cleanedText.split('\n')
        val indexedNonBlank = rawLines.mapIndexedNotNull { idx, line ->
            if (line.isBlank()) null else (idx + 1) to line
        }

        if (indexedNonBlank.isEmpty()) {
            return CsvImportParseResult(
                validRows = emptyList(),
                skippedRows = emptyList(),
                headerError = "File CSV kosong atau tidak memiliki baris data."
            )
        }

        val headerLine = indexedNonBlank.first().second
        val delimiter = detectDelimiter(headerLine)
        val headers = parseCsvLine(headerLine, delimiter).map { normalizeHeader(it) }

        val usernameIdx = headers.indexOfFirst {
            it in setOf("username", "user_name", "user", "akun")
        }
        val nameIdx = headers.indexOfFirst {
            it in setOf("nama_lengkap", "nama", "full_name", "fullname", "name")
        }
        val roleIdx = headers.indexOfFirst {
            it in setOf("role", "jabatan", "peran")
        }
        val passwordIdx = headers.indexOfFirst {
            it in setOf("password_sementara", "password", "sandi", "kata_sandi", "pass")
        }

        if (usernameIdx == -1 || nameIdx == -1) {
            return CsvImportParseResult(
                validRows = emptyList(),
                skippedRows = emptyList(),
                delimiterUsed = delimiter,
                headerError = "Header CSV wajib memiliki kolom 'username' dan 'nama_lengkap'."
            )
        }

        val existingLower = existingUsernames
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .toSet()
        val seenUsernames = existingLower.toMutableSet()

        val validRows = mutableListOf<CsvValidMemberRow>()
        val skippedRows = mutableListOf<CsvSkippedRow>()

        indexedNonBlank.drop(1).forEach { (rowNumber, line) ->
            val cells = parseCsvLine(line, delimiter)
            val rawUsername = cells.getOrNull(usernameIdx).orEmpty()
            val username = rawUsername.trim().removePrefix("@").lowercase(Locale.ROOT)
            val fullName = cells.getOrNull(nameIdx).orEmpty().trim()
            val rawRole = if (roleIdx >= 0) cells.getOrNull(roleIdx).orEmpty().trim() else ""
            val rawPassword = if (passwordIdx >= 0) cells.getOrNull(passwordIdx).orEmpty().trim() else ""

            when {
                username.isEmpty() -> {
                    skippedRows.add(CsvSkippedRow(rowNumber, "-", "Username kosong."))
                }
                !USERNAME_REGEX.matches(username) -> {
                    skippedRows.add(
                        CsvSkippedRow(
                            rowNumber,
                            username,
                            "Format username tidak valid (3-32 karakter: huruf kecil, angka, titik, garis bawah, atau strip)."
                        )
                    )
                }
                fullName.length !in 2..80 -> {
                    skippedRows.add(
                        CsvSkippedRow(
                            rowNumber,
                            username,
                            "Nama lengkap harus 2 sampai 80 karakter."
                        )
                    )
                }
                else -> {
                    val (parsedRole, roleError) = parseImportRole(rawRole)
                    if (roleError != null || parsedRole == null) {
                        skippedRows.add(CsvSkippedRow(rowNumber, username, roleError ?: "Role tidak valid."))
                    } else if (rawPassword.isNotEmpty() && rawPassword.length < 6) {
                        skippedRows.add(
                            CsvSkippedRow(
                                rowNumber,
                                username,
                                "Password sementara minimal 6 karakter (atau kosongkan agar memakai password default)."
                            )
                        )
                    } else if (!seenUsernames.add(username)) {
                        val dupReason = if (username in existingLower) {
                            "Username @$username sudah terdaftar di aplikasi."
                        } else {
                            "Username @$username duplikat di dalam file CSV."
                        }
                        skippedRows.add(CsvSkippedRow(rowNumber, username, dupReason))
                    } else {
                        validRows.add(
                            CsvValidMemberRow(
                                rowNumber = rowNumber,
                                username = username,
                                fullName = fullName,
                                role = parsedRole,
                                passwordFromCsv = rawPassword.ifBlank { null }
                            )
                        )
                    }
                }
            }
        }

        return CsvImportParseResult(
            validRows = validRows,
            skippedRows = skippedRows,
            delimiterUsed = delimiter,
            headerError = null
        )
    }

    private fun parseImportRole(rawRole: String): Pair<UserRole?, String?> {
        if (rawRole.isBlank()) return UserRole.ANGGOTA to null
        val normalized = rawRole.trim()
            .uppercase(Locale.ROOT)
            .replace(Regex("[\\s\\-]+"), "_")
        return when (normalized) {
            "SUPER_ADMIN", "SUPERADMIN" ->
                null to "Role SUPER_ADMIN tidak diperbolehkan pada impor massal CSV."
            "KETUA" -> UserRole.KETUA to null
            "WAKIL_KETUA", "WAKILKETUA", "WAKET" -> UserRole.WAKIL_KETUA to null
            "SEKRETARIS" -> UserRole.SEKRETARIS to null
            "BENDAHARA", "BENDAHARA_UTAMA" -> UserRole.BENDAHARA to null
            "BENDAHARA_RT", "BENDAHARART" -> UserRole.BENDAHARA_RT to null
            "ANGGOTA" -> UserRole.ANGGOTA to null
            else ->
                null to "Role '$rawRole' tidak dikenal (gunakan ANGGOTA, BENDAHARA_RT, BENDAHARA, SEKRETARIS, WAKIL_KETUA, atau KETUA)."
        }
    }

    private fun normalizeHeader(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("[\\s\\-]+"), "_")

    private fun detectDelimiter(headerLine: String): Char {
        var inQuotes = false
        var commaCount = 0
        var semiCount = 0
        headerLine.forEach { ch ->
            when {
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && ch == ',' -> commaCount++
                !inQuotes && ch == ';' -> semiCount++
            }
        }
        return if (semiCount > commaCount) ';' else ','
    }

    fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (ch == delimiter && !inQuotes) {
                cells.add(current.toString())
                current.clear()
            } else {
                current.append(ch)
            }
            i++
        }
        cells.add(current.toString())
        return cells
    }
}
