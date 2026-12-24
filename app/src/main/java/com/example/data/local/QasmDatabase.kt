package com.example.data.local

import android.content.Context
import androidx.room.migration.Migration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PartnerEntity::class,
        RotationSlotEntity::class,
        ScheduleTurnEntity::class,
        QadhaRecordEntity::class,
        ChecklistItemEntity::class,
        AppSettingsEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class QasmDatabase : RoomDatabase() {
    abstract fun partnerDao(): PartnerDao
    abstract fun rotationSlotDao(): RotationSlotDao
    abstract fun scheduleTurnDao(): ScheduleTurnDao
    abstract fun qadhaDao(): QadhaDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE app_settings ADD COLUMN reminderSoundEnabled INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE app_settings ADD COLUMN reminderSoundVolume INTEGER NOT NULL DEFAULT 80"
                )
            }
        }

        @Volatile
        private var INSTANCE: QasmDatabase? = null

        fun getInstance(context: Context): QasmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QasmDatabase::class.java,
                    "qasm_planner.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
