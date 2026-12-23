package com.example.engine

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.GameMode
import com.example.data.GraphicsQuality
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Projected(val sx: Float, val sy: Float, val depth: Float, val scale: Float)

@Composable
fun World3DViewport(
    world: CombatWorldState,
    frameTick: Long,
    quality: GraphicsQuality,
    modifier: Modifier = Modifier
) {
    val labelPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(world) {
                detectDragGestures { _, dragAmount ->
                    world.cameraYaw -= dragAmount.x * 0.0055f
                    world.cameraPitch = (world.cameraPitch + dragAmount.y * 0.003f).coerceIn(0.24f, 0.78f)
                }
            }
    ) {
        // Trigger redraw per animation tick
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        val shakeX = if (world.screenShake > 0f) (Random.nextFloat() - 0.5f) * 16f * world.screenShake else 0f
        val shakeY = if (world.screenShake > 0f) (Random.nextFloat() - 0.5f) * 16f * world.screenShake else 0f
        val cx = w / 2f + shakeX
        val cy = h * 0.54f + shakeY
        val fov = w.coerceAtMost(h) * 0.92f

        val cosYaw = cos(world.cameraYaw)
        val sinYaw = sin(world.cameraYaw)
        val cosPitch = cos(world.cameraPitch)
        val sinPitch = sin(world.cameraPitch)

        val camX = world.playerX + sinYaw * world.cameraDistance * cosPitch
        val camY = 3.2f + world.cameraDistance * sinPitch
        val camZ = world.playerZ + cosYaw * world.cameraDistance * cosPitch

        fun project(wx: Float, wy: Float, wz: Float): Projected? {
            val rx = wx - camX
            val ry = wy - camY
            val rz = wz - camZ
            // Rotate around Y by -cameraYaw
            val tx = rx * cosYaw - rz * sinYaw
            val tz1 = rx * sinYaw + rz * cosYaw
            // Rotate around X by cameraPitch
            val ty = ry * cosPitch + tz1 * sinPitch
            val tz = -ry * sinPitch + tz1 * cosPitch
            val depth = -tz
            if (depth <= 0.6f) return null
            val scale = fov / depth
            return Projected(cx + tx * scale, cy - ty * scale, depth, scale)
        }

        // 1. Atmospheric Sky Backdrop (Mode-themed!)
        val skyTop = when (world.mode) {
            GameMode.PVP -> Color(0xFF140D1E)
            GameMode.BOSS_RAID, GameMode.SPECIAL_EVENT -> Color(0xFF150819)
            GameMode.ONLINE_WORLD -> Color(0xFF0A1024)
            else -> Color(0xFF060711)
        }
        val skyHorizon = when (world.mode) {
            GameMode.PVP -> Color(0xFF281A3D)
            GameMode.BOSS_RAID, GameMode.SPECIAL_EVENT -> Color(0xFF2D1038)
            GameMode.ONLINE_WORLD -> Color(0xFF162142)
            else -> Color(0xFF121528)
        }
        drawRect(
            brush = Brush.verticalGradient(listOf(skyTop, skyHorizon, Color(0xFF07080F))),
            size = size
        )

        // 2. Distant Glowing Dimensional Rift Portal
        val riftCenter = project(0f, 5.2f, -15.5f)
        if (riftCenter != null) {
            val rSize = (5.2f * riftCenter.scale).coerceIn(60f, 360f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xCCE0F2FE), Color(0x999D5CFF), Color(0x4422D3EE), Color.Transparent),
                    center = Offset(riftCenter.sx, riftCenter.sy),
                    radius = rSize * 1.45f
                ),
                radius = rSize * 1.45f,
                center = Offset(riftCenter.sx, riftCenter.sy)
            )
            // Swirling portal rings
            for (ring in 0..2) {
                val rr = rSize * (0.55f + ring * 0.22f + sin(world.elapsed * 2.1f + ring) * 0.04f)
                drawOval(
                    color = if (ring % 2 == 0) Color(0xAA22D3EE) else Color(0xAA9D5CFF),
                    topLeft = Offset(riftCenter.sx - rr * 0.65f, riftCenter.sy - rr),
                    size = Size(rr * 1.3f, rr * 2f),
                    style = Stroke(width = 3f)
                )
            }
        }

        // 3. Perspective 3D Obsidian Dungeon Floor Grid
        val gridExtent = 16
        val gridStep = 2
        val gridColor = when (world.mode) {
            GameMode.PVP -> Color(0x44F59E0B)
            GameMode.BOSS_RAID -> Color(0x44F43F5E)
            else -> Color(0x3622D3EE)
        }
        for (i in -gridExtent..gridExtent step gridStep) {
            val a = project(i.toFloat(), 0f, -gridExtent.toFloat())
            val b = project(i.toFloat(), 0f, gridExtent.toFloat())
            if (a != null && b != null) {
                drawLine(gridColor, Offset(a.sx, a.sy), Offset(b.sx, b.sy), strokeWidth = 1.6f)
            }
            val c = project(-gridExtent.toFloat(), 0f, i.toFloat())
            val d = project(gridExtent.toFloat(), 0f, i.toFloat())
            if (c != null && d != null) {
                drawLine(gridColor, Offset(c.sx, c.sy), Offset(d.sx, d.sy), strokeWidth = 1.6f)
            }
        }

        // Central glowing rune circle
        drawGroundRing(::project, 0f, 0f, 6.5f, if (world.mode == GameMode.PVP) Color(0x88F59E0B) else Color(0x889D5CFF), 3.5f)
        drawGroundRing(::project, 0f, 0f, 3.4f, Color(0x6622D3EE), 2f)

        // 4. Environment Pillars & Flame Braziers
        val pillarCoords = listOf(
            -11f to -11f, 11f to -11f,
            -11f to -2f, 11f to -2f,
            -11f to 8f, 11f to 8f
        )
        pillarCoords.forEach { (px, pz) ->
            drawObeliskPillar(::project, px, pz, world.elapsed, world.mode == GameMode.PVP)
        }

        // 5. Boss Telegraph AOE rings on floor
        world.enemies.forEach { e ->
            if (e.hp > 0f && e.telegraphTimer > 0f) {
                val pulse = 0.55f + 0.45f * sin(world.elapsed * 14f)
                drawGroundRing(::project, e.x, e.z, e.telegraphRadius, Color(0xFFF43F5E).copy(alpha = pulse), 4.5f)
                drawGroundRing(::project, e.x, e.z, e.telegraphRadius * (1f - e.telegraphTimer).coerceIn(0.1f, 1f), Color(0xFFF59E0B), 2.5f)
            }
        }

        // 6. Slash Arcs
        world.slashes.forEach { s ->
            val alpha = (s.life / s.maxLife).coerceIn(0f, 1f)
            val center = project(s.x, 1.0f, s.z)
            if (center != null) {
                val rx = s.radius * center.scale
                drawArc(
                    color = s.color.copy(alpha = alpha * 0.9f),
                    startAngle = Math.toDegrees(s.yaw.toDouble()).toFloat() - 70f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(center.sx - rx, center.sy - rx * 0.45f),
                    size = Size(rx * 2f, rx * 0.9f),
                    style = Stroke(width = (12f * alpha).coerceAtLeast(2f), cap = StrokeCap.Round)
                )
            }
        }

        // 7. Depth-Sorted 3D Entities (Player, Shadows, Remote Online Hunters, Enemies, Boss)
        val drawQueue = mutableListOf<Pair<Float, () -> Unit>>()

        // Remote Online Hunters (from real Firestore worldPresence)
        world.remoteHunters
            .filter { it.userId != world.hunterProfile.userId }
            .forEachIndexed { idx, other ->
                val ox = other.posX.toFloat().let { if (it == 0f) (idx + 1) * 3.2f else it }
                val oz = other.posZ.toFloat().let { if (it == 0f) -1.5f + idx * 1.4f else it }
                val p = project(ox, 0f, oz) ?: return@forEachIndexed
                drawQueue += p.depth to {
                    drawHumanoidRig(
                        project = ::project,
                        wx = ox, wz = oz,
                        bodyColor = Color(0xFF0E7490),
                        auraColor = Color(0xFF22D3EE),
                        height = 2.0f,
                        attackAnim = 0f,
                        bob = sin(world.elapsed * 3f + idx) * 0.08f
                    )
                    val top = project(ox, 2.55f, oz)
                    if (top != null) {
                        labelPaint.color = Color(0xFF99F6E4).toArgb()
                        labelPaint.textSize = (24f * (top.scale / 55f)).coerceIn(18f, 34f)
                        drawContext.canvas.nativeCanvas.drawText("[${other.hunterRank}] ${other.hunterName}", top.sx, top.sy, labelPaint)
                    }
                }
            }

        // Deployed Shadow Army Companions
        world.shadows.forEachIndexed { idx, sh ->
            val p = project(sh.x, 0f, sh.z) ?: return@forEachIndexed
            drawQueue += p.depth to {
                drawHumanoidRig(
                    project = ::project,
                    wx = sh.x, wz = sh.z,
                    bodyColor = Color(0xFF1E1038),
                    auraColor = Color(0xFF9D5CFF),
                    height = 1.75f,
                    attackAnim = sin(world.elapsed * 5f + idx) * 0.25f,
                    bob = sin(world.elapsed * 4.5f + idx) * 0.14f,
                    isShadow = true
                )
            }
        }

        // Local Player Hunter Rig
        val pp = project(world.playerX, 0f, world.playerZ)
        if (pp != null) {
            drawQueue += pp.depth to {
                val primaryColor = if (world.awakenedActive) Color(0xFF9D5CFF) else Color(0xFF38BDF8)
                if (world.awakenedActive) {
                    drawGroundRing(::project, world.playerX, world.playerZ, 1.85f + sin(world.elapsed * 6f) * 0.15f, Color(0xAA9D5CFF), 3.5f)
                }
                drawHumanoidRig(
                    project = ::project,
                    wx = world.playerX, wz = world.playerZ,
                    bodyColor = Color(0xFF16203A),
                    auraColor = primaryColor,
                    height = 2.15f,
                    attackAnim = world.playerAttackAnim,
                    bob = if (world.joystickX != 0f || world.joystickY != 0f) sin(world.elapsed * 12f) * 0.12f else sin(world.elapsed * 2.5f) * 0.05f,
                    hasWeapon = true
                )
            }
        }

        // Enemies & Dimensional Bosses
        world.enemies.forEach { e ->
            if (e.hp <= 0f) return@forEach
            val ep = project(e.x, 0f, e.z) ?: return@forEach
            drawQueue += ep.depth to {
                if (world.targetLockedId == e.id) {
                    drawGroundRing(::project, e.x, e.z, e.radius * 1.35f, Color(0xFFF59E0B), 3.2f)
                }
                if (e.isBoss) {
                    drawBossColossus(::project, e.x, e.z, world.elapsed, e.hitFlash)
                } else {
                    drawHumanoidRig(
                        project = ::project,
                        wx = e.x, wz = e.z,
                        bodyColor = if (e.hitFlash > 0f) Color.White else if (e.isPvpRival) Color(0xFFB45309) else Color(0xFF3F1D2E),
                        auraColor = if (e.isPvpRival) Color(0xFFF59E0B) else Color(0xFFF43F5E),
                        height = 2.15f,
                        attackAnim = if (e.telegraphTimer > 0f) 0.8f else 0f,
                        bob = sin(world.elapsed * 3.8f) * 0.1f,
                        hasWeapon = true
                    )
                }
                // Floating enemy HP bar
                val hpTop = project(e.x, if (e.isBoss) 5.5f else 2.75f, e.z)
                if (hpTop != null && !e.isBoss) {
                    val bw = (70f * (hpTop.scale / 60f)).coerceIn(48f, 110f)
                    val ratio = (e.hp / e.maxHp).coerceIn(0f, 1f)
                    drawRect(Color(0xCC06070D), Offset(hpTop.sx - bw / 2, hpTop.sy), Size(bw, 7f))
                    drawRect(Color(0xFFF43F5E), Offset(hpTop.sx - bw / 2, hpTop.sy), Size(bw * ratio, 7f))
                    labelPaint.color = Color(0xFFF1F5F9).toArgb()
                    labelPaint.textSize = 22f
                    drawContext.canvas.nativeCanvas.drawText(e.name, hpTop.sx, hpTop.sy - 8f, labelPaint)
                }
            }
        }

        drawQueue.sortedByDescending { it.first }.forEach { it.second() }

        // 8. 3D Particles
        world.particles.forEach { pt ->
            val p = project(pt.x, pt.y, pt.z) ?: return@forEach
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = pt.color.copy(alpha = alpha),
                radius = (pt.size * p.scale / 35f).coerceIn(1.5f, 12f),
                center = Offset(p.sx, p.sy)
            )
        }

        // 9. Floating Damage Numbers
        world.floatingNumbers.forEach { fn ->
            val p = project(fn.x, fn.y, fn.z) ?: return@forEach
            val alpha = (fn.life / 0.85f).coerceIn(0f, 1f)
            labelPaint.color = fn.color.copy(alpha = alpha).toArgb()
            labelPaint.textSize = if (fn.isCrit) 46f else 32f
            drawContext.canvas.nativeCanvas.drawText(fn.text, p.sx, p.sy, labelPaint)
        }

        // 10. Boss Intro Cinematic Letterbox bars
        if (world.bossIntroTimer > 0f) {
            val barH = h * 0.13f * (world.bossIntroTimer / 2.2f).coerceIn(0f, 1f)
            drawRect(Color.Black, Offset.Zero, Size(w, barH))
            drawRect(Color.Black, Offset(0f, h - barH), Size(w, barH))
        }
    }
}

