package com.example.game

import com.example.data.GameMode
import com.example.data.HeroWeapon

enum class EnemyType(
    val title: String,
    val roleTag: String,
    val lore: String,
    val baseHp: Int,
    val scoreValue: Long,
    val radiusNorm: Float,
    val fireIntervalSec: Float
) {
    SCOUT_DRONE(
        title = "SCOUT DRONE",
        roleTag = "SWARM VANGUARD",
        lore = "Fast obsidian interceptors launched in formations to probe orbital defenses.",
        baseHp = 2,
        scoreValue = 120L,
        radiusNorm = 0.042f,
        fireIntervalSec = 2.6f
    ),
    STINGER_WASP(
        title = "STINGER WASP",
        roleTag = "AIMED STRIKER",
        lore = "Flapping crimson bio-fighters that lock onto your starfighter trajectory.",
        baseHp = 3,
        scoreValue = 200L,
        radiusNorm = 0.046f,
        fireIntervalSec = 1.9f
    ),
    IRON_BEETLE(
        title = "IRON BEETLE",
        roleTag = "ARMORED TANK",
        lore = "Heavy emerald-armored cruisers built to absorb plasma volleys.",
        baseHp = 7,
        scoreValue = 380L,
        radiusNorm = 0.056f,
        fireIntervalSec = 2.4f
    ),
    RIFT_PHANTOM(
        title = "RIFT PHANTOM",
        roleTag = "PHASE WEAVER",
        lore = "Violet warp-shift drones weaving horizontally while firing aimed bolts.",
        baseHp = 4,
        scoreValue = 280L,
        radiusNorm = 0.048f,
        fireIntervalSec = 1.7f
    ),
    CARRIER_POD(
        title = "POD CARRIER",
        roleTag = "CREW CAPTURE SHIP",
        lore = "Destroy this blue vault ship to release stranded human Rescue Escape Pods.",
        baseHp = 5,
        scoreValue = 320L,
        radiusNorm = 0.054f,
        fireIntervalSec = 3.2f
    ),
    VOID_INTERCEPTOR(
        title = "VOID INTERCEPTOR",
        roleTag = "V2 STEALTH STRIKER",
        lore = "Twin-bladed crimson stealth hunter firing dual converging plasma bolts.",
        baseHp = 5,
        scoreValue = 440L,
        radiusNorm = 0.050f,
        fireIntervalSec = 1.65f
    ),
    SOLAR_CRUISER(
        title = "SOLAR CRUISER",
        roleTag = "V2 HEAVY WARSHIP",
        lore = "Armored twin-turret warship unleashing 3-way golden solar cannon salvos.",
        baseHp = 11,
        scoreValue = 680L,
        radiusNorm = 0.066f,
        fireIntervalSec = 2.0f
    ),
    MOTHERSHIP_BOSS(
        title = "CRIMSON MOTHERSHIP",
        roleTag = "DREADNOUGHT BOSS",
        lore = "Enters Phase-2 Enrage below 50% hull, firing 7-way solar plasma spreads.",
        baseHp = 90,
        scoreValue = 3500L,
        radiusNorm = 0.145f,
        fireIntervalSec = 1.15f
    )
}

enum class PickupType {
    COIN,
    RESCUE_POD,
    WEAPON_BOOST,
    REPAIR_HULL,
    MAGNET_PULSE,
    WINGMAN_DRONE,
    HYPER_BEAM_CORE
}

data class StarParticle(
    var x: Float,
    var y: Float,
    val speed: Float,
    val radius: Float,
    val alpha: Float,
    val layer: Int
)

data class AsteroidProp(
    var x: Float,
    var y: Float,
    val speed: Float,
    val radiusNorm: Float,
    val shade: Float,
    var hp: Int = 3,
    val isCrystalHazard: Boolean = false,
    var angle: Float = 0f,
    val spinRate: Float = 0.6f
)

data class PlayerBullet(
    val id: Long,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val damage: Int,
    val isMissile: Boolean = false,
    val isDroneBolt: Boolean = false,
    val weaponStyle: HeroWeapon = HeroWeapon.PLASMA_BLASTER,
    var pierceLeft: Int = 0,
    val hitEnemyIds: MutableSet<Long> = mutableSetOf(),
    var helixPhase: Float = 0f,
    val helixAmp: Float = 0f
)

data class LightningArc(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    var life: Float,
    val maxLife: Float,
    val colorHex: Long = 0xFFE040FB
)

data class EnemyBullet(
    val id: Long,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float = 0.012f,
    val colorHex: Long = 0xFFFF2A55
)

data class EnemyShip(
    val id: Long,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var hp: Int,
    val maxHp: Int,
    var fireTimer: Float,
    var phaseTimer: Float = 0f,
    val anchorX: Float = x,
    var hitFlashTimer: Float = 0f
)

data class PickupItem(
    val id: Long,
    val type: PickupType,
    var x: Float,
    var y: Float,
    var vy: Float = 0.18f,
    var pulse: Float = 0f
)

data class ExplosionParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val radius: Float,
    val colorHex: Long
)

data class ShockwaveRing(
    val x: Float,
    val y: Float,
    var life: Float,
    val maxLife: Float,
    val maxRadiusNorm: Float,
    val colorHex: Long
)

data class FloatingCallout(
    val id: Long,
    val text: String,
    var x: Float,
    var y: Float,
    var life: Float,
    val maxLife: Float,
    val colorHex: Long
)

data class GameHudSnapshot(
    val mode: GameMode,
    val missionId: Int,
    val score: Long,
    val comboMultiplier: Int,
    val comboTimerFraction: Float,
    val wave: Int,
    val totalWaves: Int,
    val hp: Int,
    val maxHp: Int,
    val kills: Int,
    val rescued: Int,
    val coinsEarned: Long,
    val shieldCharge: Float,
    val shieldActiveRemaining: Float,
    val overdriveCharge: Float,
    val droneCallCharge: Float,
    val wingmanActiveRemaining: Float,
    val magnetActiveRemaining: Float,
    val hyperBeamRemaining: Float,
    val activeWeapon: HeroWeapon,
    val weaponTier: Int,
    val bossName: String?,
    val bossHpFraction: Float?,
    val waveBannerText: String?,
    val isPaused: Boolean,
    val isFinished: Boolean,
    val victory: Boolean
)
