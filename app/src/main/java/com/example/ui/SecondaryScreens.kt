package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AchievementCatalog
import com.example.data.DifficultyMode
import com.example.data.FlightRun
import com.example.data.HeroWeapon
import com.example.data.MissionCatalog
import com.example.data.PilotProfile
import com.example.data.ShipSkin
import com.example.data.UpgradeType
import com.example.game.EnemyShip
import com.example.game.EnemyType
import com.example.game.GameSprites.drawEnemySprite
import com.example.ui.theme.CrimsonThreat
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.DeepOrbit
import com.example.ui.theme.EmeraldRescue
import com.example.ui.theme.HangarPanel
import com.example.ui.theme.HangarPanelElevated
import com.example.ui.theme.NovaGold
import com.example.ui.theme.PlasmaOrange
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
private fun ScreenShell(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    BackHandler { onBack() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
            .displayCutoutPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("back_to_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = CyanLaser
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = CyanLaser)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            if (trailing != null) trailing()
        }

        Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            content()
        }
    }
}

@Composable
fun MissionSelectScreen(
    profile: PilotProfile,
    onLaunchMission: (Int) -> Unit,
    onBack: () -> Unit
) {
    ScreenShell(
        title = "FIGHTING LEVELS (1-10)",
        subtitle = "Battle all 10 Cosmic Arenas & Conquer Emperor Omega",
        onBack = onBack
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.4.dp, NovaGold.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_v2_void_arena_1796905452552),
                        contentDescription = "V2.0 Galactic Arena banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xD8040814))
                                )
                            )
                            .padding(14.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            text = "V2.0 ARENAS LIVE • PROGRESS: ${profile.highestMissionUnlocked} / 10",
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaGold
                        )
                    }
                }
            }

            items(MissionCatalog.missions) { mission ->
                val cleared = mission.id < profile.highestMissionUnlocked.toInt()
                val accent = Color(mission.accentHex)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(HangarPanel)
                        .border(
                            1.2.dp,
                            accent.copy(alpha = 0.75f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(mission.codeName, style = MaterialTheme.typography.labelLarge, color = accent)
                                if (mission.isV2Expansion) {
                                    Text("NEW V2", style = MaterialTheme.typography.labelSmall, color = NovaGold)
                                } else if (cleared) {
                                    Text("CLEARED", style = MaterialTheme.typography.labelSmall, color = EmeraldRescue)
                                }
                            }
                            Text(mission.sectorName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Button(
                            onClick = { onLaunchMission(mission.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = SpaceVoid),
                            modifier = Modifier.height(48.dp).testTag("launch_mission_${mission.id}")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("FIGHT", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(mission.briefing, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${mission.waveCount} WAVES • BOSS: ${mission.bossName} • +${mission.rewardCoins}C / +${mission.rewardDiamonds}D",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaGold
                    )
                }
            }
        }
    }
}

@Composable
fun UpgradeHangarScreen(
    profile: PilotProfile,
    onUpgrade: (UpgradeType) -> Unit,
    onSelectSkin: (ShipSkin) -> Unit,
    onSelectWeapon: (HeroWeapon) -> Unit,
    onBack: () -> Unit
) {
    ScreenShell(
        title = "UPGRADE HANGAR",
        subtitle = "Hero Advanced Weapons, Systems & Hull Paint",
        onBack = onBack,
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(HangarPanel)
                        .border(1.dp, NovaGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = NovaGold, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("%,d".format(profile.coins), style = MaterialTheme.typography.labelMedium, color = NovaGold)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(HangarPanel)
                        .border(1.dp, CyanLaser.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Diamond, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("%,d".format(profile.diamonds), style = MaterialTheme.typography.labelMedium, color = CyanLaser)
                }
            }
        }
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.2.dp, CyanLaser.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_v2_hangar_bay_1796905454151),
                        contentDescription = "Hangar upgrade bay",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC040814))))
                            .padding(12.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column {
                            Text(
                                text = "EQUIPPED: ${profile.selectedSkin.title}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(profile.selectedSkin.trimHex)
                            )
                            Text(
                                text = "ARMED WEAPON: ${profile.selectedWeapon.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(profile.selectedWeapon.accentHex)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("HERO ADVANCED WEAPONS", style = MaterialTheme.typography.titleLarge, color = NovaGold)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroWeapon.entries.forEach { weapon ->
                        val isEquipped = profile.selectedWeapon == weapon
                        val isUnlocked = profile.unlockedWeapons.contains(weapon.name)
                        val accent = Color(weapon.accentHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isEquipped) HangarPanelElevated else HangarPanel)
                                .border(
                                    width = if (isEquipped) 2.dp else 1.dp,
                                    color = if (isEquipped) accent else accent.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectWeapon(weapon) }
                                .padding(12.dp)
                                .testTag("weapon_${weapon.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.2f))
                                    .border(1.dp, accent, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isUnlocked) Icons.Default.Bolt else Icons.Default.Lock,
                                    contentDescription = weapon.title,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(weapon.title, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                                Text(weapon.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isEquipped -> EmeraldRescue.copy(alpha = 0.2f)
                                            isUnlocked -> accent.copy(alpha = 0.16f)
                                            else -> NovaGold.copy(alpha = 0.16f)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            isEquipped -> EmeraldRescue
                                            isUnlocked -> accent
                                            else -> NovaGold
                                        },
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = when {
                                        isEquipped -> "ARMED"
                                        isUnlocked -> "EQUIP"
                                        else -> "%,d C".format(weapon.unlockCostCoins)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isEquipped -> EmeraldRescue
                                        isUnlocked -> accent
                                        else -> NovaGold
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("STARFIGHTER HULL SKINS", style = MaterialTheme.typography.titleLarge, color = CyanLaser)
                Spacer(Modifier.height(6.dp))
                val skinRows = ShipSkin.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    skinRows.forEach { rowSkins ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowSkins.forEach { skin ->
                                val isEquipped = profile.selectedSkin == skin
                                val isUnlocked = profile.unlockedSkins.contains(skin.name)
                                val accent = Color(skin.trimHex)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isEquipped) HangarPanelElevated else HangarPanel)
                                        .border(
                                            width = if (isEquipped) 2.dp else 1.dp,
                                            color = if (isEquipped) accent else accent.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectSkin(skin) }
                                        .padding(12.dp)
                                        .testTag("skin_${skin.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(skin.title, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                        Text(
                                            text = when {
                                                isEquipped -> "EQUIPPED"
                                                isUnlocked -> "OWNED"
                                                else -> "${skin.unlockCostDiamonds} DIAMONDS"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isEquipped) EmeraldRescue else NovaGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(UpgradeType.entries) { upgrade ->
                val level = upgrade.currentLevel(profile)
                val isMax = level >= upgrade.maxLevel
                val cost = upgrade.upgradeCoinCost(level)
                val canAfford = !isMax && profile.coins >= cost

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(HangarPanel)
                        .border(1.2.dp, CyanLaser.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(upgrade.title, style = MaterialTheme.typography.titleLarge, color = CyanLaser)
                            Text(upgrade.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Text("LV $level/${upgrade.maxLevel}", style = MaterialTheme.typography.labelLarge, color = NovaGold)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (level.toFloat() / upgrade.maxLevel.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = CyanLaser,
                        trackColor = Color(0x33FFFFFF)
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onUpgrade(upgrade) },
                        enabled = canAfford,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upgrade_${upgrade.name.lowercase()}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMax) EmeraldRescue else PlasmaOrange,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Upgrade, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isMax) "MAX LEVEL REACHED" else "UPGRADE • %,d COINS".format(cost),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AlienCodexScreen(
    onBack: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "codex_anim")
    val animPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Restart),
        label = "codex_phase"
    )

    ScreenShell(
        title = "ALIEN INTEL CODEX",
        subtitle = "Hostile Fleet Profiles & Weak-Point Telemetry",
        onBack = onBack
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(EnemyType.entries) { type ->
                val sample = remember(type) {
                    EnemyShip(
                        id = type.ordinal.toLong(),
                        type = type,
                        x = 0.5f,
                        y = 0.5f,
                        vx = 0f,
                        vy = 0f,
                        hp = type.baseHp,
                        maxHp = type.baseHp,
                        fireTimer = 1f
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(HangarPanel)
                        .border(
                            1.2.dp,
                            if (type == EnemyType.MOTHERSHIP_BOSS) CrimsonThreat else CyanLaser.copy(alpha = 0.45f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepOrbit)
                    ) {
                        val r = if (type == EnemyType.MOTHERSHIP_BOSS) size.minDimension * 0.34f else size.minDimension * 0.36f
                        drawEnemySprite(
                            enemy = sample,
                            cx = size.width * 0.5f,
                            cy = size.height * 0.5f,
                            r = r,
                            animTime = animPhase
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(type.roleTag, style = MaterialTheme.typography.labelSmall, color = NovaGold)
                        Text(type.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(type.lore, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text(
                            text = "BASE HP: ${type.baseHp}  •  SCORE: ${type.scoreValue}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanLaser
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SupplyStoreScreen(
    profile: PilotProfile,
    recentRuns: List<FlightRun>,
    onBuyCrate: (diamondCost: Long, coinsGranted: Long) -> Unit,
    onBack: () -> Unit
) {
    ScreenShell(
        title = "SUPPLY STORE",
        subtitle = "Exchange Diamonds for Upgrade Coins & View Flight Logs",
        onBack = onBack,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Diamond, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("%,d".format(profile.diamonds), style = MaterialTheme.typography.labelMedium, color = CyanLaser)
            }
        }
    ) {
        val crates = listOf(
            Triple("SCOUT SUPPLY CRATE", 15L, 1200L),
            Triple("FLEET ARMORY CRATE", 40L, 4000L),
            Triple("DREADNOUGHT VAULT", 90L, 10500L)
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(crates) { (name, costDiamonds, rewardCoins) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(HangarPanelElevated)
                        .border(1.2.dp, NovaGold.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("+%,d Gold Coins".format(rewardCoins), style = MaterialTheme.typography.bodyLarge, color = NovaGold)
                    }
                    Button(
                        onClick = { onBuyCrate(costDiamonds, rewardCoins) },
                        enabled = profile.diamonds >= costDiamonds,
                        modifier = Modifier.height(48.dp).testTag("buy_crate_$costDiamonds"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = SpaceVoid)
                    ) {
                        Icon(Icons.Default.Diamond, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("$costDiamonds", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("RECENT COMBAT LOGS", style = MaterialTheme.typography.headlineMedium, color = CyanLaser)
            }

            if (recentRuns.isEmpty()) {
                item {
                    Text(
                        "No flights logged yet. Launch a mission to record combat telemetry!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                items(recentRuns) { run ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(HangarPanel)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (run.mode == "mission") "MISSION ${run.missionId}" else run.mode.replace('_', ' ').uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (run.victory) EmeraldRescue else PlasmaOrange
                            )
                            Text(
                                text = "Wave ${run.waveReached} • ${run.kills} kills • ${run.rescued} pods",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Text("%,d".format(run.score), style = MaterialTheme.typography.titleLarge, color = NovaGold)
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    profile: PilotProfile,
    onBack: () -> Unit
) {
    ScreenShell(
        title = "MEDALS & HONORS",
        subtitle = "Unlocked: ${profile.unlockedAchievements.size} / ${AchievementCatalog.all.size}",
        onBack = onBack
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(AchievementCatalog.all) { ach ->
                val unlocked = profile.unlockedAchievements.contains(ach.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (unlocked) HangarPanelElevated else HangarPanel)
                        .border(
                            1.2.dp,
                            if (unlocked) EmeraldRescue else TextSecondary.copy(alpha = 0.25f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (unlocked) Icons.Default.CheckCircle else Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (unlocked) EmeraldRescue else TextSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(ach.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Text(
                        text = "+${ach.rewardDiamonds}D",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (unlocked) EmeraldRescue else CyanLaser
                    )
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(
    profile: PilotProfile,
    topScores: List<FlightRun>,
    onBack: () -> Unit
) {
    ScreenShell(
        title = "HIGH SCORES",
        subtitle = "Personal Hall of Fame • ${profile.callsign}",
        onBack = onBack
    ) {
        if (topScores.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Launch a sortie to record your first Hall of Fame score!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(topScores) { index, run ->
                    val isTop = index == 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isTop) HangarPanelElevated else HangarPanel)
                            .border(
                                1.2.dp,
                                if (isTop) NovaGold else CyanLaser.copy(alpha = 0.3f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (index < 3) NovaGold else TextSecondary,
                                modifier = Modifier.width(40.dp)
                            )
                            Column {
                                Text(
                                    text = if (run.mode == "mission") "MISSION ${run.missionId}" else run.mode.replace('_', ' ').uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTop) CyanLaser else TextPrimary
                                )
                                Text(
                                    text = "Wave ${run.waveReached} • ${run.kills} Kills • ${run.rescued} Rescued",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Text("%,d".format(run.score), style = MaterialTheme.typography.titleLarge, color = NovaGold)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    profile: PilotProfile,
    onSaveSettings: (Boolean, Boolean, DifficultyMode, String?) -> Unit,
    onBack: () -> Unit
) {
    var callsignInput by remember(profile.callsign) { mutableStateOf(profile.callsign) }

    ScreenShell(
        title = "FLIGHT SETTINGS",
        subtitle = "Difficulty, Audio Synthesis & Pilot Callsign",
        onBack = onBack
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(HangarPanel)
                    .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("PILOT CALLSIGN", style = MaterialTheme.typography.labelLarge, color = CyanLaser)
                OutlinedTextField(
                    value = callsignInput,
                    onValueChange = { if (it.length <= 24) callsignInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("callsign_input")
                )
                Button(
                    onClick = {
                        if (callsignInput.isNotBlank()) {
                            onSaveSettings(profile.soundEnabled, profile.hapticsEnabled, profile.difficulty, callsignInput.trim())
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_callsign_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = SpaceVoid)
                ) {
                    Text("SAVE CALLSIGN", style = MaterialTheme.typography.labelLarge)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(HangarPanel)
                    .border(1.dp, PlasmaOrange.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("COMBAT DIFFICULTY", style = MaterialTheme.typography.labelLarge, color = PlasmaOrange)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DifficultyMode.entries.forEach { diff ->
                        val selected = profile.difficulty == diff
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) PlasmaOrange else DeepOrbit)
                                .border(1.dp, if (selected) NovaGold else TextSecondary.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .clickable {
                                    onSaveSettings(profile.soundEnabled, profile.hapticsEnabled, diff, null)
                                }
                                .testTag("diff_${diff.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = diff.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(HangarPanel)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("PROCEDURAL SFX", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("AudioTrack 44.1kHz Laser & Explosion Synth", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Switch(
                    checked = profile.soundEnabled,
                    onCheckedChange = { enabled ->
                        onSaveSettings(enabled, profile.hapticsEnabled, profile.difficulty, null)
                    },
                    modifier = Modifier.testTag("sound_toggle")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(HangarPanel)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("COMBAT HAPTICS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Tactical vibration on hull hits & boss kills", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Switch(
                    checked = profile.hapticsEnabled,
                    onCheckedChange = { enabled ->
                        onSaveSettings(profile.soundEnabled, enabled, profile.difficulty, null)
                    },
                    modifier = Modifier.testTag("haptics_toggle")
                )
            }
        }
    }
}
