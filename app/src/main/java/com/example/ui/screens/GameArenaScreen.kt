package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.data.*
import com.example.engine.CombatWorldState
import com.example.engine.World3DViewport
import com.example.ui.components.RankBadge
import com.example.ui.components.StatBar
import com.example.ui.theme.*
import com.example.ui.viewmodel.ActiveBattleConfig
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameArenaScreen(
    config: ActiveBattleConfig,
    profile: HunterProfile,
    shadows: List<ShadowCompanion>,
    remoteHunters: List<WorldPresence>,
    soundEngine: SoundEngine,
    onPresenceTick: (Double, Double) -> Unit,
    onBossDamageSync: (Long) -> Unit,
    onVictory: (Long) -> Unit,
    onDefeat: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }
    val haptics = LocalHapticFeedback.current
    val quality = remember(profile.graphicsQuality) { GraphicsQuality.fromName(profile.graphicsQuality) }

    val world = remember(config, profile.userId) {
        CombatWorldState(
            mode = config.mode,
            dungeonTitle = config.title,
            bossName = config.bossName,
            bossMaxHp = config.bossMaxHp,
            pvpModeLabel = config.pvpModeLabel,
            hunterProfile = profile,
            deployedShadows = shadows.filter { it.deployed },
            remoteHunters = remoteHunters
        ).apply {
            this.onBossSync = onBossDamageSync
            this.onVictory = onVictory
            this.onDefeat = onDefeat
            onSfx = { sfx ->
                when (sfx) {
                    "slash" -> soundEngine.playSlash(false)
                    "heavy" -> soundEngine.playSlash(true)
                    "crit" -> soundEngine.playCrit()
                    "dodge" -> soundEngine.playDodge()
                    "skill" -> soundEngine.playSkill()
                    "ultimate" -> soundEngine.playUltimate()
                    "victory" -> soundEngine.playVictory()
                }
            }
        }
    }

    var frameTick by remember { mutableLongStateOf(0L) }
    var joyThumb by remember { mutableStateOf(Offset.Zero) }

    // 60 FPS simulation loop
    LaunchedEffect(world) {
        var lastNanos = System.nanoTime()
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.008f, 0.05f)
                lastNanos = now
                world.step(dt, quality.particleBudget)
                frameTick++
            }
        }
    }

    // Periodic Firestore online presence sync inside Online World
    LaunchedEffect(config.mode, world) {
        if (config.mode == GameMode.ONLINE_WORLD) {
            while (true) {
                onPresenceTick(world.playerX.toDouble(), world.playerZ.toDouble())
                delay(4500L)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidObsidian)) {
        // Real-time 3D Perspective Viewport
        World3DViewport(
            world = world,
            frameTick = frameTick,
            quality = quality,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = ShadowSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, BorderArcane)
                ) {
                    IconButton(onClick = onExit, modifier = Modifier.testTag("arena_exit_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit arena", tint = InkPrimary)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(config.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary, maxLines = 1)
                        Spacer(Modifier.width(6.dp))
                        RankBadge(profile.hunterRank)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBar("HP", world.playerHp, world.playerMaxHp, EmeraldSync, "${world.playerHp.toInt()}/${world.playerMaxHp.toInt()}", Modifier.weight(1f))
                        StatBar("MP", world.playerMp, world.playerMaxMp, RiftCyan, "${world.playerMp.toInt()}", Modifier.weight(0.7f))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = if (world.targetLockedId != null) SovereignGold.copy(alpha = 0.25f) else ShadowSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, if (world.targetLockedId != null) SovereignGold else BorderArcane)
                ) {
                    IconButton(onClick = { world.toggleTargetLock() }, modifier = Modifier.testTag("target_lock_button")) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Toggle target lock", tint = if (world.targetLockedId != null) SovereignGold else InkPrimary)
                    }
                }
            }

            // Boss HP Bar
            val boss = world.enemies.firstOrNull { it.isBoss && it.hp > 0f }
            if (boss != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VoidObsidian.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, MythicCrimson.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(boss.name.uppercase(), style = MaterialTheme.typography.labelLarge, color = MythicCrimson)
                            Text("${boss.hp.toInt()} / ${boss.maxHp.toInt()}", style = MaterialTheme.typography.labelSmall, color = InkPrimary)
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (boss.hp / boss.maxHp).coerceIn(0f, 1f) },
                            color = MythicCrimson,
                            trackColor = ShadowSurface,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            if (config.mode == GameMode.ONLINE_WORLD) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ShadowSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, RiftCyan.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "CITADEL PLAZA • ${remoteHunters.size.coerceAtLeast(1)} Online Hunters • Drag screen to orbit camera",
                        style = MaterialTheme.typography.labelSmall,
                        color = RiftCyanGlow,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Combo Indicator
        if (world.comboCount >= 2) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = VoidObsidian.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, SovereignGold),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp, bottom = 120.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${world.comboCount}", style = MaterialTheme.typography.displayMedium, color = SovereignGold)
                    Text("COMBO", style = MaterialTheme.typography.labelSmall, color = InkPrimary)
                }
            }
        }

        // PvP Countdown / Boss Intro Banner
        if (world.bossIntroTimer > 0f) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VoidObsidian.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MythicCrimson),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Column(modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DIMENSIONAL BREACH", style = MaterialTheme.typography.labelMedium, color = MythicCrimson)
                    Text(config.bossName.uppercase(), style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
                }
            }
        } else if (world.pvpCountdown > 0f) {
            Text(
                text = if (world.pvpCountdown > 0.6f) "${world.pvpCountdown.toInt().coerceAtLeast(1)}" else "FIGHT!",
                style = MaterialTheme.typography.displayLarge,
                color = SovereignGold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Bottom Combat Controls (Joystick + Combat Skill Pad)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Movement Virtual Joystick
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(ShadowSurface.copy(alpha = 0.55f))
                    .pointerInput(world) {
                        detectDragGestures(
                            onDragEnd = {
                                joyThumb = Offset.Zero
                                world.joystickX = 0f
                                world.joystickY = 0f
                            },
                            onDragCancel = {
                                joyThumb = Offset.Zero
                                world.joystickX = 0f
                                world.joystickY = 0f
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            val next = joyThumb + dragAmount
                            val mag = hypot(next.x, next.y)
                            val maxR = 110f
                            val clamped = if (mag > maxR) Offset(next.x / mag * maxR, next.y / mag * maxR) else next
                            joyThumb = clamped
                            world.joystickX = clamped.x / maxR
                            world.joystickY = clamped.y / maxR
                        }
                    }
            ) {
                Surface(
                    shape = CircleShape,
                    color = MonarchViolet.copy(alpha = 0.85f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .offset { IntOffset(joyThumb.x.roundToInt() / 3, joyThumb.y.roundToInt() / 3) }
                        .size(48.dp)
                ) {}
            }

            // Skill & Attack Action Cluster
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CombatActionButton("SKILL 1", world.skill1Cd, RiftCyan, Modifier.testTag("skill1_button")) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        world.performSkill1(quality.particleBudget)
                    }
                    CombatActionButton("MEND", world.skill2Cd, EmeraldSync, Modifier.testTag("skill2_button")) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        world.performSkill2(quality.particleBudget)
                    }
                    CombatActionButton("ULT", world.ultCd, MonarchViolet, Modifier.testTag("ultimate_button")) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        world.performUltimate(quality.particleBudget)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CombatActionButton("DODGE", world.dodgeCd, InkSecondary, Modifier.testTag("dodge_button")) {
                        world.performDodge()
                    }
                    CombatActionButton("HEAVY", world.heavyCd, SovereignGold, Modifier.testTag("heavy_attack_button")) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        world.performHeavyAttack(quality.particleBudget)
                    }
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            world.performBasicAttack(quality.particleBudget)
                        },
                        shape = CircleShape,
                        color = MonarchViolet,
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.7f)),
                        modifier = Modifier.size(68.dp).testTag("basic_attack_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("SLASH", style = MaterialTheme.typography.labelLarge, color = InkOnViolet, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Victory / Defeat Overlay
        if (world.victory || world.defeat) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().background(VoidObsidian.copy(alpha = 0.8f))
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ShadowSurface,
                    border = BorderStroke(1.5.dp, if (world.victory) SovereignGold else MythicCrimson),
                    modifier = Modifier.padding(24.dp).widthIn(max = 380.dp)
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (world.victory) "ASCENSION VICTORY" else "HUNTER FALLEN",
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (world.victory) SovereignGold else MythicCrimson
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Total Damage: ${world.totalDamageDealt}  •  Synced to cloud",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = onExit,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("arena_return_button")
                        ) {
                            Text("RETURN TO CITADEL", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CombatActionButton(
    label: String,
    cooldown: Float,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ready = cooldown <= 0f
    Surface(
        onClick = { if (ready) onClick() },
        shape = CircleShape,
        color = if (ready) color.copy(alpha = 0.25f) else VoidObsidian.copy(alpha = 0.7f),
        border = BorderStroke(1.5.dp, if (ready) color else BorderArcane),
        modifier = modifier.size(52.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = if (ready) label else "${cooldown.toInt() + 1}s",
                style = MaterialTheme.typography.labelSmall,
                color = if (ready) InkPrimary else InkMuted,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
