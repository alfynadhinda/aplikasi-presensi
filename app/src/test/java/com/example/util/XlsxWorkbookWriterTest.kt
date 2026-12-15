package com.example.util

import com.example.model.UserProfile
import com.example.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class XlsxWorkbookWriterTest {

    @Test
    fun writeMembersWorkbook_producesValidOpenXmlPackage_andExcludesSuperAdmin() {
        val users = listOf(
            UserProfile(
                id = "u_super",
                username = "superadmin",
                fullName = "Super Admin Rahasia",
                role = UserRole.SUPER_ADMIN.name,
                mustChangePassword = false,
                active = true
            ),
            UserProfile(
                id = "u_ketua",
                username = "ketua08",
                fullName = "Budi & Santoso <Ketua>",
                role = UserRole.KETUA.name,
                mustChangePassword = false,
                active = true
            ),
            UserProfile(
                id = "u_wakil",
                username = "wakil08",
                fullName = "Siti Aminah",
                role = UserRole.WAKIL_KETUA.name,
                mustChangePassword = true,
                active = true
            ),
            UserProfile(
                id = "u_anggota",
                username = "anggota08",
                fullName = "Andi Wijaya",
                role = UserRole.ANGGOTA.name,
                mustChangePassword = false,
                active = false
            )
        )

        val out = ByteArrayOutputStream()
        XlsxWorkbookWriter.writeMembersWorkbook(
            output = out,
            users = users,
            filterLabel = "Semua Jabatan & \"Aktif\"",
            generatedAtLabel = "15 Des 2026 10:00"
        )
        val bytes = out.toByteArray()
        assertTrue(bytes.size > 200)
        // ZIP magic bytes: 'P', 'K'
        assertEquals('P'.code.toByte(), bytes[0])
        assertEquals('K'.code.toByte(), bytes[1])

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }

        val expectedParts = listOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml"
        )
        expectedParts.forEach { part ->
            assertTrue("Missing OOXML part $part", entries.containsKey(part))
            // Verify every XML part parses cleanly as well-formed XML
            val xmlBytes = entries.getValue(part).toByteArray(Charsets.UTF_8)
            DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
                .newDocumentBuilder()
                .parse(ByteArrayInputStream(xmlBytes))
        }

        val sheetXml = entries.getValue("xl/worksheets/sheet1.xml")
        // Super Admin must be excluded completely
        assertFalse(sheetXml.contains("Super Admin Rahasia"))
        assertFalse(sheetXml.contains("@superadmin"))
        assertFalse(sheetXml.contains("SUPER_ADMIN"))

        // Non-Super Admin members must be present and XML-escaped
        assertTrue(sheetXml.contains("Budi &amp; Santoso &lt;Ketua&gt;"))
        assertTrue(sheetXml.contains("@ketua08"))
        assertTrue(sheetXml.contains("Wakil Ketua"))
        assertTrue(sheetXml.contains("@wakil08"))
        assertTrue(sheetXml.contains("Nonaktif"))
        assertTrue(sheetXml.contains("Total Akun: 3"))
    }
}
