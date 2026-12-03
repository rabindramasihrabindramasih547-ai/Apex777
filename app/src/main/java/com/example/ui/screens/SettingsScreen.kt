package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GoogleSignInButton
import com.example.data.LanguageOption
import com.example.data.LocalCompanionPreferences
import com.example.data.ThemePreset
import com.example.data.VoicePreset
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.EndCallRed
import com.example.ui.theme.NeonPink
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftRosePink
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: LocalCompanionPreferences,
    hasMicPermission: Boolean,
    currentUser: FirebaseUser?,
    onSelectVoice: (VoicePreset) -> Unit,
    onSelectLanguage: (LanguageOption) -> Unit,
    onRequestMicPermission: () -> Unit,
    onToggleSpeakerDefault: (Boolean) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onOpenMemoryScreen: () -> Unit,
    onToggleRawAudioStorage: (Boolean) -> Unit,
    onClearAllMemories: () -> Unit,
    onSelectTheme: (ThemePreset) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var authError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    Text(
                        text = "Customize MyLove AI's voice, language, privacy & theme",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Voice Settings
            item {
                SettingsSectionCard(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = "Voice Settings",
                    subtitle = "Choose your companion's natural female voice"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoicePreset.entries.forEach { preset ->
                            val selected = preferences.selectedVoice.equals(preset.apiVoiceName, ignoreCase = true)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) NeonPink.copy(alpha = 0.16f)
                                        else Color.White.copy(alpha = 0.04f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) NeonPink else Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectVoice(preset) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("voice_option_${preset.apiVoiceName.lowercase()}")
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .background(NeonPink, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected voice",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Language Settings
            item {
                SettingsSectionCard(
                    icon = Icons.Filled.Language,
                    title = "Language Settings",
                    subtitle = "Automatic detects and matches your spoken language across 13 Indian & global languages"
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LanguageOption.entries.forEach { lang ->
                            val selected = preferences.preferredLanguage.equals(lang.code, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguage(lang) },
                                label = {
                                    Text(
                                        text = if (lang == LanguageOption.AUTO) {
                                            "Automatic"
                                        } else {
                                            "${lang.displayName} (${lang.nativeLabel})"
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonPink,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.White.copy(alpha = 0.06f),
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("lang_chip_${lang.code.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 3. Microphone Permissions
            item {
                SettingsSectionCard(
                    icon = Icons.Filled.Mic,
                    title = "Microphone Permissions",
                    subtitle = "Required for real-time bidirectional voice calls"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(
                                        if (hasMicPermission) OnlineGreen else EndCallRed,
                                        CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hasMicPermission) "Microphone Allowed" else "Permission Needed",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        if (!hasMicPermission) {
                            Button(
                                onClick = onRequestMicPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                                modifier = Modifier.testTag("settings_grant_mic")
                            ) {
                                Text("Allow")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                    context.startActivity(intent)
                                }
                            ) {
                                Text("System Settings")
                            }
                        }
                    }
                }
            }

            // 4. Speaker Settings
            item {
                SettingsSectionCard(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = "Speaker Settings",
                    subtitle = "Audio output routing during voice calls"
                ) {
                    SettingSwitchRow(
                        title = "Default Loudspeaker Mode",
                        description = "Play companion voice through loudspeaker instead of earpiece",
                        checked = preferences.speakerEnabled,
                        onCheckedChange = onToggleSpeakerDefault,
                        testTag = "switch_speaker_default"
                    )
                }
            }

            // 5. Memory Settings
            item {
                SettingsSectionCard(
                    icon = Icons.Filled.Psychology,
                    title = "Memory Settings",
                    subtitle = "Let MyLove AI remember your approved name, language, and interests"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingSwitchRow(
                            title = "Enable Personalized Memory",
                            description = "Use your approved memory items during voice calls",
                            checked = preferences.memoryEnabled,
                            onCheckedChange = onToggleMemory,
                            testTag = "switch_memory_enabled"
                        )
                        OutlinedButton(
                            onClick = onOpenMemoryScreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_memory_manager_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = SoftRosePink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View, Edit or Delete Saved Memories")
                        }
                    }
                }
            }

            // 6. Privacy Settings
            item {
                SettingsSectionCard(
                    icon = Icons.Filled.Shield,
                    title = "Privacy Settings",
                    subtitle = "Protect your voice and personal preferences"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingSwitchRow(
                            title = "Store Raw Voice Recordings",
                            description = "Disabled by default. Raw voice audio is streamed live and never saved.",
                            checked = preferences.rawAudioStorageEnabled,
                            onCheckedChange = onToggleRawAudioStorage,
                            testTag = "switch_raw_audio"
                        )
                        if (currentUser != null) {
                            OutlinedButton(
                                onClick = onClearAllMemories,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftRosePink),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_clear_memories")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Clear All Saved Memories")
                            }
                        }
                    }
                }
            }

            // 7. Account Settings
            item {
                SettingsSectionCard(
                    icon = Icons.Filled.AccountCircle,
                    title = "Account Settings",
                    subtitle = "Sync your memory & preferences securely across devices"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (currentUser == null) {
                            Text(
                                text = "Not signed in. Sign in with Google to back up your companion memories privately.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GoogleSignInButton(
                                onAuthSuccess = { authError = null },
                                onAuthError = { authError = it },
                                modifier = Modifier.testTag("settings_google_sign_in")
                            )
                            if (authError != null) {
                                Text(
                                    text = authError.orEmpty(),
                                    color = EndCallRed,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentUser.displayName ?: "Signed-In User",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = currentUser.email ?: currentUser.uid,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.testTag("settings_sign_out")
                                ) {
                                    Text(stringResource(R.string.sign_out))
                                }
                            }
                        }
                    }
                }
            }

            // 8. Theme Settings
            item {
                SettingsSectionCard(
                    icon = Icons.Filled.Palette,
                    title = "Theme Settings",
                    subtitle = "Choose your ambient palette"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreset.entries.forEach { preset ->
                            val selected = preferences.themeMode == preset.key
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) NeonPink.copy(alpha = 0.16f)
                                        else Color.White.copy(alpha = 0.04f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) NeonPink else Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectTheme(preset) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("theme_option_${preset.key}")
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected theme",
                                        tint = NeonPink
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderGlow.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(NeonPink.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = SoftRosePink,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftLavender.copy(alpha = 0.85f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeonPink
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
