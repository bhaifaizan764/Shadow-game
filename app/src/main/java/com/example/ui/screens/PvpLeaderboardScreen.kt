package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsMma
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
import com.example.ui.viewmodel.ActiveBattleConfig

@Composable
fun PvpLeaderboardScreen(
    profile: HunterProfile,
    matches: List<PvpMatchRecord>,
    onStartPvp: (ActiveBattleConfig) -> Unit
) {
    val pvpModes = listOf(
        Triple("PVP_1V1", "1v1 Arena", "Duel a rival hunter for rating"),
        Triple("PVP_2V2", "2v2 Arena", "Team skirmish with shadows"),
        Triple("TEAM_BATTLE", "Team Battle", "Organized multi-hunter clash"),
        Triple("GUILD_WAR", "Guild Wars", "Fight for guild glory"),
        Triple("RANKED", "Ranked Season 1", "Competitive ladder & rewards"),
        Triple("FRIENDLY", "Friendly Spar", "No rating loss practice match")
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_pvp_arena),
                    contentDescription = "PvP Colosseum Arena",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x4406070D), Color(0xEE06070D)))))
                Column(modifier = Modifier.padding(16.dp).align(Alignment.BottomStart)) {
                    Text("OBSIDIAN COLOSSEUM • S1", style = MaterialTheme.typography.labelSmall, color = SovereignGoldSoft)
                    Text("Rating: ${profile.pvpRating}  (${profile.pvpWins}W / ${profile.pvpLosses}L)", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                }
            }
        }
        item { SectionHeader("Enter PvP Arena", "Fair matchmaking & instant 3D combat", Icons.Default.SportsMma) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pvpModes.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (code, title, sub) ->
                            ArcaneCard(
                                borderColor = SovereignGold.copy(alpha = 0.55f),
                                onClick = {
                                    onStartPvp(
                                        ActiveBattleConfig(
                                            mode = GameMode.PVP,
                                            title = "$title • Arena",
                                            bossName = "Rival Champion",
                                            bossMaxHp = 5000L,
                                            pvpModeLabel = code
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("pvp_${code.lowercase()}")
                            ) {
                                Text(title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            }
                        }
                    }
                }
            }
        }
        item { SectionHeader("Season 1 Leaderboard", "Top recorded arena matches", Icons.Default.EmojiEvents) }
        if (matches.isEmpty()) {
            item {
                ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No arena matches recorded yet. Win a battle above to claim #1!", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }
        } else {
            itemsIndexed(matches.take(20)) { idx, rec ->
                ArcaneCard(borderColor = if (idx == 0) SovereignGold else BorderArcane, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("#${idx + 1}", style = MaterialTheme.typography.titleLarge, color = if (idx == 0) SovereignGold else InkSecondary, modifier = Modifier.width(40.dp))
                        RankBadge(rec.hunterRank)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.playerName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                            Text("${rec.mode} • ${rec.result} • Dmg ${rec.damageDealt}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Text("${rec.newRating} RP", style = MaterialTheme.typography.labelLarge, color = SovereignGoldSoft)
                    }
                }
            }
        }
    }
}
