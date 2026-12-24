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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AdabWisdom
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.ScheduleTurnEntity
import com.example.ui.QasmUiState
import com.example.ui.components.QasmBannerCard
import com.example.ui.components.QasmCrescentLogo
import com.example.ui.components.QasmPrimaryButton
import com.example.ui.theme.AmiriArabicFamily
import com.example.ui.theme.CityColorKey
import com.example.ui.theme.QasmTheme
import com.example.util.DateUtils

@Composable
fun ChecklistScreen(
    state: QasmUiState,
    onSelectChecklistTurn: (ScheduleTurnEntity) -> Unit,
    onToggleItem: (ChecklistItemEntity) -> Unit,
    onEditItemNote: (ChecklistItemEntity) -> Unit,
    onNextAdvice: () -> Unit,
    onCompleteTransition: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTurn = state.checklistTurn
    val activePartner = activeTurn?.let { state.partnerMap[it.partnerId] }
    val upcomingTurns = remember(state.turns) {
        val start = DateUtils.ROTATION_START_JAN_2027.toEpochDay()
        state.turns.filter { it.startDateEpochDay >= start }.take(6)
    }
    var showDoaSafar by remember { mutableStateOf(false) }

    val checkedCount = state.checklistItems.count { it.isChecked }
    val totalCount = state.checklistItems.size.coerceAtLeast(1)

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
            // Schedule Header Banner
            item {
                val dateFull = activeTurn?.let {
                    DateUtils.civilFromDays(it.startDateEpochDay).formatFullId()
                } ?: "Jumat, 1 Jan 2027"
                QasmBannerCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Jadwal:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Ke ${activePartner?.city ?: "—"} ($dateFull)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "$checkedCount/$totalCount",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // Quick turn switcher chips
            if (upcomingTurns.isNotEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(upcomingTurns, key = { it.id }) { turn ->
                            val partner = state.partnerMap[turn.partnerId]
                            val cityColor = CityColorKey.fromKey(partner?.colorKey ?: "BLUE")
                            val isSelected = turn.id == activeTurn?.id
                            val d = DateUtils.civilFromDays(turn.startDateEpochDay)
                            Surface(
                                onClick = { onSelectChecklistTurn(turn) },
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) cityColor.solid else QasmTheme.colors.cardSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) cityColor.solid else QasmTheme.colors.cardBorder,
                                ),
                                modifier = Modifier.testTag("checklist_turn_chip_${turn.id}"),
                            ) {
                                Text(
                                    text = "${partner?.city ?: "—"} • ${d.day} ${DateUtils.monthShortName(d.month)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Connected Vertical Timeline Checklist
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    state.checklistItems.forEachIndexed { idx, item ->
                        val isLast = idx == state.checklistItems.lastIndex
                        val isDoaItem = item.orderIndex == 4
                        ChecklistTimelineRow(
                            item = item,
                            isLast = isLast,
                            onToggle = { onToggleItem(item) },
                            onEdit = {
                                if (isDoaItem) {
                                    showDoaSafar = !showDoaSafar
                                } else {
                                    onEditItemNote(item)
                                }
                            },
                            isDoaItem = isDoaItem,
                        )
                        if (isDoaItem) {
                            AnimatedVisibility(visible = showDoaSafar) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = QasmTheme.colors.cardSurface,
                                    border = BorderStroke(1.dp, QasmTheme.colors.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 44.dp, bottom = 12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = AdabWisdom.DOA_SAFAR_ARABIC,
                                            fontFamily = AmiriArabicFamily,
                                            fontSize = 20.sp,
                                            lineHeight = 32.sp,
                                            textAlign = TextAlign.End,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Text(
                                            text = AdabWisdom.DOA_SAFAR_LATIN,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontStyle = FontStyle.Italic,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = AdabWisdom.DOA_SAFAR_ARTI,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Nasihat Syariat Banner Card (tap to cycle wisdom quotes)
            item {
                val advice = state.currentAdvice
                QasmBannerCard(
                    modifier = Modifier
                        .clickable { onNextAdvice() }
                        .testTag("nasihat_syariat_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.width(46.dp),
                        ) {
                            QasmCrescentLogo(
                                size = 34.dp,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = advice.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Ganti nasihat",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = advice.arabicShort,
                                fontFamily = AmiriArabicFamily,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = advice.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "— ${advice.source} (ketuk untuk nasihat berikutnya)",
                                style = MaterialTheme.typography.labelSmall,
                                color = QasmTheme.colors.mutedText,
                            )
                        }
                    }
                }
            }

            // Primary Action CTA
            item {
                Spacer(Modifier.height(2.dp))
                QasmPrimaryButton(
                    text = "Selesaikan Transisi & Mulai Safar",
                    onClick = onCompleteTransition,
                    modifier = Modifier.testTag("complete_transition_button"),
                )
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ChecklistTimelineRow(
    item: ChecklistItemEntity,
    isLast: Boolean,
    isDoaItem: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .testTag("checklist_item_${item.orderIndex}"),
        verticalAlignment = Alignment.Top,
    ) {
        // Left timeline track: checkbox + vertical connecting line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(34.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (item.isChecked) MaterialTheme.colorScheme.primary
                        else QasmTheme.colors.cardSurface
                    )
                    .border(
                        width = 1.6.dp,
                        color = if (item.isChecked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            QasmTheme.colors.cardBorder
                        },
                        shape = RoundedCornerShape(6.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (item.isChecked) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selesai",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(1.8.dp)
                        .height(46.dp)
                        .background(
                            if (item.isChecked) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            } else {
                                QasmTheme.colors.divider
                            }
                        )
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        // Text content
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp, bottom = if (isLast) 8.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Trailing action (expand Doa Safar or edit note/departure time)
        IconButton(
            onClick = onEdit,
            modifier = Modifier.testTag("checklist_edit_${item.orderIndex}"),
        ) {
            Icon(
                imageVector = if (isDoaItem) Icons.Filled.MenuBook else Icons.Filled.Edit,
                contentDescription = if (isDoaItem) "Baca doa safar lengkap" else "Edit catatan",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
