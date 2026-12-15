package com.example.util

import com.example.model.UserProfile
import com.example.model.UserRole
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin OpenXML (.xlsx) workbook writer using standard JDK ZipOutputStream.
 * Produces valid OOXML spreadsheets compatible with Microsoft Excel, Google Sheets,
 * and mobile spreadsheet viewers without heavy desktop POI dependencies.
 */
object XlsxWorkbookWriter {

    fun writeMembersWorkbook(
        output: OutputStream,
        users: List<UserProfile>,
        filterLabel: String,
        generatedAtLabel: String
    ) {
        // Always exclude SUPER_ADMIN from exported member directory files
        val exportUsers = users.filter { it.parsedRole != UserRole.SUPER_ADMIN }
        val activeCount = exportUsers.count { it.active }
        val inactiveCount = exportUsers.size - activeCount

        val zip = ZipOutputStream(output)
        writeZipEntry(zip, "[Content_Types].xml", contentTypesXml())
        writeZipEntry(zip, "_rels/.rels", rootRelsXml())
        writeZipEntry(zip, "xl/workbook.xml", workbookXml("Daftar Anggota"))
        writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
        writeZipEntry(zip, "xl/styles.xml", stylesXml())
        writeZipEntry(
            zip,
            "xl/worksheets/sheet1.xml",
            membersSheetXml(
                users = exportUsers,
                filterLabel = filterLabel,
                generatedAtLabel = generatedAtLabel,
                activeCount = activeCount,
                inactiveCount = inactiveCount
            )
        )
        zip.finish()
        zip.flush()
    }

