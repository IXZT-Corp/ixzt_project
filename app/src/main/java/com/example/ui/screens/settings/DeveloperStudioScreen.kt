package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.DeveloperAuditLog
import com.example.model.DeveloperReport
import com.example.model.GlobalAnnouncement
import com.example.model.IxztOwnerPrivilege
import com.example.model.StoryPost
import com.example.model.UserPrivate
import com.example.model.VerifiedBadgeType
import com.example.core.SearchDebouncer
import com.example.ui.components.IosSwitch
import com.example.ui.components.IxztVerifiedAndRoleBadges
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette

@Composable
fun DeveloperStudioScreen(
    userPrivate: UserPrivate?,
    appConfig: AppConfig,
    allUsers: List<UserPrivate>,
    allChats: List<ChatRoom>,
    allStories: List<StoryPost>,
    reports: List<DeveloperReport>,
    auditLogs: List<DeveloperAuditLog>,
    announcements: List<GlobalAnnouncement>,
    onBack: () -> Unit,
    onToggleModeActive: (Boolean) -> Unit,
    onVerifyUser: (String, Boolean, VerifiedBadgeType) -> Unit,
    onMassVerify: (List<String>, VerifiedBadgeType) -> Unit,
    onVerifyChat: (String, Boolean, VerifiedBadgeType) -> Unit,
    onBanUser: (String, Boolean, String) -> Unit,
    onSuspendUser: (String, Long) -> Unit,
    onToggleShadowBan: (String, Boolean) -> Unit,
    onForceLogoutUser: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onDeleteStory: (String) -> Unit,
    onPublishAnnouncement: (String, String, String, String, String) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onSendIslandBroadcast: (String, String) -> Unit,
    onSendOfficialMessage: (ChatRoom, String) -> Unit,
    onForcePinChannel: (String, Boolean) -> Unit,
    onUpdateAppConfig: (Map<String, Any>, String) -> Unit,
    onGrantVip: (String, Boolean) -> Unit,
    onBoostChannel: (String, Long) -> Unit,
    onForceRenameUser: (String, String, String?) -> Unit,
    onPurgeExpiredMedia: () -> Unit,
    onResolveReport: (String, String) -> Unit,
    onExportBackupJson: ((String) -> Unit) -> Unit,
    onSetCustomFlair: (String, String) -> Unit = { _, _ -> },
    onForceAddMember: (String, String) -> Unit = { _, _ -> },
    onForceKickMember: (String, String) -> Unit = { _, _ -> },
    onSendWarning: (String, String) -> Unit = { _, _ -> },
    onToggleAutoJoinChat: (String) -> Unit = {}
) {
    BackHandler { onBack() }
    val palette = LocalIxztPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val devSearchDebouncer = SearchDebouncer.create(
        scope = scope,
        delayMs = 300,
        onQuery = { debouncedSearchQuery = it }
    )

    fun matchesQuery(keywords: String): Boolean {
        val q = debouncedSearchQuery.trim()
        if (q.isEmpty()) return true
        return keywords.contains(q, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        SettingsSubScreenTopBar(
            title = "iXZT Developer Studio",
            subtitle = "Permanent Owner • ${IxztOwnerPrivilege.OWNER_EMAIL}",
            onBack = onBack
        )

        // Search bar across 30 Developer tools
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surface1)
                .border(0.6.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it; devSearchDebouncer.submit(it) },
                singleLine = true,
                cursorBrush = SolidColor(palette.accent),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (searchQuery.isEmpty()) {
                            Text("Cari 43 fitur Developer (verify, ban, slow mode, flair, kick, warn...)", color = palette.textSecondary, fontSize = 12.sp)
                        }
                        inner()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Permanent Owner Master Switch & Badge Status Card
            item(key = "dev_master_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    IosVioletNeon.copy(alpha = 0.22f),
                                    IosCyan.copy(alpha = 0.14f),
                                    palette.surface1
                                )
                            )
                        )
                        .border(0.9.dp, Brush.horizontalGradient(listOf(IosVioletNeon, IosCyan)), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(IosVioletNeon, IosCyan))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Code, contentDescription = null, tint = Color.White)
                            }
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(userPrivate?.displayName ?: "Xaztan Vardigo", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    IxztVerifiedAndRoleBadges(
                                        verified = userPrivate?.verified == true,
                                        badgeType = userPrivate?.verifiedBadgeType ?: "BLUE",
                                        isDevVisible = userPrivate?.developerModeActive != false,
                                        showOwnerLabel = true,
                                        customFlair = userPrivate?.customFlair.orEmpty()
                                    )
                                }
                                Text("Permanent Developer • Anti-Bypass Protected", color = IosCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface1.copy(alpha = 0.85f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = IosVioletNeon, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Mode Developer Publik", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(
                                    if (userPrivate?.developerModeActive != false) "ON • Badge DEV/OWNER & Status Global aktif di publik"
                                    else "OFF • Tampak seperti user normal (Studio tetap terbuka)",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        IosSwitch(
                            checked = userPrivate?.developerModeActive != false,
                            onCheckedChange = onToggleModeActive
                        )
                    }
                }
            }

            item(key = "cat_a") {
                DevCategoryAVerification(
                    currentUser = userPrivate,
                    allUsers = allUsers,
                    allChats = allChats,
                    matchesQuery = ::matchesQuery,
                    onVerifyUser = onVerifyUser,
                    onMassVerify = onMassVerify,
                    onVerifyChat = onVerifyChat
                )
            }

            item(key = "cat_b") {
                DevCategoryBModeration(
                    currentUserId = userPrivate?.userId.orEmpty(),
                    allUsers = allUsers,
                    allChats = allChats,
                    allStories = allStories,
                    matchesQuery = ::matchesQuery,
                    onBanUser = onBanUser,
                    onSuspendUser = onSuspendUser,
                    onToggleShadowBan = onToggleShadowBan,
                    onForceLogoutUser = onForceLogoutUser,
                    onDeleteChat = onDeleteChat,
                    onDeleteStory = onDeleteStory
                )
            }

            item(key = "cat_c") {
                DevCategoryCGlobalComms(
                    appConfig = appConfig,
                    allChats = allChats,
                    announcements = announcements,
                    matchesQuery = ::matchesQuery,
                    onPublishAnnouncement = onPublishAnnouncement,
                    onDeleteAnnouncement = onDeleteAnnouncement,
                    onSendIslandBroadcast = onSendIslandBroadcast,
                    onSendOfficialMessage = onSendOfficialMessage,
                    onForcePinChannel = onForcePinChannel,
                    onUpdateAppConfig = onUpdateAppConfig
                )
            }

            item(key = "cat_d") {
                DevCategoryDFeatureControls(
                    appConfig = appConfig,
                    allUsers = allUsers,
                    allChats = allChats,
                    matchesQuery = ::matchesQuery,
                    onUpdateAppConfig = onUpdateAppConfig,
                    onGrantVip = onGrantVip,
                    onBoostChannel = onBoostChannel,
                    onForceRenameUser = onForceRenameUser
                )
            }

            item(key = "cat_e") {
                DevCategoryEAnalyticsServer(
                    allUsers = allUsers,
                    allChats = allChats,
                    allStories = allStories,
                    reports = reports,
                    auditLogs = auditLogs,
                    matchesQuery = ::matchesQuery,
                    onPurgeExpiredMedia = onPurgeExpiredMedia,
                    onResolveReport = onResolveReport,
                    onExportBackupJson = onExportBackupJson
                )
            }

            item(key = "cat_g") {
                DevCategoryGAdvancedGlobalControls(
                    appConfig = appConfig,
                    allUsers = allUsers,
                    allChats = allChats,
                    matchesQuery = ::matchesQuery,
                    onUpdateAppConfig = onUpdateAppConfig,
                    onSetCustomFlair = onSetCustomFlair,
                    onForceAddMember = onForceAddMember,
                    onForceKickMember = onForceKickMember,
                    onSendWarning = onSendWarning,
                    onToggleAutoJoinChat = onToggleAutoJoinChat
                )
            }
        }
    }
}
