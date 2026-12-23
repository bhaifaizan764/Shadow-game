package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.ui.components.ArcaneCard
import com.example.ui.components.RankBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@Composable
fun ShadowArmyScreen(
    profile: HunterProfile,
    shadows: List<ShadowCompanion>,
    onExtract: (ShadowTemplate) -> Unit,
    onUpgrade: (ShadowCompanion) -> Unit,
    onToggleDeploy: (ShadowCompanion, Long) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    val deployedCount = shadows.count { it.deployed }
    val totalArmyPower = shadows.filter { it.deployed }.sumOf { it.power }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab, containerColor = AbyssSlate) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Army (${shadows.size})") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Extract") })
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_shadow_knight),
                        contentDescription = "Shadow Army Sovereign",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xEE06070D), Color(0x4406070D)))))
                    Column(modifier = Modifier.padding(16.dp).align(Alignment.CenterStart)) {
                        Text("SHADOW ARMY", style = MaterialTheme.typography.headlineLarge, color = MonarchVioletGlow)
                        Text("Deployed Formation: $deployedCount / 4", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                        Text("Army Combat Power: $totalArmyPower", style = MaterialTheme.typography.labelLarge, color = SovereignGoldSoft)
                        Text("Gold: ${profile.gold}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    }
                }
            }

            if (subTab == 0) {
                item { SectionHeader("Shadow Storage & Formation", "Deployed companions fight beside you in real-time 3D", Icons.Default.Shield) }
                if (shadows.isEmpty()) {
                    item {
                        ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No shadows extracted yet. Open the Extract tab to summon original shadow companions!", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        }
                    }
                } else {
                    items(shadows, key = { it.id }) { s ->
                        val upgradeCost = 200L + s.level * 120L
                        ArcaneCard(borderColor = if (s.deployed) MonarchViolet else BorderArcane, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(s.name, style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                                    Text("${s.archetype} • ${s.role} • Stage ${s.evolutionStage}/5", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                                RankBadge(s.grade)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Lv.${s.level} • Power ${s.power} • Skill: ${s.skillName}", style = MaterialTheme.typography.labelMedium, color = RiftCyanGlow)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleDeploy(s, (deployedCount % 4).toLong()) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(if (s.deployed) "STORE" else "DEPLOY")
                                }
                                Button(
                                    onClick = { onUpgrade(s) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("UPGRADE (${upgradeCost}G)")
                                }
                            }
                        }
                    }
                }
            } else {
                item { SectionHeader("Shadow Extraction Altar", "Original shadow creatures ready to bind", Icons.Default.AutoAwesome) }
                items(GameCatalog.shadowTemplates) { t ->
                    ArcaneCard(borderColor = MonarchViolet.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t.name, style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                                Text("${t.archetype} • ${t.role} • Skill: ${t.skillName}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                Text("Base Power: ${t.basePower} • Grade: ${t.baseGrade}", style = MaterialTheme.typography.labelSmall, color = MonarchVioletGlow)
                            }
                            Button(
                                onClick = { onExtract(t) },
                                colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("extract_${t.code.lowercase()}")
                            ) {
                                Text("ARISE (${t.extractGoldCost}G)")
                            }
                        }
                    }
                }
            }
        }
    }
}
