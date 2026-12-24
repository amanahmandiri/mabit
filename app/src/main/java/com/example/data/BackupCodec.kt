package com.example.data

import com.example.data.local.AppSettingsEntity
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.PartnerEntity
import com.example.data.local.QadhaRecordEntity
import com.example.data.local.RotationSlotEntity
import com.example.data.local.ScheduleTurnEntity
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal data class BackupData(
    val partners: List<PartnerEntity>,
    val rotationSlots: List<RotationSlotEntity>,
    val turns: List<ScheduleTurnEntity>,
    val qadhaRecords: List<QadhaRecordEntity>,
    val checklistItems: List<ChecklistItemEntity>,
    val settings: AppSettingsEntity,
)

internal object BackupCodec {
    private const val FORMAT_VERSION = 1
    private const val MAX_BACKUP_SIZE_BYTES = 10 * 1024 * 1024

    fun encode(data: BackupData): String {
        val text = JSONObject()
            .put("formatVersion", FORMAT_VERSION)
            .put("partners", JSONArray().apply { data.partners.forEach { put(it.toJson()) } })
            .put("rotationSlots", JSONArray().apply { data.rotationSlots.forEach { put(it.toJson()) } })
            .put("turns", JSONArray().apply { data.turns.forEach { put(it.toJson()) } })
            .put("qadhaRecords", JSONArray().apply { data.qadhaRecords.forEach { put(it.toJson()) } })
            .put("checklistItems", JSONArray().apply { data.checklistItems.forEach { put(it.toJson()) } })
            .put("settings", data.settings.toJson())
            .toString(2)
        validateSize(text)
        return text
    }

    fun decode(text: String): BackupData {
        validateSize(text)
        try {
            return decodeValidated(JSONObject(text))
        } catch (error: JSONException) {
            throw IllegalArgumentException("File backup tidak valid atau rusak.", error)
        }
    }

    private fun decodeValidated(root: JSONObject): BackupData {
        require(root.int("formatVersion") == FORMAT_VERSION) {
            "Versi format backup tidak didukung."
        }
        val data = BackupData(
            partners = root.array("partners").map { it.partner() },
            rotationSlots = root.array("rotationSlots").map { it.rotationSlot() },
            turns = root.array("turns").map { it.turn() },
            qadhaRecords = root.array("qadhaRecords").map { it.qadhaRecord() },
            checklistItems = root.array("checklistItems").map { it.checklistItem() },
            settings = root.objectValue("settings").settings(),
        )
        data.validate()
        return data
    }

    private fun BackupData.validate() {
        require(settings.id == 1) { "Pengaturan backup tidak valid." }
        require(settings.rotationIntervalDays in 0..365) { "Pola rotasi dalam backup tidak valid." }
        require(settings.reminderSoundVolume in 0..100) { "Volume pengingat dalam backup tidak valid." }
        require(settings.reminderPreset in setOf(
            AppSettingsEntity.REMINDER_THURSDAY_EVENING,
            AppSettingsEntity.REMINDER_FRIDAY_MORNING,
            AppSettingsEntity.REMINDER_FRIDAY_NOON,
        )) { "Jadwal pengingat dalam backup tidak valid." }
        require(partners.isNotEmpty() && partners.map { it.id }.all { it > 0 } && partners.hasUnique { it.id }) {
            "Daftar pasangan dalam backup tidak valid."
        }
        require(rotationSlots.hasUnique { it.position } && rotationSlots.all {
            it.position > 0 && it.partnerId > 0
        }) { "Urutan rotasi dalam backup tidak valid." }
        require(turns.map { it.id }.all { it > 0 } && turns.hasUnique { it.id } && turns.all {
            it.partnerId > 0 && it.status in setOf(
                ScheduleTurnEntity.TURN_STATUS_SCHEDULED,
                ScheduleTurnEntity.TURN_STATUS_COMPLETED,
                ScheduleTurnEntity.TURN_STATUS_POSTPONED,
                ScheduleTurnEntity.TURN_STATUS_QADHA,
            )
        }) { "Jadwal dalam backup tidak valid." }
        require(qadhaRecords.map { it.id }.all { it > 0 } && qadhaRecords.hasUnique { it.id } && qadhaRecords.all {
            it.partnerId > 0 && it.status in setOf(
                    QadhaRecordEntity.STATUS_PENDING,
                    QadhaRecordEntity.STATUS_SCHEDULED,
                    QadhaRecordEntity.STATUS_COMPLETED,
                )
        }) { "Data qadha dalam backup tidak valid." }
        require(checklistItems.map { it.id }.all { it > 0 } && checklistItems.hasUnique { it.id } && checklistItems.all {
            it.turnId > 0
        }) { "Checklist dalam backup tidak valid." }
    }

    private fun <T, K> List<T>.hasUnique(key: (T) -> K): Boolean = map(key).toSet().size == size

    private fun validateSize(text: String) {
        require(
            text.length <= MAX_BACKUP_SIZE_BYTES &&
                text.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_SIZE_BYTES,
        ) { "Ukuran file backup melebihi 10 MB." }
    }

    private fun PartnerEntity.toJson() = JSONObject()
        .put("id", id).put("slotOrder", slotOrder).put("name", name).put("city", city)
        .put("colorKey", colorKey).put("isActive", isActive)
        .put("defaultNafkahNote", defaultNafkahNote)
        .put("defaultDepartureTime", defaultDepartureTime).put("note", note)

