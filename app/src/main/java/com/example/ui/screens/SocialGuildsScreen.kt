package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.ArcaneCard
import com.example.ui.components.RankBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@Composable
fun SocialGuildsScreen(
    profile: HunterProfile,
    guilds: List<Guild>,
    guildMessages: List<ChatMessage>,
    friends: List<FriendEntry>,
    onlineHunters: List<WorldPresence>,
    onCreateGuild: (String, String, String) -> Unit,
    onJoinGuild: (Guild) -> Unit,
    onContributeGuild: (Guild) -> Unit,
    onSendGuildChat: (Guild, String) -> Unit,
    onSaveFriendRelation: (String, String, String, String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    var gName by remember { mutableStateOf("") }
    var gTag by remember { mutableStateOf("") }
    var gDesc by remember { mutableStateOf("") }
    var chatDraft by remember { mutableStateOf("") }
    val myGuild = guilds.firstOrNull { it.id == profile.guildId }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab, containerColor = AbyssSlate) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Guild HQ") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Friends (${friends.count { it.relation != "BLOCKED" }})") })
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (subTab == 0) {
                if (myGuild != null) {
                    item {
                        ArcaneCard(borderColor = MonarchViolet, modifier = Modifier.fillMaxWidth()) {
                            Text("[${myGuild.tag}] ${myGuild.name}", style = MaterialTheme.typography.headlineMedium, color = MonarchVioletGlow)
                            Text("Leader: ${myGuild.leaderName} • Lv.${myGuild.level} • Members: ${myGuild.memberCount}/${myGuild.maxMembers}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            Text("Guild Missions Completed: ${myGuild.guildMissionProgress} • Wars Won: ${myGuild.guildWarsWon}", style = MaterialTheme.typography.labelMedium, color = SovereignGoldSoft)
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { onContributeGuild(myGuild) },
                                colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("CONTRIBUTE GUILD MISSION (+250 XP)")
                            }
                        }
                    }
                    item {
                        ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Guild Chat", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Spacer(Modifier.height(6.dp))
                            guildMessages.takeLast(10).forEach { m ->
                                Text("[${m.senderRank}] ${m.senderName}: ${m.text}", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = chatDraft,
                                    onValueChange = { chatDraft = it.take(240) },
                                    placeholder = { Text("Message guild...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = {
                                    if (chatDraft.isNotBlank()) {
                                        onSendGuildChat(myGuild, chatDraft)
                                        chatDraft = ""
                                    }
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send guild message", tint = MonarchVioletGlow)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        SectionHeader("Create a Hunter Guild", "Lead officers, complete guild missions & win wars", Icons.Default.Groups)
                        Spacer(Modifier.height(8.dp))
                        ArcaneCard(borderColor = MonarchViolet.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(value = gName, onValueChange = { gName = it.take(36) }, label = { Text("Guild Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(value = gTag, onValueChange = { gTag = it.uppercase().take(6) }, label = { Text("Tag (2-6 letters)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(value = gDesc, onValueChange = { gDesc = it.take(160) }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { onCreateGuild(gName, gTag, gDesc) },
                                enabled = gName.trim().length >= 2 && gTag.trim().length >= 2,
                                colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_guild_button")
                            ) {
                                Text("FOUND GUILD")
                            }
                        }
                    }
                }

                item { Text("RECRUITING GUILDS (${guilds.size})", style = MaterialTheme.typography.labelMedium, color = InkSecondary) }
                items(guilds, key = { it.id }) { g ->
                    ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("[${g.tag}] ${g.name}", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text("Lv.${g.level} • ${g.memberCount}/${g.maxMembers} • Leader: ${g.leaderName}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            }
                            if (profile.guildId != g.id) {
                                Button(onClick = { onJoinGuild(g) }) { Text("JOIN") }
                            } else {
                                Text("MEMBER", style = MaterialTheme.typography.labelSmall, color = EmeraldSync)
                            }
                        }
                    }
                }
            } else {
                item { SectionHeader("Friends & Online Hunters", "Real-time players visible in Citadel Plaza", Icons.Default.People) }
                val others = onlineHunters.filter { it.userId != profile.userId }
                if (others.isNotEmpty()) {
                    item { Text("ONLINE NOW", style = MaterialTheme.typography.labelMedium, color = EmeraldSync) }
                    items(others, key = { it.userId }) { o ->
                        ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RankBadge(o.hunterRank)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(o.hunterName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                    Text("Lv.${o.level} • ${o.worldZone}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                                TextButton(onClick = { onSaveFriendRelation(o.userId, o.hunterName, o.hunterRank, "FRIEND") }) {
                                    Text("ADD")
                                }
                                TextButton(onClick = { onSaveFriendRelation(o.userId, o.hunterName, o.hunterRank, "BLOCKED") }) {
                                    Text("BLOCK", color = MythicCrimson)
                                }
                            }
                        }
                    }
                }
                item { Text("SAVED FRIENDS & BLOCKS", style = MaterialTheme.typography.labelMedium, color = InkSecondary) }
                if (friends.isEmpty()) {
                    item {
                        ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Meet online hunters in the Citadel Plaza or rooms to add friends!", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                } else {
                    items(friends, key = { it.id }) { f ->
                        ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RankBadge(f.friendRank)
                                Spacer(Modifier.width(8.dp))
                                Text(f.friendName, style = MaterialTheme.typography.titleSmall, color = InkPrimary, modifier = Modifier.weight(1f))
                                Text(
                                    f.relation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (f.relation == "BLOCKED") MythicCrimson else EmeraldSync
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
