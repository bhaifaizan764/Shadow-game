package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.HunterClass
import com.example.data.HunterProfile
import com.example.data.HunterRank
import com.example.data.InventoryItem
import com.example.ui.components.ArcaneCard
import com.example.ui.components.RankBadge
import com.example.ui.components.RarityChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBar
import com.example.ui.theme.*

@Composable
fun ProfileInventoryScreen(
    profile: HunterProfile,
    inventory: List<InventoryItem>,
    onAllocateStat: (String) -> Unit,
    onAwaken: () -> Unit,
    onEquipItem: (InventoryItem) -> Unit,
    onSellItem: (InventoryItem) -> Unit,
    onListOnMarket: (InventoryItem, Long) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    var listingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var listingPrice by remember { mutableStateOf("500") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab, containerColor = AbyssSlate) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Profile & Stats") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Inventory (${inventory.size})") })
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (subTab == 0) {
                item {
                    ArcaneCard(borderColor = MonarchViolet, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(profile.hunterName, style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
                                val cls = HunterClass.entries.firstOrNull { it.name == profile.hunterClass }?.displayName ?: profile.hunterClass
                                Text("$cls • Form: ${profile.transformationForm}", style = MaterialTheme.typography.bodySmall, color = MonarchVioletGlow)
                            }
                            RankBadge(profile.hunterRank)
                        }
                        Spacer(Modifier.height(10.dp))
                        StatBar("Level ${profile.level} XP", profile.xp.toFloat(), profile.xpToNextLevel.toFloat(), RiftCyan, "${profile.xp}/${profile.xpToNextLevel}")
                        Spacer(Modifier.height(8.dp))
                        Text("Combat Power: ${profile.combatPower} • Gold: ${profile.gold} • Keys: ${profile.dungeonKeys}", style = MaterialTheme.typography.labelMedium, color = SovereignGoldSoft)
                        Text("Equipped: ${profile.equippedWeapon} / ${profile.equippedArmor} / ${profile.equippedAccessory}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onAwaken,
                            colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("awaken_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (profile.awakened) "ASCEND TRANSFORMATION" else "ACTIVATE AWAKENING")
                        }
                    }
                }
                item {
                    SectionHeader("Attributes & Skill Points", "Available Points: ${profile.skillPoints}", Icons.Default.Person)
                }
                val stats = listOf(
                    Triple("str", "Strength (STR)", profile.str),
                    Triple("agi", "Agility (AGI)", profile.agi),
                    Triple("intel", "Intelligence (INT)", profile.intel),
                    Triple("vit", "Vitality (VIT)", profile.vit),
                    Triple("def", "Defense (DEF)", profile.def)
                )
                items(stats) { (key, label, value) ->
                    ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, style = MaterialTheme.typography.titleSmall, color = InkPrimary, modifier = Modifier.weight(1f))
                            Text("$value", style = MaterialTheme.typography.titleLarge, color = RiftCyan)
                            Spacer(Modifier.width(10.dp))
                            IconButton(
                                onClick = { if (profile.skillPoints > 0) onAllocateStat(key) },
                                enabled = profile.skillPoints > 0,
                                modifier = Modifier.testTag("alloc_$key")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Allocate $label", tint = if (profile.skillPoints > 0) SovereignGold else InkMuted)
                            }
                        }
                    }
                }
                item {
                    ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Hunter Association Rank Ladder", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            HunterRank.entries.take(4).forEach { RankBadge(it.name) }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            HunterRank.entries.drop(4).forEach { RankBadge(it.name) }
                        }
                    }
                }
            } else {
                item { SectionHeader("Inventory & Equipment", "Equip gear, sell, or list on Player Marketplace", Icons.Default.Inventory2) }
                if (inventory.isEmpty()) {
                    item {
                        ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Inventory is empty. Clear dungeons or visit the Marketplace!", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                } else {
                    items(inventory, key = { it.id }) { item ->
                        ArcaneCard(borderColor = if (item.equipped) EmeraldSync else BorderArcane, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${item.name}${if (item.quantity > 1) " ×${item.quantity}" else ""}", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                        RarityChip(item.rarity)
                                    }
                                    Text("${item.category} • +${item.powerBonus} CP • Value ${item.sellValue}G", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (item.category in listOf("WEAPON", "ARMOR", "ACCESSORY")) {
                                    Button(onClick = { onEquipItem(item) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Text(if (item.equipped) "EQUIPPED" else "EQUIP")
                                    }
                                }
                                OutlinedButton(onClick = { listingItem = item }, modifier = Modifier.weight(1f).height(48.dp)) {
                                    Text("LIST")
                                }
                                OutlinedButton(onClick = { onSellItem(item) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                    Text("SELL")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val target = listingItem
    if (target != null) {
        AlertDialog(
            onDismissRequest = { listingItem = null },
            title = { Text("List ${target.name}") },
            text = {
                OutlinedTextField(
                    value = listingPrice,
                    onValueChange = { listingPrice = it.filter { ch -> ch.isDigit() }.take(8) },
                    label = { Text("Price (Gold)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val price = listingPrice.toLongOrNull() ?: 500L
                    onListOnMarket(target, price.coerceAtLeast(1L))
                    listingItem = null
                }) { Text("LIST") }
            },
            dismissButton = {
                TextButton(onClick = { listingItem = null }) { Text("Cancel") }
            }
        )
    }
}