    private fun RotationSlotEntity.toJson() =
        JSONObject().put("position", position).put("partnerId", partnerId)

    private fun ScheduleTurnEntity.toJson() = JSONObject()
        .put("id", id).put("startDateEpochDay", startDateEpochDay)
        .put("endDateEpochDay", endDateEpochDay).put("partnerId", partnerId)
        .put("nightsCount", nightsCount).put("status", status).put("reasonNote", reasonNote)
        .put("departureTime", departureTime).put("isManuallyAdjusted", isManuallyAdjusted)

    private fun QadhaRecordEntity.toJson() = JSONObject()
        .put("id", id).put("partnerId", partnerId).put("originalTurnId", originalTurnId.jsonValue())
        .put("originalDateEpochDay", originalDateEpochDay).put("reason", reason)
        .put("status", status).put("nightsOwed", nightsOwed)
        .put("compensationDateEpochDay", compensationDateEpochDay.jsonValue())
        .put("notes", notes).put("createdAt", createdAt)

    private fun ChecklistItemEntity.toJson() = JSONObject()
        .put("id", id).put("turnId", turnId).put("orderIndex", orderIndex)
        .put("title", title).put("subtitle", subtitle).put("detailNote", detailNote)
        .put("isChecked", isChecked)

    private fun AppSettingsEntity.toJson() = JSONObject()
        .put("id", id).put("rotationStartEpochDay", rotationStartEpochDay)
        .put("reminderEnabled", reminderEnabled).put("reminderPreset", reminderPreset)
        .put("reminderSoundEnabled", reminderSoundEnabled)
        .put("reminderSoundVolume", reminderSoundVolume)
        .put("defaultNightsPerTurn", defaultNightsPerTurn)
        .put("rotationIntervalDays", rotationIntervalDays)
        .put("fairnessWindowDays", fairnessWindowDays)
        .put("currentAdviceIndex", currentAdviceIndex)
        .put("lastChecklistCompletedTurnId", lastChecklistCompletedTurnId.jsonValue())

    private fun Any?.jsonValue(): Any = this ?: JSONObject.NULL

    private fun JSONObject.partner() = PartnerEntity(
        id = int("id"), slotOrder = int("slotOrder"), name = string("name"),
        city = string("city"), colorKey = string("colorKey"), isActive = bool("isActive"),
        defaultNafkahNote = string("defaultNafkahNote"),
        defaultDepartureTime = string("defaultDepartureTime"), note = string("note"),
    )

    private fun JSONObject.rotationSlot() =
        RotationSlotEntity(position = int("position"), partnerId = int("partnerId"))

    private fun JSONObject.turn() = ScheduleTurnEntity(
        id = int("id"), startDateEpochDay = long("startDateEpochDay"),
        endDateEpochDay = long("endDateEpochDay"), partnerId = int("partnerId"),
        nightsCount = int("nightsCount"), status = string("status"),
        reasonNote = string("reasonNote"), departureTime = string("departureTime"),
        isManuallyAdjusted = bool("isManuallyAdjusted"),
    )

    private fun JSONObject.qadhaRecord() = QadhaRecordEntity(
        id = int("id"), partnerId = int("partnerId"),
        originalTurnId = nullableInt("originalTurnId"),
        originalDateEpochDay = long("originalDateEpochDay"), reason = string("reason"),
        status = string("status"), nightsOwed = int("nightsOwed"),
        compensationDateEpochDay = nullableLong("compensationDateEpochDay"),
        notes = string("notes"), createdAt = long("createdAt"),
    )

    private fun JSONObject.checklistItem() = ChecklistItemEntity(
        id = int("id"), turnId = int("turnId"), orderIndex = int("orderIndex"),
        title = string("title"), subtitle = string("subtitle"),
        detailNote = string("detailNote"), isChecked = bool("isChecked"),
    )

    private fun JSONObject.settings() = AppSettingsEntity(
        id = int("id"), rotationStartEpochDay = long("rotationStartEpochDay"),
        reminderEnabled = bool("reminderEnabled"), reminderPreset = string("reminderPreset"),
        reminderSoundEnabled = bool("reminderSoundEnabled"),
        reminderSoundVolume = int("reminderSoundVolume"),
        defaultNightsPerTurn = int("defaultNightsPerTurn"),
        rotationIntervalDays = int("rotationIntervalDays"),
        fairnessWindowDays = int("fairnessWindowDays"),
        currentAdviceIndex = int("currentAdviceIndex"),
        lastChecklistCompletedTurnId = nullableInt("lastChecklistCompletedTurnId"),
    )

    private fun JSONObject.array(key: String) = getJSONArray(key).let { array ->
        (0 until array.length()).map { array.getJSONObject(it) }
    }

    private fun JSONObject.objectValue(key: String) = getJSONObject(key)
    private fun JSONObject.string(key: String) = getString(key)
    private fun JSONObject.bool(key: String) = getBoolean(key)
    private fun JSONObject.int(key: String) = getLong(key).also {
        require(it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) { "Nilai backup di luar batas." }
    }.toInt()
    private fun JSONObject.long(key: String) = getLong(key)
    private fun JSONObject.nullableInt(key: String) =
        if (isNull(key)) null else int(key)
    private fun JSONObject.nullableLong(key: String) =
        if (isNull(key)) null else long(key)
}
