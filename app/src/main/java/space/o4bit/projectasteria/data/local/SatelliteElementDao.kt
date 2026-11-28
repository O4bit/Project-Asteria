package space.o4bit.projectasteria.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SatelliteElementDao {
    @Query("SELECT * FROM satellite_elements ORDER BY noradId ASC")
    fun getAll(): Flow<List<SatelliteElementEntity>>

    @Query("SELECT * FROM satellite_elements ORDER BY noradId ASC")
    suspend fun getAllOnce(): List<SatelliteElementEntity>

    @Query("SELECT MAX(cachedAtMillis) FROM satellite_elements")
    suspend fun getLastCachedTime(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SatelliteElementEntity>)

    @Query("DELETE FROM satellite_elements")
    suspend fun clearAll()
}
