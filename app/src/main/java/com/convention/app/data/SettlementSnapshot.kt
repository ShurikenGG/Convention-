package com.convention.app.data

import org.json.JSONArray
import org.json.JSONObject

/** One cost item frozen inside a settlement snapshot. */
data class SnapshotItem(
    val description: String,
    val unitCost: Long,
    val amount: Long,
    val multiplierApplied: Boolean,
    val appliedMultiplier: Int,
    val dateEpochDay: Long,
    val timestamp: Long
)

/**
 * Serialises ledger entries to/from the JSON stored in
 * [SettlementEntity.snapshotJson], using Android's built-in org.json
 * (no extra dependency). Keeps settled ledgers viewable after the live
 * cost rows have been cleared.
 */
object SettlementSnapshot {

    fun fromEntries(entries: List<CostEntryEntity>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("description", entry.description)
                    .put("unitCost", entry.unitCost)
                    .put("amount", entry.amount)
                    .put("multiplierApplied", entry.multiplierApplied)
                    .put("appliedMultiplier", entry.appliedMultiplier)
                    .put("dateEpochDay", entry.dateEpochDay)
                    .put("timestamp", entry.timestamp)
            )
        }
        return array.toString()
    }

    fun toItems(snapshotJson: String): List<SnapshotItem> = runCatching {
        val array = JSONArray(snapshotJson)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    SnapshotItem(
                        description = obj.optString("description"),
                        unitCost = obj.optLong("unitCost"),
                        amount = obj.optLong("amount"),
                        multiplierApplied = obj.optBoolean("multiplierApplied"),
                        appliedMultiplier = obj.optInt("appliedMultiplier", 1),
                        dateEpochDay = obj.optLong("dateEpochDay"),
                        timestamp = obj.optLong("timestamp")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
