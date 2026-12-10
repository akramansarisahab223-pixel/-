package com.example.data

enum class GameMode(val wireValue: String, val label: String) {
    MISSION("mission", "MISSION MODE"),
    ENDLESS("endless", "ENDLESS MODE"),
    SPECIAL_EVENT("special_event", "RESCUE EVENT"),
    BOSS_RUSH("boss_rush", "BOSS RUSH")
}

enum class DifficultyMode(val label: String, val speedMultiplier: Float, val scoreMultiplier: Float) {
    CADET("CADET", 0.85f, 1.0f),
    VETERAN("VETERAN", 1.0f, 1.25f),
    ACE("ACE", 1.25f, 1.6f)
}

enum class ShipSkin(
    val title: String,
    val primaryHex: Long,
    val trimHex: Long,
    val glowHex: Long,
    val unlockCostDiamonds: Long
) {
    COBALT_VIPER("COBALT VIPER", 0xFF7FA8D6, 0xFF00E5FF, 0xFF53F3FF, 0L),
    CRIMSON_PHOENIX("CRIMSON PHOENIX", 0xFFD32F2F, 0xFFFF9100, 0xFFFF5722, 35L),
    SOLAR_SOVEREIGN("SOLAR SOVEREIGN", 0xFFFFB300, 0xFFFFFFFF, 0xFF00E676, 65L),
    PHANTOM_ECLIPSE("PHANTOM ECLIPSE", 0xFF7B1FA2, 0xFFE040FB, 0xFF00E5FF, 95L);

    companion object {
        fun fromName(name: String): ShipSkin =
            entries.firstOrNull { it.name == name } ?: COBALT_VIPER
    }
}

enum class HeroWeapon(
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val accentHex: Long,
    val unlockCostCoins: Long
) {
    PLASMA_BLASTER(
        title = "PLASMA BLASTER",
        shortLabel = "PLASMA",
        subtitle = "High-rate twin-to-quad rapid plasma cannons",
        accentHex = 0xFF00E5FF,
        unlockCostCoins = 0L
    ),
    TRI_RAIL_LANCE(
        title = "HYPER RAIL LANCE",
        shortLabel = "RAIL LANCE",
        subtitle = "Armor-piercing lances that slice straight through enemies",
        accentHex = 0xFFFFC107,
        unlockCostCoins = 0L
    ),
    TESLA_CHAIN_ARC(
        title = "TESLA ARC CANNON",
        shortLabel = "TESLA ARC",
        subtitle = "Electric bolts that chain lightning to 2 nearby enemies",
        accentHex = 0xFFE040FB,
        unlockCostCoins = 800L
    ),
    SOLAR_GATLING_BEAM(
        title = "SOLAR HELIX GATLING",
        shortLabel = "SOLAR HELIX",
        subtitle = "Twin wave-helix cannons + angled solar scatter barrage",
        accentHex = 0xFFFF5722,
        unlockCostCoins = 1400L
    );

    companion object {
        fun fromName(name: String): HeroWeapon =
            entries.firstOrNull { it.name == name } ?: PLASMA_BLASTER
    }
}

data class PilotProfile(
    val callsign: String = "MAX PLAYER",
    val level: Long = 1L,
    val xp: Long = 0L,
    val coins: Long = 1500L,
    val diamonds: Long = 50L,
    val bestScore: Long = 0L,
    val shieldLevel: Long = 1L,
    val fuelLevel: Long = 1L,
    val weaponLevel: Long = 1L,
    val overdriveLevel: Long = 1L,
    val droneLevel: Long = 1L,
    val highestMissionUnlocked: Long = 1L,
    val totalRescued: Long = 0L,
    val totalKills: Long = 0L,
    val dailyClaimCount: Long = 0L,
    val lastDailyClaimMs: Long = 0L,
    val lastFreeSpinMs: Long = 0L,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val difficulty: DifficultyMode = DifficultyMode.VETERAN,
    val selectedSkin: ShipSkin = ShipSkin.COBALT_VIPER,
    val unlockedSkins: List<String> = listOf(ShipSkin.COBALT_VIPER.name),
    val selectedWeapon: HeroWeapon = HeroWeapon.TRI_RAIL_LANCE,
    val unlockedWeapons: List<String> = listOf(HeroWeapon.PLASMA_BLASTER.name, HeroWeapon.TRI_RAIL_LANCE.name),
    val unlockedAchievements: List<String> = emptyList()
) {
    val nextLevelXp: Long
        get() = level * 600L

    val shieldPercent: Int
        get() = (100 + (shieldLevel - 1) * 15).toInt()

    val fuelPercent: Int
        get() = (100 + (fuelLevel - 1) * 15).toInt()

    val weaponPercent: Int
        get() = (100 + (weaponLevel - 1) * 20).toInt()

    val dronePercent: Int
        get() = (100 + (droneLevel - 1) * 15).toInt()
}

