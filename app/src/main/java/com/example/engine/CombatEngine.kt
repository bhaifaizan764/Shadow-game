package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.data.GameMode
import com.example.data.HunterClass
import com.example.data.HunterProfile
import com.example.data.ShadowCompanion
import com.example.data.WorldPresence
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class EnemyEntity(
    val id: String,
    val name: String,
    var x: Float,
    var z: Float,
    var hp: Float,
    val maxHp: Float,
    val isBoss: Boolean,
    val isPvpRival: Boolean = false,
    val radius: Float = if (isBoss) 2.1f else 0.95f,
    val attackPower: Float = if (isBoss) 42f else 18f,
    var attackTimer: Float = 2.0f,
    var telegraphTimer: Float = 0f,
    var telegraphRadius: Float = 3.2f,
    var hitFlash: Float = 0f,
    var facingYaw: Float = 0f
)

data class ShadowUnit(
    val name: String,
    val role: String,
    val power: Float,
    var x: Float,
    var z: Float,
    var angleOffset: Float,
    var attackCooldown: Float = 1.0f
)

data class SlashArcVfx(
    val x: Float,
    val z: Float,
    val yaw: Float,
    val radius: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class Particle3D(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    val color: Color,
    val size: Float,
    var life: Float,
    val maxLife: Float
)

data class FloatingNumber(
    var x: Float,
    var y: Float,
    var z: Float,
    val text: String,
    val color: Color,
    val isCrit: Boolean,
    var life: Float
)

class CombatWorldState(
    val mode: GameMode,
    val dungeonTitle: String,
    val bossName: String,
    val bossMaxHp: Long,
    val pvpModeLabel: String,
    val hunterProfile: HunterProfile,
    val deployedShadows: List<ShadowCompanion>,
    val remoteHunters: List<WorldPresence>
) {
    // Player 3D state
    var playerX = 0f
    var playerZ = 7.5f
    var playerYaw = 0f
    var playerHp = hunterProfile.maxHp.toFloat()
    var playerMaxHp = hunterProfile.maxHp.toFloat()
    var playerMp = hunterProfile.maxMp.toFloat()
    var playerMaxMp = hunterProfile.maxMp.toFloat()
    var playerAttackAnim = 0f
    var playerDodgeTimer = 0f
    var awakenedActive = hunterProfile.awakened
    var comboCount = 0
    var comboTimer = 0f
    var totalDamageDealt = 0L

    // Camera
    var cameraYaw = 0f
    var cameraPitch = 0.44f
    var cameraDistance = 12.5f
    var targetLockedId: String? = null

    // Cooldowns (seconds)
    var heavyCd = 0f
    var dodgeCd = 0f
    var skill1Cd = 0f
    var skill2Cd = 0f
    var ultCd = 0f
    var mpRegenAccum = 0f

    // Boss Intro / Match State
    var elapsed = 0f
    var bossIntroTimer = if (mode == GameMode.BOSS_RAID || mode == GameMode.SPECIAL_EVENT || mode == GameMode.MULTIPLAYER_DUNGEON) 2.2f else 0f
    var pvpCountdown = if (mode == GameMode.PVP) 2.6f else 0f
    var victory = false
    var defeat = false
    var rewardClaimed = false
    var pendingBossDamageSync = 0L

    val enemies = mutableListOf<EnemyEntity>()
    val shadows = mutableListOf<ShadowUnit>()
    val slashes = mutableListOf<SlashArcVfx>()
    val particles = mutableListOf<Particle3D>()
    val floatingNumbers = mutableListOf<FloatingNumber>()

    var joystickX = 0f
    var joystickY = 0f
    var screenShake = 0f

    var onBossSync: ((Long) -> Unit)? = null
    var onVictory: ((Long) -> Unit)? = null
    var onDefeat: (() -> Unit)? = null
    var onSfx: ((String) -> Unit)? = null

    init {
        spawnInitialEntities()
        spawnShadows()
    }

    private fun spawnShadows() {
        val active = deployedShadows.take(4)
        active.forEachIndexed { idx, s ->
            val ang = (idx.toFloat() / active.size.coerceAtLeast(1)) * (2f * PI.toFloat())
            shadows += ShadowUnit(
                name = s.name,
                role = s.role,
                power = s.power.toFloat(),
                x = playerX + cos(ang) * 2.4f,
                z = playerZ + sin(ang) * 2.4f,
                angleOffset = ang
            )
        }
    }

    private fun spawnInitialEntities() {
        enemies.clear()
        val powerScale = (hunterProfile.level * 120f + 1600f).coerceAtLeast(1400f)
        when (mode) {
            GameMode.ONLINE_WORLD -> {
                // Training sentinel constructs in the Citadel Plaza so Online World stays lively & testable
                enemies += EnemyEntity("dummy_1", "Training Monolith", -6.5f, -3.5f, 1800f, 1800f, false)
                enemies += EnemyEntity("dummy_2", "Rift Sentinel", 6.5f, -3.5f, 2200f, 2200f, false)
            }
            GameMode.PVP -> {
                val rivalHp = (hunterProfile.maxHp * 2.2f + 1200f)
                enemies += EnemyEntity(
                    id = "pvp_rival",
                    name = if (pvpModeLabel.contains("2v2")) "Vexen & Nyx" else "Hunter Kairo",
                    x = 0f, z = -6.8f, hp = rivalHp, maxHp = rivalHp,
                    isBoss = false, isPvpRival = true, radius = 1.15f, attackPower = 30f
                )
            }
            GameMode.BOSS_RAID, GameMode.SPECIAL_EVENT, GameMode.MULTIPLAYER_DUNGEON -> {
                enemies += EnemyEntity(
                    id = "boss_main",
                    name = bossName,
                    x = 0f, z = -6.5f,
                    hp = bossMaxHp.toFloat().coerceAtLeast(2400f),
                    maxHp = bossMaxHp.toFloat().coerceAtLeast(2400f),
                    isBoss = true,
                    attackPower = 48f
                )
                if (mode == GameMode.MULTIPLAYER_DUNGEON) {
                    enemies += EnemyEntity("add_1", "Rift Stalker", -5.2f, -3.0f, powerScale * 0.45f, powerScale * 0.45f, false)
                    enemies += EnemyEntity("add_2", "Ash Hound", 5.2f, -3.0f, powerScale * 0.45f, powerScale * 0.45f, false)
                }
            }
            else -> {
                enemies += EnemyEntity("mob_1", "Obsidian Stalker", -4.5f, -2.5f, powerScale * 0.5f, powerScale * 0.5f, false)
                enemies += EnemyEntity("mob_2", "Hollow Knight", 4.5f, -2.5f, powerScale * 0.55f, powerScale * 0.55f, false)
                enemies += EnemyEntity("mob_3", "Crypt Warden", 0f, -6.2f, bossMaxHp.toFloat().coerceAtLeast(2400f), bossMaxHp.toFloat().coerceAtLeast(2400f), true)
            }
        }
    }

    fun step(dt: Float, particleBudget: Int) {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        elapsed += safeDt
        if (bossIntroTimer > 0f) bossIntroTimer = (bossIntroTimer - safeDt).coerceAtLeast(0f)
        if (pvpCountdown > 0f) pvpCountdown = (pvpCountdown - safeDt).coerceAtLeast(0f)
        if (screenShake > 0f) screenShake = (screenShake - safeDt * 2.5f).coerceAtLeast(0f)
        if (playerAttackAnim > 0f) playerAttackAnim = (playerAttackAnim - safeDt * 3.8f).coerceAtLeast(0f)
        if (playerDodgeTimer > 0f) playerDodgeTimer = (playerDodgeTimer - safeDt).coerceAtLeast(0f)
        if (heavyCd > 0f) heavyCd = (heavyCd - safeDt).coerceAtLeast(0f)
        if (dodgeCd > 0f) dodgeCd = (dodgeCd - safeDt).coerceAtLeast(0f)
        if (skill1Cd > 0f) skill1Cd = (skill1Cd - safeDt).coerceAtLeast(0f)
        if (skill2Cd > 0f) skill2Cd = (skill2Cd - safeDt).coerceAtLeast(0f)
        if (ultCd > 0f) ultCd = (ultCd - safeDt).coerceAtLeast(0f)
        if (comboTimer > 0f) {
            comboTimer -= safeDt
            if (comboTimer <= 0f) comboCount = 0
        }

        // Regenerate MP
        mpRegenAccum += safeDt
        if (mpRegenAccum >= 0.4f) {
            mpRegenAccum = 0f
            playerMp = (playerMp + 5f).coerceAtMost(playerMaxMp.toFloat())
        }

        // Player movement relative to camera yaw
        val moveMag = hypot(joystickX, joystickY)
        if (moveMag > 0.08f && !defeat && pvpCountdown <= 0f) {
            val speed = if (playerDodgeTimer > 0f) 14.5f else 6.8f
            val fwdX = -sin(cameraYaw)
            val fwdZ = -cos(cameraYaw)
            val rightX = cos(cameraYaw)
            val rightZ = -sin(cameraYaw)
            val dx = (rightX * joystickX - fwdX * joystickY) * speed * safeDt
            val dz = (rightZ * joystickX - fwdZ * joystickY) * speed * safeDt
            playerX = (playerX + dx).coerceIn(-16f, 16f)
            playerZ = (playerZ + dz).coerceIn(-16f, 16f)
            playerYaw = atan2(dx, dz)
        }

        // Target lock camera follow
        val locked = enemies.firstOrNull { it.id == targetLockedId && it.hp > 0f }
        if (locked != null) {
            val desired = atan2(-(locked.x - playerX), -(locked.z - playerZ))
            cameraYaw += (desired - cameraYaw) * (safeDt * 4f).coerceAtMost(0.25f)
        }

        // Update Shadow Army formation & auto-attacks
        shadows.forEach { sh ->
            val targetAngle = sh.angleOffset + elapsed * 0.4f
            val followTarget = locked ?: enemies.firstOrNull { it.hp > 0f }
            val goalX = if (followTarget != null && mode != GameMode.ONLINE_WORLD) followTarget.x + cos(targetAngle) * 2.2f else playerX + cos(targetAngle) * 2.5f
            val goalZ = if (followTarget != null && mode != GameMode.ONLINE_WORLD) followTarget.z + sin(targetAngle) * 2.2f else playerZ + sin(targetAngle) * 2.5f
            sh.x += (goalX - sh.x) * (safeDt * 3.5f).coerceAtMost(0.3f)
            sh.z += (goalZ - sh.z) * (safeDt * 3.5f).coerceAtMost(0.3f)
            sh.attackCooldown -= safeDt
            if (followTarget != null && mode != GameMode.ONLINE_WORLD && !victory && !defeat && pvpCountdown <= 0f && bossIntroTimer <= 0f && sh.attackCooldown <= 0f) {
                sh.attackCooldown = 1.6f
                val dmg = (sh.power * 0.55f).coerceAtLeast(35f)
                dealDamage(followTarget, dmg, isCrit = false, color = Color(0xFF9D5CFF))
            }
        }

        // Update Enemies & Boss telegraph mechanics
        enemies.forEach { e ->
            if (e.hp <= 0f) return@forEach
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - safeDt * 5f).coerceAtLeast(0f)
            val dist = hypot(playerX - e.x, playerZ - e.z)
            e.facingYaw = atan2(playerX - e.x, playerZ - e.z)
            if (mode == GameMode.ONLINE_WORLD || bossIntroTimer > 0f || pvpCountdown > 0f || victory || defeat) return@forEach

            if (e.telegraphTimer > 0f) {
                e.telegraphTimer -= safeDt
                if (e.telegraphTimer <= 0f) {
                    spawnBurst(e.x, 0.3f, e.z, Color(0xFFF43F5E), 10, particleBudget)
                    if (dist <= e.telegraphRadius && playerDodgeTimer <= 0f) {
                        val incoming = (e.attackPower - hunterProfile.def * 0.45f).coerceAtLeast(8f)
                        playerHp = (playerHp - incoming).coerceAtLeast(0f)
                        screenShake = 0.7f
                        floatingNumbers += FloatingNumber(playerX, 2.2f, playerZ, "-${incoming.toInt()}", Color(0xFFF43F5E), false, 0.9f)
                        if (playerHp <= 0f) {
                            defeat = true
                            onDefeat?.invoke()
                        }
                    }
                }
            } else {
                val moveSpeed = if (e.isBoss) 2.1f else 2.8f
                if (dist > e.radius + 1.8f) {
                    e.x += (playerX - e.x) / dist * moveSpeed * safeDt
                    e.z += (playerZ - e.z) / dist * moveSpeed * safeDt
                }
                e.attackTimer -= safeDt
                if (e.attackTimer <= 0f && dist <= e.radius + 4.0f) {
                    e.telegraphTimer = if (e.isBoss) 1.0f else 0.75f
                    e.telegraphRadius = if (e.isBoss) 4.4f else 2.5f
                    e.attackTimer = if (e.isBoss) 3.4f else 2.7f
                }
            }
        }

        // Ambient portal particles
        if (particles.size < particleBudget && Random.nextFloat() < 0.35f) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            particles += Particle3D(
                x = cos(ang) * Random.nextFloat() * 14f,
                y = Random.nextFloat() * 0.5f,
                z = -10f + sin(ang) * 4f,
                vx = (Random.nextFloat() - 0.5f) * 0.4f,
                vy = 0.8f + Random.nextFloat() * 1.4f,
                vz = (Random.nextFloat() - 0.5f) * 0.4f,
                color = if (Random.nextBoolean()) Color(0xFF9D5CFF) else Color(0xFF22D3EE),
                size = 2.5f + Random.nextFloat() * 3.5f,
                life = 1.6f,
                maxLife = 1.6f
            )
        }

        // Tick VFX
        slashes.removeAll { s -> s.life -= safeDt; s.life <= 0f }
        particles.removeAll { p ->
            p.x += p.vx * safeDt
            p.y += p.vy * safeDt
            p.z += p.vz * safeDt
            p.life -= safeDt
            p.life <= 0f
        }
        floatingNumbers.removeAll { f -> f.y += 1.4f * safeDt; f.life -= safeDt; f.life <= 0f }

        // Periodic Firestore boss sync for co-op & global events
        if (pendingBossDamageSync >= 300L) {
            val toSend = pendingBossDamageSync
            pendingBossDamageSync = 0L
            onBossSync?.invoke(toSend)
        }
    }

    fun performBasicAttack(particleBudget: Int) {
        if (defeat || victory) return
        playerAttackAnim = 1f
        val color = if (awakenedActive) Color(0xFF9D5CFF) else Color(0xFF22D3EE)
        slashes += SlashArcVfx(playerX, playerZ, playerYaw, 3.6f, color, 0.28f, 0.28f)
        onSfx?.invoke("slash")
        hitNearest(range = 5.6f, mult = 1.0f, particleBudget = particleBudget)
    }

    fun performHeavyAttack(particleBudget: Int) {
        if (heavyCd > 0f || defeat || victory) return
        heavyCd = 2.6f
        playerAttackAnim = 1.3f
        slashes += SlashArcVfx(playerX, playerZ, playerYaw, 4.8f, Color(0xFFF59E0B), 0.36f, 0.36f)
        screenShake = 0.45f
        onSfx?.invoke("heavy")
        hitNearest(range = 6.5f, mult = 2.1f, particleBudget = particleBudget)
    }

    fun performDodge() {
        if (dodgeCd > 0f || defeat) return
        dodgeCd = 1.8f
        playerDodgeTimer = 0.45f
        val dashX = sin(playerYaw) * 2.8f
        val dashZ = cos(playerYaw) * 2.8f
        playerX = (playerX + dashX).coerceIn(-16f, 16f)
        playerZ = (playerZ + dashZ).coerceIn(-16f, 16f)
        spawnBurst(playerX, 0.8f, playerZ, Color(0xFF22D3EE), 8, 48)
        onSfx?.invoke("dodge")
    }

    fun performSkill1(particleBudget: Int) {
        if (skill1Cd > 0f || playerMp < 20f || defeat || victory) return
        playerMp -= 20f
        skill1Cd = 4.5f
        slashes += SlashArcVfx(playerX, playerZ, playerYaw, 5.4f, Color(0xFF22D3EE), 0.42f, 0.42f)
        onSfx?.invoke("skill")
        hitNearest(range = 8.0f, mult = 2.7f, particleBudget = particleBudget, forceAoe = true)
    }

    fun performSkill2(particleBudget: Int) {
        if (skill2Cd > 0f || playerMp < 30f || defeat || victory) return
        playerMp -= 30f
        skill2Cd = 6.5f
        playerHp = (playerHp + playerMaxHp * 0.22f).coerceAtMost(playerMaxHp)
        spawnBurst(playerX, 1.4f, playerZ, Color(0xFF10B981), 16, particleBudget)
        floatingNumbers += FloatingNumber(playerX, 2.3f, playerZ, "+HEAL", Color(0xFF10B981), false, 1.0f)
        onSfx?.invoke("skill")
        hitNearest(range = 8.5f, mult = 1.9f, particleBudget = particleBudget, forceAoe = true)
    }

    fun performUltimate(particleBudget: Int) {
        if (ultCd > 0f || playerMp < 45f || defeat || victory) return
        playerMp -= 45f
        ultCd = 12.0f
        awakenedActive = true
        screenShake = 1.0f
        slashes += SlashArcVfx(playerX, playerZ, playerYaw, 8.2f, Color(0xFF9D5CFF), 0.65f, 0.65f)
        spawnBurst(playerX, 1.2f, playerZ, Color(0xFF9D5CFF), 28, particleBudget)
        onSfx?.invoke("ultimate")
        hitNearest(range = 14.0f, mult = 4.8f, particleBudget = particleBudget, forceAoe = true)
    }

    fun toggleTargetLock() {
        val alive = enemies.filter { it.hp > 0f }
        if (alive.isEmpty()) {
            targetLockedId = null
            return
        }
        val currIdx = alive.indexOfFirst { it.id == targetLockedId }
        targetLockedId = alive[(currIdx + 1) % alive.size].id
    }

    private fun hitNearest(range: Float, mult: Float, particleBudget: Int, forceAoe: Boolean = false) {
        val targets = enemies.filter { it.hp > 0f && hypot(it.x - playerX, it.z - playerZ) <= range }
        val finalTargets = if (forceAoe) targets else targets.sortedBy { hypot(it.x - playerX, it.z - playerZ) }.take(2)
        if (finalTargets.isEmpty()) {
            spawnBurst(playerX + sin(playerYaw) * 2.2f, 1.2f, playerZ + cos(playerYaw) * 2.2f, Color(0xFF22D3EE), 4, particleBudget)
            return
        }
        val classBonus = when (HunterClass.entries.firstOrNull { it.name == hunterProfile.hunterClass }) {
            HunterClass.VANGUARD -> hunterProfile.str * 3.8f
            HunterClass.ARCANE_MAGE -> hunterProfile.intel * 4.2f
            HunterClass.VOID_REAPER -> (hunterProfile.str + hunterProfile.agi) * 2.1f
            else -> hunterProfile.agi * 3.9f
        }
        val awakenMult = if (awakenedActive) 1.38f else 1.0f
        finalTargets.forEach { target ->
            val critChance = (0.20f + hunterProfile.agi * 0.004f).coerceAtMost(0.65f)
            val isCrit = Random.nextFloat() < critChance
            val critMult = if (isCrit) 1.75f else 1.0f
            val dmg = ((85f + classBonus + hunterProfile.level * 18f) * mult * awakenMult * critMult)
            dealDamage(target, dmg, isCrit, if (isCrit) Color(0xFFF59E0B) else Color(0xFFF1F5F9))
            spawnBurst(target.x, 1.4f, target.z, if (isCrit) Color(0xFFF59E0B) else Color(0xFF9D5CFF), 8, particleBudget)
            if (isCrit) onSfx?.invoke("crit")
        }
    }

    private fun dealDamage(target: EnemyEntity, amount: Float, isCrit: Boolean, color: Color) {
        if (target.hp <= 0f) return
        target.hp = (target.hp - amount).coerceAtLeast(0f)
        target.hitFlash = 1f
        comboCount++
        comboTimer = 3.0f
        totalDamageDealt += amount.toLong()
        if (target.isBoss) pendingBossDamageSync += amount.toLong()

        floatingNumbers += FloatingNumber(
            x = target.x + (Random.nextFloat() - 0.5f) * 0.9f,
            y = if (target.isBoss) 3.8f else 2.2f,
            z = target.z,
            text = if (isCrit) "${amount.toInt()}!" else "${amount.toInt()}",
            color = color,
            isCrit = isCrit,
            life = 0.85f
        )

        if (target.hp <= 0f) {
            spawnBurst(target.x, 1.5f, target.z, Color(0xFF9D5CFF), 22, 64)
            if (mode == GameMode.ONLINE_WORLD) {
                // Respawn plaza training monolith
                target.hp = target.maxHp
            } else if (enemies.all { it.hp <= 0f } && !victory) {
                victory = true
                onSfx?.invoke("victory")
                onVictory?.invoke(totalDamageDealt)
            }
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, color: Color, count: Int, budget: Int) {
        val allowed = (budget - particles.size).coerceAtLeast(2).coerceAtMost(count)
        repeat(allowed) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val sp = 1.6f + Random.nextFloat() * 4.0f
            particles += Particle3D(
                x = x, y = y, z = z,
                vx = cos(a) * sp,
                vy = 1.2f + Random.nextFloat() * 3.5f,
                vz = sin(a) * sp,
                color = color,
                size = 3f + Random.nextFloat() * 4f,
                life = 0.55f + Random.nextFloat() * 0.45f,
                maxLife = 1.0f
            )
        }
    }
}
