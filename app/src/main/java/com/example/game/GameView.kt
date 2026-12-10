package com.example.game

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ConnectingAirports
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.data.FlightRunPayload
import com.example.data.GameMode
import com.example.data.HeroWeapon
import com.example.data.MissionCatalog
import com.example.data.PilotProfile
import com.example.game.GameSprites.drawAsteroid
import com.example.game.GameSprites.drawEnemySprite
import com.example.game.GameSprites.drawPickup
import com.example.game.GameSprites.drawPlayerStarfighter
import com.example.game.GameSprites.drawWingmanDrones
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EmeraldRescue
import com.example.ui.theme.HangarPanel
import com.example.ui.theme.HangarPanelElevated
import com.example.ui.theme.NovaGold
import com.example.ui.theme.PlasmaOrange
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameView(
    mode: GameMode,
    missionId: Int,
    profile: PilotProfile,
    soundEngine: SoundEngine,
    onCycleWeapon: () -> HeroWeapon,
    onRunCompleted: (FlightRunPayload) -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current
    var runGeneration by remember { mutableIntStateOf(0) }
    var submittedRun by remember(runGeneration) { mutableStateOf(false) }

    val engine = remember(mode, missionId, runGeneration) {
        GameEngine(
            mode = mode,
            missionId = missionId,
            profile = profile,
            soundEngine = soundEngine,
            onHapticImpact = {
                if (profile.hapticsEnabled) triggerImpactVibration(context)
            }
        )
    }

    var frameTick by remember(runGeneration) { mutableIntStateOf(0) }
    var hud by remember(runGeneration) { mutableStateOf(engine.hudSnapshot()) }

    BackHandler {
        if (!engine.isFinished) {
            engine.isPaused = !engine.isPaused
            hud = engine.hudSnapshot()
        } else {
            onExitToMenu()
        }
    }

    LaunchedEffect(engine, runGeneration) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = (now - lastNanos) / 1_000_000_000f
                lastNanos = now
                engine.update(dt)
                hud = engine.hudSnapshot()
                frameTick++
                if (engine.isFinished && !submittedRun) {
                    submittedRun = true
                    onRunCompleted(engine.toRunPayload())
                }
            }
        }
    }

    val sectorTheme = remember(mode, missionId, hud.wave) {
        val activeId = if (mode == GameMode.BOSS_RUSH) ((hud.wave - 1) % 10) + 1 else missionId
        MissionCatalog.byId(activeId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(engine) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (size.width > 0 && size.height > 0) {
                            engine.movePlayerBy(
                                dxNorm = dragAmount.x / size.width.toFloat(),
                                dyNorm = dragAmount.y / size.height.toFloat()
                            )
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            val w = size.width
            val h = size.height
            val minDim = min(w, h)
            val shakeX = if (engine.screenShake > 0f) (Random.nextFloat() - 0.5f) * w * engine.screenShake else 0f
            val shakeY = if (engine.screenShake > 0f) (Random.nextFloat() - 0.5f) * h * engine.screenShake else 0f

            val skyTop = Color(sectorTheme.skyTopHex)
            val skyBottom = Color(sectorTheme.skyBottomHex)
            val horizonGlow = Color(sectorTheme.horizonHex)

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(skyTop, skyBottom)
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(horizonGlow, horizonGlow.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 1.18f),
                    radius = w * 0.95f
                ),
                radius = w * 0.95f,
                center = Offset(w * 0.5f, h * 1.18f)
            )

            for (s in engine.stars) {
                drawCircle(
                    color = Color.White.copy(alpha = s.alpha),
                    radius = s.radius,
                    center = Offset(s.x * w + shakeX * 0.3f, s.y * h + shakeY * 0.3f)
                )
            }

            for (a in engine.asteroids) {
                drawAsteroid(
                    asteroid = a,
                    cx = a.x * w + shakeX * 0.5f,
                    cy = a.y * h + shakeY * 0.5f,
                    r = a.radiusNorm * minDim
                )
            }

            for (item in engine.pickups) {
                drawPickup(
                    item = item,
                    cx = item.x * w + shakeX,
                    cy = item.y * h + shakeY,
                    baseSize = minDim * 0.025f
                )
            }

            val px = engine.playerX * w + shakeX
            val py = engine.playerY * h + shakeY
            val pr = engine.playerRadius * minDim

            // Hyper Mega-Beam continuous vertical laser
            if (engine.hyperBeamRemaining > 0f) {
                val beamW = pr * (1.25f + 0.22f * sin(engine.animTime * 28f))
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x99FF9100),
                            Color(0xEEFFEA00),
                            Color.White,
                            Color(0xEEFFEA00),
                            Color(0x99FF9100),
                            Color.Transparent
                        ),
                        startX = px - beamW,
                        endX = px + beamW
                    ),
                    topLeft = Offset(px - beamW, 0f),
                    size = androidx.compose.ui.geometry.Size(beamW * 2f, py - pr * 0.9f)
                )
            }

            val skinTrim = Color(profile.selectedSkin.trimHex)
            for (b in engine.playerBullets) {
                val bx = b.x * w + shakeX
                val by = b.y * h + shakeY
                when {
                    b.isMissile -> {
                        drawLine(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White, Color(0xFFFF9100), Color.Transparent),
                                startY = by - 26f,
                                endY = by + 26f
                            ),
                            start = Offset(bx, by - 22f),
                            end = Offset(bx, by + 22f),
                            strokeWidth = 9f
                        )
                    }
                    b.isDroneBolt -> {
                        drawLine(
                            color = Color(0xFF00E676),
                            start = Offset(bx, by - 14f),
                            end = Offset(bx, by + 10f),
                            strokeWidth = 4.5f
                        )
                    }
                    b.weaponStyle == HeroWeapon.TRI_RAIL_LANCE -> {
                        drawLine(
                            color = Color(0xFFFFC107),
                            start = Offset(bx, by - 34f),
                            end = Offset(bx, by + 22f),
                            strokeWidth = 8.5f
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(bx, by - 30f),
                            end = Offset(bx, by + 18f),
                            strokeWidth = 3.2f
                        )
                    }
                    b.weaponStyle == HeroWeapon.TESLA_CHAIN_ARC -> {
                        drawCircle(color = Color(0x66E040FB), radius = 12f, center = Offset(bx, by))
                        drawCircle(color = Color(0xFFE040FB), radius = 6.5f, center = Offset(bx, by))
                        drawCircle(color = Color.White, radius = 3f, center = Offset(bx, by))
                    }
                    b.weaponStyle == HeroWeapon.SOLAR_GATLING_BEAM -> {
                        drawLine(
                            color = Color(0xFFFF5722),
                            start = Offset(bx, by - 18f),
                            end = Offset(bx, by + 14f),
                            strokeWidth = 7f
                        )
                        drawCircle(color = Color(0xFFFFEA00), radius = 4.5f, center = Offset(bx, by - 12f))
                    }
                    else -> {
                        drawLine(
                            color = skinTrim,
                            start = Offset(bx, by - 20f),
                            end = Offset(bx, by + 16f),
                            strokeWidth = 6f
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(bx, by - 16f),
                            end = Offset(bx, by + 10f),
                            strokeWidth = 2.5f
                        )
                    }
                }
            }

            // Jagged Chain-Lightning Arcs
            for (arc in engine.lightningArcs) {
                val alpha = (arc.life / arc.maxLife).coerceIn(0f, 1f)
                val x1 = arc.x1 * w + shakeX
                val y1 = arc.y1 * h + shakeY
                val x2 = arc.x2 * w + shakeX
                val y2 = arc.y2 * h + shakeY
                val mx = (x1 + x2) * 0.5f + (Random.nextFloat() - 0.5f) * 28f
                val my = (y1 + y2) * 0.5f + (Random.nextFloat() - 0.5f) * 28f
                val zig = Path().apply {
                    moveTo(x1, y1)
                    lineTo(mx, my)
                    lineTo(x2, y2)
                }
                drawPath(zig, color = Color(arc.colorHex).copy(alpha = alpha), style = Stroke(width = 6f))
                drawPath(zig, color = Color.White.copy(alpha = alpha), style = Stroke(width = 2.5f))
            }

            for (eb in engine.enemyBullets) {
                val ex = eb.x * w + shakeX
                val ey = eb.y * h + shakeY
                val er = eb.radius * minDim
                drawCircle(color = Color(eb.colorHex).copy(alpha = 0.45f), radius = er * 1.8f, center = Offset(ex, ey))
                drawCircle(color = Color.White, radius = er * 0.7f, center = Offset(ex, ey))
            }

            for (e in engine.enemies) {
                drawEnemySprite(
                    enemy = e,
                    cx = e.x * w + shakeX,
                    cy = e.y * h + shakeY,
                    r = e.type.radiusNorm * minDim,
                    animTime = engine.animTime
                )
            }

            if (engine.wingmanActiveRemaining > 0f) {
                drawWingmanDrones(
                    playerCx = px,
                    playerCy = py,
                    shipRadius = pr,
                    animTime = engine.animTime,
                    trimColor = skinTrim
                )
            }

            val invulnFlash = engine.invulnRemaining > 0f && ((engine.invulnRemaining * 16f).toInt() % 2 == 0)
            drawPlayerStarfighter(
                cx = px,
                cy = py,
                radius = pr,
                tilt = engine.playerTilt,
                thrusterPhase = engine.animTime,
                shieldActive = engine.shieldActiveRemaining > 0f,
                invulnFlash = invulnFlash,
                skin = profile.selectedSkin,
                magnetActive = engine.magnetActiveRemaining > 0f
            )

            for (p in engine.particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(p.colorHex).copy(alpha = alpha),
                    radius = p.radius * (0.4f + alpha * 0.6f),
                    center = Offset(p.x * w + shakeX, p.y * h + shakeY)
                )
            }

            for (s in engine.shockwaves) {
                val progress = 1f - (s.life / s.maxLife).coerceIn(0f, 1f)
                val ringRadius = s.maxRadiusNorm * minDim * progress
                val alpha = (1f - progress).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(s.colorHex).copy(alpha = alpha * 0.85f),
                    radius = ringRadius,
                    center = Offset(s.x * w + shakeX, s.y * h + shakeY),
                    style = Stroke(width = 6f * alpha + 1.5f)
                )
            }
        }

        // Floating combat callouts
        for (c in engine.callouts) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = c.text,
                    color = Color(c.colorHex).copy(alpha = (c.life / c.maxLife).coerceIn(0f, 1f)),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = (c.y * 520).dp)
                )
            }
        }

        // Top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(HangarPanel.copy(alpha = 0.85f))
                    .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("SCORE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        if (hud.comboMultiplier > 1) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "x${hud.comboMultiplier}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PlasmaOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text("%,d".format(hud.score), style = MaterialTheme.typography.titleLarge, color = NovaGold)
                    if (hud.comboMultiplier > 1) {
                        LinearProgressIndicator(
                            progress = { hud.comboTimerFraction },
                            modifier = Modifier
                                .width(72.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = PlasmaOrange,
                            trackColor = Color(0x33FFFFFF)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (i in 0 until hud.maxHp) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Hull point",
                            tint = if (i < hud.hp) CrimsonThreat else Color(0x44FFFFFF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (hud.mode == GameMode.MISSION || hud.mode == GameMode.BOSS_RUSH) {
                                "WAVE ${hud.wave}/${hud.totalWaves}"
                            } else {
                                "WAVE ${hud.wave}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanLaser
                        )
                        Text(
                            text = "PODS ${hud.rescued} • +${hud.coinsEarned}C",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldRescue
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            engine.isPaused = !engine.isPaused
                            hud = engine.hudSnapshot()
                        },
                        modifier = Modifier.size(48.dp).testTag("pause_game_button")
                    ) {
                        Icon(
                            imageVector = if (hud.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = "Pause game",
                            tint = TextPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Live Weapon Switcher Chip
                val wColor = Color(hud.activeWeapon.accentHex)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(HangarPanel.copy(alpha = 0.9f))
                        .border(1.2.dp, wColor, RoundedCornerShape(10.dp))
                        .clickable {
                            val next = onCycleWeapon()
                            engine.switchWeapon(next)
                            hud = engine.hudSnapshot()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("switch_weapon_hud_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = wColor, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${hud.activeWeapon.shortLabel} LV${hud.weaponTier} ↻",
                        style = MaterialTheme.typography.labelSmall,
                        color = wColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (hud.hyperBeamRemaining > 0f) {
                    ActiveBuffBadge(
                        label = "HYPER BEAM ${hud.hyperBeamRemaining.toInt()}s",
                        color = NovaGold
                    )
                }
                if (hud.wingmanActiveRemaining > 0f) {
                    ActiveBuffBadge(
                        label = "DRONES ${hud.wingmanActiveRemaining.toInt()}s",
                        color = EmeraldRescue
                    )
                }
                if (hud.magnetActiveRemaining > 0f) {
                    ActiveBuffBadge(
                        label = "MAGNET ${hud.magnetActiveRemaining.toInt()}s",
                        color = Color(0xFFE040FB)
                    )
                }
            }

            if (hud.bossName != null && hud.bossHpFraction != null) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC240812))
                        .border(1.dp, CrimsonThreat, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(hud.bossName ?: "BOSS", style = MaterialTheme.typography.labelLarge, color = CrimsonThreat)
                        Text("${((hud.bossHpFraction ?: 0f) * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { hud.bossHpFraction ?: 0f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = CrimsonThreat,
                        trackColor = Color(0x44FFFFFF)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = hud.waveBannerText != null && !hud.isFinished,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC060D20))
                    .border(1.5.dp, CyanLaser, RoundedCornerShape(14.dp))
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = hud.waveBannerText.orEmpty(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CyanLaser,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TacticalAbilityButton(
                label = "NOVA",
                charge = hud.overdriveCharge,
                accentColor = PlasmaOrange,
                icon = Icons.Default.RocketLaunch,
                testTag = "overdrive_button",
                onClick = { engine.activateOverdrive() }
            )

            TacticalAbilityButton(
                label = if (hud.wingmanActiveRemaining > 0f) "ACTIVE" else "DRONES",
                charge = if (hud.wingmanActiveRemaining > 0f) 1f else hud.droneCallCharge,
                accentColor = EmeraldRescue,
                icon = Icons.Default.ConnectingAirports,
                testTag = "drone_button",
                onClick = { engine.activateDroneSquad() }
            )

            TacticalAbilityButton(
                label = if (hud.shieldActiveRemaining > 0f) "ACTIVE" else "SHIELD",
                charge = if (hud.shieldActiveRemaining > 0f) 1f else hud.shieldCharge,
                accentColor = CyanLaser,
                icon = Icons.Default.Shield,
                testTag = "shield_button",
                onClick = { engine.activateShield() }
            )
        }

        if (hud.isPaused && !hud.isFinished) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xBB030714)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(0.86f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(HangarPanel)
                        .border(1.5.dp, CyanLaser, RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("FLIGHT PAUSED", style = MaterialTheme.typography.headlineMedium, color = CyanLaser)
                    Text("Score: %,d • Wave %d".format(hud.score, hud.wave), style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                    Button(
                        onClick = {
                            engine.isPaused = false
                            hud = engine.hudSnapshot()
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = SpaceVoid)
                    ) {
                        Text("RESUME FLIGHT", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onExitToMenu,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("abort_mission_button")
                    ) {
                        Text("RETURN TO HANGAR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }
            }
        }

        if (hud.isFinished) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xCC030714)),
                contentAlignment = Alignment.Center
            ) {
                val accent = if (hud.victory) EmeraldRescue else PlasmaOrange
                Column(
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .fillMaxWidth(0.88f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(HangarPanelElevated)
                        .border(2.dp, accent, RoundedCornerShape(22.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (hud.victory) "MISSION ACCOMPLISHED" else "LAST FLIGHT ENDED",
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (hud.victory) "Sector secured and crew extracted!" else "Starfighter hull breached. Regroup at Hangar!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SpaceVoid.copy(alpha = 0.7f))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        DebriefStat("SCORE", "%,d".format(hud.score), NovaGold)
                        DebriefStat("KILLS", "${hud.kills}", PlasmaOrange)
                        DebriefStat("RESCUED", "${hud.rescued}", EmeraldRescue)
                        DebriefStat("COINS", "+${hud.coinsEarned}", CyanLaser)
                    }

                    Button(
                        onClick = { runGeneration++ },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("retry_flight_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = SpaceVoid)
                    ) {
                        Text("FLY AGAIN", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onExitToMenu,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("debrief_hangar_button")
                    ) {
                        Text("RETURN TO HANGAR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveBuffBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(HangarPanel.copy(alpha = 0.9f))
            .border(1.dp, color.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TacticalAbilityButton(
    label: String,
    charge: Float,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val isReady = charge >= 0.999f
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(if (isReady) accentColor.copy(alpha = 0.28f) else HangarPanel.copy(alpha = 0.8f))
                .border(
                    width = if (isReady) 2.5.dp else 1.5.dp,
                    color = if (isReady) accentColor else accentColor.copy(alpha = 0.4f),
                    shape = CircleShape
                )
                .clickable(enabled = isReady, onClick = onClick)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isReady) Color.White else TextSecondary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (isReady) label else "${(charge * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isReady) accentColor else TextSecondary,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun DebriefStat(title: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Suppress("DEPRECATION")
private fun triggerImpactVibration(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator?.vibrate(
                VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator?.vibrate(45L)
            }
        }
    } catch (_: Throwable) {
    }
}
