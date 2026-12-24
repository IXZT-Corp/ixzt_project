package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.SavedAccountStore
import com.example.data.signOutUser
import com.example.data.switchOrAddGoogleAccount
import com.example.model.AccentTheme
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.DeletedVaultItem
import com.example.model.DeveloperAuditLog
import com.example.model.DeveloperReport
import com.example.model.GlobalAnnouncement
import com.example.model.IxztExtendedSettings
import com.example.model.StoryPost
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.model.UsernameCheckResult
import com.example.model.VerifiedBadgeType
import com.example.ui.components.IxztAvatarView
import com.example.ui.components.IxztVerifiedAndRoleBadges
import com.example.ui.components.XztQrCodeCard
import com.example.ui.components.iosCircularGlass
import com.example.ui.components.iosGlassSurface
import com.example.ui.components.iosPressScale
import com.example.ui.screens.settings.AccountSettingsScreen
import com.example.ui.screens.settings.AppearanceSettingsScreen
import com.example.ui.screens.settings.ChatsSettingsScreen
import com.example.ui.screens.settings.DeveloperStudioScreen
import com.example.ui.screens.settings.IosGroupedSection
import com.example.ui.screens.settings.IosHairlineDivider
import com.example.ui.screens.settings.IosNavRow
import com.example.ui.screens.QRScannerScreen
import com.example.ui.screens.settings.LanguageListsSettingsScreen
import com.example.ui.screens.settings.NotificationsSettingsScreen
import com.example.ui.screens.settings.PrivacySettingsScreen
import com.example.ui.screens.settings.SettingsCategory
import com.example.ui.screens.settings.StorageDataSettingsScreen
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.IxztLocalization
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.theme.LocalIxztStrings

