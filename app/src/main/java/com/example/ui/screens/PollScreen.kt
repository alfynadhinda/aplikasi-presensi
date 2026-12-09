package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Poll
import com.example.model.PollOption
import com.example.model.PollVote
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.theme.LocalBamperColors
import com.example.util.formatDateTime

@Composable
fun PollScreen(
    profile: UserProfile,
    pollsState: UiState<List<Poll>>,
    myPollVotes: Map<String, PollVote> = emptyMap(),
    selectedPollForDetail: Poll?,
    selectedPollVotesState: UiState<List<PollVote>>,
    isBusy: Boolean,
    onCreatePoll: (
        question: String,
        description: String,
        options: List<String>,
        allowComments: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onTogglePollActive: (Poll, Boolean) -> Unit,
    onDeletePoll: (Poll, onSuccess: () -> Unit) -> Unit,
    onDeleteVote: (Poll, PollVote, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onCastVote: (pollId: String, option: PollOption, commentText: String, onSuccess: () -> Unit) -> Unit,
    onSelectPollForDetail: (Poll?) -> Unit
) {
    val canManagePolls = profile.parsedRole.canManagePolls
    val canDeletePolls = profile.parsedRole.canDeletePolls
    val canDeletePollVotes = profile.parsedRole.canDeletePollVotes
    var showCreateDialog by remember { mutableStateOf(false) }
    var votingPoll by remember { mutableStateOf<Poll?>(null) }
    var deletingPoll by remember { mutableStateOf<Poll?>(null) }

    val livePolls = (pollsState as? UiState.Success)?.data ?: emptyList()
    val activeDetailPoll = selectedPollForDetail?.let { sel ->
        livePolls.firstOrNull { it.id == sel.id } ?: sel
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
                bottom = navBarBottom + if (canManagePolls) 180.dp else 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Polling Terbuka",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Suara & komentar terbuka anggota",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when (pollsState) {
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
                            icon = Icons.Filled.HowToVote,
                            title = "Gagal Memuat Polling",
                            subtitle = pollsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    val polls = pollsState.data
                    if (polls.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.HowToVote,
                                title = "Belum Ada Polling",
                                subtitle = "Ketua, Sekretaris, atau Super Admin dapat membuat pemungutan suara terbuka di sini."
                            )
                        }
                    } else {
                        items(polls, key = { it.id }) { poll ->
                            PollCard(
                                poll = poll,
                                myVote = myPollVotes[poll.id],
                                canManage = canManagePolls,
                                canDelete = canDeletePolls,
                                onOpenVote = { votingPoll = poll },
                                onOpenVoters = { onSelectPollForDetail(poll) },
                                onToggleActive = { onTogglePollActive(poll, !poll.active) },
                                onDelete = { deletingPoll = poll }
                            )
                        }
                    }
                }
            }
        }

        if (canManagePolls) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 108.dp)
                    .testTag("add_poll_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Buat polling baru")
            }
        }
    }

    if (showCreateDialog) {
        CreatePollDialog(
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onCreate = { q, desc, opts, allowComments ->
                onCreatePoll(q, desc, opts, allowComments) {
                    showCreateDialog = false
                }
            }
        )
    }

    votingPoll?.let { poll ->
        CastVoteDialog(
            poll = poll,
            existingVote = myPollVotes[poll.id],
            isBusy = isBusy,
            onDismiss = { votingPoll = null },
            onSubmit = { option, comment ->
                onCastVote(poll.id, option, comment) {
                    votingPoll = null
                    onSelectPollForDetail(poll)
                }
            }
        )
    }

    activeDetailPoll?.let { poll ->
        PollVotersBottomSheet(
            poll = poll,
            myVote = myPollVotes[poll.id],
            votesState = selectedPollVotesState,
            currentUid = profile.id,
            canDeleteVotes = canDeletePollVotes,
            isBusy = isBusy,
            onOpenVote = {
                onSelectPollForDetail(null)
                votingPoll = poll
            },
            onDeleteVote = { vote ->
                onDeleteVote(poll, vote) {}
            },
            onDismiss = { onSelectPollForDetail(null) }
        )
    }

    deletingPoll?.let { poll ->
        DeletePollConfirmationDialog(
            poll = poll,
            isBusy = isBusy,
            onDismiss = { if (!isBusy) deletingPoll = null },
            onConfirmDelete = {
                onDeletePoll(poll) {
                    deletingPoll = null
                }
            }
        )
    }
}

