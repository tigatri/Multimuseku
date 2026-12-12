package com.museai.container.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.museai.container.ChatGroup
import com.museai.container.GroupChatEngine
import com.museai.container.GroupChatMessage
import com.museai.container.GroupMessageStatus
import com.museai.container.GroupSenderType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Halaman Grup Chat: daftar grup + ruang obrolan grup.
 * Satu pesan dikirim ke muse.ai semua akun anggota (atau yang disebut
 * dengan @nama), balasan tiap akun tampil di linimasa yang sama.
 */
@Composable
fun GroupChatPage(
    accounts: List<MuseAccount>,
    groups: List<ChatGroup>,
    messagesByGroup: Map<String, List<GroupChatMessage>>,
    runningGroupIds: Set<String>,
    memberPhases: Map<String, GroupChatEngine.MemberPhase>,
    onCreateGroup: (String, List<String>) -> Unit,
    onUpdateGroup: (ChatGroup, String, List<String>) -> Unit,
    onDeleteGroup: (ChatGroup) -> Unit,
    onSendMessage: (ChatGroup, String) -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    modifier: Modifier = Modifier,
    onSettingsClick: (() -> Unit)? = null
) {
    var openGroupId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingGroup by remember { mutableStateOf<ChatGroup?>(null) }
    var editingMembersGroup by remember { mutableStateOf<ChatGroup?>(null) }
    var deletingGroup by remember { mutableStateOf<ChatGroup?>(null) }

    val openGroup = groups.firstOrNull { it.id == openGroupId }

    if (openGroup != null) {
        GroupChatRoom(
            group = openGroup,
            accounts = accounts,
            messages = messagesByGroup[openGroup.id].orEmpty(),
            isRunning = openGroup.id in runningGroupIds,
            memberPhases = memberPhases,
            onBack = { openGroupId = null },
            onEditMembers = { editingMembersGroup = openGroup },
            onRenameGroup = { renamingGroup = openGroup },
            onDeleteGroup = { deletingGroup = openGroup },
            onSendMessage = { text -> onSendMessage(openGroup, text) },
            onOpenAccount = onOpenAccount,
            modifier = modifier
        )
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "group_header", contentType = "header") {
                LightPageHeader(
                    title = "Grup Chat",
                    onRefresh = {},
                    onAddClick = { showCreateDialog = true },
                    onSettingsClick = onSettingsClick
                )
            }
            item(key = "group_hint", contentType = "hint") {
                Text(
                    text = "Satu pesan dikirim ke semua akun anggota grup, " +
                        "balasan tiap akun tampil di sini. Sebut @nama akun " +
                        "untuk mengarahkan pesan ke anggota tertentu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            if (groups.isEmpty()) {
                item(key = "group_empty", contentType = "empty") {
                    Box(
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = androidx.compose.animation.core.tween(250),
                            placementSpec = androidx.compose.animation.core.tween(320),
                            fadeOutSpec = androidx.compose.animation.core.tween(280)
                        )
                        .padding(horizontal = 14.dp)
                ) {
                        EditorialCard(
                            shape = RoundedCornerShape(12.dp),
                            containerColor = MuseColors.SurfaceWhite,
                            borderColor = MuseColors.BorderSubtle
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MuseColors.TextMuted,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Belum ada grup",
                                    style = MaterialTheme.typography.titleMedium
                                        .copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.TextPrimary
                                )
                                Text(
                                    text = "Buat grup dan pilih akun anggotanya untuk mulai.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MuseColors.TextSecondary
                                )
                                Button(
                                    onClick = { showCreateDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MuseColors.Accent,
                                        contentColor = MuseColors.InkOnAccent
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Buat Grup")
                                }
                            }
                        }
                    }
                }
            }
            items(groups, key = { it.id }, contentType = { "group" }) { group ->
                val members = accounts.filter { it.id in group.memberAccountIds }
                val lastMessage = messagesByGroup[group.id]?.lastOrNull()
                Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                    EditorialCard(
                        shape = RoundedCornerShape(12.dp),
                        containerColor = MuseColors.SurfaceWhite,
                        borderColor = MuseColors.BorderSubtle
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openGroupId = group.id }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MuseColors.AccentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MuseColors.AccentText,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.titleMedium
                                        .copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (members.isEmpty()) {
                                        "Tidak ada anggota (akun terhapus)"
                                    } else {
                                        members.joinToString(", ") { it.label }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MuseColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (lastMessage != null) {
                                    Text(
                                        text = lastMessage.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MuseColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (group.id in runningGroupIds) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = MuseColors.Accent
                                )
                            }
                            IconButton(onClick = { renamingGroup = group }) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Ganti nama grup",
                                    tint = MuseColors.TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { deletingGroup = group }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus grup",
                                    tint = MuseColors.StatusDanger,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        GroupEditorDialog(
            title = "Buat Grup Chat",
            initialName = "",
            accounts = accounts,
            initialMemberIds = emptySet(),
            confirmLabel = "Buat",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, memberIds ->
                showCreateDialog = false
                onCreateGroup(name, memberIds)
            }
        )
    }

    renamingGroup?.let { group ->
        GroupEditorDialog(
            title = "Ubah nama grup",
            initialName = group.name,
            accounts = accounts,
            initialMemberIds = group.memberAccountIds.toSet(),
            confirmLabel = "Simpan",
            showMembers = false,
            onDismiss = { renamingGroup = null },
            onConfirm = { name, memberIds ->
                renamingGroup = null
                onUpdateGroup(group, name, memberIds)
            }
        )
    }

    editingMembersGroup?.let { group ->
        GroupEditorDialog(
            title = "Edit anggota",
            initialName = group.name,
            accounts = accounts,
            initialMemberIds = group.memberAccountIds.toSet(),
            confirmLabel = "Simpan",
            showNameField = false,
            onDismiss = { editingMembersGroup = null },
            onConfirm = { name, memberIds ->
                editingMembersGroup = null
                onUpdateGroup(group, name, memberIds)
            }
        )
    }

    deletingGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { deletingGroup = null },
            title = { Text("Hapus grup \"${group.name}\"?") },
            text = { Text("Grup dan riwayat obrolannya akan dihapus dari aplikasi ini.") },
            confirmButton = {
                TextButton(onClick = {
                    deletingGroup = null
                    if (openGroupId == group.id) openGroupId = null
                    onDeleteGroup(group)
                }) { Text("Hapus", color = MuseColors.StatusDanger) }
            },
            dismissButton = {
                TextButton(onClick = { deletingGroup = null }) { Text("Batal") }
            },
            containerColor = MuseColors.SurfaceWhite,
            titleContentColor = MuseColors.TextPrimary,
            textContentColor = MuseColors.TextSecondary
        )
    }
}

