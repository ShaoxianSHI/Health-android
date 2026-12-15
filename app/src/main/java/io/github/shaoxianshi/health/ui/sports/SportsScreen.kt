package io.github.shaoxianshi.health.ui.sports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.components.IconBadge
import io.github.shaoxianshi.health.ui.components.PageHeader
import io.github.shaoxianshi.health.ui.components.Pill
import io.github.shaoxianshi.health.ui.components.SectionHeader
import io.github.shaoxianshi.health.ui.components.SyncErrorBanner
import io.github.shaoxianshi.health.ui.theme.MetricColors
import io.github.shaoxianshi.health.ui.theme.SportGroup
import io.github.shaoxianshi.health.ui.theme.activityTypeLabel
import io.github.shaoxianshi.health.ui.theme.distanceUnit
import io.github.shaoxianshi.health.ui.theme.distanceValue
import io.github.shaoxianshi.health.ui.theme.formatClock
import io.github.shaoxianshi.health.ui.theme.formatClockDuration
import io.github.shaoxianshi.health.ui.theme.formatDateWithWeekday
import io.github.shaoxianshi.health.ui.theme.formatDecimal
import io.github.shaoxianshi.health.ui.theme.formatInt
import io.github.shaoxianshi.health.ui.theme.formatSyncTime
import io.github.shaoxianshi.health.ui.theme.sportGroup
import io.github.shaoxianshi.health.ui.theme.sportGroupLabel
import io.github.shaoxianshi.health.ui.theme.trainingEffectLabel
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportsScreen(
    snapshot: HealthSnapshot,
    today: LocalDate,
    isSyncing: Boolean,
    syncError: String?,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenActivity: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = snapshot.profile?.zoneId ?: ZoneId.systemDefault()
    val imperial = snapshot.profile?.usesImperialUnits ?: false
    var filterName by rememberSaveable { mutableStateOf(SportGroup.All.name) }
    val selectedGroup = runCatching { SportGroup.valueOf(filterName) }.getOrDefault(SportGroup.All)
    val allActivities = snapshot.activities
    val filtered = if (selectedGroup == SportGroup.All) {
        allActivities
    } else {
        allActivities.filter { sportGroup(it.typeKey) == selectedGroup }
    }
    val grouped = filtered.groupBy { it.date }.toSortedMap(compareByDescending { it })

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                PageHeader(
                    title = "运动",
                    subtitle = "共 ${allActivities.size} 次运动 · 更新于 ${formatSyncTime(snapshot.syncedAtMillis, zone)}",
                    onOpenSettings = onOpenSettings,
                )
            }
            if (syncError != null) {
                item(key = "sync_error") {
                    SyncErrorBanner(message = syncError, onRetry = onRetry)
                }
            }
            item(key = "summary") {
                SportsSummaryCard(
                    activities = filtered,
                    selectedGroup = selectedGroup,
                    imperial = imperial,
                )
            }
            item(key = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SportGroup.entries.forEach { group ->
                        SportFilterChip(
                            label = sportGroupLabel(group),
                            selected = group == selectedGroup,
                            onClick = { filterName = group.name },
                        )
                    }
                }
            }

            if (allActivities.isEmpty()) {
                item(key = "empty_all") {
                    EmptySportsCard(
                        title = "还没有运动记录",
                        message = "佩戴佳明设备完成一次运动并同步后，会出现在这里。",
                    )
                }
            } else if (filtered.isEmpty()) {
                item(key = "empty_filter") {
                    EmptySportsCard(
                        title = "这个分类下还没有记录",
                        message = "换一个分类看看，或者同步更早的日期范围。",
                    )
                }
            } else {
                grouped.forEach { (date, activities) ->
                    item(key = "date_$date") {
                        DateHeader(date = date, today = today)
                    }
                    activities.forEach { activity ->
                        item(key = "activity_${activity.id}") {
                            ActivityCard(
                                activity = activity,
                                imperial = imperial,
                                onClick = { onOpenActivity(activity.id) },
                            )
                        }
                    }
                }
            }

            item(key = "footer") {
                Text(
                    text = "运动数据来自 Garmin Connect · 只读同步",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SportFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = if (selected) null else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun SportsSummaryCard(
    activities: List<ActivityRecord>,
    selectedGroup: SportGroup,
    imperial: Boolean,
) {
    val count = activities.size
    val totalSeconds = activities.sumOf { it.durationSeconds ?: 0.0 }
    val totalMeters = activities.sumOf { it.distanceMeters ?: 0.0 }
    val totalCalories = activities.sumOf { it.calories ?: 0.0 }
    val totalLoad = activities.sumOf { it.trainingLoad ?: 0.0 }
    val durationValue: String
    val durationUnit: String
    if (totalSeconds >= 3600) {
        durationValue = formatDecimal(totalSeconds / 3600.0, 1)
        durationUnit = "小时"
    } else {
        durationValue = (totalSeconds / 60.0).roundToInt().toString()
        durationUnit = "分钟"
    }
    val distanceText = formatDecimal(distanceValue(totalMeters, imperial), 1)

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                tint = MaterialTheme.colorScheme.primary,
                size = 40.dp,
                iconSize = 22.dp,
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "运动概览",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (selectedGroup == SportGroup.All) "全部运动" else sportGroupLabel(selectedGroup),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Pill(
                text = "$count 次",
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryStat(
                label = "运动次数",
                value = count.toString(),
                unit = "次",
                modifier = Modifier.weight(1f),
            )
            SummaryStat(
                label = "总时长",
                value = durationValue,
                unit = durationUnit,
                modifier = Modifier.weight(1f),
            )
            SummaryStat(
                label = "总距离",
                value = distanceText,
                unit = distanceUnit(imperial),
                modifier = Modifier.weight(1f),
            )
        }
        if (totalCalories > 0 || totalLoad > 0) {
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (totalCalories > 0) {
                        Text(
                            text = "消耗 ${formatInt(totalCalories.roundToInt())} 千卡",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (totalLoad > 0) {
                        Text(
                            text = "训练负荷 ${totalLoad.roundToInt()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DateHeader(date: LocalDate, today: LocalDate) {
    val label = when (date) {
        today -> "今天 · ${formatDateWithWeekday(date)}"
        today.minusDays(1) -> "昨天 · ${formatDateWithWeekday(date)}"
        else -> formatDateWithWeekday(date)
    }
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 8.dp, start = 2.dp, bottom = 2.dp),
    )
}

@Composable
private fun ActivityCard(
    activity: ActivityRecord,
    imperial: Boolean,
    onClick: () -> Unit,
) {
    val tint = activityColor(activity.typeKey)
    val typeLabel = activityTypeLabel(activity.typeKey)
    val title = activity.name.takeIf { it.isNotBlank() && it != typeLabel } ?: typeLabel
    val te = activity.aerobicTrainingEffect?.takeIf { it > 0 }
    val showDistance = activity.distanceMeters != null && activity.distanceMeters > 1.0
    val distanceText = if (showDistance) {
        formatDecimal(distanceValue(activity.distanceMeters, imperial), 2)
    } else {
        activity.calories?.let { formatInt(it.roundToInt()) } ?: "—"
    }
    val distanceLabel = if (showDistance) "距离（${distanceUnit(imperial)}）" else "热量（千卡）"

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = activityIcon(activity.typeKey),
                tint = tint,
                size = 42.dp,
                iconSize = 23.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = if (title == typeLabel) {
                        formatClock(activity.start)
                    } else {
                        "${formatClock(activity.start)} · $typeLabel"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            ActivityStat(
                label = distanceLabel,
                value = distanceText,
                modifier = Modifier.weight(1f),
            )
            ActivityStat(
                label = "用时",
                value = formatClockDuration(activity.durationSeconds),
                modifier = Modifier.weight(1f),
            )
            ActivityStat(
                label = "平均心率",
                value = activity.averageHeartRate?.let { "${formatDecimal(it, 0)} bpm" } ?: "—",
                modifier = Modifier.weight(1f),
            )
        }
        if (te != null || activity.calories != null || activity.trainingLoad != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (te != null) {
                    Pill(
                        text = "有氧 ${formatDecimal(te, 1)} · ${trainingEffectLabel(activity.trainingEffectLabel)}",
                        containerColor = tint.copy(alpha = 0.13f),
                        contentColor = tint,
                    )
                }
                activity.calories?.let { calories ->
                    Pill(
                        text = "${formatInt(calories.roundToInt())} 千卡",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                activity.trainingLoad?.let { load ->
                    Pill(
                        text = "负荷 ${load.roundToInt()}",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptySportsCard(title: String, message: String) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBadge(
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                tint = MetricColors.neutral,
                size = 52.dp,
                iconSize = 28.dp,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
