package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QadhaRecordEntity
import com.example.ui.QasmUiState
import com.example.ui.components.QasmCard
import com.example.ui.components.QasmPrimaryButton
import com.example.ui.theme.CityColorKey
import com.example.ui.theme.QasmTheme
import com.example.util.DateUtils

@Composable
fun RotationScreen(
    state: QasmUiState,
    onSlotClick: (Int) -> Unit,
    onAddSlotClick: () -> Unit,
    onAddFourthPartnerClick: () -> Unit,
    onApplyPattern: (Int) -> Unit,
    onQadhaClick: (QadhaRecordEntity) -> Unit,
    onOpenPostponeDialog: () -> Unit,
    onSelectFairnessWindow: (Int) -> Unit,
    onOpenAddQadhaDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pendingQadha = state.pendingQadhaRecords
    val completedQadha = state.qadhaRecords.filter { it.status != QadhaRecordEntity.STATUS_PENDING }
    var selectedIntervalDays by remember(state.settings.rotationIntervalDays) {
        mutableIntStateOf(state.settings.rotationIntervalDays)
    }
    var customIntervalText by remember(state.settings.rotationIntervalDays) {
        mutableStateOf(
            state.settings.rotationIntervalDays
                .takeIf { it > 7 }
                ?.toString()
                .orEmpty()
        )
    }
    val customIntervalIsValid = customIntervalText.toIntOrNull()?.let { it in 8..365 } == true
    val canApplyInterval = customIntervalText.isEmpty() && selectedIntervalDays in 0..7 ||
        customIntervalIsValid

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Card 1: Ritme Berulang (Siklus)
            item {
                QasmCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Ritme Berulang (Siklus)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (state.hasUnsavedRotationChanges) {
                            StatusChip(
                                text = "Belum disimpan",
                                bg = QasmTheme.colors.warningBg,
                                fg = QasmTheme.colors.warning,
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Horizontal cycle slots (max 4)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        state.rotationDraftPartnerIds.forEachIndexed { idx, partnerId ->
                            val partner = state.partnerMap[partnerId]
                            val cityColor = CityColorKey.fromKey(partner?.colorKey ?: "BLUE")
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    onClick = { onSlotClick(idx) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (QasmTheme.colors.isDark) cityColor.darkTint else cityColor.tint,
                                    border = BorderStroke(1.2.dp, cityColor.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(106.dp)
                                        .testTag("rotation_slot_${idx + 1}"),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 4.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(cityColor.solid),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = Color.White,
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = (partner?.city ?: "—").uppercase(),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = cityColor.labelId,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                if (idx == 3 && state.partners.size < 4) {
                                    TextButton(
                                        onClick = onAddFourthPartnerClick,
                                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("add_fourth_partner_button"),
                                    ) {
                                        Text(
                                            text = "+ Tambah\nIstri Ke-4",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 13.sp,
                                        )
                                    }
                                }
                            }
                        }

                        if (state.rotationDraftPartnerIds.size < 4) {
                            Surface(
                                onClick = onAddSlotClick,
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.2.dp, QasmTheme.colors.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(106.dp)
                                    .testTag("add_rotation_slot_button"),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Tambah slot rotasi",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Tambah\nSlot",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Ketuk kotak siklus untuk mengubah urutan pasangan. Jika semua tinggal di lokasi yang sama, atur nama kota yang sama di Profil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Lama Giliran di Lokasi",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Pola Jumat mempertahankan jadwal mingguan. Pilih 1–7 hari atau masukkan 8–365 hari untuk giliran berurutan tanpa jeda; pengaturan berlaku sampai diubah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = selectedIntervalDays == 0,
                            onClick = {
                                selectedIntervalDays = 0
                                customIntervalText = ""
                            },
                            label = { Text("Jumat") },
                            modifier = Modifier.testTag("rotation_interval_weekly"),
                        )
                        (1..3).forEach { days ->
                            FilterChip(
                                selected = selectedIntervalDays == days,
                                onClick = {
                                    selectedIntervalDays = days
                                    customIntervalText = ""
                                },
                                label = { Text("$days hari") },
                                modifier = Modifier.testTag("rotation_interval_${days}_days"),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (4..7).forEach { days ->
                            FilterChip(
                                selected = selectedIntervalDays == days,
                                onClick = {
                                    selectedIntervalDays = days
                                    customIntervalText = ""
                                },
                                label = { Text("$days hari") },
                                modifier = Modifier.testTag("rotation_interval_${days}_days"),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customIntervalText,
                        onValueChange = { input ->
                            customIntervalText = input.filter(Char::isDigit).take(3)
                            val parsed = customIntervalText.toIntOrNull()
                            if (parsed != null && parsed in 8..365) {
                                selectedIntervalDays = parsed
                            }
                        },
                        label = { Text("Atau jumlah hari lain (8–365)") },
                        supportingText = {
                            Text(
                                if (customIntervalText.isEmpty() && selectedIntervalDays > 7) {
                                    "Masukkan jumlah hari 8–365."
                                } else {
                                    "Giliran berjalan terus, termasuk melewati pergantian bulan."
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rotation_custom_interval_days"),
                    )

                    Spacer(Modifier.height(2.dp))
                    QasmPrimaryButton(
                        text = "Terapkan Pola Otomatis",
                        onClick = { onApplyPattern(selectedIntervalDays) },
                        enabled = canApplyInterval,
                        modifier = Modifier.testTag("apply_rotation_button"),
                    )
                }
            }

            // Card 2: Kompensasi & Qadha (Berhalangan)
            item {
                QasmCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Kompensasi & Qadha (Berhalangan)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onOpenAddQadhaDialog,
                            modifier = Modifier.testTag("add_manual_qadha_button"),
                        ) {
                            Text("+ Catat", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (pendingQadha.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = QasmTheme.colors.successBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = QasmTheme.colors.success,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Alhamdulillah, tidak ada antrean qadha yang tertunda.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = QasmTheme.colors.success,
                                )
                            }
                        }
                    } else {
                        pendingQadha.forEach { record ->
                            val partner = state.partnerMap[record.partnerId]
                            val dateStr = DateUtils.civilFromDays(record.originalDateEpochDay).formatDayMonthId()
                            Surface(
                                onClick = { onQadhaClick(record) },
                                shape = RoundedCornerShape(14.dp),
                                color = QasmTheme.colors.cardSurface,
                                border = BorderStroke(1.dp, QasmTheme.colors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qadha_item_${record.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Berhalangan ke ${partner?.city ?: "—"} ($dateStr)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = record.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        StatusChip(
                                            text = "Status: Perlu Qadha (${record.nightsOwed} Malam)",
                                            bg = QasmTheme.colors.warningBg,
                                            fg = QasmTheme.colors.warning,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Kelola qadha",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (completedQadha.isNotEmpty()) {
                        Text(
                            text = "${completedQadha.size} catatan qadha telah dijadwalkan/selesai",
                            style = MaterialTheme.typography.labelSmall,
                            color = QasmTheme.colors.mutedText,
                        )
                    }

                    HorizontalDivider(color = QasmTheme.colors.divider)

                    // Toggle row to mark a weekend postponed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenPostponeDialog() }
                            .padding(vertical = 4.dp)
                            .testTag("toggle_mark_postponed_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tandai Berhalangan / Tunda",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Catat alasan & masukkan antrean qadha",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = pendingQadha.isNotEmpty(),
                            onCheckedChange = { onOpenPostponeDialog() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }

            // Card 3: Rekap Keadilan Bermalam (30 / 60 / 90 Hari)
            item {
                val fairness = state.fairness
                QasmCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Rekap Keadilan Bermalam",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // 30 / 60 / 90 Day Window Selector Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(30, 60, 90).forEach { days ->
                            val selected = fairness.windowDays == days
                            Surface(
                                onClick = { onSelectFairnessWindow(days) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        QasmTheme.colors.cardBorder
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("fairness_window_$days"),
                            ) {
                                Text(
                                    text = "$days Hari",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Horizontal progress bars per partner
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        fairness.stats.forEach { stat ->
                            val cityColor = CityColorKey.fromKey(stat.partner.colorKey)
                            val animatedRatio by animateFloatAsState(
                                targetValue = stat.ratioOfMax.coerceAtLeast(if (stat.totalNights > 0) 0.08f else 0f),
                                animationSpec = tween(durationMillis = 420),
                                label = "fairness_bar_${stat.partner.id}",
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stat.partner.city,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(78.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(QasmTheme.colors.divider),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedRatio)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(cityColor.solid),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "${stat.totalNights} Malam",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(64.dp),
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Ridha / Fairness Status Pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (fairness.isBalanced) QasmTheme.colors.successBg else QasmTheme.colors.warningBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (fairness.isBalanced) Icons.Filled.Balance else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = if (fairness.isBalanced) QasmTheme.colors.success else QasmTheme.colors.warning,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = fairness.statusTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (fairness.isBalanced) QasmTheme.colors.success else QasmTheme.colors.warning,
                                )
                                Text(
                                    text = fairness.statusDescription,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Text(
                        text = "Keadilan dihitung dari ridha & mabit yang disepakati",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
