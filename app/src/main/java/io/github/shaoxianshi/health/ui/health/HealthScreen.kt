package io.github.shaoxianshi.health.ui.health

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.DailyHealth
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.core.model.HrvRecord
import io.github.shaoxianshi.health.core.model.SleepRecord
import io.github.shaoxianshi.health.ui.MetricKind
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.components.LinearProgressBar
import io.github.shaoxianshi.health.ui.components.PageHeader
import io.github.shaoxianshi.health.ui.components.SectionHeader
import io.github.shaoxianshi.health.ui.components.Sparkline
import io.github.shaoxianshi.health.ui.components.SyncErrorBanner
import io.github.shaoxianshi.health.ui.metric.metricColor
import io.github.shaoxianshi.health.ui.metric.metricIcon
import io.github.shaoxianshi.health.ui.metric.metricTitle
import io.github.shaoxianshi.health.ui.sports.activityColor
import io.github.shaoxianshi.health.ui.sports.activityIcon
import io.github.shaoxianshi.health.ui.theme.MetricColors
import io.github.shaoxianshi.health.ui.theme.activityTypeLabel
import io.github.shaoxianshi.health.ui.theme.formatClock
import io.github.shaoxianshi.health.ui.theme.formatClockDuration
import io.github.shaoxianshi.health.ui.theme.formatDateWithWeekday
import io.github.shaoxianshi.health.ui.theme.formatDecimal
import io.github.shaoxianshi.health.ui.theme.formatDistance
import io.github.shaoxianshi.health.ui.theme.formatInt
import io.github.shaoxianshi.health.ui.theme.formatMinutesCompact
import io.github.shaoxianshi.health.ui.theme.hrvStatusLabel
import io.github.shaoxianshi.health.ui.theme.stressLabel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthScreen(
    snapshot: HealthSnapshot,
    today: LocalDate,
    isSyncing: Boolean,
    syncError: String?,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMetric: (MetricKind) -> Unit,
    onOpenActivity: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val imperial = snapshot.profile?.usesImperialUnits ?: false
    val profile = snapshot.profile
    val daily = snapshot.dailyOn(today)
    val sleep = snapshot.sleepOn(today)
    val hrv = snapshot.hrvOn(today)
    val todayActivities = snapshot.activitiesOn(today)
    val recent = snapshot.recentDaily(today, 7)
    val weeklyWeighted = weeklyIntensityMinutes(snapshot, today, profile?.firstDayOfWeek?.value ?: 1)
    val intensityGoal = daily?.intensityGoal ?: 150

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 136.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                PageHeader(
                    title = "健康",
                    subtitle = formatDateWithWeekday(today),
                    onOpenSettings = onOpenSettings,
                    isSyncing = isSyncing,
                    hasSyncError = syncError != null,
                    onRetrySync = onRetry,
                )
            }
            if (syncError != null) {
                item(key = "sync_error") {
                    SyncErrorBanner(message = syncError, onRetry = onRetry)
                }
            }
            item(key = "today") {
                TodaySummaryCard(
                    daily = daily,
                    sleep = sleep,
                    hrv = hrv,
                    onOpenMetric = onOpenMetric,
                )
            }
            item(key = "steps") {
                StepsCard(
                    daily = daily,
                    imperial = imperial,
                    onClick = { onOpenMetric(MetricKind.Steps) },
                )
            }
            item(key = "metrics_header") {
                SectionHeader(
                    title = "健康指标",
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            item(key = "row_sleep_heart") {
                MetricRow(
                    left = { mod ->
                        SleepMetricCard(sleep = sleep, modifier = mod, onClick = { onOpenMetric(MetricKind.Sleep) })
                    },
                    right = { mod ->
                        HeartMetricCard(
                            daily = daily,
                            series = recent.map { it.restingHeartRate?.toDouble() },
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.RestingHeartRate) },
                        )
                    },
                )
            }
            item(key = "row_stress_battery") {
                MetricRow(
                    left = { mod ->
                        StressMetricCard(daily = daily, modifier = mod, onClick = { onOpenMetric(MetricKind.Stress) })
                    },
                    right = { mod ->
                        BodyBatteryMetricCard(
                            daily = daily,
                            series = recent.map { it.bodyBattery?.latest?.toDouble() },
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.BodyBattery) },
                        )
                    },
                )
            }
            item(key = "row_respiration_hydration") {
                MetricRow(
                    left = { mod ->
                        RespirationMetricCard(
                            daily = daily,
                            series = recent.map { it.respirationAverage },
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.Respiration) },
                        )
                    },
                    right = { mod ->
                        HydrationMetricCard(daily = daily, modifier = mod, onClick = { onOpenMetric(MetricKind.Hydration) })
                    },
                )
            }
            item(key = "row_intensity_spo2") {
                if (daily?.spo2Average != null) {
                    MetricRow(
                        left = { mod ->
                            IntensityMetricCard(
                                daily = daily,
                                weeklyWeighted = weeklyWeighted,
                                weeklyGoal = intensityGoal,
                                modifier = mod,
                                compact = true,
                                onClick = { onOpenMetric(MetricKind.Intensity) },
                            )
                        },
                        right = { mod ->
                            SpO2MetricCard(
                                daily = daily,
                                series = recent.map { it.spo2Average },
                                modifier = mod,
                                onClick = { onOpenMetric(MetricKind.SpO2) },
                            )
                        },
                    )
                } else {
                    IntensityMetricCard(
                        daily = daily,
                        weeklyWeighted = weeklyWeighted,
                        weeklyGoal = intensityGoal,
                        modifier = Modifier.fillMaxWidth(),
                        compact = false,
                        onClick = { onOpenMetric(MetricKind.Intensity) },
                    )
                }
            }
            if (todayActivities.isNotEmpty()) {
                item(key = "today_activities") {
                    Column {
                        SectionHeader(
                            title = "今日运动",
                            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(todayActivities, key = { it.id }) { activity ->
                                TodayActivityCard(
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
}

@Composable
private fun TodaySummaryCard(
    daily: DailyHealth?,
    sleep: SleepRecord?,
    hrv: HrvRecord?,
    onOpenMetric: (MetricKind) -> Unit,
) {
    val battery = daily?.bodyBattery?.latest
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        SummaryRow(
            icon = Icons.Default.BatteryChargingFull,
            tint = MetricColors.bodyBattery,
            title = "身体电量",
            detail = null,
            value = battery?.toString() ?: "—",
            unit = if (battery != null) "/ 100" else null,
            progress = battery?.let { it / 100f },
            onClick = { onOpenMetric(MetricKind.BodyBattery) },
        )
        InsetDivider()
        SummaryRow(
            icon = Icons.Default.Bedtime,
            tint = MetricColors.sleep,
            title = "睡眠",
            detail = sleep?.score?.let { "$it 分" },
            value = sleep?.totalMinutes?.let { formatMinutesCompact(it) } ?: "—",
            unit = null,
            progress = null,
            onClick = { onOpenMetric(MetricKind.Sleep) },
        )
        InsetDivider()
        SummaryRow(
            icon = Icons.Default.Timeline,
            tint = MetricColors.hrv,
            title = "HRV",
            detail = hrv?.status?.let { hrvStatusLabel(it) },
            value = hrv?.lastNightAvg?.let { "$it ms" } ?: "—",
            unit = null,
            progress = null,
            onClick = { onOpenMetric(MetricKind.Hrv) },
        )
    }
}

@Composable
private fun SummaryRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    detail: String?,
    value: String,
    unit: String?,
    progress: Float?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (progress != null) {
                Spacer(Modifier.height(6.dp))
                LinearProgressBar(
                    progress = progress,
                    color = tint,
                    modifier = Modifier.width(84.dp),
                    height = 5.dp,
                )
            }
        }
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        if (unit != null) {
            Spacer(Modifier.width(3.dp))
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(2.dp))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun InsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 46.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun StepsCard(
    daily: DailyHealth?,
    imperial: Boolean,
    onClick: () -> Unit,
) {
    val steps = daily?.steps
    val goal = daily?.stepGoal
    val progress = if (steps != null && goal != null && goal > 0) steps.toFloat() / goal else 0f
    HealthCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                contentDescription = null,
                tint = MetricColors.steps,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "步数",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatInt(steps),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (steps != null) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "步",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressBar(
            progress = progress,
            color = MetricColors.steps,
            modifier = Modifier.fillMaxWidth(),
            height = 6.dp,
        )
        if (daily?.stepDistanceMeters != null || daily?.activeCalories != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                daily?.stepDistanceMeters?.let { meters ->
                    IconValue(
                        icon = Icons.Default.Route,
                        text = formatDistance(meters, imperial),
                        tint = MetricColors.distance,
                    )
                }
                daily?.activeCalories?.let { calories ->
                    IconValue(
                        icon = Icons.Default.LocalFireDepartment,
                        text = "${formatInt(calories)} 千卡",
                        tint = MetricColors.calories,
                    )
                }
            }
        }
    }
}

@Composable
private fun IconValue(
    icon: ImageVector,
    text: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun MetricRow(
    left: @Composable (Modifier) -> Unit,
    right: @Composable (Modifier) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        left(Modifier.weight(1f).fillMaxHeight())
        right(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun MetricCardShell(
    kind: MetricKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    HealthCard(
        modifier = modifier.defaultMinSize(minHeight = 126.dp),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = metricIcon(kind),
                contentDescription = null,
                tint = metricColor(kind),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = metricTitle(kind),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun MetricValueRow(
    value: String,
    unit: String?,
    unitColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            lineHeight = 30.sp,
        )
        if (unit != null) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = unit,
                style = MaterialTheme.typography.labelMedium,
                color = unitColor,
                modifier = Modifier.padding(bottom = 4.dp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SleepMetricCard(
    sleep: SleepRecord?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    MetricCardShell(kind = MetricKind.Sleep, onClick = onClick, modifier = modifier) {
        MetricValueRow(value = sleep?.score?.toString() ?: "—", unit = "分")
        if (sleep?.totalMinutes != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatMinutesCompact(sleep.totalMinutes),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(10.dp))
        SleepStageBar(sleep)
    }
}

@Composable
private fun SleepStageBar(sleep: SleepRecord?) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val segments = buildList {
        sleep?.let { record ->
            val deep = record.stageFraction(record.deepMinutes)
            val light = record.stageFraction(record.lightMinutes)
            val rem = record.stageFraction(record.remMinutes)
            val awake = record.stageFraction(record.awakeMinutes)
            if (deep > 0f) add(deep to SleepDeepColor)
            if (light > 0f) add(light to SleepLightColor)
            if (rem > 0f) add(rem to SleepRemColor)
            if (awake > 0f) add(awake to SleepAwakeColor)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(track),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEach { (fraction, color) ->
            Spacer(
                modifier = Modifier
                    .weight(fraction)
                    .fillMaxHeight()
                    .background(color),
            )
        }
    }
}

@Composable
private fun HeartMetricCard(
    daily: DailyHealth?,
    series: List<Double?>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    MetricCardShell(kind = MetricKind.RestingHeartRate, onClick = onClick, modifier = modifier) {
        MetricValueRow(value = daily?.restingHeartRate?.toString() ?: "—", unit = "bpm")
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(8.dp))
        Sparkline(
            values = series,
            color = MetricColors.heart,
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
        )
    }
}

@Composable
private fun StressMetricCard(
    daily: DailyHealth?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val average = daily?.stressAverage
    MetricCardShell(kind = MetricKind.Stress, onClick = onClick, modifier = modifier) {
        MetricValueRow(
            value = average?.toString() ?: "—",
            unit = if (average != null) stressLabel(average) else null,
            unitColor = MetricColors.stress,
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(10.dp))
        StressDistributionBar(daily)
    }
}

@Composable
private fun StressDistributionBar(daily: DailyHealth?) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val segments = buildList {
        val values = listOf(
            daily?.stressRestMinutes to Color(0xFF34C759),
            daily?.stressLowMinutes to Color(0xFF32ADE6),
            daily?.stressMediumMinutes to MetricColors.intensity,
            daily?.stressHighMinutes to Color(0xFFFF3B30),
        )
        val total = values.sumOf { (it.first ?: 0).toDouble() }
        if (total > 0) {
            values.forEach { (minutes, color) ->
                val fraction = (minutes ?: 0) / total.toFloat()
                if (fraction > 0f) add(fraction to color)
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(track),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEach { (fraction, color) ->
            Spacer(
                modifier = Modifier
                    .weight(fraction)
                    .fillMaxHeight()
                    .background(color),
            )
        }
    }
}

@Composable
private fun BodyBatteryMetricCard(
    daily: DailyHealth?,
    series: List<Double?>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val battery = daily?.bodyBattery
    MetricCardShell(kind = MetricKind.BodyBattery, onClick = onClick, modifier = modifier) {
        MetricValueRow(value = battery?.latest?.toString() ?: "—", unit = "/ 100")
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(8.dp))
        Sparkline(
            values = series,
            color = MetricColors.bodyBattery,
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
        )
    }
}

@Composable
private fun RespirationMetricCard(
    daily: DailyHealth?,
    series: List<Double?>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    MetricCardShell(kind = MetricKind.Respiration, onClick = onClick, modifier = modifier) {
        MetricValueRow(value = formatDecimal(daily?.respirationAverage, 0), unit = "次/分")
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(8.dp))
        Sparkline(
            values = series,
            color = MetricColors.respiration,
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
        )
    }
}

@Composable
private fun HydrationMetricCard(
    daily: DailyHealth?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val consumed = daily?.hydrationMl
    val goal = daily?.hydrationGoalMl
    val fraction = if (consumed != null && goal != null && goal > 0) consumed.toFloat() / goal else 0f
    MetricCardShell(kind = MetricKind.Hydration, onClick = onClick, modifier = modifier) {
        MetricValueRow(value = formatInt(consumed), unit = "ml")
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(10.dp))
        LinearProgressBar(
            progress = fraction,
            color = MetricColors.hydration,
            modifier = Modifier.fillMaxWidth(),
            height = 6.dp,
        )
    }
}

@Composable
private fun SpO2MetricCard(
    daily: DailyHealth?,
    series: List<Double?>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    MetricCardShell(kind = MetricKind.SpO2, onClick = onClick, modifier = modifier) {
        MetricValueRow(value = formatDecimal(daily?.spo2Average, 0), unit = "%")
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(8.dp))
        Sparkline(
            values = series,
            color = MetricColors.heart,
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
        )
    }
}

@Composable
private fun IntensityMetricCard(
    daily: DailyHealth?,
    weeklyWeighted: Int,
    weeklyGoal: Int,
    modifier: Modifier = Modifier,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val tint = MetricColors.intensity
    val fraction = if (weeklyGoal > 0) weeklyWeighted.toFloat() / weeklyGoal else 0f
    if (compact) {
        MetricCardShell(kind = MetricKind.Intensity, onClick = onClick, modifier = modifier) {
            MetricValueRow(value = daily?.intensityMinutesRaw?.toString() ?: "—", unit = "分钟")
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(10.dp))
            LinearProgressBar(
                progress = fraction,
                color = tint,
                modifier = Modifier.fillMaxWidth(),
                height = 6.dp,
            )
        }
    } else {
        HealthCard(modifier = modifier, onClick = onClick) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Whatshot,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = metricTitle(MetricKind.Intensity),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                MetricValueRow(value = daily?.intensityMinutesRaw?.toString() ?: "—", unit = "分钟")
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = "本周目标进度",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$weeklyWeighted / $weeklyGoal",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressBar(
                progress = fraction,
                color = tint,
                modifier = Modifier.fillMaxWidth(),
                height = 6.dp,
            )
        }
    }
}

