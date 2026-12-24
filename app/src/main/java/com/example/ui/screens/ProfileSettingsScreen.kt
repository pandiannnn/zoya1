package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassStatusPill
import com.example.ui.theme.LocalZoyaGlass

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    user: UserProfile,
    themeOverride: ThemePreference,
    exportedJson: String?,
    onUpdateName: (String) -> Unit,
    onUpdatePhotoUri: (String) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleMfa: (Boolean, (String?) -> Unit) -> Unit,
    onExportData: () -> Unit,
    onDismissExport: () -> Unit,
    onOpenCreatorAdmin: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    val context = LocalContext.current
    val glass = LocalZoyaGlass.current
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var mfaSecretBanner by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            onUpdatePhotoUri(uri.toString())
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("profile_settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp), elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(72.dp).clip(CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!user.photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = user.photoUri,
                                contentDescription = "User profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Person,
                                        contentDescription = "Default profile avatar",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.displayName, style = MaterialTheme.typography.titleLarge)
                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        GlassStatusPill(
                            label = user.role.label,
                            dotColor = when (user.role) {
                                UserRole.CREATOR -> glass.glowPrimary
                                UserRole.ADMIN -> glass.accentViolet
                                UserRole.USER -> glass.positive
                            },
                        )
                    }
                    IconButton(onClick = { showEditNameDialog = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit display name")
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("pick_profile_photo_button"),
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Change Profile Photo")
                }
            }
        }

        if (user.role == UserRole.CREATOR || user.role == UserRole.ADMIN) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .testTag("open_creator_admin_card"),
                    elevated = true,
                    onClick = onOpenCreatorAdmin,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Creator Super Admin Dashboard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "RBAC users, roles, AI/voice config, feature flags & security logs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemePreference.entries.forEach { pref ->
                        FilterChip(
                            selected = themeOverride == pref,
                            onClick = { onSelectTheme(pref) },
                            label = { Text(pref.displayName) },
                            modifier = Modifier.testTag("theme_chip_${pref.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Multi-Factor Auth (TOTP)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (user.role == UserRole.CREATOR) "Required for Creator Super Admin" else "Add 6-digit code protection on sign-in",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = user.mfaEnabled,
                        onCheckedChange = { enabled ->
                            onToggleMfa(enabled) { newSecret -> mfaSecretBanner = newSecret }
                        },
                        enabled = user.role != UserRole.CREATOR,
                    )
                }
                mfaSecretBanner?.let { secret ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "MFA Authenticator Key (save securely): $secret",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.positive,
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("Privacy & Data Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onExportData,
                        modifier = Modifier.weight(1f).testTag("export_data_button"),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        modifier = Modifier.weight(1f).testTag("logout_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
                if (user.role != UserRole.CREATOR) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.danger),
                        modifier = Modifier.fillMaxWidth().testTag("delete_account_button"),
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete My Account & Data")
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("About ZOYA", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("App Creators: ${stringResource(R.string.creator_names)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text("Version 1.0 • Liquid Glass Compose Architecture", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showEditNameDialog) {
        var nameDraft by remember { mutableStateOf(user.displayName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Update Display Name") },
            text = { OutlinedTextField(value = nameDraft, onValueChange = { nameDraft = it }, label = { Text("Display name") }, singleLine = true) },
            confirmButton = {
                Button(
                    enabled = nameDraft.trim().length >= 2,
                    onClick = {
                        onUpdateName(nameDraft.trim())
                        showEditNameDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") } },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account Permanently?") },
            text = { Text("Your profile, private chat history, reminders, and voice settings will be erased from this device.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = glass.danger),
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }

    exportedJson?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissExport,
            title = { Text("Personal Data Export") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = json.take(2400) + if (json.length > 2400) "\n... (truncated in preview; share full archive)" else "",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "ZOYA Data Export")
                        putExtra(Intent.EXTRA_TEXT, json)
                    }
                    try {
                        context.startActivity(Intent.createChooser(shareIntent, "Share ZOYA Export"))
                    } catch (_: Exception) {
                    }
                    onDismissExport()
                }) { Text("Share JSON") }
            },
            dismissButton = { TextButton(onClick = onDismissExport) { Text("Close") } },
        )
    }
}
