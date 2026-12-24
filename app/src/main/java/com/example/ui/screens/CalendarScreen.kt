package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PartnerEntity
import com.example.data.local.ScheduleTurnEntity
import com.example.ui.QasmUiState
import com.example.ui.components.QasmBannerCard
import com.example.ui.components.QasmCard
import com.example.ui.theme.CityColorKey
import com.example.ui.theme.QasmTheme
import com.example.util.DateUtils
import com.example.util.SimpleDate

@Composable
fun CalendarScreen(
    state: QasmUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpJan2027: () -> Unit,
    onTurnClick: (ScheduleTurnEntity) -> Unit,
    onOpenChecklistForTurn: (ScheduleTurnEntity) -> Unit,
    onMarkPostponedClick: (ScheduleTurnEntity) -> Unit,
    onPartnerLegendClick: (PartnerEntity?, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridDays = remember(state.currentMonth) { DateUtils.buildMonthGrid(state.currentMonth) }
    val weeks = remember(gridDays) { gridDays.chunked(7) }

    // Map each epoch day to its ScheduleTurnEntity for O(1) cell lookup
    val turnByDay = remember(state.turns) {
        buildMap<Long, ScheduleTurnEntity> {
            state.turns.forEach { turn ->
                var d = turn.startDateEpochDay
                while (d <= turn.endDateEpochDay) {
                    put(d, turn)
                    d++
                }
            }
        }
    }

    val monthStart = state.currentMonth.firstDay().toEpochDay()
    val monthEnd = monthStart + state.currentMonth.lengthOfMonth().toLong() - 1L
    val monthTurns = remember(state.turns, state.currentMonth) {
        state.turns.filter { it.startDateEpochDay <= monthEnd && it.endDateEpochDay >= monthStart }
    }

    val selectedTurn = state.selectedTurn
    val selectedPartner = selectedTurn?.let { state.partnerMap[it.partnerId] }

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
            // Section Heading
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Jadwal Giliran (Qasm)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    AnimatedVisibility(visible = state.currentMonth != DateUtils.defaultAnchorYearMonth()) {
                        TextButton(
                            onClick = onJumpJan2027,
                            modifier = Modifier.testTag("jump_jan_2027_button"),
                        ) {
                            Text("Jan 2027", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Month Switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onPrevMonth,
                        modifier = Modifier.testTag("month_prev_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Bulan sebelumnya",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = state.currentMonth.formatTitleId(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .widthIn(min = 140.dp),
                        textAlign = TextAlign.Center,
                    )
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.testTag("month_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Bulan berikutnya",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Main Calendar Grid Card
            item {
                QasmCard(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                ) {
                    // Weekday Initials (Monday-first: S S R K J S M)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                    ) {
                        DateUtils.DAY_INITIALS_MONDAY_FIRST.forEachIndexed { idx, initial ->
                            Text(
                                text = initial,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (idx >= 4) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (idx >= 4) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }

                    // Weeks with continuous Fri-Sun weekend pills
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        weeks.forEach { weekDays ->
                            CalendarWeekRow(
                                weekDays = weekDays,
                                currentMonth = state.currentMonth.month,
                                currentYear = state.currentMonth.year,
                                turnByDay = turnByDay,
                                partnerMap = state.partnerMap,
                                selectedTurnId = selectedTurn?.id,
                                onTurnClick = onTurnClick,
                            )
                        }
                    }
                }
            }

            // 2x2 Color Legend Grid (Slots 1..4)
            item {
                PartnerLegendGrid(
                    partners = state.partners,
                    onSlotClick = onPartnerLegendClick,
                )
            }

            // Active Weekend Summary Banner Card
            if (selectedTurn != null) {
                item {
                    val accent = CityColorKey.fromKey(selectedPartner?.colorKey ?: "ORANGE")
                    val rangeText = DateUtils.formatDateRangeId(
                        selectedTurn.startDateEpochDay,
                        selectedTurn.endDateEpochDay,
                    )
                    val isPostponed = selectedTurn.status == ScheduleTurnEntity.TURN_STATUS_POSTPONED
                    val isQadha = selectedTurn.status == ScheduleTurnEntity.TURN_STATUS_QADHA

                    QasmBannerCard(
                        modifier = Modifier
                            .clickable { onTurnClick(selectedTurn) }
                            .testTag("selected_turn_banner"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isPostponed) QasmTheme.colors.warning else accent.solid
                                        )
                                )
                                Text(
                                    text = "Akhir Pekan Ini: ${selectedPartner?.city ?: "—"}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "• $rangeText",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }

                        Text(
                            text = if (isPostponed) {
                                "Berhalangan / Ditunda — ${selectedTurn.reasonNote.ifBlank { "Menunggu penjadwalan qadha" }}"
                            } else {
                                val badge = if (isQadha) " (Qadha)" else ""
                                "Pamit: Jumat ${selectedTurn.departureTime} • Pulang: Minggu Malam$badge"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPostponed) QasmTheme.colors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                onClick = { onOpenChecklistForTurn(selectedTurn) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("banner_checklist_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .minimumInteractiveComponentSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Checklist,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Checklist Pamit",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Surface(
                                onClick = { onMarkPostponedClick(selectedTurn) },
                                shape = RoundedCornerShape(12.dp),
                                color = QasmTheme.colors.cardSurface,
                                border = BorderStroke(1.dp, QasmTheme.colors.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("banner_postpone_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .minimumInteractiveComponentSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isPostponed) Icons.Filled.Refresh else Icons.Filled.EventBusy,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isPostponed) "Pulihkan" else "Berhalangan",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Monthly Turn List Summary
            if (monthTurns.isNotEmpty()) {
                item {
                    Text(
                        text = "Rincian Akhir Pekan Bulan Ini",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(monthTurns, key = { it.id }) { turn ->
                    val partner = state.partnerMap[turn.partnerId]
                    val cityColor = CityColorKey.fromKey(partner?.colorKey ?: "BLUE")
                    val isPostponed = turn.status == ScheduleTurnEntity.TURN_STATUS_POSTPONED
                    val isQadha = turn.status == ScheduleTurnEntity.TURN_STATUS_QADHA
                    val isSelected = turn.id == selectedTurn?.id
                    val range = DateUtils.formatDateRangeId(turn.startDateEpochDay, turn.endDateEpochDay)

                    Surface(
                        onClick = { onTurnClick(turn) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            if (QasmTheme.colors.isDark) cityColor.darkTint else cityColor.tint
                        } else {
                            QasmTheme.colors.cardSurface
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) cityColor.solid else QasmTheme.colors.cardBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("turn_row_${turn.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (isPostponed) QasmTheme.colors.warning else cityColor.solid)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = partner?.city ?: "Pasangan",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            textDecoration = if (isPostponed) TextDecoration.LineThrough else null,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (isPostponed) {
                                        StatusChip(
                                            text = "Berhalangan",
                                            bg = QasmTheme.colors.warningBg,
                                            fg = QasmTheme.colors.warning,
                                        )
                                    } else if (isQadha) {
                                        StatusChip(
                                            text = "Qadha",
                                            bg = MaterialTheme.colorScheme.primaryContainer,
                                            fg = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                                Text(
                                    text = "$range • ${turn.departureTime}" +
                                        if (turn.reasonNote.isNotBlank()) " • ${turn.reasonNote}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "${turn.nightsCount} mlm",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPostponed) QasmTheme.colors.warning else cityColor.solid,
                            )
                        }
                    }
                }
            } else {
                item {
                    QasmCard {
                        Text(
                            text = "Belum ada jadwal untuk ${state.currentMonth.formatTitleId()}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Buka tab Atur Rotasi untuk menerapkan pola otomatis mulai Januari 2027.",
                            style = MaterialTheme.typography.bodySmall,
                            color = QasmTheme.colors.mutedText,
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun CalendarWeekRow(
    weekDays: List<SimpleDate>,
    currentMonth: Int,
    currentYear: Int,
    turnByDay: Map<Long, ScheduleTurnEntity>,
    partnerMap: Map<Int, PartnerEntity>,
    selectedTurnId: Int?,
    onTurnClick: (ScheduleTurnEntity) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        var idx = 0
        while (idx < weekDays.size) {
            val day = weekDays[idx]
            val turn = turnByDay[day.toEpochDay()]
            if (turn != null) {
                // Group consecutive days belonging to the same weekend turn into one continuous pill!
                var endIdx = idx
                while (endIdx + 1 < weekDays.size && turnByDay[weekDays[endIdx + 1].toEpochDay()]?.id == turn.id) {
                    endIdx++
                }
                val span = endIdx - idx + 1
                val partner = partnerMap[turn.partnerId]
                val cityColor = CityColorKey.fromKey(partner?.colorKey ?: "BLUE")
                val isPostponed = turn.status == ScheduleTurnEntity.TURN_STATUS_POSTPONED
                val isSelected = turn.id == selectedTurnId
                val pillColor = if (isPostponed) {
                    QasmTheme.colors.warning.copy(alpha = 0.55f)
                } else {
                    cityColor.solid
                }

                Box(
                    modifier = Modifier
                        .weight(span.toFloat())
                        .height(40.dp)
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(pillColor)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                                    shape = RoundedCornerShape(20.dp),
                                )
                            } else Modifier
                        )
                        .clickable { onTurnClick(turn) }
                        .testTag("calendar_pill_${turn.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (j in idx..endIdx) {
                            val d = weekDays[j]
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = "${d.day}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (isPostponed) TextDecoration.LineThrough else null,
                                    ),
                                    color = Color.White,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(3.5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (turn.status == ScheduleTurnEntity.TURN_STATUS_QADHA) {
                                                Color(0xFFFFE58F)
                                            } else {
                                                Color.White.copy(alpha = 0.8f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
                idx = endIdx + 1
            } else {
                val isCurrentMonth = day.month == currentMonth && day.year == currentYear
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${day.day}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isCurrentMonth) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            QasmTheme.colors.mutedText.copy(alpha = 0.55f)
                        },
                    )
                }
                idx++
            }
        }
    }
}

@Composable
private fun PartnerLegendGrid(
    partners: List<PartnerEntity>,
    onSlotClick: (PartnerEntity?, Int) -> Unit,
) {
    val slotItems = (1..4).map { slot ->
        slot to partners.firstOrNull { it.slotOrder == slot }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slotItems.chunked(2).forEach { rowPair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowPair.forEach { (slotNumber, partner) ->
                    val colorKey = if (partner != null) {
                        CityColorKey.fromKey(partner.colorKey)
                    } else {
                        CityColorKey.PURPLE
                    }
                    Surface(
                        onClick = { onSlotClick(partner, slotNumber) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("legend_slot_$slotNumber"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (partner == null || !partner.isActive) {
                                            colorKey.solid.copy(alpha = if (partner == null) 0.8f else 0.35f)
                                        } else {
                                            colorKey.solid
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (partner == null) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = partner?.city ?: "Pasangan $slotNumber",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (partner?.isActive == false) {
                                        QasmTheme.colors.mutedText
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = when {
                                        partner == null -> "Slot Tersedia"
                                        !partner.isActive -> "Nonaktif"
                                        else -> colorKey.labelId
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusChip(
    text: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
