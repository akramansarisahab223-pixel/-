package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class GameRepository(private val dao: GameDao) {

    fun observePilotProfile(): Flow<PilotProfile> =
        dao.observeProfile().map { entity ->
            entity?.toDomain() ?: PilotProfile()
        }

    fun observeRecentRuns(): Flow<List<FlightRun>> =
        dao.observeRecentRuns().map { list -> list.map { it.toDomain() } }

    fun observeTopScores(): Flow<List<FlightRun>> =
        dao.observeTopScores().map { list -> list.map { it.toDomain() } }

    suspend fun ensureInitialized() {
        if (dao.getProfile() == null) {
            dao.upsertProfile(PilotProfileEntity())
        }
    }

    suspend fun upgradeSystem(current: PilotProfile, upgradeType: UpgradeType): Result<String> {
        val currentLvl = upgradeType.currentLevel(current)
        if (currentLvl >= upgradeType.maxLevel) {
            return Result.failure(IllegalStateException("${upgradeType.title} is already MAX level."))
        }
        val cost = upgradeType.upgradeCoinCost(currentLvl)
        if (current.coins < cost) {
            return Result.failure(IllegalStateException("Need %,d Coins to upgrade ${upgradeType.title}.".format(cost)))
        }

        val newLevel = min(10L, currentLvl + 1L)
        val updatedCoins = max(0L, current.coins - cost)
        var updated = when (upgradeType) {
            UpgradeType.WEAPON -> current.copy(coins = updatedCoins, weaponLevel = newLevel)
            UpgradeType.SHIELD -> current.copy(coins = updatedCoins, shieldLevel = newLevel)
            UpgradeType.FUEL -> current.copy(coins = updatedCoins, fuelLevel = newLevel)
            UpgradeType.OVERDRIVE -> current.copy(coins = updatedCoins, overdriveLevel = newLevel)
            UpgradeType.DRONE -> current.copy(coins = updatedCoins, droneLevel = newLevel)
        }

        val achievements = updated.unlockedAchievements.toMutableList()
        if (newLevel >= 3L && !achievements.contains("upgrade_tech")) {
            achievements.add("upgrade_tech")
            updated = updated.copy(
                diamonds = updated.diamonds + 25L,
                unlockedAchievements = achievements
            )
        }
        dao.upsertProfile(updated.toEntity())
        return Result.success("${upgradeType.title} upgraded to Level $newLevel!")
    }

    suspend fun selectOrUnlockSkin(current: PilotProfile, skin: ShipSkin): Result<String> {
        if (current.unlockedSkins.contains(skin.name)) {
            dao.upsertProfile(current.copy(selectedSkin = skin).toEntity())
            return Result.success("Equipped ${skin.title}!")
        }
        if (current.diamonds < skin.unlockCostDiamonds) {
            return Result.failure(IllegalStateException("Need ${skin.unlockCostDiamonds} Diamonds to unlock ${skin.title}."))
        }
        val newSkins = (current.unlockedSkins + skin.name).distinct()
        val achievements = current.unlockedAchievements.toMutableList()
        var bonusDiamonds = 0L
        if (!achievements.contains("skin_collector")) {
            achievements.add("skin_collector")
            bonusDiamonds += 30L
        }
        dao.upsertProfile(
            current.copy(
                diamonds = current.diamonds - skin.unlockCostDiamonds + bonusDiamonds,
                selectedSkin = skin,
                unlockedSkins = newSkins,
                unlockedAchievements = achievements
            ).toEntity()
        )
        return Result.success("Unlocked & equipped ${skin.title}!")
    }

    suspend fun selectOrUnlockWeapon(current: PilotProfile, weapon: HeroWeapon): Result<String> {
        if (current.unlockedWeapons.contains(weapon.name)) {
            dao.upsertProfile(current.copy(selectedWeapon = weapon).toEntity())
            return Result.success("Armed ${weapon.title}!")
        }
        if (current.coins < weapon.unlockCostCoins) {
            return Result.failure(IllegalStateException("Need %,d Coins to unlock ${weapon.title}.".format(weapon.unlockCostCoins)))
        }
        val newWeapons = (current.unlockedWeapons + weapon.name).distinct()
        val achievements = current.unlockedAchievements.toMutableList()
        var bonusDiamonds = 0L
        if (!achievements.contains("arsenal_master")) {
            achievements.add("arsenal_master")
            bonusDiamonds += 35L
        }
        dao.upsertProfile(
            current.copy(
                coins = max(0L, current.coins - weapon.unlockCostCoins),
                diamonds = current.diamonds + bonusDiamonds,
                selectedWeapon = weapon,
                unlockedWeapons = newWeapons,
                unlockedAchievements = achievements
            ).toEntity()
        )
        return Result.success("Unlocked & armed ${weapon.title}!")
    }

    suspend fun buySupplyCrate(
        current: PilotProfile,
        diamondCost: Long,
        coinsGranted: Long
    ): Result<String> {
        if (current.diamonds < diamondCost) {
            return Result.failure(IllegalStateException("Not enough Diamonds."))
        }
        val updated = current.copy(
            diamonds = max(0L, current.diamonds - diamondCost),
            coins = min(100_000_000L, current.coins + coinsGranted)
        )
        dao.upsertProfile(updated.toEntity())
        return Result.success("Received +%,d Gold Coins!".format(coinsGranted))
    }

    suspend fun spinQuantumWheel(current: PilotProfile): Result<SpinReward> {
        val nowMs = System.currentTimeMillis()
        val freeCooldownMs = 4L * 60L * 60L * 1000L
        val isFree = current.lastFreeSpinMs == 0L || (nowMs - current.lastFreeSpinMs) >= freeCooldownMs
        val spinCost = if (isFree) 0L else 250L

        if (current.coins < spinCost) {
            return Result.failure(IllegalStateException("Need 250 Coins for a Quantum Spin!"))
        }

        val rewards = listOf(
            SpinReward("600 GOLD COINS", coins = 600L, diamonds = 0L),
            SpinReward("1,200 GOLD COINS", coins = 1200L, diamonds = 0L),
            SpinReward("20 DIAMONDS", coins = 0L, diamonds = 20L),
            SpinReward("45 DIAMONDS", coins = 0L, diamonds = 45L),
            SpinReward("JACKPOT! 2,500C + 35D", coins = 2500L, diamonds = 35L),
            SpinReward("350 COINS + 10D", coins = 350L, diamonds = 10L)
        )
        val roll = Random.nextInt(100)
        val picked = when {
            roll < 28 -> rewards[0]
            roll < 50 -> rewards[1]
            roll < 70 -> rewards[2]
            roll < 84 -> rewards[5]
            roll < 94 -> rewards[3]
            else -> rewards[4]
        }

        val updated = current.copy(
            coins = min(100_000_000L, max(0L, current.coins - spinCost) + picked.coins),
            diamonds = min(10_000_000L, current.diamonds + picked.diamonds),
            lastFreeSpinMs = if (isFree) nowMs else current.lastFreeSpinMs
        )
        dao.upsertProfile(updated.toEntity())
        return Result.success(picked)
    }

    suspend fun claimDailyReward(current: PilotProfile): Result<String> {
        val nowMs = System.currentTimeMillis()
        val cooldownMs = 20L * 60L * 60L * 1000L
        if (current.lastDailyClaimMs != 0L && nowMs - current.lastDailyClaimMs < cooldownMs) {
            return Result.failure(IllegalStateException("Daily Supply Drop already claimed. Check back later!"))
        }
        val streakBonus = (current.dailyClaimCount % 7L) + 1L
        val rewardCoins = 500L * streakBonus
        val rewardDiamonds = 15L + streakBonus * 5L
        val updated = current.copy(
            coins = min(100_000_000L, current.coins + rewardCoins),
            diamonds = min(10_000_000L, current.diamonds + rewardDiamonds),
            dailyClaimCount = current.dailyClaimCount + 1L,
            lastDailyClaimMs = nowMs
        )
        dao.upsertProfile(updated.toEntity())
        return Result.success("Claimed +%,d Coins & +$rewardDiamonds Diamonds!".format(rewardCoins))
    }

    suspend fun updateSettings(
        current: PilotProfile,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        difficulty: DifficultyMode,
        callsign: String?
    ): Result<String> {
        val cleanCallsign = callsign?.trim()?.take(24)?.takeIf { it.isNotBlank() } ?: current.callsign
        val updated = current.copy(
            callsign = cleanCallsign,
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            difficulty = difficulty
        )
        dao.upsertProfile(updated.toEntity())
        return Result.success("Settings saved")
    }

    suspend fun recordFlightRun(current: PilotProfile, payload: FlightRunPayload) {
        val now = System.currentTimeMillis()
        dao.insertRun(
            FlightRunEntity(
                mode = payload.mode.wireValue,
                missionId = payload.missionId.toLong(),
                score = payload.score,
                waveReached = payload.waveReached.toLong(),
                kills = payload.kills.toLong(),
                rescued = payload.rescued.toLong(),
                coinsEarned = payload.coinsEarned,
                victory = payload.victory,
                timestampMs = now
            )
        )

        val newTotalKills = current.totalKills + payload.kills
        val newTotalRescued = current.totalRescued + payload.rescued
        val newBestScore = max(current.bestScore, payload.score)
        val gainedXp = payload.score / 15L + payload.kills * 8L + payload.rescued * 35L
        var newXp = current.xp + gainedXp
        var newLevel = current.level
        while (newXp >= newLevel * 600L && newLevel < 999L) {
            newXp -= newLevel * 600L
            newLevel += 1L
        }

        val newHighestMission = if (payload.victory && payload.mode == GameMode.MISSION) {
            max(current.highestMissionUnlocked, min(10L, payload.missionId + 1L))
        } else {
            current.highestMissionUnlocked
        }

        val achievements = current.unlockedAchievements.toMutableList()
        var bonusDiamonds = payload.diamondsEarned
        fun unlock(id: String, reward: Long) {
            if (!achievements.contains(id)) {
                achievements.add(id)
                bonusDiamonds += reward
            }
        }
        unlock("first_flight", 15L)
        if (newTotalRescued >= 10L) unlock("rescue_hero", 25L)
        if (newTotalKills >= 100L) unlock("alien_hunter", 30L)
        if (payload.score >= 15_000L) unlock("high_scorer", 40L)
        if (payload.victory && payload.mode == GameMode.BOSS_RUSH) unlock("boss_rusher", 75L)
        if (payload.victory && payload.missionId == 6) unlock("mothership_slayer", 100L)
        if (payload.victory && payload.missionId == 10) unlock("omega_conqueror", 150L)

        val updated = current.copy(
            level = newLevel,
            xp = newXp,
            coins = min(100_000_000L, current.coins + payload.coinsEarned),
            diamonds = min(10_000_000L, current.diamonds + bonusDiamonds),
            bestScore = newBestScore,
            highestMissionUnlocked = newHighestMission,
            totalRescued = newTotalRescued,
            totalKills = newTotalKills,
            unlockedAchievements = achievements
        )
        dao.upsertProfile(updated.toEntity())
    }

    private fun PilotProfileEntity.toDomain(): PilotProfile = PilotProfile(
        callsign = callsign,
        level = level,
        xp = xp,
        coins = coins,
        diamonds = diamonds,
        bestScore = bestScore,
        shieldLevel = shieldLevel,
        fuelLevel = fuelLevel,
        weaponLevel = weaponLevel,
        overdriveLevel = overdriveLevel,
        droneLevel = droneLevel,
        highestMissionUnlocked = highestMissionUnlocked,
        totalRescued = totalRescued,
        totalKills = totalKills,
        dailyClaimCount = dailyClaimCount,
        lastDailyClaimMs = lastDailyClaimMs,
        lastFreeSpinMs = lastFreeSpinMs,
        soundEnabled = soundEnabled,
        hapticsEnabled = hapticsEnabled,
        difficulty = DifficultyMode.entries.firstOrNull { it.name == difficultyName } ?: DifficultyMode.VETERAN,
        selectedSkin = ShipSkin.fromName(selectedSkinName),
        unlockedSkins = unlockedSkinsCsv.split(',').filter { it.isNotBlank() }.ifEmpty { listOf(ShipSkin.COBALT_VIPER.name) },
        selectedWeapon = HeroWeapon.fromName(selectedWeaponName),
        unlockedWeapons = unlockedWeaponsCsv.split(',').filter { it.isNotBlank() }.ifEmpty {
            listOf(HeroWeapon.PLASMA_BLASTER.name, HeroWeapon.TRI_RAIL_LANCE.name)
        },
        unlockedAchievements = unlockedAchievementsCsv.split(',').filter { it.isNotBlank() }
    )

    private fun PilotProfile.toEntity(): PilotProfileEntity = PilotProfileEntity(
        id = 1,
        callsign = callsign,
        level = level,
        xp = xp,
        coins = coins,
        diamonds = diamonds,
        bestScore = bestScore,
        shieldLevel = shieldLevel,
        fuelLevel = fuelLevel,
        weaponLevel = weaponLevel,
        overdriveLevel = overdriveLevel,
        droneLevel = droneLevel,
        highestMissionUnlocked = highestMissionUnlocked,
        totalRescued = totalRescued,
        totalKills = totalKills,
        dailyClaimCount = dailyClaimCount,
        lastDailyClaimMs = lastDailyClaimMs,
        lastFreeSpinMs = lastFreeSpinMs,
        soundEnabled = soundEnabled,
        hapticsEnabled = hapticsEnabled,
        difficultyName = difficulty.name,
        selectedSkinName = selectedSkin.name,
        unlockedSkinsCsv = unlockedSkins.joinToString(","),
        selectedWeaponName = selectedWeapon.name,
        unlockedWeaponsCsv = unlockedWeapons.joinToString(","),
        unlockedAchievementsCsv = unlockedAchievements.joinToString(",")
    )

    private fun FlightRunEntity.toDomain(): FlightRun = FlightRun(
        id = id,
        mode = mode,
        missionId = missionId,
        score = score,
        waveReached = waveReached,
        kills = kills,
        rescued = rescued,
        coinsEarned = coinsEarned,
        victory = victory,
        timestampMs = timestampMs
    )
}
