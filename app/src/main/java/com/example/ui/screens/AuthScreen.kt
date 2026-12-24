package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.theme.LocalZoyaGlass
import com.example.ui.viewmodel.AuthUiState

private enum class AuthTab { LOGIN, REGISTER, RECOVER }

@Composable
fun AuthScreen(
    authState: AuthUiState,
    hasCreatorAccount: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    feedbackMessage: String?,
    onLogin: (String, String, String?) -> Unit,
    onRegister: (String, String, String, Boolean) -> Unit,
    onRecover: (String, String, String, (String) -> Unit) -> Unit,
    onCancelMfa: () -> Unit,
    onClearError: () -> Unit,
) {
    val glass = LocalZoyaGlass.current
    var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mfaCode by remember { mutableStateOf("") }
    var recoveryCode by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var newIssuedRecovery by remember { mutableStateOf<String?>(null) }
    var claimCreator by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var revealDemoMfa by remember { mutableStateOf(false) }

    LaunchedEffect(authState) {
        if (authState is AuthUiState.MfaChallenge || authState is AuthUiState.SignedOut) {
            mfaCode = ""
            revealDemoMfa = false
        }
    }

    val orbPreviewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_zoya_orb_art_1798142116755) else null

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = R.drawable.img_zoya_orb_art_1798142116755,
                        contentDescription = "ZOYA liquid glass core",
                        placeholder = orbPreviewPainter,
                        error = orbPreviewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "ZOYA",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Futuristic Voice AI • Multilingual • Local Encrypted Vault",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Creators: ${stringResource(R.string.creator_names)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                Spacer(Modifier.height(20.dp))

                if (authState is AuthUiState.MfaChallenge) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("MFA Verification", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Enter the 6-digit TOTP authenticator code for ${authState.email}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!authState.helperCode.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            if (revealDemoMfa) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, glass.cardBorder),
                                ) {
                                    Text(
                                        text = "On-device authenticator code: ${authState.helperCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            } else {
                                TextButton(onClick = { revealDemoMfa = true }) {
                                    Text("Reveal on-device authenticator code")
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = mfaCode,
                            onValueChange = { if (it.length <= 6) mfaCode = it.filter(Char::isDigit) },
                            label = { Text("6-digit MFA code") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("mfa_code_input"),
                        )
                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(errorMessage, color = glass.danger, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { onLogin(authState.email, password, mfaCode) },
                            enabled = !isBusy && mfaCode.length == 6,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_mfa_button"),
                        ) {
                            Text("Verify & Enter ZOYA")
                        }
                        TextButton(onClick = onCancelMfa, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Cancel")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        FilterChip(
                            selected = activeTab == AuthTab.LOGIN,
                            onClick = { activeTab = AuthTab.LOGIN; newIssuedRecovery = null; onClearError() },
                            label = { Text("Sign In") },
                            modifier = Modifier.testTag("auth_tab_login"),
                        )
                        FilterChip(
                            selected = activeTab == AuthTab.REGISTER,
                            onClick = { activeTab = AuthTab.REGISTER; newIssuedRecovery = null; onClearError() },
                            label = { Text("Register") },
                            modifier = Modifier.testTag("auth_tab_register"),
                        )
                        FilterChip(
                            selected = activeTab == AuthTab.RECOVER,
                            onClick = { activeTab = AuthTab.RECOVER; onClearError() },
                            label = { Text("Recover") },
                            modifier = Modifier.testTag("auth_tab_recover"),
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    GlassCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        AnimatedContent(targetState = activeTab, label = "auth_form") { tab ->
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                when (tab) {
                                    AuthTab.LOGIN -> {
                                        Text("Welcome Back", style = MaterialTheme.typography.titleLarge)
                                        OutlinedTextField(
                                            value = email,
                                            onValueChange = { email = it },
                                            label = { Text("Email address") },
                                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                            modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
                                        )
                                        OutlinedTextField(
                                            value = password,
                                            onValueChange = { password = it },
                                            label = { Text("Password") },
                                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                            trailingIcon = {
                                                IconButton(onClick = { showPassword = !showPassword }) {
                                                    Icon(
                                                        if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                        contentDescription = "Toggle password visibility",
                                                    )
                                                }
                                            },
                                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
                                        )
                                        Button(
                                            onClick = { onLogin(email, password, null) },
                                            enabled = !isBusy,
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("login_submit_button"),
                                        ) {
                                            if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                            else Text("Sign In Securely")
                                        }
                                    }

                                    AuthTab.REGISTER -> {
                                        Text("Create ZOYA Account", style = MaterialTheme.typography.titleLarge)
                                        OutlinedTextField(
                                            value = displayName,
                                            onValueChange = { displayName = it },
                                            label = { Text("Full name") },
                                            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("register_name_input"),
                                        )
                                        OutlinedTextField(
                                            value = email,
                                            onValueChange = { email = it },
                                            label = { Text("Email address") },
                                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                            modifier = Modifier.fillMaxWidth().testTag("register_email_input"),
                                        )
                                        OutlinedTextField(
                                            value = password,
                                            onValueChange = { password = it },
                                            label = { Text("Password (8+ chars & number)") },
                                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            trailingIcon = {
                                                IconButton(onClick = { showPassword = !showPassword }) {
                                                    Icon(
                                                        if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                        contentDescription = "Toggle password visibility",
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().testTag("register_password_input"),
                                        )
                                        if (!hasCreatorAccount) {
                                            FilterChip(
                                                selected = claimCreator,
                                                onClick = { claimCreator = !claimCreator },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                                },
                                                label = { Text("Set up as Creator Super Admin (MFA)") },
                                                modifier = Modifier.testTag("claim_creator_chip"),
                                            )
                                            if (claimCreator) {
                                                Text(
                                                    text = "Creator account enables RBAC management for PAL PANDIAN.I & RATHESH B with mandatory TOTP MFA and no hardcoded passwords.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = { onRegister(displayName, email, password, claimCreator) },
                                            enabled = !isBusy,
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("register_submit_button"),
                                        ) {
                                            if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                            else Text(if (claimCreator) "Create Creator Account" else "Create Account")
                                        }
                                    }

                                    AuthTab.RECOVER -> {
                                        Text("Account Recovery", style = MaterialTheme.typography.titleLarge)
                                        OutlinedTextField(
                                            value = email,
                                            onValueChange = { email = it },
                                            label = { Text("Account email") },
                                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("recover_email_input"),
                                        )
                                        OutlinedTextField(
                                            value = recoveryCode,
                                            onValueChange = { recoveryCode = it },
                                            label = { Text("Recovery code (ZOYA-XXXX-XXXX-XXXX)") },
                                            leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("recover_code_input"),
                                        )
                                        OutlinedTextField(
                                            value = newPassword,
                                            onValueChange = { newPassword = it },
                                            label = { Text("New password") },
                                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                            visualTransformation = PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("recover_password_input"),
                                        )
                                        newIssuedRecovery?.let { code ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = glass.positive.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, glass.positive.copy(alpha = 0.5f)),
                                            ) {
                                                Text(
                                                    text = "New Recovery Code: $code\nSave this securely.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(10.dp),
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                onRecover(email, recoveryCode, newPassword) { nextCode ->
                                                    newIssuedRecovery = nextCode
                                                }
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("recover_submit_button"),
                                        ) {
                                            Text("Reset Password")
                                        }
                                    }
                                }
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(errorMessage, color = glass.danger, style = MaterialTheme.typography.bodySmall)
                        } else if (!feedbackMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(feedbackMessage, color = glass.positive, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Local Room vault protected with PBKDF2-SHA256 & Android Keystore.\nEach user's chats, voice settings & reminders remain isolated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
