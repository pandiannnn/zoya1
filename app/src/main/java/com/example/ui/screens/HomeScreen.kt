package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.domain.model.DeviceInfoSnapshot
import com.example.domain.model.UserProfile
import com.example.domain.model.VoiceOrbState
import com.example.ui.components.AiFirebaseNoticeBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassStatusPill
import com.example.ui.components.ZoyaOrbVisualizer
import com.example.ui.theme.LocalZoyaGlass

@Composable
fun HomeScreen(
    user: UserProfile,
    orbState: VoiceOrbState,
    rmsLevel: Float,
    voiceStatusMessage: String,
    partialTranscript: String,
    deviceInfo: DeviceInfoSnapshot,
    recentMessages: List<ChatMessageEntity>,
    onOrbTap: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onRunDeviceAction: (String) -> Unit,
    onOpenChat: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
) {
    val glass = LocalZoyaGlass.current
    val wavePreviewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_zoya_wave_bg_1798142133779)
    } else null

    val quickActions = listOf(
        Triple("YouTube", Icons.Outlined.PlayCircle, "OPEN_YOUTUBE"),
        Triple("Alarm", Icons.Outlined.Alarm, "SET_ALARM"),
        Triple("Wi-Fi", Icons.Outlined.Wifi, "OPEN_WIFI"),
        Triple("Bluetooth", Icons.Outlined.Bluetooth, "OPEN_BLUETOOTH"),
        Triple("Battery", Icons.Outlined.BatteryChargingFull, "CHECK_BATTERY"),
        Triple("Settings", Icons.Outlined.Settings, "OPEN_SETTINGS"),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.15f)
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    AsyncImage(
                        model = R.drawable.img_zoya_wave_bg_1798142133779,
                        contentDescription = "ZOYA liquid glass wave banner",
                        placeholder = wavePreviewPainter,
                        error = wavePreviewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GlassStatusPill(
                                label = user.preferredLanguage.nativeName,
                                dotColor = glass.glowPrimary,
                            )
                            GlassStatusPill(
                                label = "${deviceInfo.batteryPercent}%",
                                dotColor = if (deviceInfo.isCharging) glass.positive else glass.glowSecondary,
                            )
                        }
                        Column {
                            Text(
                                text = "Hello, ${user.displayName}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${user.personality.displayName} • ${user.voiceStyle.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.84f),
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                elevated = true,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ZoyaOrbVisualizer(
                        state = orbState,
                        rmsLevel = rmsLevel,
                        size = 196.dp,
                        onTap = onOrbTap,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (partialTranscript.isNotBlank()) "\"$partialTranscript\"" else voiceStatusMessage,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (user.wakePhraseEnabled) "Wake phrase \"Hey ZOYA\" active while listening" else "Tap the orb for voice or type in Chat",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AssistChip(
                            onClick = onOpenChat,
                            label = { Text("Open Chat") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("home_open_chat_chip"),
                        )
                        AssistChip(
                            onClick = onOpenVoiceStudio,
                            label = { Text("Voice Studio") },
                            modifier = Modifier.testTag("home_open_voice_chip"),
                        )
                    }
                }
            }
        }

        item {
            AiFirebaseNoticeBanner(modifier = Modifier.widthIn(max = 720.dp))
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("Quick Device Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(quickActions) { (label, icon, tag) ->
                        QuickActionTile(
                            label = label,
                            icon = icon,
                            onClick = { onRunDeviceAction(tag) },
                        )
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("Try Asking ZOYA", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val suggestions = listOf(
                        "Explain black holes simply",
                        "Check my battery status",
                        "Open YouTube",
                        "Give me a motivational quote",
                    )
                    items(suggestions) { prompt ->
                        AssistChip(
                            onClick = { onQuickPrompt(prompt) },
                            label = { Text(prompt) },
                        )
                    }
                }
            }
        }

        if (recentMessages.isNotEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Recent Conversations", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onOpenChat) { Text("View all") }
                    }
                    recentMessages.take(3).forEach { msg ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = if (msg.role == "USER") "You" else "ZOYA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = Modifier
            .width(104.dp)
            .testTag("quick_action_${label.lowercase()}"),
        cornerRadius = 18.dp,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
