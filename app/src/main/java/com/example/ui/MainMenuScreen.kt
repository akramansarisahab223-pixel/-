package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ConnectingAirports
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameMode
import com.example.data.MissionCatalog
import com.example.data.PilotProfile
import com.example.data.ShipSkin
import com.example.data.SpinReward
import com.example.game.GameSprites.drawPlayerStarfighter
import com.example.game.GameSprites.drawWingmanDrones
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EmeraldRescue
import com.example.ui.theme.HangarPanel
import com.example.ui.theme.HangarPanelElevated
import com.example.ui.theme.NovaGold
import com.example.ui.theme.PlasmaOrange
import com.example.ui.theme.ShieldBlue
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MainMenuScreen(
    profile: PilotProfile,
    selectedMissionId: Int,
    lastSpinReward: SpinReward?,
    onSelectMission: (Int) -> Unit,
    onPlayMission: (GameMode, Int) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onClaimDailyReward: () -> Unit,
    onSpinQuantumWheel: () -> Unit,
    onClearSpinReward: () -> Unit,
    onCycleWeapon: () -> Unit
) {
    var showDailyDialog by remember { mutableStateOf(false) }
    var showSpinDialog by remember { mutableStateOf(false) }
    val currentMission = remember(selectedMissionId) { MissionCatalog.byId(selectedMissionId) }
    val nowMs = System.currentTimeMillis()
    val dailyReady = profile.lastDailyClaimMs == 0L || (nowMs - profile.lastDailyClaimMs) >= 20L * 60L * 60L * 1000L
    val freeSpinReady = profile.lastFreeSpinMs == 0L || (nowMs - profile.lastFreeSpinMs) >= 4L * 60L * 60L * 1000L

    val infinite = rememberInfiniteTransition(label = "hangar_pulse")
    val thrusterPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Restart),
        label = "thruster"
    )

    Box(modifier = Modifier.fillMaxSize().background(SpaceVoid)) {
        // Updated High-Detail Cosmic Orbital Nebula Backdrop
        Image(
            painter = painterResource(id = R.drawable.img_hangar_hero_nebula_1796833392528),
            contentDescription = "Cosmic orbital station nebula backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xBC040814),
                            Color(0x4F040814),
                            Color(0xCE040814)
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
        ) {
            val isWide = maxWidth >= 700.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                TopCommandHeader(
                    profile = profile,
                    dailyReady = dailyReady,
                    freeSpinReady = freeSpinReady,
                    onAchievements = { onNavigate(AppScreen.ACHIEVEMENTS) },
                    onLeaderboard = { onNavigate(AppScreen.LEADERBOARD) },
                    onCodex = { onNavigate(AppScreen.CODEX) },
                    onDailyReward = { showDailyDialog = true },
                    onSettings = { onNavigate(AppScreen.SETTINGS) }
                )

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.05f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TitleEmblemBlock(bestScore = profile.bestScore)
                            Spacer(Modifier.height(4.dp))
                            MenuButtonStack(
                                freeSpinReady = freeSpinReady,
                                onPlay = { onPlayMission(GameMode.MISSION, selectedMissionId) },
                                onMissions = { onNavigate(AppScreen.MISSIONS) },
                                onEndless = { onPlayMission(GameMode.ENDLESS, 0) },
                                onBossRush = { onPlayMission(GameMode.BOSS_RUSH, 1) },
                                onLuckySpin = {
                                    onClearSpinReward()
                                    showSpinDialog = true
                                },
                                onUpgrade = { onNavigate(AppScreen.UPGRADES) },
                                onStore = { onNavigate(AppScreen.STORE) }
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StarfighterHangarStage(
                                thrusterPhase = thrusterPhase,
                                selectedSkin = profile.selectedSkin,
                                showDrones = profile.droneLevel > 1L,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            SpecialEventBannerCard(
                                onStartEvent = { onPlayMission(GameMode.SPECIAL_EVENT, 3) }
                            )
                            V2ArenaLaunchCard(
                                onLaunchV2 = { onPlayMission(GameMode.MISSION, 7) }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        TitleEmblemBlock(bestScore = profile.bestScore)

                        StarfighterHangarStage(
                            thrusterPhase = thrusterPhase,
                            selectedSkin = profile.selectedSkin,
                            showDrones = profile.droneLevel > 1L,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(118.dp)
                        )

                        MenuButtonStack(
                            freeSpinReady = freeSpinReady,
                            onPlay = { onPlayMission(GameMode.MISSION, selectedMissionId) },
                            onMissions = { onNavigate(AppScreen.MISSIONS) },
                            onEndless = { onPlayMission(GameMode.ENDLESS, 0) },
                            onBossRush = { onPlayMission(GameMode.BOSS_RUSH, 1) },
                            onLuckySpin = {
                                onClearSpinReward()
                                showSpinDialog = true
                            },
                            onUpgrade = { onNavigate(AppScreen.UPGRADES) },
                            onStore = { onNavigate(AppScreen.STORE) }
                        )

                        SpecialEventBannerCard(
                            onStartEvent = { onPlayMission(GameMode.SPECIAL_EVENT, 3) }
                        )
                        V2ArenaLaunchCard(
                            onLaunchV2 = { onPlayMission(GameMode.MISSION, 7) }
                        )
                    }
                }

                BottomTacticalHud(
                    profile = profile,
                    missionName = "${currentMission.codeName}: ${currentMission.sectorName}",
                    canPrev = selectedMissionId > 1,
                    canNext = selectedMissionId < 10,
                    onPrevMission = { onSelectMission(selectedMissionId - 1) },
                    onNextMission = { onSelectMission(selectedMissionId + 1) },
                    onCycleWeapon = onCycleWeapon
                )
            }
        }
    }

    if (showDailyDialog) {
        val streakDay = (profile.dailyClaimCount % 7L) + 1L
        val rewardCoins = 500L * streakDay
        val rewardDiamonds = 15L + streakDay * 5L
        AlertDialog(
            onDismissRequest = { showDailyDialog = false },
            containerColor = HangarPanelElevated,
            title = {
                Text("DAILY SUPPLY DROP • DAY $streakDay", style = MaterialTheme.typography.titleLarge, color = NovaGold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (dailyReady) {
                            "Fleet Command authorized an orbital resupply for your starfighter."
                        } else {
                            "Today's orbital drop has already been claimed. Return after 20 hours for Day $streakDay."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "+%,d Gold Coins  •  +$rewardDiamonds Diamonds".format(rewardCoins),
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanLaser
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDailyDialog = false
                        if (dailyReady) onClaimDailyReward()
                    },
                    enabled = dailyReady,
                    colors = ButtonDefaults.buttonColors(containerColor = NovaGold, contentColor = SpaceVoid)
                ) {
                    Text(if (dailyReady) "CLAIM DROP" else "CLAIMED", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDailyDialog = false }) {
                    Text("CLOSE", color = TextSecondary)
                }
            }
        )
    }

    if (showSpinDialog) {
        AlertDialog(
            onDismissRequest = { showSpinDialog = false },
            containerColor = HangarPanelElevated,
            title = {
                Text("QUANTUM LUCKY SPIN", style = MaterialTheme.typography.titleLarge, color = CyanLaser)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Spin the offline Quantum Reactor for Gold Coins, Diamonds, or the 2,500C + 35D Jackpot!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    if (lastSpinReward != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xCC061A2E))
                                .border(1.5.dp, NovaGold, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "WON: ${lastSpinReward.label}",
                                style = MaterialTheme.typography.titleMedium,
                                color = NovaGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = if (freeSpinReady) "FREE SPIN AVAILABLE NOW!" else "Cost: 250 Gold Coins (Free spin every 4h)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (freeSpinReady) EmeraldRescue else TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onSpinQuantumWheel,
                    enabled = freeSpinReady || profile.coins >= 250L,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldRescue, contentColor = SpaceVoid),
                    modifier = Modifier.testTag("confirm_quantum_spin_button")
                ) {
                    Text(if (freeSpinReady) "FREE SPIN" else "SPIN (250C)", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSpinDialog = false }) {
                    Text("CLOSE", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun TopCommandHeader(
    profile: PilotProfile,
    dailyReady: Boolean,
    freeSpinReady: Boolean,
    onAchievements: () -> Unit,
    onLeaderboard: () -> Unit,
    onCodex: () -> Unit,
    onDailyReward: () -> Unit,
    onSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HangarPanel.copy(alpha = 0.85f))
                    .border(1.dp, CyanLaser.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hangar_pilot_ace_1796833392531),
                    contentDescription = "Ace pilot avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, CyanLaser, RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.callsign.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Lv. ${profile.level}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanLaser
                        )
                        Spacer(Modifier.width(6.dp))
                        val xpProgress = (profile.xp.toFloat() / profile.nextLevelXp.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { xpProgress },
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = CyanLaser,
                            trackColor = Color(0x44FFFFFF)
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CurrencyPill(
                    icon = Icons.Default.MonetizationOn,
                    value = "%,d".format(profile.coins),
                    tint = NovaGold
                )
                CurrencyPill(
                    icon = Icons.Default.Diamond,
                    value = "%,d".format(profile.diamonds),
                    tint = CyanLaser
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderIconTile(
                icon = Icons.Default.EmojiEvents,
                label = "MEDALS",
                tint = NovaGold,
                testTag = "nav_achievements_button",
                onClick = onAchievements
            )
            HeaderIconTile(
                icon = Icons.Default.Leaderboard,
                label = "RANKS",
                tint = CyanLaser,
                testTag = "nav_leaderboard_button",
                onClick = onLeaderboard
            )
            HeaderIconTile(
                icon = Icons.Default.MenuBook,
                label = "CODEX",
                tint = PlasmaOrange,
                testTag = "nav_codex_button",
                onClick = onCodex
            )
            HeaderIconTile(
                icon = Icons.Default.CardGiftcard,
                label = "DAILY",
                tint = if (dailyReady || freeSpinReady) EmeraldRescue else TextSecondary,
                badge = dailyReady,
                testTag = "nav_daily_button",
                onClick = onDailyReward
            )
            HeaderIconTile(
                icon = Icons.Default.Settings,
                label = "SETUP",
                tint = TextPrimary,
                testTag = "nav_settings_button",
                onClick = onSettings
            )
        }
    }
}

@Composable
private fun CurrencyPill(icon: ImageVector, value: String, tint: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(HangarPanel.copy(alpha = 0.88f))
            .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    }
}

