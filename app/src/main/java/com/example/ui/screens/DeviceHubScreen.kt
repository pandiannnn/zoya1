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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderEntity
import com.example.domain.model.DeviceInfoSnapshot
import com.example.domain.model.InstalledAppItem
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalZoyaGlass

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceHubScreen(
    deviceInfo: DeviceInfoSnapshot,
    installedApps: List<InstalledAppItem>,
    reminders: List<ReminderEntity>,
    autoOpenReminderDialog: Boolean = false,
    onConsumeAutoOpenReminder: () -> Unit = {},
    onRunAction: (String) -> Unit,
    onRefreshDevice: () -> Unit,
    onSetAlarm: (Int, Int, String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onAddReminder: (String, String, String) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit,
) {
    val glass = LocalZoyaGlass.current
    var showAlarmDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }

    LaunchedEffect(autoOpenReminderDialog) {
        if (autoOpenReminderDialog) {
            showReminderDialog = true
            onConsumeAutoOpenReminder()
        }
    }

    val actionButtons = listOf(
        Triple("YouTube", Icons.Outlined.PlayCircle, "OPEN_YOUTUBE"),
        Triple("Browser", Icons.Outlined.Language, "OPEN_BROWSER"),
        Triple("Settings", Icons.Outlined.Settings, "OPEN_SETTINGS"),
        Triple("Wi-Fi", Icons.Outlined.Wifi, "OPEN_WIFI"),
        Triple("Bluetooth", Icons.Outlined.Bluetooth, "OPEN_BLUETOOTH"),
        Triple("Display", Icons.Outlined.BrightnessMedium, "OPEN_DISPLAY"),
        Triple("Sound", Icons.Outlined.VolumeUp, "OPEN_SOUND"),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("device_hub_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Device Hub & Reminders", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onRefreshDevice) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh device telemetry")
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp), elevated = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, tint = glass.positive)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Battery: ${deviceInfo.batteryPercent}% ${if (deviceInfo.isCharging) "(Charging)" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (deviceInfo.batteryPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${deviceInfo.manufacturer} ${deviceInfo.model} • Android ${deviceInfo.androidVersion} (API ${deviceInfo.sdkInt})",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "RAM: ${deviceInfo.availableMemoryMb} MB free / ${deviceInfo.totalMemoryMb} MB total • ${deviceInfo.installedAppCount} apps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("System Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    actionButtons.forEach { (label, icon, tag) ->
                        AssistChip(
                            onClick = { onRunAction(tag) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(label) },
                        )
                    }
                    AssistChip(
                        onClick = { showAlarmDialog = true },
                        leadingIcon = { Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("Set Alarm") },
                        modifier = Modifier.testTag("set_alarm_chip"),
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Reminders (${reminders.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Button(
                        onClick = { showReminderDialog = true },
                        modifier = Modifier.testTag("add_reminder_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (reminders.isEmpty()) {
                    Text(
                        text = "No reminders saved yet. Reminders stay isolated per user account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    reminders.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = item.isCompleted,
                                onCheckedChange = { onToggleReminder(item.id, it) },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${item.timeLabel}${if (item.notes.isNotBlank()) " • ${item.notes}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteReminder(item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete reminder")
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Installed Apps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                if (installedApps.isEmpty()) {
                    Text("No external launchable apps reported.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        installedApps.take(18).forEach { app ->
                            AssistChip(
                                onClick = { onLaunchApp(app.packageName) },
                                label = { Text(app.appName) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAlarmDialog) {
        var hourText by remember { mutableStateOf("07") }
        var minText by remember { mutableStateOf("30") }
        var label by remember { mutableStateOf("ZOYA Wake Up") }
        AlertDialog(
            onDismissRequest = { showAlarmDialog = false },
            title = { Text("Set Android Alarm") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hourText,
                            onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                            label = { Text("Hour (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = minText,
                            onValueChange = { if (it.length <= 2) minText = it.filter(Char::isDigit) },
                            label = { Text("Min (0-59)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Label") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSetAlarm(hourText.toIntOrNull() ?: 7, minText.toIntOrNull() ?: 30, label)
                    showAlarmDialog = false
                }) { Text("Set Alarm") }
            },
            dismissButton = {
                TextButton(onClick = { showAlarmDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showReminderDialog) {
        var title by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var timeLabel by remember { mutableStateOf("06:30 PM") }
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Create Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("Time") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddReminder(title, notes, timeLabel)
                        showReminderDialog = false
                    },
                    enabled = title.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDialog = false }) { Text("Cancel") }
            },
        )
    }
}
