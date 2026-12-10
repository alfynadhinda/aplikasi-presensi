package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExportFormat
import com.example.model.FinanceSummary
import com.example.model.FinanceTransaction
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.BamperDatePickerDialog
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportReportSheet
import com.example.ui.components.FinanceWaveChart
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.theme.LocalBamperColors
import com.example.util.LocalDateSelection
import com.example.util.RupiahInputFormatter
import com.example.util.RupiahVisualTransformation
import com.example.util.ScheduleDateTimeHelper
import com.example.util.formatRupiah
import com.example.util.formatShortDate
import com.example.viewmodel.FinanceFilter

@Composable
fun FinanceScreen(
    profile: UserProfile,
    summaryState: UiState<FinanceSummary>,
    transactionsState: UiState<List<FinanceTransaction>>,
    filter: FinanceFilter,
    isBusy: Boolean,
    onSelectTypeFilter: (TransactionType?) -> Unit,
    onSelectMonthFilter: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onSaveTransaction: (
        existing: FinanceTransaction?,
        type: TransactionType,
        amount: Long,
        category: String,
        title: String,
        notes: String,
        dateMillis: Long,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteTransaction: (FinanceTransaction) -> Unit,
    onSaveExport: (ExportFormat) -> Unit,
    onShareExport: (ExportFormat, FinanceSummary) -> Unit,
    focusedTransactionId: String? = null,
    onClearFocusedTransaction: () -> Unit = {}
) {
    val bamperColors = LocalBamperColors.current
    val canRecord = profile.parsedRole.canRecordFinance
    val canEdit = profile.parsedRole.canManageFinance

    val summary = (summaryState as? UiState.Success)?.data ?: FinanceSummary()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    var showExportSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<FinanceTransaction?>(null) }
    var detailTransaction by remember { mutableStateOf<FinanceTransaction?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<FinanceTransaction?>(null) }

    LaunchedEffect(focusedTransactionId, transactions) {
        val targetId = focusedTransactionId ?: return@LaunchedEffect
        val match = transactions.firstOrNull { it.id == targetId }
        if (match != null) {
            detailTransaction = match
            onClearFocusedTransaction()
        }
    }

    val monthChoices = remember(transactions, filter.monthKey) {
        ScheduleDateTimeHelper.monthChoicesWithTransactions(
            existingMonthKeys = transactions.map { it.monthKey } + listOfNotNull(filter.monthKey)
        )
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = navBarBottom + if (canRecord) 180.dp else 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Transparansi Kas",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = if (canRecord) "Catat pemasukan & pengeluaran kas" else "Pantau saldo kas secara real-time",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { showExportSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("export_finance_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = stringResource(R.string.cd_export_report),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Ekspor")
                    }
                }
            }

            // Summary Hero Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = bamperColors.cardShadowElevation,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Saldo Kas Saat Ini",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatRupiah(summary.balance),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FinanceWaveChart(transactions = transactions)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                color = bamperColors.income.copy(alpha = if (bamperColors.isDark) 0.14f else 0.10f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Pemasukan",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = bamperColors.income
                                    )
                                    Text(
                                        text = formatRupiah(summary.totalIncome),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                color = bamperColors.expense.copy(alpha = if (bamperColors.isDark) 0.14f else 0.10f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Pengeluaran",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = bamperColors.expense
                                    )
                                    Text(
                                        text = formatRupiah(summary.totalExpense),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (summary.updatedByName.isNotBlank()) {
                            Text(
                                text = "Pembaruan terakhir oleh ${summary.updatedByName} • ${summary.transactionCount} transaksi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Type Filters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filter.typeFilter == null,
                        onClick = { onSelectTypeFilter(null) },
                        label = { Text("Semua") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("filter_finance_all")
                    )
                    FilterChip(
                        selected = filter.typeFilter == TransactionType.INCOME,
                        onClick = { onSelectTypeFilter(TransactionType.INCOME) },
                        label = { Text("Masuk") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("filter_finance_income")
                    )
                    FilterChip(
                        selected = filter.typeFilter == TransactionType.EXPENSE,
                        onClick = { onSelectTypeFilter(TransactionType.EXPENSE) },
                        label = { Text("Keluar") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("filter_finance_expense")
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filter.monthKey == null,
                        onClick = { onSelectMonthFilter(null) },
                        label = { Text("Semua Bulan") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    monthChoices.forEach { (key, label) ->
                        FilterChip(
                            selected = filter.monthKey == key,
                            onClick = { onSelectMonthFilter(key) },
                            label = { Text(label) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            when (transactionsState) {
                UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "Gagal Memuat Transaksi",
                            subtitle = transactionsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    if (transactions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.AccountBalanceWallet,
                                title = "Belum Ada Transaksi Kas",
                                subtitle = "Transaksi yang dicatat oleh Bendahara, Bendahara RT, atau Super Admin akan langsung tampil transparan di sini."
                            )
                        }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            TransactionItemCard(
                                tx = tx,
                                canEdit = canEdit,
                                onClick = { detailTransaction = tx },
                                onEdit = { editingTransaction = tx },
                                onDelete = { deleteCandidate = tx }
                            )
                        }
                        if (transactions.size >= filter.limit) {
                            item {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("load_more_transactions_button")
                                ) {
                                    Text("Muat Lebih Banyak (${transactions.size})")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canRecord) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 108.dp)
                    .testTag("add_transaction_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Catat transaksi kas baru"
                )
            }
        }
    }

    if (showCreateDialog || editingTransaction != null) {
        TransactionEditorDialog(
            existing = editingTransaction,
            isBusy = isBusy,
            onDismiss = {
                showCreateDialog = false
                editingTransaction = null
            },
            onSave = { type, amount, category, title, notes, dateMillis ->
                onSaveTransaction(
                    editingTransaction,
                    type,
                    amount,
                    category,
                    title,
                    notes,
                    dateMillis
                ) {
                    showCreateDialog = false
                    editingTransaction = null
                }
            }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Hapus Transaksi?") },
            text = {
                Text("Transaksi '${target.title}' sebesar ${formatRupiah(target.amount)} akan dihapus dan saldo kas akan dihitung ulang.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(target)
                        deleteCandidate = null
                    }
                ) { Text("Hapus") }
            },
            dismissButton = {
                OutlinedButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            }
        )
    }

    detailTransaction?.let { tx ->
        TransactionDetailDialog(
            tx = tx,
            canEdit = canEdit,
            onDismiss = { detailTransaction = null },
            onEdit = {
                detailTransaction = null
                editingTransaction = tx
            },
            onDelete = {
                detailTransaction = null
                deleteCandidate = tx
            }
        )
    }

    if (showExportSheet) {
        ExportReportSheet(
            title = "Ekspor Laporan Keuangan",
            subtitle = "Pilih format dokumen untuk menyimpan atau membagikan rekap kas sesuai filter aktif.",
            onDismiss = { showExportSheet = false },
            onSave = onSaveExport,
            onShare = { format -> onShareExport(format, summary) }
        )
    }
}

@Composable
private fun TransactionItemCard(
    tx: FinanceTransaction,
    canEdit: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    val isIncome = tx.parsedType == TransactionType.INCOME
    val accent = if (isIncome) bamperColors.income else bamperColors.expense

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                        contentDescription = tx.parsedType.labelId,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tx.category} • ${formatShortDate(tx.transactionDate?.toDate()?.time ?: 0L)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tx.notes.isNotBlank()) {
                    Text(
                        text = tx.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Dicatat oleh ${tx.recordedByName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isIncome) "+" else "-"}${formatRupiah(tx.amount)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                if (canEdit) {
                    Row {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit transaksi ${tx.title}",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Hapus transaksi ${tx.title}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionEditorDialog(
    existing: FinanceTransaction?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        type: TransactionType,
        amount: Long,
        category: String,
        title: String,
        notes: String,
        dateMillis: Long
    ) -> Unit
) {
    var selectedType by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.parsedType ?: TransactionType.INCOME)
    }
    var amountText by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.amount?.toString() ?: "")
    }
    var category by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.category ?: "Iuran Anggota")
    }
    var title by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.title ?: "")
    }
    var notes by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.notes ?: "")
    }
    val baseTimeMillis = remember(existing?.id) {
        existing?.transactionDate?.toDate()?.time ?: System.currentTimeMillis()
    }
    val initialDate = remember(existing?.id) {
        ScheduleDateTimeHelper.localDateFromMillis(baseTimeMillis)
    }
    var selectedYear by rememberSaveable(existing?.id) { mutableIntStateOf(initialDate.year) }
    var selectedMonth by rememberSaveable(existing?.id) { mutableIntStateOf(initialDate.month0Based) }
    var selectedDay by rememberSaveable(existing?.id) { mutableIntStateOf(initialDate.dayOfMonth) }
    var showDatePicker by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val currentDate = LocalDateSelection(selectedYear, selectedMonth, selectedDay)
    val dayOffset = ScheduleDateTimeHelper.dayOffsetFromToday(currentDate)
    val isCustomPastDate = dayOffset != 0 && dayOffset != -1

    val quickCategories = if (selectedType == TransactionType.INCOME) {
        listOf("Iuran Anggota", "Donasi", "Usaha Dana", "Sponsor")
    } else {
        listOf("Konsumsi Rapat", "Perlengkapan", "Sosial / Bakti", "Operasional")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Catat Transaksi Kas" else "Edit Transaksi Kas")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransactionType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                if (existing == null) {
                                    category = if (type == TransactionType.INCOME) "Iuran Anggota" else "Konsumsi Rapat"
                                }
                            },
                            label = { Text(type.labelId) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; localError = null },
                    label = { Text("Judul Transaksi") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_title_input")
                )
                val rupiahTransformation = remember { RupiahVisualTransformation() }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = RupiahInputFormatter.sanitizeDigits(raw)
                        localError = null
                    },
                    label = { Text("Nominal") },
                    placeholder = { Text("50.000") },
                    prefix = {
                        Text(
                            text = "Rp ",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    visualTransformation = rupiahTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_amount_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tanggal Transaksi", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "Maks. hari ini",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = dayOffset == 0,
                        onClick = {
                            val today = ScheduleDateTimeHelper.addDaysToToday(0)
                            selectedYear = today.year
                            selectedMonth = today.month0Based
                            selectedDay = today.dayOfMonth
                            localError = null
                        },
                        label = { Text("Hari Ini") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tx_date_today_chip")
                    )
                    FilterChip(
                        selected = dayOffset == -1,
                        onClick = {
                            val yesterday = ScheduleDateTimeHelper.addDaysToToday(-1)
                            selectedYear = yesterday.year
                            selectedMonth = yesterday.month0Based
                            selectedDay = yesterday.dayOfMonth
                            localError = null
                        },
                        label = { Text("Kemarin") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tx_date_yesterday_chip")
                    )
                    FilterChip(
                        selected = isCustomPastDate,
                        onClick = { showDatePicker = true },
                        label = { Text("Kalender") },
                        leadingIcon = {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tx_custom_date_chip")
                    )
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("tx_pick_date_button")
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = ScheduleDateTimeHelper.formatDateWithDay(currentDate),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Ubah",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "Pilih tanggal saat pemasukan atau pengeluaran terjadi (misalnya sebelum rapat) agar alur kas tercatat kronologis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it; localError = null },
                    label = { Text("Kategori") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (Opsional)") },
                    maxLines = 2,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toLongOrNull() ?: 0L
                    val millis = ScheduleDateTimeHelper.mergeTransactionDateKeepingTime(
                        selectedDate = currentDate,
                        baseTimeMillis = baseTimeMillis
                    )
                    when {
                        title.trim().length < 3 -> localError = "Judul minimal 3 karakter."
                        amount <= 0L -> localError = "Nominal harus lebih dari Rp 0."
                        category.isBlank() -> localError = "Kategori wajib diisi."
                        !ScheduleDateTimeHelper.isOnOrBeforeToday(millis) ->
                            localError = "Tanggal transaksi tidak boleh melebihi hari ini."
                        else -> {
                            onSave(selectedType, amount, category.trim(), title.trim(), notes.trim(), millis)
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_transaction_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )

    if (showDatePicker) {
        BamperDatePickerDialog(
            initialDate = currentDate,
            maxDateUtcMillis = ScheduleDateTimeHelper.endOfTodayUtcPickerMillis(),
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                selectedYear = picked.year
                selectedMonth = picked.month0Based
                selectedDay = picked.dayOfMonth
                localError = null
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun TransactionDetailDialog(
    tx: FinanceTransaction,
    canEdit: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    val isIncome = tx.parsedType == TransactionType.INCOME
    val accent = if (isIncome) bamperColors.income else bamperColors.expense

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detail Transaksi Kas") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = tx.parsedType.labelId,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${if (isIncome) "+" else "-"}${formatRupiah(tx.amount)}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Kategori: ${tx.category}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Tanggal: ${formatShortDate(tx.transactionDate?.toDate()?.time ?: 0L)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Dicatat oleh: ${tx.recordedByName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tx.notes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Catatan",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = tx.notes,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                if (canEdit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEdit,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Hapus")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