private fun DrawScope.drawGroundRing(
    project: (Float, Float, Float) -> Projected?,
    cx: Float,
    cz: Float,
    radius: Float,
    color: Color,
    stroke: Float
) {
    val segs = 28
    var prev: Projected? = null
    for (i in 0..segs) {
        val a = (i.toFloat() / segs) * 2f * PI.toFloat()
        val p = project(cx + cos(a) * radius, 0.04f, cz + sin(a) * radius)
        if (prev != null && p != null) {
            drawLine(color, Offset(prev.sx, prev.sy), Offset(p.sx, p.sy), strokeWidth = stroke)
        }
        prev = p
    }
}

private fun DrawScope.drawObeliskPillar(
    project: (Float, Float, Float) -> Projected?,
    wx: Float,
    wz: Float,
    elapsed: Float,
    isPvp: Boolean
) {
    val base = project(wx, 0f, wz) ?: return
    val top = project(wx, 5.5f, wz) ?: return
    val pw = (0.75f * base.scale).coerceIn(8f, 44f)
    val path = Path().apply {
        moveTo(base.sx - pw * 0.7f, base.sy)
        lineTo(base.sx + pw * 0.7f, base.sy)
        lineTo(top.sx + pw * 0.45f, top.sy)
        lineTo(top.sx - pw * 0.45f, top.sy)
        close()
    }
    drawPath(path, Color(0xFF151929))
    drawPath(path, Color(0xFF2B3554), style = Stroke(width = 2f))
    // Glowing brazier flame
    val flameColor = if (isPvp) Color(0xFFF59E0B) else Color(0xFF22D3EE)
    val flicker = 0.85f + 0.15f * sin(elapsed * 9f + wx)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.85f), flameColor.copy(alpha = 0.7f), Color.Transparent),
            center = Offset(top.sx, top.sy - 6f),
            radius = pw * 1.4f * flicker
        ),
        radius = pw * 1.4f * flicker,
        center = Offset(top.sx, top.sy - 6f)
    )
}

