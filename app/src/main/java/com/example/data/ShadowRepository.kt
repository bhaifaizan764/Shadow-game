package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ShadowRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val lastChatMs = mutableMapOf<String, Long>()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

    private fun safeId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- Real-time Observers ---

    fun observeProfile(uid: String): Flow<HunterProfile?> = flow {
        val path = "hunters/$uid"
        emitAll(
            db.collection("hunters").document(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(HunterProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeInventory(uid: String): Flow<List<InventoryItem>> = flow {
        val path = "hunters/$uid/inventory"
        emitAll(
            db.collection("hunters").document(uid).collection("inventory").snapshots()
                .map { it.toObjects(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeShadows(uid: String): Flow<List<ShadowCompanion>> = flow {
        val path = "hunters/$uid/shadows"
        emitAll(
            db.collection("hunters").document(uid).collection("shadows").snapshots()
                .map { snap ->
                    snap.toObjects(ShadowCompanion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.power }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeOwnedDungeons(uid: String): Flow<List<OwnedDungeon>> = flow {
        val path = "hunters/$uid/ownedDungeons"
        emitAll(
            db.collection("hunters").document(uid).collection("ownedDungeons").snapshots()
                .map { it.toObjects(OwnedDungeon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMissions(uid: String): Flow<List<MissionRecord>> = flow {
        val path = "hunters/$uid/missions"
        emitAll(
            db.collection("hunters").document(uid).collection("missions").snapshots()
                .map { it.toObjects(MissionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeFriends(uid: String): Flow<List<FriendEntry>> = flow {
        val path = "hunters/$uid/friends"
        emitAll(
            db.collection("hunters").document(uid).collection("friends").snapshots()
                .map { it.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeOnlineWorld(uid: String): Flow<List<WorldPresence>> = flow {
        val path = "worldPresence"
        emitAll(
            db.collection(path).whereEqualTo("online", true).limit(40).snapshots()
                .map { it.toObjects(WorldPresence::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePublicRooms(uid: String): Flow<List<MultiplayerRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection(path).whereEqualTo("visibility", "PUBLIC").limit(30).snapshots()
                .map { snap ->
                    snap.toObjects(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.combatTick }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeRoom(uid: String, roomId: String): Flow<MultiplayerRoom?> = flow {
        val path = "rooms/$roomId"
        emitAll(
            db.collection("rooms").document(roomId).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeRoomMessages(uid: String, roomId: String): Flow<List<ChatMessage>> = flow {
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeGuilds(uid: String): Flow<List<Guild>> = flow {
        val path = "guilds"
        emitAll(
            db.collection(path).whereEqualTo("recruiting", true).limit(30).snapshots()
                .map { snap ->
                    snap.toObjects(Guild::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.level }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeGuildMessages(uid: String, guildId: String): Flow<List<ChatMessage>> = flow {
        val path = "guilds/$guildId/messages"
        emitAll(
            db.collection("guilds").document(guildId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMarketplace(uid: String): Flow<List<MarketplaceListing>> = flow {
        val path = "marketplace"
        emitAll(
            db.collection(path).whereEqualTo("status", "ACTIVE").limit(40).snapshots()
                .map { snap ->
                    snap.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.priceGold }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeLeaderboard(uid: String): Flow<List<PvpMatchRecord>> = flow {
        val path = "pvpMatches"
        emitAll(
            db.collection(path).whereEqualTo("season", "S1").limit(50).snapshots()
                .map { snap ->
                    snap.toObjects(PvpMatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.newRating }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeWorldEvents(uid: String): Flow<List<WorldEvent>> = flow {
        val path = "worldEvents"
        emitAll(
            db.collection(path).whereEqualTo("active", true).limit(10).snapshots()
                .map { it.toObjects(WorldEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeWorldChat(uid: String, channel: String): Flow<List<ChatMessage>> = flow {
        val safeChannel = channel.takeIf { it in listOf("GLOBAL", "LFG", "TRADE") } ?: "GLOBAL"
        val path = "worldChat"
        emitAll(
            db.collection(path).whereEqualTo("scopeId", safeChannel).limit(40).snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    // --- Account Provisioning ---

    suspend fun createHunterProfile(hunterName: String, hunterClass: HunterClass): Result<Unit> =
        runSafeMutation(OperationType.CREATE, "hunters") {
            val uid = requireUserId()
            val cleanName = hunterName.trim().take(24)
            require(cleanName.length >= 2) { "Hunter name must be at least 2 characters." }
            val weapon = GameCatalog.defaultWeaponForClass[hunterClass.name] ?: "Obsidian Fang"

            val (str, agi, intel, vit, def) = when (hunterClass) {
                HunterClass.SHADOW_BLADE -> listOf(12L, 18L, 10L, 11L, 9L)
                HunterClass.VANGUARD -> listOf(17L, 10L, 9L, 16L, 14L)
                HunterClass.ARCANE_MAGE -> listOf(8L, 12L, 20L, 11L, 9L)
                HunterClass.VOID_REAPER -> listOf(16L, 14L, 12L, 12L, 10L)
            }

            val profileMap = mapOf(
                "userId" to uid,
                "hunterName" to cleanName,
                "hunterClass" to hunterClass.name,
                "level" to 1L,
                "xp" to 0L,
                "hunterRank" to HunterRank.E.name,
                "str" to str,
                "agi" to agi,
                "intel" to intel,
                "vit" to vit,
                "def" to def,
                "skillPoints" to 5L,
                "gold" to 1800L,
                "dungeonKeys" to 4L,
                "awakened" to false,
                "transformationForm" to "INITIATE",
                "guildId" to "",
                "guildName" to "",
                "pvpRating" to 1000L,
                "pvpWins" to 0L,
                "pvpLosses" to 0L,
                "completedMissions" to 0L,
                "equippedWeapon" to weapon,
                "equippedArmor" to "Nightweave Coat",
                "equippedAccessory" to "Rift Band",
                "graphicsQuality" to GraphicsQuality.HIGH.name,
                "soundEnabled" to true,
                "musicEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            val hunterRef = db.collection("hunters").document(uid)
            batch.set(hunterRef, profileMap)

            // Seed starter gear & essence
            val starterItems = listOf(
                mapOf(
                    "name" to weapon, "category" to "WEAPON", "rarity" to "RARE",
                    "powerBonus" to 42L, "quantity" to 1L, "equipped" to true, "sellValue" to 150L,
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "name" to "Nightweave Coat", "category" to "ARMOR", "rarity" to "COMMON",
                    "powerBonus" to 24L, "quantity" to 1L, "equipped" to true, "sellValue" to 80L,
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "name" to "Shadow Essence Core", "category" to "MATERIAL", "rarity" to "RARE",
                    "powerBonus" to 0L, "quantity" to 3L, "equipped" to false, "sellValue" to 120L,
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            starterItems.forEachIndexed { idx, item ->
                batch.set(hunterRef.collection("inventory").document("starter_$idx"), item)
            }

            // Seed starter shadow companion
            batch.set(
                hunterRef.collection("shadows").document("shadow_starter_0"),
                mapOf(
                    "name" to "Nocturnis", "archetype" to "KNIGHT", "role" to "TANK",
                    "grade" to "SOLDIER", "level" to 1L, "power" to 140L, "evolutionStage" to 1L,
                    "skillName" to "Aegis of Dusk", "deployed" to true, "formationSlot" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Seed starter normal dungeon certificate
            batch.set(
                hunterRef.collection("ownedDungeons").document("dng_starter_ash"),
                mapOf(
                    "dungeonCode" to "ASH_CATACOMB", "title" to "Ashen Catacombs", "tier" to "NORMAL",
                    "difficulty" to "NORMAL", "recommendedLevel" to 1L, "minRank" to "E",
                    "entryFee" to 0L, "usesRemaining" to 3L,
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Seed unlimited mission board
            GameCatalog.unlimitedMissions.forEach { m ->
                batch.set(
                    hunterRef.collection("missions").document("msn_${m.code.lowercase()}"),
                    mapOf(
                        "missionCode" to m.code, "title" to m.title, "category" to m.category,
                        "objective" to m.objective, "progress" to 0L, "target" to m.target,
                        "rewardGold" to m.rewardGold, "rewardXp" to m.rewardXp, "rewardKeys" to m.rewardKeys,
                        "status" to "ACTIVE", "repeatCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            // Publish online world presence & ensure global event exists
            updateWorldPresence(
                hunterName = cleanName,
                hunterRank = HunterRank.E.name,
                hunterClass = hunterClass.name,
                level = 1L,
                equippedWeapon = weapon,
                posX = 0.0,
                posZ = 0.0,
                yaw = 0.0,
                zone = "CITADEL_PLAZA",
                statusNote = "Entered Citadel"
            )
            ensureGlobalEventExists()
        }

    private suspend fun ensureGlobalEventExists() {
        try {
            val eventRef = db.collection("worldEvents").document("s1_eclipse_archon")
            val snap = eventRef.get().await()
            if (!snap.exists()) {
                eventRef.set(
                    mapOf(
                        "title" to "Eclipse Archon Awakening",
                        "eventType" to "WORLD_BOSS",
                        "description" to "All online hunters unite to shatter Archon Malakor inside the Obsidian Cathedral!",
                        "bossName" to "Archon Malakor",
                        "bossHp" to 250000L,
                        "bossMaxHp" to 250000L,
                        "rewardPool" to 50000L,
                        "active" to true,
                        "participantsCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "worldEvents/s1_eclipse_archon")
        }
    }

    // --- Online Presence ---

    suspend fun updateWorldPresence(
        hunterName: String,
        hunterRank: String,
        hunterClass: String,
        level: Long,
        equippedWeapon: String,
        posX: Double,
        posZ: Double,
        yaw: Double,
        zone: String,
        statusNote: String
    ): Result<Unit> = runSafeMutation(OperationType.WRITE, "worldPresence") {
        val uid = requireUserId()
        val payload = mapOf(
            "userId" to uid,
            "hunterName" to hunterName.take(24).ifBlank { "Hunter" },
            "hunterRank" to hunterRank,
            "hunterClass" to hunterClass,
            "level" to level.coerceIn(1L, 999L),
            "worldZone" to zone.take(40),
            "posX" to posX.coerceIn(-180.0, 180.0),
            "posZ" to posZ.coerceIn(-180.0, 180.0),
            "facingYaw" to yaw,
            "online" to true,
            "equippedWeapon" to equippedWeapon.take(60),
            "statusNote" to statusNote.take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("worldPresence").document(uid).set(payload).await()
    }

    // --- Progression & Stats ---

    suspend fun allocateStat(profile: HunterProfile, statKey: String): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "hunters/${profile.userId}") {
            val uid = requireUserId()
            require(profile.skillPoints >= 1L) { "No skill points available." }
            require(statKey in listOf("str", "agi", "intel", "vit", "def"))
            db.collection("hunters").document(uid).update(
                mapOf(
                    statKey to FieldValue.increment(1L),
                    "skillPoints" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun triggerAwakening(profile: HunterProfile): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "hunters/${profile.userId}") {
            val uid = requireUserId()
            val form = if (!profile.awakened) "SHADOW_SOVEREIGN" else "MONARCH_ASCENDANT"
            db.collection("hunters").document(uid).update(
                mapOf(
                    "awakened" to true,
                    "transformationForm" to form,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun grantCombatRewards(
        profile: HunterProfile,
        xpGain: Long,
        goldGain: Long,
        keysGain: Long,
        essenceGain: Long,
        missionCategory: String? = null
    ): Result<Boolean> = try {
        val uid = requireUserId()
        val ref = db.collection("hunters").document(uid)
        var leveledUp = false
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val currentLevel = snap.getLong("level") ?: profile.level
            val currentXp = (snap.getLong("xp") ?: profile.xp) + xpGain
            val needed = 180L + currentLevel * 95L
            val newLevel = if (currentXp >= needed) {
                leveledUp = true
                (currentLevel + 1L).coerceAtMost(999L)
            } else currentLevel
            val finalXp = if (leveledUp) (currentXp - needed).coerceAtLeast(0L) else currentXp
            val newRank = HunterRank.rankForLevel(newLevel.toInt()).name
            val spDelta = if (leveledUp) 5L else 0L
            tx.update(
                ref,
                mapOf(
                    "level" to newLevel,
                    "xp" to finalXp,
                    "hunterRank" to newRank,
                    "skillPoints" to FieldValue.increment(spDelta),
                    "gold" to FieldValue.increment(goldGain.coerceAtLeast(0L)),
                    "dungeonKeys" to FieldValue.increment(keysGain.coerceAtLeast(0L)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        if (essenceGain > 0L) {
            addOrIncrementItem(
                uid = uid,
                docId = "mat_shadow_essence",
                name = "Shadow Essence Core",
                category = "MATERIAL",
                rarity = "RARE",
                powerBonus = 0L,
                qty = essenceGain,
                sellValue = 120L
            )
        }
        if (missionCategory != null) {
            advanceMissions(uid, missionCategory)
        }
        Result.success(leveledUp)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "hunters/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    private suspend fun addOrIncrementItem(
        uid: String,
        docId: String,
        name: String,
        category: String,
        rarity: String,
        powerBonus: Long,
        qty: Long,
        sellValue: Long
    ) {
        val ref = db.collection("hunters").document(uid).collection("inventory").document(docId)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "quantity" to FieldValue.increment(qty),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "name" to name.take(60),
                    "category" to category,
                    "rarity" to rarity,
                    "powerBonus" to powerBonus,
                    "quantity" to qty.coerceAtLeast(1L),
                    "equipped" to false,
                    "sellValue" to sellValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun advanceMissions(uid: String, category: String) {
        try {
            val snap = db.collection("hunters").document(uid).collection("missions")
                .whereEqualTo("category", category)
                .get().await()
            val batch = db.batch()
            snap.documents.forEach { doc ->
                val status = doc.getString("status") ?: "ACTIVE"
                val progress = doc.getLong("progress") ?: 0L
                val target = doc.getLong("target") ?: 1L
                if (status == "ACTIVE") {
                    val next = (progress + 1L).coerceAtMost(target)
                    val nextStatus = if (next >= target) "COMPLETED" else "ACTIVE"
                    batch.update(
                        doc.reference,
                        mapOf(
                            "progress" to next,
                            "status" to nextStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "hunters/$uid/missions")
        }
    }

    suspend fun claimMission(mission: MissionRecord): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "hunters/missions/${mission.id}") {
            val uid = requireUserId()
            require(mission.status == "COMPLETED") { "Mission is not completed yet." }
            val hunterRef = db.collection("hunters").document(uid)
            val mRef = hunterRef.collection("missions").document(mission.id)
            val batch = db.batch()
            // Unlimited missions: repeatable missions reset immediately to ACTIVE with incremented repeatCount!
            val nextStatus = if (mission.category == "REPEATABLE" || mission.category == "SIDE" || mission.category == "DUNGEON" || mission.category == "BOSS") "ACTIVE" else "CLAIMED"
            val nextProgress = if (nextStatus == "ACTIVE") 0L else mission.target
            batch.update(
                mRef,
                mapOf(
                    "progress" to nextProgress,
                    "status" to nextStatus,
                    "repeatCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                hunterRef,
                mapOf(
                    "gold" to FieldValue.increment(mission.rewardGold),
                    "xp" to FieldValue.increment(mission.rewardXp),
                    "dungeonKeys" to FieldValue.increment(mission.rewardKeys),
                    "completedMissions" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }

    // --- Inventory & Equipment ---

    suspend fun equipItem(item: InventoryItem): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "hunters/inventory/${item.id}") {
            val uid = requireUserId()
            val field = when (item.category) {
                "WEAPON" -> "equippedWeapon"
                "ARMOR" -> "equippedArmor"
                "ACCESSORY" -> "equippedAccessory"
                else -> throw IllegalArgumentException("Only gear can be equipped.")
            }
            val hunterRef = db.collection("hunters").document(uid)
            val batch = db.batch()
            batch.update(
                hunterRef,
                mapOf(
                    field to item.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                hunterRef.collection("inventory").document(item.id),
                mapOf("equipped" to true, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
        }

    suspend fun sellItem(item: InventoryItem): Result<Unit> =
        runSafeMutation(OperationType.DELETE, "hunters/inventory/${item.id}") {
            val uid = requireUserId()
            val hunterRef = db.collection("hunters").document(uid)
            val itemRef = hunterRef.collection("inventory").document(item.id)
            val batch = db.batch()
            batch.delete(itemRef)
            batch.update(
                hunterRef,
                mapOf(
                    "gold" to FieldValue.increment(item.sellValue * item.quantity),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }

    suspend fun buyShopItem(template: ShopGearTemplate): Result<Unit> =
        runSafeMutation(OperationType.CREATE, "hunters/inventory") {
            val uid = requireUserId()
            val hunterRef = db.collection("hunters").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(hunterRef)
                val gold = snap.getLong("gold") ?: 0L
                require(gold >= template.priceGold) { "Not enough gold (${template.priceGold} required)." }
                val updates = mutableMapOf<String, Any>(
                    "gold" to (gold - template.priceGold),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (template.category == "KEY") {
                    val keys = snap.getLong("dungeonKeys") ?: 0L
                    updates["dungeonKeys"] = keys + 1L
                }
                tx.update(hunterRef, updates)
                if (template.category != "KEY") {
                    val docId = if (template.category == "MATERIAL") "mat_shadow_essence" else safeId("item")
                    val itemRef = hunterRef.collection("inventory").document(docId)
                    tx.set(
                        itemRef,
                        mapOf(
                            "name" to template.name,
                            "category" to template.category,
                            "rarity" to template.rarity,
                            "powerBonus" to template.powerBonus,
                            "quantity" to 1L,
                            "equipped" to false,
                            "sellValue" to (template.priceGold / 2L).coerceAtLeast(10L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
        }

    // --- Shadow Army ---

    suspend fun extractShadow(template: ShadowTemplate): Result<Unit> =
        runSafeMutation(OperationType.CREATE, "hunters/shadows") {
            val uid = requireUserId()
            val hunterRef = db.collection("hunters").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(hunterRef)
                val gold = snap.getLong("gold") ?: 0L
                require(gold >= template.extractGoldCost) { "Need ${template.extractGoldCost} Gold to extract ${template.name}." }
                tx.update(
                    hunterRef,
                    mapOf(
                        "gold" to (gold - template.extractGoldCost),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val sRef = hunterRef.collection("shadows").document(safeId("shd"))
                tx.set(
                    sRef,
                    mapOf(
                        "name" to template.name,
                        "archetype" to template.archetype,
                        "role" to template.role,
                        "grade" to template.baseGrade,
                        "level" to 1L,
                        "power" to template.basePower,
                        "evolutionStage" to 1L,
                        "skillName" to template.skillName,
                        "deployed" to false,
                        "formationSlot" to -1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            advanceMissions(uid, "HIDDEN")
        }

    suspend fun upgradeShadow(shadow: ShadowCompanion): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "hunters/shadows/${shadow.id}") {
            val uid = requireUserId()
            val cost = 200L + shadow.level * 120L
            val hunterRef = db.collection("hunters").document(uid)
            val sRef = hunterRef.collection("shadows").document(shadow.id)
            db.runTransaction { tx ->
                val snap = tx.get(hunterRef)
                val gold = snap.getLong("gold") ?: 0L
                require(gold >= cost) { "Need $cost Gold to evolve ${shadow.name}." }
                tx.update(
                    hunterRef,
                    mapOf("gold" to (gold - cost), "updatedAt" to FieldValue.serverTimestamp())
                )
                val nextStage = if ((shadow.level + 1L) % 5L == 0L) (shadow.evolutionStage + 1L).coerceAtMost(5L) else shadow.evolutionStage
                val nextGrade = when {
                    nextStage >= 5L -> "MONARCH"
                    nextStage == 4L -> "MARSHAL"
                    nextStage == 3L -> "GENERAL"
                    nextStage == 2L -> "KNIGHT"
                    else -> shadow.grade
                }
                tx.update(
                    sRef,
                    mapOf(
                        "level" to (shadow.level + 1L).coerceAtMost(200L),
                        "power" to (shadow.power + 65L).coerceAtMost(50000L),
                        "evolutionStage" to nextStage,
                        "grade" to nextGrade,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        }

    suspend fun toggleShadowDeploy(shadow: ShadowCompanion, slot: Long): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "hunters/shadows/${shadow.id}") {
            val uid = requireUserId()
            val deploy = !shadow.deployed
            db.collection("hunters").document(uid).collection("shadows").document(shadow.id).update(
                mapOf(
                    "deployed" to deploy,
                    "formationSlot" to if (deploy) slot.coerceIn(0L, 4L) else -1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Dungeon Ownership & Marketplace ---

    suspend fun purchaseDungeon(template: DungeonTemplate, useKey: Boolean): Result<Unit> =
        runSafeMutation(OperationType.CREATE, "hunters/ownedDungeons") {
            val uid = requireUserId()
            val hunterRef = db.collection("hunters").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(hunterRef)
                val gold = snap.getLong("gold") ?: 0L
                val keys = snap.getLong("dungeonKeys") ?: 0L
                if (useKey) {
                    require(keys >= template.priceKeys) { "Need ${template.priceKeys} Dungeon Key(s)." }
                    tx.update(hunterRef, mapOf("dungeonKeys" to (keys - template.priceKeys), "updatedAt" to FieldValue.serverTimestamp()))
                } else {
                    require(gold >= template.priceGold) { "Need ${template.priceGold} Gold." }
                    tx.update(hunterRef, mapOf("gold" to (gold - template.priceGold), "updatedAt" to FieldValue.serverTimestamp()))
                }
                val dRef = hunterRef.collection("ownedDungeons").document(safeId("dng"))
                tx.set(
                    dRef,
                    mapOf(
                        "dungeonCode" to template.code,
                        "title" to template.title,
                        "tier" to template.tier,
                        "difficulty" to "NORMAL",
                        "recommendedLevel" to template.recommendedLevel.toLong(),
                        "minRank" to template.minRank,
                        "entryFee" to template.priceGold,
                        "usesRemaining" to template.usesGranted,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        }

    suspend fun listOnMarketplace(profile: HunterProfile, item: InventoryItem, priceGold: Long): Result<Unit> =
        runSafeMutation(OperationType.CREATE, "marketplace") {
            val uid = requireUserId()
            require(priceGold in 1L..99999999L) { "Price must be between 1 and 99,999,999 gold." }
            val listingId = safeId("mkt")
            val batch = db.batch()
            batch.set(
                db.collection("marketplace").document(listingId),
                mapOf(
                    "sellerId" to uid,
                    "sellerName" to profile.hunterName.take(30),
                    "itemName" to item.name.take(60),
                    "category" to item.category,
                    "rarity" to item.rarity,
                    "powerBonus" to item.powerBonus,
                    "priceGold" to priceGold,
                    "quantity" to item.quantity.coerceIn(1L, 999L),
                    "status" to "ACTIVE",
                    "buyerId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(db.collection("hunters").document(uid).collection("inventory").document(item.id))
            batch.commit().await()
        }

    suspend fun buyListing(listing: MarketplaceListing): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "marketplace/${listing.id}") {
            val uid = requireUserId()
            require(listing.sellerId != uid) { "You cannot purchase your own listing." }
            val hunterRef = db.collection("hunters").document(uid)
            val listRef = db.collection("marketplace").document(listing.id)
            db.runTransaction { tx ->
                val hSnap = tx.get(hunterRef)
                val lSnap = tx.get(listRef)
                require(lSnap.getString("status") == "ACTIVE") { "Listing is no longer available." }
                val gold = hSnap.getLong("gold") ?: 0L
                val price = lSnap.getLong("priceGold") ?: listing.priceGold
                require(gold >= price) { "Not enough Gold ($price required)." }
                tx.update(hunterRef, mapOf("gold" to (gold - price), "updatedAt" to FieldValue.serverTimestamp()))
                tx.update(listRef, mapOf("status" to "SOLD", "buyerId" to uid, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(
                    hunterRef.collection("inventory").document(safeId("buy")),
                    mapOf(
                        "name" to listing.itemName,
                        "category" to listing.category,
                        "rarity" to listing.rarity,
                        "powerBonus" to listing.powerBonus,
                        "quantity" to listing.quantity,
                        "equipped" to false,
                        "sellValue" to (price / 2L).coerceAtLeast(10L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        }

    suspend fun cancelListing(listing: MarketplaceListing): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "marketplace/${listing.id}") {
            requireUserId()
            db.collection("marketplace").document(listing.id).update(
                mapOf("status" to "CANCELLED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // --- Multiplayer Rooms ---

    suspend fun createRoom(
        profile: HunterProfile,
        roomName: String,
        visibility: String,
        mode: String,
        dungeonTier: String,
        difficulty: String,
        maxPlayers: Int,
        bossMaxHp: Long
    ): Result<String> = try {
        val uid = requireUserId()
        val roomId = safeId("room")
        val code = GameCatalog.generateInviteCode()
        val summary = "${profile.hunterName}|${profile.hunterRank}|${profile.level}|${profile.hunterClass}|READY"
        val batch = db.batch()
        batch.set(
            db.collection("rooms").document(roomId),
            mapOf(
                "ownerId" to uid,
                "ownerName" to profile.hunterName.take(30),
                "roomName" to roomName.trim().take(48).ifBlank { "${profile.hunterName}'s Raid" },
                "inviteCode" to code,
                "visibility" to if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC",
                "mode" to mode,
                "dungeonTier" to dungeonTier,
                "difficulty" to difficulty,
                "maxPlayers" to maxPlayers.coerceIn(1, 5).toLong(),
                "status" to "LOBBY",
                "memberUids" to listOf(uid),
                "readyUids" to listOf(uid),
                "membersSummary" to listOf(summary),
                "bossHp" to bossMaxHp.coerceAtLeast(1000L),
                "bossMaxHp" to bossMaxHp.coerceAtLeast(1000L),
                "combatTick" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("roomCodes").document(code),
            mapOf(
                "ownerId" to uid,
                "roomId" to roomId,
                "visibility" to if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        advanceMissions(uid, "MULTIPLAYER")
        Result.success(roomId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "rooms")
        Result.failure(e)
    }

    suspend fun joinRoomById(profile: HunterProfile, room: MultiplayerRoom): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "rooms/${room.id}") {
            val uid = requireUserId()
            if (uid in room.memberUids) return@runSafeMutation
            require(room.memberUids.size < room.maxPlayers) { "Room is full." }
            val summary = "${profile.hunterName}|${profile.hunterRank}|${profile.level}|${profile.hunterClass}|WAIT"
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "membersSummary" to (room.membersSummary + summary).take(5),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            advanceMissions(uid, "MULTIPLAYER")
        }

    suspend fun joinRoomByInviteCode(profile: HunterProfile, code: String): Result<String> = try {
        val uid = requireUserId()
        val clean = code.trim().uppercase()
        require(clean.length in 4..12) { "Enter a valid invite code." }
        val ptr = db.collection("roomCodes").document(clean).get().await()
        require(ptr.exists()) { "Invite code not found." }
        val roomId = ptr.getString("roomId") ?: error("Invalid room pointer.")
        val roomSnap = db.collection("rooms").document(roomId).get().await()
        val room = roomSnap.toObject(MultiplayerRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: error("Room no longer exists.")
        joinRoomById(profile, room).getOrThrow()
        Result.success(roomId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "roomCodes/$code")
        Result.failure(e)
    }

    suspend fun toggleReady(room: MultiplayerRoom): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "rooms/${room.id}") {
            val uid = requireUserId()
            val nextReady = if (uid in room.readyUids) room.readyUids - uid else (room.readyUids + uid).distinct()
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "readyUids" to nextReady,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun kickMember(room: MultiplayerRoom, targetUid: String): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "rooms/${room.id}") {
            val uid = requireUserId()
            require(room.ownerId == uid) { "Only room leader can kick members." }
            require(targetUid != uid) { "Cannot kick yourself." }
            val idx = room.memberUids.indexOf(targetUid)
            val newMembers = room.memberUids - targetUid
            val newReady = room.readyUids - targetUid
            val newSummary = room.membersSummary.toMutableList().apply {
                if (idx in indices) removeAt(idx)
            }
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "memberUids" to newMembers,
                    "readyUids" to newReady,
                    "membersSummary" to newSummary,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun startRoomCombat(room: MultiplayerRoom): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "rooms/${room.id}") {
            val uid = requireUserId()
            require(room.ownerId == uid) { "Only room leader can start the raid." }
            db.collection("rooms").document(room.id).update(
                mapOf("status" to "IN_COMBAT", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            advanceMissions(uid, "DUNGEON")
        }

    suspend fun applyRoomBossDamage(roomId: String, currentHp: Long, damage: Long, currentTick: Long): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "rooms/$roomId") {
            requireUserId()
            val nextHp = (currentHp - damage).coerceAtLeast(0L)
            val nextStatus = if (nextHp <= 0L) "COMPLETED" else "IN_COMBAT"
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "bossHp" to nextHp,
                    "combatTick" to (currentTick + 1L),
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun sendRoomChat(profile: HunterProfile, room: MultiplayerRoom, text: String): Result<Unit> =
        runSafeMutation(OperationType.CREATE, "rooms/${room.id}/messages") {
            val uid = requireUserId()
            checkChatCooldown("room_${room.id}")
            val moderated = GameCatalog.moderateMessage(text)
            require(moderated.isNotBlank()) { "Message cannot be empty." }
            db.collection("rooms").document(room.id).collection("messages").document(safeId("msg")).set(
                mapOf(
                    "scopeId" to room.id,
                    "senderId" to uid,
                    "senderName" to profile.hunterName.take(30),
                    "senderRank" to profile.hunterRank,
                    "text" to moderated,
                    "memberUids" to room.memberUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Guilds & Social ---

    suspend fun createGuild(profile: HunterProfile, name: String, tag: String, description: String): Result<String> = try {
        val uid = requireUserId()
        val guildId = safeId("gld")
        val cleanName = name.trim().take(36)
        val cleanTag = tag.trim().uppercase().take(6)
        require(cleanName.length >= 2) { "Guild name too short." }
        require(cleanTag.length in 2..6) { "Tag must be 2-6 chars." }
        val batch = db.batch()
        batch.set(
            db.collection("guilds").document(guildId),
            mapOf(
                "name" to cleanName,
                "tag" to cleanTag,
                "leaderId" to uid,
                "leaderName" to profile.hunterName.take(30),
                "description" to description.trim().take(200),
                "level" to 1L,
                "xp" to 0L,
                "memberCount" to 1L,
                "maxMembers" to 30L,
                "recruiting" to true,
                "memberUids" to listOf(uid),
                "officerUids" to listOf(uid),
                "guildMissionProgress" to 0L,
                "guildWarsWon" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("hunters").document(uid),
            mapOf("guildId" to guildId, "guildName" to cleanName, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.commit().await()
        Result.success(guildId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "guilds")
        Result.failure(e)
    }

    suspend fun joinGuild(guild: Guild): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "guilds/${guild.id}") {
            val uid = requireUserId()
            val batch = db.batch()
            if (uid !in guild.memberUids) {
                require(guild.memberUids.size < guild.maxMembers) { "Guild is full." }
                batch.update(
                    db.collection("guilds").document(guild.id),
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "memberCount" to (guild.memberUids.size + 1).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                db.collection("hunters").document(uid),
                mapOf("guildId" to guild.id, "guildName" to guild.name, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
        }

    suspend fun contributeGuildMission(guild: Guild): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "guilds/${guild.id}") {
            val uid = requireUserId()
            val nextXp = guild.xp + 250L
            val levelUp = nextXp >= guild.level * 1000L
            db.collection("guilds").document(guild.id).update(
                mapOf(
                    "guildMissionProgress" to (guild.guildMissionProgress + 1L),
                    "xp" to if (levelUp) 0L else nextXp,
                    "level" to if (levelUp) guild.level + 1L else guild.level,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            advanceMissions(uid, "GUILD")
        }

    suspend fun sendGuildChat(profile: HunterProfile, guild: Guild, text: String): Result<Unit> =
        runSafeMutation(OperationType.CREATE, "guilds/${guild.id}/messages") {
            val uid = requireUserId()
            checkChatCooldown("guild_${guild.id}")
            val moderated = GameCatalog.moderateMessage(text)
            require(moderated.isNotBlank()) { "Message cannot be empty." }
            db.collection("guilds").document(guild.id).collection("messages").document(safeId("gmsg")).set(
                mapOf(
                    "scopeId" to guild.id,
                    "senderId" to uid,
                    "senderName" to profile.hunterName.take(30),
                    "senderRank" to profile.hunterRank,
                    "text" to moderated,
                    "memberUids" to guild.memberUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun sendWorldChat(profile: HunterProfile, channel: String, text: String): Result<Unit> =
        runSafeMutation(OperationType.CREATE, "worldChat") {
            val uid = requireUserId()
            checkChatCooldown("world_$channel")
            val moderated = GameCatalog.moderateMessage(text)
            require(moderated.isNotBlank()) { "Message cannot be empty." }
            val safeChannel = channel.takeIf { it in listOf("GLOBAL", "LFG", "TRADE") } ?: "GLOBAL"
            db.collection("worldChat").document(safeId("wmsg")).set(
                mapOf(
                    "scopeId" to safeChannel,
                    "senderId" to uid,
                    "senderName" to profile.hunterName.take(30),
                    "senderRank" to profile.hunterRank,
                    "text" to moderated,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun saveFriendRelation(targetUid: String, targetName: String, targetRank: String, relation: String): Result<Unit> =
        runSafeMutation(OperationType.WRITE, "hunters/friends/$targetUid") {
            val uid = requireUserId()
            db.collection("hunters").document(uid).collection("friends").document(targetUid).set(
                mapOf(
                    "friendUid" to targetUid,
                    "friendName" to targetName.take(30),
                    "friendRank" to targetRank.take(10),
                    "relation" to relation,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- PvP & Global World Events ---

    suspend fun recordPvpResult(
        profile: HunterProfile,
        mode: String,
        opponentName: String,
        won: Boolean,
        damageDealt: Long
    ): Result<Unit> = runSafeMutation(OperationType.CREATE, "pvpMatches") {
        val uid = requireUserId()
        val delta = if (won) 28L else -16L
        val newRating = (profile.pvpRating + delta).coerceIn(0L, 10000L)
        val batch = db.batch()
        batch.set(
            db.collection("pvpMatches").document(safeId("pvp")),
            mapOf(
                "playerUid" to uid,
                "playerName" to profile.hunterName.take(30),
                "hunterRank" to profile.hunterRank,
                "mode" to mode,
                "opponentName" to opponentName.take(30),
                "result" to if (won) "WIN" else "LOSS",
                "ratingDelta" to delta,
                "newRating" to newRating,
                "damageDealt" to damageDealt.coerceAtLeast(0L),
                "season" to "S1",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("hunters").document(uid),
            mapOf(
                "pvpRating" to newRating,
                "pvpWins" to FieldValue.increment(if (won) 1L else 0L),
                "pvpLosses" to FieldValue.increment(if (won) 0L else 1L),
                "gold" to FieldValue.increment(if (won) 450L else 120L),
                "xp" to FieldValue.increment(if (won) 260L else 80L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun damageWorldEventBoss(event: WorldEvent, damage: Long): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "worldEvents/${event.id}") {
            requireUserId()
            val nextHp = (event.bossHp - damage).coerceAtLeast(0L)
            db.collection("worldEvents").document(event.id).update(
                mapOf(
                    "bossHp" to nextHp,
                    "participantsCount" to (event.participantsCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Settings & Safety ---

    suspend fun updateSettings(graphics: String, sound: Boolean, music: Boolean): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "hunters/settings") {
            val uid = requireUserId()
            db.collection("hunters").document(uid).update(
                mapOf(
                    "graphicsQuality" to graphics,
                    "soundEnabled" to sound,
                    "musicEnabled" to music,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun submitSafetyReport(targetName: String, targetUid: String, reason: String, details: String): Result<Unit> =
        runSafeMutation(OperationType.CREATE, "safetyReports") {
            val uid = requireUserId()
            db.collection("safetyReports").document(safeId("rep")).set(
                mapOf(
                    "reporterId" to uid,
                    "targetName" to targetName.trim().take(40),
                    "targetUid" to targetUid.trim().take(128),
                    "reason" to reason.trim().take(60),
                    "details" to details.trim().take(300),
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    private fun checkChatCooldown(scope: String) {
        val now = System.currentTimeMillis()
        val prev = lastChatMs[scope] ?: 0L
        require(now - prev >= 1200L) { "Please wait a moment before sending another message." }
        lastChatMs[scope] = now
    }

    private suspend fun runSafeMutation(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
