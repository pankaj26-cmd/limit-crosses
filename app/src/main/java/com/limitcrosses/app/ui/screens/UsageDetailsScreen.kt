package com.limitcrosses.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.limitcrosses.app.R
import com.limitcrosses.app.domain.repository.DailyHistoryItem
import com.limitcrosses.app.ui.theme.*
import com.limitcrosses.app.ui.viewmodel.UsageViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageDetailsScreen(
    viewModel: UsageViewModel,
    onBack: () -> Unit
) {
    val report by viewModel.currentReport.collectAsState()
    val history by viewModel.historyItems.collectAsState()
    val diagnostics by viewModel.diagnostics.collectAsState()
    val scorecard by viewModel.scorecard.collectAsState()
    val context = LocalContext.current

    Scaffold(
        containerColor = CosmicBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.usage_details_title), color = CosmicTextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = CosmicTextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_refresh), tint = CosmicTextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CosmicBackground)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Diagnostics Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.usage_diagnostics_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CosmicSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.usage_last_polled, diagnostics.lastPolledString),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CosmicTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.usage_timezone, diagnostics.timezoneString),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CosmicTextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.usage_cloud_sync_status),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CosmicSuccess
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Discipline Streak Banner (Real 7-Day Tracking)
            val streakDays = report?.streakDays ?: 0
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, if (streakDays > 0) CosmicSuccess.copy(alpha = 0.6f) else CosmicCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (streakDays > 0) CosmicSuccess else CosmicTextMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Discipline Streak",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CosmicTextPrimary
                            )
                            Text(
                                text = if (streakDays > 0) "$streakDays consecutive day${if (streakDays == 1) "" else "s"} within daily limit" else "Stay below today's cap to start a streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmicTextSecondary
                            )
                        }
                    }
                    Text(
                        text = "${streakDays}d",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = if (streakDays > 0) CosmicSuccess else CosmicTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Weekly Habit Scorecard & Peak-Hour Heatmap (Feature 3)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicSecondary.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Weekly Habit Scorecard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CosmicTextPrimary)
                            Text("Badge: ${scorecard.milestoneBadge}", style = MaterialTheme.typography.labelSmall, color = CosmicSecondary, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val shareText = "Limit Crosses Weekly Scorecard:\n• Reclaimed: +${scorecard.hoursReclaimed} hrs saved\n• Discipline Streak: ${streakDays}d (${scorecard.milestoneBadge})\n• Top Trigger: ${scorecard.topAppName} (${scorecard.topAppPercent}%)\n• Peak Window: ${scorecard.peakRiskHourLabel}"
                                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(android.content.Intent.createChooser(intent, "Share Weekly Scorecard"))
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CosmicSecondary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = CosmicSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CosmicSecondary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("HOURS RECLAIMED", fontSize = 10.sp, color = CosmicTextMuted)
                            Text("+${scorecard.hoursReclaimed}h", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = CosmicSuccess)
                        }
                        Column {
                            Text("TOP APP", fontSize = 10.sp, color = CosmicTextMuted)
                            Text("${scorecard.topAppName} (${scorecard.topAppPercent}%)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CosmicTextPrimary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PEAK RISK", fontSize = 10.sp, color = CosmicTextMuted)
                            Text(scorecard.peakRiskHourLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CosmicDanger)
                        }
                    }

                    Text("Today's 24-Hour Usage Heatmap (Light -> Heavy):", style = MaterialTheme.typography.labelSmall, color = CosmicTextSecondary)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0..11, 12..23).forEach { range ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                range.forEach { hour ->
                                    val lvl = scorecard.hourlyBuckets.getOrElse(hour) { 0 }
                                    val cellColor = when (lvl) {
                                        0 -> CosmicSurface
                                        1 -> CosmicPrimary.copy(alpha = 0.45f)
                                        2 -> CosmicSecondary.copy(alpha = 0.78f)
                                        else -> CosmicDanger
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(cellColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${hour}", fontSize = 8.sp, color = Color.White.copy(alpha = 0.85f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 7-Day History Bar Chart + Table
            Text(
                text = stringResource(R.string.usage_history_7days),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (history.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CosmicCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        history.reversed().forEach { item ->
                            val maxRef = maxOf(item.limitMinutes, 1)
                            val ratio = (item.usedMinutes.toFloat() / maxRef.toFloat()).coerceIn(0.06f, 1f)
                            val overLimit = item.usedMinutes >= item.limitMinutes && item.limitMinutes > 0
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${item.usedMinutes}m",
                                    fontSize = 10.sp,
                                    color = if (overLimit) CosmicDanger else CosmicTextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .height(84.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(ratio)
                                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                            .background(if (overLimit) CosmicDanger else CosmicPrimary)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.dateString.take(3),
                                    fontSize = 10.sp,
                                    color = CosmicTextMuted
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            history.forEach { item ->
                HistoryRow(item = item)
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HistoryRow(item: DailyHistoryItem) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CosmicSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, CosmicCardBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.dateString,
                    fontWeight = FontWeight.SemiBold,
                    color = CosmicTextPrimary
                )
                Text(
                    text = "Cap: ${item.limitMinutes} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = CosmicTextMuted
                )
            }

            Text(
                text = "${item.usedMinutes} min",
                fontWeight = FontWeight.Bold,
                color = CosmicTextPrimary,
                modifier = Modifier.padding(end = 12.dp)
            )

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (item.reachedCap) CosmicDanger.copy(alpha = 0.2f) else CosmicSuccess.copy(alpha = 0.2f)
            ) {
                Text(
                    text = if (item.reachedCap) stringResource(R.string.usage_status_reached) else stringResource(R.string.usage_status_within),
                    color = if (item.reachedCap) CosmicDanger else CosmicSuccess,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

