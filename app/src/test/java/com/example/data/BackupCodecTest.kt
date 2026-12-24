package com.example.data

import com.example.data.local.AppSettingsEntity
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.PartnerEntity
import com.example.data.local.QadhaRecordEntity
import com.example.data.local.RotationSlotEntity
import com.example.data.local.ScheduleTurnEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupCodecTest {
    @Test
    fun `round trip preserves every data table`() {
        val source = BackupData(
            partners = listOf(PartnerEntity(id = 1, slotOrder = 1, name = "A", city = "B", colorKey = "BLUE")),
            rotationSlots = listOf(RotationSlotEntity(position = 1, partnerId = 1)),
            turns = listOf(
                ScheduleTurnEntity(
                    id = 2,
                    startDateEpochDay = 100,
                    endDateEpochDay = 102,
                    partnerId = 1,
                    isManuallyAdjusted = true,
                ),
            ),
            qadhaRecords = listOf(
                QadhaRecordEntity(
                    id = 3,
                    partnerId = 1,
                    originalTurnId = 2,
                    originalDateEpochDay = 100,
                    reason = "Catatan",
                    compensationDateEpochDay = 110,
                ),
            ),
            checklistItems = listOf(
                ChecklistItemEntity(
                    id = 4,
                    turnId = 2,
                    orderIndex = 1,
                    title = "Periksa",
                    subtitle = "Catatan",
                    isChecked = true,
                ),
            ),
            settings = AppSettingsEntity(
                rotationStartEpochDay = 100,
                rotationIntervalDays = 4,
                reminderSoundVolume = 42,
                lastChecklistCompletedTurnId = 2,
            ),
        )

        assertEquals(source, BackupCodec.decode(BackupCodec.encode(source)))
    }

    @Test
    fun `rejects duplicate primary keys before restore`() {
        val source = BackupData(
            partners = listOf(PartnerEntity(id = 1, slotOrder = 1, name = "A", city = "B", colorKey = "BLUE")),
            rotationSlots = listOf(RotationSlotEntity(position = 1, partnerId = 1)),
            turns = emptyList(),
            qadhaRecords = emptyList(),
            checklistItems = listOf(
                ChecklistItemEntity(id = 4, turnId = 1, orderIndex = 1, title = "X", subtitle = "Y"),
                ChecklistItemEntity(id = 4, turnId = 2, orderIndex = 2, title = "Y", subtitle = "Z"),
            ),
            settings = AppSettingsEntity(rotationStartEpochDay = 100),
        )

        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(BackupCodec.encode(source))
        }
    }

    @Test
    fun `rejects unsupported backup format version`() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode("""{"formatVersion":2}""")
        }
    }
}
