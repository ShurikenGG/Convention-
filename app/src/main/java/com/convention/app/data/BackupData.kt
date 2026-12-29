package com.convention.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Everything parsed from a backup file, ready to restore transactionally. */
data class ParsedBackup(
    val currencyCode: String?,
    val parties: List<PartyEntity>,
    val workers: List<WorkerEntity>,
    val costEntries: List<CostEntryEntity>,
    val presets: List<CostPresetEntity>,
    val settlements: List<SettlementEntity>
) {
    val totalRecords: Int
        get() = parties.size + workers.size + costEntries.size + presets.size + settlements.size
}

/**
 * Offline JSON backup format (plain file, no network/server involved):
 * ```json
 * {
 *   "app": "Convention", "backupVersion": 1, "exportedAt": 123,
 *   "currency": "DA",
 *   "parties": [...], "workers": [...], "costEntries": [...],
 *   "presets": [...], "settlements": [...]
 * }
 * ```
 * Original row ids are preserved so ledger/settlement links stay intact.
 */
object BackupJson {

    const val BACKUP_VERSION = 1

    fun build(
        currencyCode: String,
        parties: List<PartyEntity>,
        workers: List<WorkerEntity>,
        costEntries: List<CostEntryEntity>,
        presets: List<CostPresetEntity>,
        settlements: List<SettlementEntity>
    ): String {
        val root = JSONObject()
            .put("app", "Convention")
            .put("backupVersion", BACKUP_VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("currency", currencyCode)

        val partiesArray = JSONArray()
        parties.forEach { party ->
            partiesArray.put(
                JSONObject()
                    .put("id", party.id)
                    .put("name", party.name)
                    .put("memberCount", party.memberCount)
                    .put("isActive", party.isActive)
                    .put("createdAt", party.createdAt)
            )
        }
        root.put("parties", partiesArray)

        val workersArray = JSONArray()
        workers.forEach { worker ->
            workersArray.put(
                JSONObject()
                    .put("id", worker.id)
                    .put("name", worker.name)
                    .put("baseMonthlySalary", worker.baseMonthlySalary)
                    .put("createdAt", worker.createdAt)
            )
        }
        root.put("workers", workersArray)

        val costsArray = JSONArray()
        costEntries.forEach { entry ->
            costsArray.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("ownerType", entry.ownerType)
                    .put("ownerId", entry.ownerId)
                    .put("description", entry.description)
                    .put("unitCost", entry.unitCost)
                    .put("amount", entry.amount)
                    .put("multiplierApplied", entry.multiplierApplied)
                    .put("appliedMultiplier", entry.appliedMultiplier)
                    .put("dateEpochDay", entry.dateEpochDay)
                    .put("timestamp", entry.timestamp)
            )
        }
        root.put("costEntries", costsArray)

        val presetsArray = JSONArray()
        presets.forEach { preset ->
            presetsArray.put(
                JSONObject()
                    .put("id", preset.id)
                    .put("ownerType", preset.ownerType)
                    .put("label", preset.label)
                    .put("unitCost", preset.unitCost)
                    .put("createdAt", preset.createdAt)
            )
        }
        root.put("presets", presetsArray)

        val settlementsArray = JSONArray()
        settlements.forEach { settlement ->
            settlementsArray.put(
                JSONObject()
                    .put("id", settlement.id)
                    .put("ownerType", settlement.ownerType)
                    .put("ownerId", settlement.ownerId)
                    .put("ownerName", settlement.ownerName)
                    .put("memberCount", settlement.memberCount)
                    .put("baseMonthlySalary", settlement.baseMonthlySalary)
                    .put("totalAmount", settlement.totalAmount)
                    .put("entryCount", settlement.entryCount)
                    .put("dateFromEpochDay", settlement.dateFromEpochDay ?: JSONObject.NULL)
                    .put("dateToEpochDay", settlement.dateToEpochDay ?: JSONObject.NULL)
                    .put("settledAt", settlement.settledAt)
                    .put("snapshotJson", settlement.snapshotJson)
            )
        }
        root.put("settlements", settlementsArray)

        return root.toString(2)
    }

    /**
     * Parses a backup file. Throws [IllegalArgumentException] with a
     * user-facing message when the file is not a Convention backup.
     */
    fun parse(json: String): ParsedBackup {
        val root = runCatching { JSONObject(json) }.getOrElse {
            throw IllegalArgumentException("This file is not valid JSON.")
        }
        if (root.optString("app") != "Convention") {
            throw IllegalArgumentException("This is not a Convention backup file.")
        }

        val parties = mutableListOf<PartyEntity>()
        root.optJSONArray("parties")?.let { array ->
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                parties += PartyEntity(
                    id = obj.optLong("id"),
                    name = obj.optString("name"),
                    memberCount = obj.optInt("memberCount", 1).coerceAtLeast(1),
                    isActive = obj.optBoolean("isActive", true),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val workers = mutableListOf<WorkerEntity>()
        root.optJSONArray("workers")?.let { array ->
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                workers += WorkerEntity(
                    id = obj.optLong("id"),
                    name = obj.optString("name"),
                    baseMonthlySalary = obj.optLong("baseMonthlySalary"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val costEntries = mutableListOf<CostEntryEntity>()
        root.optJSONArray("costEntries")?.let { array ->
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                costEntries += CostEntryEntity(
                    id = obj.optLong("id"),
                    ownerType = obj.optString("ownerType", OwnerType.PARTY.name),
                    ownerId = obj.optLong("ownerId"),
                    description = obj.optString("description"),
                    unitCost = obj.optLong("unitCost"),
                    amount = obj.optLong("amount"),
                    multiplierApplied = obj.optBoolean("multiplierApplied"),
                    appliedMultiplier = obj.optInt("appliedMultiplier", 1),
                    dateEpochDay = obj.optLong("dateEpochDay"),
                    timestamp = obj.optLong("timestamp")
                )
            }
        }

        val presets = mutableListOf<CostPresetEntity>()
        root.optJSONArray("presets")?.let { array ->
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                presets += CostPresetEntity(
                    id = obj.optLong("id"),
                    ownerType = obj.optString("ownerType", OwnerType.PARTY.name),
                    label = obj.optString("label"),
                    unitCost = obj.optLong("unitCost"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val settlements = mutableListOf<SettlementEntity>()
        root.optJSONArray("settlements")?.let { array ->
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                settlements += SettlementEntity(
                    id = obj.optLong("id"),
                    ownerType = obj.optString("ownerType", OwnerType.PARTY.name),
                    ownerId = obj.optLong("ownerId"),
                    ownerName = obj.optString("ownerName"),
                    memberCount = obj.optInt("memberCount"),
                    baseMonthlySalary = obj.optLong("baseMonthlySalary"),
                    totalAmount = obj.optLong("totalAmount"),
                    entryCount = obj.optInt("entryCount"),
                    dateFromEpochDay = if (obj.isNull("dateFromEpochDay")) null else obj.optLong("dateFromEpochDay"),
                    dateToEpochDay = if (obj.isNull("dateToEpochDay")) null else obj.optLong("dateToEpochDay"),
                    settledAt = obj.optLong("settledAt"),
                    snapshotJson = obj.optString("snapshotJson", "[]")
                )
            }
        }

        return ParsedBackup(
            currencyCode = root.optString("currency").ifBlank { null },
            parties = parties,
            workers = workers,
            costEntries = costEntries,
            presets = presets,
            settlements = settlements
        )
    }
}
