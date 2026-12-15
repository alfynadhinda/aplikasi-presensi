package com.example.util

import com.example.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemberCsvParserTest {

    @Test
    fun parse_validCommaCsv_withBlankRoleAndBlankPassword() {
        val csv = """
            username,nama_lengkap,role,password_sementara
            budi.santoso,"Santoso, Budi",ANGGOTA,rahasia123
            siti.aminah,Siti Aminah,BENDAHARA_RT,
            ahmad.fauzi,Ahmad Fauzi,,
        """.trimIndent()

        val result = MemberCsvParser.parse(csv, existingUsernames = emptySet())

        assertNull(result.headerError)
        assertEquals(',', result.delimiterUsed)
        assertEquals(3, result.validRows.size)
        assertTrue(result.skippedRows.isEmpty())

        assertEquals("budi.santoso", result.validRows[0].username)
        assertEquals("Santoso, Budi", result.validRows[0].fullName)
        assertEquals(UserRole.ANGGOTA, result.validRows[0].role)
        assertEquals("rahasia123", result.validRows[0].passwordFromCsv)

        assertEquals("siti.aminah", result.validRows[1].username)
        assertEquals(UserRole.BENDAHARA_RT, result.validRows[1].role)
        assertNull(result.validRows[1].passwordFromCsv)

        assertEquals("ahmad.fauzi", result.validRows[2].username)
        assertEquals(UserRole.ANGGOTA, result.validRows[2].role)
        assertNull(result.validRows[2].passwordFromCsv)
    }

    @Test
    fun parse_semicolonCsvWithBom_andFriendlyRoleNames() {
        val csv = "\uFEFFusername;nama_lengkap;role;password_sementara\n" +
            "@Rina.Putri;Rina Putri;Bendahara RT;pass1234\n" +
            "dani.k;Dani Kusuma;Sekretaris;pass5678\n" +
            "bagus.p;Bagus Pratama;Wakil Ketua;pass9012\n" +
            "eka.w;Eka Wijaya;waket;pass3456"

        val result = MemberCsvParser.parse(csv, existingUsernames = emptySet())

        assertNull(result.headerError)
        assertEquals(';', result.delimiterUsed)
        assertEquals(4, result.validRows.size)
        assertEquals("rina.putri", result.validRows[0].username)
        assertEquals(UserRole.BENDAHARA_RT, result.validRows[0].role)
        assertEquals(UserRole.SEKRETARIS, result.validRows[1].role)
        assertEquals(UserRole.WAKIL_KETUA, result.validRows[2].role)
        assertEquals(UserRole.WAKIL_KETUA, result.validRows[3].role)
    }

    @Test
    fun parse_skipsDuplicatesInvalidRolesShortPasswordsAndSuperAdmin() {
        val csv = """
            username,nama_lengkap,role,password_sementara
            existing.user,Sudah Ada,ANGGOTA,bamper08
            valid.one,Anggota Valid,ANGGOTA,bamper08
            valid.one,Duplikat Di CSV,ANGGOTA,bamper08
            bad.admin,Percobaan Admin,SUPER_ADMIN,bamper08
            short.pass,Password Pendek,ANGGOTA,123
            unknown.role,Role Salah,KOORDINATOR,bamper08
            a,Nama Valid,ANGGOTA,bamper08
            valid.two,Valid Kedua,KETUA,
        """.trimIndent()

        val result = MemberCsvParser.parse(csv, existingUsernames = setOf("existing.user"))

        assertNull(result.headerError)
        assertEquals(2, result.validRows.size)
        assertEquals(listOf("valid.one", "valid.two"), result.validRows.map { it.username })

        assertEquals(6, result.skippedRows.size)
        assertTrue(result.skippedRows[0].reason.contains("sudah terdaftar"))
        assertTrue(result.skippedRows[1].reason.contains("duplikat"))
        assertTrue(result.skippedRows[2].reason.contains("SUPER_ADMIN"))
        assertTrue(result.skippedRows[3].reason.contains("minimal 6 karakter"))
        assertTrue(result.skippedRows[4].reason.contains("tidak dikenal"))
        assertTrue(result.skippedRows[5].reason.contains("Format username"))
    }

    @Test
    fun parse_missingRequiredHeaders_returnsHeaderError() {
        val csv = "email,phone\na@b.com,08123"
        val result = MemberCsvParser.parse(csv, emptySet())
        assertTrue(!result.headerError.isNullOrBlank())
    }
}
