package com.convention.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Who a cost entry or settlement belongs to. Stored as its [name] in Room. */
enum class OwnerType {
    PARTY,
    WORKER
}

/**
 * A party (group) in the Convention tab.
 *
 * The party total is NO LONGER stored here — it is derived live from the
 * `cost_entries` ledger (see [PartyWithTotal]), so add/edit/delete/settle
 * operations always keep the displayed total correct.
 */
@Entity(tableName = "parties")
data class PartyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val memberCount: Int,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

/** A party row together with its accumulated ledger total. */
data class PartyWithTotal(
    @Embedded val party: PartyEntity,
    val totalCost: Long
)

/**
 * A worker in the Workers tab.
 *
 * [baseMonthlySalary] == 0 means "no base salary set".
 * Total consumed costs are derived from the ledger (see [WorkerWithTotal]);
 * remaining net pay = baseMonthlySalary - totalCost when a base salary exists.
 */
@Entity(tableName = "workers")
data class WorkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseMonthlySalary: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

/** A worker row together with total consumed costs from the ledger. */
data class WorkerWithTotal(
    @Embedded val worker: WorkerEntity,
    val totalCost: Long
)

/**
 * One single cost item in a party/worker ledger.
 *
 * Each item is its own row, so many costs can be logged on the same day.
 * [amount] is the charged amount: `unitCost * appliedMultiplier`, where the
 * multiplier is the party's member count when [multiplierApplied] is on
 * (Convention tab only) and 1 otherwise. The multiplier is snapshotted at
 * save time so later edits to a party's member count don't rewrite history.
 * [dateEpochDay] is `LocalDate.toEpochDay()` (for day grouping);
 * [timestamp] is the exact creation time in epoch millis.
 */
@Entity(
    tableName = "cost_entries",
    indices = [Index(value = ["ownerType", "ownerId", "dateEpochDay"])]
)
data class CostEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: String,
    val ownerId: Long,
    val description: String,
    val unitCost: Long,
    val amount: Long,
    val multiplierApplied: Boolean = false,
    val appliedMultiplier: Int = 1,
    val dateEpochDay: Long,
    val timestamp: Long = System.currentTimeMillis()
) {
    val owner: OwnerType get() = runCatching { OwnerType.valueOf(ownerType) }.getOrDefault(OwnerType.PARTY)
}

/**
 * A reusable one-tap cost preset chip, stored separately per tab
 * ([ownerType] PARTY for Convention, WORKER for Workers). Tapping a chip in
 * the Add Daily Cost sheet fills description + unit cost from [label]/[unitCost].
 */
@Entity(
    tableName = "cost_presets",
    indices = [Index(value = ["ownerType"])]
)
data class CostPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: String,
    val label: String,
    val unitCost: Long,
    val createdAt: Long = System.currentTimeMillis()
) {
    val owner: OwnerType get() = runCatching { OwnerType.valueOf(ownerType) }.getOrDefault(OwnerType.PARTY)
}

/**
 * A timestamped snapshot of a settled & cleared ledger, kept in the
 * Past Settlements archive. [snapshotJson] holds every cost item at settle
 * time (see SettlementSnapshot), so the archive stays viewable forever even
 * though the live ledger was reset to zero.
 * [dateFromEpochDay]/[dateToEpochDay] are null when the ledger was empty.
 */
@Entity(
    tableName = "settlements",
    indices = [Index(value = ["ownerType", "ownerId"])]
)
data class SettlementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: String,
    val ownerId: Long,
    val ownerName: String,
    val memberCount: Int = 0,
    val baseMonthlySalary: Long = 0L,
    val totalAmount: Long,
    val entryCount: Int,
    val dateFromEpochDay: Long? = null,
    val dateToEpochDay: Long? = null,
    val settledAt: Long = System.currentTimeMillis(),
    val snapshotJson: String
) {
    val owner: OwnerType get() = runCatching { OwnerType.valueOf(ownerType) }.getOrDefault(OwnerType.PARTY)
}
