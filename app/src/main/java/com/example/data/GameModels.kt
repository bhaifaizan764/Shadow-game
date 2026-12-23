package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class HunterClass(val displayName: String, val weaponType: String, val primaryStat: String) {
    SHADOW_BLADE("Shadow Blade", "Twin Daggers", "AGI"),
    VANGUARD("Obsidian Vanguard", "Greatsword", "STR"),
    ARCANE_MAGE("Rift Arcanist", "Astral Staff", "INT"),
    VOID_REAPER("Void Reaper", "Soul Scythe", "STR")
}

enum class HunterRank(val label: String, val minLevel: Int, val powerMult: Float) {
    E("E-Rank", 1, 1.0f),
    D("D-Rank", 5, 1.25f),
    C("C-Rank", 10, 1.55f),
    B("B-Rank", 18, 1.95f),
    A("A-Rank", 28, 2.5f),
    S("S-Rank", 40, 3.3f),
    SS("SS-Rank", 60, 4.4f),
    MONARCH("Monarch", 85, 6.0f);

    companion object {
        fun fromName(raw: String): HunterRank =
            entries.firstOrNull { it.name == raw } ?: E

        fun rankForLevel(level: Int): HunterRank =
            entries.lastOrNull { level >= it.minLevel } ?: E
    }
}

enum class GameMode(val title: String, val subtitle: String) {
    ONLINE_WORLD("Online World", "Shared Citadel Plaza"),
    SINGLE_PLAYER("Solo Hunt", "Story & Endless Rifts"),
    MULTIPLAYER_DUNGEON("Co-op Dungeon", "1-5 Player Raids"),
    PVP("PvP Arena", "1v1, 2v2, Wars & Ranked"),
    GUILD("Guild HQ", "Alliances & Guild Wars"),
    BOSS_RAID("Boss Raid", "Dimensional Colossi"),
    SPECIAL_EVENT("Global Event", "World Boss & Invasions")
}

enum class GraphicsQuality(val particleBudget: Int, val fogSteps: Int) {
    LOW(16, 1),
    MEDIUM(30, 2),
    HIGH(48, 3),
    ULTRA(72, 4);

    companion object {
        fun fromName(raw: String): GraphicsQuality =
            entries.firstOrNull { it.name == raw } ?: HIGH
    }
}

@Keep
@IgnoreExtraProperties
data class HunterProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hunterName: String = "",
    val hunterClass: String = HunterClass.SHADOW_BLADE.name,
    val level: Long = 1L,
    val xp: Long = 0L,
    val hunterRank: String = HunterRank.E.name,
    val str: Long = 12L,
    val agi: Long = 12L,
    val intel: Long = 10L,
    val vit: Long = 12L,
    val def: Long = 10L,
    val skillPoints: Long = 5L,
    val gold: Long = 1500L,
    val dungeonKeys: Long = 3L,
    val awakened: Boolean = false,
    val transformationForm: String = "INITIATE",
    val guildId: String = "",
    val guildName: String = "",
    val pvpRating: Long = 1000L,
    val pvpWins: Long = 0L,
    val pvpLosses: Long = 0L,
    val completedMissions: Long = 0L,
    val equippedWeapon: String = "Obsidian Fang",
    val equippedArmor: String = "Nightweave Coat",
    val equippedAccessory: String = "Rift Band",
    val graphicsQuality: String = GraphicsQuality.HIGH.name,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val combatPower: Int
        get() {
            val rankMult = HunterRank.fromName(hunterRank).powerMult
            val base = (str * 4 + agi * 3 + intel * 3 + vit * 2 + def * 3 + level * 20).toFloat()
            val awakenMult = if (awakened) 1.3f else 1.0f
            return (base * rankMult * awakenMult).toInt()
        }

    val maxHp: Int
        get() = (180 + vit * 24 + def * 8 + level * 35).toInt()

    val maxMp: Int
        get() = (100 + intel * 16 + level * 12).toInt()

    val xpToNextLevel: Long
        get() = 180L + level * 95L
}

