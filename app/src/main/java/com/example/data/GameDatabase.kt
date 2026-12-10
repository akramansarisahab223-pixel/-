package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "pilot_profile")
data class PilotProfileEntity(
    @PrimaryKey val id: Int = 1,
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
    val difficultyName: String = DifficultyMode.VETERAN.name,
    val selectedSkinName: String = ShipSkin.COBALT_VIPER.name,
    val unlockedSkinsCsv: String = ShipSkin.COBALT_VIPER.name,
    val selectedWeaponName: String = HeroWeapon.TRI_RAIL_LANCE.name,
    val unlockedWeaponsCsv: String = "${HeroWeapon.PLASMA_BLASTER.name},${HeroWeapon.TRI_RAIL_LANCE.name}",
    val unlockedAchievementsCsv: String = ""
)

@Entity(tableName = "flight_runs")
data class FlightRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mode: String,
    val missionId: Long,
    val score: Long,
    val waveReached: Long,
    val kills: Long,
    val rescued: Long,
    val coinsEarned: Long,
    val victory: Boolean,
    val timestampMs: Long
)

@Dao
interface GameDao {
    @Query("SELECT * FROM pilot_profile WHERE id = 1")
    fun observeProfile(): Flow<PilotProfileEntity?>

    @Query("SELECT * FROM pilot_profile WHERE id = 1")
    suspend fun getProfile(): PilotProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PilotProfileEntity)

    @Query("SELECT * FROM flight_runs ORDER BY timestampMs DESC LIMIT 30")
    fun observeRecentRuns(): Flow<List<FlightRunEntity>>

    @Query("SELECT * FROM flight_runs ORDER BY score DESC LIMIT 25")
    fun observeTopScores(): Flow<List<FlightRunEntity>>

    @Insert
    suspend fun insertRun(run: FlightRunEntity)
}

@Database(
    entities = [PilotProfileEntity::class, FlightRunEntity::class],
    version = 3,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pilot_profile ADD COLUMN droneLevel INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE pilot_profile ADD COLUMN lastFreeSpinMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pilot_profile ADD COLUMN selectedWeaponName TEXT NOT NULL DEFAULT 'TRI_RAIL_LANCE'")
                db.execSQL("ALTER TABLE pilot_profile ADD COLUMN unlockedWeaponsCsv TEXT NOT NULL DEFAULT 'PLASMA_BLASTER,TRI_RAIL_LANCE'")
            }
        }

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "sky_rescue_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
