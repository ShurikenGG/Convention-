package com.convention.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.convention.app.ConventionApplication
import com.convention.app.data.AppCurrency
import com.convention.app.data.BackupJson
import com.convention.app.data.CostEntryEntity
import com.convention.app.data.CostPresetEntity
import com.convention.app.data.ParsedBackup
import com.convention.app.data.OwnerType
import com.convention.app.data.PartyEntity
import com.convention.app.data.PartyWithTotal
import com.convention.app.data.SettlementEntity
import com.convention.app.data.WorkerEntity
import com.convention.app.data.WorkerWithTotal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class ConventionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ConventionApplication
    private val repository = app.repository
    private val currencyRepository = app.currencyRepository

    val currency: StateFlow<AppCurrency> = currencyRepository.currencyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppCurrency.DA
    )

    /** Active parties with ledger totals computed in SQL. */
    val parties: StateFlow<List<PartyWithTotal>> = repository.activeParties.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    /** Workers with consumed-cost totals computed from the ledger in SQL. */
    val workers: StateFlow<List<WorkerWithTotal>> = repository.workers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val allSettlements: StateFlow<List<SettlementEntity>> = repository.allSettlements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun setCurrency(currency: AppCurrency) {
        viewModelScope.launch { currencyRepository.setCurrency(currency) }
    }

    // ------------------------------------------------------------------ parties

    fun addParty(name: String, memberCount: Int) {
        viewModelScope.launch { repository.addParty(name, memberCount) }
    }

    fun updateParty(party: PartyEntity, name: String, memberCount: Int) {
        viewModelScope.launch { repository.updateParty(party, name, memberCount) }
    }

    fun deleteParty(party: PartyEntity) {
        viewModelScope.launch { repository.deleteParty(party.id) }
    }

    fun partyFlow(partyId: Long): Flow<PartyEntity?> = repository.partyById(partyId)

    // ------------------------------------------------------------------ workers

    fun addWorker(name: String, baseMonthlySalary: Long) {
        viewModelScope.launch { repository.addWorker(name, baseMonthlySalary) }
    }

    fun updateWorker(worker: WorkerEntity, name: String, baseMonthlySalary: Long) {
        viewModelScope.launch { repository.updateWorker(worker, name, baseMonthlySalary) }
    }

    fun deleteWorker(worker: WorkerEntity) {
        viewModelScope.launch { repository.deleteWorker(worker.id) }
    }

    fun workerFlow(workerId: Long): Flow<WorkerEntity?> = repository.workerById(workerId)

    // -------------------------------------------------------------------- costs

    fun entriesFlow(ownerType: OwnerType, ownerId: Long): Flow<List<CostEntryEntity>> =
        repository.entriesForOwner(ownerType, ownerId)

    fun addCost(
        ownerType: OwnerType,
        ownerId: Long,
        description: String,
        unitCost: Long,
        date: LocalDate,
        multiply: Boolean,
        partyMemberCount: Int
    ) {
        viewModelScope.launch {
            repository.addCost(ownerType, ownerId, description, unitCost, date, multiply, partyMemberCount)
        }
    }

    fun updateCost(
        entry: CostEntryEntity,
        description: String,
        unitCost: Long,
        date: LocalDate,
        multiply: Boolean,
        partyMemberCount: Int
    ) {
        viewModelScope.launch {
            repository.updateCost(entry, description, unitCost, date, multiply, partyMemberCount)
        }
    }

    fun deleteCost(entry: CostEntryEntity) {
        viewModelScope.launch { repository.deleteCost(entry) }
    }

    fun deleteCosts(entries: List<CostEntryEntity>) {
        viewModelScope.launch { repository.deleteCosts(entries) }
    }

    fun restoreCosts(entries: List<CostEntryEntity>) {
        viewModelScope.launch { repository.restoreCosts(entries) }
    }

    // --------------------------------------------------------------- settlements

    fun settlementsFlow(ownerType: OwnerType, ownerId: Long): Flow<List<SettlementEntity>> =
        repository.settlementsForOwner(ownerType, ownerId)

    /**
     * Snapshots the live ledger into the archive and clears it.
     * Returns the saved settlement so the UI can offer Undo for a few seconds.
     */
    suspend fun settleAccount(
        ownerType: OwnerType,
        ownerId: Long,
        ownerName: String,
        memberCount: Int,
        baseMonthlySalary: Long,
        entries: List<CostEntryEntity>
    ): SettlementEntity = repository.settleAndClear(
        ownerType = ownerType,
        ownerId = ownerId,
        ownerName = ownerName,
        memberCount = memberCount,
        baseMonthlySalary = baseMonthlySalary,
        entries = entries
    )

    fun undoSettlement(settlement: SettlementEntity, entries: List<CostEntryEntity>) {
        viewModelScope.launch { repository.undoSettlement(settlement, entries) }
    }

    fun deleteSettlement(settlement: SettlementEntity) {
        viewModelScope.launch { repository.deleteSettlement(settlement) }
    }

    // ------------------------------------------------------------------- presets

    fun presetsFlow(ownerType: OwnerType): Flow<List<CostPresetEntity>> =
        repository.presetsForOwner(ownerType)

    fun addPreset(ownerType: OwnerType, label: String, unitCost: Long) {
        viewModelScope.launch { repository.addPreset(ownerType, label, unitCost) }
    }

    fun updatePreset(preset: CostPresetEntity, label: String, unitCost: Long) {
        viewModelScope.launch { repository.updatePreset(preset, label, unitCost) }
    }

    fun deletePreset(preset: CostPresetEntity) {
        viewModelScope.launch { repository.deletePreset(preset) }
    }

    // -------------------------------------------------------------------- backup

    /** Full JSON backup of all tables, using the currently selected currency. */
    suspend fun exportBackupJson(): String = repository.buildBackupJson(currency.value.code)

    /** Parses a backup file without touching the database (for the confirm dialog). */
    fun parseBackup(json: String): Result<ParsedBackup> = runCatching { BackupJson.parse(json) }

    /** Replaces all data with [backup] and restores its currency setting. */
    fun restoreBackup(backup: ParsedBackup, onResult: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                repository.restoreBackup(backup)
                backup.currencyCode?.let { code ->
                    currencyRepository.setCurrency(AppCurrency.fromCode(code))
                }
            }.fold(
                onSuccess = {
                    onResult(
                        "Backup restored: ${backup.parties.size} parties, ${backup.workers.size} workers, " +
                            "${backup.costEntries.size} costs, ${backup.presets.size} presets, " +
                            "${backup.settlements.size} settlements."
                    )
                },
                onFailure = { error -> onResult("Import failed: ${error.message ?: "could not restore backup"}") }
            )
        }
    }
}
