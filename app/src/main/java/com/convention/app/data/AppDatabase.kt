package com.convention.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PartyEntity::class,
        WorkerEntity::class,
        CostEntryEntity::class,
        SettlementEntity::class,
        CostPresetEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun partyDao(): PartyDao
    abstract fun workerDao(): WorkerDao
    abstract fun costEntryDao(): CostEntryDao
    abstract fun settlementDao(): SettlementDao
    abstract fun costPresetDao(): CostPresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * v1 -> v2: parties/workers lose their (always-zero in v1) stored
         * totals — totals are now computed from the new cost_entries ledger —
         * and the cost_entries + settlements tables are created.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cost_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerType` TEXT NOT NULL,
                        `ownerId` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `unitCost` INTEGER NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `multiplierApplied` INTEGER NOT NULL,
                        `appliedMultiplier` INTEGER NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cost_entries_ownerType_ownerId_dateEpochDay` " +
                        "ON `cost_entries` (`ownerType`, `ownerId`, `dateEpochDay`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `settlements` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerType` TEXT NOT NULL,
                        `ownerId` INTEGER NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `memberCount` INTEGER NOT NULL,
                        `baseMonthlySalary` INTEGER NOT NULL,
                        `totalAmount` INTEGER NOT NULL,
                        `entryCount` INTEGER NOT NULL,
                        `dateFromEpochDay` INTEGER,
                        `dateToEpochDay` INTEGER,
                        `settledAt` INTEGER NOT NULL,
                        `snapshotJson` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_settlements_ownerType_ownerId` " +
                        "ON `settlements` (`ownerType`, `ownerId`)"
                )

                // Rebuild parties without totalAccumulatedCost.
                db.execSQL(
                    """
                    CREATE TABLE `parties_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `memberCount` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT INTO `parties_new` (`id`, `name`, `memberCount`, `isActive`, `createdAt`) " +
                        "SELECT `id`, `name`, `memberCount`, `isActive`, `createdAt` FROM `parties`"
                )
                db.execSQL("DROP TABLE `parties`")
                db.execSQL("ALTER TABLE `parties_new` RENAME TO `parties`")

                // Rebuild workers without totalConsumedCosts.
                db.execSQL(
                    """
                    CREATE TABLE `workers_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `baseMonthlySalary` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT INTO `workers_new` (`id`, `name`, `baseMonthlySalary`, `createdAt`) " +
                        "SELECT `id`, `name`, `baseMonthlySalary`, `createdAt` FROM `workers`"
                )
                db.execSQL("DROP TABLE `workers`")
                db.execSQL("ALTER TABLE `workers_new` RENAME TO `workers`")
            }
        }

        /** v2 -> v3: adds the cost_presets table (one-tap chips, per tab). */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cost_presets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerType` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `unitCost` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cost_presets_ownerType` " +
                        "ON `cost_presets` (`ownerType`)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "convention.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
    }
}
