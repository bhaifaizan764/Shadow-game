package com.example.data

data class DungeonTemplate(
    val code: String,
    val title: String,
    val tier: String,
    val recommendedLevel: Int,
    val minRank: String,
    val priceGold: Long,
    val priceKeys: Long,
    val bossName: String,
    val bossMaxHp: Long,
    val usesGranted: Long,
    val themeColorHex: Long
)

data class ShadowTemplate(
    val code: String,
    val name: String,
    val archetype: String,
    val role: String,
    val baseGrade: String,
    val basePower: Long,
    val skillName: String,
    val extractEssenceCost: Long,
    val extractGoldCost: Long
)

data class MissionTemplate(
    val code: String,
    val title: String,
    val category: String,
    val objective: String,
    val target: Long,
    val rewardGold: Long,
    val rewardXp: Long,
    val rewardKeys: Long
)

data class ShopGearTemplate(
    val name: String,
    val category: String,
    val rarity: String,
    val powerBonus: Long,
    val priceGold: Long
)

object GameCatalog {

    val dungeonTemplates: List<DungeonTemplate> = listOf(
        DungeonTemplate("ASH_CATACOMB", "Ashen Catacombs", "NORMAL", 1, "E", 250L, 1L, "Hollow Warden", 2400L, 3L, 0xFF38BDF8),
        DungeonTemplate("MIST_FOUNDRY", "Mistrail Foundry", "RARE", 5, "D", 650L, 1L, "Ironclad Sentinel", 5200L, 3L, 0xFF22D3EE),
        DungeonTemplate("CRIMSON_SANCTUM", "Crimson Sanctum", "EPIC", 12, "C", 1400L, 2L, "Vaelor Bloodpriest", 9800L, 2L, 0xFFA855F7),
        DungeonTemplate("OBSIDIAN_THRONE", "Obsidian Throne", "LEGENDARY", 22, "B", 2900L, 2L, "Kragor Ash-King", 18500L, 2L, 0xFFF59E0B),
        DungeonTemplate("ECLIPSE_VAULT", "Eclipse Secret Vault", "SECRET", 30, "A", 4500L, 3L, "Null Mirage", 26000L, 2L, 0xFFEC4899),
        DungeonTemplate("ARCHON_CITADEL", "Archon Citadel Raid", "BOSS", 40, "S", 6800L, 4L, "Archon Malakor", 42000L, 2L, 0xFFF43F5E),
        DungeonTemplate("ASTRAL_RIFT", "Astral Fracture", "DIMENSIONAL", 60, "SS", 12000L, 5L, "Chrono Sovereign", 85000L, 1L, 0xFF9D5CFF)
    )

    val shadowTemplates: List<ShadowTemplate> = listOf(
        ShadowTemplate("NOCTURNIS", "Nocturnis", "KNIGHT", "TANK", "KNIGHT", 220L, "Aegis of Dusk", 1L, 400L),
        ShadowTemplate("VEILFANG", "Veilfang", "ASSASSIN", "DPS", "ELITE", 260L, "Phantom Rend", 1L, 500L),
        ShadowTemplate("CINDERMAW", "Cindermaw", "TITAN", "BOSS_BREAKER", "GENERAL", 390L, "Basalt Breaker", 2L, 950L),
        ShadowTemplate("GLOOMWING", "Gloomwing", "ARCHER", "DPS", "ELITE", 240L, "Umbral Volley", 1L, 550L),
        ShadowTemplate("OBSIDIOR", "Obsidior", "MAGE", "SUPPORT", "KNIGHT", 310L, "Sovereign Mend", 2L, 800L),
        ShadowTemplate("ASTRALITH", "Astralith", "WYVERN", "BOSS_BREAKER", "MARSHAL", 520L, "Eclipse Dive", 3L, 1600L)
    )

    val unlimitedMissions: List<MissionTemplate> = listOf(
        MissionTemplate("STORY_01", "Awaken the Rift", "STORY", "Clear a Solo Hunt or Dungeon Rift", 1L, 500L, 280L, 1L),
        MissionTemplate("SIDE_01", "Plaze Resonance", "SIDE", "Defeat monsters in any 3D battle", 5L, 350L, 210L, 0L),
        MissionTemplate("REPEAT_01", "Endless Rift Bounty", "REPEATABLE", "Clear enemies (no daily limit!)", 3L, 420L, 250L, 1L),
        MissionTemplate("HIDDEN_01", "Shadow Whisper", "HIDDEN", "Awaken or extract a Shadow Companion", 1L, 900L, 500L, 2L),
        MissionTemplate("DUNGEON_01", "Gate Conqueror", "DUNGEON", "Host or join a Dungeon Raid", 1L, 800L, 450L, 1L),
        MissionTemplate("GUILD_01", "Banner of Ash", "GUILD", "Contribute progress to Guild HQ", 1L, 650L, 380L, 1L),
        MissionTemplate("MULTI_01", "Vanguard Pact", "MULTIPLAYER", "Enter a multiplayer room or World Plaza", 1L, 600L, 350L, 1L),
        MissionTemplate("BOSS_01", "Colossus Breaker", "BOSS", "Defeat a Boss Raid or World Boss", 1L, 1400L, 820L, 2L)
    )

    val associationShop: List<ShopGearTemplate> = listOf(
        ShopGearTemplate("Riftsteel Daggers", "WEAPON", "RARE", 58L, 450L),
        ShopGearTemplate("Eclipse Greatsword", "WEAPON", "EPIC", 115L, 1250L),
        ShopGearTemplate("Monarch Soulblade", "WEAPON", "LEGENDARY", 240L, 3400L),
        ShopGearTemplate("Astral Weave Armor", "ARMOR", "EPIC", 92L, 1100L),
        ShopGearTemplate("Vanguard Plate", "ARMOR", "LEGENDARY", 195L, 3100L),
        ShopGearTemplate("Sovereign Signet", "ACCESSORY", "MYTHIC", 310L, 5500L),
        ShopGearTemplate("Shadow Essence Core", "MATERIAL", "RARE", 0L, 220L),
        ShopGearTemplate("Crimson Elixir", "CONSUMABLE", "COMMON", 0L, 120L),
        ShopGearTemplate("Dimensional Key", "KEY", "EPIC", 0L, 400L)
    )

    val defaultWeaponForClass = mapOf(
        HunterClass.SHADOW_BLADE.name to "Obsidian Fang",
        HunterClass.VANGUARD.name to "Ashen Greatsword",
        HunterClass.ARCANE_MAGE.name to "Rift Conduit",
        HunterClass.VOID_REAPER.name to "Umbral Scythe"
    )

    val profanityBlockList = listOf("hackfree", "cheatbuy", "scam", "toxicidiot", "freekeys")

    fun moderateMessage(raw: String): String {
        var clean = raw.trim().take(240)
        for (word in profanityBlockList) {
            clean = clean.replace(Regex(word, RegexOption.IGNORE_CASE), "***")
        }
        return clean
    }

    fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }
}
