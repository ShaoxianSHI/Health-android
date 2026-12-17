package io.github.shaoxianshi.health.ui.health

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.DailyHealth
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.core.model.HrvRecord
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
    val todayActivities = snapshot.activitiesOn(today)
    val recent = snapshot.recentDaily(today, 7)
    val recentHrv = (6 downTo 0).map { offset ->
        snapshot.hrvOn(today.minusDays(offset.toLong()))?.lastNightAvg?.toDouble()
    }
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
                val steps = daily?.steps
                val stepGoal = daily?.stepGoal
                val battery = daily?.bodyBattery?.latest
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TodayRingCard(
                        kind = MetricKind.Steps,
                        value = formatInt(steps),
                        unit = if (steps != null) "步" else null,
                        caption = stepGoal?.let { "目标 ${formatInt(it)}" },
                        progress = if (steps != null && stepGoal != null && stepGoal > 0) {
                            steps.toFloat() / stepGoal
                        } else {
                            0f
                        },
                        onClick = { onOpenMetric(MetricKind.Steps) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    TodayRingCard(
                        kind = MetricKind.BodyBattery,
                        value = battery?.toString() ?: "—",
                        unit = if (battery != null) "/100" else null,
                        caption = daily?.bodyBattery?.max?.let { "最高 $it" },
                        progress = battery?.let { it / 100f } ?: 0f,
                        onClick = { onOpenMetric(MetricKind.BodyBattery) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    TodayRingCard(
                        kind = MetricKind.Sleep,
                        value = sleep?.score?.toString() ?: "—",
                        unit = if (sleep?.score != null) "分" else null,
                        caption = sleep?.totalMinutes?.let { formatMinutesCompact(it) },
                        progress = sleep?.score?.let { it / 100f } ?: 0f,
                        onClick = { onOpenMetric(MetricKind.Sleep) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
            item(key = "metrics_header") {
                SectionHeader(
                    title = "健康指标",
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            item(key = "row_heart_hrv") {
                MetricRow(
                    left = { mod ->
                        HeartMetricCard(
                            daily = daily,
                            series = recent.map { it.restingHeartRate?.toDouble() },
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.RestingHeartRate) },
                        )
                    },
                    right = { mod ->
                        HrvMetricCard(
                            hrv = snapshot.hrvOn(today),
                            series = recentHrv,
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.Hrv) },
                        )
                    },
                )
            }
            item(key = "row_stress_respiration") {
                MetricRow(
                    left = { mod ->
                        StressMetricCard(daily = daily, modifier = mod, onClick = { onOpenMetric(MetricKind.Stress) })
                    },
                    right = { mod ->
                        RespirationMetricCard(
                            daily = daily,
                            series = recent.map { it.respirationAverage },
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.Respiration) },
                        )
                    },
                )
            }
            item(key = "row_hydration_intensity") {
                MetricRow(
                    left = { mod ->
                        HydrationMetricCard(daily = daily, modifier = mod, onClick = { onOpenMetric(MetricKind.Hydration) })
                    },
                    right = { mod ->
                        IntensityMetricCard(
                            daily = daily,
                            weeklyWeighted = weeklyWeighted,
                            weeklyGoal = intensityGoal,
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.Intensity) },
                        )
                    },
                )
            }
            if (daily?.spo2Average != null) {
                item(key = "row_spo2") {
                    SpO2MetricCard(
                        daily = daily,
                        series = recent.map { it.spo2Average },
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenMetric(MetricKind.SpO2) },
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
private fun TodayRingCard(
    kind: MetricKind,
    value: String,
    unit: String?,
    caption: String?,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = metricColor(kind)
    val track = MaterialTheme.colorScheme.outlineVariant
    HealthCard(
        modifier = modifier.defaultMinSize(minHeight = 152.dp),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 7.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = track,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    val fraction = progress.coerceIn(0f, 1f)
                    if (fraction > 0f) {
                        drawArc(
                            color = tint,
                            startAngle = -90f,
                            sweepAngle = 360f * fraction,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = when {
                                value.length >= 6 -> 15.sp
                                value.length >= 5 -> 17.sp
                                else -> 20.sp
                            },
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    if (unit != null) {
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = metricIcon(kind),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = metricTitle(kind),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (caption != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
private fun HrvMetricCard(
    hrv: HrvRecord?,
    series: List<Double?>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    MetricCardShell(kind = MetricKind.Hrv, onClick = onClick, modifier = modifier) {
        MetricValueRow(value = hrv?.lastNightAvg?.toString() ?: "—", unit = "ms")
        if (hrv?.status != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = hrvStatusLabel(hrv.status),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(8.dp))
        Sparkline(
            values = series,
            color = MetricColors.hrv,
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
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
    onClick: () -> Unit,
) {
    val tint = MetricColors.intensity
    val fraction = if (weeklyGoal > 0) weeklyWeighted.toFloat() / weeklyGoal else 0f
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