@Composable
private fun HeaderIconTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    badge: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(HangarPanel.copy(alpha = 0.8f))
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontSize = 9.sp)
        }
        if (badge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(CrimsonThreat)
            )
        }
    }
}

@Composable
private fun TitleEmblemBlock(bestScore: Long) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "SKY RESCUE",
                style = MaterialTheme.typography.displayLarge,
                color = CyanGlow
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(PlasmaOrange)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text("V2.0", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = "LAST FLIGHT",
            style = MaterialTheme.typography.headlineLarge,
            color = PlasmaOrange
        )
        Text(
            text = "Save the Sky... Save Humanity...",
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = TextSecondary
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xAA1F1604))
                .border(1.dp, NovaGold.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = NovaGold, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "BEST SCORE: %,d".format(bestScore),
                style = MaterialTheme.typography.labelMedium,
                color = NovaGold
            )
        }
    }
}

@Composable
private fun StarfighterHangarStage(
    thrusterPhase: Float,
    selectedSkin: ShipSkin,
    showDrones: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_v2_hangar_bay_1796905454151),
            contentDescription = "Orbital hangar bay",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66040814))
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.48f
            val r = (minOf(size.width, size.height) * 0.28f).coerceIn(28f, 68f)
            if (showDrones) {
                drawWingmanDrones(
                    playerCx = cx,
                    playerCy = cy,
                    shipRadius = r,
                    animTime = thrusterPhase,
                    trimColor = Color(selectedSkin.trimHex)
                )
            }
            drawPlayerStarfighter(
                cx = cx,
                cy = cy,
                radius = r,
                tilt = 0f,
                thrusterPhase = thrusterPhase,
                shieldActive = true,
                invulnFlash = false,
                skin = selectedSkin
            )
        }
    }
}

