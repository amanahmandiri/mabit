package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PartnerEntity
import com.example.data.local.ScheduleTurnEntity
import com.example.ui.theme.CityColorKey
import com.example.ui.theme.QasmTheme
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurnDetailBottomSheet(
    turn: ScheduleTurnEntity,
    partners: List<PartnerEntity>,
    onDismiss: () -> Unit,
    onSaveDetail: (nights: Int, departureTime: String, partnerId: Int, note: String) -> Unit,
    onOpenChecklist: () -> Unit,
    onOpenPostpone: () -> Unit,
    onRestore: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nights by remember(turn.id) { mutableIntStateOf(turn.nightsCount) }
    var departure by remember(turn.id) { mutableStateOf(turn.departureTime) }
    var partnerId by remember(turn.id) { mutableIntStateOf(turn.partnerId) }
    var note by remember(turn.id) { mutableStateOf(turn.reasonNote) }

    val rangeText = DateUtils.formatDateRangeId(turn.startDateEpochDay, turn.endDateEpochDay)
    val isPostponed = turn.status == ScheduleTurnEntity.TURN_STATUS_POSTPONED

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = QasmTheme.colors.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Detail Akhir Pekan • $rangeText",
                style = MaterialTheme.typography.titleMedium,
            )

            Text("Kota / Pasangan:", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                partners.filter { it.isActive }.take(4).forEach { p ->
                    FilterChip(
                        selected = partnerId == p.id,
                        onClick = { partnerId = p.id },
                        label = { Text(p.city) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Jumlah malam mabit:", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (nights > 0) nights-- }) { Text("−") }
                    Text("$nights malam", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { if (nights < 7) nights++ }) { Text("+") }
                }
            }

            OutlinedTextField(
                value = departure,
                onValueChange = { departure = it },
                label = { Text("Jam Berangkat (Jumat)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan / Alasan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onOpenChecklist()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Adab Pamit")
                }
                OutlinedButton(
                    onClick = {
                        if (isPostponed) onRestore() else onOpenPostpone()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = if (isPostponed) Icons.Filled.Refresh else Icons.Filled.EventBusy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPostponed) "Pulihkan" else "Berhalangan")
                }
            }

            Button(
                onClick = {
                    onSaveDetail(nights, departure, partnerId, note)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_turn_detail_button"),
                shape = RoundedCornerShape(24.dp),
            ) {
                Text("Simpan Perubahan")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchSchedulesSheet(
    query: String,
    onQueryChange: (String) -> Unit,
    turns: List<ScheduleTurnEntity>,
    partnerMap: Map<Int, PartnerEntity>,
    onSelectTurn: (ScheduleTurnEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val filtered = remember(query, turns, partnerMap) {
        val q = query.trim().lowercase()
        val base = if (q.isEmpty()) turns.take(20) else turns.filter { t ->
            val p = partnerMap[t.partnerId]
            val range = DateUtils.formatDateRangeId(t.startDateEpochDay, t.endDateEpochDay).lowercase()
            (p?.city?.lowercase()?.contains(q) == true) ||
                (p?.name?.lowercase()?.contains(q) == true) ||
                t.reasonNote.lowercase().contains(q) ||
                t.status.lowercase().contains(q) ||
                range.contains(q)
        }
        base.take(30)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = QasmTheme.colors.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Cari Jadwal Giliran", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Cari kota (Subang, Bekasi), bulan, atau alasan...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Bersihkan")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_schedule_input"),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.id }) { turn ->
                    val p = partnerMap[turn.partnerId]
                    val cc = CityColorKey.fromKey(p?.colorKey ?: "BLUE")
                    val range = DateUtils.formatDateRangeId(turn.startDateEpochDay, turn.endDateEpochDay)
                    Surface(
                        onClick = {
                            onSelectTurn(turn)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = QasmTheme.colors.cardSurface,
                        border = BorderStroke(1.dp, QasmTheme.colors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(cc.solid)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${p?.city ?: "—"} • $range",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                )
                                if (turn.reasonNote.isNotBlank()) {
                                    Text(
                                        text = turn.reasonNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = "${turn.nightsCount} mlm",
                                style = MaterialTheme.typography.labelSmall,
                                color = cc.solid,
                            )
                        }
                    }
                }
            }
        }
    }
}