@Composable
fun SettingsScreen(
    userPrivate: UserPrivate?,
    vaultState: UiState<List<DeletedVaultItem>>,
    chats: List<ChatRoom>,
    usernameCheckResult: UsernameCheckResult = UsernameCheckResult.Idle,
    isPermanentDeveloper: Boolean = false,
    appConfig: AppConfig = AppConfig(),
    allUsersAdmin: List<UserPrivate> = emptyList(),
    allChatsAdmin: List<ChatRoom> = emptyList(),
    allStoriesAdmin: List<StoryPost> = emptyList(),
    reportsAdmin: List<DeveloperReport> = emptyList(),
    auditLogsAdmin: List<DeveloperAuditLog> = emptyList(),
    announcements: List<GlobalAnnouncement> = emptyList(),
    onCheckUsername: (String) -> Unit,
    onResetUsernameCheck: () -> Unit = {},
    onPinConfigured: () -> Unit = {},
    onSaveProfile: (displayName: String, username: String, bio: String, avatarEmoji: String, avatarPhotoBase64: String, bannerPhotoBase64: String) -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onUpdateExtendedSettings: (Map<String, Any>, (IxztExtendedSettings) -> IxztExtendedSettings) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onUpdateCustomLists: (List<String>) -> Unit,
    onUnblockUser: (String) -> Unit,
    onAccountSwitched: () -> Unit,
    onDeleteAccount: (() -> Unit) -> Unit,
    onSubmitFeedback: (String) -> Unit = {},
    onDevToggleModeActive: (Boolean) -> Unit = {},
    onDevVerifyUser: (String, Boolean, VerifiedBadgeType) -> Unit = { _, _, _ -> },
    onDevMassVerify: (List<String>, VerifiedBadgeType) -> Unit = { _, _ -> },
    onDevVerifyChat: (String, Boolean, VerifiedBadgeType) -> Unit = { _, _, _ -> },
    onDevBanUser: (String, Boolean, String) -> Unit = { _, _, _ -> },
    onDevSuspendUser: (String, Long) -> Unit = { _, _ -> },
    onDevToggleShadowBan: (String, Boolean) -> Unit = { _, _ -> },
    onDevForceLogoutUser: (String) -> Unit = {},
    onDevDeleteChat: (String) -> Unit = {},
    onDevDeleteStory: (String) -> Unit = {},
    onDevPublishAnnouncement: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onDevDeleteAnnouncement: (String) -> Unit = {},
    onDevSendIslandBroadcast: (String, String) -> Unit = { _, _ -> },
    onDevSendOfficialMessage: (ChatRoom, String) -> Unit = { _, _ -> },
    onDevForcePinChannel: (String, Boolean) -> Unit = { _, _ -> },
    onDevUpdateAppConfig: (Map<String, Any>, String) -> Unit = { _, _ -> },
    onDevGrantVip: (String, Boolean) -> Unit = { _, _ -> },
    onDevBoostChannel: (String, Long) -> Unit = { _, _ -> },
    onDevForceRenameUser: (String, String, String?) -> Unit = { _, _, _ -> },
    onDevPurgeExpiredMedia: () -> Unit = {},
    onDevResolveReport: (String, String) -> Unit = { _, _ -> },
    onDevExportBackupJson: ((String) -> Unit) -> Unit = {},
    onDevSetCustomFlair: (String, String) -> Unit = { _, _ -> },
    onDevForceAddMember: (String, String) -> Unit = { _, _ -> },
    onDevForceKickMember: (String, String) -> Unit = { _, _ -> },
    onDevSendWarning: (String, String) -> Unit = { _, _ -> },
    onDevToggleAutoJoinChat: (String) -> Unit = {},
    onToast: (String) -> Unit,
    onSensitiveSurfaceChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val palette = LocalIxztPalette.current
    val strings = LocalIxztStrings.current

    var activeCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var openProfileEditorDirectly by remember { mutableStateOf(false) }
    var showQrModal by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showSettingsSearch by remember { mutableStateOf(false) }
    var settingsQuery by remember { mutableStateOf("") }

    val ext = remember(userPrivate?.settingsBlobJson) {
        IxztExtendedSettings.fromJson(userPrivate?.settingsBlobJson)
    }
    val savedAccounts = remember(userPrivate?.userId) { SavedAccountStore.getAccounts(context) }

    AnimatedContent(
        targetState = activeCategory,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(220)) { it } + fadeIn(tween(150))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it / 3 } + fadeOut(tween(150)))
            } else {
                (slideInHorizontally(tween(220)) { -it / 3 } + fadeIn(tween(150))) togetherWith
                    (slideOutHorizontally(tween(220)) { it } + fadeOut(tween(150)))
            }
        },
        label = "settings_nav"
    ) { category ->
        when (category) {
            SettingsCategory.ACCOUNT -> AccountSettingsScreen(
                userPrivate = userPrivate,
                ext = ext,
                usernameCheckResult = usernameCheckResult,
                initialOpenProfileEditor = openProfileEditorDirectly,
                onBack = {
                    openProfileEditorDirectly = false
                    activeCategory = null
                },
                onCheckUsername = onCheckUsername,
                onResetUsernameCheck = onResetUsernameCheck,
                onSaveProfile = onSaveProfile,
                onUpdateExtended = { onUpdateExtendedSettings(emptyMap(), it) },
                onAccountSwitched = onAccountSwitched,
                onDeleteAccount = onDeleteAccount,
                onToast = onToast,
                onSensitiveSurfaceChange = onSensitiveSurfaceChange
            )
            SettingsCategory.PRIVACY -> PrivacySettingsScreen(
                userPrivate = userPrivate,
                ext = ext,
                vaultState = vaultState,
                onBack = { activeCategory = null },
                onUpdateSettings = onUpdateSettings,
                onUpdateExtended = { onUpdateExtendedSettings(emptyMap(), it) },
                onUnblockUser = onUnblockUser,
                onPinConfigured = onPinConfigured,
                onSensitiveSurfaceChange = onSensitiveSurfaceChange
            )
            SettingsCategory.CHATS -> ChatsSettingsScreen(
                userPrivate = userPrivate,
                ext = ext,
                chats = chats,
                onBack = { activeCategory = null },
                onUpdateSettings = onUpdateSettings,
                onUpdateExtended = { onUpdateExtendedSettings(emptyMap(), it) },
                onOpenAppearance = { activeCategory = SettingsCategory.APPEARANCE },
                onToast = onToast
            )
            SettingsCategory.APPEARANCE -> AppearanceSettingsScreen(
                userPrivate = userPrivate,
                ext = ext,
                appConfig = appConfig,
                onBack = { activeCategory = null },
                onUpdateSettings = onUpdateSettings,
                onUpdateExtended = { onUpdateExtendedSettings(emptyMap(), it) },
                onToast = onToast
            )
            SettingsCategory.NOTIFICATIONS -> NotificationsSettingsScreen(
                ext = ext,
                onBack = { activeCategory = null },
                onUpdateExtended = { onUpdateExtendedSettings(emptyMap(), it) }
            )
            SettingsCategory.STORAGE_DATA -> StorageDataSettingsScreen(
                ext = ext,
                chats = chats,
                onBack = { activeCategory = null },
                onUpdateExtended = { onUpdateExtendedSettings(emptyMap(), it) },
                onToast = onToast
            )
            SettingsCategory.LANGUAGE_LISTS -> LanguageListsSettingsScreen(
                userPrivate = userPrivate,
                onBack = { activeCategory = null },
                onSelectLanguage = onSelectLanguage,
                onUpdateCustomLists = onUpdateCustomLists
            )
            SettingsCategory.DEVELOPER_STUDIO -> if (isPermanentDeveloper) {
                DeveloperStudioScreen(
                    userPrivate = userPrivate,
                    appConfig = appConfig,
                    allUsers = allUsersAdmin,
                    allChats = allChatsAdmin,
                    allStories = allStoriesAdmin,
                    reports = reportsAdmin,
                    auditLogs = auditLogsAdmin,
                    announcements = announcements,
                    onBack = { activeCategory = null },
                    onToggleModeActive = onDevToggleModeActive,
                    onVerifyUser = onDevVerifyUser,
                    onMassVerify = onDevMassVerify,
                    onVerifyChat = onDevVerifyChat,
                    onBanUser = onDevBanUser,
                    onSuspendUser = onDevSuspendUser,
                    onToggleShadowBan = onDevToggleShadowBan,
                    onForceLogoutUser = onDevForceLogoutUser,
                    onDeleteChat = onDevDeleteChat,
                    onDeleteStory = onDevDeleteStory,
                    onPublishAnnouncement = onDevPublishAnnouncement,
                    onDeleteAnnouncement = onDevDeleteAnnouncement,
                    onSendIslandBroadcast = onDevSendIslandBroadcast,
                    onSendOfficialMessage = onDevSendOfficialMessage,
                    onForcePinChannel = onDevForcePinChannel,
                    onUpdateAppConfig = onDevUpdateAppConfig,
                    onGrantVip = onDevGrantVip,
                    onBoostChannel = onDevBoostChannel,
                    onForceRenameUser = onDevForceRenameUser,
                    onPurgeExpiredMedia = onDevPurgeExpiredMedia,
                    onResolveReport = onDevResolveReport,
                    onExportBackupJson = onDevExportBackupJson,
                    onSetCustomFlair = onDevSetCustomFlair,
                    onForceAddMember = onDevForceAddMember,
                    onForceKickMember = onDevForceKickMember,
                    onSendWarning = onDevSendWarning,
                    onToggleAutoJoinChat = onDevToggleAutoJoinChat
                )
            } else {
                LaunchedEffect(Unit) { activeCategory = null }
            }
            null -> {
                val query = settingsQuery.trim().lowercase()
                fun matches(vararg keys: String): Boolean =
                    query.isBlank() || keys.any { it.contains(query, ignoreCase = true) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Bar: Right circular glass Search + Quick Account Switcher + Large Title
                    item(key = "settings_header", contentType = "header") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        showSettingsSearch = !showSettingsSearch
                                        if (!showSettingsSearch) settingsQuery = ""
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .iosCircularGlass(38.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showSettingsSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = "Cari Pengaturan",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .testTag("settings_add_account_button")
                                        .minimumInteractiveComponentSize()
                                        .iosCircularGlass(38.dp)
                                        .clickable { showAccountSwitcher = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    IxztAvatarView(
                                        avatarPhotoBase64 = userPrivate?.avatarPhotoBase64.orEmpty(),
                                        avatarEmoji = userPrivate?.avatarEmoji?.ifBlank { "⚡" } ?: "⚡",
                                        sizeDp = 30.dp,
                                        fontSizeSp = 15.sp
                                    )
                                }
                            }

                            Text(
                                text = strings.settingsTitle,
                                color = palette.textPrimary,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.6).sp,
                                modifier = Modifier.semantics { heading() }
                            )

                            AnimatedVisibility(visible = showSettingsSearch) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .iosGlassSurface(16)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                                    BasicTextField(
                                        value = settingsQuery,
                                        onValueChange = { settingsQuery = it },
                                        singleLine = true,
                                        cursorBrush = SolidColor(palette.accent),
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                                        decorationBox = { inner ->
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                if (settingsQuery.isEmpty()) {
                                                    Text("Cari Account, Privacy, Language...", color = palette.textSecondary, fontSize = 14.sp)
                                                }
                                                inner()
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Profile Card matching Mockup 2
                    if (query.isBlank()) {
                        item(key = "settings_profile_card", contentType = "profile") {
                            val profileInteraction = remember { MutableInteractionSource() }
                            IosGroupedSection {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_edit_profile_button")
                                        .iosPressScale(profileInteraction, pressedScale = 0.985f)
                                        .clickable(interactionSource = profileInteraction, indication = null) {
                                            openProfileEditorDirectly = true
                                            activeCategory = SettingsCategory.ACCOUNT
                                        }
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(modifier = Modifier.size(60.dp)) {
                                        IxztAvatarView(
                                            avatarPhotoBase64 = userPrivate?.avatarPhotoBase64.orEmpty(),
                                            avatarEmoji = userPrivate?.avatarEmoji?.ifBlank { "⚡" } ?: "⚡",
                                            sizeDp = 58.dp,
                                            fontSizeSp = 27.sp
                                        )
                                        if (userPrivate?.verified == true) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.surface1)
                                                    .padding(1.5.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Terverifikasi",
                                                    tint = IosBlue,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = userPrivate?.displayName ?: "iXZT User",
                                                color = palette.textPrimary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            IxztVerifiedAndRoleBadges(
                                                verified = userPrivate?.verified == true,
                                                badgeType = userPrivate?.verifiedBadgeType ?: "NONE",
                                                isDevVisible = false,
                                                compact = true,
                                                vipGranted = userPrivate?.vipGranted == true,
                                                customFlair = userPrivate?.customFlair.orEmpty()
                                            )
                                        }
                                        Text(
                                            text = "@${userPrivate?.username ?: "ixzt"}",
                                            color = palette.textSecondary,
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                        val statusLine = if (isPermanentDeveloper) {
                                            "Developer • Active"
                                        } else {
                                            "${userPrivate?.xztId ?: "XZT"} • ${userPrivate?.bio?.ifBlank { "Available" } ?: "Available"}"
                                        }
                                        Text(
                                            text = statusLine,
                                            color = palette.textSecondary.copy(alpha = 0.85f),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        IconButton(
                                            onClick = { showQrModal = true },
                                            modifier = Modifier
                                                .testTag("settings_qr_button")
                                                .minimumInteractiveComponentSize()
                                                .size(38.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.QrCode2,
                                                contentDescription = "Lihat QR Code Profil",
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { showQrScanner = true },
                                            modifier = Modifier
                                                .testTag("settings_qr_scan_button")
                                                .minimumInteractiveComponentSize()
                                                .size(38.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.QrCodeScanner,
                                                contentDescription = "Pindai QR Code",
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = palette.textSecondary.copy(alpha = 0.55f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Group 1: Account, Privacy, Chats, Appearance
                    val showAccount = matches("account", "akun", "profil", "username", "2fa", "passkey")
                    val showPrivacy = matches("privacy", "privasi", "ghost", "lock", "blokir")
                    val showChats = matches("chats", "chat", "backup", "font", "tema")
                    val showAppearance = matches("appearance", "tampilan", "accent", "bubble", "wallpaper")
                    if (showAccount || showPrivacy || showChats || showAppearance) {
                        item(key = "settings_group_1", contentType = "group") {
                            IosGroupedSection {
                                val rows = buildList {
                                    if (showAccount) add("ACCOUNT")
                                    if (showPrivacy) add("PRIVACY")
                                    if (showChats) add("CHATS")
                                    if (showAppearance) add("APPEARANCE")
                                }
                                rows.forEachIndexed { idx, rowKey ->
                                    when (rowKey) {
                                        "ACCOUNT" -> IosNavRow(
                                            icon = Icons.Rounded.Key,
                                            iconBg = IosBlue,
                                            title = strings.settingsAccount,
                                            onClick = { activeCategory = SettingsCategory.ACCOUNT }
                                        )
                                        "PRIVACY" -> IosNavRow(
                                            icon = Icons.Rounded.Lock,
                                            iconBg = IosCyan,
                                            title = strings.settingsPrivacy,
                                            trailingValue = if (userPrivate?.ghostMode == true) "Ghost" else null,
                                            onClick = { activeCategory = SettingsCategory.PRIVACY }
                                        )
                                        "CHATS" -> IosNavRow(
                                            icon = Icons.Rounded.ChatBubble,
                                            iconBg = IosEmerald,
                                            title = strings.settingsChats,
                                            onClick = { activeCategory = SettingsCategory.CHATS }
                                        )
                                        "APPEARANCE" -> IosNavRow(
                                            icon = Icons.Rounded.Palette,
                                            iconBg = IosVioletNeon,
                                            title = strings.settingsAppearance,
                                            trailingValue = AccentTheme.fromRaw(userPrivate?.accentTheme).label,
                                            onClick = { activeCategory = SettingsCategory.APPEARANCE }
                                        )
                                    }
                                    if (idx < rows.lastIndex) IosHairlineDivider()
                                }
                            }
                        }
                    }

                    // Group 2: Notifications, Storage & Data, App Language (+ Bug Report)
                    val showNotif = matches("notifications", "notifikasi", "ringtone", "suara")
                    val showStorage = matches("storage", "data", "proxy", "cache", "penyimpanan")
                    val showLang = matches("language", "bahasa", "folder", "lists")
                    val showReport = matches("bug", "lapor", "report", "masukan", "feedback")
                    if (showNotif || showStorage || showLang || showReport) {
                        item(key = "settings_group_2", contentType = "group") {
                            val langPack = IxztLocalization.forCode(userPrivate?.appLanguage)
                            IosGroupedSection {
                                val rows = buildList {
                                    if (showNotif) add("NOTIF")
                                    if (showStorage) add("STORAGE")
                                    if (showLang) add("LANG")
                                    if (showReport) add("REPORT")
                                }
                                rows.forEachIndexed { idx, rowKey ->
                                    when (rowKey) {
                                        "NOTIF" -> IosNavRow(
                                            icon = Icons.Rounded.Notifications,
                                            iconBg = IosCrimson,
                                            title = strings.settingsNotifications,
                                            onClick = { activeCategory = SettingsCategory.NOTIFICATIONS }
                                        )
                                        "STORAGE" -> IosNavRow(
                                            icon = Icons.Rounded.Storage,
                                            iconBg = IosAmber,
                                            title = strings.settingsStorage,
                                            onClick = { activeCategory = SettingsCategory.STORAGE_DATA }
                                        )
                                        "LANG" -> IosNavRow(
                                            icon = Icons.Rounded.Language,
                                            iconBg = Color(0xFF5856D6),
                                            title = strings.settingsLanguageLists,
                                            trailingValue = "${langPack.flagEmoji} ${langPack.nativeName}",
                                            onClick = { activeCategory = SettingsCategory.LANGUAGE_LISTS }
                                        )
                                        "REPORT" -> IosNavRow(
                                            icon = Icons.Rounded.Report,
                                            iconBg = IosCrimson.copy(alpha = 0.85f),
                                            title = "Lapor Bug & Masukan",
                                            onClick = { showFeedbackDialog = true }
                                        )
                                    }
                                    if (idx < rows.lastIndex) IosHairlineDivider()
                                }
                            }
                        }
                    }

                    // Standalone Glowing Violet Card: iXZT Developer Studio (Permanent Owner ONLY)
                    if (isPermanentDeveloper && matches("developer", "studio", "owner", "dev", "admin")) {
                        item(key = "settings_dev_studio", contentType = "dev_card") {
                            val devInteraction = remember { MutableInteractionSource() }
                            val devShape = RoundedCornerShape(20.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .iosPressScale(devInteraction, pressedScale = 0.98f)
                                    .clip(devShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF19132B),
                                                Color(0xFF141124),
                                                Color(0xFF1B1530)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                IosVioletNeon,
                                                IosCyan.copy(alpha = 0.72f),
                                                IosVioletNeon
                                            )
                                        ),
                                        shape = devShape
                                    )
                                    .clickable(interactionSource = devInteraction, indication = null) {
                                        activeCategory = SettingsCategory.DEVELOPER_STUDIO
                                    }
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF6B5BFF), Color(0xFF543EE8)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "DEV",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.3.sp
                                    )
                                }
                                Text(
                                    text = "iXZT Developer Studio",
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.11f))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Owner",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Sign out & Version Footer
                    if (query.isBlank()) {
                        item(key = "settings_footer", contentType = "footer") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        signOutUser(credentialManager, scope, onSignOutComplete = {})
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = IosCrimson.copy(alpha = 0.15f),
                                        contentColor = IosCrimson
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Keluar Akun Google", fontWeight = FontWeight.SemiBold)
                                }
                                Text(
                                    text = "iXZT Messenger v0.0.1.2",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQrModal) {
        AlertDialog(
            onDismissRequest = { showQrModal = false },
            containerColor = palette.surface1,
            title = { Text("Kartu QR & Profil iXZT", color = palette.textPrimary) },
            text = {
                XztQrCodeCard(
                    xztId = userPrivate?.xztId ?: "XZT-0000",
                    username = userPrivate?.username ?: "ixzt_user",
                    displayName = userPrivate?.displayName ?: "iXZT User",
                    avatarEmoji = userPrivate?.avatarEmoji ?: "⚡",
                    avatarPhotoBase64 = userPrivate?.avatarPhotoBase64 ?: "",
                    bannerPhotoBase64 = userPrivate?.bannerPhotoBase64 ?: "",
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { showQrModal = false }) { Text("Tutup", color = palette.accent) }
            }
        )
    }

    if (showQrScanner) {
        QRScannerScreen(
            onProfileScanned = { username ->
                showQrScanner = false
            },
            onDismiss = { showQrScanner = false }
        )
    }

    if (showAccountSwitcher) {
        AlertDialog(
            onDismissRequest = { showAccountSwitcher = false },
            containerColor = palette.surface1,
            title = { Text("Multi-Account Switcher", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedAccounts.forEach { acc ->
                        val active = acc.uid == userPrivate?.userId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) palette.accent.copy(alpha = 0.16f) else palette.surface2)
                                .clickable {
                                    if (!active) {
                                        showAccountSwitcher = false
                                        switchOrAddGoogleAccount(context, credentialManager, scope, onAccountSwitched) { err -> onToast(err) }
                                    }
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(acc.avatarEmoji.ifBlank { "⚡" }, fontSize = 20.sp)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(acc.displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("@${acc.username} • ${acc.xztId}", color = palette.accent, fontSize = 11.sp)
                                }
                            }
                            Text(if (active) "Aktif" else "Pindah", color = if (active) IosEmerald else palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = {
                            showAccountSwitcher = false
                            switchOrAddGoogleAccount(context, credentialManager, scope, onAccountSwitched) { err -> onToast(err) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("+ Tambah / Pindah Akun Google")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountSwitcher = false }) { Text("Tutup", color = palette.accent) }
            }
        )
    }

    if (showFeedbackDialog) {
        var feedbackText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            containerColor = palette.surface1,
            title = { Text("Kirim Laporan / Masukan", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it },
                    label = { Text("Tulis kendala bug atau saran fitur...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (feedbackText.isNotBlank()) {
                            onSubmitFeedback(feedbackText)
                            showFeedbackDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Kirim") }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackDialog = false }) { Text("Batal") }
            }
        )
    }
}
