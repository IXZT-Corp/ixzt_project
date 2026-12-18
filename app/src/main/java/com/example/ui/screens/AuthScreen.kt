package com.example.ui.screens

import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.SavedAccountStore
import com.example.data.switchOrAddGoogleAccount
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.iosPressScale
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.OledBlack

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val credentialManager = remember { CredentialManager.create(context) }

    val savedAccounts = remember { SavedAccountStore.getAccounts(context) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isCreatingAccount by remember { mutableStateOf(false) }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val contentAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(300),
        label = "auth_fade"
    )
    val contentOffset by animateFloatAsState(
        targetValue = if (appeared) 0f else 22f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "auth_slide"
    )

    val fieldShape = RoundedCornerShape(16.dp)
    val fieldBg = Color(0xFF141416)
    val fieldBorderBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.06f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp, vertical = 24.dp)
                .alpha(contentAlpha)
                .graphicsLayer { translationY = contentOffset },
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Sign in\nto iXZT.",
                color = Color.White,
                fontSize = 42.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Minimalist. Encrypted. Fast.",
                color = Color(0xFF8E8E93),
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Email Address Glass Field
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(fieldShape)
                    .background(fieldBg)
                    .border(0.75.dp, fieldBorderBrush, fieldShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Email",
                    tint = Color(0xFF8E8E93),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                BasicTextField(
                    value = emailInput,
                    onValueChange = {
                        emailInput = it
                        authError = null
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(Color.White),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = Color.White,
                        fontSize = 15.sp
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (emailInput.isEmpty()) {
                                Text(
                                    text = "Email Address",
                                    color = Color(0xFF7A7A80),
                                    fontSize = 15.sp
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .testTag("auth_email_input")
                        .weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Password / Passkey Glass Field with working Eye toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(fieldShape)
                    .background(fieldBg)
                    .border(0.75.dp, fieldBorderBrush, fieldShape)
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Password",
                    tint = Color(0xFF8E8E93),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                BasicTextField(
                    value = passwordInput,
                    onValueChange = {
                        passwordInput = it
                        authError = null
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(Color.White),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = Color.White,
                        fontSize = 15.sp
                    ),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (passwordInput.isEmpty()) {
                                Text(
                                    text = "Password",
                                    color = Color(0xFF7A7A80),
                                    fontSize = 15.sp
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .testTag("auth_password_input")
                        .weight(1f)
                )
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier
                        .testTag("auth_password_visibility_toggle")
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (passwordVisible) "Sembunyikan Password" else "Lihat Password",
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = authError != null,
                enter = fadeIn(tween(150)) + slideInVertically { -it / 2 }
            ) {
                Text(
                    text = authError.orEmpty(),
                    color = IosCrimson,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            val continueInteraction = remember { MutableInteractionSource() }
            GoogleSignInButton(
                onAuthSuccess = onAuthSuccess,
                onAuthError = { authError = it },
                label = "Continue",
                onValidateBeforeSignIn = {
                    val trimmed = emailInput.trim()
                    if (trimmed.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
                        authError = "Format alamat email tidak valid."
                        false
                    } else {
                        authError = null
                        true
                    }
                },
                modifier = Modifier.iosPressScale(continueInteraction, pressedScale = 0.98f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            val createInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_ixzt_id_button")
                    .minimumInteractiveComponentSize()
                    .iosPressScale(createInteraction, pressedScale = 0.97f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = createInteraction,
                        indication = null,
                        enabled = !isCreatingAccount
                    ) {
                        authError = null
                        isCreatingAccount = true
                        switchOrAddGoogleAccount(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isCreatingAccount = false
                                onAuthSuccess()
                            },
                            onAuthError = { err ->
                                isCreatingAccount = false
                                authError = err
                            }
                        )
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isCreatingAccount) "Memilih Akun Google..." else "Create a new iXZT ID",
                    color = Color(0xFF9E9EA6),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (savedAccounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedAccounts.forEach { acc ->
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF141416))
                                .border(0.6.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .clickable {
                                    emailInput = acc.email
                                    authError = null
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(acc.avatarEmoji.ifBlank { "⚡" }, fontSize = 13.sp)
                            Text(
                                text = "@${acc.username}",
                                color = Color(0xFFC4C4CC),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
