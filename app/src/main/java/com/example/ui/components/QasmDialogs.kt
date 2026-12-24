package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.PartnerEntity
import com.example.data.local.QadhaRecordEntity
import com.example.data.local.ScheduleTurnEntity
import com.example.ui.theme.CityColorKey
import com.example.ui.theme.QasmTheme
import com.example.util.DateUtils

@Composable
fun PartnerEditorDialog(
    existing: PartnerEntity?,
    slotOrder: Int,
    canDelete: Boolean,
    showAddToRotationOption: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        city: String,
        colorKey: String,
        isActive: Boolean,
        nafkahNote: String,
        departureTime: String,
        note: String,
        addToRotation: Boolean,
    ) -> Unit,
    onDelete: (PartnerEntity) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var city by remember { mutableStateOf(existing?.city ?: "") }
    var colorKey by remember {
        mutableStateOf(
            existing?.colorKey ?: when (slotOrder) {
                1 -> "ORANGE"
                2 -> "BLUE"
                3 -> "GREEN"
                else -> "PURPLE"
            }
        )
    }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }
    var nafkahNote by remember { mutableStateOf(existing?.defaultNafkahNote ?: "") }
    var departureTime by remember { mutableStateOf(existing?.defaultDepartureTime ?: "16:30 WIB") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var addToRotation by remember { mutableStateOf(showAddToRotationOption) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QasmTheme.colors.cardSurface,
        title = {
            Text(
                text = if (existing == null) "Tambah Pasangan #$slotOrder" else "Edit Pasangan #${existing.slotOrder}",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama / Panggilan") },
                    placeholder = { Text("Contoh: Aisyah / Rumah Jakarta") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_name_input"),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Kota Tujuan") },
                    placeholder = { Text("Contoh: Jakarta / Bogor") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_city_input"),
                )
                Text(
                    text = "Warna Penanda Kota",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CityColorKey.entries.forEach { option ->
                        val selected = option.key == colorKey
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(option.solid)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { colorKey = option.key }
                                .testTag("color_pick_${option.key.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = option.labelId,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = departureTime,
                    onValueChange = { departureTime = it },
                    label = { Text("Jam Pamit Default") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nafkahNote,
                    onValueChange = { nafkahNote = it },
                    label = { Text("Catatan Nafkah Default") },
                    placeholder = { Text("Kebutuhan kota aman") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan Tambahan (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Status Aktif dalam Jadwal", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                if (showAddToRotationOption) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { addToRotation = !addToRotation },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = addToRotation, onCheckedChange = { addToRotation = it })
                        Text(
                            text = "Masukkan ke siklus rotasi saat ini",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (existing != null && canDelete) {
                    TextButton(
                        onClick = {
                            onDelete(existing)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("delete_partner_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            tint = QasmTheme.colors.danger,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus Pasangan", color = QasmTheme.colors.danger)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeName = name.ifBlank { city }
                    onSave(safeName, city, colorKey, isActive, nafkahNote, departureTime, note, addToRotation)
                    onDismiss()
                },
                enabled = city.isNotBlank() || name.isNotBlank(),
                modifier = Modifier.testTag("save_partner_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

@Composable
fun SlotPickerDialog(
    slotIndex: Int,
    totalSlots: Int,
    currentPartnerId: Int,
    activePartners: List<PartnerEntity>,
    onDismiss: () -> Unit,
    onPickPartner: (Int) -> Unit,
    onMoveSlot: (Int) -> Unit,
    onRemoveSlot: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QasmTheme.colors.cardSurface,
        title = {
            Text(
                text = "Ubah Siklus Pekan #${slotIndex + 1}",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih pasangan / kota untuk urutan pekan ini:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                activePartners.forEach { partner ->
                    val cc = CityColorKey.fromKey(partner.colorKey)
                    val selected = partner.id == currentPartnerId
                    Surface(
                        onClick = {
                            onPickPartner(partner.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            if (QasmTheme.colors.isDark) cc.darkTint else cc.tint
                        } else QasmTheme.colors.cardSurface,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) cc.solid else QasmTheme.colors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(cc.solid)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "${partner.name} (${partner.city})",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Terpilih",
                                    tint = cc.solid,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onMoveSlot(slotIndex - 1)
                            onDismiss()
                        },
                        enabled = slotIndex > 0,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Geser")
                    }
                    OutlinedButton(
                        onClick = {
                            onMoveSlot(slotIndex + 1)
                            onDismiss()
                        },
                        enabled = slotIndex < totalSlots - 1,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Geser")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
                if (totalSlots > 1) {
                    TextButton(
                        onClick = {
                            onRemoveSlot()
                            onDismiss()
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text("Hapus Slot #${slotIndex + 1}", color = QasmTheme.colors.danger)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        },
    )
}

@Composable
fun PostponeTurnDialog(
    targetTurn: ScheduleTurnEntity,
    availableTurns: List<ScheduleTurnEntity>,
    partners: List<PartnerEntity>,
    allowTurnSelection: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (turn: ScheduleTurnEntity, reason: String, addToQadha: Boolean, replacementId: Int?) -> Unit,
) {
    var selectedTurn by remember { mutableStateOf(targetTurn) }
    var reason by remember { mutableStateOf(targetTurn.reasonNote) }
    var addToQadha by remember { mutableStateOf(true) }
    var replacementId by remember { mutableStateOf<Int?>(null) }

    val partnerMap = remember(partners) { partners.associateBy { it.id } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QasmTheme.colors.cardSurface,
        title = { Text("Tandai Berhalangan / Tunda", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (allowTurnSelection && availableTurns.isNotEmpty()) {
                    Text(
                        text = "Pilih akhir pekan yang ditunda:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    availableTurns.take(4).forEach { t ->
                        val p = partnerMap[t.partnerId]
                        val range = DateUtils.formatDateRangeId(t.startDateEpochDay, t.endDateEpochDay)
                        FilterChip(
                            selected = selectedTurn.id == t.id,
                            onClick = { selectedTurn = t },
                            label = { Text("${p?.city ?: "—"} ($range)") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    val p = partnerMap[selectedTurn.partnerId]
                    val range = DateUtils.formatDateRangeId(selectedTurn.startDateEpochDay, selectedTurn.endDateEpochDay)
                    Text(
                        text = "Jadwal: ${p?.city ?: "—"} • $range",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Alasan Berhalangan") },
                    placeholder = { Text("Contoh: Dinas luar kota / sakit") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("postpone_reason_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { addToQadha = !addToQadha },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = addToQadha, onCheckedChange = { addToQadha = it })
                    Text(
                        text = "Masukkan ke antrean kompensasi / Qadha",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Text(
                    text = "Pengganti sementara (opsional):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = replacementId == null,
                        onClick = { replacementId = null },
                        label = { Text("Kosong") },
                    )
                    partners.filter { it.isActive && it.id != selectedTurn.partnerId }.take(2).forEach { p ->
                        FilterChip(
                            selected = replacementId == p.id,
                            onClick = { replacementId = p.id },
                            label = { Text(p.city) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(selectedTurn, reason, addToQadha, replacementId)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = QasmTheme.colors.warning),
                modifier = Modifier.testTag("confirm_postpone_button"),
            ) {
                Text("Simpan Status", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

@Composable
fun QadhaDetailDialog(
    record: QadhaRecordEntity,
    partner: PartnerEntity?,
    upcomingTurns: List<ScheduleTurnEntity>,
    partnerMap: Map<Int, PartnerEntity>,
    onDismiss: () -> Unit,
    onMarkCompleted: () -> Unit,
    onScheduleToTurn: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    val dateText = DateUtils.civilFromDays(record.originalDateEpochDay).formatShortId()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QasmTheme.colors.cardSurface,
        title = { Text("Kelola Kompensasi Qadha", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Kota: ${partner?.city ?: "—"} ($dateText)",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = "Alasan: ${record.reason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Kewajiban qadha: ${record.nightsOwed} malam",
                    style = MaterialTheme.typography.bodySmall,
                    color = QasmTheme.colors.warning,
                )
                if (record.notes.isNotBlank()) {
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = QasmTheme.colors.mutedText,
                    )
                }

                Text(
                    text = "Jadwalkan pengganti pada akhir pekan berikut:",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
                upcomingTurns.take(3).forEach { turn ->
                    val range = DateUtils.formatDateRangeId(turn.startDateEpochDay, turn.endDateEpochDay)
                    val curCity = partnerMap[turn.partnerId]?.city ?: "—"
                    OutlinedButton(
                        onClick = {
                            onScheduleToTurn(turn.id)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("$range (saat ini: $curCity)")
                    }
                }

                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text("Hapus Catatan Qadha", color = QasmTheme.colors.danger)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onMarkCompleted()
                    onDismiss()
                },
                modifier = Modifier.testTag("complete_qadha_button"),
            ) {
                Text("Tandai Selesai / Ridha")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        },
    )
}

@Composable
fun AddManualQadhaDialog(
    partners: List<PartnerEntity>,
    defaultDateEpochDay: Long,
    onDismiss: () -> Unit,
    onSave: (partnerId: Int, dateEpochDay: Long, reason: String, nightsOwed: Int, notes: String) -> Unit,
) {
    val active = partners.filter { it.isActive }
    var selectedPartnerId by remember { mutableIntStateOf(active.firstOrNull()?.id ?: 0) }
    var reason by remember { mutableStateOf("") }
    var nights by remember { mutableIntStateOf(3) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QasmTheme.colors.cardSurface,
        title = { Text("Catat Qadha Manual", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pilih Kota:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    active.take(4).forEach { p ->
                        FilterChip(
                            selected = selectedPartnerId == p.id,
                            onClick = { selectedPartnerId = p.id },
                            label = { Text(p.city) },
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Alasan") },
                    placeholder = { Text("Contoh: Tugas kantor mendadak") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Jumlah malam qadha:", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (nights > 1) nights-- }) { Text("−") }
                        Text("$nights", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = { if (nights < 7) nights++ }) { Text("+") }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (Opsional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedPartnerId != 0) {
                        onSave(selectedPartnerId, defaultDateEpochDay, reason, nights, notes)
                    }
                    onDismiss()
                },
            ) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
fun ChecklistNoteDialog(
    item: ChecklistItemEntity,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(item.subtitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QasmTheme.colors.cardSurface,
        title = { Text(item.title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.detailNote.isNotBlank()) {
                    Text(
                        text = item.detailNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Catatan / Jam / Keterangan") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(text)
                    onDismiss()
                },
            ) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
