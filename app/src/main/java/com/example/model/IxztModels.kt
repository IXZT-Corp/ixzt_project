package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccentTheme(val label: String) {
    IOS_BLUE("iOS Blue"),
    VIOLET_NEON("Cyber Purple"),
    EMERALD("Emerald"),
    CRIMSON("Crimson"),
    MONOCHROME("Monochrome");

    companion object {
        fun fromRaw(raw: String?): AccentTheme =
            entries.firstOrNull { it.name == raw } ?: IOS_BLUE
    }
}

enum class BubbleStyle(val label: String) {
    SOLID("Solid"),
    GRADIENT("Gradient"),
    GLASS("Glass");

    companion object {
        fun fromRaw(raw: String?): BubbleStyle =
            entries.firstOrNull { it.name == raw } ?: SOLID
    }
}

enum class PrivacyLevel(val label: String) {
    EVERYONE("Semua Orang"),
    CONTACTS("Kontak"),
    NOBODY("Tidak Ada");

    companion object {
        fun fromRaw(raw: String?): PrivacyLevel =
            entries.firstOrNull { it.name == raw } ?: EVERYONE
    }
}

enum class DirectChatPermission(val label: String) {
    EVERYONE("Izinkan Siapa Saja"),
    APPROVAL("Harus Disetujui");

    companion object {
        fun fromRaw(raw: String?): DirectChatPermission =
            entries.firstOrNull { it.name == raw } ?: EVERYONE
    }
}

enum class ChatType {
    DIRECT, GROUP, CHANNEL, AI_SPACE, SAVED;

    companion object {
        fun fromRaw(raw: String?): ChatType =
            entries.firstOrNull { it.name == raw } ?: DIRECT
    }
}

enum class MessageType {
    TEXT, VOICE_NOTE, IMAGE, VIDEO, FILE, STICKER, GAME_EVENT, LOCATION, POLL;

