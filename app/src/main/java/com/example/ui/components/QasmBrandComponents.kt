package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.QasmTab
import com.example.ui.theme.QasmTheme

/** Minimalist emerald crescent moon + 4-point star emblem matching QasmPlanner branding. */
@Composable
fun QasmCrescentLogo(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    val cutColor = QasmTheme.colors.barSurface
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val radius = w * 0.44f
        val center = Offset(w * 0.46f, h * 0.52f)
        drawCircle(color = tint, radius = radius, center = center)
        drawCircle(
            color = cutColor,
            radius = radius * 0.78f,
            center = Offset(w * 0.62f, h * 0.41f),
        )
        // Small 4-point star accent inside crescent opening
        val sx = w * 0.68f
        val sy = h * 0.34f
        val sr = w * 0.14f
        val star = Path().apply {
            moveTo(sx, sy - sr)
            lineTo(sx + sr * 0.28f, sy - sr * 0.28f)
            lineTo(sx + sr, sy)
            lineTo(sx + sr * 0.28f, sy + sr * 0.28f)
            lineTo(sx, sy + sr)
            lineTo(sx - sr * 0.28f, sy + sr * 0.28f)
            lineTo(sx - sr, sy)
            lineTo(sx - sr * 0.28f, sy - sr * 0.28f)
            close()
        }
        drawPath(star, color = tint)
    }
}

@Composable
fun QasmTopBar(
    title: String,
    showLogo: Boolean = false,
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(
        color = QasmTheme.colors.barSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = if (showBack) 4.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBack) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("topbar_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                } else if (showLogo) {
                    QasmCrescentLogo(size = 26.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = if (showLogo) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                actions()
            }
            HorizontalDivider(thickness = 1.dp, color = QasmTheme.colors.divider)
        }
    }
}

@Composable
fun QasmBottomNavBar(
    activeTab: QasmTab,
    pendingQadhaCount: Int,
    onSelectTab: (QasmTab) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(QasmTheme.colors.barSurface),
    ) {
        HorizontalDivider(thickness = 1.dp, color = QasmTheme.colors.divider)
        NavigationBar(
            containerColor = QasmTheme.colors.barSurface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars,
        ) {
            QasmTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val icon = when (tab) {
                    QasmTab.CALENDAR -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
                    QasmTab.ROTATION -> if (selected) Icons.Filled.Repeat else Icons.Outlined.Repeat
                    QasmTab.CHECKLIST -> if (selected) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline
                    QasmTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.PersonOutline
                }
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    icon = {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(22.dp),
                            )
                            if (tab == QasmTab.ROTATION && pendingQadhaCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            color = QasmTheme.colors.warning,
                                            shape = RoundedCornerShape(50),
                                        )
                                )
                            }
                        }
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@Composable
fun QasmCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = QasmTheme.colors.cardSurface,
    borderColor: Color = QasmTheme.colors.cardBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun QasmBannerCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    QasmCard(
        modifier = modifier,
        backgroundColor = QasmTheme.colors.bannerSurface,
        borderColor = QasmTheme.colors.cardBorder,
        contentPadding = contentPadding,
        content = content,
    )
}

@Composable
fun QasmPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(25.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}
