package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeLoopDao {
    @Query("SELECT * FROM active_life WHERE slotId = 1 LIMIT 1")
    fun observeActiveLife(): Flow<ActiveLifeEntity?>

    @Query("SELECT * FROM active_life WHERE slotId = 1 LIMIT 1")
    suspend fun getActiveLifeOnce(): ActiveLifeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActiveLife(entity: ActiveLifeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: TimeSnapshotEntity)

    @Query("SELECT * FROM time_snapshots WHERE lifeId = :lifeId AND ageMonths >= :minAgeMonths ORDER BY ageMonths DESC")
    fun observeSnapshots(lifeId: String, minAgeMonths: Int): Flow<List<TimeSnapshotEntity>>

    @Query("SELECT * FROM time_snapshots WHERE lifeId = :lifeId AND ageMonths = :ageMonths LIMIT 1")
    suspend fun getSnapshot(lifeId: String, ageMonths: Int): TimeSnapshotEntity?

    @Query("DELETE FROM time_snapshots WHERE lifeId = :lifeId AND ageMonths < :minAgeMonths")
    suspend fun trimOldSnapshots(lifeId: String, minAgeMonths: Int)

    @Query("DELETE FROM time_snapshots WHERE lifeId = :lifeId AND ageMonths > :maxAgeMonths")
    suspend fun deleteFutureSnapshots(lifeId: String, maxAgeMonths: Int)

    @Query("DELETE FROM time_snapshots WHERE lifeId != :keepLifeId")
    suspend fun clearOtherLifeSnapshots(keepLifeId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLegacy(entity: LegacyEntity)

    @Query("SELECT * FROM legacy_hall ORDER BY createdAtMs DESC")
    fun observeLegacies(): Flow<List<LegacyEntity>>
}
