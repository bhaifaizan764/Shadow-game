package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.ArcaneCard
import com.example.ui.components.RankBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@Composable
fun RoomsScreen(
    profile: HunterProfile,
    publicRooms: List<MultiplayerRoom>,
    selectedRoom: MultiplayerRoom?,
    roomMessages: List<ChatMessage>,
    onCreateRoom: (name: String, visibility: String, mode: String, tier: String, difficulty: String, maxPlayers: Int, bossMaxHp: Long) -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
    onJoinByCode: (String) -> Unit,
    onToggleReady: (MultiplayerRoom) -> Unit,
    onKickMember: (MultiplayerRoom, String) -> Unit,
    onStartRaid: (MultiplayerRoom) -> Unit,
    onSendRoomChat: (MultiplayerRoom, String) -> Unit,
    onCloseRoom: () -> Unit,
    onReportPlayer: (String, String) -> Unit
) {
    var roomName by remember { mutableStateOf("") }
    var inviteCodeInput by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var selectedTier by remember { mutableStateOf("RARE") }
    var selectedDifficulty by remember { mutableStateOf("NORMAL") }
    var chatDraft by remember { mutableStateOf("") }

    if (selectedRoom != null) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onCloseRoom) {
                        Icon(Icons.Default.Close, contentDescription = "Leave room view", tint = InkPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedRoom.roomName, style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                        Text(
                            "CODE: ${selectedRoom.inviteCode} • ${selectedRoom.visibility} • ${selectedRoom.dungeonTier} (${selectedRoom.difficulty})",
                            style = MaterialTheme.typography.labelMedium,
                            color = RiftCyan
                        )
                    }
                }
            }
            item {
                ArcaneCard(borderColor = MonarchViolet, modifier = Modifier.fillMaxWidth()) {
                    Text("Party Roster (${selectedRoom.memberUids.size}/${selectedRoom.maxPlayers})", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Spacer(Modifier.height(8.dp))
                    selectedRoom.memberUids.forEachIndexed { idx, uid ->
                        val summary = selectedRoom.membersSummary.getOrNull(idx)?.split("|")
                        val name = summary?.getOrNull(0) ?: "Hunter"
                        val rank = summary?.getOrNull(1) ?: "E"
                        val lv = summary?.getOrNull(2) ?: "1"
                        val ready = uid in selectedRoom.readyUids
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RankBadge(rank)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "$name (Lv.$lv)${if (uid == selectedRoom.ownerId) " ★" else ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (ready) "READY" else "WAIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ready) EmeraldSync else SovereignGold
                            )
                            if (selectedRoom.ownerId == profile.userId && uid != profile.userId) {
                                IconButton(onClick = { onKickMember(selectedRoom, uid) }) {
                                    Icon(Icons.Default.PersonRemove, contentDescription = "Kick member", tint = MythicCrimson)
                                }
                            } else if (uid != profile.userId) {
                                IconButton(onClick = { onReportPlayer(name, uid) }) {
                                    Icon(Icons.Default.Flag, contentDescription = "Report player", tint = InkMuted)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onToggleReady(selectedRoom) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (profile.userId in selectedRoom.readyUids) "UNREADY" else "READY UP")
                        }
                        if (selectedRoom.ownerId == profile.userId) {
                            Button(
                                onClick = { onStartRaid(selectedRoom) },
                                colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("start_room_raid_button")
                            ) {
                                Text("START RAID")
                            }
                        }
                    }
                }
            }
            item {
                ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Room Chat", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Spacer(Modifier.height(6.dp))
                    roomMessages.takeLast(12).forEach { m ->
                        Text("[${m.senderRank}] ${m.senderName}: ${m.text}", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = chatDraft,
                            onValueChange = { chatDraft = it.take(280) },
                            placeholder = { Text("Coordinate strategy...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (chatDraft.isNotBlank()) {
                                onSendRoomChat(selectedRoom, chatDraft)
                                chatDraft = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send room chat", tint = MonarchVioletGlow)
                        }
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader("Multiplayer Rooms", "Create public/private lobbies (1–5 hunters) or join by invite code", Icons.Default.Groups)
        }
        item {
            ArcaneCard(borderColor = MonarchViolet.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                Text("Create Dungeon Room", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = roomName,
                    onValueChange = { roomName = it.take(48) },
                    label = { Text("Custom Room Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("room_name_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PUBLIC", "PRIVATE").forEach { v ->
                        FilterChip(selected = visibility == v, onClick = { visibility = v }, label = { Text(v) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NORMAL", "RARE", "EPIC", "BOSS").forEach { t ->
                        FilterChip(selected = selectedTier == t, onClick = { selectedTier = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("NORMAL", "HARD", "NIGHTMARE").forEach { d ->
                        FilterChip(selected = selectedDifficulty == d, onClick = { selectedDifficulty = d }, label = { Text(d, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val hp = when (selectedTier) {
                            "BOSS" -> 22000L
                            "EPIC" -> 11000L
                            "RARE" -> 5800L
                            else -> 3200L
                        }
                        onCreateRoom(roomName, visibility, if (selectedTier == "BOSS") "BOSS_RAID" else "DUNGEON", selectedTier, selectedDifficulty, 5, hp)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_room_button")
                ) {
                    Text("CREATE ROOM & GENERATE CODE")
                }
            }
        }
        item {
            ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                Text("Join by Invite Code", style = MaterialTheme.typography.titleSmall, color = RiftCyan)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inviteCodeInput,
                        onValueChange = { inviteCodeInput = it.uppercase().take(12) },
                        label = { Text("6-Char Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { if (inviteCodeInput.isNotBlank()) onJoinByCode(inviteCodeInput) },
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("JOIN")
                    }
                }
            }
        }
        item {
            Text("PUBLIC LOBBIES (${publicRooms.size})", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
        }
        if (publicRooms.isEmpty()) {
            item {
                ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No open public raids yet. Create one above to invite hunters!", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }
        } else {
            items(publicRooms, key = { it.id }) { room ->
                ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(room.roomName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text(
                                "Host: ${room.ownerName} • ${room.dungeonTier}/${room.difficulty} • ${room.memberUids.size}/${room.maxPlayers} • Code ${room.inviteCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Button(onClick = { onJoinRoom(room) }, shape = RoundedCornerShape(10.dp)) {
                            Text("JOIN")
                        }
                    }
                }
            }
        }
    }
}