@Composable
private fun TodayActivityCard(
    activity: ActivityRecord,
    imperial: Boolean,
    onClick: () -> Unit,
) {
    val typeLabel = activityTypeLabel(activity.typeKey)
    val title = activity.name.takeIf { it.isNotBlank() && it != typeLabel } ?: typeLabel
    HealthCard(
        modifier = Modifier.width(224.dp),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = activityIcon(activity.typeKey),
                contentDescription = activity.name,
                tint = activityColor(activity.typeKey),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatClock(activity.start),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp),
            )
        }
        if (activity.distanceMeters != null || activity.durationSeconds != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                activity.distanceMeters?.let { meters ->
                    IconValue(
                        icon = Icons.Default.Route,
                        text = formatDistance(meters, imperial),
                        tint = MetricColors.distance,
                    )
                }
                activity.durationSeconds?.let { seconds ->
                    IconValue(
                        icon = Icons.Default.Timer,
                        text = formatClockDuration(seconds),
                        tint = MetricColors.neutral,
                    )
                }
            }
        }
    }
}

private val SleepDeepColor = Color(0xFF4F5BC4)
private val SleepLightColor = Color(0xFF9AA6EE)
private val SleepRemColor = Color(0xFF56C4D6)
private val SleepAwakeColor = Color(0xFFE0AE4A)

private fun weeklyIntensityMinutes(
    snapshot: HealthSnapshot,
    today: LocalDate,
    firstDayOfWeek: Int,
): Int {
    val offset = Math.floorMod(today.dayOfWeek.value - firstDayOfWeek, 7)
    val weekStart = today.minusDays(offset.toLong())
    return snapshot.daily
        .filter { !it.date.isBefore(weekStart) && !it.date.isAfter(today) }
        .sumOf { it.intensityMinutesWeighted ?: 0 }
}
