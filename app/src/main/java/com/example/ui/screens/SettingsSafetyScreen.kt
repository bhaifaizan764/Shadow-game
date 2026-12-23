package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.HunterProfile
import com.example.ui.components.ArcaneCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@Composable
fun SettingsSafetyScreen(
    profile: HunterProfile,
    onSaveSettings: (String, Boolean, Boolean) -> Unit,
    onSubmitReport: (String, String, String, String) -> Unit,
    onSignOut: () -> Unit
) {
    var graphics by remember(profile.graphicsQuality) { mutableStateOf(profile.graphicsQuality) }
    var sound by remember(profile.soundEnabled) { mutableStateOf(profile.soundEnabled) }
    var music by remember(profile.musicEnabled) { mutableStateOf(profile.musicEnabled) }

    var reportTarget by remember { mutableStateOf("") }
    var reportReason by remember { mutableStateOf("Harassment / Spam") }
    var reportDetails by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader("Graphics & Audio", "Optimize 3D engine & sound for your Android device", Icons.Default.Tune)
        }
        item {
            ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                Text("3D Graphics Quality", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("LOW", "MEDIUM", "HIGH", "ULTRA").forEach { q ->
                        FilterChip(
                            selected = graphics == q,
                            onClick = { graphics = q },
                            label = { Text(q, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Combat Sound Effects", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                    Switch(checked = sound, onCheckedChange = { sound = it })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Ambient Soundtrack", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                    Switch(checked = music, onCheckedChange = { music = it })
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onSaveSettings(graphics, sound, music) },
                    colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_settings_button")
                ) {
                    Text("SAVE SETTINGS TO CLOUD")
                }
            }
        }
        item {
            SectionHeader("Safety & Player Reporting", "Protected by zero-trust rules & chat moderation", Icons.Default.Security)
        }
        item {
            ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = reportTarget,
                    onValueChange = { reportTarget = it.take(40) },
                    label = { Text("Player Name to Report") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it.take(60) },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = reportDetails,
                    onValueChange = { reportDetails = it.take(300) },
                    label = { Text("Details") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        if (reportTarget.isNotBlank()) {
                            onSubmitReport(reportTarget, "", reportReason, reportDetails)
                            reportTarget = ""
                            reportDetails = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_report_button")
                ) {
                    Text("SUBMIT SAFETY REPORT")
                }
            }
        }
        item {
            ArcaneCard(borderColor = MythicCrimson.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Text("Account & Cloud Sync", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Text("Hunter UID: ${profile.userId.take(12)}... • All progression auto-synced via Cloud Firestore.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = MythicCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("SIGN OUT")
                }
            }
        }
    }
}