@Composable
private fun MenuButtonStack(
    freeSpinReady: Boolean,
    onPlay: () -> Unit,
    onMissions: () -> Unit,
    onEndless: () -> Unit,
    onBossRush: () -> Unit,
    onLuckySpin: () -> Unit,
    onUpgrade: () -> Unit,
    onStore: () -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onPlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("play_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CyanLaser,
                contentColor = SpaceVoid
            )
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(8.dp))
            Text("PLAY LAUNCH", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciFiMenuTile(
                title = "MISSION MODE",
                icon = Icons.Default.GpsFixed,
                accent = CyanLaser,
                testTag = "mission_mode_button",
                modifier = Modifier.weight(1f),
                onClick = onMissions
            )
            SciFiMenuTile(
                title = "ENDLESS MODE",
                icon = Icons.Default.AllInclusive,
                accent = PlasmaOrange,
                testTag = "endless_mode_button",
                modifier = Modifier.weight(1f),
                onClick = onEndless
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciFiMenuTile(
                title = "BOSS RUSH",
                icon = Icons.Default.Whatshot,
                accent = CrimsonThreat,
                testTag = "boss_rush_button",
                modifier = Modifier.weight(1f),
                onClick = onBossRush
            )
            SciFiMenuTile(
                title = if (freeSpinReady) "FREE SPIN!" else "LUCKY SPIN",
                icon = Icons.Default.AutoAwesome,
                accent = EmeraldRescue,
                testTag = "lucky_spin_button",
                modifier = Modifier.weight(1f),
                onClick = onLuckySpin
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SciFiMenuTile(
                title = "UPGRADE",
                icon = Icons.Default.Build,
                accent = ShieldBlue,
                testTag = "upgrade_button",
                modifier = Modifier.weight(1f),
                onClick = onUpgrade
            )
            SciFiMenuTile(
                title = "SUPPLY STORE",
                icon = Icons.Default.ShoppingCart,
                accent = NovaGold,
                testTag = "store_button",
                modifier = Modifier.weight(1f),
                onClick = onStore
            )
        }
    }
}

