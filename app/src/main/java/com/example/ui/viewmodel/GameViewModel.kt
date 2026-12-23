package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppTab {
    WORLD_HUB, ROOMS, DUNGEONS, SHADOWS, MISSIONS, GUILDS, PVP, PROFILE, SETTINGS
}

data class ActiveBattleConfig(
    val mode: GameMode,
    val title: String,
    val bossName: String,
    val bossMaxHp: Long,
    val roomId: String? = null,
    val worldEvent: WorldEvent? = null,
    val pvpModeLabel: String = "1v1 Ranked"
)

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val repository: ShadowRepository,
    val currentUserId: String
) : ViewModel() {

    val soundEngine = SoundEngine()

    private val _selectedTab = MutableStateFlow(AppTab.WORLD_HUB)
    val selectedTab = _selectedTab.asStateFlow()

    private val _activeBattle = MutableStateFlow<ActiveBattleConfig?>(null)
    val activeBattle = _activeBattle.asStateFlow()

    private val _selectedRoomId = MutableStateFlow<String?>(null)
    val selectedRoomId = _selectedRoomId.asStateFlow()

    private val _worldChatChannel = MutableStateFlow("GLOBAL")
    val worldChatChannel = _worldChatChannel.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage = _bannerMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy = _isBusy.asStateFlow()

    // Two-tier Flow unwrapping helper matching Firebase Firestore invariants
    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("ShadowVM", "Error observing $tag", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<HunterProfile?>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val inventoryState: StateFlow<UiState<List<InventoryItem>>> =
        repository.observeInventory(currentUserId).toUiState("inventory")

    val shadowsState: StateFlow<UiState<List<ShadowCompanion>>> =
        repository.observeShadows(currentUserId).toUiState("shadows")

    val ownedDungeonsState: StateFlow<UiState<List<OwnedDungeon>>> =
        repository.observeOwnedDungeons(currentUserId).toUiState("ownedDungeons")

    val missionsState: StateFlow<UiState<List<MissionRecord>>> =
        repository.observeMissions(currentUserId).toUiState("missions")

    val friendsState: StateFlow<UiState<List<FriendEntry>>> =
        repository.observeFriends(currentUserId).toUiState("friends")

    val onlineWorldState: StateFlow<UiState<List<WorldPresence>>> =
        repository.observeOnlineWorld(currentUserId).toUiState("onlineWorld")

    val publicRoomsState: StateFlow<UiState<List<MultiplayerRoom>>> =
        repository.observePublicRooms(currentUserId).toUiState("publicRooms")

    val guildsState: StateFlow<UiState<List<Guild>>> =
        repository.observeGuilds(currentUserId).toUiState("guilds")

    val marketplaceState: StateFlow<UiState<List<MarketplaceListing>>> =
        repository.observeMarketplace(currentUserId).toUiState("marketplace")

    val leaderboardState: StateFlow<UiState<List<PvpMatchRecord>>> =
        repository.observeLeaderboard(currentUserId).toUiState("leaderboard")

    val worldEventsState: StateFlow<UiState<List<WorldEvent>>> =
        repository.observeWorldEvents(currentUserId).toUiState("worldEvents")

    val selectedRoomState: StateFlow<UiState<MultiplayerRoom?>> =
        _selectedRoomId.flatMapLatest { rid ->
            if (rid.isNullOrBlank()) flowOf(null)
            else repository.observeRoom(currentUserId, rid)
        }.toUiState("selectedRoom")

    val roomMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _selectedRoomId.flatMapLatest { rid ->
            if (rid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomMessages(currentUserId, rid)
        }.toUiState("roomMessages")

    val worldChatState: StateFlow<UiState<List<ChatMessage>>> =
        _worldChatChannel.flatMapLatest { ch ->
            repository.observeWorldChat(currentUserId, ch)
        }.toUiState("worldChat")

    val guildMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        profileState.flatMapLatest { st ->
            val gid = (st as? UiState.Success)?.data?.guildId.orEmpty()
            if (gid.isBlank()) flowOf(emptyList())
            else repository.observeGuildMessages(currentUserId, gid)
        }.toUiState("guildMessages")

    init {
        viewModelScope.launch {
            profileState.collect { st ->
                val p = (st as? UiState.Success)?.data ?: return@collect
                soundEngine.sfxEnabled = p.soundEnabled
                soundEngine.musicEnabled = p.musicEnabled
                if (p.musicEnabled) soundEngine.startAmbientMusic() else soundEngine.stopAmbientMusic()
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun setWorldChatChannel(channel: String) {
        _worldChatChannel.value = channel
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    private fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun launchBattle(config: ActiveBattleConfig) {
        _activeBattle.value = config
        if (config.mode == GameMode.BOSS_RAID || config.mode == GameMode.SPECIAL_EVENT) {
            soundEngine.playBossRoar()
        }
    }

    fun exitBattle() {
        _activeBattle.value = null
    }

    fun clearSelectedRoom() {
        _selectedRoomId.value = null
    }

    fun selectRoom(roomId: String) {
        _selectedRoomId.value = roomId
    }

    // --- Actions ---

    fun createHunter(name: String, hunterClass: HunterClass) = runAction("Hunter registered!") {
        repository.createHunterProfile(name, hunterClass)
    }

    fun allocateStat(profile: HunterProfile, statKey: String) = runAction("Allocated +1 ${statKey.uppercase()}") {
        repository.allocateStat(profile, statKey)
    }

    fun triggerAwakening(profile: HunterProfile) = runAction("Shadow Awakening Unleashed!") {
        soundEngine.playUltimate()
        repository.triggerAwakening(profile)
    }

    fun claimMission(mission: MissionRecord) = runAction("Claimed +${mission.rewardGold}G / +${mission.rewardXp}XP!") {
        soundEngine.playVictory()
        repository.claimMission(mission)
    }

    fun equipItem(item: InventoryItem) = runAction("Equipped ${item.name}") {
        repository.equipItem(item)
    }

    fun sellItem(item: InventoryItem) = runAction("Sold ${item.name}") {
        repository.sellItem(item)
    }

    fun buyShopItem(template: ShopGearTemplate) = runAction("Purchased ${template.name}") {
        repository.buyShopItem(template)
    }

    fun extractShadow(template: ShadowTemplate) = runAction("Extracted ${template.name} into Shadow Army!") {
        soundEngine.playUltimate()
        repository.extractShadow(template)
    }

    fun upgradeShadow(shadow: ShadowCompanion) = runAction("${shadow.name} grew stronger!") {
        soundEngine.playSkill()
        repository.upgradeShadow(shadow)
    }

    fun toggleShadowDeploy(shadow: ShadowCompanion, slot: Long) = runAction(
        if (shadow.deployed) "${shadow.name} returned to shadow storage" else "${shadow.name} deployed!"
    ) {
        repository.toggleShadowDeploy(shadow, slot)
    }

    fun purchaseDungeon(template: DungeonTemplate, useKey: Boolean) = runAction("Unlocked ${template.title}!") {
        repository.purchaseDungeon(template, useKey)
    }

    fun listOnMarketplace(profile: HunterProfile, item: InventoryItem, priceGold: Long) =
        runAction("Listed ${item.name} for ${priceGold}G") {
            repository.listOnMarketplace(profile, item, priceGold)
        }

    fun buyListing(listing: MarketplaceListing) = runAction("Bought ${listing.itemName}!") {
        repository.buyListing(listing)
    }

    fun cancelListing(listing: MarketplaceListing) = runAction("Cancelled listing") {
        repository.cancelListing(listing)
    }

    fun createRoom(
        profile: HunterProfile,
        name: String,
        visibility: String,
        mode: String,
        dungeonTier: String,
        difficulty: String,
        maxPlayers: Int,
        bossMaxHp: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createRoom(profile, name, visibility, mode, dungeonTier, difficulty, maxPlayers, bossMaxHp)
            _isBusy.value = false
            res.onSuccess { rid ->
                _selectedRoomId.value = rid
                showBanner("Room created & synced!")
            }.onFailure { showBanner(it.message ?: "Failed to create room") }
        }
    }

    fun joinRoom(profile: HunterProfile, room: MultiplayerRoom) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinRoomById(profile, room)
            _isBusy.value = false
            res.onSuccess {
                _selectedRoomId.value = room.id
                showBanner("Joined ${room.roomName}")
            }.onFailure { showBanner(it.message ?: "Failed to join room") }
        }
    }

    fun joinRoomByCode(profile: HunterProfile, code: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinRoomByInviteCode(profile, code)
            _isBusy.value = false
            res.onSuccess { rid ->
                _selectedRoomId.value = rid
                showBanner("Joined room $code!")
            }.onFailure { showBanner(it.message ?: "Invite code not found") }
        }
    }

    fun toggleReady(room: MultiplayerRoom) = runAction("Ready status updated") {
        repository.toggleReady(room)
    }

    fun kickMember(room: MultiplayerRoom, targetUid: String) = runAction("Member removed from room") {
        repository.kickMember(room, targetUid)
    }

    fun startRoomRaid(room: MultiplayerRoom) {
        viewModelScope.launch {
            val res = repository.startRoomCombat(room)
            res.onSuccess {
                launchBattle(
                    ActiveBattleConfig(
                        mode = if (room.mode.startsWith("PVP")) GameMode.PVP else GameMode.MULTIPLAYER_DUNGEON,
                        title = room.roomName,
                        bossName = "${room.dungeonTier} Rift Sovereign",
                        bossMaxHp = room.bossMaxHp,
                        roomId = room.id,
                        pvpModeLabel = room.mode
                    )
                )
            }.onFailure { showBanner(it.message ?: "Could not start raid") }
        }
    }

    fun sendRoomChat(profile: HunterProfile, room: MultiplayerRoom, text: String) {
        viewModelScope.launch {
            repository.sendRoomChat(profile, room, text).onFailure { showBanner(it.message ?: "Chat blocked") }
        }
    }

    fun createGuild(profile: HunterProfile, name: String, tag: String, desc: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createGuild(profile, name, tag, desc)
            _isBusy.value = false
            res.onSuccess { showBanner("Guild [$tag] $name founded!") }
                .onFailure { showBanner(it.message ?: "Could not create guild") }
        }
    }

    fun joinGuild(guild: Guild) = runAction("Joined guild [${guild.tag}] ${guild.name}!") {
        repository.joinGuild(guild)
    }

    fun contributeGuild(guild: Guild) = runAction("Guild mission progress contributed!") {
        repository.contributeGuildMission(guild)
    }

    fun sendGuildChat(profile: HunterProfile, guild: Guild, text: String) {
        viewModelScope.launch {
            repository.sendGuildChat(profile, guild, text).onFailure { showBanner(it.message ?: "Chat blocked") }
        }
    }

    fun sendWorldChat(profile: HunterProfile, text: String) {
        viewModelScope.launch {
            repository.sendWorldChat(profile, _worldChatChannel.value, text)
                .onFailure { showBanner(it.message ?: "Chat error") }
        }
    }

    fun saveFriendRelation(targetUid: String, name: String, rank: String, relation: String) =
        runAction(if (relation == "BLOCKED") "Blocked $name" else "Added $name!") {
            repository.saveFriendRelation(targetUid, name, rank, relation)
        }

    fun submitReport(targetName: String, targetUid: String, reason: String, details: String) =
        runAction("Report submitted for safety review.") {
            repository.submitSafetyReport(targetName, targetUid, reason, details)
        }

    fun updateSettings(graphics: String, sound: Boolean, music: Boolean) = runAction("Settings saved to cloud") {
        repository.updateSettings(graphics, sound, music)
    }

    fun syncPresence(profile: HunterProfile, posX: Double, posZ: Double, zone: String = "CITADEL_PLAZA") {
        viewModelScope.launch {
            repository.updateWorldPresence(
                hunterName = profile.hunterName,
                hunterRank = profile.hunterRank,
                hunterClass = profile.hunterClass,
                level = profile.level,
                equippedWeapon = profile.equippedWeapon,
                posX = posX,
                posZ = posZ,
                yaw = 0.0,
                zone = zone,
                statusNote = "Online"
            )
        }
    }

    fun handleBattleBossDamage(config: ActiveBattleConfig, damage: Long) {
        viewModelScope.launch {
            val rid = config.roomId
            if (!rid.isNullOrBlank()) {
                val room = (selectedRoomState.value as? UiState.Success)?.data
                if (room != null) {
                    repository.applyRoomBossDamage(rid, room.bossHp, damage, room.combatTick)
                }
            }
            config.worldEvent?.let { ev ->
                repository.damageWorldEventBoss(ev, damage)
            }
        }
    }

    fun handleBattleVictory(profile: HunterProfile, config: ActiveBattleConfig, damageDealt: Long) {
        viewModelScope.launch {
            val (xp, gold, keys, essence, cat) = when (config.mode) {
                GameMode.BOSS_RAID, GameMode.SPECIAL_EVENT -> listOf(420L, 950L, 2L, 2L, "BOSS")
                GameMode.MULTIPLAYER_DUNGEON -> listOf(340L, 720L, 1L, 1L, "DUNGEON")
                GameMode.PVP -> {
                    repository.recordPvpResult(profile, config.pvpModeLabel, "Hunter Kairo", true, damageDealt)
                    listOf(260L, 450L, 1L, 1L, "MULTIPLAYER")
                }
                else -> listOf(220L, 420L, 1L, 1L, "STORY")
            }
            val res = repository.grantCombatRewards(profile, xp as Long, gold as Long, keys as Long, essence as Long, cat as String)
            repository.advanceMissions(currentUserId, "REPEATABLE")
            repository.advanceMissions(currentUserId, "SIDE")
            res.onSuccess { leveled ->
                showBanner(
                    if (leveled) "LEVEL UP! Earned +${gold}G & +${xp}XP"
                    else "Victory! +${gold}G, +${xp}XP, +${essence} Shadow Essence"
                )
            }
        }
    }

    fun handleBattleDefeat(profile: HunterProfile, config: ActiveBattleConfig) {
        if (config.mode == GameMode.PVP) {
            viewModelScope.launch {
                repository.recordPvpResult(profile, config.pvpModeLabel, "Hunter Kairo", false, 0L)
                showBanner("Defeat in Arena. Rating adjusted.")
            }
        }
    }

    private fun runAction(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess { showBanner(successMsg) }
                .onFailure { showBanner(it.message ?: "Action failed. Retry.") }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stopAmbientMusic()
    }
}
