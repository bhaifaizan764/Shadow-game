package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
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
import com.example.ui.viewmodel.AppTab

@Composable
fun WorldHubScreen(
    profile: HunterProfile,
    onlineHunters: List<WorldPresence>,
    worldEvents: List<WorldEvent>,
    worldChat: List<ChatMessage>,
    chatChannel: String,
    onSelectChannel: (String) -> Unit,
    onSendChat: (String) -> Unit,
    onLaunchBattle: (ActiveBattleConfig) -> Unit,
    onNavigateTab: (AppTab) -> Unit
) {
    var chatDraft by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Hero Citadel Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_citadel),
                    contentDescription = "Online Hunter Citadel",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x3306070D), Color(0xEE06070D))))
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RankBadge(profile.hunterRank)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = VoidObsidian.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, EmeraldSync.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "● ${onlineHunters.size.coerceAtLeast(1)} ONLINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSync,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.hunterName, style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
                            Text(
                                "Lv.${profile.level}  •  CP ${profile.combatPower}  •  ${profile.gold}G  •  ${profile.dungeonKeys} Keys",
                                style = MaterialTheme.typography.labelMedium,
                                color = SovereignGoldSoft
                            )
                        }
                        Button(
                            onClick = {
                                onLaunchBattle(
                                    ActiveBattleConfig(
                                        mode = GameMode.ONLINE_WORLD,
                                        title = "Citadel Plaza (3D)",
                                        bossName = "Rift Sentinel",
                                        bossMaxHp = 2200L
                                    )
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                            modifier = Modifier.testTag("enter_online_world_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ENTER 3D", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Global Event Spotlight
        if (worldEvents.isNotEmpty()) {
            val ev = worldEvents.first()
            item {
                ArcaneCard(borderColor = MythicCrimson.copy(alpha = 0.8f), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp))) {
                        Image(
                            painter = painterResource(id = R.drawable.img_boss_archon),
                            contentDescription = ev.bossName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xEE06070D), Color(0x5506070D)))))
                        Column(modifier = Modifier.padding(12.dp).align(Alignment.CenterStart)) {
                            Text("GLOBAL ONLINE EVENT", style = MaterialTheme.typography.labelSmall, color = MythicCrimson)
                            Text(ev.title, style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                            Text("${ev.bossName}  •  HP ${ev.bossHp}/${ev.bossMaxHp}", style = MaterialTheme.typography.labelSmall, color = SovereignGoldSoft)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onLaunchBattle(
                                ActiveBattleConfig(
                                    mode = GameMode.SPECIAL_EVENT,
                                    title = ev.title,
                                    bossName = ev.bossName,
                                    bossMaxHp = ev.bossHp.coerceAtLeast(5000L),
                                    worldEvent = ev
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MythicCrimson),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("join_world_event_button")
                    ) {
                        Text("JOIN WORLD BOSS RAID (${ev.participantsCount} HUNTERS)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // All 7 Game Modes Selector
        item {
            SectionHeader("Game Modes", "Switch freely — all progress saves to the cloud", Icons.Default.SportsEsports)
        }
        item {
            val modePairs = GameMode.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                modePairs.forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { mode ->
                            ArcaneCard(
                                borderColor = when (mode) {
                                    GameMode.BOSS_RAID -> MythicCrimson.copy(alpha = 0.6f)
                                    GameMode.PVP -> SovereignGold.copy(alpha = 0.6f)
                                    GameMode.ONLINE_WORLD -> RiftCyan.copy(alpha = 0.6f)
                                    else -> BorderArcane
                                },
                                onClick = {
                                    when (mode) {
                                        GameMode.ONLINE_WORLD -> onLaunchBattle(ActiveBattleConfig(GameMode.ONLINE_WORLD, "Citadel Plaza", "Rift Sentinel", 2200L))
                                        GameMode.SINGLE_PLAYER -> onLaunchBattle(ActiveBattleConfig(GameMode.SINGLE_PLAYER, "Solo Story Rift", "Crypt Warden", 2600L))
                                        GameMode.BOSS_RAID -> onLaunchBattle(ActiveBattleConfig(GameMode.BOSS_RAID, "Archon Cathedral", "Archon Malakor", 12000L))
                                        GameMode.SPECIAL_EVENT -> onLaunchBattle(ActiveBattleConfig(GameMode.SPECIAL_EVENT, "Eclipse Invasion", "Chrono Colossus", 18000L))
                                        GameMode.MULTIPLAYER_DUNGEON -> onNavigateTab(AppTab.ROOMS)
                                        GameMode.PVP -> onNavigateTab(AppTab.PVP)
                                        GameMode.GUILD -> onNavigateTab(AppTab.GUILDS)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(mode.title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary, maxLines = 1)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Quick Association Chat
        item {
            SectionHeader("Association Global Chat", "Moderated channels • anti-spam protected", Icons.Default.Forum)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("GLOBAL", "LFG", "TRADE").forEach { ch ->
                    FilterChip(
                        selected = chatChannel == ch,
                        onClick = { onSelectChannel(ch) },
                        label = { Text(ch, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        item {
            ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                if (worldChat.isEmpty()) {
                    Text("No messages in $chatChannel yet. Say hello to fellow hunters!", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        worldChat.takeLast(8).forEach { msg ->
                            Text(
                                "[${msg.senderRank}] ${msg.senderName}: ${msg.text}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = chatDraft,
                        onValueChange = { chatDraft = it.take(240) },
                        placeholder = { Text("Send safe message...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (chatDraft.isNotBlank()) {
                                onSendChat(chatDraft)
                                chatDraft = ""
                            }
                        },
                        modifier = Modifier.testTag("world_chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send global message", tint = MonarchVioletGlow)
                    }
                }
            }
        }
    }
}