@Composable
private fun GroupEditorDialog(
    title: String,
    initialName: String,
    accounts: List<MuseAccount>,
    initialMemberIds: Set<String>,
    confirmLabel: String,
    showNameField: Boolean = true,
    showMembers: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedIds by remember { mutableStateOf(initialMemberIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showNameField) OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama grup") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MuseColors.TextPrimary,
                        unfocusedTextColor = MuseColors.TextPrimary,
                        focusedBorderColor = MuseColors.Accent,
                        unfocusedBorderColor = MuseColors.BorderStrong,
                        focusedLabelColor = MuseColors.AccentText,
                        unfocusedLabelColor = MuseColors.TextMuted
                    )
                )
                if (showMembers) {
                    Text(
                        text = "Pilih akun anggota",
                        style = MaterialTheme.typography.labelLarge
                            .copy(fontWeight = FontWeight.Bold),
                        color = MuseColors.TextPrimary
                    )
                    if (accounts.isEmpty()) {
                        Text(
                            text = "Belum ada akun. Tambahkan akun dulu di tab Akun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary
                        )
                    }
                    accounts.forEach { account ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedIds = if (account.id in selectedIds) {
                                        selectedIds - account.id
                                    } else {
                                        selectedIds + account.id
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = account.id in selectedIds,
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) {
                                        selectedIds + account.id
                                    } else {
                                        selectedIds - account.id
                                    }
                                }
                            )
                            AccountInitialAvatar(account = account, size = 30.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = account.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MuseColors.TextPrimary
                            )
                        }
                    }
                    if (selectedIds.isEmpty() && accounts.isNotEmpty()) {
                        Text(
                            text = "Pilih minimal satu anggota untuk grup ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.StatusDangerText
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), selectedIds.toList()) },
                enabled = name.isNotBlank() && (!showMembers || selectedIds.isNotEmpty())
            ) { Text(confirmLabel, color = MuseColors.AccentText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        containerColor = MuseColors.SurfaceWhite,
        titleContentColor = MuseColors.TextPrimary,
        textContentColor = MuseColors.TextSecondary
    )
}

