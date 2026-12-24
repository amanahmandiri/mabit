package com.example.data

import com.example.data.local.AdabWisdom
import com.example.data.local.AppSettingsEntity
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.PartnerEntity
import com.example.data.local.QadhaRecordEntity
import com.example.data.local.QasmDatabase
import com.example.data.local.RotationSlotEntity
import com.example.data.local.ScheduleTurnEntity
import com.example.util.DateUtils
import com.example.util.SimpleDate
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val MAX_ROTATION_INTERVAL_DAYS = 365

class QasmRepository(private val db: QasmDatabase) {

    private val partnerDao = db.partnerDao()
    private val rotationSlotDao = db.rotationSlotDao()
    private val turnDao = db.scheduleTurnDao()
    private val qadhaDao = db.qadhaDao()
    private val checklistDao = db.checklistDao()
    private val settingsDao = db.appSettingsDao()

    val partnersFlow: Flow<List<PartnerEntity>> = partnerDao.observeAll()
    val rotationSlotsFlow: Flow<List<RotationSlotEntity>> = rotationSlotDao.observeAll()
    val turnsFlow: Flow<List<ScheduleTurnEntity>> = turnDao.observeAll()
    val qadhaFlow: Flow<List<QadhaRecordEntity>> = qadhaDao.observeAll()
    val settingsFlow: Flow<AppSettingsEntity> = settingsDao.observeSettings().map {
        it ?: AppSettingsEntity(rotationStartEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay())
    }

