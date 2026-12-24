package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PartnerDao {
    @Query("SELECT * FROM partners ORDER BY slotOrder ASC, id ASC")
    fun observeAll(): Flow<List<PartnerEntity>>

    @Query("SELECT * FROM partners ORDER BY slotOrder ASC, id ASC")
    suspend fun getAll(): List<PartnerEntity>

    @Query("SELECT * FROM partners WHERE id = :id")
    suspend fun getById(id: Int): PartnerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(partner: PartnerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(partners: List<PartnerEntity>)

    @Update
    suspend fun update(partner: PartnerEntity)

    @Query("DELETE FROM partners WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM partners")
    suspend fun clearAll()
}

@Dao
interface RotationSlotDao {
    @Query("SELECT * FROM rotation_slots ORDER BY position ASC")
    fun observeAll(): Flow<List<RotationSlotEntity>>

    @Query("SELECT * FROM rotation_slots ORDER BY position ASC")
    suspend fun getAll(): List<RotationSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(slots: List<RotationSlotEntity>)

    @Query("DELETE FROM rotation_slots")
    suspend fun clearAll()
}

@Dao
interface ScheduleTurnDao {
    @Query("SELECT * FROM schedule_turns ORDER BY startDateEpochDay ASC")
    fun observeAll(): Flow<List<ScheduleTurnEntity>>

    @Query("SELECT * FROM schedule_turns ORDER BY startDateEpochDay ASC")
    suspend fun getAll(): List<ScheduleTurnEntity>

    @Query("SELECT * FROM schedule_turns WHERE id = :id")
    suspend fun getById(id: Int): ScheduleTurnEntity?

    @Query("SELECT * FROM schedule_turns WHERE startDateEpochDay >= :fromEpoch AND isManuallyAdjusted = 0")
    suspend fun getUnmodifiedFrom(fromEpoch: Long): List<ScheduleTurnEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(turn: ScheduleTurnEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(turns: List<ScheduleTurnEntity>)

    @Update
    suspend fun update(turn: ScheduleTurnEntity)

    @Query("DELETE FROM schedule_turns WHERE startDateEpochDay >= :fromEpoch AND isManuallyAdjusted = 0")
    suspend fun deleteUnmodifiedFrom(fromEpoch: Long)

    @Query("DELETE FROM schedule_turns")
    suspend fun clearAll()
}

@Dao
interface QadhaDao {
    @Query("SELECT * FROM qadha_records ORDER BY originalDateEpochDay DESC, createdAt DESC")
    fun observeAll(): Flow<List<QadhaRecordEntity>>

    @Query("SELECT * FROM qadha_records ORDER BY originalDateEpochDay DESC")
    suspend fun getAll(): List<QadhaRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: QadhaRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<QadhaRecordEntity>)

    @Update
    suspend fun update(record: QadhaRecordEntity)

    @Query("DELETE FROM qadha_records WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM qadha_records WHERE originalTurnId = :turnId AND status = 'PENDING'")
    suspend fun deletePendingByTurnId(turnId: Int)

    @Query("DELETE FROM qadha_records")
    suspend fun clearAll()
}

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM checklist_items ORDER BY turnId ASC, orderIndex ASC")
    suspend fun getAll(): List<ChecklistItemEntity>

    @Query("SELECT * FROM checklist_items WHERE turnId = :turnId ORDER BY orderIndex ASC")
    fun observeForTurn(turnId: Int): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM checklist_items WHERE turnId = :turnId ORDER BY orderIndex ASC")
    suspend fun getForTurn(turnId: Int): List<ChecklistItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ChecklistItemEntity>)

    @Update
    suspend fun update(item: ChecklistItemEntity)

    @Query("UPDATE checklist_items SET isChecked = :checked WHERE id = :itemId")
    suspend fun setChecked(itemId: Int, checked: Boolean)

    @Query("UPDATE checklist_items SET subtitle = :subtitle WHERE id = :itemId")
    suspend fun updateSubtitle(itemId: Int, subtitle: String)

    @Query("DELETE FROM checklist_items")
    suspend fun clearAll()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)

    @Query("DELETE FROM app_settings")
    suspend fun clearAll()
}
