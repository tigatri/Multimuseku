package com.museai.container.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.museai.container.AppUpdateInfo
import com.museai.container.ChatGroup
import com.museai.container.GroupChatEngine
import com.museai.container.GroupChatMessage
import com.museai.container.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Hormati pengaturan "kurangi animasi" sistem (skala animator 0). */
@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountSwitcherScreen(
    accounts: List<MuseAccount>,
    selectedHomeTab: HomeTab,
    selectedFilter: AccountFilter,
    telemetry: HomeTelemetry,
    dailyActivity: List<DailyActivityPoint>,
    warmAccountIds: Set<String>,
    cookieAccountIds: Set<String>,
    onHomeTabSelected: (HomeTab) -> Unit,
    onFilterSelected: (AccountFilter) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onRenameAccount: (MuseAccount, String) -> Unit,
    onPickAvatarPhoto: (MuseAccount) -> Unit,
    onUpdateAvatarStyle: (MuseAccount, String, String, Boolean) -> Unit,
    onResetSession: (MuseAccount) -> Unit,
    onDeleteAccount: (MuseAccount) -> Unit,
    onDeleteAccounts: (List<MuseAccount>) -> Unit = {},
    onCloseWarmTab: (MuseAccount) -> Unit,
    onCloseAllWarmTabs: () -> Unit,
    onSyncAccountQuota: (MuseAccount) -> Unit,
    installedVersion: String = "1.8.0",
    availableUpdate: AppUpdateInfo? = null,
    showUpdateDialog: Boolean = false,
    isCheckingUpdate: Boolean = false,
    updateStatusMessage: String? = null,
    isDownloadingUpdate: Boolean = false,
    downloadProgress: Int = 0,
    downloadError: String? = null,
    hasDownloadedApk: Boolean = false,
    cardSoundEnabled: Boolean = true,
    backgroundMonitorEnabled: Boolean = true,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onCheckUpdateClick: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onDismissUpdateDialog: () -> Unit = {},
    onStartUpdateDownload: () -> Unit = {},
    onToggleCardSound: (Boolean) -> Unit = {},
    onToggleBackgroundMonitor: (Boolean) -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit = {},
    groups: List<ChatGroup> = emptyList(),
    groupMessages: Map<String, List<GroupChatMessage>> = emptyMap(),
    runningGroupIds: Set<String> = emptySet(),
    groupMemberPhases: Map<String, GroupChatEngine.MemberPhase> = emptyMap(),
    onCreateGroup: (String, List<String>) -> Unit = { _, _ -> },
    onUpdateGroup: (ChatGroup, String, List<String>) -> Unit = { _, _, _ -> },
    onDeleteGroup: (ChatGroup) -> Unit = {},
    onSendGroupMessage: (ChatGroup, String, GroupChatEngine.GroupAttachment?) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    var inspectingAccountId by remember { mutableStateOf<String?>(null) }
    var renamingAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var avatarEditingAccountId by remember { mutableStateOf<String?>(null) }
    var resettingAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var deletingAccount by remember { mutableStateOf<MuseAccount?>(null) }
    var bulkDeletingAccounts by remember { mutableStateOf<List<MuseAccount>>(emptyList()) }

    val inspectingAccount = remember(accounts, inspectingAccountId) {
        accounts.firstOrNull { it.id == inspectingAccountId }
    }
    val avatarEditingAccount = remember(accounts, avatarEditingAccountId) {
        accounts.firstOrNull { it.id == avatarEditingAccountId }
    }

    // Pencarian akun bersama: kolom cari di drawer tablet dan di halaman Akun.
    var accountSearchQuery by rememberSaveable { mutableStateOf("") }
    // Drawer tablet: pilihan sembunyi diingat antar sesi.
    val drawerPrefs = androidx.compose.ui.platform.LocalContext.current
        .getSharedPreferences("muse_app_prefs", android.content.Context.MODE_PRIVATE)
    var drawerCollapsed by rememberSaveable {
        mutableStateOf(drawerPrefs.getBoolean("drawer_collapsed", false))
    }
    // Kapsul ponsel mengecil saat konten digeser ke bawah.
    var navMinimized by remember { mutableStateOf(false) }
    var lastScrollAtMs by remember { mutableStateOf(0L) }
    val reducedMotionNav = rememberReducedMotion()
    val navScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!reducedMotionNav) {
                    when {
                        available.y < -6f -> {
                            navMinimized = true
                            lastScrollAtMs = System.currentTimeMillis()
                        }
                        available.y > 6f -> navMinimized = false
                    }
                }
                return Offset.Zero
            }
        }
    }
    // Membesar lagi saat geseran berhenti.
    LaunchedEffect(navMinimized, lastScrollAtMs) {
        if (navMinimized) {
            delay(2600)
            if (System.currentTimeMillis() - lastScrollAtMs >= 2500) navMinimized = false
        }
    }
    // Layer latar untuk blur kaca kapsul/drawer (permukaan kecil saja).
    val backdropLayer: GraphicsLayer = rememberGraphicsLayer()

    MonitorCanvasBackground(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // Tata letak desktop otomatis di tablet/layar lebar.
            val isTablet = maxWidth >= 600.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (isTablet) {
                    TabletGlassDrawer(
                        selectedTab = selectedHomeTab,
                        totalUnread = accounts.sumOf { it.unreadCount },
                        hasUpdateAvailable = availableUpdate != null,
                        accountCount = accounts.size,
                        activeCount = accounts.count { it.status == AccountStatus.ACTIVE },
                        collapsed = drawerCollapsed,
                        reducedMotion = reducedMotionNav,
                        searchQuery = accountSearchQuery,
                        backdropLayer = backdropLayer,
                        onSearchQueryChange = {
                            accountSearchQuery = it
                            if (selectedHomeTab != HomeTab.ACCOUNTS) {
                                onHomeTabSelected(HomeTab.ACCOUNTS)
                            }
                        },
                        onTabSelected = onHomeTabSelected,
                        onAddClick = onAddAccountClick,
                        onToggleCollapsed = {
                            drawerCollapsed = !drawerCollapsed
                            drawerPrefs.edit()
                                .putBoolean("drawer_collapsed", drawerCollapsed).apply()
                        }
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .nestedScroll(navScrollConnection)
                        .drawWithContent {
                            backdropLayer.record { this@drawWithContent.drawContent() }
                            drawContent()
                        }
                ) {
            val reducedMotion = rememberReducedMotion()
            val tabAnimMs = if (reducedMotion) 0 else 250
            AnimatedContent(
                targetState = selectedHomeTab,
                transitionSpec = {
                    val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    (slideInHorizontally(tween(tabAnimMs)) { it / 14 * dir } +
                        fadeIn(tween(tabAnimMs))) togetherWith
                        (slideOutHorizontally(tween(tabAnimMs)) { -it / 14 * dir } +
                            fadeOut(tween(tabAnimMs)))
                },
                label = "home_tab_transition"
            ) { tab ->
                when (tab) {
                    HomeTab.ACCOUNTS -> AccountsPage(
                        isTablet = isTablet,
                        accounts = accounts,
                        selectedFilter = selectedFilter,
                        telemetry = telemetry,
                        warmAccountIds = warmAccountIds,
                        availableUpdate = availableUpdate,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onFilterSelected = onFilterSelected,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onInspectAccount = { inspectingAccountId = it.id },
                        onOpenAccount = onOpenAccount,
                        onAddAccountClick = onAddAccountClick,
                        onEditAvatar = { avatarEditingAccountId = it.id },
                        onRenameRequest = { renamingAccount = it },
                        onResetRequest = { resettingAccount = it },
                        onDeleteRequest = { deletingAccount = it },
                        onBulkDeleteRequest = { bulkDeletingAccounts = it },
                        searchQuery = accountSearchQuery,
                        onSearchQueryChange = { accountSearchQuery = it },
                        onSettingsClick = if (isTablet) null else {
                            { onHomeTabSelected(HomeTab.SETTINGS) }
                        },
                        hasUpdateAvailable = availableUpdate != null
                    )

                    HomeTab.GROUPS -> GroupChatPage(
                        accounts = accounts,
                        groups = groups,
                        messagesByGroup = groupMessages,
                        runningGroupIds = runningGroupIds,
                        memberPhases = groupMemberPhases,
                        onCreateGroup = onCreateGroup,
                        onUpdateGroup = onUpdateGroup,
                        onDeleteGroup = onDeleteGroup,
                        onSendMessage = onSendGroupMessage,
                        onOpenAccount = onOpenAccount,
                        onSettingsClick = if (isTablet) null else {
                            { onHomeTabSelected(HomeTab.SETTINGS) }
                        }
                    )

                    HomeTab.MONITOR -> MonitorTabsPage(
                        accounts = accounts,
                        telemetry = telemetry,
                        dailyActivity = dailyActivity,
                        warmAccountIds = warmAccountIds,
                        cookieAccountIds = cookieAccountIds,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onAddAccountClick = onAddAccountClick,
                        onOpenAccount = onOpenAccount,
                        onSyncAccountQuota = onSyncAccountQuota,
                        onCloseWarmTab = onCloseWarmTab,
                        onCloseAllWarmTabs = onCloseAllWarmTabs,
                        onResetSession = { resettingAccount = it },
                        onSettingsClick = if (isTablet) null else {
                            { onHomeTabSelected(HomeTab.SETTINGS) }
                        }
                    )

                    HomeTab.SETTINGS -> SettingsPage(
                        installedVersion = installedVersion,
                        availableUpdate = availableUpdate,
                        isCheckingUpdate = isCheckingUpdate,
                        updateStatusMessage = updateStatusMessage,
                        cardSoundEnabled = cardSoundEnabled,
                        backgroundMonitorEnabled = backgroundMonitorEnabled,
                        themeMode = themeMode,
                        warmCount = warmAccountIds.size,
                        profileStorageBytes = telemetry.profileStorageBytes,
                        onCheckUpdateClick = onCheckUpdateClick,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onToggleCardSound = onToggleCardSound,
                        onToggleBackgroundMonitor = onToggleBackgroundMonitor,
                        onThemeModeChange = onThemeModeChange,
                        onCloseAllWarmTabs = onCloseAllWarmTabs
                    )
                }
            }

            if (!isTablet) {
                val totalUnread = remember(accounts) { accounts.sumOf { it.unreadCount } }
                GlassCapsuleNav(
                    selectedTab = selectedHomeTab,
                    totalUnread = totalUnread,
                    minimized = navMinimized,
                    reducedMotion = reducedMotionNav,
                    backdropLayer = backdropLayer,
                    onTabSelected = {
                        navMinimized = false
                        onHomeTabSelected(it)
                    },
                    onAddClick = onAddAccountClick,
                    onExpand = { navMinimized = false },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
                }
            }
        }
    }

    inspectingAccount?.let { target ->
        AccountTokenPopupDialog(
            account = target,
            isWarmInRam = target.id in warmAccountIds,
            hasSavedCookie = target.id in cookieAccountIds,
            onDismiss = { inspectingAccountId = null },
            onEnterAccount = {
                inspectingAccountId = null
                onOpenAccount(target)
            },
            onEditAvatar = {
                inspectingAccountId = null
                avatarEditingAccountId = target.id
            },
            onRename = {
                inspectingAccountId = null
                renamingAccount = target
            },
            onReset = {
                inspectingAccountId = null
                resettingAccount = target
            },
            onDelete = {
                inspectingAccountId = null
                deletingAccount = target
            }
        )
    }

    avatarEditingAccount?.let { target ->
        ChangeAvatarSheet(
            account = target,
            onDismiss = { avatarEditingAccountId = null },
            onPickFromGallery = { onPickAvatarPhoto(target) },
            onSaveStyle = { accentId, iconId, clearPhoto ->
                onUpdateAvatarStyle(target, accentId, iconId, clearPhoto)
                avatarEditingAccountId = null
            }
        )
    }

    renamingAccount?.let { target ->
        RenameAccountDialog(
            account = target,
            onDismiss = { renamingAccount = null },
            onConfirm = { newLabel ->
                onRenameAccount(target, newLabel)
                renamingAccount = null
            }
        )
    }

    resettingAccount?.let { target ->
        ConfirmActionDialog(
            title = "Reset Sesi Akun?",
            message = "Cookie dan data lokal untuk \"${target.label}\" akan dibersihkan. Anda perlu login ulang ke muse.ai pada profil ini.",
            confirmLabel = "Reset Sesi",
            isDestructive = true,
            onDismiss = { resettingAccount = null },
            onConfirm = {
                onResetSession(target)
                resettingAccount = null
            }
        )
    }

    deletingAccount?.let { target ->
        ConfirmActionDialog(
            title = "Hapus Profil Akun?",
            message = "Profil \"${target.label}\" beserta seluruh data sesinya akan dihapus permanen dari perangkat ini.",
            confirmLabel = "Hapus",
            isDestructive = true,
            onDismiss = { deletingAccount = null },
            onConfirm = {
                onDeleteAccount(target)
                deletingAccount = null
            }
        )
    }

    if (bulkDeletingAccounts.isNotEmpty()) {
        val targets = bulkDeletingAccounts
        ConfirmActionDialog(
            title = "Hapus ${targets.size} Akun?",
            message = "Akun " + targets.joinToString(", ") { "\"${it.label}\"" } +
                " beserta seluruh data sesi/loginnya akan dihapus permanen dari perangkat ini, " +
                "termasuk dari keanggotaan grup chat.",
            confirmLabel = "Hapus ${targets.size} Akun",
            isDestructive = true,
            onDismiss = { bulkDeletingAccounts = emptyList() },
            onConfirm = {
                onDeleteAccounts(targets)
                bulkDeletingAccounts = emptyList()
            }
        )
    }

    if (showUpdateDialog && availableUpdate != null) {
        AppUpdateDialog(
            installedVersion = installedVersion,
            updateInfo = availableUpdate,
            isDownloading = isDownloadingUpdate,
            downloadProgress = downloadProgress,
            downloadError = downloadError,
            hasDownloadedApk = hasDownloadedApk,
            onDismiss = onDismissUpdateDialog,
            onDownloadOrInstall = onStartUpdateDownload
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountsPage(
    isTablet: Boolean = false,
    accounts: List<MuseAccount>,
    selectedFilter: AccountFilter,
    telemetry: HomeTelemetry,
    warmAccountIds: Set<String>,
    availableUpdate: AppUpdateInfo?,
    onOpenUpdateDialog: () -> Unit,
    onFilterSelected: (AccountFilter) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onInspectAccount: (MuseAccount) -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onEditAvatar: (MuseAccount) -> Unit,
    onRenameRequest: (MuseAccount) -> Unit = {},
    onResetRequest: (MuseAccount) -> Unit = {},
    onDeleteRequest: (MuseAccount) -> Unit = {},
    onBulkDeleteRequest: (List<MuseAccount>) -> Unit = {},
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onSettingsClick: (() -> Unit)? = null,
    hasUpdateAvailable: Boolean = false
) {
    val activeCount = remember(accounts) { accounts.count { it.status == AccountStatus.ACTIVE } }
    val newCount = remember(accounts) { accounts.count { it.status == AccountStatus.NEW } }
    val filteredAccounts = remember(accounts, selectedFilter, searchQuery) {
        val byFilter = when (selectedFilter) {
            AccountFilter.ALL -> accounts
            AccountFilter.ACTIVE -> accounts.filter { it.status == AccountStatus.ACTIVE }
            AccountFilter.NEW -> accounts.filter { it.status == AccountStatus.NEW }
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) byFilter else byFilter.filter {
            it.label.contains(q, ignoreCase = true) ||
                (it.detectedName?.contains(q, ignoreCase = true) == true)
        }
    }

    val haptic = LocalHapticFeedback.current

    // Mode tandai (tekan lama pada daftar akun) untuk hapus banyak akun.
    var selectionMode by remember { mutableStateOf(false) }
    var selectedAccountIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var cardOptionsAccount by remember { mutableStateOf<MuseAccount?>(null) }

    fun exitSelectionMode() {
        selectionMode = false
        selectedAccountIds = emptySet()
    }

    fun toggleAccountSelection(account: MuseAccount) {
        selectedAccountIds = if (account.id in selectedAccountIds) {
            selectedAccountIds - account.id
        } else {
            selectedAccountIds + account.id
        }
    }

    // Akun yang sudah terhapus tidak boleh tetap tertandai.
    LaunchedEffect(accounts) {
        val existingIds = accounts.map { it.id }.toSet()
        if (selectedAccountIds.any { it !in existingIds }) {
            selectedAccountIds = selectedAccountIds.intersect(existingIds)
        }
        if (accounts.isEmpty()) exitSelectionMode()
        if (cardOptionsAccount != null && cardOptionsAccount!!.id !in existingIds) {
            cardOptionsAccount = null
        }
    }

    BackHandler(enabled = selectionMode) { exitSelectionMode() }


    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = if (selectionMode) 176.dp else 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean airy header with large transparent 3-mascot PNG trio
        item(key = "cards_header", contentType = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_lulumuse),
                            contentDescription = "Logo Lulumuse",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, MuseColors.BorderSubtle, RoundedCornerShape(10.dp))
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Lulumuse",
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
                                color = MuseColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val statusLine = when {
                                telemetry.isProbing -> "Memeriksa koneksi muse.ai"
                                telemetry.museOnline == false -> "muse.ai tidak terjangkau"
                                else -> "${accounts.size} sesi \u00B7 $activeCount aktif sekarang"
                            }
                            Text(
                                text = statusLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (telemetry.museOnline == false) MuseColors.StatusDanger else MuseColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onSettingsClick != null) {
                            GlassSettingsButton(
                                hasUpdateAvailable = hasUpdateAvailable,
                                backdropLayer = null,
                                onClick = onSettingsClick
                            )
                        }
                        Surface(
                            onClick = onRefreshTelemetry,
                            shape = CircleShape,
                            color = MuseColors.SurfaceWhite,
                            border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                        ) {
                            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Segarkan telemetri",
                                    tint = MuseColors.TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onAddAccountClick,
                            shape = CircleShape,
                            color = MuseColors.SurfaceWhite,
                            border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                        ) {
                            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Tambah akun",
                                    tint = MuseColors.Accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Update available banner (shown automatically when a newer GitHub Release exists)
        if (availableUpdate != null) {
            item(key = "update_banner", contentType = "update_banner") {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Surface(
                        onClick = onOpenUpdateDialog,
                        shape = RoundedCornerShape(16.dp),
                        color = MuseColors.AccentSoft,
                        border = BorderStroke(1.dp, MuseColors.AccentBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MuseColors.Accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update v${availableUpdate.latestVersion} tersedia",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.AccentText,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Ketuk untuk melihat catatan rilis dan pasang APK terbaru",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MuseColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MuseColors.Accent
                            ) {
                                Text(
                                    text = "Update",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MuseColors.InkOnAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "search_bar", contentType = "search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Cari akun", color = MuseColors.TextMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MuseColors.TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus pencarian",
                                tint = MuseColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MuseColors.SurfaceWhite,
                    unfocusedContainerColor = MuseColors.SurfaceWhite,
                    focusedBorderColor = MuseColors.Accent,
                    unfocusedBorderColor = MuseColors.BorderSubtle,
                    focusedTextColor = MuseColors.TextPrimary,
                    unfocusedTextColor = MuseColors.TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        }

        // Compact filter bar
        item(key = "filter_bar", contentType = "filter") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountFilter.entries.forEach { filter ->
                    val selected = filter == selectedFilter
                    val count = when (filter) {
                        AccountFilter.ALL -> accounts.size
                        AccountFilter.ACTIVE -> activeCount
                        AccountFilter.NEW -> newCount
                    }
                    Surface(
                        onClick = { onFilterSelected(filter) },
                        shape = CircleShape,
                        color = if (selected) MuseColors.InkButtonBg else MuseColors.SurfaceWhite,
                        border = if (selected) null else BorderStroke(1.dp, MuseColors.BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.height(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${filter.label} ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MuseColors.InkOnInkButton else MuseColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (filteredAccounts.isEmpty()) {
            item(key = "empty_state", contentType = "empty_state") {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    EmptyAccountsCard(
                        isFiltered = selectedFilter != AccountFilter.ALL,
                        onAddClick = onAddAccountClick
                    )
                }
            }
        } else {
            if (!selectionMode) {
                item(key = "gradient_deck", contentType = "gradient_deck") {
                    GradientAccountDeck(
                        accounts = filteredAccounts,
                        warmAccountIds = warmAccountIds,
                        onInspectAccount = onInspectAccount,
                        onOpenAccount = onOpenAccount,
                        onLongPressAccount = { account ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            cardOptionsAccount = account
                        },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }

            item(key = "list_label", contentType = "section_label") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Akun (${filteredAccounts.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MuseColors.TextPrimary
                    )
                    Text(
                        text = if (selectionMode) "Ketuk akun untuk menandai" else "Tekan lama untuk pilihan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextMuted
                    )
                }
            }

            val cardColumns = if (isTablet) 2 else 1
            val cardRows = filteredAccounts.chunked(cardColumns)
            items(
                items = cardRows,
                key = { row -> "card_row_" + row.joinToString("_") { it.id } },
                contentType = { "account_card_row" }
            ) { rowAccounts ->
                Row(
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = tween(250),
                            placementSpec = tween(320),
                            fadeOutSpec = tween(280)
                        )
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowAccounts.forEach { account ->
                        val isMarked = account.id in selectedAccountIds
                        val isWarm = account.id in warmAccountIds
                        val tokenLeft = account.usageQuota?.weeklyUsedPercent
                            ?.let { (100 - it).coerceIn(0, 100) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MuseColors.SurfaceWhite,
                            border = BorderStroke(
                                if (isMarked) 1.5.dp else 1.dp,
                                if (isMarked) MuseColors.Accent else MuseColors.BorderSubtle
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .combinedClickable(
                                    onClick = {
                                        if (selectionMode) toggleAccountSelection(account)
                                        else onInspectAccount(account)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (selectionMode) toggleAccountSelection(account)
                                        else cardOptionsAccount = account
                                    }
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                                ) {
                                    AccountAvatar(account = account, size = 40.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = account.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MuseColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (isWarm || account.status == AccountStatus.ACTIVE) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(MuseColors.StatusLive)
                                                )
                                            }
                                            Text(
                                                text = when {
                                                    account.sessionExpired -> "Sesi kedaluwarsa"
                                                    isWarm -> "Aktif sekarang"
                                                    else -> account.lastOpenedText
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (account.sessionExpired) {
                                                    MuseColors.StatusDangerText
                                                } else MuseColors.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (account.unreadCount > 0) {
                                        Text(
                                            text = "${account.unreadCount} belum dibaca",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MuseColors.AccentText
                                        )
                                    }
                                    if (selectionMode) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = if (isMarked) "Ditandai" else "Belum ditandai",
                                            tint = if (isMarked) MuseColors.Accent else MuseColors.TextMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (tokenLeft != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "$tokenLeft%",
                                                style = MaterialTheme.typography.displaySmall.copy(
                                                    fontSize = 30.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = MuseColors.AccentText
                                            )
                                            Text(
                                                text = "token mingguan tersisa",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MuseColors.TextSecondary,
                                                modifier = Modifier.padding(bottom = 4.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(MuseColors.SurfaceMuted)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(tokenLeft / 100f)
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(MuseColors.Accent)
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Kuota belum disinkronkan",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MuseColors.TextMuted
                                    )
                                }
                                if (!selectionMode) {
                                    Surface(
                                        onClick = { onOpenAccount(account) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = MuseColors.Accent,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Buka sesi",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MuseColors.InkOnAccent,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 11.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(cardColumns - rowAccounts.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // Bilah aksi mode tandai: jumlah tertandai, pilih semua, batal, hapus.
    AnimatedVisibility(
        visible = selectionMode,
        enter = slideInVertically(tween(250)) { it } + fadeIn(tween(250)),
        exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(200)),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(horizontal = 16.dp)
            .padding(bottom = 92.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MuseColors.SurfaceWhite,
            border = BorderStroke(1.dp, MuseColors.BorderSubtle),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = { exitSelectionMode() }, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Batal menandai",
                        tint = MuseColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "${selectedAccountIds.size} ditandai",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MuseColors.TextPrimary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (selectedAccountIds.size < filteredAccounts.size) {
                    TextButton(onClick = {
                        selectedAccountIds = filteredAccounts.map { it.id }.toSet()
                    }) {
                        Text("Pilih semua", color = MuseColors.AccentText)
                    }
                }
                val canDelete = selectedAccountIds.isNotEmpty()
                Surface(
                    onClick = {
                        if (canDelete) {
                            onBulkDeleteRequest(
                                accounts.filter { it.id in selectedAccountIds }
                            )
                            exitSelectionMode()
                        }
                    },
                    shape = CircleShape,
                    color = if (canDelete) MuseColors.StatusDanger else MuseColors.SurfaceMuted
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = if (canDelete) MuseColors.InkOnAccent else MuseColors.TextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Hapus akun",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (canDelete) MuseColors.InkOnAccent else MuseColors.TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
    }

    // Pilihan dari tekan lama pada kartu akun.
    cardOptionsAccount?.let { target ->
        AccountOptionsSheet(
            account = target,
            onDismiss = { cardOptionsAccount = null },
            onOpenAccount = {
                cardOptionsAccount = null
                onOpenAccount(target)
            },
            onRename = {
                cardOptionsAccount = null
                onRenameRequest(target)
            },
            onResetSession = {
                cardOptionsAccount = null
                onResetRequest(target)
            },
            onDelete = {
                cardOptionsAccount = null
                onDeleteRequest(target)
            },
            onSelectMultiple = {
                cardOptionsAccount = null
                selectionMode = true
                selectedAccountIds = setOf(target.id)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountOptionsSheet(
    account: MuseAccount,
    onDismiss: () -> Unit,
    onOpenAccount: () -> Unit,
    onRename: () -> Unit,
    onResetSession: () -> Unit,
    onDelete: () -> Unit,
    onSelectMultiple: () -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = account.label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MuseColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "muse.ai",
                style = MaterialTheme.typography.bodySmall,
                color = MuseColors.TextMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            AccountOptionRow(
                icon = Icons.Rounded.NorthEast,
                label = "Buka sesi",
                onClick = onOpenAccount
            )
            AccountOptionRow(
                icon = Icons.Rounded.Edit,
                label = "Ubah nama",
                onClick = onRename
            )
            AccountOptionRow(
                icon = Icons.Rounded.Refresh,
                label = "Reset sesi",
                onClick = onResetSession
            )
            AccountOptionRow(
                icon = Icons.Rounded.Check,
                label = "Pilih beberapa akun",
                onClick = onSelectMultiple
            )
            AccountOptionRow(
                icon = Icons.Rounded.DeleteOutline,
                label = "Hapus akun",
                isDestructive = true,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun AccountOptionRow(
    icon: ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isDestructive) MuseColors.StatusDangerBg else MuseColors.SurfaceSoft,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDestructive) MuseColors.StatusDangerText else MuseColors.Accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isDestructive) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isDestructive) MuseColors.StatusDangerText else MuseColors.TextPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountTokenPopupDialog(
    account: MuseAccount,
    isWarmInRam: Boolean,
    hasSavedCookie: Boolean,
    onDismiss: () -> Unit,
    onEnterAccount: () -> Unit,
    onEditAvatar: () -> Unit,
    onRename: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val quota = account.usageQuota

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(12.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccountAvatar(
                    account = account,
                    size = 48.dp,
                    showLiveDot = isWarmInRam,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onEditAvatar)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MuseColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = account.detectedName?.takeIf { it.isNotBlank() }
                            ?: "${account.openCount}x dibuka • ${formatCompactDuration(account.totalSessionSeconds)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isWarmInRam) {
                        CompactPillTag("RAM Aktif", MuseColors.StatusLiveBg, MuseColors.StatusLiveText)
                    }
                    if (hasSavedCookie) {
                        CompactPillTag("Cookie Login", MuseColors.StatusInfoBg, MuseColors.StatusInfoText)
                    }
                    if (account.unreadCount > 0) {
                        CompactPillTag("${account.unreadCount} pesan", MuseColors.StatusDangerBg, MuseColors.StatusDangerText)
                    }
                    if (account.pendingApprovalsCount > 0) {
                        CompactPillTag("${account.pendingApprovalsCount} approval", MuseColors.AccentSoft, MuseColors.AccentText)
                    }
                    if (account.sessionExpired) {
                        CompactPillTag("Sesi Kedaluwarsa", MuseColors.StatusDangerBg, MuseColors.StatusDangerText)
                    } else if (!account.vmState.isNullOrBlank()) {
                        CompactPillTag("VM ${account.vmState}", MuseColors.SurfaceSoft, MuseColors.TextSecondary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MuseColors.SurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sisa Token",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MuseColors.TextPrimary
                            )
                            if (quota != null && quota.planName.isNotEmpty()) {
                                CompactPillTag(quota.planName, MuseColors.AccentSoft, MuseColors.AccentText)
                            }
                        }

                        if (quota == null) {
                            Text(
                                text = "Kuota belum tersinkron. Masuk ke akun yang sudah login di muse.ai untuk membaca sisa token Weekly & Additional.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MuseColors.TextSecondary
                            )
                        } else {
                            quota.weeklyUsedPercent?.let { usedPct ->
                                val leftPct = (100 - usedPct).coerceIn(0, 100)
                                val barColor = when {
                                    usedPct >= 90 -> MuseColors.StatusDanger
                                    usedPct >= 70 -> Color(0xFFF2994A)
                                    else -> MuseColors.StatusLive
                                }
                                PopupQuotaBar(
                                    label = "Weekly Token",
                                    primaryValue = "Sisa $leftPct% ($usedPct% terpakai)",
                                    subCaption = if (quota.weeklyResetText.isNotEmpty()) "Reset: ${quota.weeklyResetText}" else "",
                                    usedPercent = usedPct,
                                    barColor = barColor
                                )
                            }

                            if (quota.additionalUsedPercent != null || quota.additionalLeftText.isNotEmpty()) {
                                val extraUsed = quota.additionalUsedPercent ?: 0
                                val extraLeftPct = (100 - extraUsed).coerceIn(0, 100)
                                val primaryVal = buildString {
                                    if (quota.additionalLeftText.isNotEmpty()) {
                                        append(quota.additionalLeftText)
                                        if (quota.additionalUsedPercent != null) append(" (sisa $extraLeftPct%)")
                                    } else {
                                        append("Sisa $extraLeftPct% ($extraUsed% terpakai)")
                                    }
                                }
                                PopupQuotaBar(
                                    label = if (quota.additionalPermanent) "Additional • Permanen" else "Additional Token",
                                    primaryValue = primaryVal,
                                    subCaption = "",
                                    usedPercent = extraUsed,
                                    barColor = MuseColors.StatusInfo
                                )
                            }

                            if (quota.syncedAtText.isNotEmpty()) {
                                Text(
                                    text = "Terakhir sinkron: ${quota.syncedAtText}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MuseColors.TextMuted
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MuseColors.BorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PopupMiniAction(
                        icon = Icons.Rounded.PhotoCamera,
                        label = "Avatar",
                        tint = MuseColors.TextPrimary,
                        onClick = onEditAvatar
                    )
                    PopupMiniAction(
                        icon = Icons.Rounded.Edit,
                        label = "Nama",
                        tint = MuseColors.TextPrimary,
                        onClick = onRename
                    )
                    PopupMiniAction(
                        icon = Icons.Rounded.Refresh,
                        label = "Reset",
                        tint = MuseColors.AccentText,
                        onClick = onReset
                    )
                    PopupMiniAction(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Hapus",
                        tint = MuseColors.StatusDanger,
                        onClick = onDelete
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onEnterAccount,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MuseColors.Accent,
                    contentColor = MuseColors.InkOnAccent
                )
            ) {
                Text("Masuk Akun", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.NorthEast,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = MuseColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun PopupQuotaBar(
    label: String,
    primaryValue: String,
    subCaption: String,
    usedPercent: Int,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MuseColors.TextSecondary
            )
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MuseColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MuseColors.SurfaceWhite)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((usedPercent.coerceIn(0, 100) / 100f).coerceAtLeast(if (usedPercent > 0) 0.04f else 0f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
        if (subCaption.isNotEmpty()) {
            Text(
                text = subCaption,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MuseColors.TextMuted
            )
        }
    }
}

@Composable
private fun PopupMiniAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = tint
        )
    }
}

@Composable
internal fun DotMatrixIndicator(
    filledCount: Int,
    totalSlots: Int,
    columns: Int,
    activeColor: Color = MuseColors.Accent,
    modifier: Modifier = Modifier
) {
    val rows = ((totalSlots + columns - 1) / columns).coerceAtLeast(1)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (c in 0 until columns) {
                    val idx = r * columns + c
                    if (idx < totalSlots) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (idx < filledCount) activeColor else MuseColors.SurfaceMuted)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Halaman Monitor dengan dua tab: "Monitor" dan "Sesi & RAM".
 * Isi Sesi & RAM dulunya tombol navigasi bawah tersendiri; sekarang
 * menjadi tab di sini (perubahan navigasi 2026-12-12).
 */
@Composable
private fun MonitorTabsPage(
    accounts: List<MuseAccount>,
    telemetry: HomeTelemetry,
    dailyActivity: List<DailyActivityPoint>,
    warmAccountIds: Set<String>,
    cookieAccountIds: Set<String>,
    onRefreshTelemetry: () -> Unit,
    onAddAccountClick: () -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onSyncAccountQuota: (MuseAccount) -> Unit,
    onCloseWarmTab: (MuseAccount) -> Unit,
    onCloseAllWarmTabs: () -> Unit,
    onResetSession: (MuseAccount) -> Unit,
    onSettingsClick: (() -> Unit)? = null
) {
    var sessionsSelected by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        LightPageHeader(
            title = "Monitor",
            onRefresh = onRefreshTelemetry,
            onAddClick = onAddAccountClick,
            onSettingsClick = onSettingsClick
        )
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MonitorTabChip(
                label = "Monitor",
                selected = !sessionsSelected,
                onClick = { sessionsSelected = false }
            )
            MonitorTabChip(
                label = "Sesi & RAM",
                selected = sessionsSelected,
                onClick = { sessionsSelected = true }
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            val reducedMotion = rememberReducedMotion()
            val tabAnimMs = if (reducedMotion) 0 else 250
            AnimatedContent(
                targetState = sessionsSelected,
                transitionSpec = {
                    val dir = if (targetState) 1 else -1
                    (slideInHorizontally(tween(tabAnimMs)) { it / 14 * dir } +
                        fadeIn(tween(tabAnimMs))) togetherWith
                        (slideOutHorizontally(tween(tabAnimMs)) { -it / 14 * dir } +
                            fadeOut(tween(tabAnimMs)))
                },
                label = "monitor_tab_transition"
            ) { showSessions ->
                if (showSessions) {
                    SessionsPage(
                        accounts = accounts,
                        telemetry = telemetry,
                        warmAccountIds = warmAccountIds,
                        cookieAccountIds = cookieAccountIds,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onAddAccountClick = onAddAccountClick,
                        onOpenAccount = onOpenAccount,
                        onCloseWarmTab = onCloseWarmTab,
                        onCloseAllWarmTabs = onCloseAllWarmTabs,
                        onResetSession = onResetSession,
                        showHeader = false
                    )
                } else {
                    MonitorPage(
                        accounts = accounts,
                        telemetry = telemetry,
                        dailyActivity = dailyActivity,
                        warmAccountIds = warmAccountIds,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onAddAccountClick = onAddAccountClick,
                        onOpenAccount = onOpenAccount,
                        onSyncAccountQuota = onSyncAccountQuota,
                        showHeader = false
                    )
                }
            }
        }
    }
}

@Composable
private fun MonitorTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MuseColors.Accent else MuseColors.SurfaceWhite,
        border = if (selected) null else BorderStroke(1.dp, MuseColors.BorderSubtle),
        modifier = Modifier.semantics { this.selected = selected }
    ) {
        Text(
            text = label,
            color = if (selected) MuseColors.InkOnAccent else MuseColors.TextPrimary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}


/** Menu samping untuk tablet/layar lebar (>= 600dp), gaya desktop datar. */
@Composable
private fun TabletSideNav(
    selectedTab: HomeTab,
    totalUnread: Int,
    hasUpdateAvailable: Boolean,
    accountCount: Int,
    installedVersion: String,
    onTabSelected: (HomeTab) -> Unit,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(232.dp)
            .fillMaxHeight()
            .background(MuseColors.SurfaceWhite)
            .border(1.dp, MuseColors.BorderSubtle)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_lulumuse),
                contentDescription = "Logo Lulumuse",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .border(1.dp, MuseColors.BorderSubtle, RoundedCornerShape(9.dp))
            )
            Column {
                Text(
                    text = "Lulumuse",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MuseColors.TextPrimary
                )
                Text(
                    text = "Multi-akun Muse",
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(22.dp))
        val items = listOf(
            Triple(HomeTab.ACCOUNTS, Icons.Rounded.Home, "Akun"),
            Triple(HomeTab.GROUPS, Icons.Rounded.Groups, "Grup"),
            Triple(HomeTab.MONITOR, Icons.Rounded.QueryStats, "Monitor"),
            Triple(HomeTab.SETTINGS, Icons.Rounded.Settings, "Pengaturan")
        )
        items.forEach { (tab, icon, label) ->
            val selected = tab == selectedTab
            val badge = when (tab) {
                HomeTab.ACCOUNTS -> totalUnread
                HomeTab.SETTINGS -> if (hasUpdateAvailable) 1 else 0
                else -> 0
            }
            Surface(
                onClick = { onTabSelected(tab) },
                shape = RoundedCornerShape(9.dp),
                color = if (selected) MuseColors.AccentSoft else Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) MuseColors.Accent else MuseColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) MuseColors.AccentText else MuseColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (badge > 0) {
                        Surface(shape = CircleShape, color = MuseColors.Accent) {
                            Text(
                                text = badge.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MuseColors.InkOnAccent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
        }
        Spacer(modifier = Modifier.weight(1f))
        Surface(
            onClick = onAddClick,
            shape = RoundedCornerShape(9.dp),
            color = MuseColors.Accent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MuseColors.InkOnAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tambah Akun",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MuseColors.InkOnAccent
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "v$installedVersion \u00B7 $accountCount akun",
            style = MaterialTheme.typography.bodySmall,
            color = MuseColors.TextMuted
        )
    }
}

@Composable
private fun EditorialBottomNavBar(
    selectedTab: HomeTab,
    totalUnread: Int,
    hasUpdateAvailable: Boolean,
    onTabSelected: (HomeTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(0.dp),
        color = MuseColors.NavBarBg,
        border = BorderStroke(1.dp, MuseColors.BorderSubtle),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavIconItem(
                icon = Icons.Rounded.Home,
                label = "Akun",
                selected = selectedTab == HomeTab.ACCOUNTS,
                badgeCount = totalUnread,
                onClick = { onTabSelected(HomeTab.ACCOUNTS) }
            )
            BottomNavIconItem(
                icon = Icons.Rounded.Groups,
                label = "Grup",
                selected = selectedTab == HomeTab.GROUPS,
                onClick = { onTabSelected(HomeTab.GROUPS) }
            )
            Surface(
                onClick = onAddClick,
                shape = CircleShape,
                color = MuseColors.Accent,
                modifier = Modifier
                    .width(64.dp)
                    .height(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah Akun",
                        tint = MuseColors.InkOnAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            BottomNavIconItem(
                icon = Icons.Rounded.QueryStats,
                label = "Monitor",
                selected = selectedTab == HomeTab.MONITOR,
                onClick = { onTabSelected(HomeTab.MONITOR) }
            )
            BottomNavIconItem(
                icon = Icons.Rounded.Settings,
                label = "Pengaturan",
                selected = selectedTab == HomeTab.SETTINGS,
                badgeCount = if (hasUpdateAvailable) 1 else 0,
                onClick = { onTabSelected(HomeTab.SETTINGS) }
            )
        }
    }
}

@Composable
private fun BottomNavIconItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val tint = if (selected) MuseColors.NavIconActive else MuseColors.NavIconInactive
    val reducedMotion = rememberReducedMotion()
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 220),
        label = "nav_icon_scale"
    )
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-2).dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(MuseColors.StatusDanger)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun LightPageHeader(
    title: String,
    onRefresh: () -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
            color = MuseColors.TextPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onSettingsClick != null) {
                GlassSettingsButton(
                    hasUpdateAvailable = false,
                    backdropLayer = null,
                    onClick = onSettingsClick
                )
            }
            Surface(
                onClick = onRefresh,
                shape = CircleShape,
                color = MuseColors.SurfaceWhite,
                border = BorderStroke(1.dp, MuseColors.BorderSubtle)
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Segarkan telemetri",
                        tint = MuseColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Surface(
                onClick = onAddClick,
                shape = CircleShape,
                color = MuseColors.SurfaceWhite,
                border = BorderStroke(1.dp, MuseColors.BorderSubtle)
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah akun",
                        tint = MuseColors.Accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPillTag(
    text: String,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = CircleShape,
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChangeAvatarSheet(
    account: MuseAccount,
    onDismiss: () -> Unit,
    onPickFromGallery: () -> Unit,
    onSaveStyle: (accentId: String, iconId: String, clearPhoto: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedAccent by remember(account.id) { mutableStateOf(AccentPreset.fromId(account.accentId)) }
    var selectedIcon by remember(account.id) { mutableStateOf(AvatarIconPreset.fromId(account.avatarIconId)) }
    var clearPhoto by remember(account.id) { mutableStateOf(false) }

    val previewAccount = account.copy(
        accentId = selectedAccent.id,
        avatarIconId = selectedIcon.id,
        avatarPath = if (clearPhoto) null else account.avatarPath
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MuseColors.SurfaceWhite,
        contentColor = MuseColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AccountAvatar(account = previewAccount, size = 64.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Ganti Avatar & Warna Kartu",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = MuseColors.TextPrimary
                    )
                    Text(
                        text = account.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickFromGallery,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MuseColors.Accent,
                        contentColor = MuseColors.InkOnAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih dari Galeri", style = MaterialTheme.typography.labelLarge)
                }

                if (!account.avatarPath.isNullOrBlank() && !clearPhoto) {
                    OutlinedButton(
                        onClick = { clearPhoto = true },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MuseColors.BorderStrong),
                        modifier = Modifier.height(46.dp)
                    ) {
                        Text("Hapus Foto", color = MuseColors.StatusDanger)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ikon Bawaan",
                    style = MaterialTheme.typography.labelLarge,
                    color = MuseColors.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarIconPreset.entries.forEach { preset ->
                        val isSelected = preset == selectedIcon && (clearPhoto || account.avatarPath.isNullOrBlank())
                        val vec = avatarPresetVector(preset)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) selectedAccent.color.copy(alpha = 0.16f) else MuseColors.SurfaceSoft)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) selectedAccent.color else MuseColors.BorderSubtle,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable(role = Role.RadioButton) {
                                    selectedIcon = preset
                                    clearPhoto = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (vec != null) {
                                Icon(
                                    imageVector = vec,
                                    contentDescription = preset.label,
                                    tint = if (isSelected) selectedAccent.color else MuseColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = account.initials,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) selectedAccent.color else MuseColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Warna Avatar",
                    style = MaterialTheme.typography.labelLarge,
                    color = MuseColors.TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val isSelected = preset == selectedAccent
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(preset.color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MuseColors.TextPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable(role = Role.RadioButton) {
                                    selectedAccent = preset
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = preset.label,
                                    tint = MuseColors.InkOnAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSaveStyle(selectedAccent.id, selectedIcon.id, clearPhoto) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MuseColors.InkButtonBg,
                    contentColor = MuseColors.InkOnInkButton
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Simpan Perubahan", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun EmptyAccountsCard(
    isFiltered: Boolean,
    onAddClick: () -> Unit
) {
    EditorialCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MuseColors.SurfaceWhite,
        borderColor = MuseColors.BorderSubtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isFiltered) "Tidak ada kartu di filter ini" else "Belum ada akun Muse",
                style = MaterialTheme.typography.titleMedium,
                color = MuseColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isFiltered) {
                    "Pilih filter Semua atau tambah kartu akun baru."
                } else {
                    "Tambahkan profil pertama untuk mulai login ke muse.ai."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MuseColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (!isFiltered) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = onAddClick,
                    shape = CircleShape,
                    color = MuseColors.Accent
                ) {
                    Text(
                        text = "Tambah Akun Pertama",
                        style = MaterialTheme.typography.labelLarge,
                        color = MuseColors.InkOnAccent,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RenameAccountDialog(
    account: MuseAccount,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(account.id) { mutableStateOf(account.label) }
    val trimmed = text.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = "Ubah Nama Profil",
                style = MaterialTheme.typography.titleMedium,
                color = MuseColors.TextPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 32) text = it },
                singleLine = true,
                label = { Text("Nama Akun") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MuseColors.Accent,
                    unfocusedBorderColor = MuseColors.BorderStrong,
                    focusedTextColor = MuseColors.TextPrimary,
                    unfocusedTextColor = MuseColors.TextPrimary,
                    focusedLabelColor = MuseColors.AccentText,
                    unfocusedLabelColor = MuseColors.TextSecondary,
                    cursorColor = MuseColors.Accent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(trimmed) },
                enabled = trimmed.isNotEmpty()
            ) {
                Text("Simpan", color = MuseColors.Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MuseColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MuseColors.TextPrimary
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MuseColors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    color = if (isDestructive) MuseColors.StatusDanger else MuseColors.Accent,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MuseColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun AppUpdateDialog(
    installedVersion: String,
    updateInfo: AppUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Int,
    downloadError: String?,
    hasDownloadedApk: Boolean,
    onDismiss: () -> Unit,
    onDownloadOrInstall: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite,
        shape = RoundedCornerShape(12.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MuseColors.AccentSoft,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MuseColors.Accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Update Tersedia",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MuseColors.TextPrimary
                    )
                    Text(
                        text = "v$installedVersion -> v${updateInfo.latestVersion}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MuseColors.AccentText
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = updateInfo.releaseTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MuseColors.TextPrimary
                )

                if (updateInfo.releaseNotes.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MuseColors.SurfaceSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }

                if (updateInfo.apkSizeBytes > 0L) {
                    Text(
                        text = "Ukuran file: ${formatBytes(updateInfo.apkSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.TextMuted
                    )
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Mengunduh APK...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MuseColors.TextSecondary
                            )
                            Text(
                                text = "$downloadProgress%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MuseColors.AccentText
                            )
                        }
                        LinearProgressIndicator(
                            progress = { downloadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MuseColors.Accent,
                            trackColor = MuseColors.SurfaceSoft
                        )
                    }
                }

                if (!downloadError.isNullOrBlank()) {
                    Text(
                        text = downloadError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.StatusDanger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadOrInstall,
                enabled = !isDownloading,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MuseColors.Accent,
                    contentColor = MuseColors.InkOnAccent
                )
            ) {
                Text(
                    text = when {
                        isDownloading -> "Mengunduh..."
                        hasDownloadedApk -> "Pasang Sekarang"
                        else -> "Unduh & Pasang"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDownloading
            ) {
                Text("Nanti", color = MuseColors.TextSecondary)
            }
        }
    )
}

internal fun formatCompactDuration(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0m"
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "${hours}j ${minutes}m"
        minutes > 0L -> "${minutes}m"
        else -> "${seconds}d"
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}

// Kartu akun gradien bertumpuk yang bisa digeser (tampilan sebelum v1.8.0,
// dikembalikan atas permintaan Arafah). Teks putih di atas gradien biru
// tetap kontras di mode terang dan gelap karena gradiennya tidak berbalik.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GradientAccountDeck(
    accounts: List<MuseAccount>,
    warmAccountIds: Set<String>,
    onInspectAccount: (MuseAccount) -> Unit,
    onOpenAccount: (MuseAccount) -> Unit,
    onLongPressAccount: (MuseAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    if (accounts.isEmpty()) return
    var deckIndex by rememberSaveable { mutableStateOf(0) }
    val safeIndex = deckIndex.coerceIn(0, accounts.lastIndex)
    val front = accounts[safeIndex]
    val reducedMotion = rememberReducedMotion()
    val animMs = if (reducedMotion) 0 else 300
    var dragTotal by remember { mutableStateOf(0f) }

    Column(modifier = modifier) {
        Text(
            text = "Geser kartu untuk berpindah",
            style = MaterialTheme.typography.bodySmall,
            color = MuseColors.TextMuted,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            // Kartu belakang bertumpuk
            if (accounts.size > 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .offset(y = 22.dp)
                        .height(196.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MuseColors.AccentSoft)
                )
            }
            if (accounts.size > 1) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .offset(y = 11.dp)
                        .height(196.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MuseColors.AccentBorder)
                )
            }
            AnimatedContent(
                targetState = front,
                transitionSpec = {
                    (slideInVertically(tween(animMs)) { it / 5 } + fadeIn(tween(animMs)))
                        .togetherWith(slideOutVertically(tween(animMs)) { -it / 5 } + fadeOut(tween(animMs)))
                },
                label = "gradient_deck_card"
            ) { account ->
                val tokenLeft = account.usageQuota?.weeklyUsedPercent
                    ?.let { (100 - it).coerceIn(0, 100) }
                val isActive = account.id in warmAccountIds || account.status == AccountStatus.ACTIVE
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF123A7D), Color(0xFF0B4FD6), Color(0xFF3D8BFD))
                            )
                        )
                        .combinedClickable(
                            onClick = { onInspectAccount(account) },
                            onLongClick = { onLongPressAccount(account) }
                        )
                        .pointerInput(account.id, accounts.size) {
                            detectVerticalDragGestures(
                                onDragStart = { dragTotal = 0f },
                                onVerticalDrag = { _, dragAmount -> dragTotal += dragAmount },
                                onDragEnd = {
                                    if (accounts.size > 1 && kotlin.math.abs(dragTotal) > 70f) {
                                        deckIndex = if (dragTotal < 0) {
                                            (safeIndex + 1) % accounts.size
                                        } else {
                                            (safeIndex - 1 + accounts.size) % accounts.size
                                        }
                                    }
                                    dragTotal = 0f
                                }
                            )
                        }
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = account.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MuseColors.InkOnAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isActive) {
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f)) {
                                Text(
                                    text = "Aktif",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MuseColors.InkOnAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "sesi muse.ai",
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.InkOnAccent.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (tokenLeft != null) {
                        Text(
                            text = "$tokenLeft%",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MuseColors.InkOnAccent
                        )
                        Text(
                            text = "sisa token minggu ini",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.InkOnAccent.copy(alpha = 0.85f)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(tokenLeft / 100f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MuseColors.InkOnAccent)
                            )
                        }
                    } else {
                        Text(
                            text = "Kuota belum disinkronkan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MuseColors.InkOnAccent.copy(alpha = 0.85f),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Surface(
                            onClick = { onOpenAccount(account) },
                            shape = RoundedCornerShape(11.dp),
                            color = MuseColors.InkOnAccent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Buka sesi",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MuseColors.Accent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                        Surface(
                            onClick = { onInspectAccount(account) },
                            shape = RoundedCornerShape(11.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "Info",
                                style = MaterialTheme.typography.labelLarge,
                                color = MuseColors.InkOnAccent,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
        if (accounts.size > 1) {
            Text(
                text = "${safeIndex + 1} dari ${accounts.size}",
                style = MaterialTheme.typography.bodySmall,
                color = MuseColors.TextMuted,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 30.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