    fun observeChecklistForTurn(turnId: Int): Flow<List<ChecklistItemEntity>> =
        checklistDao.observeForTurn(turnId)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val existingPartners = partnerDao.getAll()
        if (existingPartners.isEmpty()) {
            seedDefaults()
        }
    }

    suspend fun resetAllData() = withContext(Dispatchers.IO) {
        checklistDao.clearAll()
        qadhaDao.clearAll()
        turnDao.clearAll()
        rotationSlotDao.clearAll()
        partnerDao.clearAll()
        settingsDao.clearAll()
        seedDefaults()
    }

    suspend fun exportBackup(): String = withContext(Dispatchers.IO) {
        BackupCodec.encode(
            BackupData(
                partners = partnerDao.getAll(),
                rotationSlots = rotationSlotDao.getAll(),
                turns = turnDao.getAll(),
                qadhaRecords = qadhaDao.getAll(),
                checklistItems = checklistDao.getAll(),
                settings = settingsDao.getSettings()
                    ?: AppSettingsEntity(rotationStartEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay()),
            ),
        )
    }

    suspend fun restoreBackup(json: String): AppSettingsEntity = withContext(Dispatchers.IO) {
        val backup = BackupCodec.decode(json)
        db.withTransaction {
            checklistDao.clearAll()
            qadhaDao.clearAll()
            turnDao.clearAll()
            rotationSlotDao.clearAll()
            partnerDao.clearAll()
            settingsDao.clearAll()
            partnerDao.insertAll(backup.partners)
            rotationSlotDao.upsertAll(backup.rotationSlots)
            turnDao.insertAll(backup.turns)
            qadhaDao.insertAll(backup.qadhaRecords)
            checklistDao.insertAll(backup.checklistItems)
            settingsDao.upsert(backup.settings)
        }
        backup.settings
    }

    private suspend fun seedDefaults() {
        val start2027 = DateUtils.ROTATION_START_JAN_2027 // Friday 1 Jan 2027
        val subangId = partnerDao.insert(
            PartnerEntity(
                slotOrder = 1,
                name = "Subang",
                city = "Subang",
                colorKey = "ORANGE",
                isActive = true,
                defaultNafkahNote = "Kebutuhan Subang aman",
                defaultDepartureTime = "16:30 WIB",
                note = "Rumah keluarga Subang"
            )
        ).toInt()
        val bekasiId = partnerDao.insert(
            PartnerEntity(
                slotOrder = 2,
                name = "Bekasi",
                city = "Bekasi",
                colorKey = "BLUE",
                isActive = true,
                defaultNafkahNote = "Kebutuhan Bekasi aman",
                defaultDepartureTime = "16:30 WIB",
                note = "Rumah keluarga Bekasi"
            )
        ).toInt()
        val bandungId = partnerDao.insert(
            PartnerEntity(
                slotOrder = 3,
                name = "Bandung",
                city = "Bandung",
                colorKey = "GREEN",
                isActive = true,
                defaultNafkahNote = "Kebutuhan Bandung aman",
                defaultDepartureTime = "16:30 WIB",
                note = "Rumah keluarga Bandung"
            )
        ).toInt()

        // Default pattern: [Subang, Bekasi, Bandung, Bekasi]
        val defaultSlots = listOf(
            RotationSlotEntity(position = 1, partnerId = subangId),
            RotationSlotEntity(position = 2, partnerId = bekasiId),
            RotationSlotEntity(position = 3, partnerId = bandungId),
            RotationSlotEntity(position = 4, partnerId = bekasiId),
        )
        rotationSlotDao.upsertAll(defaultSlots)

        // Baseline December 2026 history so 30/60/90 day recap starts populated & authentic
        val decTurns = listOf(
            ScheduleTurnEntity(
                startDateEpochDay = SimpleDate(2026, 12, 4).toEpochDay(),
                endDateEpochDay = SimpleDate(2026, 12, 6).toEpochDay(),
                partnerId = subangId,
                nightsCount = 3,
                status = ScheduleTurnEntity.TURN_STATUS_COMPLETED,
                departureTime = "16:30 WIB",
                isManuallyAdjusted = true,
            ),
            ScheduleTurnEntity(
                startDateEpochDay = SimpleDate(2026, 12, 11).toEpochDay(),
                endDateEpochDay = SimpleDate(2026, 12, 13).toEpochDay(),
                partnerId = bekasiId,
                nightsCount = 1,
                status = ScheduleTurnEntity.TURN_STATUS_COMPLETED,
                reasonNote = "Pulang lebih awal (tugas Sabtu malam)",
                departureTime = "17:00 WIB",
                isManuallyAdjusted = true,
            ),
            ScheduleTurnEntity(
                startDateEpochDay = SimpleDate(2026, 12, 18).toEpochDay(),
                endDateEpochDay = SimpleDate(2026, 12, 20).toEpochDay(),
                partnerId = bekasiId,
                nightsCount = 0,
                status = ScheduleTurnEntity.TURN_STATUS_POSTPONED,
                reasonNote = "Dinas luar kota mendadak",
                departureTime = "16:30 WIB",
                isManuallyAdjusted = true,
            ),
            ScheduleTurnEntity(
                startDateEpochDay = SimpleDate(2026, 12, 25).toEpochDay(),
                endDateEpochDay = SimpleDate(2026, 12, 27).toEpochDay(),
                partnerId = bandungId,
                nightsCount = 6,
                status = ScheduleTurnEntity.TURN_STATUS_COMPLETED,
                reasonNote = "Termasuk libur akhir tahun yang disepakati",
                departureTime = "16:00 WIB",
                isManuallyAdjusted = true,
            ),
        )
        turnDao.insertAll(decTurns)

        val decPostponed = turnDao.getAll().firstOrNull {
            it.startDateEpochDay == SimpleDate(2026, 12, 18).toEpochDay()
        }
        qadhaDao.insert(
            QadhaRecordEntity(
                partnerId = bekasiId,
                originalTurnId = decPostponed?.id,
                originalDateEpochDay = SimpleDate(2026, 12, 20).toEpochDay(),
                reason = "Dinas luar kota mendadak",
                status = QadhaRecordEntity.STATUS_PENDING,
                nightsOwed = 3,
                notes = "Disepakati untuk dijadwalkan ulang bulan Januari",
            )
        )

        // Generate 2 full years of weekend turns starting Friday, 1 January 2027
        val generated = buildTurnsFromRotation(
            rotationPartnerIds = listOf(subangId, bekasiId, bandungId, bekasiId),
            startDate = start2027,
            weeks = 104,
            defaultNights = 3,
            existingManualTurns = emptyList(),
            departureMap = mapOf(
                subangId to "16:30 WIB",
                bekasiId to "16:30 WIB",
                bandungId to "16:30 WIB",
            ),
            rotationIntervalDays = 0,
        )
        turnDao.insertAll(generated)

        // Seed checklist for Jan 1 Subang and Jan 8 Bekasi so Checklist screen looks rich immediately
        val allTurns = turnDao.getAll()
        val jan1Turn = allTurns.firstOrNull { it.startDateEpochDay == SimpleDate(2027, 1, 1).toEpochDay() }
        val jan8Turn = allTurns.firstOrNull { it.startDateEpochDay == SimpleDate(2027, 1, 8).toEpochDay() }
        jan1Turn?.let { seedChecklistForTurn(it, "Subang", checkedCount = 3, nafkahHint = "Kebutuhan Subang aman") }
        jan8Turn?.let { seedChecklistForTurn(it, "Bekasi", checkedCount = 3, nafkahHint = "Kebutuhan Bandung aman") }

        settingsDao.upsert(
            AppSettingsEntity(
                id = 1,
                rotationStartEpochDay = start2027.toEpochDay(),
                reminderEnabled = true,
                reminderPreset = AppSettingsEntity.REMINDER_FRIDAY_MORNING,
                defaultNightsPerTurn = 3,
                fairnessWindowDays = 30,
                currentAdviceIndex = 0,
            )
        )
    }

    private suspend fun seedChecklistForTurn(
        turn: ScheduleTurnEntity,
        city: String,
        checkedCount: Int = 0,
        nafkahHint: String = "",
    ) {
        val existing = checklistDao.getForTurn(turn.id)
        if (existing.isNotEmpty()) return
        val specs = AdabWisdom.defaultChecklistSpecs(city, turn.departureTime)
        val items = specs.mapIndexed { index, (title, sub, detail) ->
            val adjustedSub = if (index == 0 && nafkahHint.isNotBlank()) nafkahHint else sub
            ChecklistItemEntity(
                turnId = turn.id,
                orderIndex = index + 1,
                title = title,
                subtitle = adjustedSub,
                detailNote = detail,
                isChecked = index < checkedCount,
            )
        }
        checklistDao.insertAll(items)
    }

    suspend fun ensureChecklistForTurn(turn: ScheduleTurnEntity, partner: PartnerEntity?) =
        withContext(Dispatchers.IO) {
            seedChecklistForTurn(
                turn = turn,
                city = partner?.city ?: "Tujuan",
                checkedCount = 0,
                nafkahHint = partner?.defaultNafkahNote.orEmpty(),
            )
        }

    suspend fun savePartner(
        existingId: Int?,
        slotOrder: Int,
        name: String,
        city: String,
        colorKey: String,
        isActive: Boolean,
        defaultNafkahNote: String,
        defaultDepartureTime: String,
        note: String,
    ): Int = withContext(Dispatchers.IO) {
        val entity = PartnerEntity(
            id = existingId ?: 0,
            slotOrder = slotOrder.coerceIn(1, 4),
            name = name.trim(),
            city = city.trim(),
            colorKey = colorKey,
            isActive = isActive,
            defaultNafkahNote = defaultNafkahNote.trim().ifBlank { "Kebutuhan ${city.trim()} aman" },
            defaultDepartureTime = defaultDepartureTime.trim().ifBlank { "16:30 WIB" },
            note = note.trim(),
        )
        if (existingId != null && existingId > 0) {
            partnerDao.update(entity)
            existingId
        } else {
            val all = partnerDao.getAll()
            if (all.size >= 4) {
                throw IllegalStateException("Maksimal 4 pasangan")
            }
            partnerDao.insert(entity).toInt()
        }
    }

    suspend fun setPartnerActive(partner: PartnerEntity, active: Boolean) =
        withContext(Dispatchers.IO) {
            partnerDao.update(partner.copy(isActive = active))
        }

    suspend fun deletePartner(partnerId: Int) = withContext(Dispatchers.IO) {
        partnerDao.deleteById(partnerId)
        val remaining = partnerDao.getAll().filter { it.isActive }
        val slots = rotationSlotDao.getAll().filter { it.partnerId != partnerId }
        val rebuiltSlots = when {
            slots.isNotEmpty() -> slots.mapIndexed { idx, s -> s.copy(position = idx + 1) }
            remaining.isNotEmpty() -> remaining.take(4).mapIndexed { idx, p ->
                RotationSlotEntity(position = idx + 1, partnerId = p.id)
            }
            else -> emptyList()
        }
        rotationSlotDao.clearAll()
        if (rebuiltSlots.isNotEmpty()) rotationSlotDao.upsertAll(rebuiltSlots)
    }

    suspend fun saveRotationAndRegenerate(
        orderedPartnerIds: List<Int>,
        startEpochDay: Long = DateUtils.ROTATION_START_JAN_2027.toEpochDay(),
        defaultNights: Int = 3,
        rotationIntervalDays: Int = 0,
    ) = withContext(Dispatchers.IO) {
        val validIds = orderedPartnerIds.take(4).filter { id ->
            partnerDao.getById(id) != null
        }
        if (validIds.isEmpty()) return@withContext
        val intervalDays = rotationIntervalDays.coerceIn(0, MAX_ROTATION_INTERVAL_DAYS)

        rotationSlotDao.clearAll()
        rotationSlotDao.upsertAll(
            validIds.mapIndexed { idx, partnerId ->
                RotationSlotEntity(position = idx + 1, partnerId = partnerId)
            }
        )

        // Preserve manually adjusted / postponed / qadha turns
        val existingAll = turnDao.getAll()
        val manualTurns = existingAll.filter {
            it.endDateEpochDay >= startEpochDay && it.isManuallyAdjusted
        }

        turnDao.deleteUnmodifiedFrom(startEpochDay)

        val departureMap = partnerDao.getAll().associate { it.id to it.defaultDepartureTime }
        val startDate = DateUtils.civilFromDays(startEpochDay)
        val newTurns = buildTurnsFromRotation(
            rotationPartnerIds = validIds,
            startDate = startDate,
            weeks = 104,
            defaultNights = defaultNights.coerceIn(1, 5),
            existingManualTurns = manualTurns,
            departureMap = departureMap,
            rotationIntervalDays = intervalDays,
        )
        turnDao.insertAll(newTurns)

        val currentSettings = settingsDao.getSettings()
            ?: AppSettingsEntity(rotationStartEpochDay = startEpochDay)
        settingsDao.upsert(
            currentSettings.copy(
                rotationStartEpochDay = startEpochDay,
                defaultNightsPerTurn = defaultNights.coerceIn(1, 5),
                rotationIntervalDays = intervalDays,
            )
        )
    }

    private fun buildTurnsFromRotation(
        rotationPartnerIds: List<Int>,
        startDate: SimpleDate,
        weeks: Int,
        defaultNights: Int,
        existingManualTurns: List<ScheduleTurnEntity>,
        departureMap: Map<Int, String>,
        rotationIntervalDays: Int,
    ): List<ScheduleTurnEntity> {
        val intervalDays = rotationIntervalDays.coerceIn(0, MAX_ROTATION_INTERVAL_DAYS)
        val scheduleDates = if (intervalDays == 0) {
            DateUtils.generateFridays(startDate, weeks)
                .map { it.toEpochDay() to 2L }
        } else {
            val horizonDays = weeks * 7
            val turnCount = (horizonDays + intervalDays - 1) / intervalDays
            List(turnCount) { index ->
                (startDate.toEpochDay() + index.toLong() * intervalDays) to
                    (intervalDays - 1L)
            }
        }
        val result = mutableListOf<ScheduleTurnEntity>()
        scheduleDates.forEachIndexed { idx, (epoch, durationDaysMinusOne) ->
            val endEpoch = epoch + durationDaysMinusOne
            val overlapsManualTurn = existingManualTurns.any { manual ->
                epoch <= manual.endDateEpochDay && endEpoch >= manual.startDateEpochDay
            }
            if (!overlapsManualTurn) {
                val partnerId = rotationPartnerIds[idx % rotationPartnerIds.size]
                result.add(
                    ScheduleTurnEntity(
                        startDateEpochDay = epoch,
                        endDateEpochDay = endEpoch,
                        partnerId = partnerId,
                        nightsCount = if (intervalDays == 0) defaultNights else intervalDays,
                        status = ScheduleTurnEntity.TURN_STATUS_SCHEDULED,
                        departureTime = departureMap[partnerId] ?: "16:30 WIB",
                        isManuallyAdjusted = false,
                    )
                )
            }
        }
        return result
    }

    suspend fun markTurnPostponed(
        turn: ScheduleTurnEntity,
        reason: String,
        addToQadhaQueue: Boolean,
        replacementPartnerId: Int?,
    ) = withContext(Dispatchers.IO) {
        val cleanReason = reason.trim().ifBlank { "Ada halangan / keperluan mendadak" }
        val originalPartnerId = turn.partnerId

        if (replacementPartnerId != null && replacementPartnerId != originalPartnerId) {
            turnDao.update(
                turn.copy(
                    partnerId = replacementPartnerId,
                    status = ScheduleTurnEntity.TURN_STATUS_QADHA,
                    reasonNote = "Pengganti sementara ($cleanReason)",
                    isManuallyAdjusted = true,
                )
            )
        } else {
            turnDao.update(
                turn.copy(
                    status = ScheduleTurnEntity.TURN_STATUS_POSTPONED,
                    nightsCount = 0,
                    reasonNote = cleanReason,
                    isManuallyAdjusted = true,
                )
            )
        }

        if (addToQadhaQueue) {
            qadhaDao.insert(
                QadhaRecordEntity(
                    partnerId = originalPartnerId,
                    originalTurnId = turn.id,
                    originalDateEpochDay = turn.startDateEpochDay,
                    reason = cleanReason,
                    status = QadhaRecordEntity.STATUS_PENDING,
                    nightsOwed = turn.nightsCount.takeIf { it > 0 } ?: 3,
                    notes = if (replacementPartnerId != null) {
                        "Jadwal digantikan sementara, perlu kompensasi qadha."
                    } else {
                        "Jadwal ditunda, menunggu penggantian akhir pekan."
                    },
                )
            )
        }
    }

    suspend fun restoreTurn(turn: ScheduleTurnEntity, defaultNights: Int = 3) =
        withContext(Dispatchers.IO) {
            turnDao.update(
                turn.copy(
                    status = ScheduleTurnEntity.TURN_STATUS_SCHEDULED,
                    nightsCount = defaultNights,
                    reasonNote = "",
                    isManuallyAdjusted = false,
                )
            )
            qadhaDao.deletePendingByTurnId(turn.id)
        }

    suspend fun updateTurnNightsAndDeparture(
        turn: ScheduleTurnEntity,
        nights: Int,
        departureTime: String,
        partnerId: Int,
        reasonNote: String,
    ) = withContext(Dispatchers.IO) {
        turnDao.update(
            turn.copy(
                partnerId = partnerId,
                nightsCount = nights.coerceIn(0, 7),
                departureTime = departureTime.trim().ifBlank { "16:30 WIB" },
                reasonNote = reasonNote.trim(),
                isManuallyAdjusted = true,
            )
        )
    }

    suspend fun addManualQadha(
        partnerId: Int,
        dateEpochDay: Long,
        reason: String,
        nightsOwed: Int,
        notes: String,
    ) = withContext(Dispatchers.IO) {
        qadhaDao.insert(
            QadhaRecordEntity(
                partnerId = partnerId,
                originalDateEpochDay = dateEpochDay,
                reason = reason.trim().ifBlank { "Halangan mendadak" },
                status = QadhaRecordEntity.STATUS_PENDING,
                nightsOwed = nightsOwed.coerceIn(1, 7),
                notes = notes.trim(),
            )
        )
    }

    suspend fun updateQadhaStatus(record: QadhaRecordEntity, newStatus: String) =
        withContext(Dispatchers.IO) {
            qadhaDao.update(record.copy(status = newStatus))
        }

    suspend fun completeQadhaWithTurn(record: QadhaRecordEntity, applyToTurnId: Int?) =
        withContext(Dispatchers.IO) {
            if (applyToTurnId != null) {
                val targetTurn = turnDao.getById(applyToTurnId)
                if (targetTurn != null) {
                    turnDao.update(
                        targetTurn.copy(
                            partnerId = record.partnerId,
                            nightsCount = record.nightsOwed.coerceAtLeast(1),
                            status = ScheduleTurnEntity.TURN_STATUS_QADHA,
                            reasonNote = "Qadha: ${record.reason}",
                            isManuallyAdjusted = true,
                        )
                    )
                    qadhaDao.update(
                        record.copy(
                            status = QadhaRecordEntity.STATUS_SCHEDULED,
                            compensationDateEpochDay = targetTurn.startDateEpochDay,
                        )
                    )
                    return@withContext
                }
            }
            qadhaDao.update(record.copy(status = QadhaRecordEntity.STATUS_COMPLETED))
        }

    suspend fun deleteQadha(id: Int) = withContext(Dispatchers.IO) {
        qadhaDao.deleteById(id)
    }

    suspend fun setChecklistItemChecked(itemId: Int, checked: Boolean) =
        withContext(Dispatchers.IO) {
            checklistDao.setChecked(itemId, checked)
        }

    suspend fun updateChecklistItemSubtitle(itemId: Int, subtitle: String) =
        withContext(Dispatchers.IO) {
            checklistDao.updateSubtitle(itemId, subtitle.trim())
        }

    suspend fun completeTransitionForTurn(turn: ScheduleTurnEntity) =
        withContext(Dispatchers.IO) {
            val items = checklistDao.getForTurn(turn.id)
            items.filter { !it.isChecked }.forEach {
                checklistDao.setChecked(it.id, true)
            }
            if (turn.status == ScheduleTurnEntity.TURN_STATUS_SCHEDULED) {
                turnDao.update(turn.copy(status = ScheduleTurnEntity.TURN_STATUS_COMPLETED))
            }
            val s = settingsDao.getSettings()
                ?: AppSettingsEntity(rotationStartEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay())
            settingsDao.upsert(s.copy(lastChecklistCompletedTurnId = turn.id))
        }

    suspend fun updateFairnessWindow(days: Int) = withContext(Dispatchers.IO) {
        val s = settingsDao.getSettings()
            ?: AppSettingsEntity(rotationStartEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay())
        settingsDao.upsert(s.copy(fairnessWindowDays = days))
    }

    suspend fun cycleAdviceIndex() = withContext(Dispatchers.IO) {
        val s = settingsDao.getSettings()
            ?: AppSettingsEntity(rotationStartEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay())
        val next = (s.currentAdviceIndex + 1) % AdabWisdom.ADVICE_LIST.size
        settingsDao.upsert(s.copy(currentAdviceIndex = next))
    }

    suspend fun updateReminderSettings(enabled: Boolean, preset: String) =
        withContext(Dispatchers.IO) {
            val s = settingsDao.getSettings()
                ?: AppSettingsEntity(rotationStartEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay())
            settingsDao.upsert(s.copy(reminderEnabled = enabled, reminderPreset = preset))
        }

    suspend fun updateReminderSound(enabled: Boolean) = withContext(Dispatchers.IO) {
        val s = settingsDao.getSettings()
            ?: AppSettingsEntity(rotationStartEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay())
        settingsDao.upsert(s.copy(reminderSoundEnabled = enabled))
    }

    suspend fun updateReminderSoundVolume(volume: Int) = withContext(Dispatchers.IO) {
        val s = settingsDao.getSettings()
            ?: AppSettingsEntity(rotationStartEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay())
        settingsDao.upsert(s.copy(reminderSoundVolume = volume.coerceIn(0, 100)))
    }
}