data class FlightRun(
    val id: Long = 0L,
    val mode: String = "mission",
    val missionId: Long = 1L,
    val score: Long = 0L,
    val waveReached: Long = 1L,
    val kills: Long = 0L,
    val rescued: Long = 0L,
    val coinsEarned: Long = 0L,
    val victory: Boolean = false,
    val timestampMs: Long = 0L
)

enum class UpgradeType(
    val title: String,
    val subtitle: String,
    val maxLevel: Long = 10L
) {
    WEAPON("PLASMA CANNON", "Increases laser streams & bolt damage"),
    SHIELD("AEGIS SHIELD", "Boosts hull shield absorption & duration"),
    FUEL("ION THRUSTERS", "Increases dodge agility & overdrive recharge"),
    OVERDRIVE("NOVA MISSILES", "Upgrades twin homing missiles & blast radius"),
    DRONE("WINGMAN & MAGNET BAY", "Extends Wingman Drones & item magnet pull");

    fun currentLevel(profile: PilotProfile): Long = when (this) {
        WEAPON -> profile.weaponLevel
        SHIELD -> profile.shieldLevel
        FUEL -> profile.fuelLevel
        OVERDRIVE -> profile.overdriveLevel
        DRONE -> profile.droneLevel
    }

    fun upgradeCoinCost(currentLevel: Long): Long = 450L * currentLevel * currentLevel
}

data class MissionDefinition(
    val id: Int,
    val codeName: String,
    val sectorName: String,
    val briefing: String,
    val waveCount: Int,
    val bossName: String,
    val rewardCoins: Long,
    val rewardDiamonds: Long,
    val accentHex: Long,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val horizonHex: Long,
    val isV2Expansion: Boolean = false
)