@Keep
@IgnoreExtraProperties
data class WorldPresence(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hunterName: String = "",
    val hunterRank: String = "E",
    val hunterClass: String = HunterClass.SHADOW_BLADE.name,
    val level: Long = 1L,
    val worldZone: String = "CITADEL_PLAZA",
    val posX: Double = 0.0,
    val posZ: Double = 0.0,
    val facingYaw: Double = 0.0,
    val online: Boolean = true,
    val equippedWeapon: String = "",
    val statusNote: String = "Exploring",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "MATERIAL",
    val rarity: String = "COMMON",
    val powerBonus: Long = 0L,
    val quantity: Long = 1L,
    val equipped: Boolean = false,
    val sellValue: Long = 50L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShadowCompanion(
    @DocumentId val id: String = "",
    val name: String = "",
    val archetype: String = "KNIGHT",
    val role: String = "TANK",
    val grade: String = "SOLDIER",
    val level: Long = 1L,
    val power: Long = 80L,
    val evolutionStage: Long = 1L,
    val skillName: String = "Abyssal Guard",
    val deployed: Boolean = false,
    val formationSlot: Long = -1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OwnedDungeon(
    @DocumentId val id: String = "",
    val dungeonCode: String = "",
    val title: String = "",
    val tier: String = "NORMAL",
    val difficulty: String = "NORMAL",
    val recommendedLevel: Long = 1L,
    val minRank: String = "E",
    val entryFee: Long = 0L,
    val usesRemaining: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MissionRecord(
    @DocumentId val id: String = "",
    val missionCode: String = "",
    val title: String = "",
    val category: String = "STORY",
    val objective: String = "",
    val progress: Long = 0L,
    val target: Long = 1L,
    val rewardGold: Long = 200L,
    val rewardXp: Long = 120L,
    val rewardKeys: Long = 0L,
    val status: String = "ACTIVE",
    val repeatCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val friendName: String = "",
    val friendRank: String = "E",
    val relation: String = "FRIEND",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MultiplayerRoom(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val roomName: String = "",
    val inviteCode: String = "",
    val visibility: String = "PUBLIC",
    val mode: String = "DUNGEON",
    val dungeonTier: String = "NORMAL",
    val difficulty: String = "NORMAL",
    val maxPlayers: Long = 5L,
    val status: String = "LOBBY",
    val memberUids: List<String> = emptyList(),
    val readyUids: List<String> = emptyList(),
    val membersSummary: List<String> = emptyList(),
    val bossHp: Long = 5000L,
    val bossMaxHp: Long = 5000L,
    val combatTick: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Guild(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val leaderId: String = "",
    val leaderName: String = "",
    val description: String = "",
    val level: Long = 1L,
    val xp: Long = 0L,
    val memberCount: Long = 1L,
    val maxMembers: Long = 30L,
    val recruiting: Boolean = true,
    val memberUids: List<String> = emptyList(),
    val officerUids: List<String> = emptyList(),
    val guildMissionProgress: Long = 0L,
    val guildWarsWon: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val scopeId: String = "GLOBAL",
    val senderId: String = "",
    val senderName: String = "",
    val senderRank: String = "E",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val itemName: String = "",
    val category: String = "WEAPON",
    val rarity: String = "RARE",
    val powerBonus: Long = 0L,
    val priceGold: Long = 100L,
    val quantity: Long = 1L,
    val status: String = "ACTIVE",
    val buyerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PvpMatchRecord(
    @DocumentId val id: String = "",
    val playerUid: String = "",
    val playerName: String = "",
    val hunterRank: String = "E",
    val mode: String = "PVP_1V1",
    val opponentName: String = "",
    val result: String = "WIN",
    val ratingDelta: Long = 0L,
    val newRating: Long = 1000L,
    val damageDealt: Long = 0L,
    val season: String = "S1",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val eventType: String = "WORLD_BOSS",
    val description: String = "",
    val bossName: String = "",
    val bossHp: Long = 50000L,
    val bossMaxHp: Long = 50000L,
    val rewardPool: Long = 10000L,
    val active: Boolean = true,
    val participantsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
