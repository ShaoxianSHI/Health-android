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
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.components.PageHeader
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
import io.github.shaoxianshi.health.ui.theme.sportGroup
import io.github.shaoxianshi.health.ui.theme.sportGroupLabel
import java.time.LocalDate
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 136.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                PageHeader(
                    title = "运动",
                    onOpenSettings = onOpenSettings,
                    hasSyncError = syncError != null,
                    onRetrySync = onRetry,
                )
            }
            if (syncError != null) {
                item(key = "sync_error") {
                    SyncErrorBanner(message = syncError, onRetry = onRetry)
                }
            }
            item(key = "summary") {
                SportsSummaryCard(activities = filtered, imperial = imperial)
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

            if (allActivities.isEmpty() || filtered.isEmpty()) {
                item(key = "empty") {
                    EmptySportsCard(
                        title = if (allActivities.isEmpty()) "还没有运动记录" else "这个分类下还没有记录",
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
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = if (selected) null else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun SportsSummaryCard(
    activities: List<ActivityRecord>,
    imperial: Boolean,
) {
    val count = activities.size
    val totalSeconds = activities.sumOf { it.durationSeconds ?: 0.0 }
    val totalMeters = activities.sumOf { it.distanceMeters ?: 0.0 }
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
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryIconStat(
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                tint = MetricColors.steps,
                value = count.toString(),
                unit = "次",
                modifier = Modifier.weight(1f),
            )
            SummaryIconStat(
                icon = Icons.Default.Timer,
                tint = MetricColors.sleep,
                value = durationValue,
                unit = durationUnit,
                modifier = Modifier.weight(1f),
            )
            SummaryIconStat(
                icon = Icons.Default.Route,
                tint = MetricColors.bodyBattery,
                value = distanceText,
                unit = distanceUnit(imperial),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryIconStat(
    icon: ImageVector,
    tint: Color,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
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
        today -> "今天"
        today.minusDays(1) -> "昨天"
        else -> formatDateWithWeekday(date)
    }
    Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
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
    val distanceText = formatDecimal(distanceValue(activity.distanceMeters, imperial), 2)
    val caloriesText = activity.calories?.let { "${formatInt(it.roundToInt())} 千卡" }

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = activityIcon(activity.typeKey),
                contentDescription = typeLabel,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = formatClock(activity.start),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (activity.isFavorite) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "已收藏",
                    tint = MetricColors.intensity,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(3.dp))
            }
            if (activity.isPr) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "个人纪录",
                    tint = MetricColors.steps,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(3.dp))
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(11.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showDistance) {
                ActivityValue(
                    icon = Icons.Default.Route,
                    text = "$distanceText ${distanceUnit(imperial)}",
                    tint = MetricColors.distance,
                    description = "距离",
                )
            } else if (caloriesText != null) {
                ActivityValue(
                    icon = Icons.Default.LocalFireDepartment,
                    text = caloriesText,
                    tint = MetricColors.calories,
                    description = "热量",
                )
            }
            activity.durationSeconds?.let {
                ActivityValue(
                    icon = Icons.Default.Timer,
                    text = formatClockDuration(it),
                    tint = MetricColors.neutral,
                    description = "用时",
                )
            }
            activity.averageHeartRate?.let {
                ActivityValue(
                    icon = Icons.Default.Favorite,
                    text = "${formatDecimal(it, 0)} bpm",
                    tint = MetricColors.heart,
                    description = "平均心率",
                )
            }
        }
        if (te != null || (showDistance && caloriesText != null) || activity.trainingLoad != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                te?.let {
                    ActivityValue(
                        icon = Icons.Default.TrendingUp,
                        text = formatDecimal(it, 1),
                        tint = tint,
                        description = "有氧训练效果",
                    )
                }
                if (showDistance && caloriesText != null) {
                    ActivityValue(
                        icon = Icons.Default.LocalFireDepartment,
                        text = caloriesText,
                        tint = MetricColors.calories,
                        description = "热量",
                    )
                }
                activity.trainingLoad?.let {
                    ActivityValue(
                        icon = Icons.Default.Bolt,
                        text = it.roundToInt().toString(),
                        tint = MetricColors.intensity,
                        description = "训练负荷",
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityValue(
    icon: ImageVector,
    text: String,
    tint: Color,
    description: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptySportsCard(title: String) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 28.dp, horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                contentDescription = null,
                tint = MetricColors.neutral,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
