package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "partners")
data class PartnerEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val slotOrder: Int, // 1..4
    val name: String,
    val city: String,
    val colorKey: String, // ORANGE, BLUE, GREEN, PURPLE, ROSE, GOLD
    val isActive: Boolean = true,
    val defaultNafkahNote: String = "",
    val defaultDepartureTime: String = "16:30 WIB",
    val note: String = "",
)

@Entity(tableName = "rotation_slots")
data class RotationSlotEntity(
    @PrimaryKey val position: Int, // 1..4
    val partnerId: Int,
)

@Entity(tableName = "schedule_turns")
data class ScheduleTurnEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val startDateEpochDay: Long, // Friday
    val endDateEpochDay: Long,   // Sunday
    val partnerId: Int,
    val nightsCount: Int = 3,
    val status: String = TURN_STATUS_SCHEDULED, // SCHEDULED, COMPLETED, POSTPONED, QADHA
    val reasonNote: String = "",
    val departureTime: String = "16:30 WIB",
    val isManuallyAdjusted: Boolean = false,
) {
    companion object {
        const val TURN_STATUS_SCHEDULED = "SCHEDULED"
        const val TURN_STATUS_COMPLETED = "COMPLETED"
        const val TURN_STATUS_POSTPONED = "POSTPONED"
        const val TURN_STATUS_QADHA = "QADHA"
    }
}

@Entity(tableName = "qadha_records")
data class QadhaRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val partnerId: Int,
    val originalTurnId: Int? = null,
    val originalDateEpochDay: Long,
    val reason: String,
    val status: String = STATUS_PENDING, // PENDING, SCHEDULED, COMPLETED
    val nightsOwed: Int = 3,
    val compensationDateEpochDay: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_SCHEDULED = "SCHEDULED"
        const val STATUS_COMPLETED = "COMPLETED"
    }
}

@Entity(tableName = "checklist_items")
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val turnId: Int,
    val orderIndex: Int, // 1..5
    val title: String,
    val subtitle: String,
    val detailNote: String = "",
    val isChecked: Boolean = false,
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val rotationStartEpochDay: Long,
    val reminderEnabled: Boolean = true,
    val reminderPreset: String = REMINDER_FRIDAY_MORNING, // THURSDAY_EVENING, FRIDAY_MORNING, FRIDAY_NOON
    @ColumnInfo(defaultValue = "1") val reminderSoundEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "80") val reminderSoundVolume: Int = 80,
    val defaultNightsPerTurn: Int = 3,
    @ColumnInfo(defaultValue = "0") val rotationIntervalDays: Int = 0,
    val fairnessWindowDays: Int = 30,
    val currentAdviceIndex: Int = 0,
    val lastChecklistCompletedTurnId: Int? = null,
) {
    companion object {
        const val REMINDER_THURSDAY_EVENING = "THURSDAY_EVENING"
        const val REMINDER_FRIDAY_MORNING = "FRIDAY_MORNING"
        const val REMINDER_FRIDAY_NOON = "FRIDAY_NOON"
    }
}
