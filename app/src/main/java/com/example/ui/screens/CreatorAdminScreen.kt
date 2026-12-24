package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppConfigEntity
import com.example.data.local.AuditLogEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.LogCategory
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassStatusPill
import com.example.ui.theme.LocalZoyaGlass

private enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    USERS("Users & RBAC"),
    CONFIG("System Config"),
    LOGS("Logs"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatorAdminScreen(
    actor: UserProfile,
    users: List<UserProfile>,
    logs: List<AuditLogEntity>,
    appConfig: AppConfigEntity,
    totalMessages: Int,
    onBack: () -> Unit,
    onToggleUserActive: (String, Boolean) -> Unit,
    onUpdateUserRole: (String, UserRole) -> Unit,
    onSaveConfig: (AppConfigEntity) -> Unit,
    onClearLogs: (LogCategory) -> Unit,
) {
    val glass = LocalZoyaGlass.current
    val isCreator = actor.role == UserRole.CREATOR
    val hasAccess = isCreator || actor.role == UserRole.ADMIN
    var selectedTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var selectedLogCategory by remember { mutableStateOf(LogCategory.SECURITY) }

    if (!hasAccess) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Outlined.Security, contentDescription = null, tint = glass.danger)
            Spacer(Modifier.height(10.dp))
            Text("Access Denied", style = MaterialTheme.typography.headlineMedium, color = glass.danger)
            Text("Only the verified Creator Super Admin or appointed Administrators can open this console.")
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Return") }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("creator_admin_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Creator Super Admin", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${stringResource(R.string.creator_names)} • ${actor.role.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        when (selectedTab) {
            AdminTab.OVERVIEW -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp), elevated = true) {
                        Text("System Monitoring", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MetricBox("Users", users.size.toString(), Modifier.weight(1f))
                            MetricBox("Active", users.count { it.isActive }.toString(), Modifier.weight(1f))
                            MetricBox("Messages", totalMessages.toString(), Modifier.weight(1f))
                            MetricBox("Alerts", logs.count { it.severity != "INFO" }.toString(), Modifier.weight(1f))
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp)) {
                        Text("Active Architecture Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text("AI Engine: ${appConfig.aiModelLabel}", style = MaterialTheme.typography.bodySmall)
                        Text("Voice Provider: ${appConfig.voiceProviderLabel}", style = MaterialTheme.typography.bodySmall)
                        Text("Backend: ${appConfig.backendEndpointNote}", style = MaterialTheme.typography.bodySmall)
                        Text("Version: ${appConfig.latestVersionName}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            AdminTab.USERS -> {
                items(users, key = { it.id }) { target ->
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(target.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(target.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                GlassStatusPill(
                                    label = "${target.role.label} • ${if (target.isActive) "ACTIVE" else "SUSPENDED"}",
                                    dotColor = if (target.isActive) glass.positive else glass.danger,
                                )
                            }
                            if (target.role != UserRole.CREATOR) {
                                Switch(
                                    checked = target.isActive,
                                    onCheckedChange = { onToggleUserActive(target.id, it) },
                                )
                            }
                        }
                        if (isCreator && target.role != UserRole.CREATOR) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val nextRole = if (target.role == UserRole.ADMIN) UserRole.USER else UserRole.ADMIN
                                TextButton(onClick = { onUpdateUserRole(target.id, nextRole) }) {
                                    Text(if (nextRole == UserRole.ADMIN) "Appoint Admin" else "Remove Admin")
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.CONFIG -> {
                item {
                    var maleEnabled by remember(appConfig) { mutableStateOf(appConfig.voiceMaleEnabled) }
                    var femaleEnabled by remember(appConfig) { mutableStateOf(appConfig.voiceFemaleEnabled) }
                    var wakeEnabled by remember(appConfig) { mutableStateOf(appConfig.wakeWordFeatureEnabled) }
                    var deviceEnabled by remember(appConfig) { mutableStateOf(appConfig.deviceActionsEnabled) }
                    var maintenance by remember(appConfig) { mutableStateOf(appConfig.maintenanceMode) }
                    var versionName by remember(appConfig) { mutableStateOf(appConfig.latestVersionName) }
                    var releaseNotes by remember(appConfig) { mutableStateOf(appConfig.releaseNotes) }
                    var voiceProvider by remember(appConfig) { mutableStateOf(appConfig.voiceProviderLabel) }
                    var selectedLangs by remember(appConfig) {
                        mutableStateOf(
                            appConfig.enabledLanguagesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
                        )
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp), elevated = true) {
                        Text("Feature & Voice Provider Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        ConfigSwitchRow("Male Voices Enabled", maleEnabled) { maleEnabled = it }
                        ConfigSwitchRow("Female Voices Enabled", femaleEnabled) { femaleEnabled = it }
                        ConfigSwitchRow("Wake Phrase Feature (\"Hey ZOYA\")", wakeEnabled) { wakeEnabled = it }
                        ConfigSwitchRow("Android Device Actions", deviceEnabled) { deviceEnabled = it }
                        ConfigSwitchRow("Maintenance Mode", maintenance) { maintenance = it }

                        Spacer(Modifier.height(10.dp))
                        Text("Enabled Languages", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                val active = lang.name in selectedLangs
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedLangs = if (active && selectedLangs.size > 1) selectedLangs - lang.name else selectedLangs + lang.name
                                    },
                                    label = { Text(lang.displayName) },
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = voiceProvider,
                            onValueChange = { voiceProvider = it },
                            label = { Text("Voice Provider Label") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = versionName,
                            onValueChange = { versionName = it },
                            label = { Text("Latest App Version") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = releaseNotes,
                            onValueChange = { releaseNotes = it },
                            label = { Text("Update Release Notes") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            enabled = isCreator,
                            onClick = {
                                onSaveConfig(
                                    appConfig.copy(
                                        voiceMaleEnabled = maleEnabled,
                                        voiceFemaleEnabled = femaleEnabled,
                                        wakeWordFeatureEnabled = wakeEnabled,
                                        deviceActionsEnabled = deviceEnabled,
                                        maintenanceMode = maintenance,
                                        voiceProviderLabel = voiceProvider,
                                        latestVersionName = versionName,
                                        releaseNotes = releaseNotes,
                                        enabledLanguagesCsv = selectedLangs.joinToString(","),
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_admin_config_button"),
                        ) {
                            Text(if (isCreator) "Save System Configuration" else "Creator Only")
                        }
                    }
                }
            }

            AdminTab.LOGS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FlowRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LogCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedLogCategory == cat,
                                    onClick = { selectedLogCategory = cat },
                                    label = { Text(cat.label) },
                                )
                            }
                        }
                        if (isCreator) {
                            IconButton(onClick = { onClearLogs(selectedLogCategory) }) {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear selected log category")
                            }
                        }
                    }
                }
                val filteredLogs = logs.filter { it.category == selectedLogCategory.name }
                if (filteredLogs.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp)) {
                            Text("No ${selectedLogCategory.label.lowercase()} log entries recorded yet.")
                        }
                    }
                } else {
                    items(filteredLogs, key = { it.id }) { entry ->
                        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(entry.action, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    entry.severity,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (entry.severity) {
                                        "CRITICAL" -> glass.danger
                                        "WARN" -> glass.warning
                                        else -> glass.positive
                                    },
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(entry.detail, style = MaterialTheme.typography.bodySmall)
                            Text("Actor: ${entry.actorEmail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun ConfigSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
