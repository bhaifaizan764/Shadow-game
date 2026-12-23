package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.ArcaneCard
import com.example.ui.components.RankBadge
import com.example.ui.components.RarityChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.ui.viewmodel.ActiveBattleConfig

@Composable
fun DungeonsMarketplaceScreen(
    profile: HunterProfile,
    ownedDungeons: List<OwnedDungeon>,
    listings: List<MarketplaceListing>,
    onPurchaseDungeon: (DungeonTemplate, Boolean) -> Unit,
    onLaunchOwnedDungeon: (ActiveBattleConfig) -> Unit,
    onBuyShopGear: (ShopGearTemplate) -> Unit,
    onBuyListing: (MarketplaceListing) -> Unit,
    onCancelListing: (MarketplaceListing) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab, containerColor = AbyssSlate) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Dungeons", style = MaterialTheme.typography.labelLarge) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Owned (${ownedDungeons.size})", style = MaterialTheme.typography.labelLarge) })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Market", style = MaterialTheme.typography.labelLarge) })
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Gold: ${profile.gold}", style = MaterialTheme.typography.labelLarge, color = SovereignGoldSoft)
                    Text("Dungeon Keys: ${profile.dungeonKeys}", style = MaterialTheme.typography.labelLarge, color = RiftCyan)
                }
            }

            when (subTab) {
                0 -> {
                    item { SectionHeader("Dungeon Marketplace", "Permanent access stored on server — gold or keys", Icons.Default.Key) }
                    items(GameCatalog.dungeonTemplates) { d ->
                        ArcaneCard(borderColor = androidx.compose.ui.graphics.Color(d.themeColorHex).copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(d.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                RankBadge(d.minRank)
                            }
                            Text(
                                "${d.tier} • Rec Lv.${d.recommendedLevel} • Boss: ${d.bossName} • ${d.usesGranted} Access Uses",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onPurchaseDungeon(d, false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SovereignGold, contentColor = InkOnGold),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("${d.priceGold}G", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = { onPurchaseDungeon(d, true) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("${d.priceKeys} KEY", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (ownedDungeons.isEmpty()) {
                        item {
                            ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No owned dungeon certificates yet. Purchase one in the Dungeons tab!", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            }
                        }
                    } else {
                        items(ownedDungeons, key = { it.id }) { od ->
                            ArcaneCard(borderColor = MonarchViolet.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                                Text(od.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text(
                                    "${od.tier} • ${od.difficulty} • Uses Left: ${od.usesRemaining} • Min ${od.minRank}-Rank",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        val template = GameCatalog.dungeonTemplates.firstOrNull { it.code == od.dungeonCode }
                                        onLaunchOwnedDungeon(
                                            ActiveBattleConfig(
                                                mode = GameMode.BOSS_RAID,
                                                title = od.title,
                                                bossName = template?.bossName ?: "Rift Sovereign",
                                                bossMaxHp = template?.bossMaxHp ?: 6000L
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enter_owned_dungeon_button")
                                ) {
                                    Text("OPEN DUNGEON RAID")
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item { SectionHeader("Association Supply", "Official equipment, essences, and dimensional keys", Icons.Default.Storefront) }
                    items(GameCatalog.associationShop) { gear ->
                        ArcaneCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(gear.name, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                        RarityChip(gear.rarity)
                                    }
                                    Text("${gear.category}${if (gear.powerBonus > 0) " • +${gear.powerBonus} CP" else ""}", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                                Button(onClick = { onBuyShopGear(gear) }, shape = RoundedCornerShape(10.dp)) {
                                    Text("${gear.priceGold}G")
                                }
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("PLAYER MARKETPLACE (${listings.size})", style = MaterialTheme.typography.labelMedium, color = RiftCyan)
                    }
                    items(listings, key = { it.id }) { l ->
                        ArcaneCard(borderColor = BorderGlow.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(l.itemName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                        RarityChip(l.rarity)
                                    }
                                    Text("Seller: ${l.sellerName} • ${l.priceGold}G", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                                if (l.sellerId == profile.userId) {
                                    OutlinedButton(onClick = { onCancelListing(l) }) { Text("CANCEL") }
                                } else {
                                    Button(onClick = { onBuyListing(l) }) { Text("BUY") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
