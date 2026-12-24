package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PartnerEntity::class,
        RotationSlotEntity::class,
        ScheduleTurnEntity::class,
        QadhaRecordEntity::class,
        ChecklistItemEntity::class,
        AppSettingsEntity::class,
    ],
    version = 1,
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
        @Volatile
        private var INSTANCE: QasmDatabase? = null

        fun getInstance(context: Context): QasmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QasmDatabase::class.java,
                    "qasm_planner.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
