package com.example.game

import com.example.audio.SoundEngine
import com.example.data.FlightRunPayload
import com.example.data.GameMode
import com.example.data.HeroWeapon
import com.example.data.MissionCatalog
import com.example.data.PilotProfile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    val mode: GameMode,
    val missionId: Int,
    private val profile: PilotProfile,
    private val soundEngine: SoundEngine,
    private val onHapticImpact: () -> Unit
) {
    private val missionDef = MissionCatalog.byId(missionId)
    private val bossRushRoster = listOf(1, 2, 3, 5, 6, 7, 8, 10)
    private val totalWaves = when (mode) {
        GameMode.MISSION -> missionDef.waveCount
        GameMode.BOSS_RUSH -> bossRushRoster.size
        else -> 999
    }
    private val diffSpeed = profile.difficulty.speedMultiplier
    private val diffScore = profile.difficulty.scoreMultiplier

    var playerX = 0.5f
    var playerY = 0.84f
    var playerTilt = 0f
    val playerRadius = 0.044f

    var activeWeapon: HeroWeapon = profile.selectedWeapon

    var score = 0L
    var comboMultiplier = 1
    private var comboTimer = 0f
    private val comboMaxDuration = 2.6f

    var wave = 1
    var kills = 0
    var rescued = 0
    var coinsEarned = 0L
    var hp = 3 + ((profile.shieldLevel.toInt() - 1) / 3)
    val maxHp = hp

    var weaponTier = (1 + ((profile.weaponLevel.toInt() - 1) / 3)).coerceIn(1, 4)
    var shieldCharge = 1.0f
    var shieldActiveRemaining = 0f
    var overdriveCharge = 1.0f
    var droneCallCharge = 1.0f
    var wingmanActiveRemaining = 0f
    var magnetActiveRemaining = 0f
    var hyperBeamRemaining = 0f
    var invulnRemaining = 0f

    var isPaused = false
    var isFinished = false
    var victory = false

    var waveBannerText: String? = when (mode) {
        GameMode.MISSION -> "${missionDef.codeName}: ${missionDef.sectorName}"
        GameMode.SPECIAL_EVENT -> "RESCUE EVENT: SAVE THE FLEET"
        GameMode.BOSS_RUSH -> "BOSS RUSH: 8 OVERLORDS"
        GameMode.ENDLESS -> "ENDLESS SECTOR: WAVE 1"
    }
    private var waveBannerTimer = 2.6f

    var animTime = 0f
    var screenShake = 0f
    private var fireCooldown = 0f
    private var droneFireCooldown = 0f
    private var hyperBeamTickCooldown = 0f
    private var waveTransitionTimer = 0f
    private var bossSpawned = false
    private var bossEnragedAnnounced = false
    private var nextId = 1L

    val stars = List(85) { idx ->
        val layer = idx % 3
        StarParticle(
            x = Random.nextFloat(),
            y = Random.nextFloat(),
            speed = 0.08f + layer * 0.12f,
            radius = 1.2f + layer * 1.15f,
            alpha = 0.35f + layer * 0.25f,
            layer = layer
        )
    }

    val asteroids = MutableList(7) { idx ->
        val crystal = idx % 3 == 0
        AsteroidProp(
            x = Random.nextFloat(),
            y = Random.nextFloat() * 0.6f,
            speed = if (crystal) 0.09f else 0.045f + Random.nextFloat() * 0.04f,
            radiusNorm = if (crystal) 0.032f else 0.022f + Random.nextFloat() * 0.025f,
            shade = 0.22f + Random.nextFloat() * 0.14f,
            hp = if (crystal) 3 else 999,
            isCrystalHazard = crystal,
            angle = Random.nextFloat() * 6.28f,
            spinRate = (Random.nextFloat() - 0.5f) * 1.6f
        )
    }

    val playerBullets = mutableListOf<PlayerBullet>()
    val enemyBullets = mutableListOf<EnemyBullet>()
    val enemies = mutableListOf<EnemyShip>()
    val pickups = mutableListOf<PickupItem>()
    val particles = mutableListOf<ExplosionParticle>()
    val shockwaves = mutableListOf<ShockwaveRing>()
    val lightningArcs = mutableListOf<LightningArc>()
    val callouts = mutableListOf<FloatingCallout>()

    init {
        spawnWave(1)
    }

    fun switchWeapon(weapon: HeroWeapon) {
        activeWeapon = weapon
        soundEngine.playPowerUp()
        addCallout("${weapon.shortLabel} ARMED!", playerX, playerY - 0.07f, weapon.accentHex)
    }

    fun movePlayerBy(dxNorm: Float, dyNorm: Float) {
        if (isPaused || isFinished) return
        val newX = (playerX + dxNorm).coerceIn(0.08f, 0.92f)
        val newY = (playerY + dyNorm).coerceIn(0.22f, 0.90f)
        playerTilt = ((newX - playerX) * 28f).coerceIn(-1f, 1f)
        playerX = newX
        playerY = newY
    }

    fun activateShield(): Boolean {
        if (isPaused || isFinished || shieldCharge < 1f || shieldActiveRemaining > 0f) return false
        shieldCharge = 0f
        shieldActiveRemaining = 3.6f + (profile.shieldLevel - 1) * 0.45f
        soundEngine.playShieldPulse()
        addShockwave(playerX, playerY, 0.24f, profile.selectedSkin.trimHex)
        addCallout("AEGIS SHIELD ON", playerX, playerY - 0.07f, profile.selectedSkin.trimHex)
        return true
    }

    fun activateDroneSquad(): Boolean {
        if (isPaused || isFinished || droneCallCharge < 1f) return false
        droneCallCharge = 0f
        val extraSec = (profile.droneLevel - 1) * 0.8f
        wingmanActiveRemaining = 10.5f + extraSec
        magnetActiveRemaining = 8.5f + extraSec * 0.75f
        soundEngine.playPowerUp()
        addShockwave(playerX, playerY, 0.28f, 0xFF00E676)
        addCallout("WINGMAN & MAGNET ON!", playerX, playerY - 0.08f, 0xFF00E676)
        return true
    }

    fun activateOverdrive(): Boolean {
        if (isPaused || isFinished || overdriveCharge < 1f) return false
        overdriveCharge = 0f
        soundEngine.playOverdriveMissile()
        onHapticImpact()
        screenShake = 0.015f

        val missileCount = 5 + ((profile.overdriveLevel.toInt() - 1) / 2)
        for (i in 0 until missileCount) {
            val spread = (i - (missileCount - 1) / 2f) * 0.08f
            playerBullets.add(
                PlayerBullet(
                    id = nextId++,
                    x = (playerX + spread * 0.4f).coerceIn(0.06f, 0.94f),
                    y = playerY - 0.04f,
                    vx = spread * 1.4f,
                    vy = -1.25f,
                    damage = 5 + profile.overdriveLevel.toInt(),
                    isMissile = true
                )
            )
        }
        enemyBullets.removeAll { hypot(it.x - playerX, it.y - playerY) < 0.46f }
        addShockwave(playerX, playerY, 0.48f, 0xFFFF9100)
        addCallout("NOVA OVERDRIVE!", playerX, playerY - 0.08f, 0xFFFF9100)
        return true
    }

    fun update(dtRaw: Float) {
        if (isPaused || isFinished) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        animTime += dt
        playerTilt *= (1f - min(1f, dt * 10f))
        screenShake = (screenShake - dt * 0.045f).coerceAtLeast(0f)

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) {
                comboTimer = 0f
                comboMultiplier = 1
            }
        }
        if (invulnRemaining > 0f) invulnRemaining = (invulnRemaining - dt).coerceAtLeast(0f)
        if (shieldActiveRemaining > 0f) shieldActiveRemaining = (shieldActiveRemaining - dt).coerceAtLeast(0f)
        if (wingmanActiveRemaining > 0f) wingmanActiveRemaining = (wingmanActiveRemaining - dt).coerceAtLeast(0f)
        if (magnetActiveRemaining > 0f) magnetActiveRemaining = (magnetActiveRemaining - dt).coerceAtLeast(0f)
        if (hyperBeamRemaining > 0f) hyperBeamRemaining = (hyperBeamRemaining - dt).coerceAtLeast(0f)
        if (waveBannerTimer > 0f) {
            waveBannerTimer -= dt
            if (waveBannerTimer <= 0f) waveBannerText = null
        }

        val fuelFactor = 1f + (profile.fuelLevel - 1) * 0.08f
        val droneFactor = 1f + (profile.droneLevel - 1) * 0.09f
        if (shieldActiveRemaining <= 0f && shieldCharge < 1f) {
            shieldCharge = (shieldCharge + dt * 0.09f * fuelFactor).coerceAtMost(1f)
        }
        if (overdriveCharge < 1f) {
            overdriveCharge = (overdriveCharge + dt * 0.075f * fuelFactor).coerceAtMost(1f)
        }
        if (wingmanActiveRemaining <= 0f && droneCallCharge < 1f) {
            droneCallCharge = (droneCallCharge + dt * 0.085f * droneFactor).coerceAtMost(1f)
        }

        for (s in stars) {
            s.y += s.speed * dt
            if (s.y > 1.02f) {
                s.y = -0.02f
                s.x = Random.nextFloat()
            }
        }

        updateAsteroids(dt)

        fireCooldown -= dt
        if (fireCooldown <= 0f) {
            firePlayerWeapons()
            val weaponRateScale = when (activeWeapon) {
                HeroWeapon.TRI_RAIL_LANCE -> 1.25f
                HeroWeapon.TESLA_CHAIN_ARC -> 1.05f
                HeroWeapon.SOLAR_GATLING_BEAM -> 0.85f
                HeroWeapon.PLASMA_BLASTER -> 1.0f
            }
            val fireRate = ((0.19f - (profile.weaponLevel - 1) * 0.007f) * weaponRateScale).coerceAtLeast(0.09f)
            fireCooldown = fireRate
        }

        if (hyperBeamRemaining > 0f) {
            hyperBeamTickCooldown -= dt
            if (hyperBeamTickCooldown <= 0f) {
                applyHyperBeamTick()
                hyperBeamTickCooldown = 0.11f
            }
        }

        if (wingmanActiveRemaining > 0f) {
            droneFireCooldown -= dt
            if (droneFireCooldown <= 0f) {
                fireWingmanDrones()
                droneFireCooldown = 0.24f
            }
        }

        updatePlayerBullets(dt)
        updateEnemies(dt)
        updateEnemyBullets(dt)
        updatePickups(dt)
        updateVfx(dt)

        if (enemies.isEmpty() && !isFinished) {
            waveTransitionTimer += dt
            if (waveTransitionTimer >= 1.05f) {
                waveTransitionTimer = 0f
                if ((mode == GameMode.MISSION || mode == GameMode.BOSS_RUSH) && wave >= totalWaves && bossSpawned) {
                    finishGame(isVictory = true)
                } else {
                    wave += 1
                    spawnWave(wave)
                }
            }
        }
    }

    private fun applyHyperBeamTick() {
        val beamDmg = 2 + (profile.weaponLevel.toInt() / 2)
        val targets = enemies.filter { enemy ->
            enemy.y < playerY && abs(enemy.x - playerX) <= enemy.type.radiusNorm + 0.055f
        }
        for (target in targets) {
            damageEnemy(target, beamDmg, playerX, target.y, allowTeslaChain = false)
        }
        val rocks = asteroids.filter { rock ->
            rock.isCrystalHazard && rock.y in 0.04f..playerY && abs(rock.x - playerX) <= rock.radiusNorm + 0.05f
        }
        for (rock in rocks) {
            rock.hp -= beamDmg
            if (rock.hp <= 0) {
                spawnSparkBurst(rock.x, rock.y, 10, 0xFFFFC107)
                pickups.add(PickupItem(nextId++, PickupType.COIN, rock.x, rock.y))
                score += 150L
                respawnAsteroid(rock)
            }
        }
    }

    private fun updateAsteroids(dt: Float) {
        for (a in asteroids) {
            a.y += a.speed * dt
            a.angle += a.spinRate * dt
            if (a.y > 1.08f) {
                respawnAsteroid(a)
            } else if (a.isCrystalHazard && hypot(a.x - playerX, a.y - playerY) <= a.radiusNorm + playerRadius * 0.8f) {
                if (shieldActiveRemaining > 0f) {
                    respawnAsteroid(a)
                    coinsEarned += 20L
                    spawnSparkBurst(a.x, a.y, 12, 0xFF00E5FF)
                } else {
                    respawnAsteroid(a)
                    damagePlayer()
                }
            }
        }
    }

    private fun respawnAsteroid(a: AsteroidProp) {
        a.y = -0.08f - Random.nextFloat() * 0.2f
        a.x = Random.nextFloat()
        a.hp = if (a.isCrystalHazard) 3 else 999
    }

    private fun firePlayerWeapons() {
        val baseDmg = 1 + ((profile.weaponLevel.toInt() - 1) / 3)
        when (activeWeapon) {
            HeroWeapon.PLASMA_BLASTER -> {
                soundEngine.playLaser()
                when (weaponTier) {
                    1 -> playerBullets.add(PlayerBullet(nextId++, playerX, playerY - 0.05f, 0f, -1.35f, baseDmg))
                    2 -> {
                        playerBullets.add(PlayerBullet(nextId++, playerX - 0.022f, playerY - 0.04f, 0f, -1.38f, baseDmg))
                        playerBullets.add(PlayerBullet(nextId++, playerX + 0.022f, playerY - 0.04f, 0f, -1.38f, baseDmg))
                    }
                    3 -> {
                        playerBullets.add(PlayerBullet(nextId++, playerX, playerY - 0.055f, 0f, -1.42f, baseDmg + 1))
                        playerBullets.add(PlayerBullet(nextId++, playerX - 0.028f, playerY - 0.03f, -0.14f, -1.35f, baseDmg))
                        playerBullets.add(PlayerBullet(nextId++, playerX + 0.028f, playerY - 0.03f, 0.14f, -1.35f, baseDmg))
                    }
                    else -> {
                        playerBullets.add(PlayerBullet(nextId++, playerX - 0.014f, playerY - 0.055f, 0f, -1.46f, baseDmg + 1))
                        playerBullets.add(PlayerBullet(nextId++, playerX + 0.014f, playerY - 0.055f, 0f, -1.46f, baseDmg + 1))
                        playerBullets.add(PlayerBullet(nextId++, playerX - 0.035f, playerY - 0.025f, -0.22f, -1.35f, baseDmg))
                        playerBullets.add(PlayerBullet(nextId++, playerX + 0.035f, playerY - 0.025f, 0.22f, -1.35f, baseDmg))
                    }
                }
            }

            HeroWeapon.TRI_RAIL_LANCE -> {
                soundEngine.playRailgun()
                val pierce = 1 + (weaponTier / 2)
                val railDmg = baseDmg + 1
                playerBullets.add(
                    PlayerBullet(
                        id = nextId++,
                        x = playerX,
                        y = playerY - 0.06f,
                        vx = 0f,
                        vy = -1.78f,
                        damage = railDmg + 1,
                        weaponStyle = HeroWeapon.TRI_RAIL_LANCE,
                        pierceLeft = pierce
                    )
                )
                if (weaponTier >= 2) {
                    playerBullets.add(
                        PlayerBullet(
                            id = nextId++,
                            x = playerX - 0.03f,
                            y = playerY - 0.03f,
                            vx = -0.05f,
                            vy = -1.72f,
                            damage = railDmg,
                            weaponStyle = HeroWeapon.TRI_RAIL_LANCE,
                            pierceLeft = 1
                        )
                    )
                    playerBullets.add(
                        PlayerBullet(
                            id = nextId++,
                            x = playerX + 0.03f,
                            y = playerY - 0.03f,
                            vx = 0.05f,
                            vy = -1.72f,
                            damage = railDmg,
                            weaponStyle = HeroWeapon.TRI_RAIL_LANCE,
                            pierceLeft = 1
                        )
                    )
                }
            }

            HeroWeapon.TESLA_CHAIN_ARC -> {
                soundEngine.playTeslaZap()
                val streams = (weaponTier + 1).coerceIn(2, 4)
                for (i in 0 until streams) {
                    val spread = (i - (streams - 1) / 2f) * 0.035f
                    playerBullets.add(
                        PlayerBullet(
                            id = nextId++,
                            x = playerX + spread * 0.6f,
                            y = playerY - 0.045f,
                            vx = spread * 1.8f,
                            vy = -1.38f,
                            damage = baseDmg,
                            weaponStyle = HeroWeapon.TESLA_CHAIN_ARC
                        )
                    )
                }
            }

            HeroWeapon.SOLAR_GATLING_BEAM -> {
                soundEngine.playLaser()
                playerBullets.add(
                    PlayerBullet(
                        id = nextId++,
                        x = playerX - 0.015f,
                        y = playerY - 0.05f,
                        vx = 0f,
                        vy = -1.48f,
                        damage = baseDmg,
                        weaponStyle = HeroWeapon.SOLAR_GATLING_BEAM,
                        helixPhase = 0f,
                        helixAmp = 0.28f
                    )
                )
                playerBullets.add(
                    PlayerBullet(
                        id = nextId++,
                        x = playerX + 0.015f,
                        y = playerY - 0.05f,
                        vx = 0f,
                        vy = -1.48f,
                        damage = baseDmg,
                        weaponStyle = HeroWeapon.SOLAR_GATLING_BEAM,
                        helixPhase = PI.toFloat(),
                        helixAmp = 0.28f
                    )
                )
                if (weaponTier >= 2) {
                    playerBullets.add(
                        PlayerBullet(
                            id = nextId++,
                            x = playerX - 0.035f,
                            y = playerY - 0.02f,
                            vx = -0.26f,
                            vy = -1.32f,
                            damage = baseDmg,
                            weaponStyle = HeroWeapon.SOLAR_GATLING_BEAM
                        )
                    )
                    playerBullets.add(
                        PlayerBullet(
                            id = nextId++,
                            x = playerX + 0.035f,
                            y = playerY - 0.02f,
                            vx = 0.26f,
                            vy = -1.32f,
                            damage = baseDmg,
                            weaponStyle = HeroWeapon.SOLAR_GATLING_BEAM
                        )
                    )
                }
            }
        }
    }

    private fun fireWingmanDrones() {
        val dmg = 1 + (profile.droneLevel.toInt() / 3)
        val leftX = (playerX - 0.095f).coerceIn(0.03f, 0.97f)
        val rightX = (playerX + 0.095f).coerceIn(0.03f, 0.97f)
        val dy = playerY + 0.015f
        playerBullets.add(PlayerBullet(nextId++, leftX, dy - 0.03f, 0f, -1.4f, dmg, isDroneBolt = true))
        playerBullets.add(PlayerBullet(nextId++, rightX, dy - 0.03f, 0f, -1.4f, dmg, isDroneBolt = true))
    }

    private fun updatePlayerBullets(dt: Float) {
        val iterator = playerBullets.iterator()
        while (iterator.hasNext()) {
            val b = iterator.next()
            if (b.isMissile && enemies.isNotEmpty()) {
                val target = enemies.minByOrNull { hypot(it.x - b.x, it.y - b.y) }
                if (target != null) {
                    val dx = target.x - b.x
                    val dy = target.y - b.y
                    val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                    b.vx += (dx / dist) * 2.8f * dt
                    b.vy += (dy / dist) * 2.8f * dt
                }
            }
            if (b.helixAmp > 0f) {
                b.helixPhase += dt * 20f
                b.x += cos(b.helixPhase) * b.helixAmp * dt
            }
            b.x += b.vx * dt
            b.y += b.vy * dt
            if (b.y < -0.06f || b.x < -0.06f || b.x > 1.06f) {
                iterator.remove()
                continue
            }

            var hitEnemy: EnemyShip? = null
            for (e in enemies) {
                if (!b.hitEnemyIds.contains(e.id) &&
                    hypot(e.x - b.x, e.y - b.y) <= e.type.radiusNorm + (if (b.isMissile) 0.025f else 0.016f)
                ) {
                    hitEnemy = e
                    break
                }
            }
            if (hitEnemy != null) {
                b.hitEnemyIds.add(hitEnemy.id)
                if (b.pierceLeft > 0) {
                    b.pierceLeft -= 1
                } else {
                    iterator.remove()
                }
                damageEnemy(
                    enemy = hitEnemy,
                    dmg = b.damage,
                    hitX = b.x,
                    hitY = b.y,
                    allowTeslaChain = (b.weaponStyle == HeroWeapon.TESLA_CHAIN_ARC)
                )
                continue
            }

            var hitRock: AsteroidProp? = null
            for (a in asteroids) {
                if (a.isCrystalHazard && a.y > 0.04f && hypot(a.x - b.x, a.y - b.y) <= a.radiusNorm + 0.014f) {
                    hitRock = a
                    break
                }
            }
            if (hitRock != null) {
                if (b.pierceLeft > 0) {
                    b.pierceLeft -= 1
                } else {
                    iterator.remove()
                }
                hitRock.hp -= b.damage
                spawnSparkBurst(b.x, b.y, 4, 0xFF00E5FF)
                if (hitRock.hp <= 0) {
                    soundEngine.playExplosion(false)
                    spawnSparkBurst(hitRock.x, hitRock.y, 12, 0xFFFFC107)
                    addShockwave(hitRock.x, hitRock.y, 0.10f, 0xFF00E5FF)
                    pickups.add(PickupItem(nextId++, PickupType.COIN, hitRock.x, hitRock.y))
                    score += 150L
                    respawnAsteroid(hitRock)
                } else {
                    soundEngine.playEnemyHit()
                }
            }
        }
    }

    private fun damageEnemy(
        enemy: EnemyShip,
        dmg: Int,
        hitX: Float,
        hitY: Float,
        allowTeslaChain: Boolean = false
    ) {
        if (!enemies.contains(enemy)) return
        enemy.hp -= dmg
        enemy.hitFlashTimer = 0.07f
        spawnSparkBurst(hitX, hitY, 4, activeWeapon.accentHex)

        if (allowTeslaChain) {
            val chainTargets = enemies
                .filter { it.id != enemy.id && hypot(it.x - enemy.x, it.y - enemy.y) <= 0.28f }
                .sortedBy { hypot(it.x - enemy.x, it.y - enemy.y) }
                .take(2)
            for (chainTarget in chainTargets) {
                lightningArcs.add(
                    LightningArc(
                        x1 = enemy.x,
                        y1 = enemy.y,
                        x2 = chainTarget.x,
                        y2 = chainTarget.y,
                        life = 0.16f,
                        maxLife = 0.16f,
                        colorHex = 0xFFE040FB
                    )
                )
                damageEnemy(chainTarget, 1, chainTarget.x, chainTarget.y, allowTeslaChain = false)
            }
        }

        if (enemy.type == EnemyType.MOTHERSHIP_BOSS && !bossEnragedAnnounced && enemy.hp in 1 until (enemy.maxHp / 2)) {
            bossEnragedAnnounced = true
            waveBannerText = "BOSS ENRAGED!"
            waveBannerTimer = 1.6f
            addShockwave(enemy.x, enemy.y, 0.35f, 0xFFFF2A55)
        }

        if (enemy.hp <= 0 && enemies.contains(enemy)) {
            enemies.remove(enemy)
            kills += 1
            comboTimer = comboMaxDuration
            comboMultiplier = (comboMultiplier + 1).coerceAtMost(5)

            val eventMult = when (mode) {
                GameMode.SPECIAL_EVENT -> 2f
                GameMode.BOSS_RUSH -> 1.5f
                else -> 1f
            }
            val pts = (enemy.type.scoreValue * comboMultiplier * eventMult * diffScore).toLong()
            score += pts
            val coins = (pts / 12L).coerceAtLeast(12L)
            coinsEarned += coins
            overdriveCharge = (overdriveCharge + 0.05f).coerceAtMost(1f)
            droneCallCharge = (droneCallCharge + 0.04f).coerceAtMost(1f)

            val isBoss = enemy.type == EnemyType.MOTHERSHIP_BOSS
            soundEngine.playExplosion(isBoss)
            if (isBoss) {
                onHapticImpact()
                screenShake = 0.028f
                spawnSparkBurst(enemy.x, enemy.y, 48, 0xFFFF5722)
                addShockwave(enemy.x, enemy.y, 0.56f, 0xFFFF9100)
                val bossTitle = if (mode == GameMode.BOSS_RUSH) {
                    MissionCatalog.byId(bossRushRoster[(wave - 1).coerceIn(0, bossRushRoster.lastIndex)]).bossName
                } else {
                    missionDef.bossName
                }
                addCallout("$bossTitle DESTROYED!", 0.5f, enemy.y, 0xFFFFC107)
                if (mode == GameMode.BOSS_RUSH) {
                    pickups.add(PickupItem(nextId++, PickupType.RESCUE_POD, enemy.x - 0.05f, enemy.y))
                    pickups.add(PickupItem(nextId++, PickupType.REPAIR_HULL, enemy.x + 0.05f, enemy.y))
                }
            } else {
                spawnSparkBurst(enemy.x, enemy.y, 16, 0xFFFF9100)
                addShockwave(enemy.x, enemy.y, 0.14f, 0xFFFF5722)
            }

            if (enemy.type == EnemyType.CARRIER_POD || (mode == GameMode.SPECIAL_EVENT && Random.nextFloat() < 0.35f)) {
                pickups.add(PickupItem(nextId++, PickupType.RESCUE_POD, enemy.x, enemy.y, vy = 0.16f))
            } else {
                val roll = Random.nextFloat()
                when {
                    roll < 0.28f -> pickups.add(PickupItem(nextId++, PickupType.COIN, enemy.x, enemy.y))
                    roll < 0.35f -> pickups.add(PickupItem(nextId++, PickupType.WEAPON_BOOST, enemy.x, enemy.y))
                    roll < 0.41f -> pickups.add(PickupItem(nextId++, PickupType.MAGNET_PULSE, enemy.x, enemy.y))
                    roll < 0.46f -> pickups.add(PickupItem(nextId++, PickupType.WINGMAN_DRONE, enemy.x, enemy.y))
                    roll < 0.52f -> pickups.add(PickupItem(nextId++, PickupType.HYPER_BEAM_CORE, enemy.x, enemy.y))
                    roll < 0.57f && hp < maxHp -> pickups.add(PickupItem(nextId++, PickupType.REPAIR_HULL, enemy.x, enemy.y))
                }
            }
        } else {
            soundEngine.playEnemyHit()
        }
    }

    private fun updateEnemies(dt: Float) {
        val iter = enemies.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            e.phaseTimer += dt
            if (e.hitFlashTimer > 0f) e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)

            when (e.type) {
                EnemyType.MOTHERSHIP_BOSS -> {
                    val enraged = e.hp < e.maxHp * 0.5f
                    if (e.y < 0.21f) {
                        e.y += 0.14f * dt
                    } else {
                        val speed = if (enraged) 1.55f else 1.1f
                        e.x = (0.5f + sin(e.phaseTimer * speed) * 0.28f).coerceIn(0.18f, 0.82f)
                    }
                }
                EnemyType.RIFT_PHANTOM -> {
                    e.y += e.vy * diffSpeed * dt
                    e.x = (e.anchorX + sin(e.phaseTimer * 3.2f) * 0.13f).coerceIn(0.08f, 0.92f)
                }
                else -> {
                    e.y += e.vy * diffSpeed * dt
                    e.x = (e.x + e.vx * diffSpeed * dt + sin(e.phaseTimer * 2.1f) * 0.04f * dt).coerceIn(0.07f, 0.93f)
                }
            }

            if (e.y > 1.08f) {
                iter.remove()
                continue
            }

            e.fireTimer -= dt
            if (e.fireTimer <= 0f && e.y > 0.06f && e.y < 0.72f) {
                fireEnemyWeapon(e)
                val enragedFactor = if (e.type == EnemyType.MOTHERSHIP_BOSS && e.hp < e.maxHp * 0.5f) 0.78f else 1f
                e.fireTimer = ((e.type.fireIntervalSec * enragedFactor) / (1f + wave * 0.06f) / diffSpeed).coerceAtLeast(0.50f)
            }

            if (hypot(e.x - playerX, e.y - playerY) <= e.type.radiusNorm + playerRadius * 0.85f) {
                if (shieldActiveRemaining > 0f) {
                    if (e.type != EnemyType.MOTHERSHIP_BOSS) {
                        iter.remove()
                        kills += 1
                        score += e.type.scoreValue
                        soundEngine.playExplosion(false)
                        spawnSparkBurst(e.x, e.y, 16, 0xFF00E5FF)
                        addShockwave(e.x, e.y, 0.16f, 0xFF00E5FF)
                    }
                } else {
                    damagePlayer()
                    if (e.type != EnemyType.MOTHERSHIP_BOSS) {
                        iter.remove()
                        spawnSparkBurst(e.x, e.y, 14, 0xFFFF5722)
                    }
                }
            }
        }
    }

    private fun fireEnemyWeapon(e: EnemyShip) {
        when (e.type) {
            EnemyType.MOTHERSHIP_BOSS -> {
                val enraged = e.hp < e.maxHp * 0.5f
                val angles = if (enraged) {
                    listOf(-0.48f, -0.32f, -0.16f, 0f, 0.16f, 0.32f, 0.48f)
                } else {
                    listOf(-0.35f, -0.16f, 0f, 0.16f, 0.35f)
                }
                val speed = (if (enraged) 0.48f else 0.42f) * diffSpeed
                for (a in angles) {
                    enemyBullets.add(
                        EnemyBullet(
                            id = nextId++,
                            x = e.x + a * 0.14f,
                            y = e.y + 0.06f,
                            vx = sin(a) * speed,
                            vy = cos(a) * speed,
                            radius = 0.015f,
                            colorHex = if (enraged) 0xFFFF9100 else 0xFFFF2A55
                        )
                    )
                }
            }
            EnemyType.VOID_INTERCEPTOR -> {
                val speed = 0.48f * diffSpeed
                listOf(-0.14f, 0.14f).forEach { offset ->
                    enemyBullets.add(
                        EnemyBullet(
                            id = nextId++,
                            x = e.x + offset * 0.2f,
                            y = e.y + 0.03f,
                            vx = offset * 0.6f,
                            vy = speed,
                            radius = 0.013f,
                            colorHex = 0xFFE040FB
                        )
                    )
                }
            }
            EnemyType.SOLAR_CRUISER -> {
                val speed = 0.43f * diffSpeed
                listOf(-0.26f, 0f, 0.26f).forEach { angle ->
                    enemyBullets.add(
                        EnemyBullet(
                            id = nextId++,
                            x = e.x,
                            y = e.y + 0.04f,
                            vx = sin(angle) * speed,
                            vy = cos(angle) * speed,
                            radius = 0.014f,
                            colorHex = 0xFFFFAB00
                        )
                    )
                }
            }
            EnemyType.STINGER_WASP, EnemyType.RIFT_PHANTOM -> {
                val dx = playerX - e.x
                val dy = playerY - e.y
                val dist = hypot(dx, dy).coerceAtLeast(0.01f)
                val speed = 0.45f * diffSpeed
                enemyBullets.add(
                    EnemyBullet(
                        id = nextId++,
                        x = e.x,
                        y = e.y + 0.03f,
                        vx = (dx / dist) * speed,
                        vy = (dy / dist) * speed,
                        colorHex = 0xFFFF9100
                    )
                )
            }
            else -> {
                enemyBullets.add(
                    EnemyBullet(
                        id = nextId++,
                        x = e.x,
                        y = e.y + 0.03f,
                        vx = 0f,
                        vy = (0.39f + wave * 0.02f) * diffSpeed
                    )
                )
            }
        }
    }

    private fun updateEnemyBullets(dt: Float) {
        val iter = enemyBullets.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            b.x += b.vx * dt
            b.y += b.vy * dt
            if (b.y > 1.05f || b.y < -0.05f || b.x < -0.05f || b.x > 1.05f) {
                iter.remove()
                continue
            }

            if (shieldActiveRemaining > 0f) {
                if (hypot(b.x - playerX, b.y - playerY) <= playerRadius * 1.48f) {
                    iter.remove()
                    spawnSparkBurst(b.x, b.y, 4, 0xFF00E5FF)
                }
            } else if (hypot(b.x - playerX, b.y - playerY) <= playerRadius * 0.72f + b.radius) {
                iter.remove()
                damagePlayer()
            }
        }
    }

    private fun damagePlayer() {
        if (invulnRemaining > 0f || shieldActiveRemaining > 0f || isFinished) return
        hp -= 1
        comboMultiplier = 1
        comboTimer = 0f
        invulnRemaining = 1.4f
        weaponTier = (weaponTier - 1).coerceAtLeast(1)
        screenShake = 0.022f
        onHapticImpact()
        soundEngine.playExplosion(false)
        spawnSparkBurst(playerX, playerY, 22, 0xFFFF2A55)
        addShockwave(playerX, playerY, 0.22f, 0xFFFF2A55)

        if (hp <= 0) {
            finishGame(isVictory = false)
        }
    }

    private fun updatePickups(dt: Float) {
        val magnetRadius = 0.42f + (profile.droneLevel - 1) * 0.04f
        val iter = pickups.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.y += p.vy * dt
            p.pulse += dt

            if (magnetActiveRemaining > 0f) {
                val dx = playerX - p.x
                val dy = playerY - p.y
                val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                if (dist <= magnetRadius) {
                    val pull = 0.78f * dt
                    p.x += (dx / dist) * pull
                    p.y += (dy / dist) * pull
                }
            }

            if (p.y > 1.06f) {
                iter.remove()
                continue
            }
            if (hypot(p.x - playerX, p.y - playerY) <= playerRadius + 0.045f) {
                iter.remove()
                when (p.type) {
                    PickupType.COIN -> {
                        coinsEarned += 45L
                        score += 100L
                        soundEngine.playPowerUp()
                        addCallout("+45 COINS", p.x, p.y, 0xFFFFC107)
                    }
                    PickupType.RESCUE_POD -> {
                        rescued += 1
                        score += 500L
                        coinsEarned += 85L
                        overdriveCharge = (overdriveCharge + 0.24f).coerceAtMost(1f)
                        droneCallCharge = (droneCallCharge + 0.22f).coerceAtMost(1f)
                        soundEngine.playRescueChime()
                        addShockwave(p.x, p.y, 0.18f, 0xFF00E676)
                        addCallout("POD RESCUED! +500", p.x, p.y, 0xFF00E676)
                    }
                    PickupType.WEAPON_BOOST -> {
                        weaponTier = (weaponTier + 1).coerceAtMost(4)
                        score += 250L
                        soundEngine.playPowerUp()
                        addCallout("WEAPON LV $weaponTier!", p.x, p.y, 0xFF00E5FF)
                    }
                    PickupType.REPAIR_HULL -> {
                        hp = (hp + 1).coerceAtMost(maxHp)
                        soundEngine.playRescueChime()
                        addCallout("HULL REPAIRED", p.x, p.y, 0xFFFF2A55)
                    }
                    PickupType.MAGNET_PULSE -> {
                        magnetActiveRemaining = 9.0f + (profile.droneLevel - 1) * 0.6f
                        soundEngine.playShieldPulse()
                        addShockwave(playerX, playerY, 0.26f, 0xFFE040FB)
                        addCallout("MAGNET FIELD ON!", p.x, p.y, 0xFFE040FB)
                    }
                    PickupType.WINGMAN_DRONE -> {
                        wingmanActiveRemaining = 11.0f + (profile.droneLevel - 1) * 0.8f
                        soundEngine.playPowerUp()
                        addShockwave(playerX, playerY, 0.22f, 0xFF00E676)
                        addCallout("WINGMAN DRONES!", p.x, p.y, 0xFF00E676)
                    }
                    PickupType.HYPER_BEAM_CORE -> {
                        hyperBeamRemaining = 6.5f + (profile.weaponLevel - 1) * 0.35f
                        soundEngine.playOverdriveMissile()
                        addShockwave(playerX, playerY, 0.32f, 0xFFFFAB00)
                        addCallout("HYPER MEGA-BEAM!", p.x, p.y, 0xFFFFAB00)
                    }
                }
            }
        }
    }

    private fun updateVfx(dt: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }

        val sIter = shockwaves.iterator()
        while (sIter.hasNext()) {
            val s = sIter.next()
            s.life -= dt
            if (s.life <= 0f) sIter.remove()
        }

        val lIter = lightningArcs.iterator()
        while (lIter.hasNext()) {
            val arc = lIter.next()
            arc.life -= dt
            if (arc.life <= 0f) lIter.remove()
        }

        val cIter = callouts.iterator()
        while (cIter.hasNext()) {
            val c = cIter.next()
            c.y -= 0.065f * dt
            c.life -= dt
            if (c.life <= 0f) cIter.remove()
        }
    }

    private fun spawnWave(waveNum: Int) {
        if (mode == GameMode.BOSS_RUSH) {
            bossSpawned = true
            bossEnragedAnnounced = false
            val targetMissionId = bossRushRoster[(waveNum - 1).coerceIn(0, bossRushRoster.lastIndex)]
            val bossDef = MissionCatalog.byId(targetMissionId)
            waveBannerText = "BOSS $waveNum/${bossRushRoster.size}: ${bossDef.bossName}"
            waveBannerTimer = 2.6f
            val bossHp = 70 + waveNum * 28
            enemies.add(
                EnemyShip(
                    id = nextId++,
                    type = EnemyType.MOTHERSHIP_BOSS,
                    x = 0.5f,
                    y = -0.14f,
                    vx = 0f,
                    vy = 0f,
                    hp = bossHp,
                    maxHp = bossHp,
                    fireTimer = 1.2f
                )
            )
            enemies.add(
                EnemyShip(
                    id = nextId++,
                    type = EnemyType.CARRIER_POD,
                    x = 0.22f,
                    y = -0.09f,
                    vx = 0f,
                    vy = 0.09f,
                    hp = 4,
                    maxHp = 4,
                    fireTimer = 2.6f
                )
            )
            return
        }

        val isBossWave = (mode == GameMode.MISSION && waveNum == totalWaves) ||
            (mode != GameMode.MISSION && waveNum % 4 == 0)

        if (isBossWave) {
            bossSpawned = true
            bossEnragedAnnounced = false
            waveBannerText = "WARNING: ${missionDef.bossName}"
            waveBannerTimer = 2.8f
            val bossHp = (75 + waveNum * 22 + missionId * 22)
            enemies.add(
                EnemyShip(
                    id = nextId++,
                    type = EnemyType.MOTHERSHIP_BOSS,
                    x = 0.5f,
                    y = -0.14f,
                    vx = 0f,
                    vy = 0f,
                    hp = bossHp,
                    maxHp = bossHp,
                    fireTimer = 1.4f
                )
            )
            enemies.add(
                EnemyShip(
                    id = nextId++,
                    type = EnemyType.CARRIER_POD,
                    x = 0.2f,
                    y = -0.1f,
                    vx = 0f,
                    vy = 0.09f,
                    hp = 4,
                    maxHp = 4,
                    fireTimer = 2.8f
                )
            )
            return
        }

        waveBannerText = if (mode == GameMode.MISSION) {
            "WAVE $waveNum / $totalWaves"
        } else {
            "WAVE $waveNum"
        }
        waveBannerTimer = 2.0f

        val rows = min(3, 2 + waveNum / 3)
        val cols = 5
        val availableTypes = when {
            missionId >= 7 -> listOf(
                EnemyType.VOID_INTERCEPTOR,
                EnemyType.SOLAR_CRUISER,
                EnemyType.RIFT_PHANTOM,
                EnemyType.STINGER_WASP,
                EnemyType.CARRIER_POD
            )
            waveNum == 1 && missionId == 1 -> listOf(EnemyType.SCOUT_DRONE, EnemyType.CARRIER_POD)
            waveNum <= 2 && missionId <= 3 -> listOf(EnemyType.SCOUT_DRONE, EnemyType.STINGER_WASP, EnemyType.CARRIER_POD)
            else -> listOf(
                EnemyType.SCOUT_DRONE,
                EnemyType.STINGER_WASP,
                EnemyType.IRON_BEETLE,
                EnemyType.RIFT_PHANTOM,
                EnemyType.VOID_INTERCEPTOR,
                EnemyType.SOLAR_CRUISER,
                EnemyType.CARRIER_POD
            )
        }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val type = if (r == 0 && c == 2) {
                    EnemyType.CARRIER_POD
                } else {
                    availableTypes[(r * cols + c + waveNum) % availableTypes.size]
                }
                val xPos = 0.14f + c * 0.18f
                val yPos = -0.08f - r * 0.11f
                val scaledHp = type.baseHp + (waveNum - 1) / 2 + (missionId - 1) / 2
                enemies.add(
                    EnemyShip(
                        id = nextId++,
                        type = type,
                        x = xPos,
                        y = yPos,
                        vx = if (r % 2 == 0) 0.05f else -0.05f,
                        vy = 0.08f + min(0.08f, waveNum * 0.008f),
                        hp = scaledHp,
                        maxHp = scaledHp,
                        fireTimer = 1.0f + Random.nextFloat() * 1.8f,
                        anchorX = xPos
                    )
                )
            }
        }
    }

    private fun finishGame(isVictory: Boolean) {
        isFinished = true
        victory = isVictory
        if (isVictory && mode == GameMode.MISSION) {
            coinsEarned += missionDef.rewardCoins
            score += missionDef.rewardCoins * 2L
        } else if (isVictory && mode == GameMode.BOSS_RUSH) {
            coinsEarned += 2800L
            score += 6000L
        }
    }

    private fun spawnSparkBurst(x: Float, y: Float, count: Int, colorHex: Long) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = 0.08f + Random.nextFloat() * 0.34f
            particles.add(
                ExplosionParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    life = 0.28f + Random.nextFloat() * 0.25f,
                    maxLife = 0.53f,
                    radius = 3.5f + Random.nextFloat() * 5.5f,
                    colorHex = if (i % 3 == 0) 0xFFFFC107 else colorHex
                )
            )
        }
    }

    private fun addShockwave(x: Float, y: Float, maxRadiusNorm: Float, colorHex: Long) {
        shockwaves.add(
            ShockwaveRing(
                x = x,
                y = y,
                life = 0.38f,
                maxLife = 0.38f,
                maxRadiusNorm = maxRadiusNorm,
                colorHex = colorHex
            )
        )
    }

    private fun addCallout(text: String, x: Float, y: Float, colorHex: Long) {
        callouts.add(
            FloatingCallout(
                id = nextId++,
                text = text,
                x = x.coerceIn(0.18f, 0.82f),
                y = y.coerceIn(0.15f, 0.85f),
                life = 1.15f,
                maxLife = 1.15f,
                colorHex = colorHex
            )
        )
    }

    fun hudSnapshot(): GameHudSnapshot {
        val boss = enemies.firstOrNull { it.type == EnemyType.MOTHERSHIP_BOSS }
        val activeBossTitle = if (mode == GameMode.BOSS_RUSH) {
            MissionCatalog.byId(bossRushRoster[(wave - 1).coerceIn(0, bossRushRoster.lastIndex)]).bossName
        } else {
            missionDef.bossName
        }
        return GameHudSnapshot(
            mode = mode,
            missionId = missionId,
            score = score,
            comboMultiplier = comboMultiplier,
            comboTimerFraction = (comboTimer / comboMaxDuration).coerceIn(0f, 1f),
            wave = wave,
            totalWaves = totalWaves,
            hp = hp.coerceAtLeast(0),
            maxHp = maxHp,
            kills = kills,
            rescued = rescued,
            coinsEarned = coinsEarned,
            shieldCharge = shieldCharge,
            shieldActiveRemaining = shieldActiveRemaining,
            overdriveCharge = overdriveCharge,
            droneCallCharge = droneCallCharge,
            wingmanActiveRemaining = wingmanActiveRemaining,
            magnetActiveRemaining = magnetActiveRemaining,
            hyperBeamRemaining = hyperBeamRemaining,
            activeWeapon = activeWeapon,
            weaponTier = weaponTier,
            bossName = if (boss != null) activeBossTitle else null,
            bossHpFraction = boss?.let { it.hp.toFloat() / it.maxHp.toFloat() },
            waveBannerText = waveBannerText,
            isPaused = isPaused,
            isFinished = isFinished,
            victory = victory
        )
    }

    fun toRunPayload(): FlightRunPayload {
        val diamonds = when {
            victory && mode == GameMode.BOSS_RUSH -> 60L
            victory && mode == GameMode.MISSION -> missionDef.rewardDiamonds
            rescued >= 3 -> rescued.toLong() * 3L
            else -> (kills / 25L).toLong()
        }
        return FlightRunPayload(
            mode = mode,
            missionId = if (mode == GameMode.MISSION) missionId else 0,
            score = score,
            waveReached = wave,
            kills = kills,
            rescued = rescued,
            coinsEarned = coinsEarned,
            diamondsEarned = diamonds,
            victory = victory
        )
    }
}
