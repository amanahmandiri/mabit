package com.example.ui

import com.example.data.local.AdabAdvice
import com.example.data.local.AdabWisdom
import com.example.data.local.AppSettingsEntity
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.PartnerEntity
import com.example.data.local.QadhaRecordEntity
import com.example.data.local.ScheduleTurnEntity
import com.example.util.DateUtils
import com.example.util.SimpleYearMonth

enum class QasmTab(val label: String) {
    CALENDAR("Kalender"),
    ROTATION("Atur Rotasi"),
    CHECKLIST("Adab Pamit"),
    PROFILE("Profil"),
}

data class FairnessStat(
    val partner: PartnerEntity,
    val totalNights: Int,
    val turnsCount: Int,
    val postponedCount: Int,
    val pendingQadhaCount: Int,
    val ratioOfMax: Float,
)

data class FairnessSummary(
    val windowDays: Int,
    val stats: List<FairnessStat>,
    val statusTitle: String,
    val statusDescription: String,
    val isBalanced: Boolean,
)

data class QasmUiState(
    val isLoading: Boolean = true,
    val activeTab: QasmTab = QasmTab.CALENDAR,
    val currentMonth: SimpleYearMonth = DateUtils.defaultAnchorYearMonth(),
    val partners: List<PartnerEntity> = emptyList(),
    val rotationDraftPartnerIds: List<Int> = emptyList(),
    val savedRotationPartnerIds: List<Int> = emptyList(),
    val turns: List<ScheduleTurnEntity> = emptyList(),
    val qadhaRecords: List<QadhaRecordEntity> = emptyList(),
    val settings: AppSettingsEntity = AppSettingsEntity(
        rotationStartEpochDay = DateUtils.ROTATION_START_JAN_2027.toEpochDay()
    ),
    val selectedTurnId: Int? = null,
    val checklistTurnId: Int? = null,
    val checklistItems: List<ChecklistItemEntity> = emptyList(),
    val fairness: FairnessSummary = FairnessSummary(
        windowDays = 30,
        stats = emptyList(),
        statusTitle = "Seimbang & Ridha",
        statusDescription = "Keadilan dihitung dari ridha & mabit yang disepakati",
        isBalanced = true,
    ),
    val searchQuery: String = "",
    val snackbarMessage: String? = null,
) {
    val activePartners: List<PartnerEntity>
        get() = partners.filter { it.isActive }

    val partnerMap: Map<Int, PartnerEntity>
        get() = partners.associateBy { it.id }

    val selectedTurn: ScheduleTurnEntity?
        get() = turns.firstOrNull { it.id == selectedTurnId }
            ?: turns.firstOrNull {
                it.startDateEpochDay == DateUtils.ROTATION_START_JAN_2027.toEpochDay()
            }
            ?: turns.firstOrNull()

    val checklistTurn: ScheduleTurnEntity?
        get() = turns.firstOrNull { it.id == checklistTurnId } ?: selectedTurn

    val pendingQadhaRecords: List<QadhaRecordEntity>
        get() = qadhaRecords.filter { it.status == QadhaRecordEntity.STATUS_PENDING }

    val currentAdvice: AdabAdvice
        get() = AdabWisdom.ADVICE_LIST[
            settings.currentAdviceIndex.mod(AdabWisdom.ADVICE_LIST.size)
        ]

    val hasUnsavedRotationChanges: Boolean
        get() = rotationDraftPartnerIds != savedRotationPartnerIds
}