private fun DrawScope.drawHumanoidRig(
    project: (Float, Float, Float) -> Projected?,
    wx: Float,
    wz: Float,
    bodyColor: Color,
    auraColor: Color,
    height: Float,
    attackAnim: Float,
    bob: Float,
    isShadow: Boolean = false,
    hasWeapon: Boolean = false
) {
    val feet = project(wx, 0.02f, wz) ?: return
    val torso = project(wx, height * 0.52f + bob, wz) ?: return
    val head = project(wx, height * 0.9f + bob, wz) ?: return
    val s = feet.scale

    // Ground shadow disc
    drawOval(
        color = if (isShadow) auraColor.copy(alpha = 0.35f) else Color(0x99000000),
        topLeft = Offset(feet.sx - 0.65f * s, feet.sy - 0.22f * s),
        size = Size(1.3f * s, 0.44f * s)
    )
    // Back aura glow
    drawCircle(
        brush = Brush.radialGradient(listOf(auraColor.copy(alpha = 0.45f), Color.Transparent)),
        radius = 1.1f * s,
        center = Offset(torso.sx, torso.sy)
    )
    // Cloak / torso silhouette
    val torsoW = 0.48f * s
    val bodyPath = Path().apply {
        moveTo(feet.sx - torsoW * 0.9f, feet.sy)
        lineTo(torso.sx - torsoW, torso.sy)
        lineTo(head.sx, head.sy)
        lineTo(torso.sx + torsoW, torso.sy)
        lineTo(feet.sx + torsoW * 0.9f, feet.sy)
        close()
    }
    drawPath(bodyPath, bodyColor)
    drawPath(bodyPath, auraColor.copy(alpha = 0.75f), style = Stroke(width = 2.2f))
    // Head helm + glowing eyes
    val hr = (0.28f * s).coerceIn(6f, 28f)
    drawCircle(bodyColor, radius = hr, center = Offset(head.sx, head.sy))
    drawCircle(auraColor, radius = hr, center = Offset(head.sx, head.sy), style = Stroke(width = 2f))
    drawCircle(auraColor, radius = (hr * 0.22f).coerceAtLeast(2f), center = Offset(head.sx - hr * 0.32f, head.sy))
    drawCircle(auraColor, radius = (hr * 0.22f).coerceAtLeast(2f), center = Offset(head.sx + hr * 0.32f, head.sy))
    // Weapon blade
    if (hasWeapon) {
        val swingOffset = attackAnim * 1.4f
        val tipX = torso.sx + (0.95f + swingOffset * 0.4f) * s
        val tipY = torso.sy - (0.85f - swingOffset * 0.9f) * s
        drawLine(auraColor, Offset(torso.sx + torsoW * 0.6f, torso.sy), Offset(tipX, tipY), strokeWidth = (5f).coerceAtLeast(2.5f), cap = StrokeCap.Round)
        drawLine(Color.White, Offset(torso.sx + torsoW * 0.6f, torso.sy), Offset(tipX, tipY), strokeWidth = 1.8f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawBossColossus(
    project: (Float, Float, Float) -> Projected?,
    wx: Float,
    wz: Float,
    elapsed: Float,
    hitFlash: Float
) {
    val bob = sin(elapsed * 2.2f) * 0.35f
    val base = project(wx, 0.05f, wz) ?: return
    val core = project(wx, 2.8f + bob, wz) ?: return
    val head = project(wx, 4.7f + bob, wz) ?: return
    val s = base.scale

    // Colossal glowing ground seal
    drawOval(
        color = Color(0x55F43F5E),
        topLeft = Offset(base.sx - 2.1f * s, base.sy - 0.7f * s),
        size = Size(4.2f * s, 1.4f * s)
    )
    // Massive crystalline basalt body
    val bodyColor = if (hitFlash > 0f) Color.White else Color(0xFF1A1228)
    val rim = Color(0xFFE879F9)
    val bw = 1.45f * s
    val path = Path().apply {
        moveTo(base.sx - bw * 0.6f, base.sy - 0.3f * s)
        lineTo(core.sx - bw, core.sy - 0.5f * s)
        lineTo(head.sx - bw * 0.35f, head.sy)
        lineTo(head.sx, head.sy - 0.5f * s)
        lineTo(head.sx + bw * 0.35f, head.sy)
        lineTo(core.sx + bw, core.sy - 0.5f * s)
        lineTo(base.sx + bw * 0.6f, base.sy - 0.3f * s)
        close()
    }
    drawPath(path, bodyColor)
    drawPath(path, rim, style = Stroke(width = 3.2f))
    // Glowing chest crystal core
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White, Color(0xFF22D3EE), Color(0xFFE879F9), Color.Transparent)),
        radius = (0.95f * s).coerceIn(18f, 95f),
        center = Offset(core.sx, core.sy)
    )
    // Floating rune pauldrons
    val floatOff = sin(elapsed * 3.4f) * 0.25f * s
    drawCircle(Color(0xFF28173F), radius = (0.52f * s).coerceIn(10f, 45f), center = Offset(core.sx - bw * 1.1f, core.sy - 0.3f * s + floatOff))
    drawCircle(Color(0xFF28173F), radius = (0.52f * s).coerceIn(10f, 45f), center = Offset(core.sx + bw * 1.1f, core.sy - 0.3f * s - floatOff))
    drawCircle(Color(0xFF22D3EE), radius = (0.52f * s).coerceIn(10f, 45f), center = Offset(core.sx - bw * 1.1f, core.sy - 0.3f * s + floatOff), style = Stroke(width = 2.5f))
    drawCircle(Color(0xFF22D3EE), radius = (0.52f * s).coerceIn(10f, 45f), center = Offset(core.sx + bw * 1.1f, core.sy - 0.3f * s - floatOff), style = Stroke(width = 2.5f))
}