@Composable
private fun SciFiMenuTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(HangarPanel.copy(alpha = 0.88f))
            .border(1.2.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SpecialEventBannerCard(onStartEvent: () -> Unit) {
    Box(
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.4.dp, CrimsonThreat.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .clickable(onClick = onStartEvent)
            .testTag("special_event_button")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_event_blitz_banner_1796833394000),
            contentDescription = "Alien Mothership Rescue Blitz banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xD80A0D1C), Color(0x88160714), Color(0xCC0A0D1C))
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = CrimsonThreat, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("SPECIAL EVENT • 2X SCORE", style = MaterialTheme.typography.labelSmall, color = NovaGold)
                    Text("Rescue Mission Blitz", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
            Text("DEPLOY >", style = MaterialTheme.typography.labelLarge, color = CyanLaser)
        }
    }
}

@Composable
private fun V2ArenaLaunchCard(onLaunchV2: () -> Unit) {
    Box(
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.4.dp, NovaGold.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .clickable(onClick = onLaunchV2)
            .testTag("v2_arena_button")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_v2_void_arena_1796905452552),
            contentDescription = "V2.0 Solar Inferno Arena",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xD8140804), Color(0x88240E05), Color(0xCC0A0D1C))
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Whatshot, contentDescription = null, tint = NovaGold, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("V2.0 EXPANSION • LEVELS 7-10", style = MaterialTheme.typography.labelSmall, color = PlasmaOrange)
                    Text("Solar Inferno & Omega", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
            Text("FIGHT >", style = MaterialTheme.typography.labelLarge, color = NovaGold)
        }
    }
}

@Composable
private fun BottomTacticalHud(
    profile: PilotProfile,
    missionName: String,
    canPrev: Boolean,
    canNext: Boolean,
    onPrevMission: () -> Unit,
    onNextMission: () -> Unit,
    onCycleWeapon: () -> Unit
) {
    val weaponAccent = Color(profile.selectedWeapon.accentHex)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(HangarPanel.copy(alpha = 0.90f))
            .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SystemReadout(Icons.Default.Shield, "SHIELD", "${profile.shieldPercent}%", CyanLaser)
            SystemReadout(Icons.Default.LocalFireDepartment, "FUEL", "${profile.fuelPercent}%", NovaGold)
            SystemReadout(Icons.Default.RocketLaunch, "WEAPON", "${profile.weaponPercent}%", ShieldBlue)
            SystemReadout(Icons.Default.ConnectingAirports, "DRONE", "${profile.dronePercent}%", EmeraldRescue)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xAA081529))
                .border(1.dp, weaponAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .clickable(onClick = onCycleWeapon)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("menu_weapon_cycle_button"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = weaponAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "ARMED: ${profile.selectedWeapon.title}",
                    style = MaterialTheme.typography.labelMedium,
                    color = weaponAccent,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "SWITCH ↻",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevMission,
                enabled = canPrev,
                modifier = Modifier.size(48.dp).testTag("prev_mission_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous mission",
                    tint = if (canPrev) CyanLaser else TextSecondary.copy(alpha = 0.3f)
                )
            }

            Text(
                text = missionName,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            IconButton(
                onClick = onNextMission,
                enabled = canNext,
                modifier = Modifier.size(48.dp).testTag("next_mission_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next mission",
                    tint = if (canNext) CyanLaser else TextSecondary.copy(alpha = 0.3f)
                )
            }
        }
    }
}

@Composable
private fun SystemReadout(icon: ImageVector, label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text("$label ", style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontSize = 9.sp)
        Text(value, style = MaterialTheme.typography.labelMedium, color = color, fontSize = 11.sp)
    }
}
