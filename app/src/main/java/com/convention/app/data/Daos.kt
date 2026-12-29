package com.convention.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PartyDao {

    @Query(
        """
        SELECT parties.*, COALESCE(SUM(cost_entries.amount), 0) AS totalCost
        FROM parties
        LEFT JOIN cost_entries
          ON cost_entries.ownerType = 'PARTY' AND cost_entries.ownerId = parties.id
        WHERE parties.isActive = 1
        GROUP BY parties.id
        ORDER BY parties.createdAt DESC
        """
    )
    fun observeActivePartiesWithTotals(): Flow<List<PartyWithTotal>>

    @Query("SELECT * FROM parties WHERE id = :partyId LIMIT 1")
    fun observePartyById(partyId: Long): Flow<PartyEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(party: PartyEntity): Long

    @Update
    suspend fun update(party: PartyEntity)

    @Delete
    suspend fun delete(party: PartyEntity)

    @Query("DELETE FROM parties WHERE id = :partyId")
    suspend fun deleteById(partyId: Long)

    @Query("SELECT * FROM parties ORDER BY createdAt ASC")
    suspend fun getAllPartiesOnce(): List<PartyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(parties: List<PartyEntity>)

    @Query("DELETE FROM parties")
    suspend fun deleteAll()
}

@Dao
interface WorkerDao {

    @Query(
        """
        SELECT workers.*, COALESCE(SUM(cost_entries.amount), 0) AS totalCost
        FROM workers
        LEFT JOIN cost_entries
          ON cost_entries.ownerType = 'WORKER' AND cost_entries.ownerId = workers.id
        GROUP BY workers.id
        ORDER BY workers.createdAt DESC
        """
    )
    fun observeWorkersWithTotals(): Flow<List<WorkerWithTotal>>

    @Query("SELECT * FROM workers WHERE id = :workerId LIMIT 1")
    fun observeWorkerById(workerId: Long): Flow<WorkerEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(worker: WorkerEntity): Long

    @Update
    suspend fun update(worker: WorkerEntity)

    @Delete
    suspend fun delete(worker: WorkerEntity)

    @Query("DELETE FROM workers WHERE id = :workerId")
    suspend fun deleteById(workerId: Long)

    @Query("SELECT * FROM workers ORDER BY createdAt ASC")
    suspend fun getAllWorkersOnce(): List<WorkerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(workers: List<WorkerEntity>)

    @Query("DELETE FROM workers")
    suspend fun deleteAll()
}

@Dao
interface CostEntryDao {

    /** Newest day first; within a day, newest entry first. */
    @Query(
        """
        SELECT * FROM cost_entries
        WHERE ownerType = :ownerType AND ownerId = :ownerId
        ORDER BY dateEpochDay DESC, timestamp DESC
        """
    )
    fun observeEntriesForOwner(ownerType: String, ownerId: Long): Flow<List<CostEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CostEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<CostEntryEntity>)

    @Update
    suspend fun update(entry: CostEntryEntity)

    @Delete
    suspend fun delete(entry: CostEntryEntity)

    @Query("DELETE FROM cost_entries WHERE id = :entryId")
    suspend fun deleteById(entryId: Long)

    @Query(
        """
        DELETE FROM cost_entries
        WHERE ownerType = :ownerType AND ownerId = :ownerId AND dateEpochDay = :dateEpochDay
        """
    )
    suspend fun deleteForOwnerAndDate(ownerType: String, ownerId: Long, dateEpochDay: Long)

    @Query("DELETE FROM cost_entries WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun deleteForOwner(ownerType: String, ownerId: Long)

    @Query("SELECT * FROM cost_entries ORDER BY dateEpochDay ASC, timestamp ASC")
    suspend fun getAllEntriesOnce(): List<CostEntryEntity>

    @Query("DELETE FROM cost_entries")
    suspend fun deleteAll()
}

@Dao
interface SettlementDao {

    @Query("SELECT * FROM settlements ORDER BY settledAt DESC")
    fun observeAllSettlements(): Flow<List<SettlementEntity>>

    @Query(
        """
        SELECT * FROM settlements
        WHERE ownerType = :ownerType AND ownerId = :ownerId
        ORDER BY settledAt DESC
        """
    )
    fun observeSettlementsForOwner(ownerType: String, ownerId: Long): Flow<List<SettlementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(settlement: SettlementEntity): Long

    @Delete
    suspend fun delete(settlement: SettlementEntity)

    @Query("DELETE FROM settlements WHERE id = :settlementId")
    suspend fun deleteById(settlementId: Long)

    @Query("SELECT * FROM settlements ORDER BY settledAt ASC")
    suspend fun getAllSettlementsOnce(): List<SettlementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(settlements: List<SettlementEntity>)

    @Query("DELETE FROM settlements")
    suspend fun deleteAll()
}

@Dao
interface CostPresetDao {

    @Query("SELECT * FROM cost_presets WHERE ownerType = :ownerType ORDER BY createdAt ASC, id ASC")
    fun observePresetsForOwner(ownerType: String): Flow<List<CostPresetEntity>>

    @Query("SELECT COUNT(*) FROM cost_presets WHERE ownerType = :ownerType")
    suspend fun countForOwner(ownerType: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: CostPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<CostPresetEntity>)

    @Update
    suspend fun update(preset: CostPresetEntity)

    @Delete
    suspend fun delete(preset: CostPresetEntity)

    @Query("DELETE FROM cost_presets WHERE id = :presetId")
    suspend fun deleteById(presetId: Long)

    @Query("SELECT * FROM cost_presets ORDER BY ownerType ASC, createdAt ASC, id ASC")
    suspend fun getAllPresetsOnce(): List<CostPresetEntity>

    @Query("DELETE FROM cost_presets")
    suspend fun deleteAll()
}
