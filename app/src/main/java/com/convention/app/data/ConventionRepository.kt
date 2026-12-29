package com.convention.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ConventionRepository(private val database: AppDatabase) {

    private val partyDao: PartyDao = database.partyDao()
    private val workerDao: WorkerDao = database.workerDao()
    private val costDao: CostEntryDao = database.costEntryDao()
    private val settlementDao: SettlementDao = database.settlementDao()
    private val presetDao: CostPresetDao = database.costPresetDao()

    val activeParties: Flow<List<PartyWithTotal>> = partyDao.observeActivePartiesWithTotals()
    val workers: Flow<List<WorkerWithTotal>> = workerDao.observeWorkersWithTotals()
    val allSettlements: Flow<List<SettlementEntity>> = settlementDao.observeAllSettlements()

    fun partyById(partyId: Long): Flow<PartyEntity?> = partyDao.observePartyById(partyId)

    fun workerById(workerId: Long): Flow<WorkerEntity?> = workerDao.observeWorkerById(workerId)

    /** Newest day first (see CostEntryDao query). */
    fun entriesForOwner(ownerType: OwnerType, ownerId: Long): Flow<List<CostEntryEntity>> =
        costDao.observeEntriesForOwner(ownerType.name, ownerId)

    fun settlementsForOwner(ownerType: OwnerType, ownerId: Long): Flow<List<SettlementEntity>> =
        settlementDao.observeSettlementsForOwner(ownerType.name, ownerId)

    // ---------------------------------------------------------------- parties

    suspend fun addParty(name: String, memberCount: Int) {
        partyDao.insert(
            PartyEntity(
                name = name.trim(),
                memberCount = memberCount.coerceAtLeast(1)
            )
        )
    }

    suspend fun updateParty(party: PartyEntity, name: String, memberCount: Int) {
        partyDao.update(
            party.copy(
                name = name.trim(),
                memberCount = memberCount.coerceAtLeast(1)
            )
        )
    }

    /** Deletes the party and all of its live ledger entries (settlement snapshots are kept). */
    suspend fun deleteParty(partyId: Long) {
        database.withTransaction {
            costDao.deleteForOwner(OwnerType.PARTY.name, partyId)
            partyDao.deleteById(partyId)
        }
    }

    // ---------------------------------------------------------------- workers

    suspend fun addWorker(name: String, baseMonthlySalary: Long) {
        workerDao.insert(
            WorkerEntity(
                name = name.trim(),
                baseMonthlySalary = baseMonthlySalary.coerceAtLeast(0L)
            )
        )
    }

    suspend fun updateWorker(worker: WorkerEntity, name: String, baseMonthlySalary: Long) {
        workerDao.update(
            worker.copy(
                name = name.trim(),
                baseMonthlySalary = baseMonthlySalary.coerceAtLeast(0L)
            )
        )
    }

    /** Deletes the worker and all of its live ledger entries (settlement snapshots are kept). */
    suspend fun deleteWorker(workerId: Long) {
        database.withTransaction {
            costDao.deleteForOwner(OwnerType.WORKER.name, workerId)
            workerDao.deleteById(workerId)
        }
    }

    // ------------------------------------------------------------- cost ledger

    /**
     * Charged amount for a new/edited entry. The ×member-count multiplier
     * only applies to parties (Convention tab); workers always charge 1×.
     */
    fun chargedAmount(
        ownerType: OwnerType,
        unitCost: Long,
        multiply: Boolean,
        partyMemberCount: Int
    ): Long {
        val multiplier = if (multiply && ownerType == OwnerType.PARTY) {
            partyMemberCount.coerceAtLeast(1)
        } else {
            1
        }
        return unitCost * multiplier
    }

    suspend fun addCost(
        ownerType: OwnerType,
        ownerId: Long,
        description: String,
        unitCost: Long,
        date: LocalDate,
        multiply: Boolean,
        partyMemberCount: Int
    ) {
        val multiplier = if (multiply && ownerType == OwnerType.PARTY) {
            partyMemberCount.coerceAtLeast(1)
        } else {
            1
        }
        costDao.insert(
            CostEntryEntity(
                ownerType = ownerType.name,
                ownerId = ownerId,
                description = description.trim(),
                unitCost = unitCost,
                amount = unitCost * multiplier,
                multiplierApplied = multiplier > 1,
                appliedMultiplier = multiplier,
                dateEpochDay = date.toEpochDay(),
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateCost(
        entry: CostEntryEntity,
        description: String,
        unitCost: Long,
        date: LocalDate,
        multiply: Boolean,
        partyMemberCount: Int
    ) {
        val multiplier = if (multiply && entry.owner == OwnerType.PARTY) {
            partyMemberCount.coerceAtLeast(1)
        } else {
            1
        }
        costDao.update(
            entry.copy(
                description = description.trim(),
                unitCost = unitCost,
                amount = unitCost * multiplier,
                multiplierApplied = multiplier > 1,
                appliedMultiplier = multiplier,
                dateEpochDay = date.toEpochDay()
            )
        )
    }

    suspend fun deleteCost(entry: CostEntryEntity) {
        costDao.deleteById(entry.id)
    }

    /** Deletes every entry of [entries] (used for delete-entire-day). */
    suspend fun deleteCosts(entries: List<CostEntryEntity>) {
        database.withTransaction {
            entries.forEach { costDao.deleteById(it.id) }
        }
    }

    /** Re-inserts previously deleted entries with their original ids (Undo). */
    suspend fun restoreCosts(entries: List<CostEntryEntity>) {
        if (entries.isNotEmpty()) costDao.insertAll(entries)
    }

    // ---------------------------------------------------------------- settlements

    /**
     * Snapshots [entries] into the settlements archive and clears the live
     * ledger, atomically. Returns the saved settlement (with its new id).
     */
    suspend fun settleAndClear(
        ownerType: OwnerType,
        ownerId: Long,
        ownerName: String,
        memberCount: Int,
        baseMonthlySalary: Long,
        entries: List<CostEntryEntity>
    ): SettlementEntity {
        val settlement = SettlementEntity(
            ownerType = ownerType.name,
            ownerId = ownerId,
            ownerName = ownerName,
            memberCount = memberCount,
            baseMonthlySalary = baseMonthlySalary,
            totalAmount = entries.sumOf { it.amount },
            entryCount = entries.size,
            dateFromEpochDay = entries.minOfOrNull { it.dateEpochDay },
            dateToEpochDay = entries.maxOfOrNull { it.dateEpochDay },
            settledAt = System.currentTimeMillis(),
            snapshotJson = SettlementSnapshot.fromEntries(entries)
        )
        return database.withTransaction {
            val newId = settlementDao.insert(settlement)
            costDao.deleteForOwner(ownerType.name, ownerId)
            settlement.copy(id = newId)
        }
    }

    /** Undoes a settle: removes the archive snapshot and brings the entries back. */
    suspend fun undoSettlement(settlement: SettlementEntity, entries: List<CostEntryEntity>) {
        database.withTransaction {
            settlementDao.deleteById(settlement.id)
            if (entries.isNotEmpty()) costDao.insertAll(entries)
        }
    }

    suspend fun deleteSettlement(settlement: SettlementEntity) {
        settlementDao.deleteById(settlement.id)
    }

    // ------------------------------------------------------------------- presets

    fun presetsForOwner(ownerType: OwnerType): Flow<List<CostPresetEntity>> =
        presetDao.observePresetsForOwner(ownerType.name)

    suspend fun addPreset(ownerType: OwnerType, label: String, unitCost: Long) {
        presetDao.insert(
            CostPresetEntity(
                ownerType = ownerType.name,
                label = label.trim(),
                unitCost = unitCost.coerceAtLeast(0L)
            )
        )
    }

    suspend fun updatePreset(preset: CostPresetEntity, label: String, unitCost: Long) {
        presetDao.update(
            preset.copy(
                label = label.trim(),
                unitCost = unitCost.coerceAtLeast(0L)
            )
        )
    }

    suspend fun deletePreset(preset: CostPresetEntity) {
        presetDao.deleteById(preset.id)
    }

    /**
     * Seeds the starter chips (Daily Meal / Equipment Fee / Transport) once,
     * separately for each tab. Guarded by a SharedPreferences flag in the
     * Application so deleting all presets later does not bring them back.
     */
    suspend fun seedDefaultPresetsIfNeeded() {
        val defaults = listOf(
            "Daily Meal" to 500L,
            "Transport" to 200L,
            "Equipment Fee" to 1000L
        )
        database.withTransaction {
            OwnerType.entries.forEach { ownerType ->
                if (presetDao.countForOwner(ownerType.name) == 0) {
                    defaults.forEach { (label, price) ->
                        presetDao.insert(
                            CostPresetEntity(
                                ownerType = ownerType.name,
                                label = label,
                                unitCost = price
                            )
                        )
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------- backup

    /** Builds the full offline JSON backup of every table. */
    suspend fun buildBackupJson(currencyCode: String): String = BackupJson.build(
        currencyCode = currencyCode,
        parties = partyDao.getAllPartiesOnce(),
        workers = workerDao.getAllWorkersOnce(),
        costEntries = costDao.getAllEntriesOnce(),
        presets = presetDao.getAllPresetsOnce(),
        settlements = settlementDao.getAllSettlementsOnce()
    )

    /** Replaces ALL current data with a parsed backup, atomically. */
    suspend fun restoreBackup(backup: ParsedBackup) {
        database.withTransaction {
            costDao.deleteAll()
            settlementDao.deleteAll()
            presetDao.deleteAll()
            partyDao.deleteAll()
            workerDao.deleteAll()

            if (backup.parties.isNotEmpty()) partyDao.insertAll(backup.parties)
            if (backup.workers.isNotEmpty()) workerDao.insertAll(backup.workers)
            if (backup.costEntries.isNotEmpty()) costDao.insertAll(backup.costEntries)
            if (backup.presets.isNotEmpty()) presetDao.insertAll(backup.presets)
            if (backup.settlements.isNotEmpty()) settlementDao.insertAll(backup.settlements)
        }
    }
}
