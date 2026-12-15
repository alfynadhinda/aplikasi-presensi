package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExportFormat
import com.example.model.FinanceTransaction
import com.example.model.TransactionType
import com.example.model.UserRole
import com.example.ui.theme.LocalBamperColors
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.WarmSandGold

@Composable
fun BamperEmblemImage(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val logoDesc = stringResource(R.string.cd_org_logo)
    val bamperColors = LocalBamperColors.current
    Surface(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = logoDesc },
        shape = RoundedCornerShape(20.dp),
        color = MidnightNavy,
        border = BorderStroke(
            width = 1.5.dp,
            color = bamperColors.sandAccent.copy(alpha = if (bamperColors.isDark) 0.65f else 0.85f)
        ),
        shadowElevation = if (bamperColors.isDark) 6.dp else 4.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_bamper08),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        )
    }
}

@Composable
fun RoleBadgeChip(
    role: UserRole,
    modifier: Modifier = Modifier
) {
    val bamperColors = LocalBamperColors.current
    val (bg, fg) = when (role) {
        UserRole.SUPER_ADMIN -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        UserRole.KETUA -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        UserRole.WAKIL_KETUA -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        UserRole.SEKRETARIS -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        UserRole.BENDAHARA -> bamperColors.income.copy(alpha = if (bamperColors.isDark) 0.18f else 0.12f) to bamperColors.income
        UserRole.BENDAHARA_RT -> bamperColors.financeRt.copy(alpha = if (bamperColors.isDark) 0.18f else 0.12f) to bamperColors.financeRt
        UserRole.ANGGOTA -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = if (bamperColors.isDark) 0.35f else 0.25f))
    ) {
        Text(
            text = role.labelId,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val bamperColors = LocalBamperColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun FinanceWaveChart(
    transactions: List<FinanceTransaction>,
    modifier: Modifier = Modifier
) {
    val bamperColors = LocalBamperColors.current
    val primaryLine = bamperColors.sandAccent
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    // Compute cumulative trend points from oldest to newest among loaded transactions
    val points = if (transactions.isEmpty()) {
        listOf(0.35f, 0.42f, 0.40f, 0.55f, 0.52f, 0.68f)
    } else {
        val chronological = transactions.take(12).reversed()
        var running = 0L
        val series = chronological.map { tx ->
            running += if (tx.parsedType == TransactionType.INCOME) tx.amount else -tx.amount
            running.toFloat()
        }
        val minVal = series.minOrNull() ?: 0f
        val maxVal = series.maxOrNull() ?: 1f
        val span = (maxVal - minVal).takeIf { it > 1f } ?: 1f
        val normalized = series.map { ((it - minVal) / span).coerceIn(0.12f, 0.92f) }
        if (normalized.size == 1) listOf(0.35f, normalized.first()) else normalized
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .semantics {
                contentDescription = "Grafik tren arus kas organisasi BAMPER 08"
            }
    ) {
        val w = size.width
        val h = size.height
        // Subtle horizontal baseline guides
        for (step in 1..3) {
            val yLine = h * (step / 4f)
            drawLine(
                color = gridColor,
                start = Offset(0f, yLine),
                end = Offset(w, yLine),
                strokeWidth = 1.dp.toPx()
            )
        }

        val stepX = if (points.size > 1) w / (points.size - 1) else w
        val coords = points.mapIndexed { idx, norm ->
            Offset(idx * stepX, h - (norm * (h * 0.82f)) - (h * 0.08f))
        }

        val strokePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val cur = coords[i]
                val midX = (prev.x + cur.x) / 2f
                cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
            }
        }

        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(coords.last().x, h)
            lineTo(coords.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(primaryLine.copy(alpha = 0.42f), Color.Transparent)
            )
        )
        drawPath(
            path = strokePath,
            color = primaryLine,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        coords.lastOrNull()?.let { endPt ->
            drawCircle(color = primaryLine, radius = 4.5.dp.toPx(), center = endPt)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    title: String,
    subtitle: String,
    showPdfOptions: Boolean = true,
    showCsvOptions: Boolean = true,
    showXlsxOptions: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (ExportFormat) -> Unit,
    onShare: (ExportFormat) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (showPdfOptions) {
                Text(
                    text = "Format Dokumen PDF (Berkop Resmi BAMPER '08)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSave(ExportFormat.PDF); onDismiss() },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("export_save_pdf_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan PDF")
                    }
                    OutlinedButton(
                        onClick = { onShare(ExportFormat.PDF); onDismiss() },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("export_share_pdf_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan PDF")
                    }
                }
            }

            if (showXlsxOptions) {
                if (showPdfOptions) Spacer(Modifier.height(4.dp))
                Text(
                    text = "Format File Excel Asli (.xlsx)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSave(ExportFormat.XLSX); onDismiss() },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("export_save_xlsx_button")
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan Excel")
                    }
                    OutlinedButton(
                        onClick = { onShare(ExportFormat.XLSX); onDismiss() },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("export_share_xlsx_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan Excel")
                    }
                }
            }

            if (showCsvOptions) {
                if (showPdfOptions || showXlsxOptions) Spacer(Modifier.height(4.dp))
                Text(
                    text = "Format Spreadsheet CSV (Excel / Google Sheets)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSave(ExportFormat.CSV); onDismiss() },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan CSV")
                    }
                    OutlinedButton(
                        onClick = { onShare(ExportFormat.CSV); onDismiss() },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan CSV")
                    }
                }
            }
        }
    }
}

val BamperTextFieldShape = RoundedCornerShape(14.dp)

@Composable
fun bamperOutlinedTextFieldColors(): TextFieldColors {
    val isDark = LocalBamperColors.current.isDark
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        errorBorderColor = MaterialTheme.colorScheme.error,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = if (isDark) 0.48f else 0.42f
        ),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = if (isDark) 0.28f else 0.25f
        ),
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.4f)
    )
}

