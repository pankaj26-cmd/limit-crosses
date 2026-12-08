package com.limitcrosses.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limitcrosses.app.ui.theme.*

@Composable
fun UiStylePickerScreen(
    currentStyle: AppUiStyle,
    currentThemeMode: AppThemeMode,
    showOnLaunchEnabled: Boolean,
    onSelectStyle: (AppUiStyle) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleShowOnLaunch: (Boolean) -> Unit,
    onConfirmContinue: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = CosmicPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Choose Your App UI",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CosmicTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Pick any of ${AppUiStyle.entries.size} unique designs. Your choice updates every screen & next launch animation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CosmicTextSecondary
                    )
                }
            }

            // Quick Dark / Light / System Theme Row
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicSurface,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val sel = mode == currentThemeMode
                        FilterChip(
                            selected = sel,
                            onClick = { onSelectThemeMode(mode) },
                            label = {
                                Text(
                                    text = when (mode) {
                                        AppThemeMode.SYSTEM -> "Auto"
                                        AppThemeMode.DARK -> "Dark"
                                        AppThemeMode.LIGHT -> "Light"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CosmicPrimary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = CosmicCard,
                                labelColor = CosmicTextSecondary
                            )
                        )
                    }
                }
            }

            // 6 UI Architectures 2-Column Grid
            val rows = AppUiStyle.entries.chunked(2)
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { style ->
                        UiStylePreviewCard(
                            style = style,
                            isSelected = style == currentStyle,
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectStyle(style) }
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Preference: Show on every app open vs only in Settings
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicSurface,
                border = BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ask on every app open",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CosmicTextPrimary
                        )
                        Text(
                            text = "You can always switch UI styles later in Settings.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CosmicTextMuted
                        )
                    }
                    Switch(
                        checked = showOnLaunchEnabled,
                        onCheckedChange = onToggleShowOnLaunch
                    )
                }
            }

            // Primary Continue Button
            Button(
                onClick = onConfirmContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(styleCornerRadius(currentStyle)),
                colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Launch with ${currentStyle.title}",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
