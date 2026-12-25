package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.decodeBase64ToImageBitmap
import com.example.core.encodeProfileImageUri
import com.example.data.SavedAccountStore
import com.example.data.signOutUser
import com.example.data.switchOrAddGoogleAccount
import com.example.model.IxztExtendedSettings
import com.example.model.UserPrivate
import com.example.model.UsernameCheckResult
import com.example.ui.components.IxztAvatarView
import com.example.ui.components.SecureSurfaceEffect
import com.example.ui.components.XztQrCodeCard
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import kotlinx.coroutines.launch

@Composable
fun AccountSettingsScreen(
    userPrivate: UserPrivate?,
    ext: IxztExtendedSettings,
    usernameCheckResult: UsernameCheckResult = UsernameCheckResult.Idle,
    initialOpenProfileEditor: Boolean = false,
    onBack: () -> Unit,
    onCheckUsername: (String) -> Unit,
    onResetUsernameCheck: () -> Unit = {},
    onSaveProfile: (
        displayName: String,
        username: String,
        bio: String,
        avatarEmoji: String,
        avatarPhotoBase64: String,
        bannerPhotoBase64: String
    ) -> Unit,
    onUpdateExtended: ((IxztExtendedSettings) -> IxztExtendedSettings) -> Unit,
    onAccountSwitched: () -> Unit,
    onDeleteAccount: (() -> Unit) -> Unit,
    onToast: (String) -> Unit,
    onSensitiveSurfaceChange: (Boolean) -> Unit = {}
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val palette = LocalIxztPalette.current
    val savedAccounts = remember(userPrivate?.userId) { SavedAccountStore.getAccounts(context) }

    var showProfileEditor by remember(initialOpenProfileEditor) { mutableStateOf(initialOpenProfileEditor) }
    var showProfileQrCard by remember { mutableStateOf(false) }
    var showTwoStepDialog by remember { mutableStateOf(false) }
    var showEmailDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAccountsDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SettingsSubScreenTopBar("Akun & Keamanan", "@${userPrivate?.username ?: "ixzt"} • ${userPrivate?.xztId ?: ""}", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                IosGroupedSection(header = "Identitas & Multi-Akun") {
                    IosNavRow(
                        icon = Icons.Rounded.PersonAdd,
                        iconBg = IosBlue,
                        title = "Add / Switch Account",
                        subtitle = "${savedAccounts.size} akun tersimpan di perangkat",
                        trailingValue = "Kelola",
                        onClick = { showAccountsDialog = true }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.AlternateEmail,
                        iconBg = IosVioletNeon,
                        title = "Edit @Username & Profil",
                        subtitle = "@${userPrivate?.username ?: "-"} • ${userPrivate?.displayName ?: "-"}",
                        onClick = { showProfileEditor = true }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Email,
                        iconBg = IosCyan,
                        title = "Email Address",
                        subtitle = ext.backupEmail.ifBlank { userPrivate?.email?.ifBlank { "Belum diatur" } ?: "Belum diatur" },
                        onClick = { showEmailDialog = true }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Keamanan & Autentikasi") {
                    IosToggleRow(
                        icon = Icons.Rounded.Key,
                        iconBg = IosEmerald,
                        title = "Passkeys (Credential Manager)",
                        subtitle = "Masuk biometrik tanpa kata sandi",
                        checked = ext.passkeysEnabled,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(passkeysEnabled = v) } }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Password,
                        iconBg = IosAmber,
                        title = "Change Password / Google Auth",
                        subtitle = "Dikelola via Google Credential Manager",
                        onClick = { showPasswordDialog = true }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Pin,
                        iconBg = IosBlue,
                        title = "Two-Step Verification (PIN 6 Digit)",
                        subtitle = if (ext.twoStepPin.length == 6) "Aktif (••••••)" else "Belum aktif",
                        trailingValue = if (ext.twoStepPin.length == 6) "Aktif" else "Atur",
                        onClick = { showTwoStepDialog = true }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = IosVioletNeon,
                        title = "Security Notifications",
                        subtitle = "Peringatan saat kunci enkripsi atau perangkat berubah",
                        checked = ext.securityNotifications,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(securityNotifications = v) } }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Kreator & Data Akun") {
                    IosToggleRow(
                        icon = Icons.Rounded.BusinessCenter,
                        iconBg = IosCyan,
                        title = "Creator / Business Tools",
                        subtitle = "Aktifkan statistik jangkauan channel & tautan cepat",
                        checked = ext.creatorToolsEnabled,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(creatorToolsEnabled = v) } }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Download,
                        iconBg = IosEmerald,
                        title = "Request Account Info (JSON)",
                        subtitle = "Ekspor profil, pengaturan & metadata ke clipboard",
                        onClick = {
                            val json = """{"uid":"${userPrivate?.userId}","xztId":"${userPrivate?.xztId}","username":"@${userPrivate?.username}","displayName":"${userPrivate?.displayName}","email":"${userPrivate?.email}","language":"${userPrivate?.appLanguage}","settings":${ext.toJson()}}"""
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("iXZT Account Export", json))
                            onToast("Ekspor data akun JSON disalin ke clipboard")
                        }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.DeleteForever,
                        iconBg = IosCrimson,
                        title = "Delete Account",
                        subtitle = "Hapus profil Cloud & keluar dari iXZT",
                        titleColor = IosCrimson,
                        onClick = { showDeleteConfirm = true }
                    )
                }
            }
        }
    }

    if (showAccountsDialog) {
        AlertDialog(
            onDismissRequest = { showAccountsDialog = false },
            containerColor = palette.surface1,
            title = { Text("Kelola Multi-Akun iXZT", color = palette.textPrimary) },
            text = {
                SecureSurfaceEffect(enabled = true, onSensitiveSurfaceChange = onSensitiveSurfaceChange)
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
                                        showAccountsDialog = false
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
                            showAccountsDialog = false
                            switchOrAddGoogleAccount(context, credentialManager, scope, onAccountSwitched) { err -> onToast(err) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("+ Tambah Akun Google Baru")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountsDialog = false }) { Text("Tutup", color = palette.accent) }
            }
        )
    }

    if (showProfileEditor) {
        var displayName by remember(userPrivate?.userId, showProfileEditor) { mutableStateOf(userPrivate?.displayName ?: "") }
        var username by remember(userPrivate?.userId, showProfileEditor) { mutableStateOf(userPrivate?.username ?: "") }
        var bio by remember(userPrivate?.userId, showProfileEditor) { mutableStateOf(userPrivate?.bio ?: "") }
        var avatarEmoji by remember(userPrivate?.userId, showProfileEditor) { mutableStateOf(userPrivate?.avatarEmoji ?: "⚡") }
        var avatarPhotoBase64 by remember(userPrivate?.userId, showProfileEditor) { mutableStateOf(userPrivate?.avatarPhotoBase64 ?: "") }
        var bannerPhotoBase64 by remember(userPrivate?.userId, showProfileEditor) { mutableStateOf(userPrivate?.bannerPhotoBase64 ?: "") }

        val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val encoded = encodeProfileImageUri(context, uri, isBanner = false)
                    if (!encoded.isNullOrBlank()) {
                        avatarPhotoBase64 = encoded
                        onToast("Foto profil dipilih dari galeri")
                    } else {
                        onToast("Gagal memproses foto profil")
                    }
                }
            }
        }
        val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val encoded = encodeProfileImageUri(context, uri, isBanner = true)
                    if (!encoded.isNullOrBlank()) {
                        bannerPhotoBase64 = encoded
                        onToast("Banner profil dipilih dari galeri")
                    } else {
                        onToast("Gagal memproses banner profil")
                    }
                }
            }
        }

        val bannerBmp = remember(bannerPhotoBase64) { decodeBase64ToImageBitmap(bannerPhotoBase64) }
        val currentHandle = (userPrivate?.username ?: "").trim().lowercase()
        val isUsernameChanged = username.trim().lowercase() != currentHandle
        val canSaveProfile = displayName.isNotBlank() &&
            username.length >= 3 &&
            (!isUsernameChanged || usernameCheckResult is UsernameCheckResult.Available)

        AlertDialog(
            onDismissRequest = {
                onResetUsernameCheck()
                showProfileEditor = false
            },
            containerColor = palette.surface1,
            title = { Text("Edit Profil iXZT", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Banner behind circular profile photo
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            palette.accent.copy(alpha = 0.72f),
                                            palette.accentSecondary.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                                .clickable {
                                    bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                        ) {
                            if (bannerBmp != null) {
                                Image(
                                    bitmap = bannerBmp,
                                    contentDescription = "Banner Profil",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (bannerPhotoBase64.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.6f))
                                            .clickable { bannerPhotoBase64 = "" }
                                            .padding(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Hapus Banner", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.Black.copy(alpha = 0.6f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text("Banner", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(palette.surface1)
                                .border(2.dp, palette.accent, CircleShape)
                                .clickable {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .padding(3.dp)
                        ) {
                            IxztAvatarView(
                                avatarPhotoBase64 = avatarPhotoBase64,
                                avatarEmoji = avatarEmoji,
                                sizeDp = 70.dp,
                                fontSizeSp = 30.sp
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                                    .border(1.5.dp, palette.surface1, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Pilih Foto", tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Foto Galeri", fontSize = 12.sp)
                        }
                        if (avatarPhotoBase64.isNotBlank()) {
                            TextButton(
                                onClick = { avatarPhotoBase64 = "" }
                            ) {
                                Text("Hapus Foto", color = IosCrimson, fontSize = 12.sp)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("⚡", "🦊", "🚀", "💎", "🎧", "🐉").forEach { em ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (avatarEmoji == em && avatarPhotoBase64.isBlank()) palette.accent.copy(alpha = 0.25f) else palette.surface2)
                                    .clickable { avatarEmoji = em }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) { Text(em, fontSize = 18.sp) }
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Nama Profil") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            val clean = it.lowercase().removePrefix("@").replace(Regex("[^a-z0-9._]"), "")
                            username = clean
                            onCheckUsername(clean)
                        },
                        label = { Text("@username Unik") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = when (usernameCheckResult) {
                            UsernameCheckResult.Available -> "✓ @$username tersedia"
                            UsernameCheckResult.Checking -> "Memeriksa ketersediaan @$username..."
                            UsernameCheckResult.Taken -> "✗ @$username sudah dipakai pengguna lain"
                            UsernameCheckResult.Invalid -> "✗ Gunakan 3–24 karakter (a-z, 0-9, ., _)"
                            UsernameCheckResult.NotLoggedIn -> "⚠ Masuk akun dulu untuk mengubah username"
                            is UsernameCheckResult.NetworkError -> "⚠ ${usernameCheckResult.message}"
                            UsernameCheckResult.Idle -> "Link Anda: ixzt.app/u/@$username"
                        },
                        color = when (usernameCheckResult) {
                            UsernameCheckResult.Available -> IosEmerald
                            UsernameCheckResult.Taken,
                            UsernameCheckResult.Invalid -> IosCrimson
                            UsernameCheckResult.NotLoggedIn,
                            is UsernameCheckResult.NetworkError -> IosAmber
                            UsernameCheckResult.Checking,
                            UsernameCheckResult.Idle -> palette.textSecondary
                        },
                        fontSize = 11.sp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = { showProfileQrCard = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lihat QR Code & Bagikan Link Profil", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(displayName, username, bio, avatarEmoji, avatarPhotoBase64, bannerPhotoBase64)
                        onResetUsernameCheck()
                        showProfileEditor = false
                    },
                    enabled = canSaveProfile,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onResetUsernameCheck()
                        showProfileEditor = false
                    }
                ) { Text("Batal") }
            }
        )
    }

    if (showProfileQrCard) {
        AlertDialog(
            onDismissRequest = { showProfileQrCard = false },
            containerColor = palette.surface1,
            title = { Text("Kartu QR & Link Profil", color = palette.textPrimary) },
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
                TextButton(onClick = { showProfileQrCard = false }) { Text("Tutup", color = palette.accent) }
            }
        )
    }

    if (showTwoStepDialog) {
        var pin by remember { mutableStateOf(ext.twoStepPin) }
        AlertDialog(
            onDismissRequest = { showTwoStepDialog = false },
            containerColor = palette.surface1,
            title = { Text("Verifikasi 2 Langkah (PIN 6 Digit)", color = palette.textPrimary) },
            text = {
                SecureSurfaceEffect(enabled = true, onSensitiveSurfaceChange = onSensitiveSurfaceChange)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text("Masukkan 6 Digit PIN") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pin.length == 6 || pin.isEmpty()) {
                            onUpdateExtended { it.copy(twoStepPin = pin) }
                            onToast(if (pin.length == 6) "Two-Step Verification aktif" else "Two-Step Verification dimatikan")
                            showTwoStepDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onUpdateExtended { it.copy(twoStepPin = "") }
                    showTwoStepDialog = false
                }) { Text("Matikan", color = IosCrimson) }
            }
        )
    }

    if (showEmailDialog) {
        var email by remember { mutableStateOf(ext.backupEmail.ifBlank { userPrivate?.email ?: "" }) }
        AlertDialog(
            onDismissRequest = { showEmailDialog = false },
            containerColor = palette.surface1,
            title = { Text("Email Pemulihan Akun", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Alamat Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateExtended { it.copy(backupEmail = email.trim()) }
                        showEmailDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showEmailDialog = false }) { Text("Batal") } }
        )
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            containerColor = palette.surface1,
            title = { Text("Keamanan Kata Sandi", color = palette.textPrimary) },
            text = {
                Text(
                    "Akun iXZT Anda diamankan dengan Google Identity & Passkey hardware-backed melalui Credential Manager. Kelola kata sandi utama melalui Pengaturan Akun Google atau aktifkan Passkeys & PIN 6 Digit di atas.",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = { TextButton(onClick = { showPasswordDialog = false }) { Text("Mengerti", color = palette.accent) } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.surface1,
            title = { Text("Hapus Akun iXZT?", color = IosCrimson) },
            text = { Text("Profil publik dan pengaturan pribadi Anda di Cloud akan dihapus permanen. Lanjutkan?", color = palette.textSecondary, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount {
                            signOutUser(credentialManager, scope, onSignOutComplete = {})
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IosCrimson)
                ) { Text("Hapus Permanen") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") } }
        )
    }
}
