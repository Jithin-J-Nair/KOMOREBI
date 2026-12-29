package jp.komorebi.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey val placeId: String,
    val savedAtEpochMillis: Long
)

@Entity(tableName = "journeys")
data class JourneyEntity(
    @PrimaryKey val journeyId: String,
    val name: String,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "journey_places",
    primaryKeys = ["journeyId", "placeId"],
    foreignKeys = [
        ForeignKey(
            entity = JourneyEntity::class,
            parentColumns = ["journeyId"],
            childColumns = ["journeyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("journeyId"), Index("placeId")]
)
data class JourneyPlaceEntity(
    val journeyId: String,
    val placeId: String,
    val position: Int
)

@Dao
interface KomorebiDao {
    @Query("SELECT * FROM saved_places ORDER BY savedAtEpochMillis DESC")
    fun observeSavedPlaces(): Flow<List<SavedPlaceEntity>>

    @Query("SELECT * FROM journeys ORDER BY createdAtEpochMillis DESC")
    fun observeJourneys(): Flow<List<JourneyEntity>>

    @Query("SELECT * FROM journey_places WHERE journeyId = :journeyId ORDER BY position ASC")
    fun observeJourneyPlaces(journeyId: String): Flow<List<JourneyPlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSavedPlaces(items: List<SavedPlaceEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertJourneys(items: List<JourneyEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertJourneyPlaces(items: List<JourneyPlaceEntity>)

    @Query("INSERT OR REPLACE INTO saved_places(placeId, savedAtEpochMillis) VALUES(:placeId, :savedAt)")
    suspend fun savePlace(placeId: String, savedAt: Long)

    @Query("DELETE FROM saved_places WHERE placeId = :placeId")
    suspend fun removeSavedPlace(placeId: String)

    @Query("DELETE FROM journey_places WHERE journeyId = :journeyId AND placeId = :placeId")
    suspend fun removeJourneyPlace(journeyId: String, placeId: String)
}

@Database(
    entities = [SavedPlaceEntity::class, JourneyEntity::class, JourneyPlaceEntity::class],
    version = 1,
    exportSchema = true
)
abstract class KomorebiDatabase : RoomDatabase() {
    abstract fun komorebiDao(): KomorebiDao

    companion object {
        @Volatile private var instance: KomorebiDatabase? = null

        fun get(context: Context): KomorebiDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KomorebiDatabase::class.java,
                    "komorebi.db"
                ).build().also { instance = it }
            }
    }
}

/**
 * Imports the old SharedPreferences format exactly once. The completion marker is written
 * only after the Room transaction commits, so an interrupted import can safely be retried.
 */
object LegacyPreferencesMigration {
    private const val PREFS = "komorebi-local"
    private const val MIGRATION_MARKER = "room-migration-v1-complete"

    suspend fun migrateIfNeeded(context: Context, database: KomorebiDatabase) {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (preferences.getBoolean(MIGRATION_MARKER, false)) return

        val saved = preferences.getStringSet("saved", emptySet()).orEmpty().toSet()
        val journeyNames = preferences.getStringSet("trips", emptySet()).orEmpty().toSet()
        val legacyLinks = preferences.getStringSet("trip-places", emptySet()).orEmpty().toSet()
        val now = System.currentTimeMillis()
        val journeys = journeyNames.map { name ->
            JourneyEntity(stableJourneyId(name), name, now)
        }
        val journeyIds = journeyNames.associateWith(::stableJourneyId)
        val journeyPlaces = legacyLinks.mapNotNull { link ->
            val parts = link.split('|', limit = 2)
            if (parts.size != 2 || parts[0] !in journeyIds) null
            else JourneyPlaceEntity(journeyIds.getValue(parts[0]), parts[1], 0)
        }.distinctBy { it.journeyId to it.placeId }

        database.withTransaction {
            database.komorebiDao().insertSavedPlaces(saved.map { SavedPlaceEntity(it, now) })
            database.komorebiDao().insertJourneys(journeys)
            database.komorebiDao().insertJourneyPlaces(journeyPlaces)
        }
        preferences.edit().putBoolean(MIGRATION_MARKER, true).apply()
    }

    internal fun stableJourneyId(name: String): String =
        java.util.UUID.nameUUIDFromBytes(name.toByteArray(Charsets.UTF_8)).toString()
}