object MissionCatalog {
    val missions = listOf(
        MissionDefinition(
            id = 1,
            codeName = "LEVEL 1",
            sectorName = "THE LOST STATION",
            briefing = "Clear scouting drones around Orbital Ring-09 and extract stranded crew pods.",
            waveCount = 3,
            bossName = "VANGUARD SENTINEL",
            rewardCoins = 600,
            rewardDiamonds = 15,
            accentHex = 0xFF00E5FF,
            skyTopHex = 0xFF030714,
            skyBottomHex = 0xFF0D1E42,
            horizonHex = 0x552979FF
        ),
        MissionDefinition(
            id = 2,
            codeName = "LEVEL 2",
            sectorName = "ASTEROID GAUNTLET",
            briefing = "Navigate the shattered debris field and break the armored swarm blockade.",
            waveCount = 4,
            bossName = "IRON CARAPACE",
            rewardCoins = 900,
            rewardDiamonds = 20,
            accentHex = 0xFF2979FF,
            skyTopHex = 0xFF050816,
            skyBottomHex = 0xFF142447,
            horizonHex = 0x5500B0FF
        ),
        MissionDefinition(
            id = 3,
            codeName = "LEVEL 3",
            sectorName = "NEBULA AMBUSH",
            briefing = "Intercept high-speed crimson wasps emerging from the Violet Ion Rift.",
            waveCount = 4,
            bossName = "RIFT STALKER",
            rewardCoins = 1250,
            rewardDiamonds = 25,
            accentHex = 0xFF9D4EDD,
            skyTopHex = 0xFF0B0418,
            skyBottomHex = 0xFF210E3D,
            horizonHex = 0x55AA00FF
        ),
        MissionDefinition(
            id = 4,
            codeName = "LEVEL 4",
            sectorName = "CRYO COLONY",
            briefing = "Defend Europa evacuation transports against heavy plasma bombers.",
            waveCount = 5,
            bossName = "CRYO LEVIATHAN",
            rewardCoins = 1650,
            rewardDiamonds = 35,
            accentHex = 0xFF00E676,
            skyTopHex = 0xFF021116,
            skyBottomHex = 0xFF082E3A,
            horizonHex = 0x5500E676
        ),
        MissionDefinition(
            id = 5,
            codeName = "LEVEL 5",
            sectorName = "DREADNOUGHT GATE",
            briefing = "Breach the outer alien warp gate guarded by dual cruiser squadrons.",
            waveCount = 5,
            bossName = "WARP WARDEN",
            rewardCoins = 2200,
            rewardDiamonds = 45,
            accentHex = 0xFFFF9100,
            skyTopHex = 0xFF120804,
            skyBottomHex = 0xFF2B150A,
            horizonHex = 0x55FF9100
        ),
        MissionDefinition(
            id = 6,
            codeName = "LEVEL 6",
            sectorName = "LAST FLIGHT: MOTHERSHIP",
            briefing = "Destroy the Crimson Alien Mothership above Earth and save humanity.",
            waveCount = 6,
            bossName = "CRIMSON OVERLORD",
            rewardCoins = 3500,
            rewardDiamonds = 80,
            accentHex = 0xFFFF2A55,
            skyTopHex = 0xFF14030B,
            skyBottomHex = 0xFF2E0819,
            horizonHex = 0x55FF2A55
        ),
        MissionDefinition(
            id = 7,
            codeName = "LEVEL 7 • V2",
            sectorName = "SOLAR INFERNO",
            briefing = "Fight through blazing corona storms against twin-blade Void Interceptors.",
            waveCount = 6,
            bossName = "SOLAR TITAN",
            rewardCoins = 4200,
            rewardDiamonds = 95,
            accentHex = 0xFFFFB300,
            skyTopHex = 0xFF1A0702,
            skyBottomHex = 0xFF421906,
            horizonHex = 0x66FF6D00,
            isV2Expansion = true
        ),
        MissionDefinition(
            id = 8,
            codeName = "LEVEL 8 • V2",
            sectorName = "QUANTUM VORTEX",
            briefing = "Outmaneuver Solar Cruisers and warp-diving squadrons inside the ion storm.",
            waveCount = 7,
            bossName = "NEBULA HYDRA",
            rewardCoins = 5000,
            rewardDiamonds = 110,
            accentHex = 0xFFE040FB,
            skyTopHex = 0xFF0D0420,
            skyBottomHex = 0xFF270B4D,
            horizonHex = 0x66E040FB,
            isV2Expansion = true
        ),
        MissionDefinition(
            id = 9,
            codeName = "LEVEL 9 • V2",
            sectorName = "BLACK HOLE CITADEL",
            briefing = "Survive crushing meteor barrages guarding the outer Singularity Fortress.",
            waveCount = 7,
            bossName = "SINGULARITY REAPER",
            rewardCoins = 6200,
            rewardDiamonds = 130,
            accentHex = 0xFF00F0FF,
            skyTopHex = 0xFF03020A,
            skyBottomHex = 0xFF150A2B,
            horizonHex = 0x6600E5FF,
            isV2Expansion = true
        ),
        MissionDefinition(
            id = 10,
            codeName = "LEVEL 10 • V2",
            sectorName = "OMEGA INVASION",
            briefing = "Final galactic showdown against Emperor Omega and the Elite Armada!",
            waveCount = 8,
            bossName = "EMPEROR OMEGA",
            rewardCoins = 8500,
            rewardDiamonds = 175,
            accentHex = 0xFFFF3D00,
            skyTopHex = 0xFF190208,
            skyBottomHex = 0xFF3E0A14,
            horizonHex = 0x77FFAB00,
            isV2Expansion = true
        )
    )

    fun byId(id: Int): MissionDefinition = missions.firstOrNull { it.id == id } ?: missions.first()
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardDiamonds: Long
)

object AchievementCatalog {
    val all = listOf(
        AchievementDef("first_flight", "FIRST LAUNCH", "Complete your first combat sortie", 15),
        AchievementDef("rescue_hero", "RESCUE HERO", "Rescue 10 stranded escape pods", 25),
        AchievementDef("alien_hunter", "SWARM BREAKER", "Destroy 100 alien fighters", 30),
        AchievementDef("high_scorer", "ACE COMMANDER", "Reach 15,000+ score in a single flight", 40),
        AchievementDef("upgrade_tech", "HANGAR ENGINEER", "Upgrade any ship system to Level 3+", 25),
        AchievementDef("skin_collector", "SQUADRON STYLIST", "Unlock a custom Starfighter Hull Skin", 30),
        AchievementDef("arsenal_master", "HEAVY ORDNANCE", "Unlock an Elite Advanced Weapon", 35),
        AchievementDef("boss_rusher", "TITAN CHALLENGER", "Conquer Boss Rush Mode", 75),
        AchievementDef("mothership_slayer", "LAST FLIGHT SAVIOR", "Conquer Level 6: Mothership", 100),
        AchievementDef("omega_conqueror", "OMEGA GALAXY DEFENDER", "Conquer Level 10: Omega Invasion", 150)
    )
}

data class SpinReward(
    val label: String,
    val coins: Long,
    val diamonds: Long
)

data class FlightRunPayload(
    val mode: GameMode,
    val missionId: Int,
    val score: Long,
    val waveReached: Int,
    val kills: Int,
    val rescued: Int,
    val coinsEarned: Long,
    val diamondsEarned: Long,
    val victory: Boolean
)
