package com.example.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.Agenda
import com.example.model.AttendanceMethod
import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.FinanceSummary
import com.example.model.FinanceTransaction
import com.example.model.RosterAttendanceItem
import com.example.model.TransactionType
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.util.XlsxWorkbookWriter
import com.example.util.formatDateTime
import com.example.util.formatRupiah
import com.example.util.formatShortDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

class ReportExportService(private val context: Context) {

    suspend fun writeFinancePdfToUri(
        uri: Uri,
        summary: FinanceSummary,
        transactions: List<FinanceTransaction>,
        filterLabel: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka file tujuan.")
            out.use { writeFinancePdfStream(it, summary, transactions, filterLabel) }
        }
    }

    suspend fun createShareableFinancePdf(
        summary: FinanceSummary,
        transactions: List<FinanceTransaction>,
        filterLabel: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createExportFile("Laporan_Kas_BAMPER08_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { writeFinancePdfStream(it, summary, transactions, filterLabel) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun writeFinanceCsvToUri(
        uri: Uri,
        summary: FinanceSummary,
        transactions: List<FinanceTransaction>,
        filterLabel: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka file tujuan.")
            out.use { writeFinanceCsvStream(it, summary, transactions, filterLabel) }
        }
    }

    suspend fun createShareableFinanceCsv(
        summary: FinanceSummary,
        transactions: List<FinanceTransaction>,
        filterLabel: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createExportFile("Laporan_Kas_BAMPER08_${System.currentTimeMillis()}.csv")
            FileOutputStream(file).use { writeFinanceCsvStream(it, summary, transactions, filterLabel) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun writeAttendancePdfToUri(
        uri: Uri,
        agenda: Agenda,
        roster: List<RosterAttendanceItem>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka file tujuan.")
            out.use { writeAttendancePdfStream(it, agenda, roster) }
        }
    }

    suspend fun createShareableAttendancePdf(
        agenda: Agenda,
        roster: List<RosterAttendanceItem>
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createExportFile("Rekap_Presensi_BAMPER08_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { writeAttendancePdfStream(it, agenda, roster) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun writeAttendanceCsvToUri(
        uri: Uri,
        agenda: Agenda,
        roster: List<RosterAttendanceItem>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka file tujuan.")
            out.use { writeAttendanceCsvStream(it, agenda, roster) }
        }
    }

    suspend fun createShareableAttendanceCsv(
        agenda: Agenda,
        roster: List<RosterAttendanceItem>
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createExportFile("Rekap_Presensi_BAMPER08_${System.currentTimeMillis()}.csv")
            FileOutputStream(file).use { writeAttendanceCsvStream(it, agenda, roster) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun writeAuditLogsPdfToUri(
        uri: Uri,
        logs: List<AuditLog>,
        filterLabel: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka file tujuan.")
            out.use { writeAuditLogsPdfStream(it, logs, filterLabel) }
        }
    }

    suspend fun createShareableAuditLogsPdf(
        logs: List<AuditLog>,
        filterLabel: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createExportFile("Audit_Log_BAMPER08_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { writeAuditLogsPdfStream(it, logs, filterLabel) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun writeMembersPdfToUri(
        uri: Uri,
        users: List<UserProfile>,
        filterLabel: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka file tujuan.")
            out.use { writeMembersPdfStream(it, users, filterLabel) }
        }
    }

    suspend fun createShareableMembersPdf(
        users: List<UserProfile>,
        filterLabel: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createExportFile("Daftar_Anggota_BAMPER08_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { writeMembersPdfStream(it, users, filterLabel) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun writeMembersCsvToUri(
        uri: Uri,
        users: List<UserProfile>,
        filterLabel: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka file tujuan.")
            out.use { writeMembersCsvStream(it, users, filterLabel) }
        }
    }

    suspend fun createShareableMembersCsv(
        users: List<UserProfile>,
        filterLabel: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createExportFile("Daftar_Anggota_BAMPER08_${System.currentTimeMillis()}.csv")
            FileOutputStream(file).use { writeMembersCsvStream(it, users, filterLabel) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun writeMembersXlsxToUri(
        uri: Uri,
        users: List<UserProfile>,
        filterLabel: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka file tujuan.")
            out.use { writeMembersXlsxStream(it, users, filterLabel) }
        }
    }

    suspend fun createShareableMembersXlsx(
        users: List<UserProfile>,
        filterLabel: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createExportFile("Daftar_Anggota_BAMPER08_${System.currentTimeMillis()}.xlsx")
            FileOutputStream(file).use { writeMembersXlsxStream(it, users, filterLabel) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun writeMemberTemplateCsvToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka file tujuan.")
            out.use { writeMemberTemplateCsvStream(it) }
        }
    }

    suspend fun createShareableMemberTemplateCsv(): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = createExportFile("Template_Impor_Anggota_BAMPER08.csv")
            FileOutputStream(file).use { writeMemberTemplateCsvStream(it) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    private fun createExportFile(fileName: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Clean stale export files older than 2 hours
        dir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 7_200_000L) {
                old.delete()
            }
        }
        return File(dir, fileName)
    }

    private fun writeFinancePdfStream(
        output: OutputStream,
        summary: FinanceSummary,
        transactions: List<FinanceTransaction>,
        filterLabel: String
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_bamper08)
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialLetterhead(
            canvas = canvas,
            pageWidth = pageWidth,
            margin = margin,
            logo = logoBitmap,
            reportTitle = "LAPORAN TRANSPARANSI KEUANGAN KAS",
            subtitle = "Periode / Filter: $filterLabel • Dicetak: ${formatDateTime(System.currentTimeMillis())}"
        )

        // Summary box
        val summaryPaint = Paint().apply { color = Color.parseColor("#F1F4F6") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#C7A37B")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 60f, 8f, 8f, summaryPaint)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 60f, 8f, 8f, borderPaint)

        val labelPaint = Paint().apply {
            color = Color.parseColor("#465161")
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#232736")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val colW = (pageWidth - 2 * margin) / 3f
        canvas.drawText("TOTAL PEMASUKAN", margin + 12f, y + 20f, labelPaint)
        canvas.drawText(formatRupiah(summary.totalIncome), margin + 12f, y + 40f, valuePaint)
        canvas.drawText("TOTAL PENGELUARAN", margin + colW + 12f, y + 20f, labelPaint)
        canvas.drawText(formatRupiah(summary.totalExpense), margin + colW + 12f, y + 40f, valuePaint)
        canvas.drawText("SALDO AKHIR KAS", margin + colW * 2 + 12f, y + 20f, labelPaint)
        canvas.drawText(formatRupiah(summary.balance), margin + colW * 2 + 12f, y + 40f, valuePaint)

        y += 76f

        val headerBg = Paint().apply { color = Color.parseColor("#232736") }
        val headerText = Paint().apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowText = Paint().apply {
            color = Color.parseColor("#1E2430")
            textSize = 8.5f
        }
        val altBg = Paint().apply { color = Color.parseColor("#F7F9FA") }

        fun drawTableHeader(startY: Float): Float {
            canvas.drawRect(margin, startY, pageWidth - margin, startY + 22f, headerBg)
            canvas.drawText("Tanggal", margin + 6f, startY + 14f, headerText)
            canvas.drawText("Tipe", margin + 74f, startY + 14f, headerText)
            canvas.drawText("Kategori", margin + 132f, startY + 14f, headerText)
            canvas.drawText("Uraian", margin + 214f, startY + 14f, headerText)
            canvas.drawText("Nominal", margin + 372f, startY + 14f, headerText)
            canvas.drawText("Pencatat", margin + 455f, startY + 14f, headerText)
            return startY + 24f
        }

        y = drawTableHeader(y)

        if (transactions.isEmpty()) {
            canvas.drawText("Tidak ada transaksi pada periode ini.", margin + 8f, y + 18f, rowText)
        } else {
            transactions.forEachIndexed { idx, tx ->
                if (y > pageHeight - 54f) {
                    drawPageFooter(canvas, pageWidth, pageHeight, margin, pageNumber)
                    doc.finishPage(page)
                    pageNumber += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 40f
                    y = drawTableHeader(y)
                }
                if (idx % 2 == 1) {
                    canvas.drawRect(margin, y, pageWidth - margin, y + 20f, altBg)
                }
                val dateStr = formatShortDate(tx.transactionDate?.toDate()?.time ?: 0L)
                val typeStr = if (tx.parsedType == TransactionType.INCOME) "Masuk" else "Keluar"
                canvas.drawText(dateStr, margin + 6f, y + 13f, rowText)
                canvas.drawText(typeStr, margin + 74f, y + 13f, rowText)
                canvas.drawText(tx.category.take(14), margin + 132f, y + 13f, rowText)
                canvas.drawText(tx.title.take(28), margin + 214f, y + 13f, rowText)
                canvas.drawText(formatRupiah(tx.amount), margin + 372f, y + 13f, rowText)
                canvas.drawText(tx.recordedByName.take(13), margin + 455f, y + 13f, rowText)
                y += 20f
            }
        }

        drawPageFooter(canvas, pageWidth, pageHeight, margin, pageNumber)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
        logoBitmap?.recycle()
    }

    private fun writeAttendancePdfStream(
        output: OutputStream,
        agenda: Agenda,
        roster: List<RosterAttendanceItem>
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_bamper08)
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val eventDate = formatDateTime(agenda.eventAt?.toDate()?.time ?: 0L)
        var y = drawOfficialLetterhead(
            canvas = canvas,
            pageWidth = pageWidth,
            margin = margin,
            logo = logoBitmap,
            reportTitle = "REKAPITULASI PRESENSI RAPAT",
            subtitle = "${agenda.title} • $eventDate • ${agenda.locationName}"
        )

        val hadirCount = roster.count { it.record?.parsedStatus == AttendanceStatus.HADIR }
        val izinCount = roster.count { it.record?.parsedStatus == AttendanceStatus.IZIN }
        val belumCount = roster.size - hadirCount - izinCount

        val summaryPaint = Paint().apply { color = Color.parseColor("#F1F4F6") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#C7A37B")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 48f, 8f, 8f, summaryPaint)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 48f, 8f, 8f, borderPaint)

        val statPaint = Paint().apply {
            color = Color.parseColor("#232736")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Total Anggota: ${roster.size}   |   Hadir: $hadirCount   |   Izin: $izinCount   |   Belum/Tidak Hadir: $belumCount",
            margin + 14f,
            y + 28f,
            statPaint
        )
        y += 64f

        val headerBg = Paint().apply { color = Color.parseColor("#232736") }
        val headerText = Paint().apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowText = Paint().apply {
            color = Color.parseColor("#1E2430")
            textSize = 8.5f
        }
        val altBg = Paint().apply { color = Color.parseColor("#F7F9FA") }

        fun drawTableHeader(startY: Float): Float {
            canvas.drawRect(margin, startY, pageWidth - margin, startY + 22f, headerBg)
            canvas.drawText("No", margin + 6f, startY + 14f, headerText)
            canvas.drawText("Nama Lengkap", margin + 32f, startY + 14f, headerText)
            canvas.drawText("Username", margin + 178f, startY + 14f, headerText)
            canvas.drawText("Status", margin + 266f, startY + 14f, headerText)
            canvas.drawText("Metode", margin + 340f, startY + 14f, headerText)
            canvas.drawText("Catatan / Editor", margin + 412f, startY + 14f, headerText)
            return startY + 24f
        }

        y = drawTableHeader(y)

        roster.forEachIndexed { idx, item ->
            if (y > pageHeight - 54f) {
                drawPageFooter(canvas, pageWidth, pageHeight, margin, pageNumber)
                doc.finishPage(page)
                pageNumber += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 40f
                y = drawTableHeader(y)
            }
            if (idx % 2 == 1) {
                canvas.drawRect(margin, y, pageWidth - margin, y + 20f, altBg)
            }
            val rec = item.record
            val statusStr = rec?.parsedStatus?.labelId ?: "Belum Presensi"
            val methodStr = rec?.parsedMethod?.labelId ?: "-"
            val noteStr = when {
                !rec?.note.isNullOrBlank() -> rec?.note.orEmpty()
                !rec?.editedByName.isNullOrBlank() -> "Oleh ${rec?.editedByName}"
                else -> "-"
            }
            canvas.drawText("${idx + 1}", margin + 6f, y + 13f, rowText)
            canvas.drawText(item.user.fullName.take(24), margin + 32f, y + 13f, rowText)
            canvas.drawText("@${item.user.username}".take(15), margin + 178f, y + 13f, rowText)
            canvas.drawText(statusStr, margin + 266f, y + 13f, rowText)
            canvas.drawText(methodStr, margin + 340f, y + 13f, rowText)
            canvas.drawText(noteStr.take(20), margin + 412f, y + 13f, rowText)
            y += 20f
        }

        drawPageFooter(canvas, pageWidth, pageHeight, margin, pageNumber)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
        logoBitmap?.recycle()
    }

    private fun writeAuditLogsPdfStream(
        output: OutputStream,
        logs: List<AuditLog>,
        filterLabel: String
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_bamper08)
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val printTime = formatDateTime(System.currentTimeMillis())
        var y = drawOfficialLetterhead(
            canvas = canvas,
            pageWidth = pageWidth,
            margin = margin,
            logo = logoBitmap,
            reportTitle = "LAPORAN AUDIT LOG AKTIVITAS",
            subtitle = "Kategori: $filterLabel • Dicetak: $printTime"
        )

        val summaryPaint = Paint().apply { color = Color.parseColor("#F1F4F6") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#C7A37B")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 48f, 8f, 8f, summaryPaint)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 48f, 8f, 8f, borderPaint)

        val statPaint = Paint().apply {
            color = Color.parseColor("#232736")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Filter Aktif: $filterLabel   |   Total Catatan: ${logs.size}   |   Tanggal Cetak: $printTime",
            margin + 14f,
            y + 28f,
            statPaint
        )
        y += 64f

        val headerBg = Paint().apply { color = Color.parseColor("#232736") }
        val headerText = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowText = Paint().apply {
            color = Color.parseColor("#1E2430")
            textSize = 8f
        }
        val altBg = Paint().apply { color = Color.parseColor("#F7F9FA") }

        fun drawTableHeader(startY: Float): Float {
            canvas.drawRect(margin, startY, pageWidth - margin, startY + 22f, headerBg)
            canvas.drawText("Waktu", margin + 6f, startY + 14f, headerText)
            canvas.drawText("Aksi", margin + 88f, startY + 14f, headerText)
            canvas.drawText("Pelaku & Peran", margin + 188f, startY + 14f, headerText)
            canvas.drawText("Ringkasan Aktivitas", margin + 294f, startY + 14f, headerText)
            return startY + 24f
        }

        y = drawTableHeader(y)

        if (logs.isEmpty()) {
            canvas.drawText("Tidak ada catatan audit pada kategori ini.", margin + 8f, y + 18f, rowText)
        } else {
            val summaryMaxWidth = (pageWidth - margin) - (margin + 294f) - 6f
            val actorMaxWidth = 98f
            logs.forEachIndexed { idx, log ->
                val summaryLines = wrapPdfText(log.targetSummary.ifBlank { "-" }, rowText, summaryMaxWidth, maxLines = 3)
                val actorLines = wrapPdfText("${log.actorName} (${log.parsedRole.labelId})", rowText, actorMaxWidth, maxLines = 2)
                val lineCount = maxOf(summaryLines.size, actorLines.size, 1)
                val rowHeight = 8f + (lineCount * 11f) + 4f

                if (y + rowHeight > pageHeight - 48f) {
                    drawPageFooter(canvas, pageWidth, pageHeight, margin, pageNumber)
                    doc.finishPage(page)
                    pageNumber += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 40f
                    y = drawTableHeader(y)
                }

                if (idx % 2 == 1) {
                    canvas.drawRect(margin, y, pageWidth - margin, y + rowHeight, altBg)
                }

                val timeStr = formatDateTime(log.createdAt?.toDate()?.time ?: 0L)
                canvas.drawText(timeStr.take(16), margin + 6f, y + 13f, rowText)
                canvas.drawText(log.action.take(17), margin + 88f, y + 13f, rowText)
                actorLines.forEachIndexed { lineIdx, line ->
                    canvas.drawText(line, margin + 188f, y + 13f + (lineIdx * 11f), rowText)
                }
                summaryLines.forEachIndexed { lineIdx, line ->
                    canvas.drawText(line, margin + 294f, y + 13f + (lineIdx * 11f), rowText)
                }
                y += rowHeight
            }
        }

        drawPageFooter(canvas, pageWidth, pageHeight, margin, pageNumber)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
        logoBitmap?.recycle()
    }

    private fun wrapPdfText(
        text: String,
        paint: Paint,
        maxWidth: Float,
        maxLines: Int
    ): List<String> {
        val clean = text.replace("\r\n", " ").replace("\n", " ").trim()
        if (clean.isEmpty()) return listOf("-")
        val words = clean.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                    if (lines.size >= maxLines) break
                }
                current = StringBuilder(word)
            }
        }
        if (lines.size < maxLines && current.isNotEmpty()) {
            lines.add(current.toString())
        }
        if (lines.size == maxLines && words.joinToString(" ").length > lines.sumOf { it.length }) {
            val last = lines.last()
            lines[lines.lastIndex] = if (last.length > 3) last.dropLast(3) + "..." else "$last..."
        }
        return lines.ifEmpty { listOf("-") }
    }

    private fun drawOfficialLetterhead(
        canvas: Canvas,
        pageWidth: Int,
        margin: Float,
        logo: Bitmap?,
        reportTitle: String,
        subtitle: String
    ): Float {
        val headerBannerPaint = Paint().apply { color = Color.parseColor("#232736") }
        canvas.drawRoundRect(margin, 28f, pageWidth - margin, 102f, 10f, 10f, headerBannerPaint)

        if (logo != null) {
            val destRect = Rect((margin + 12f).toInt(), 38, (margin + 94f).toInt(), 92)
            canvas.drawBitmap(logo, null, destRect, null)
        }

        val orgPaint = Paint().apply {
            color = Color.parseColor("#C7A37B")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mottoPaint = Paint().apply {
            color = Color.parseColor("#E5CFAF")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val textX = margin + 106f
        canvas.drawText("BAMPER '08", textX, 52f, orgPaint)
        canvas.drawText("BRIGADE ANAK MUDA PEDULI MASYARAKAT", textX, 66f, mottoPaint)
        canvas.drawText(reportTitle, textX, 86f, titlePaint)

        val subPaint = Paint().apply {
            color = Color.parseColor("#465161")
            textSize = 9f
        }
        canvas.drawText(subtitle, margin, 118f, subPaint)

        val rulePaint = Paint().apply {
            color = Color.parseColor("#C7A37B")
            strokeWidth = 2f
        }
        canvas.drawLine(margin, 126f, pageWidth - margin, 126f, rulePaint)
        return 138f
    }

    private fun drawPageFooter(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        margin: Float,
        pageNumber: Int
    ) {
        val footerPaint = Paint().apply {
            color = Color.parseColor("#465161")
            textSize = 8f
        }
        canvas.drawText(
            "Dokumen resmi BAMPER '08 — Brigade Anak Muda Peduli Masyarakat",
            margin,
            pageHeight - 24f,
            footerPaint
        )
        canvas.drawText(
            "Halaman $pageNumber",
            pageWidth - margin - 52f,
            pageHeight - 24f,
            footerPaint
        )
    }

    private fun writeFinanceCsvStream(
        output: OutputStream,
        summary: FinanceSummary,
        transactions: List<FinanceTransaction>,
        filterLabel: String
    ) {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Excel
        sb.appendLine("Laporan Transparansi Keuangan BAMPER '08 - Brigade Anak Muda Peduli Masyarakat")
        sb.appendLine("Filter,${csvCell(filterLabel)}")
        sb.appendLine("Total Pemasukan,${summary.totalIncome}")
        sb.appendLine("Total Pengeluaran,${summary.totalExpense}")
        sb.appendLine("Saldo Akhir,${summary.balance}")
        sb.appendLine()
        sb.appendLine("Tanggal,Tipe,Kategori,Judul,Catatan,Nominal (IDR),Dicatat Oleh")
        transactions.forEach { tx ->
            val dateStr = formatShortDate(tx.transactionDate?.toDate()?.time ?: 0L)
            sb.appendLine(
                listOf(
                    csvCell(dateStr),
                    csvCell(tx.parsedType.labelId),
                    csvCell(tx.category),
                    csvCell(tx.title),
                    csvCell(tx.notes),
                    tx.amount.toString(),
                    csvCell(tx.recordedByName)
                ).joinToString(",")
            )
        }
        output.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    private fun writeAttendanceCsvStream(
        output: OutputStream,
        agenda: Agenda,
        roster: List<RosterAttendanceItem>
    ) {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Rekap Presensi Rapat BAMPER '08 - Brigade Anak Muda Peduli Masyarakat")
        sb.appendLine("Agenda,${csvCell(agenda.title)}")
        sb.appendLine("Jadwal,${csvCell(formatDateTime(agenda.eventAt?.toDate()?.time ?: 0L))}")
        sb.appendLine("Lokasi,${csvCell(agenda.locationName)}")
        sb.appendLine()
        sb.appendLine("No,Nama Lengkap,Username,Jabatan,Status Kehadiran,Metode,Waktu Scan/Update,Catatan,Diedit Oleh")
        roster.forEachIndexed { idx, item ->
            val rec = item.record
            val statusStr = rec?.parsedStatus?.labelId ?: "Belum Presensi"
            val methodStr = rec?.parsedMethod?.labelId ?: "-"
            val timeStr = rec?.updatedAt?.toDate()?.time?.let { formatDateTime(it) } ?: "-"
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    csvCell(item.user.fullName),
                    csvCell(item.user.username),
                    csvCell(item.user.parsedRole.labelId),
                    csvCell(statusStr),
                    csvCell(methodStr),
                    csvCell(timeStr),
                    csvCell(rec?.note.orEmpty()),
                    csvCell(rec?.editedByName.orEmpty())
                ).joinToString(",")
            )
        }
        output.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    private fun writeMembersPdfStream(
        output: OutputStream,
        users: List<UserProfile>,
        filterLabel: String
    ) {
        val exportUsers = users.filter { it.parsedRole != UserRole.SUPER_ADMIN }
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f

        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_bamper08)
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val printTime = formatDateTime(System.currentTimeMillis())
        var y = drawOfficialLetterhead(
            canvas = canvas,
            pageWidth = pageWidth,
            margin = margin,
            logo = logoBitmap,
            reportTitle = "DAFTAR ANGGOTA & PENGURUS ORGANISASI",
            subtitle = "Filter: $filterLabel • Dicetak: $printTime"
        )

        val activeCount = exportUsers.count { it.active }
        val inactiveCount = exportUsers.size - activeCount
        val pendingPassCount = exportUsers.count { it.mustChangePassword }

        val summaryPaint = Paint().apply { color = Color.parseColor("#F1F4F6") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#C7A37B")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 48f, 8f, 8f, summaryPaint)
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 48f, 8f, 8f, borderPaint)

        val statPaint = Paint().apply {
            color = Color.parseColor("#232736")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Total Akun: ${exportUsers.size}   |   Aktif: $activeCount   |   Nonaktif: $inactiveCount   |   Wajib Ganti Sandi: $pendingPassCount",
            margin + 14f,
            y + 28f,
            statPaint
        )
        y += 64f

        val headerBg = Paint().apply { color = Color.parseColor("#232736") }
        val headerText = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowText = Paint().apply {
            color = Color.parseColor("#1E2430")
            textSize = 8.5f
        }
        val altBg = Paint().apply { color = Color.parseColor("#F7F9FA") }

        fun drawTableHeader(startY: Float): Float {
            canvas.drawRect(margin, startY, pageWidth - margin, startY + 22f, headerBg)
            canvas.drawText("No", margin + 6f, startY + 14f, headerText)
            canvas.drawText("Nama Lengkap", margin + 32f, startY + 14f, headerText)
            canvas.drawText("Username", margin + 194f, startY + 14f, headerText)
            canvas.drawText("Jabatan / Role", margin + 292f, startY + 14f, headerText)
            canvas.drawText("Status", margin + 394f, startY + 14f, headerText)
            canvas.drawText("Sandi Awal", margin + 456f, startY + 14f, headerText)
            return startY + 24f
        }

        y = drawTableHeader(y)

        if (exportUsers.isEmpty()) {
            canvas.drawText("Tidak ada akun anggota pada filter ini.", margin + 8f, y + 18f, rowText)
        } else {
            exportUsers.forEachIndexed { idx, user ->
                if (y > pageHeight - 54f) {
                    drawPageFooter(canvas, pageWidth, pageHeight, margin, pageNumber)
                    doc.finishPage(page)
                    pageNumber += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 40f
                    y = drawTableHeader(y)
                }
                if (idx % 2 == 1) {
                    canvas.drawRect(margin, y, pageWidth - margin, y + 20f, altBg)
                }
                canvas.drawText("${idx + 1}", margin + 6f, y + 13f, rowText)
                canvas.drawText(user.fullName.take(26), margin + 32f, y + 13f, rowText)
                canvas.drawText("@${user.username}".take(16), margin + 194f, y + 13f, rowText)
                canvas.drawText(user.parsedRole.labelId.take(16), margin + 292f, y + 13f, rowText)
                canvas.drawText(if (user.active) "Aktif" else "Nonaktif", margin + 394f, y + 13f, rowText)
                canvas.drawText(if (user.mustChangePassword) "Wajib Ganti" else "Sudah Ganti", margin + 456f, y + 13f, rowText)
                y += 20f
            }
        }

        drawPageFooter(canvas, pageWidth, pageHeight, margin, pageNumber)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
        logoBitmap?.recycle()
    }

    private fun writeMembersCsvStream(
        output: OutputStream,
        users: List<UserProfile>,
        filterLabel: String
    ) {
        val exportUsers = users.filter { it.parsedRole != UserRole.SUPER_ADMIN }
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Daftar Anggota BAMPER '08 - Brigade Anak Muda Peduli Masyarakat")
        sb.appendLine("Filter,${csvCell(filterLabel)}")
        sb.appendLine("Dicetak,${csvCell(formatDateTime(System.currentTimeMillis()))}")
        sb.appendLine("Total Akun,${exportUsers.size}")
        sb.appendLine()
        sb.appendLine("No,Nama Lengkap,Username,Jabatan,Kode Role,Status Akun,Wajib Ganti Password")
        exportUsers.forEachIndexed { idx, user ->
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    csvCell(user.fullName),
                    csvCell(user.username),
                    csvCell(user.parsedRole.labelId),
                    csvCell(user.parsedRole.name),
                    csvCell(if (user.active) "Aktif" else "Nonaktif"),
                    csvCell(if (user.mustChangePassword) "Ya" else "Tidak")
                ).joinToString(",")
            )
        }
        output.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    private fun writeMembersXlsxStream(
        output: OutputStream,
        users: List<UserProfile>,
        filterLabel: String
    ) {
        XlsxWorkbookWriter.writeMembersWorkbook(
            output = output,
            users = users,
            filterLabel = filterLabel,
            generatedAtLabel = formatDateTime(System.currentTimeMillis())
        )
    }

    private fun writeMemberTemplateCsvStream(output: OutputStream) {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("username,nama_lengkap,role,password_sementara")
        sb.appendLine("contoh.anggota1,Contoh Nama Anggota,ANGGOTA,bamper08")
        sb.appendLine("contoh.wakil.ketua,Contoh Wakil Ketua,WAKIL_KETUA,")
        sb.appendLine("contoh.bendahara.rt,Contoh Bendahara RT,BENDAHARA_RT,")
        output.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    private fun csvCell(raw: String): String {
        val sanitized = raw.replace("\r\n", " ").replace("\n", " ")
        val escaped = sanitized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