    private fun writeZipEntry(zip: ZipOutputStream, entryName: String, content: String) {
        zip.putNextEntry(ZipEntry(entryName))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private fun rootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun workbookXml(sheetName: String): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="${escapeXml(sanitizeSheetName(sheetName))}" sheetId="1" r:id="rId1"/>
          </sheets>
        </workbook>
    """.trimIndent()

    private fun workbookRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

    private fun stylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <fonts count="4">
            <font><sz val="11"/><color rgb="FF1E2430"/><name val="Calibri"/></font>
            <font><b/><sz val="14"/><color rgb="FF232736"/><name val="Calibri"/></font>
            <font><sz val="10"/><color rgb="FF5A6270"/><name val="Calibri"/></font>
            <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
          </fonts>
          <fills count="4">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF232736"/></patternFill></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFF4F6F9"/></patternFill></fill>
          </fills>
          <borders count="2">
            <border><left/><right/><top/><bottom/><diagonal/></border>
            <border>
              <left style="thin"><color rgb="FFD5DCE4"/></left>
              <right style="thin"><color rgb="FFD5DCE4"/></right>
              <top style="thin"><color rgb="FFD5DCE4"/></top>
              <bottom style="thin"><color rgb="FFD5DCE4"/></bottom>
              <diagonal/>
            </border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="8">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
            <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
            <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>
            <xf numFmtId="0" fontId="3" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
            <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
            <xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
            <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
            <xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
          </cellXfs>
          <cellStyles count="1">
            <cellStyle name="Normal" xfId="0" builtinId="0"/>
          </cellStyles>
        </styleSheet>
    """.trimIndent()

    private fun membersSheetXml(
        users: List<UserProfile>,
        filterLabel: String,
        generatedAtLabel: String,
        activeCount: Int,
        inactiveCount: Int
    ): String {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.appendLine("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.appendLine("""  <sheetViews><sheetView workbookViewId="0"><pane ySplit="5" topLeftCell="A6" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        sb.appendLine("""  <cols>""")
        sb.appendLine("""    <col min="1" max="1" width="7" customWidth="1"/>""")
        sb.appendLine("""    <col min="2" max="2" width="32" customWidth="1"/>""")
        sb.appendLine("""    <col min="3" max="3" width="22" customWidth="1"/>""")
        sb.appendLine("""    <col min="4" max="4" width="20" customWidth="1"/>""")
        sb.appendLine("""    <col min="5" max="5" width="16" customWidth="1"/>""")
        sb.appendLine("""    <col min="6" max="6" width="14" customWidth="1"/>""")
        sb.appendLine("""    <col min="7" max="7" width="21" customWidth="1"/>""")
        sb.appendLine("""  </cols>""")
        sb.appendLine("""  <sheetData>""")

        // Title & metadata rows
        sb.appendLine("""    <row r="1" ht="24" customHeight="1">${inlineStrCell("A1", "Daftar Anggota BAMPER '08 - Brigade Anak Muda Peduli Masyarakat", style = 1)}</row>""")
        sb.appendLine("""    <row r="2">${inlineStrCell("A2", "Filter: $filterLabel", style = 2)}</row>""")
        sb.appendLine("""    <row r="3">${inlineStrCell("A3", "Dicetak: $generatedAtLabel | Total Akun: ${users.size} (Aktif: $activeCount, Nonaktif: $inactiveCount)", style = 2)}</row>""")
        sb.appendLine("""    <row r="4"/>""")

        // Header row
        val headers = listOf(
            "No",
            "Nama Lengkap",
            "Username",
            "Jabatan",
            "Kode Role",
            "Status Akun",
            "Wajib Ganti Sandi"
        )
        sb.append("""    <row r="5" ht="22" customHeight="1">""")
        headers.forEachIndexed { colIdx, title ->
            sb.append(inlineStrCell("${colLetter(colIdx)}5", title, style = 3))
        }
        sb.appendLine("""</row>""")

        // Data rows
        if (users.isEmpty()) {
            sb.appendLine("""    <row r="6">${inlineStrCell("A6", "Tidak ada data anggota pada filter ini.", style = 4)}</row>""")
        } else {
            users.forEachIndexed { idx, user ->
                val rowNum = idx + 6
                val isAlt = idx % 2 == 1
                val textStyle = if (isAlt) 5 else 4
                val numStyle = if (isAlt) 7 else 6
                sb.append("""    <row r="$rowNum" ht="20" customHeight="1">""")
                sb.append(numericCell("A$rowNum", idx + 1, style = numStyle))
                sb.append(inlineStrCell("B$rowNum", user.fullName, style = textStyle))
                sb.append(inlineStrCell("C$rowNum", "@${user.username}", style = textStyle))
                sb.append(inlineStrCell("D$rowNum", user.parsedRole.labelId, style = textStyle))
                sb.append(inlineStrCell("E$rowNum", user.parsedRole.name, style = textStyle))
                sb.append(inlineStrCell("F$rowNum", if (user.active) "Aktif" else "Nonaktif", style = textStyle))
                sb.append(inlineStrCell("G$rowNum", if (user.mustChangePassword) "Wajib Ganti" else "Sudah Ganti", style = textStyle))
                sb.appendLine("""</row>""")
            }
        }

        sb.appendLine("""  </sheetData>""")
        sb.appendLine("""</worksheet>""")
        return sb.toString()
    }

    private fun colLetter(zeroBasedIndex: Int): String = ('A' + zeroBasedIndex).toString()

    private fun numericCell(cellRef: String, value: Int, style: Int): String =
        """<c r="$cellRef" s="$style" t="n"><v>$value</v></c>"""

    private fun inlineStrCell(cellRef: String, value: String, style: Int): String =
        """<c r="$cellRef" s="$style" t="inlineStr"><is><t>${escapeXml(stripInvalidXmlChars(value))}</t></is></c>"""

    private fun sanitizeSheetName(raw: String): String =
        raw.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim().take(31).ifBlank { "Sheet1" }

    private fun stripInvalidXmlChars(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val code = ch.code
            if (code == 0x9 || code == 0xA || code == 0xD || code >= 0x20) {
                sb.append(ch)
            } else {
                sb.append(' ')
            }
        }
        return sb.toString()
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }
}