@Composable
private fun PollCard(
    poll: Poll,
    myVote: PollVote?,
    canManage: Boolean,
    canDelete: Boolean,
    onOpenVote: () -> Unit,
    onOpenVoters: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(
            1.dp,
            if (poll.active) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenVoters)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (poll.active) {
                        bamperColors.income.copy(alpha = if (bamperColors.isDark) 0.16f else 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = if (poll.active) "Polling Terbuka" else "Ditutup",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (poll.active) bamperColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canManage) {
                        IconButton(
                            onClick = onToggleActive,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (poll.active) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = if (poll.active) "Tutup polling" else "Buka polling kembali"
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_poll_button_${poll.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Hapus polling ${poll.question}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Text(
                text = poll.question,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            if (poll.description.isNotBlank()) {
                Text(
                    text = poll.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                poll.options.forEach { option ->
                    val ratio = if (poll.totalVotes > 0L) {
                        (option.voteCount.toFloat() / poll.totalVotes.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val pct = (ratio * 100f).toInt()

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${option.voteCount} suara ($pct%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            Text(
                text = "Dibuat oleh ${poll.createdByName} • Total ${poll.totalVotes} pemilih",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (myVote != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Pilihan Anda: ${myVote.optionLabel}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenVoters,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("poll_voters_button_${poll.id}")
                ) {
                    Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pemilih & Komentar")
                }
                if (poll.active) {
                    Button(
                        onClick = onOpenVote,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("poll_vote_button_${poll.id}")
                    ) {
                        Icon(
                            imageVector = if (myVote != null) Icons.Filled.Edit else Icons.Filled.HowToVote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (myVote != null) "Ubah Suara" else "Beri Suara")
                    }
                }
            }
        }
    }
}

@Composable
private fun CastVoteDialog(
    poll: Poll,
    existingVote: PollVote?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (PollOption, String) -> Unit
) {
    val isEditing = existingVote != null
    val initialOptionId = existingVote?.optionId
        ?.takeIf { id -> poll.options.any { it.id == id } }
        ?: poll.options.firstOrNull()?.id.orEmpty()
    var selectedOptionId by rememberSaveable(poll.id, existingVote?.optionId) {
        mutableStateOf(initialOptionId)
    }
    var commentText by rememberSaveable(poll.id, existingVote?.commentText) {
        mutableStateOf(existingVote?.commentText ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Ubah Suara & Komentar" else "Kirim Suara Terbuka") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = poll.question,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEditing) {
                        "Perubahan pilihan dan komentar berlaku selama polling masih terbuka."
                    } else {
                        "Nama dan pilihan Anda akan terlihat oleh seluruh anggota BAMPER '08."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                poll.options.forEach { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedOptionId = opt.id }
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedOptionId == opt.id,
                            onClick = { selectedOptionId = opt.id }
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = opt.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (poll.allowComments) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { if (it.length <= 300) commentText = it },
                        label = { Text("Komentar / Masukan (Opsional)") },
                        placeholder = { Text("Tulis alasan atau saran...") },
                        maxLines = 3,
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("poll_comment_input")
                    )
                }
            }
        },
        confirmButton = {
            val chosen = poll.options.firstOrNull { it.id == selectedOptionId }
            Button(
                onClick = {
                    if (chosen != null) onSubmit(chosen, commentText)
                },
                enabled = !isBusy && chosen != null,
                modifier = Modifier.testTag("submit_vote_button")
            ) {
                Text(
                    when {
                        isBusy && isEditing -> "Menyimpan..."
                        isBusy -> "Mengirim..."
                        isEditing -> "Simpan Perubahan"
                        else -> "Kirim Suara"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PollVotersBottomSheet(
    poll: Poll,
    myVote: PollVote?,
    votesState: UiState<List<PollVote>>,
    currentUid: String,
    canDeleteVotes: Boolean,
    isBusy: Boolean,
    onOpenVote: () -> Unit,
    onDeleteVote: (PollVote) -> Unit,
    onDismiss: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    var voteToDelete by remember { mutableStateOf<PollVote?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Detail Polling & Pemilih",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (poll.active) {
                    Button(
                        onClick = onOpenVote,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(if (myVote != null) "Ubah Suara" else "Beri Suara")
                    }
                }
            }
            Text(
                text = poll.question,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            if (poll.description.isNotBlank()) {
                Text(
                    text = poll.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${poll.totalVotes} suara terkumpul • Dibuat oleh ${poll.createdByName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (votesState) {
                UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    EmptyStateCard(
                        icon = Icons.Filled.Group,
                        title = "Gagal Memuat Pemilih",
                        subtitle = votesState.message
                    )
                }
                is UiState.Success -> {
                    val votes = votesState.data
                    if (votes.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.ChatBubbleOutline,
                            title = "Belum Ada Suara Masuk",
                            subtitle = "Jadilah anggota pertama yang memberikan suara dan komentar."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(360.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(votes, key = { it.id }) { vote ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shadowElevation = bamperColors.cardShadowElevation,
                                    border = BorderStroke(
                                        1.dp,
                                        if (vote.uid == currentUid) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (vote.uid == currentUid) "${vote.voterName} (Anda)" else vote.voterName,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "@${vote.voterUsername}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                RoleBadgeChip(role = vote.parsedRole)
                                                if (canDeleteVotes) {
                                                    IconButton(
                                                        onClick = { voteToDelete = vote },
                                                        enabled = !isBusy,
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("delete_vote_button_${vote.uid}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.DeleteOutline,
                                                            contentDescription = "Hapus jawaban ${vote.voterName}",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Memilih: ${vote.optionLabel}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (vote.commentText.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = "\"${vote.commentText}\"",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(10.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = formatDateTime(vote.votedAt?.toDate()?.time ?: 0L),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (vote.uid == currentUid && poll.active) {
                                                TextButton(
                                                    onClick = onOpenVote,
                                                    modifier = Modifier.testTag("edit_my_vote_inline_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Edit,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Ubah Jawaban", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    voteToDelete?.let { targetVote ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) voteToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Hapus Jawaban Pemilih?") },
            text = {
                Text(
                    "Jawaban @${targetVote.voterUsername} (${targetVote.optionLabel}) beserta komentarnya akan dihapus dari polling ini dan total suara otomatis disesuaikan."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteVote(targetVote)
                        voteToDelete = null
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_vote_button")
                ) {
                    Text(if (isBusy) "Menghapus..." else "Hapus Jawaban")
                }
            },
            dismissButton = {
                TextButton(onClick = { voteToDelete = null }, enabled = !isBusy) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun CreatePollDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (question: String, description: String, options: List<String>, allowComments: Boolean) -> Unit
) {
    var question by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var allowComments by rememberSaveable { mutableStateOf(true) }
    val optionInputs = remember { mutableStateListOf("Setuju", "Tidak Setuju", "") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Polling Terbuka") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it; localError = null },
                    label = { Text("Pertanyaan Polling") },
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poll_question_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Keterangan (Opsional)") },
                    maxLines = 2,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pilihan Jawaban (2–5)", style = MaterialTheme.typography.labelLarge)
                optionInputs.forEachIndexed { idx, value ->
                    OutlinedTextField(
                        value = value,
                        onValueChange = {
                            optionInputs[idx] = it
                            localError = null
                        },
                        label = { Text("Opsi ${idx + 1}") },
                        singleLine = true,
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (optionInputs.size < 5) {
                    TextButton(onClick = { optionInputs.add("") }) {
                        Text("+ Tambah Opsi")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Izinkan komentar pemilih", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = allowComments, onCheckedChange = { allowComments = it })
                }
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
                    val cleanOpts = optionInputs.map { it.trim() }.filter { it.isNotBlank() }
                    when {
                        question.trim().length < 5 -> localError = "Pertanyaan minimal 5 karakter."
                        cleanOpts.size < 2 -> localError = "Minimal harus ada 2 opsi jawaban."
                        else -> onCreate(question.trim(), description.trim(), cleanOpts, allowComments)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_poll_button")
            ) {
                Text(if (isBusy) "Mempublikasikan..." else "Publikasikan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
private fun DeletePollConfirmationDialog(
    poll: Poll,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Hapus Polling Permanen?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = poll.question,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Polling beserta seluruh ${poll.totalVotes} suara, komentar pemilih, dan notifikasinya akan dihapus permanen. Tindakan ini tidak dapat dibatalkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_poll_button")
            ) {
                Text(if (isBusy) "Menghapus..." else "Hapus Permanen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Batal")
            }
        }
    )
}
