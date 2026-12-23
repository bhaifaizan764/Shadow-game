package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.HunterProfile
import com.example.data.MissionRecord
import com.example.ui.components.ArcaneCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBar
import com.example.ui.theme.*

@Composable
fun MissionsScreen(
    profile: HunterProfile,
    missions: List<MissionRecord>,
    onClaimMission: (MissionRecord) -> Unit
) {
    var filterCat by remember { mutableStateOf("ALL") }
    val categories = listOf("ALL", "STORY", "SIDE", "REPEATABLE", "HIDDEN", "DUNGEON", "GUILD", "MULTIPLAYER", "BOSS")
    val filtered = remember(missions, filterCat) {
        if (filterCat == "ALL") missions else missions.filter { it.category == filterCat }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Unlimited Missions",
                subtitle = "No daily limit • Completed: ${profile.completedMissions} • Repeatable contracts reset instantly",
                icon = Icons.Default.AllInclusive
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { c ->
                    FilterChip(
                        selected = filterCat == c,
                        onClick = { filterCat = c },
                        label = { Text(c, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        items(filtered, key = { it.id }) { m ->
            val ready = m.status == "COMPLETED"
            val claimed = m.status == "CLAIMED"
            ArcaneCard(
                borderColor = when {
                    ready -> SovereignGold
                    claimed -> BorderArcane
                    else -> RiftCyan.copy(alpha = 0.55f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(m.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text(m.category, style = MaterialTheme.typography.labelSmall, color = MonarchVioletGlow)
                }
                Text(m.objective, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Spacer(Modifier.height(8.dp))
                StatBar(
                    label = if (m.repeatCount > 0) "Progress (Cleared ${m.repeatCount}×)" else "Progress",
                    value = m.progress.toFloat(),
                    max = m.target.toFloat(),
                    color = if (ready) SovereignGold else RiftCyan,
                    valueText = "${m.progress}/${m.target}"
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "+${m.rewardGold}G • +${m.rewardXp}XP${if (m.rewardKeys > 0) " • +${m.rewardKeys} Key" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SovereignGoldSoft
                    )
                    Button(
                        onClick = { if (ready) onClaimMission(m) },
                        enabled = ready,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = InkOnGold),
                        modifier = Modifier.height(48.dp).testTag("claim_${m.id}")
                    ) {
                        Text(
                            when {
                                ready -> "CLAIM"
                                claimed -> "CLAIMED"
                                else -> "ACTIVE"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
