package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.QasmApplication
import com.example.data.local.AppSettingsEntity
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.PartnerEntity
import com.example.data.local.QadhaRecordEntity
import com.example.data.local.ScheduleTurnEntity
import com.example.util.DateUtils
import com.example.util.SimpleDate
import com.example.worker.SafarReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class QasmViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as QasmApplication).repository

    private val _uiState = MutableStateFlow(QasmUiState())
    val uiState: StateFlow<QasmUiState> = _uiState.asStateFlow()

    private val _checklistTurnId = MutableStateFlow<Int?>(null)
    private var initializedDraftFromDb = false

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }

        // Observe main database tables reactively
        viewModelScope.launch {
            combine(
                repository.partnersFlow,
                repository.rotationSlotsFlow,
                repository.turnsFlow,
                repository.qadhaFlow,
                repository.settingsFlow,
            ) { partners, slots, turns, qadha, settings ->
                DbSnapshot(partners, slots.sortedBy { it.position }.map { it.partnerId }, turns, qadha, settings)
            }.collect { snap ->
                val defaultTurn = snap.turns.firstOrNull {
                    it.startDateEpochDay == DateUtils.ROTATION_START_JAN_2027.toEpochDay()
                } ?: snap.turns.firstOrNull()

                val currentSelectedId = _uiState.value.selectedTurnId
                val resolvedSelectedId = if (currentSelectedId != null && snap.turns.any { it.id == currentSelectedId }) {
                    currentSelectedId
                } else {
                    defaultTurn?.id
                }

                val currentChecklistId = _checklistTurnId.value
                val resolvedChecklistId = if (currentChecklistId != null && snap.turns.any { it.id == currentChecklistId }) {
                    currentChecklistId
                } else {
                    resolvedSelectedId
                }

                if (_checklistTurnId.value != resolvedChecklistId && resolvedChecklistId != null) {
                    _checklistTurnId.value = resolvedChecklistId
                    val t = snap.turns.firstOrNull { it.id == resolvedChecklistId }
                    if (t != null) {
                        viewModelScope.launch {
                            repository.ensureChecklistForTurn(t, snap.partners.firstOrNull { it.id == t.partnerId })
                        }
                    }
                }

                val validDraft = if (!initializedDraftFromDb && snap.rotationPartnerIds.isNotEmpty()) {
                    initializedDraftFromDb = true
                    snap.rotationPartnerIds
                } else {
                    _uiState.value.rotationDraftPartnerIds.filter { id ->
                        snap.partners.any { it.id == id && it.isActive }
                    }.ifEmpty { snap.rotationPartnerIds }
                }

                val fairness = computeFairness(
                    partners = snap.partners,
                    turns = snap.turns,
                    qadhaRecords = snap.qadha,
                    windowDays = snap.settings.fairnessWindowDays,
                )

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        partners = snap.partners,
                        savedRotationPartnerIds = snap.rotationPartnerIds,
                        rotationDraftPartnerIds = validDraft,
                        turns = snap.turns,
                        qadhaRecords = snap.qadha,
                        settings = snap.settings,
                        selectedTurnId = resolvedSelectedId,
                        checklistTurnId = resolvedChecklistId,
                        fairness = fairness,
                    )
                }
            }
        }

        // Observe checklist items for currently active checklist turn
        viewModelScope.launch {
            _checklistTurnId.flatMapLatest { turnId ->
                if (turnId == null) flowOf(emptyList())
                else repository.observeChecklistForTurn(turnId)
            }.collect { items: List<ChecklistItemEntity> ->
                _uiState.update { it.copy(checklistItems = items) }
            }
        }
    }

    private data class DbSnapshot(
        val partners: List<PartnerEntity>,
        val rotationPartnerIds: List<Int>,
        val turns: List<ScheduleTurnEntity>,
        val qadha: List<QadhaRecordEntity>,
        val settings: AppSettingsEntity,
    )

    private fun computeFairness(
        partners: List<PartnerEntity>,
        turns: List<ScheduleTurnEntity>,
        qadhaRecords: List<QadhaRecordEntity>,
        windowDays: Int,
    ): FairnessSummary {
        // Anchor window starts from Dec 4, 2026 so 30/60/90 days immediately showcase real turns
        val windowStart = SimpleDate(2026, 12, 4).toEpochDay()
        val windowEnd = windowStart + windowDays.toLong()
        val windowTurns = turns.filter { it.startDateEpochDay in windowStart..windowEnd }

        val activeList = partners.filter { it.isActive }
        val nightsByPartner = activeList.associate { p ->
            val pTurns = windowTurns.filter { it.partnerId == p.id }
            p.id to pTurns.filter { it.status != ScheduleTurnEntity.TURN_STATUS_POSTPONED }
                .sumOf { it.nightsCount }
        }
        val maxNights = (nightsByPartner.values.maxOrNull() ?: 0).coerceAtLeast(1)

        val stats = activeList.map { partner ->
            val pTurns = windowTurns.filter { it.partnerId == partner.id }
            val nights = nightsByPartner[partner.id] ?: 0
            val completedOrSchedCount = pTurns.count {
                it.status != ScheduleTurnEntity.TURN_STATUS_POSTPONED
            }
            val postponedCount = pTurns.count {
                it.status == ScheduleTurnEntity.TURN_STATUS_POSTPONED
            }
            val pendingQadha = qadhaRecords.count {
                it.partnerId == partner.id && it.status == QadhaRecordEntity.STATUS_PENDING
            }
            FairnessStat(
                partner = partner,
                totalNights = nights,
                turnsCount = completedOrSchedCount,
                postponedCount = postponedCount,
                pendingQadhaCount = pendingQadha,
                ratioOfMax = (nights.toFloat() / maxNights.toFloat()).coerceIn(0f, 1f),
            )
        }.sortedByDescending { it.totalNights }

        val totalPendingQadha = qadhaRecords.count { it.status == QadhaRecordEntity.STATUS_PENDING }
        val spread = if (stats.size >= 2) {
            abs((stats.maxOf { it.totalNights }) - (stats.minOf { it.totalNights }))
        } else {
            0
        }

        val (title, desc, balanced) = when {
            totalPendingQadha > 0 -> Triple(
                "Perlu Qadha ($totalPendingQadha)",
                "Ada antrean kompensasi yang belum dijadwalkan ulang.",
                false,
            )
            spread <= 3 -> Triple(
                "Seimbang & Ridha",
                "Selisih malam antar kota terjaga dalam batas wajar ($spread malam).",
                true,
            )
            else -> Triple(
                "Perlu Penyesuaian",
                "Selisih $spread malam pada periode $windowDays hari. Pertimbangkan musyawarah.",
                false,
            )
        }

        return FairnessSummary(
            windowDays = windowDays,
            stats = stats,
            statusTitle = title,
            statusDescription = desc,
            isBalanced = balanced,
        )
    }

    // Navigation & selection
    fun selectTab(tab: QasmTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun prevMonth() {
        _uiState.update { it.copy(currentMonth = it.currentMonth.plusMonths(-1)) }
    }

    fun nextMonth() {
        _uiState.update { it.copy(currentMonth = it.currentMonth.plusMonths(1)) }
    }

    fun jumpToJan2027() {
        _uiState.update { it.copy(currentMonth = DateUtils.defaultAnchorYearMonth()) }
    }

    fun jumpToMonth(year: Int, month: Int) {
        _uiState.update { it.copy(currentMonth = com.example.util.SimpleYearMonth(year, month)) }
    }

    fun selectTurn(turn: ScheduleTurnEntity, alsoOpenChecklist: Boolean = false) {
        _uiState.update { state ->
            state.copy(
                selectedTurnId = turn.id,
                checklistTurnId = if (alsoOpenChecklist) turn.id else state.checklistTurnId,
                activeTab = if (alsoOpenChecklist) QasmTab.CHECKLIST else state.activeTab,
            )
        }
        if (alsoOpenChecklist) {
            _checklistTurnId.value = turn.id
            viewModelScope.launch {
                repository.ensureChecklistForTurn(turn, _uiState.value.partnerMap[turn.partnerId])
            }
        }
    }

    fun selectChecklistTurn(turn: ScheduleTurnEntity) {
        _checklistTurnId.value = turn.id
        _uiState.update { it.copy(checklistTurnId = turn.id) }
        viewModelScope.launch {
            repository.ensureChecklistForTurn(turn, _uiState.value.partnerMap[turn.partnerId])
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    suspend fun exportBackup(): String = repository.exportBackup()

    suspend fun restoreBackup(json: String) {
        val settings = repository.restoreBackup(json)
        SafarReminderScheduler.scheduleWeeklyReminder(
            getApplication(),
            settings.reminderEnabled,
            settings.reminderPreset,
        )
        initializedDraftFromDb = false
        showMessage("Backup berhasil dipulihkan.")
    }

    // Partner management (max 4)
    fun savePartner(
        existingId: Int?,
        slotOrder: Int,
        name: String,
        city: String,
        colorKey: String,
        isActive: Boolean,
        defaultNafkahNote: String,
        defaultDepartureTime: String,
        note: String,
        alsoAddToRotation: Boolean = false,
    ) {
        if (name.isBlank() || city.isBlank()) {
            showMessage("Nama dan kota pasangan wajib diisi.")
            return
        }
        viewModelScope.launch {
            try {
                val id = repository.savePartner(
                    existingId = existingId,
                    slotOrder = slotOrder,
                    name = name,
                    city = city,
                    colorKey = colorKey,
                    isActive = isActive,
                    defaultNafkahNote = defaultNafkahNote,
                    defaultDepartureTime = defaultDepartureTime,
                    note = note,
                )
                if (alsoAddToRotation) {
                    val current = _uiState.value.rotationDraftPartnerIds.toMutableList()
                    if (current.size < 4) current.add(id) else current[3] = id
                    _uiState.update { it.copy(rotationDraftPartnerIds = current) }
                }
                showMessage(if (existingId == null) "Pasangan $city ditambahkan." else "Data $city diperbarui.")
            } catch (e: Exception) {
                showMessage(e.message ?: "Gagal menyimpan pasangan.")
            }
        }
    }

    fun togglePartnerActive(partner: PartnerEntity, active: Boolean) {
        viewModelScope.launch {
            repository.setPartnerActive(partner, active)
            showMessage(if (active) "${partner.city} diaktifkan." else "${partner.city} dinonaktifkan sementara.")
        }
    }

    fun deletePartner(partner: PartnerEntity) {
        viewModelScope.launch {
            if (_uiState.value.partners.size <= 1) {
                showMessage("Minimal harus ada 1 pasangan tersimpan.")
                return@launch
            }
            repository.deletePartner(partner.id)
            showMessage("${partner.city} dihapus.")
        }
    }

    // Rotation draft controls
    fun setDraftSlotPartner(positionIndex: Int, partnerId: Int) {
        _uiState.update { state ->
            val list = state.rotationDraftPartnerIds.toMutableList()
            if (positionIndex in list.indices) {
                list[positionIndex] = partnerId
            }
            state.copy(rotationDraftPartnerIds = list)
        }
    }

    fun addDraftSlot(partnerId: Int) {
        _uiState.update { state ->
            if (state.rotationDraftPartnerIds.size >= 4) return@update state
            state.copy(rotationDraftPartnerIds = state.rotationDraftPartnerIds + partnerId)
        }
    }

    fun removeDraftSlot(positionIndex: Int) {
        _uiState.update { state ->
            if (state.rotationDraftPartnerIds.size <= 1) return@update state
            val list = state.rotationDraftPartnerIds.toMutableList()
            if (positionIndex in list.indices) list.removeAt(positionIndex)
            state.copy(rotationDraftPartnerIds = list)
        }
    }

    fun moveDraftSlot(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val list = state.rotationDraftPartnerIds.toMutableList()
            if (fromIndex in list.indices && toIndex in list.indices) {
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
            }
            state.copy(rotationDraftPartnerIds = list)
        }
    }

    fun applyRotationPattern(rotationIntervalDays: Int) {
        val draft = _uiState.value.rotationDraftPartnerIds
        if (draft.isEmpty()) {
            showMessage("Pilih minimal 1 pasangan dalam siklus rotasi.")
            return
        }
        viewModelScope.launch {
            repository.saveRotationAndRegenerate(
                orderedPartnerIds = draft,
                startEpochDay = _uiState.value.settings.rotationStartEpochDay,
                defaultNights = _uiState.value.settings.defaultNightsPerTurn,
                rotationIntervalDays = rotationIntervalDays,
            )
            showMessage(
                if (rotationIntervalDays == 0) {
                    "Pola rotasi mingguan diterapkan ke jadwal (2027–2028)."
                } else {
                    "Giliran $rotationIntervalDays hari diterapkan bergiliran (2027–2028)."
                }
            )
        }
    }

    // Postponed / Qadha management
    fun markTurnPostponed(
        turn: ScheduleTurnEntity,
        reason: String,
        addToQadha: Boolean,
        replacementPartnerId: Int?,
    ) {
        viewModelScope.launch {
            repository.markTurnPostponed(turn, reason, addToQadha, replacementPartnerId)
            val city = _uiState.value.partnerMap[turn.partnerId]?.city ?: "Tujuan"
            showMessage(
                if (addToQadha) "Giliran $city ditunda & masuk antrean qadha."
                else "Giliran $city ditandai berhalangan."
            )
        }
    }

    fun restoreTurn(turn: ScheduleTurnEntity) {
        val settings = _uiState.value.settings
        val defaultDuration = settings.rotationIntervalDays.takeIf { it > 0 }
            ?: settings.defaultNightsPerTurn
        viewModelScope.launch {
            repository.restoreTurn(turn, defaultDuration)
            showMessage("Jadwal dipulihkan ke pola normal.")
        }
    }

    fun updateTurnDetail(
        turn: ScheduleTurnEntity,
        nights: Int,
        departureTime: String,
        partnerId: Int,
        reasonNote: String,
    ) {
        viewModelScope.launch {
            repository.updateTurnNightsAndDeparture(turn, nights, departureTime, partnerId, reasonNote)
            showMessage("Detail jadwal diperbarui.")
        }
    }

    fun addManualQadha(partnerId: Int, dateEpochDay: Long, reason: String, nightsOwed: Int, notes: String) {
        viewModelScope.launch {
            repository.addManualQadha(partnerId, dateEpochDay, reason, nightsOwed, notes)
            showMessage("Catatan qadha ditambahkan ke antrean.")
        }
    }

    fun markQadhaCompleted(record: QadhaRecordEntity) {
        viewModelScope.launch {
            repository.updateQadhaStatus(record, QadhaRecordEntity.STATUS_COMPLETED)
            showMessage("Status qadha ditandai selesai / ridha.")
        }
    }

    fun scheduleQadhaOnTurn(record: QadhaRecordEntity, targetTurnId: Int) {
        viewModelScope.launch {
            repository.completeQadhaWithTurn(record, targetTurnId)
            showMessage("Kompensasi qadha diterapkan ke akhir pekan terpilih.")
        }
    }

    fun deleteQadha(record: QadhaRecordEntity) {
        viewModelScope.launch {
            repository.deleteQadha(record.id)
            showMessage("Catatan qadha dihapus.")
        }
    }

    // Checklist actions
    fun toggleChecklistItem(item: ChecklistItemEntity) {
        viewModelScope.launch {
            repository.setChecklistItemChecked(item.id, !item.isChecked)
        }
    }

    fun updateChecklistSubtitle(item: ChecklistItemEntity, subtitle: String) {
        viewModelScope.launch {
            repository.updateChecklistItemSubtitle(item.id, subtitle)
            showMessage("Catatan checklist diperbarui.")
        }
    }

    fun completeTransition() {
        val turn = _uiState.value.checklistTurn ?: return
        viewModelScope.launch {
            repository.completeTransitionForTurn(turn)
            val city = _uiState.value.partnerMap[turn.partnerId]?.city ?: "Tujuan"
            showMessage("Transisi ke $city selesai. Bismillah, semoga safar berkah.")
        }
    }

    fun setFairnessWindow(days: Int) {
        viewModelScope.launch {
            repository.updateFairnessWindow(days)
        }
    }

    fun nextAdvice() {
        viewModelScope.launch {
            repository.cycleAdviceIndex()
        }
    }

    // WorkManager reminder settings
    fun updateReminder(enabled: Boolean, preset: String) {
        viewModelScope.launch {
            repository.updateReminderSettings(enabled, preset)
            SafarReminderScheduler.scheduleWeeklyReminder(getApplication(), enabled, preset)
            showMessage(
                if (enabled) "Pengingat aktif (${SafarReminderScheduler.presetLabel(preset)})."
                else "Pengingat mingguan dimatikan."
            )
        }
    }

    fun updateReminderSound(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateReminderSound(enabled)
            showMessage(
                if (enabled) "Bunyi pengingat diaktifkan."
                else "Bunyi pengingat dimatikan."
            )
        }
    }

    fun updateReminderSoundVolume(volume: Int) {
        viewModelScope.launch {
            repository.updateReminderSoundVolume(volume)
        }
    }

    fun triggerTestReminder() {
        SafarReminderScheduler.sendTestReminderNow(getApplication())
        showMessage("Notifikasi tes dijadwalkan melalui WorkManager.")
    }

    fun resetAllData() {
        initializedDraftFromDb = false
        viewModelScope.launch {
            repository.resetAllData()
            showMessage("Data dikembalikan ke contoh awal QasmPlanner.")
        }
    }

    fun buildShareSummaryText(): String {
        val state = _uiState.value
        val monthTitle = state.currentMonth.formatTitleId()
        val monthStart = state.currentMonth.firstDay().toEpochDay()
        val monthEnd = monthStart + state.currentMonth.lengthOfMonth().toLong() - 1L
        val turnsInMonth = state.turns.filter {
            it.startDateEpochDay <= monthEnd && it.endDateEpochDay >= monthStart
        }

        val sb = StringBuilder()
        sb.append("Jadwal QasmPlanner — $monthTitle\n")
        sb.append("────────────────────\n")
        if (turnsInMonth.isEmpty()) {
            sb.append("Belum ada jadwal akhir pekan pada bulan ini.\n")
        } else {
            turnsInMonth.forEach { t ->
                val city = state.partnerMap[t.partnerId]?.city ?: "—"
                val range = DateUtils.formatDateRangeId(t.startDateEpochDay, t.endDateEpochDay)
                val statusLabel = when (t.status) {
                    ScheduleTurnEntity.TURN_STATUS_POSTPONED -> " [Berhalangan]"
                    ScheduleTurnEntity.TURN_STATUS_QADHA -> " [Qadha]"
                    else -> ""
                }
                sb.append("• $range: $city$statusLabel (${t.departureTime})\n")
            }
        }
        if (state.pendingQadhaRecords.isNotEmpty()) {
            sb.append("\nAntrean Qadha: ${state.pendingQadhaRecords.size} jadwal\n")
        }
        return sb.toString().trim()
    }
}