@Composable
private fun GroupChatRoom(
    group: ChatGroup,
    accounts: List<MuseAccount>,
    messages: List<GroupChatMessage>,
    isRunning: Boolean,
    memberPhases: Map<String, GroupChatEngine.MemberPhase>,
    onBack: () -> Unit,
    onEditMembers: () -> Unit,
    onRenameGroup: () -> Unit,
    onDeleteGroup: () -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    val members = remember(accounts, group) {
        accounts.filter { it.id in group.memberAccountIds }
    }
    var input by remember(group.id) { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isRunning) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Kepala ruang grup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali ke daftar grup",
                    tint = MuseColors.TextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium
                        .copy(fontWeight = FontWeight.Bold),
                    color = MuseColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (members.isEmpty()) {
                        "Tidak ada anggota"
                    } else {
                        members.joinToString(", ") { it.label }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isRunning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MuseColors.Accent
                )
            }
            var roomMenuExpanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { roomMenuExpanded = true }) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "Menu grup",
                        tint = MuseColors.TextPrimary
                    )
                }
                DropdownMenu(
                    expanded = roomMenuExpanded,
                    onDismissRequest = { roomMenuExpanded = false },
                    containerColor = MuseColors.SurfaceWhite
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit anggota", color = MuseColors.TextPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = MuseColors.Accent
                            )
                        },
                        onClick = {
                            roomMenuExpanded = false
                            onEditMembers()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Ubah nama grup", color = MuseColors.TextPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = MuseColors.Accent
                            )
                        },
                        onClick = {
                            roomMenuExpanded = false
                            onRenameGroup()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus grup", color = MuseColors.StatusDangerText) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MuseColors.StatusDanger
                            )
                        },
                        onClick = {
                            roomMenuExpanded = false
                            onDeleteGroup()
                        }
                    )
                }
            }
        }

        // Chip anggota: ketuk untuk membuka sesi, status ronde tampil di sini
        if (members.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                members.forEach { member ->
                    val phase = memberPhases["${group.id}:${member.id}"]
                    Surface(
                        onClick = { onOpenAccount(member) },
                        shape = RoundedCornerShape(50),
                        color = MuseColors.SurfaceWhite,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, MuseColors.BorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccountInitialAvatar(account = member, size = 22.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = member.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MuseColors.TextPrimary
                            )
                            if (phase != null && phase != GroupChatEngine.MemberPhase.DONE) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when (phase) {
                                        GroupChatEngine.MemberPhase.SENDING -> "mengirim…"
                                        GroupChatEngine.MemberPhase.WAITING -> "menunggu balasan…"
                                        GroupChatEngine.MemberPhase.FAILED -> "gagal"
                                        GroupChatEngine.MemberPhase.TIMEOUT -> "tanpa balasan"
                                        GroupChatEngine.MemberPhase.DONE -> ""
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (phase == GroupChatEngine.MemberPhase.FAILED ||
                                        phase == GroupChatEngine.MemberPhase.TIMEOUT
                                    ) {
                                        MuseColors.StatusDangerText
                                    } else {
                                        MuseColors.TextMuted
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Linimasa pesan
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item(key = "room_empty") {
                    Text(
                        text = "Belum ada pesan. Tulis pesan di bawah untuk " +
                            "mengirim ke semua anggota grup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextMuted,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
            items(messages, key = { it.id }) { message ->
                GroupMessageBubble(
                    message = message,
                    account = accounts.firstOrNull { it.id == message.accountId },
                    onOpenAccount = onOpenAccount
                )
            }
        }

        // Chip sebutan @anggota
        if (members.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                members.forEach { member ->
                    Surface(
                        onClick = {
                            val mention = "@${member.label} "
                            if (!input.contains(mention.trim())) {
                                input = if (input.isBlank()) mention else "$input $mention"
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = MuseColors.AccentSoft,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, MuseColors.AccentBorder
                        )
                    ) {
                        Text(
                            text = "@${member.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MuseColors.AccentText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Kotak tulis + kirim (di atas bilah navigasi bawah)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = {
                    Text(
                        if (isRunning) "Menunggu balasan anggota…" else "Tulis pesan ke grup…",
                        color = MuseColors.TextMuted
                    )
                },
                enabled = !isRunning && members.isNotEmpty(),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MuseColors.TextPrimary,
                    unfocusedTextColor = MuseColors.TextPrimary,
                    disabledTextColor = MuseColors.TextMuted,
                    focusedBorderColor = MuseColors.Accent,
                    unfocusedBorderColor = MuseColors.BorderStrong,
                    focusedContainerColor = MuseColors.SurfaceWhite,
                    unfocusedContainerColor = MuseColors.SurfaceWhite,
                    disabledContainerColor = MuseColors.SurfaceSoft
                )
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = {
                    val text = input.trim()
                    if (text.isNotEmpty() && !isRunning) {
                        input = ""
                        onSendMessage(text)
                    }
                },
                shape = CircleShape,
                color = if (input.isNotBlank() && !isRunning) {
                    MuseColors.Accent
                } else {
                    MuseColors.SurfaceMuted
                },
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Kirim ke grup",
                        tint = if (input.isNotBlank() && !isRunning) {
                            MuseColors.InkOnAccent
                        } else {
                            MuseColors.TextMuted
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupMessageBubble(
    message: GroupChatMessage,
    account: MuseAccount?,
    onOpenAccount: (MuseAccount) -> Unit
) {
    val timeText = remember(message.timestampEpochMs) {
        SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(message.timestampEpochMs))
    }
    when (message.senderType) {
        GroupSenderType.USER -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 14.dp, topEnd = 14.dp,
                                    bottomStart = 14.dp, bottomEnd = 4.dp
                                )
                            )
                            .background(MuseColors.Accent)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MuseColors.InkOnAccent
                        )
                    }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MuseColors.TextMuted,
                        modifier = Modifier.padding(top = 2.dp, end = 4.dp)
                    )
                }
            }
        }

        GroupSenderType.ACCOUNT, GroupSenderType.SYSTEM -> {
            val isError = message.status == GroupMessageStatus.FAILED ||
                message.status == GroupMessageStatus.TIMEOUT
            Row(modifier = Modifier.fillMaxWidth()) {
                if (account != null) {
                    AccountInitialAvatar(account = account, size = 34.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MuseColors.SurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MuseColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = account?.label ?: "Akun terhapus",
                        style = MaterialTheme.typography.labelMedium
                            .copy(fontWeight = FontWeight.Bold),
                        color = MuseColors.TextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 4.dp, topEnd = 14.dp,
                                    bottomStart = 14.dp, bottomEnd = 14.dp
                                )
                            )
                            .background(
                                if (isError) MuseColors.StatusDangerBg
                                else MuseColors.SurfaceWhite
                            )
                            .border(
                                1.dp,
                                if (isError) MuseColors.StatusDangerBg
                                else MuseColors.BorderSubtle,
                                RoundedCornerShape(
                                    topStart = 4.dp, topEnd = 14.dp,
                                    bottomStart = 14.dp, bottomEnd = 14.dp
                                )
                            )
                            .then(
                                if (account != null) {
                                    Modifier.clickable { onOpenAccount(account) }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isError) {
                                MuseColors.StatusDangerText
                            } else {
                                MuseColors.TextPrimary
                            }
                        )
                    }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MuseColors.TextMuted,
                        modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountInitialAvatar(account: MuseAccount, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(account.accentColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = account.initials,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.38f).sp
            ),
            color = MuseColors.InkOnAccent
        )
    }
}
