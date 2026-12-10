package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.ShipSkin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object GameSprites {

    fun DrawScope.drawAsteroid(
        asteroid: AsteroidProp,
        cx: Float,
        cy: Float,
        r: Float
    ) {
        val vertices = 7
        val path = Path().apply {
            for (i in 0 until vertices) {
                val theta = asteroid.angle + (i.toFloat() / vertices) * 2f * PI.toFloat()
                val jag = if (i % 2 == 0) 1.0f else 0.78f
                val px = cx + cos(theta) * r * jag
                val py = cy + sin(theta) * r * jag
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        if (asteroid.isCrystalHazard) {
            drawPath(path, color = Color(0xFF1A2952))
            drawPath(path, color = Color(0xFF00E5FF).copy(alpha = 0.85f), style = Stroke(width = 2.6f))
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.65f),
                radius = r * 0.28f,
                center = Offset(cx, cy)
            )
        } else {
            drawPath(
                path,
                color = Color(asteroid.shade, asteroid.shade * 1.04f, asteroid.shade * 1.24f, 0.52f)
            )
        }
    }

    fun DrawScope.drawWingmanDrones(
        playerCx: Float,
        playerCy: Float,
        shipRadius: Float,
        animTime: Float,
        trimColor: Color
    ) {
        val hoverOffset = sin(animTime * 9f) * shipRadius * 0.16f
        val leftX = playerCx - shipRadius * 2.15f
        val rightX = playerCx + shipRadius * 2.15f
        val dy = playerCy + shipRadius * 0.28f + hoverOffset
        val dr = shipRadius * 0.42f

        listOf(leftX, rightX).forEach { dx ->
            val dronePath = Path().apply {
                moveTo(dx, dy - dr)
                lineTo(dx + dr * 0.9f, dy + dr * 0.6f)
                lineTo(dx, dy + dr * 0.25f)
                lineTo(dx - dr * 0.9f, dy + dr * 0.6f)
                close()
            }
            drawPath(dronePath, color = Color(0xFF142A4E))
            drawPath(dronePath, color = Color(0xFF00E676), style = Stroke(width = 2.2f))
            drawCircle(color = trimColor, radius = dr * 0.26f, center = Offset(dx, dy))
        }
    }

    fun DrawScope.drawPlayerStarfighter(
        cx: Float,
        cy: Float,
        radius: Float,
        tilt: Float,
        thrusterPhase: Float,
        shieldActive: Boolean,
        invulnFlash: Boolean,
        skin: ShipSkin = ShipSkin.COBALT_VIPER,
        magnetActive: Boolean = false
    ) {
        if (invulnFlash) return

        val primaryColor = Color(skin.primaryHex)
        val trimColor = Color(skin.trimHex)
        val glowColor = Color(skin.glowHex)

        if (magnetActive) {
            val magPulse = 1.62f + 0.16f * sin(thrusterPhase * 12f)
            drawCircle(
                color = Color(0xFFE040FB).copy(alpha = 0.22f),
                radius = radius * magPulse,
                center = Offset(cx, cy),
                style = Stroke(width = 3f)
            )
        }

        val wingW = radius * (1.28f - kotlin.math.abs(tilt) * 0.16f)
        val noseY = cy - radius * 1.18f
        val tailY = cy + radius * 0.96f

        val flameLen = radius * (0.78f + 0.28f * sin(thrusterPhase * 18f))
        val leftEngineX = cx - radius * 0.34f
        val rightEngineX = cx + radius * 0.34f
        listOf(leftEngineX, rightEngineX, cx).forEachIndexed { idx, ex ->
            val len = if (idx == 2) flameLen * 1.28f else flameLen
            val w = if (idx == 2) radius * 0.16f else radius * 0.11f
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White, trimColor, Color.Transparent),
                    startY = tailY - radius * 0.1f,
                    endY = tailY + len
                ),
                topLeft = Offset(ex - w, tailY - radius * 0.12f),
                size = Size(w * 2f, len)
            )
        }

        val wingPath = Path().apply {
            moveTo(cx, noseY + radius * 0.35f)
            lineTo(cx + wingW, cy + radius * 0.45f)
            lineTo(cx + wingW * 0.78f, tailY - radius * 0.1f)
            lineTo(cx + radius * 0.26f, tailY - radius * 0.22f)
            lineTo(cx, tailY)
            lineTo(cx - radius * 0.26f, tailY - radius * 0.22f)
            lineTo(cx - wingW * 0.78f, tailY - radius * 0.1f)
            lineTo(cx - wingW, cy + radius * 0.45f)
            close()
        }
        drawPath(
            path = wingPath,
            brush = Brush.linearGradient(
                colors = listOf(primaryColor, Color(0xFF1A2D54), Color(0xFF0E1B38)),
                start = Offset(cx - wingW, cy),
                end = Offset(cx + wingW, tailY)
            )
        )
        drawPath(
            path = wingPath,
            color = trimColor.copy(alpha = 0.78f),
            style = Stroke(width = 2.4f)
        )

        val hullPath = Path().apply {
            moveTo(cx, noseY)
            lineTo(cx + radius * 0.38f, cy + radius * 0.15f)
            lineTo(cx + radius * 0.28f, tailY - radius * 0.12f)
            lineTo(cx - radius * 0.28f, tailY - radius * 0.12f)
            lineTo(cx - radius * 0.38f, cy + radius * 0.15f)
            close()
        }
        drawPath(
            path = hullPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFF0F8FF), primaryColor, Color(0xFF1E3256)),
                startY = noseY,
                endY = tailY
            )
        )

        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(glowColor, Color(0xFF0066CC)),
                startY = cy - radius * 0.48f,
                endY = cy + radius * 0.12f
            ),
            topLeft = Offset(cx - radius * 0.13f, cy - radius * 0.45f),
            size = Size(radius * 0.26f, radius * 0.56f)
        )

        drawCircle(
            color = trimColor,
            radius = radius * 0.09f,
            center = Offset(cx - wingW * 0.72f, cy + radius * 0.12f)
        )
        drawCircle(
            color = trimColor,
            radius = radius * 0.09f,
            center = Offset(cx + wingW * 0.72f, cy + radius * 0.12f)
        )

        if (shieldActive) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        trimColor.copy(alpha = 0.22f),
                        glowColor.copy(alpha = 0.68f)
                    ),
                    center = Offset(cx, cy),
                    radius = radius * 1.48f
                ),
                radius = radius * 1.48f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = trimColor,
                radius = radius * 1.48f,
                center = Offset(cx, cy),
                style = Stroke(width = 3.2f)
            )
        }
    }

    fun DrawScope.drawEnemySprite(
        enemy: EnemyShip,
        cx: Float,
        cy: Float,
        r: Float,
        animTime: Float
    ) {
        val isFlashing = enemy.hitFlashTimer > 0f
        when (enemy.type) {
            EnemyType.SCOUT_DRONE -> {
                val primary = if (isFlashing) Color.White else Color(0xFF8E24AA)
                val accent = Color(0xFF00E5FF)
                val body = Path().apply {
                    moveTo(cx, cy + r)
                    lineTo(cx + r * 0.95f, cy - r * 0.35f)
                    lineTo(cx + r * 0.42f, cy - r * 0.95f)
                    lineTo(cx, cy - r * 0.45f)
                    lineTo(cx - r * 0.42f, cy - r * 0.95f)
                    lineTo(cx - r * 0.95f, cy - r * 0.35f)
                    close()
                }
                drawPath(body, color = primary)
                drawPath(body, color = accent, style = Stroke(width = 2f))
                drawCircle(color = Color(0xFFFF2A55), radius = r * 0.24f, center = Offset(cx, cy))
            }

            EnemyType.STINGER_WASP -> {
                val primary = if (isFlashing) Color.White else Color(0xFFD81B60)
                val flap = 1f + 0.12f * sin(animTime * 16f + enemy.id)
                val body = Path().apply {
                    moveTo(cx, cy + r * 1.05f)
                    lineTo(cx + r * 0.35f, cy)
                    lineTo(cx + r * 1.1f * flap, cy - r * 0.45f)
                    lineTo(cx + r * 0.55f, cy - r * 0.9f)
                    lineTo(cx, cy - r * 0.55f)
                    lineTo(cx - r * 0.55f, cy - r * 0.9f)
                    lineTo(cx - r * 1.1f * flap, cy - r * 0.45f)
                    lineTo(cx - r * 0.35f, cy)
                    close()
                }
                drawPath(body, color = primary)
                drawPath(body, color = Color(0xFFFF9100), style = Stroke(width = 2.2f))
                drawCircle(color = Color(0xFFFFEA00), radius = r * 0.22f, center = Offset(cx, cy - r * 0.1f))
            }

            EnemyType.IRON_BEETLE -> {
                val primary = if (isFlashing) Color.White else Color(0xFF2E7D32)
                drawOval(
                    color = primary,
                    topLeft = Offset(cx - r * 0.95f, cy - r * 0.8f),
                    size = Size(r * 1.9f, r * 1.6f)
                )
                drawOval(
                    color = Color(0xFFFFC107),
                    topLeft = Offset(cx - r * 0.95f, cy - r * 0.8f),
                    size = Size(r * 1.9f, r * 1.6f),
                    style = Stroke(width = 2.8f)
                )
                drawLine(
                    color = Color(0xFFFFC107),
                    start = Offset(cx - r * 0.4f, cy + r * 0.65f),
                    end = Offset(cx - r * 0.65f, cy + r * 1.1f),
                    strokeWidth = 4f
                )
                drawLine(
                    color = Color(0xFFFFC107),
                    start = Offset(cx + r * 0.4f, cy + r * 0.65f),
                    end = Offset(cx + r * 0.65f, cy + r * 1.1f),
                    strokeWidth = 4f
                )
                drawCircle(color = Color(0xFF00E676), radius = r * 0.28f, center = Offset(cx, cy))
            }

            EnemyType.RIFT_PHANTOM -> {
                val primary = if (isFlashing) Color.White else Color(0xFF6200EA)
                val diamond = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.95f, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r * 0.95f, cy)
                    close()
                }
                drawPath(diamond, color = primary)
                drawPath(diamond, color = Color(0xFFE040FB), style = Stroke(width = 2.4f))
                drawCircle(color = Color(0xFF00E5FF), radius = r * 0.28f, center = Offset(cx, cy))
            }

            EnemyType.CARRIER_POD -> {
                val primary = if (isFlashing) Color.White else Color(0xFF0277BD)
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(cx - r * 0.9f, cy - r * 0.7f),
                    size = Size(r * 1.8f, r * 1.4f),
                    cornerRadius = CornerRadius(r * 0.35f, r * 0.35f)
                )
                drawRoundRect(
                    color = Color(0xFF00E676),
                    topLeft = Offset(cx - r * 0.9f, cy - r * 0.7f),
                    size = Size(r * 1.8f, r * 1.4f),
                    cornerRadius = CornerRadius(r * 0.35f, r * 0.35f),
                    style = Stroke(width = 2.6f)
                )
                val pulse = 0.28f + 0.07f * sin(animTime * 8f)
                drawCircle(color = Color(0xFF00E676), radius = r * pulse, center = Offset(cx, cy))
            }

            EnemyType.VOID_INTERCEPTOR -> {
                val primary = if (isFlashing) Color.White else Color(0xFF4A148C)
                val blade = Path().apply {
                    moveTo(cx, cy + r * 1.12f)
                    lineTo(cx + r * 0.42f, cy + r * 0.15f)
                    lineTo(cx + r * 1.15f, cy - r * 0.85f)
                    lineTo(cx + r * 0.35f, cy - r * 0.45f)
                    lineTo(cx, cy - r * 0.9f)
                    lineTo(cx - r * 0.35f, cy - r * 0.45f)
                    lineTo(cx - r * 1.15f, cy - r * 0.85f)
                    lineTo(cx - r * 0.42f, cy + r * 0.15f)
                    close()
                }
                drawPath(blade, color = primary)
                drawPath(blade, color = Color(0xFFE040FB), style = Stroke(width = 2.6f))
                drawCircle(color = Color(0xFFFFC107), radius = r * 0.25f, center = Offset(cx, cy))
            }

            EnemyType.SOLAR_CRUISER -> {
                val primary = if (isFlashing) Color.White else Color(0xFFB71C1C)
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(cx - r * 1.05f, cy - r * 0.65f),
                    size = Size(r * 2.1f, r * 1.3f),
                    cornerRadius = CornerRadius(r * 0.28f, r * 0.28f)
                )
                drawRoundRect(
                    color = Color(0xFFFFAB00),
                    topLeft = Offset(cx - r * 1.05f, cy - r * 0.65f),
                    size = Size(r * 2.1f, r * 1.3f),
                    cornerRadius = CornerRadius(r * 0.28f, r * 0.28f),
                    style = Stroke(width = 3f)
                )
                drawCircle(color = Color(0xFFFFEA00), radius = r * 0.22f, center = Offset(cx - r * 0.55f, cy + r * 0.25f))
                drawCircle(color = Color(0xFFFFEA00), radius = r * 0.22f, center = Offset(cx + r * 0.55f, cy + r * 0.25f))
                drawCircle(color = Color.White, radius = r * 0.22f, center = Offset(cx, cy - r * 0.15f))
            }

            EnemyType.MOTHERSHIP_BOSS -> {
                val enraged = enemy.hp < enemy.maxHp * 0.5f
                val hull = when {
                    isFlashing -> Color.White
                    enraged -> Color(0xFF3A0C16)
                    else -> Color(0xFF1D0D1F)
                }
                val border = if (enraged) Color(0xFFFF9100) else Color(0xFFFF2A55)
                val bossPath = Path().apply {
                    moveTo(cx, cy - r * 0.9f)
                    lineTo(cx + r * 0.45f, cy - r * 0.5f)
                    lineTo(cx + r * 1.15f, cy - r * 0.2f)
                    lineTo(cx + r * 0.85f, cy + r * 0.5f)
                    lineTo(cx + r * 0.35f, cy + r * 0.85f)
                    lineTo(cx, cy + r * 0.6f)
                    lineTo(cx - r * 0.35f, cy + r * 0.85f)
                    lineTo(cx - r * 0.85f, cy + r * 0.5f)
                    lineTo(cx - r * 1.15f, cy - r * 0.2f)
                    lineTo(cx - r * 0.45f, cy - r * 0.5f)
                    close()
                }
                drawPath(bossPath, color = hull)
                drawPath(bossPath, color = border, style = Stroke(width = if (enraged) 4.5f else 3.5f))

                // Twin wing turret emitters
                drawCircle(color = Color(0xFFFFAB00), radius = r * 0.14f, center = Offset(cx - r * 0.82f, cy + r * 0.12f))
                drawCircle(color = Color(0xFFFFAB00), radius = r * 0.14f, center = Offset(cx + r * 0.82f, cy + r * 0.12f))

                drawLine(
                    color = border,
                    start = Offset(cx - r * 0.45f, cy - r * 0.28f),
                    end = Offset(cx - r * 0.16f, cy - r * 0.12f),
                    strokeWidth = 5f
                )
                drawLine(
                    color = border,
                    start = Offset(cx + r * 0.45f, cy - r * 0.28f),
                    end = Offset(cx + r * 0.16f, cy - r * 0.12f),
                    strokeWidth = 5f
                )

                val corePulse = r * (0.28f + 0.08f * sin(animTime * (if (enraged) 14f else 9f)))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, border, Color.Transparent),
                        center = Offset(cx, cy + r * 0.1f),
                        radius = corePulse * 2.2f
                    ),
                    radius = corePulse * 2.2f,
                    center = Offset(cx, cy + r * 0.1f)
                )
            }
        }

        if (enemy.type != EnemyType.MOTHERSHIP_BOSS && enemy.hp < enemy.maxHp) {
            val barW = r * 1.5f
            val barH = 5f
            val left = cx - barW / 2f
            val top = cy - r - 10f
            drawRect(color = Color(0x99000000), topLeft = Offset(left, top), size = Size(barW, barH))
            val pct = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)
            drawRect(color = Color(0xFFFF5722), topLeft = Offset(left, top), size = Size(barW * pct, barH))
        }
    }

    fun DrawScope.drawPickup(item: PickupItem, cx: Float, cy: Float, baseSize: Float) {
        val pulseScale = 1f + 0.12f * sin(item.pulse * 7f)
        val r = baseSize * pulseScale
        when (item.type) {
            PickupType.COIN -> {
                drawCircle(color = Color(0x55FFC107), radius = r * 1.45f, center = Offset(cx, cy))
                drawCircle(color = Color(0xFFFFC107), radius = r, center = Offset(cx, cy))
                drawCircle(color = Color(0xFFFFF59D), radius = r * 0.5f, center = Offset(cx, cy))
            }
            PickupType.RESCUE_POD -> {
                drawCircle(color = Color(0x4400E676), radius = r * 1.75f, center = Offset(cx, cy))
                drawRoundRect(
                    color = Color(0xFF00E676),
                    topLeft = Offset(cx - r * 0.75f, cy - r),
                    size = Size(r * 1.5f, r * 2f),
                    cornerRadius = CornerRadius(r * 0.6f, r * 0.6f)
                )
                drawCircle(color = Color.White, radius = r * 0.42f, center = Offset(cx, cy - r * 0.25f))
                drawLine(
                    color = Color(0xFF042214),
                    start = Offset(cx - r * 0.3f, cy + r * 0.4f),
                    end = Offset(cx + r * 0.3f, cy + r * 0.4f),
                    strokeWidth = 3f
                )
            }
            PickupType.WEAPON_BOOST -> {
                drawCircle(color = Color(0x4400E5FF), radius = r * 1.6f, center = Offset(cx, cy))
                val hex = Path().apply {
                    for (i in 0 until 6) {
                        val a = (PI / 3.0) * i
                        val px = cx + (r * cos(a)).toFloat()
                        val py = cy + (r * sin(a)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(hex, color = Color(0xFF00E5FF))
                drawPath(hex, color = Color.White, style = Stroke(width = 2.5f))
            }
            PickupType.REPAIR_HULL -> {
                drawCircle(color = Color(0x44FF2A55), radius = r * 1.55f, center = Offset(cx, cy))
                drawCircle(color = Color(0xFFFF2A55), radius = r, center = Offset(cx, cy))
                drawRect(
                    color = Color.White,
                    topLeft = Offset(cx - r * 0.55f, cy - r * 0.16f),
                    size = Size(r * 1.1f, r * 0.32f)
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(cx - r * 0.16f, cy - r * 0.55f),
                    size = Size(r * 0.32f, r * 1.1f)
                )
            }
            PickupType.MAGNET_PULSE -> {
                drawCircle(color = Color(0x55E040FB), radius = r * 1.65f, center = Offset(cx, cy))
                drawCircle(color = Color(0xFFE040FB), radius = r, center = Offset(cx, cy), style = Stroke(width = 4f))
                drawCircle(color = Color.White, radius = r * 0.35f, center = Offset(cx, cy))
            }
            PickupType.WINGMAN_DRONE -> {
                drawCircle(color = Color(0x4400E676), radius = r * 1.65f, center = Offset(cx, cy))
                val tri = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.9f, cy + r * 0.7f)
                    lineTo(cx - r * 0.9f, cy + r * 0.7f)
                    close()
                }
                drawPath(tri, color = Color(0xFF00E676))
                drawPath(tri, color = Color.White, style = Stroke(width = 2.2f))
            }
            PickupType.HYPER_BEAM_CORE -> {
                drawCircle(color = Color(0x66FF9100), radius = r * 1.85f, center = Offset(cx, cy))
                drawCircle(color = Color(0xFFFF5722), radius = r * 1.05f, center = Offset(cx, cy))
                drawCircle(color = Color(0xFFFFEA00), radius = r * 0.58f, center = Offset(cx, cy))
                drawCircle(color = Color.White, radius = r * 0.25f, center = Offset(cx, cy))
            }
        }
    }
}