    companion object {
        fun fromRaw(raw: String?): MessageType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class GameType(val label: String) {
    NONE("Tidak Ada"),
    TICTACTOE("Tic-Tac-Toe"),
    RPS("Suit / RPS"),
    WORDGUESS("Tebak Kata");

    companion object {
        fun fromRaw(raw: String?): GameType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

object IxztOwnerPrivilege {
    const val OWNER_EMAIL = "xaztanvardigo@gmail.com"
    const val OFFICIAL_COMMUNITY_ID = "ixzt_komunitas_official"
    const val OFFICIAL_COMMUNITY_TITLE = "iXZT komunitas"
    const val OFFICIAL_CHANNEL_ID = "ixzt_official_channel"
    const val OFFICIAL_CHANNEL_TITLE = "iXZT - OFFICIAL"
    const val OFFICIAL_CHANNEL_HANDLE = "ixzt_official"
    const val ROLE_PERMANENT_DEVELOPER = "permanent_developer"

    fun isOwnerEmail(email: String?): Boolean =
        email?.trim().equals(OWNER_EMAIL, ignoreCase = true)
}

enum class VerifiedBadgeType(val label: String) {
    NONE("Tanpa Lencana"),
    BLUE("Centang Biru"),
    GOLD("Lencana Emas"),
    CREATOR("Creator Ungu");

    companion object {
        fun fromRaw(raw: String?): VerifiedBadgeType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val xztId: String = "",
    val username: String = "",
    val displayName: String = "",
    val email: String = "",
    val bio: String = "Available on iXZT",
    val avatarEmoji: String = "⚡",
    val avatarPhotoBase64: String = "",
    val bannerPhotoBase64: String = "",
    val ghostMode: Boolean = false,
    val antiDeleteEnabled: Boolean = true,
    val readReceiptsEnabled: Boolean = true,
    val lastSeenVisibility: String = "EVERYONE",
    val avatarVisibility: String = "EVERYONE",
    val bioVisibility: String = "EVERYONE",
    val groupAddPermission: String = "EVERYONE",
    val chatLockPin: String = "",
    val accentTheme: String = "IOS_BLUE",
    val bubbleStyle: String = "SOLID",
    val bubbleCornerRadius: Long = 18L,
    val wallpaperId: String = "OLED_PURE",
    val darkModeEnabled: Boolean = true,
    val blockedUserIds: List<String> = emptyList(),
    val pinnedChatIds: List<String> = emptyList(),
    val contactUids: List<String> = emptyList(),
    val directChatPermission: String = "EVERYONE",
    val appLanguage: String = "id",
    val customLists: List<String> = emptyList(),
    val settingsBlobJson: String = "",
    val role: String = "USER",
    val developer: Boolean = false,
    val developerModeActive: Boolean = true,
    val verified: Boolean = false,
    val verifiedBadgeType: String = "NONE",
    val banned: Boolean = false,
    val banReason: String = "",
    val suspendedUntilEpochMs: Long = 0L,
    val shadowBanned: Boolean = false,
    val forceLogoutAtEpochMs: Long = 0L,
    val vipGranted: Boolean = false,
    val customFlair: String = "",
    val devWarningMessage: String = "",
    val devWarningNonce: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val xztId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarEmoji: String = "⚡",
    val avatarPhotoBase64: String = "",
    val bannerPhotoBase64: String = "",
    val onlineStatus: String = "ONLINE",
    val discoverable: Boolean = true,
    val directChatPermission: String = "EVERYONE",
    val developer: Boolean = false,
    val developerModeActive: Boolean = true,
    val verified: Boolean = false,
    val verifiedBadgeType: String = "NONE",
    val vipGranted: Boolean = false,
    val customFlair: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val chatType: String = "DIRECT",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val publicChannel: Boolean = false,
    val inviteCode: String = "",
    val description: String = "",
    val channelHandle: String = "",
    val verified: Boolean = false,
    val verifiedBadgeType: String = "NONE",
    val systemGroup: Boolean = false,
    val forcePinned: Boolean = false,
    val boostScore: Long = 0L,
    val onlyAdminsCanPost: Boolean = false,
    val moderatorUids: List<String> = emptyList(),
    val avatarEmoji: String = "💬",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageAt: Timestamp? = null,
    val pinnedMessageIds: List<String> = emptyList(),
    val disappearTimerSeconds: Long = 0L,
    val locked: Boolean = false,
    val typingUids: List<String> = emptyList(),
    val recordingUids: List<String> = emptyList(),
    val watchPartyUrl: String = "",
    val watchPartyTitle: String = "",
    val watchPartyPlaying: Boolean = false,
    val watchPartyPositionMs: Long = 0L,
    val watchPartyUpdatedBy: String = "",
    val activeGameType: String = "NONE",
    val activeGameState: String = "",
    val activeGameTurnUid: String = "",
    val activeGameScoreSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val authorUid: String = "",
    val senderType: String = "USER",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val messageType: String = "TEXT",
    val text: String = "",
    val mediaTitle: String = "",
    val mediaMimeOrExt: String = "",
    val mediaSizeBytes: Long = 0L,
    val mediaDataBase64: String = "",
    val mediaUrl: String = "",
    val hdOriginal: Boolean = false,
    val viewOnce: Boolean = false,
    val viewOnceOpened: Boolean = false,
    val viewedByUids: List<String> = emptyList(),
    val voiceDurationSec: Long = 0L,
    val voiceWaveform: List<Long> = emptyList(),
    val replyToMessageId: String = "",
    val replyToPreview: String = "",
    val replyToSender: String = "",
    val edited: Boolean = false,
    val pinned: Boolean = false,
    val deletedForAll: Boolean = false,
    val deliveryStatus: String = "SENT",
    val readByUids: List<String> = emptyList(),
    val reactionEntries: List<String> = emptyList(),
    val pollOptions: List<String> = emptyList(),
    val pollVotes: List<String> = emptyList(),
    val locationLat: Double = 0.0,
    val locationLng: Double = 0.0,
    val locationAddress: String = "",
    val liveExpiresAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduledMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chatId: String = "",
    val text: String = "",
    val scheduledForEpochMs: Long = 0L,
    val status: String = "PENDING",
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val lastError: String? = null,
    val sentAt: Long? = null,
    val idempotencyKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeletedVaultItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chatId: String = "",
    val chatTitle: String = "",
    val originalSender: String = "",
    val originalText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryPost(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorAvatarEmoji: String = "✨",
    val caption: String = "",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val backgroundPreset: String = "VIOLET_GLASS",
    val fontStyle: String = "DISPLAY",
    val imageBase64: String = "",
    val viewerUids: List<String> = emptyList(),
    val boosted: Boolean = false,
    val active: Boolean = true,
    val globalDevStatus: Boolean = false,
    val authorVerified: Boolean = false,
    val authorVerifiedBadgeType: String = "NONE",
    val authorDevVisible: Boolean = false,
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "global",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val minAppVersionCode: Long = 1L,
    val forceUpdateEnabled: Boolean = false,
    val updateTitle: String = "",
    val updateNotes: String = "",
    val videoCallEnabled: Boolean = true,
    val voiceCallEnabled: Boolean = true,
    val viewOnceEnabled: Boolean = true,
    val channelCreateEnabled: Boolean = true,
    val maxUploadMbUser: Long = 50L,
    val vipAllThemesFree: Boolean = false,
    val vipAllIconsFree: Boolean = false,
    val officialPinnedChannelId: String = "",
    val blockedKeywords: List<String> = emptyList(),
    val globalIslandTitle: String = "",
    val globalIslandBody: String = "",
    val globalIslandNonce: Long = 0L,
    val globalTickerText: String = "",
    val globalSlowModeSeconds: Long = 0L,
    val storyCreateEnabled: Boolean = true,
    val aiAssistantEnabled: Boolean = true,
    val mediaUploadEnabled: Boolean = true,
    val globalScreenshotBlocked: Boolean = false,
    val registrationLocked: Boolean = false,
    val registrationLockedMessage: String = "",
    val forcedAccentTheme: String = "NONE",
    val onlyVerifiedCanPostCommunity: Boolean = false,
    val autoJoinChatIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GlobalAnnouncement(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val title: String = "",
    val body: String = "",
    val actionLabel: String = "",
    val actionDeepLink: String = "",
    val imageBase64: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeveloperReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val targetType: String = "FEEDBACK",
    val targetId: String = "",
    val targetName: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeveloperAuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetId: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val calleeUid: String = "",
    val participantUids: List<String> = emptyList(),
    val callType: String = "VOICE",
    val status: String = "RINGING",
    val offerSdp: String = "",
    val answerSdp: String = "",
    val muted: Boolean = false,
    val videoEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromUsername: String = "",
    val fromAvatarEmoji: String = "⚡",
    val toUid: String = "",
    val toName: String = "",
    val toUsername: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SavedAccountEntry(
    val uid: String,
    val email: String,
    val displayName: String,
    val username: String,
    val xztId: String,
    val avatarEmoji: String
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface UsernameCheckResult {
    data object Idle : UsernameCheckResult
    data object Checking : UsernameCheckResult
    data object Available : UsernameCheckResult
    data object Taken : UsernameCheckResult
    data object Invalid : UsernameCheckResult
    data class NetworkError(val message: String) : UsernameCheckResult
}

sealed interface DynamicIslandEvent {
    data object Idle : DynamicIslandEvent
    data class IncomingBanner(val sender: String, val preview: String, val chatId: String) : DynamicIslandEvent
    data class ActiveCall(val peerName: String, val callType: String, val elapsedSec: Int) : DynamicIslandEvent
    data class PlayingVoiceNote(val title: String, val speed: Float, val isPaused: Boolean = false) : DynamicIslandEvent
    data class LiveStatus(val label: String, val recording: Boolean) : DynamicIslandEvent
    data class CloudSync(val message: String) : DynamicIslandEvent
}

data class IxztSticker(val code: String, val emoji: String, val label: String)
data class StoryMusicTrack(val title: String, val artist: String, val bpmLabel: String)

object IxztCatalog {
    val quickEmojis = listOf("❤️", "👍", "😂", "😮", "😢", "🔥")

    val stickers = listOf(
        IxztSticker("STK_ROCKET", "🚀", "Meluncur"),
        IxztSticker("STK_SPARK", "✨", "Vibes"),
        IxztSticker("STK_GHOST", "👻", "Ghosting"),
        IxztSticker("STK_PARTY", "🥳", "Watch Party"),
        IxztSticker("STK_SHIELD", "🛡️", "Encrypted"),
        IxztSticker("STK_CROWN", "👑", "Legend"),
        IxztSticker("STK_HEART", "💜", "iXZT Love"),
        IxztSticker("STK_BRAIN", "🧠", "@ai Genius")
    )

    val musicTracks = listOf(
        StoryMusicTrack("Midnight Pulse", "iXZT Synth", "118 BPM"),
        StoryMusicTrack("Glass Horizon", "Luna Waves", "96 BPM"),
        StoryMusicTrack("OLED Dreams", "Kairo Beats", "124 BPM"),
        StoryMusicTrack("Neon Drift", "Vespera", "110 BPM")
    )

    val wallpapers = listOf(
        "OLED_PURE" to "OLED True Black",
        "NEBULA_AURORA" to "Galaksi Nebula HD",
        "DOODLE_SPACE" to "Pola Doodle Luar Angkasa",
        "DOODLE_MATH" to "Pola Doodle Rumus Sains",
        "DOODLE_GAMING" to "Pola Doodle Gaming",
        "DOODLE_NATURE" to "Pola Doodle Alam",
        "SAPPHIRE_GRID" to "Gradasi Sapphire",
        "VIOLET_MIST" to "Gradasi Violet Neon"
    )
}

@Keep
data class IxztExtendedSettings(
    // Account
    val twoStepPin: String = "",
    val passkeysEnabled: Boolean = true,
    val securityNotifications: Boolean = true,
    val creatorToolsEnabled: Boolean = false,
    val backupEmail: String = "",
    // Privacy
    val statusPrivacy: String = "CONTACTS",
    val statusExcludedCount: Int = 0,
    val defaultDisappearSeconds: Long = 0L,
    val liveLocationSharing: Boolean = false,
    val silenceUnknownCallers: Boolean = false,
    val appLockEnabled: Boolean = false,
    val hideCallIp: Boolean = true,
    val disableLinkPreviews: Boolean = false,
    // Chats
    val themeMode: String = "DARK", // DARK, LIGHT, SYSTEM
    val enterIsSend: Boolean = false,
    val mediaVisibility: Boolean = true,
    val fontSize: String = "MEDIUM", // SMALL, MEDIUM, LARGE
    val stickerSuggestions: Boolean = true,
    val recentMediaSuggestions: Boolean = true,
    val keepChatsArchived: Boolean = true,
    val lastBackupLabel: String = "Hari ini • Cloud Terenkripsi",
    // Appearance & Wallpaper Studio
    val customAppIcon: String = "DEFAULT",
    val animatedWallpaper: Boolean = true,
    val wallpaperBlur: Float = 0f,
    val wallpaperDim: Float = 0.25f,
    val customBgColorHex: String = "#000000",
    val customBgColor2Hex: String = "#0A192F",
    val customBubbleAccentHex: String = "",
    val wallpaperHasCustomPhoto: Boolean = false,
    val permissionsPrompted: Boolean = false,
    // Notifications
    val conversationTones: Boolean = true,
    val unreadReminders: Boolean = true,
    val msgTone: String = "Tri-tone iOS",
    val msgVibrate: String = "Default",
    val msgHighPriority: Boolean = true,
    val msgReactions: Boolean = true,
    val groupTone: String = "Note",
    val groupVibrate: String = "Short",
    val groupHighPriority: Boolean = true,
    val groupReactions: Boolean = true,
    val callRingtone: String = "Reflection (iOS 17)",
    val callVibrate: String = "Synchronized",
    // Storage & Data
    val useLessDataForCalls: Boolean = false,
    val proxyEnabled: Boolean = false,
    val proxyHost: String = "",
    val mediaUploadQuality: String = "HD", // STANDARD, HD
    val autoDownloadQuality: String = "HD", // STANDARD, HD
    val autoDownloadMobile: String = "Photos",
    val autoDownloadWifi: String = "All Media",
    val autoDownloadRoaming: String = "None",
    val cacheClearedAt: Long = 0L,
    val mutedChatIds: List<String> = emptyList(),
    val autoTranslateChatIds: List<String> = emptyList()
) {
    fun toJson(): String {
        val obj = org.json.JSONObject()
        obj.put("twoStepPin", twoStepPin)
        obj.put("passkeysEnabled", passkeysEnabled)
        obj.put("securityNotifications", securityNotifications)
        obj.put("creatorToolsEnabled", creatorToolsEnabled)
        obj.put("backupEmail", backupEmail)
        obj.put("statusPrivacy", statusPrivacy)
        obj.put("statusExcludedCount", statusExcludedCount)
        obj.put("defaultDisappearSeconds", defaultDisappearSeconds)
        obj.put("liveLocationSharing", liveLocationSharing)
        obj.put("silenceUnknownCallers", silenceUnknownCallers)
        obj.put("appLockEnabled", appLockEnabled)
        obj.put("hideCallIp", hideCallIp)
        obj.put("disableLinkPreviews", disableLinkPreviews)
        obj.put("themeMode", themeMode)
        obj.put("enterIsSend", enterIsSend)
        obj.put("mediaVisibility", mediaVisibility)
        obj.put("fontSize", fontSize)
        obj.put("stickerSuggestions", stickerSuggestions)
        obj.put("recentMediaSuggestions", recentMediaSuggestions)
        obj.put("keepChatsArchived", keepChatsArchived)
        obj.put("lastBackupLabel", lastBackupLabel)
        obj.put("customAppIcon", customAppIcon)
        obj.put("animatedWallpaper", animatedWallpaper)
        obj.put("wallpaperBlur", wallpaperBlur.toDouble())
        obj.put("wallpaperDim", wallpaperDim.toDouble())
        obj.put("customBgColorHex", customBgColorHex)
        obj.put("customBgColor2Hex", customBgColor2Hex)
        obj.put("customBubbleAccentHex", customBubbleAccentHex)
        obj.put("wallpaperHasCustomPhoto", wallpaperHasCustomPhoto)
        obj.put("permissionsPrompted", permissionsPrompted)
        obj.put("conversationTones", conversationTones)
        obj.put("unreadReminders", unreadReminders)
        obj.put("msgTone", msgTone)
        obj.put("msgVibrate", msgVibrate)
        obj.put("msgHighPriority", msgHighPriority)
        obj.put("msgReactions", msgReactions)
        obj.put("groupTone", groupTone)
        obj.put("groupVibrate", groupVibrate)
        obj.put("groupHighPriority", groupHighPriority)
        obj.put("groupReactions", groupReactions)
        obj.put("callRingtone", callRingtone)
        obj.put("callVibrate", callVibrate)
        obj.put("useLessDataForCalls", useLessDataForCalls)
        obj.put("proxyEnabled", proxyEnabled)
        obj.put("proxyHost", proxyHost)
        obj.put("mediaUploadQuality", mediaUploadQuality)
        obj.put("autoDownloadQuality", autoDownloadQuality)
        obj.put("autoDownloadMobile", autoDownloadMobile)
        obj.put("autoDownloadWifi", autoDownloadWifi)
        obj.put("autoDownloadRoaming", autoDownloadRoaming)
        obj.put("cacheClearedAt", cacheClearedAt)
        obj.put("mutedChatIds", org.json.JSONArray(mutedChatIds))
        obj.put("autoTranslateChatIds", org.json.JSONArray(autoTranslateChatIds))
        return obj.toString()
    }

    companion object {
        fun fromJson(raw: String?): IxztExtendedSettings {
            if (raw.isNullOrBlank()) return IxztExtendedSettings()
            return runCatching {
                val obj = org.json.JSONObject(raw)
                val d = IxztExtendedSettings()
                IxztExtendedSettings(
                    twoStepPin = obj.optString("twoStepPin", d.twoStepPin),
                    passkeysEnabled = obj.optBoolean("passkeysEnabled", d.passkeysEnabled),
                    securityNotifications = obj.optBoolean("securityNotifications", d.securityNotifications),
                    creatorToolsEnabled = obj.optBoolean("creatorToolsEnabled", d.creatorToolsEnabled),
                    backupEmail = obj.optString("backupEmail", d.backupEmail),
                    statusPrivacy = obj.optString("statusPrivacy", d.statusPrivacy),
                    statusExcludedCount = obj.optInt("statusExcludedCount", d.statusExcludedCount),
                    defaultDisappearSeconds = obj.optLong("defaultDisappearSeconds", d.defaultDisappearSeconds),
                    liveLocationSharing = obj.optBoolean("liveLocationSharing", d.liveLocationSharing),
                    silenceUnknownCallers = obj.optBoolean("silenceUnknownCallers", d.silenceUnknownCallers),
                    appLockEnabled = obj.optBoolean("appLockEnabled", d.appLockEnabled),
                    hideCallIp = obj.optBoolean("hideCallIp", d.hideCallIp),
                    disableLinkPreviews = obj.optBoolean("disableLinkPreviews", d.disableLinkPreviews),
                    themeMode = obj.optString("themeMode", d.themeMode),
                    enterIsSend = obj.optBoolean("enterIsSend", d.enterIsSend),
                    mediaVisibility = obj.optBoolean("mediaVisibility", d.mediaVisibility),
                    fontSize = obj.optString("fontSize", d.fontSize),
                    stickerSuggestions = obj.optBoolean("stickerSuggestions", d.stickerSuggestions),
                    recentMediaSuggestions = obj.optBoolean("recentMediaSuggestions", d.recentMediaSuggestions),
                    keepChatsArchived = obj.optBoolean("keepChatsArchived", d.keepChatsArchived),
                    lastBackupLabel = obj.optString("lastBackupLabel", d.lastBackupLabel),
                    customAppIcon = obj.optString("customAppIcon", d.customAppIcon),
                    animatedWallpaper = obj.optBoolean("animatedWallpaper", d.animatedWallpaper),
                    wallpaperBlur = obj.optDouble("wallpaperBlur", d.wallpaperBlur.toDouble()).toFloat(),
                    wallpaperDim = obj.optDouble("wallpaperDim", d.wallpaperDim.toDouble()).toFloat(),
                    customBgColorHex = obj.optString("customBgColorHex", d.customBgColorHex),
                    customBgColor2Hex = obj.optString("customBgColor2Hex", d.customBgColor2Hex),
                    customBubbleAccentHex = obj.optString("customBubbleAccentHex", d.customBubbleAccentHex),
                    wallpaperHasCustomPhoto = obj.optBoolean("wallpaperHasCustomPhoto", d.wallpaperHasCustomPhoto),
                    permissionsPrompted = obj.optBoolean("permissionsPrompted", d.permissionsPrompted),
                    conversationTones = obj.optBoolean("conversationTones", d.conversationTones),
                    unreadReminders = obj.optBoolean("unreadReminders", d.unreadReminders),
                    msgTone = obj.optString("msgTone", d.msgTone),
                    msgVibrate = obj.optString("msgVibrate", d.msgVibrate),
                    msgHighPriority = obj.optBoolean("msgHighPriority", d.msgHighPriority),
                    msgReactions = obj.optBoolean("msgReactions", d.msgReactions),
                    groupTone = obj.optString("groupTone", d.groupTone),
                    groupVibrate = obj.optString("groupVibrate", d.groupVibrate),
                    groupHighPriority = obj.optBoolean("groupHighPriority", d.groupHighPriority),
                    groupReactions = obj.optBoolean("groupReactions", d.groupReactions),
                    callRingtone = obj.optString("callRingtone", d.callRingtone),
                    callVibrate = obj.optString("callVibrate", d.callVibrate),
                    useLessDataForCalls = obj.optBoolean("useLessDataForCalls", d.useLessDataForCalls),
                    proxyEnabled = obj.optBoolean("proxyEnabled", d.proxyEnabled),
                    proxyHost = obj.optString("proxyHost", d.proxyHost),
                    mediaUploadQuality = obj.optString("mediaUploadQuality", d.mediaUploadQuality),
                    autoDownloadQuality = obj.optString("autoDownloadQuality", d.autoDownloadQuality),
                    autoDownloadMobile = obj.optString("autoDownloadMobile", d.autoDownloadMobile),
                    autoDownloadWifi = obj.optString("autoDownloadWifi", d.autoDownloadWifi),
                    autoDownloadRoaming = obj.optString("autoDownloadRoaming", d.autoDownloadRoaming),
                    cacheClearedAt = obj.optLong("cacheClearedAt", d.cacheClearedAt),
                    mutedChatIds = obj.optJSONArray("mutedChatIds")?.let { arr ->
                        (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
                    } ?: emptyList(),
                    autoTranslateChatIds = obj.optJSONArray("autoTranslateChatIds")?.let { arr ->
                        (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
                    } ?: emptyList()
                )
            }.getOrDefault(IxztExtendedSettings())
        }
    }
}

