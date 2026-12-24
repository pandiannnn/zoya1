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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppConfigEntity
import com.example.domain.model.AiPersonality
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserProfile
import com.example.domain.model.VoiceGender
import com.example.domain.model.VoiceStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassStatusPill
import com.example.ui.theme.LocalZoyaGlass
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceStudioScreen(
    user: UserProfile,
    appConfig: AppConfigEntity,
    ttsAvailable: Boolean,
    availableVoiceCount: Int,
    speechRecognitionAvailable: Boolean,
    onSelectVoice: (VoiceStyle) -> Unit,
    onUpdateSpeedPitch: (Float, Float) -> Unit,
    onPreviewVoice: (VoiceStyle, Float, Float, AppLanguage) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectPersonality: (AiPersonality) -> Unit,
    onToggleWakePhrase: (Boolean) -> Unit,
) {
    val glass = LocalZoyaGlass.current
    var selectedGender by remember(user.voiceStyle) { mutableStateOf(user.voiceStyle.gender) }
    var speed by remember(user.speechSpeed) { mutableFloatStateOf(user.speechSpeed) }
    var pitch by remember(user.speechPitch) { mutableFloatStateOf(user.speechPitch) }

    val enabledLanguages = appConfig.enabledLanguagesCsv
        .split(",")
        .mapNotNull { raw -> AppLanguage.entries.firstOrNull { it.name == raw.trim() } }
        .ifEmpty { AppLanguage.entries }

    val availableVoices = VoiceStyle.forGender(selectedGender).filter {
        (selectedGender == VoiceGender.FEMALE && appConfig.voiceFemaleEnabled) ||
            (selectedGender == VoiceGender.MALE && appConfig.voiceMaleEnabled)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("voice_studio_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("Voice & Personality Studio", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tune speech style, speed, pitch, language, and conversational tone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassStatusPill(
                        label = if (ttsAvailable) "TTS Ready ($availableVoiceCount device voices)" else "TTS Unavailable",
                        dotColor = if (ttsAvailable) glass.positive else glass.danger,
                    )
                    GlassStatusPill(
                        label = if (speechRecognitionAvailable) "Speech Rec Ready" else "Manual Input Only",
                        dotColor = if (speechRecognitionAvailable) glass.positive else glass.warning,
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp), elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wake Phrase: \"Hey ZOYA\"", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Active only while you tap Listen (Android privacy-compliant; never records secretly).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = user.wakePhraseEnabled,
                        onCheckedChange = onToggleWakePhrase,
                        enabled = appConfig.wakeWordFeatureEnabled,
                        modifier = Modifier.testTag("wake_phrase_switch"),
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("Language", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    enabledLanguages.forEach { lang ->
                        FilterChip(
                            selected = user.preferredLanguage == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text("${lang.displayName} (${lang.nativeName})") },
                            modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("AI Personality", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiPersonality.entries.forEach { p ->
                        FilterChip(
                            selected = user.personality == p,
                            onClick = { onSelectPersonality(p) },
                            label = { Text(p.displayName) },
                            modifier = Modifier.testTag("personality_chip_${p.name.lowercase()}"),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = user.personality.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp), elevated = true) {
                Text("Speech Speed & Pitch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text("Speed: ${((speed * 100).roundToInt() / 100.0)}x", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = speed,
                    onValueChange = { speed = it },
                    onValueChangeFinished = { onUpdateSpeedPitch(speed, pitch) },
                    valueRange = 0.6f..1.5f,
                )
                Text("Pitch: ${((pitch * 100).roundToInt() / 100.0)}x", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = pitch,
                    onValueChange = { pitch = it },
                    onValueChangeFinished = { onUpdateSpeedPitch(speed, pitch) },
                    valueRange = 0.6f..1.4f,
                )
                Button(
                    onClick = { onPreviewVoice(user.voiceStyle, speed, pitch, user.preferredLanguage) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("voice_preview_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Preview ${user.voiceStyle.title}")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VoiceGender.entries.forEach { gender ->
                    val enabled = if (gender == VoiceGender.FEMALE) appConfig.voiceFemaleEnabled else appConfig.voiceMaleEnabled
                    val count = if (enabled) VoiceStyle.forGender(gender).size else 0
                    FilterChip(
                        selected = selectedGender == gender,
                        onClick = { selectedGender = gender },
                        leadingIcon = {
                            Icon(
                                if (gender == VoiceGender.FEMALE) Icons.Outlined.RecordVoiceOver else Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text("${gender.displayName} Voices ($count)") },
                        modifier = Modifier.testTag("voice_gender_${gender.name.lowercase()}"),
                    )
                }
            }
        }

        if (availableVoices.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Text(
                        text = "${selectedGender.displayName} voice profiles are currently disabled by the Creator administrator.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(availableVoices, key = { it.id }) { style ->
            val selected = user.voiceStyle == style
            GlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                elevated = selected,
                onClick = {
                    onSelectVoice(style)
                    speed = style.defaultRate
                    pitch = style.defaultPitch
                    onUpdateSpeedPitch(style.defaultRate, style.defaultPitch)
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Outlined.Mic,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(style.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(style.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (selected) {
                        GlassStatusPill(label = "ACTIVE", dotColor = glass.positive)
                    }
                }
            }
        }

        item {
            Text(
                text = "Voice fidelity depends on your device's installed Text-to-Speech engine and language packs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.widthIn(max = 720.dp),
            )
        }
    }
}
