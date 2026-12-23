package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutSafely
import com.example.data.*
import com.example.ui.components.ActionFeedbackBanner
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShadowAscensionTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedGameHost(currentUserId = uid)
        }
    }
}

@Composable
private fun AuthenticatedGameHost(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                GameViewModel(ShadowRepository(db), currentUserId)
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val activeBattle by vm.activeBattle.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val inventoryState by vm.inventoryState.collectAsStateWithLifecycle()
    val shadowsState by vm.shadowsState.collectAsStateWithLifecycle()
    val ownedDungeonsState by vm.ownedDungeonsState.collectAsStateWithLifecycle()
    val missionsState by vm.missionsState.collectAsStateWithLifecycle()
    val friendsState by vm.friendsState.collectAsStateWithLifecycle()
    val onlineWorldState by vm.onlineWorldState.collectAsStateWithLifecycle()
    val publicRoomsState by vm.publicRoomsState.collectAsStateWithLifecycle()
    val selectedRoomState by vm.selectedRoomState.collectAsStateWithLifecycle()
    val roomMessagesState by vm.roomMessagesState.collectAsStateWithLifecycle()
    val guildsState by vm.guildsState.collectAsStateWithLifecycle()
    val guildMessagesState by vm.guildMessagesState.collectAsStateWithLifecycle()
    val marketplaceState by vm.marketplaceState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val worldEventsState by vm.worldEventsState.collectAsStateWithLifecycle()
    val worldChatState by vm.worldChatState.collectAsStateWithLifecycle()
    val worldChatChannel by vm.worldChatChannel.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val inventory = (inventoryState as? UiState.Success)?.data.orEmpty()
    val shadows = (shadowsState as? UiState.Success)?.data.orEmpty()
    val ownedDungeons = (ownedDungeonsState as? UiState.Success)?.data.orEmpty()
    val missions = (missionsState as? UiState.Success)?.data.orEmpty()
    val friends = (friendsState as? UiState.Success)?.data.orEmpty()
    val onlineHunters = (onlineWorldState as? UiState.Success)?.data.orEmpty()
    val publicRooms = (publicRoomsState as? UiState.Success)?.data.orEmpty()
    val selectedRoom = (selectedRoomState as? UiState.Success)?.data
    val roomMessages = (roomMessagesState as? UiState.Success)?.data.orEmpty()
    val guilds = (guildsState as? UiState.Success)?.data.orEmpty()
    val guildMessages = (guildMessagesState as? UiState.Success)?.data.orEmpty()
    val listings = (marketplaceState as? UiState.Success)?.data.orEmpty()
    val leaderboard = (leaderboardState as? UiState.Success)?.data.orEmpty()
    val worldEvents = (worldEventsState as? UiState.Success)?.data.orEmpty()
    val worldChat = (worldChatState as? UiState.Success)?.data.orEmpty()

    when (val st = profileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize().background(VoidObsidian), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MonarchViolet)
                    Spacer(Modifier.height(12.dp))
                    Text("Synchronizing Hunter Cloud Data...", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                }
            }
            return
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().background(VoidObsidian).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Connection Interrupted", style = MaterialTheme.typography.headlineMedium, color = MythicCrimson)
                    Spacer(Modifier.height(8.dp))
                    Text(st.message, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { signOutSafely(credentialManager, scope) }) {
                        Text("Return to Sign-In")
                    }
                }
            }
            return
        }
        is UiState.Success -> {
            if (profile == null) {
                CharacterCreationScreen(
                    isBusy = isBusy,
                    errorMessage = bannerMessage,
                    onCreate = { name, hClass -> vm.createHunter(name, hClass) }
                )
                return
            }
        }
    }

    val activeProfile = profile ?: return

    // Active Real-Time 3D Arena / World / Raid / PvP View
    val battle = activeBattle
    if (battle != null) {
        GameArenaScreen(
            config = battle,
            profile = activeProfile,
            shadows = shadows,
            remoteHunters = onlineHunters,
            soundEngine = vm.soundEngine,
            onPresenceTick = { x, z -> vm.syncPresence(activeProfile, x, z) },
            onBossDamageSync = { dmg -> vm.handleBattleBossDamage(battle, dmg) },
            onVictory = { dmg -> vm.handleBattleVictory(activeProfile, battle, dmg) },
            onDefeat = { vm.handleBattleDefeat(activeProfile, battle) },
            onExit = { vm.exitBattle() }
        )
        return
    }

    // Back from secondary tabs returns to World Hub
    if (selectedTab != AppTab.WORLD_HUB) {
        BackHandler { vm.selectTab(AppTab.WORLD_HUB) }
    }

    val secondaryTabs = listOf(
        AppTab.WORLD_HUB to "World",
        AppTab.ROOMS to "Rooms",
        AppTab.DUNGEONS to "Market",
        AppTab.SHADOWS to "Shadows",
        AppTab.MISSIONS to "Missions",
        AppTab.GUILDS to "Guilds",
        AppTab.PVP to "PvP",
        AppTab.PROFILE to "Profile",
        AppTab.SETTINGS to "Settings"
    )

    Scaffold(
        containerColor = VoidObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AbyssSlate)
                    .padding(top = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SHADOW ASCENSION", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    Text(
                        "${activeProfile.gold}G  •  ${activeProfile.dungeonKeys} Keys",
                        style = MaterialTheme.typography.labelMedium,
                        color = SovereignGoldSoft
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(secondaryTabs) { (tab, label) ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { vm.selectTab(tab) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                        )
                    }
                }
                ActionFeedbackBanner(message = bannerMessage, onDismiss = { vm.clearBanner() })
            }
        },
        bottomBar = {
            NavigationBar(containerColor = AbyssSlate) {
                NavigationBarItem(
                    selected = selectedTab == AppTab.WORLD_HUB,
                    onClick = { vm.selectTab(AppTab.WORLD_HUB) },
                    icon = { Icon(Icons.Default.Public, contentDescription = "Online World") },
                    label = { Text("World") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.ROOMS,
                    onClick = { vm.selectTab(AppTab.ROOMS) },
                    icon = { Icon(Icons.Default.Groups, contentDescription = "Multiplayer Rooms") },
                    label = { Text("Rooms") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.SHADOWS,
                    onClick = { vm.selectTab(AppTab.SHADOWS) },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Shadow Army") },
                    label = { Text("Shadows") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.MISSIONS,
                    onClick = { vm.selectTab(AppTab.MISSIONS) },
                    icon = { Icon(Icons.Default.AllInclusive, contentDescription = "Unlimited Missions") },
                    label = { Text("Missions") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.PROFILE,
                    onClick = { vm.selectTab(AppTab.PROFILE) },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Hunter Profile") },
                    label = { Text("Hunter") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                AppTab.WORLD_HUB -> WorldHubScreen(
                    profile = activeProfile,
                    onlineHunters = onlineHunters,
                    worldEvents = worldEvents,
                    worldChat = worldChat,
                    chatChannel = worldChatChannel,
                    onSelectChannel = vm::setWorldChatChannel,
                    onSendChat = { text -> vm.sendWorldChat(activeProfile, text) },
                    onLaunchBattle = vm::launchBattle,
                    onNavigateTab = vm::selectTab
                )
                AppTab.ROOMS -> RoomsScreen(
                    profile = activeProfile,
                    publicRooms = publicRooms,
                    selectedRoom = selectedRoom,
                    roomMessages = roomMessages,
                    onCreateRoom = { name, vis, mode, tier, diff, maxP, bossHp ->
                        vm.createRoom(activeProfile, name, vis, mode, tier, diff, maxP, bossHp)
                    },
                    onJoinRoom = { vm.joinRoom(activeProfile, it) },
                    onJoinByCode = { vm.joinRoomByCode(activeProfile, it) },
                    onToggleReady = vm::toggleReady,
                    onKickMember = vm::kickMember,
                    onStartRaid = vm::startRoomRaid,
                    onSendRoomChat = { r, txt -> vm.sendRoomChat(activeProfile, r, txt) },
                    onCloseRoom = vm::clearSelectedRoom,
                    onReportPlayer = { name, uid -> vm.submitReport(name, uid, "Room misconduct", "Reported from room lobby") }
                )
                AppTab.DUNGEONS -> DungeonsMarketplaceScreen(
                    profile = activeProfile,
                    ownedDungeons = ownedDungeons,
                    listings = listings,
                    onPurchaseDungeon = vm::purchaseDungeon,
                    onLaunchOwnedDungeon = vm::launchBattle,
                    onBuyShopGear = vm::buyShopItem,
                    onBuyListing = vm::buyListing,
                    onCancelListing = vm::cancelListing
                )
                AppTab.SHADOWS -> ShadowArmyScreen(
                    profile = activeProfile,
                    shadows = shadows,
                    onExtract = vm::extractShadow,
                    onUpgrade = vm::upgradeShadow,
                    onToggleDeploy = vm::toggleShadowDeploy
                )
                AppTab.MISSIONS -> MissionsScreen(
                    profile = activeProfile,
                    missions = missions,
                    onClaimMission = vm::claimMission
                )
                AppTab.GUILDS -> SocialGuildsScreen(
                    profile = activeProfile,
                    guilds = guilds,
                    guildMessages = guildMessages,
                    friends = friends,
                    onlineHunters = onlineHunters,
                    onCreateGuild = { n, t, d -> vm.createGuild(activeProfile, n, t, d) },
                    onJoinGuild = vm::joinGuild,
                    onContributeGuild = vm::contributeGuild,
                    onSendGuildChat = { g, txt -> vm.sendGuildChat(activeProfile, g, txt) },
                    onSaveFriendRelation = vm::saveFriendRelation
                )
                AppTab.PVP -> PvpLeaderboardScreen(
                    profile = activeProfile,
                    matches = leaderboard,
                    onStartPvp = vm::launchBattle
                )
                AppTab.PROFILE -> ProfileInventoryScreen(
                    profile = activeProfile,
                    inventory = inventory,
                    onAllocateStat = { key -> vm.allocateStat(activeProfile, key) },
                    onAwaken = { vm.triggerAwakening(activeProfile) },
                    onEquipItem = vm::equipItem,
                    onSellItem = vm::sellItem,
                    onListOnMarket = { item, price -> vm.listOnMarketplace(activeProfile, item, price) }
                )
                AppTab.SETTINGS -> SettingsSafetyScreen(
                    profile = activeProfile,
                    onSaveSettings = vm::updateSettings,
                    onSubmitReport = vm::submitReport,
                    onSignOut = { signOutSafely(credentialManager, scope) }
                )
            }
        }
    }
}
