package io.github.shaoxianshi.health.ui.health

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
import io.github.shaoxianshi.health.ui.components.IconBadge
import io.github.shaoxianshi.health.ui.components.LinearProgressBar
import io.github.shaoxianshi.health.ui.components.PageHeader
import io.github.shaoxianshi.health.ui.components.Pill
import io.github.shaoxianshi.health.ui.components.ProgressRing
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
import io.github.shaoxianshi.health.ui.theme.formatHoursMinutes
import io.github.shaoxianshi.health.ui.theme.formatInt
import io.github.shaoxianshi.health.ui.theme.formatLiters
import io.github.shaoxianshi.health.ui.theme.formatMinutes
import io.github.shaoxianshi.health.ui.theme.formatMinutesCompact
import io.github.shaoxianshi.health.ui.theme.formatMonthDay
import io.github.shaoxianshi.health.ui.theme.formatSyncTime
import io.github.shaoxianshi.health.ui.theme.hrvStatusLabel
import io.github.shaoxianshi.health.ui.theme.sleepScoreLabel
import io.github.shaoxianshi.health.ui.theme.stressLabel
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val HeroGradientStart = Color(0xFF15594C)
private val HeroGradientEnd = Color(0xFF0A2D27)
private val HeroAccent = Color(0xFF8CE9D1)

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
    val zone = snapshot.profile?.zoneId ?: ZoneId.systemDefault()
    val imperial = snapshot.profile?.usesImperialUnits ?: false
    val profile = snapshot.profile
    val daily = snapshot.dailyOn(today) ?: snapshot.latestDaily()
    val sleep = snapshot.sleepOn(today) ?: snapshot.latestSleep()
    val hrv = snapshot.hrvOn(today) ?: snapshot.latestHrv()
    val todayActivities = snapshot.activitiesOn(today)
    val recent = snapshot.recentDaily(today, 7)

    val weeklyWeighted = weeklyIntensityMinutes(snapshot, today, profile?.firstDayOfWeek?.value ?: 1)
    val intensityGoal = snapshot.dailyOn(today)?.intensityGoal
        ?: snapshot.latestDaily()?.intensityGoal
        ?: 150

    val subtitle = buildString {
        append(formatDateWithWeekday(today))
        append(" · ")
        append(if (isSyncing) "正在同步…" else "已同步 ${formatSyncTime(snapshot.syncedAtMillis, zone)}")
    }

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                PageHeader(
                    title = "健康",
                    subtitle = subtitle,
                    onOpenSettings = onOpenSettings,
                )
            }
            if (syncError != null) {
                item(key = "sync_error") {
                    SyncErrorBanner(message = syncError, onRetry = onRetry)
                }
            }
            item(key = "hero") {
                TodayStatusCard(
                    today = today,
                    daily = daily,
                    sleep = sleep,
                    hrv = hrv,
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
                    trailing = {
                        Text(
                            text = "点击卡片查看趋势",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }
            item(key = "row_sleep_heart") {
                MetricRow(
                    left = { mod ->
                        SleepMetricCard(
                            sleep = sleep,
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.Sleep) },
                        )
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
                        StressMetricCard(
                            daily = daily,
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.Stress) },
                        )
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
                        HydrationMetricCard(
                            daily = daily,
                            modifier = mod,
                            onClick = { onOpenMetric(MetricKind.Hydration) },
                        )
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
                            trailing = {
                                Text(
                                    text = "${todayActivities.size} 次",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                        Spacer(Modifier.height(10.dp))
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
            item(key = "footer") {
                Text(
                    text = "数据来自 Garmin Connect · 只读同步 · 不构成医疗建议",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun TodayStatusCard(
    today: LocalDate,
    daily: DailyHealth?,
    sleep: SleepRecord?,
    hrv: HrvRecord?,
) {
    val battery = daily?.bodyBattery?.latest
    val sleepScore = sleep?.score
    val hrvStatus = hrv?.status
    val isFallback = daily != null && daily.date != today
    val headline = when {
        battery == null && sleepScore == null && hrv == null -> "等待今日数据"
        battery != null && battery >= 60 -> "状态不错"
        battery != null && battery >= 30 -> "平稳运行"
        battery != null -> "电量偏低"
        sleepScore != null && sleepScore >= 80 -> "睡得很好"
        else -> "今日概览"
    }
    val facts = buildList {
        if (sleepScore != null) add("睡眠评分 $sleepScore")
        if (hrvStatus != null) add("HRV ${hrvStatusLabel(hrvStatus)}")
    }
    val description = when {
        facts.isNotEmpty() -> facts.joinToString(" · ") + "。"
        battery != null -> "身体电量 $battery / 100，看看下方各项指标。"
        else -> "今天的数据还没有同步，下拉刷新试试。"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(HeroGradientStart, HeroGradientEnd)))
            .padding(22.dp),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "今日状态",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.4.sp,
                    color = Color.White.copy(alpha = 0.72f),
                )
                if (isFallback) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "最近记录 · ${formatMonthDay(daily.date)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                } else {
                    Text(
                        text = formatMonthDay(today),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(
                    progress = (battery ?: 0) / 100f,
                    color = HeroAccent,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    strokeWidth = 9.dp,
                    modifier = Modifier.size(114.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = battery?.toString() ?: "—",
                            style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = "身体电量",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f),
                        )
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 19.sp,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                    if (sleep?.totalMinutes != null || hrvStatus != null) {
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (sleep?.totalMinutes != null) {
                                HeroChip(
                                    icon = Icons.Default.Bedtime,
                                    text = "睡眠 ${formatMinutesCompact(sleep.totalMinutes)}",
                                )
                            }
                            if (hrvStatus != null) {
                                HeroChip(
                                    icon = Icons.Default.Timeline,
                                    text = "HRV ${hrvStatusLabel(hrvStatus)}",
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
private fun HeroChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.12f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = HeroAccent,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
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
            IconBadge(
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                tint = MetricColors.steps,
                contentDescription = null,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "步数",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "今日活动量",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = progress,
                color = MetricColors.steps,
                strokeWidth = 8.dp,
                modifier = Modifier.size(96.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatInt(steps),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = "步",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StepLine("目标", goal?.let { "${formatInt(it)} 步" } ?: "未设置")
                StepLine("距离", formatDistance(daily?.stepDistanceMeters, imperial))
                StepLine(
                    "活动消耗",
                    daily?.activeCalories?.let { "${formatInt(it)} 千卡" } ?: "—",
                )
            }
        }
    }
}

@Composable
private fun StepLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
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
    badge: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    HealthCard(
        modifier = modifier.defaultMinSize(minHeight = 180.dp),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = metricIcon(kind),
                tint = metricColor(kind),
                size = 34.dp,
                iconSize = 19.dp,
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = metricTitle(kind),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (badge != null) {
                badge()
            } else {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun MetricValueRow(value: String, unit: String?) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            lineHeight = 34.sp,
            maxLines = 1,
        )
        if (unit != null) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = unit,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        Spacer(Modifier.height(2.dp))
        Text(
            text = sleep?.totalMinutes?.let { "睡眠 ${formatMinutesCompact(it)}" } ?: "暂无睡眠记录",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        SleepStageBar(sleep)
    }
}

@Composable
private fun SleepStageBar(sleep: SleepRecord?) {
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val segments = buildList {
        sleep?.let { record ->
            val deep = record.stageFraction(record.deepMinutes)
            val light = record.stageFraction(record.lightMinutes)
            val rem = record.stageFraction(record.remMinutes)
            val awake = record.stageFraction(record.awakeMinutes)
            if (deep > 0f) add(deep to Color(0xFF4F5BC4))
            if (light > 0f) add(light to Color(0xFF9AA6EE))
            if (rem > 0f) add(rem to Color(0xFF56C4D6))
            if (awake > 0f) add(awake to Color(0xFFE0AE4A))
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(track),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEach { (fraction, color) ->
            Box(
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
    MetricCardShell(
        kind = MetricKind.RestingHeartRate,
        onClick = onClick,
        modifier = modifier,
    ) {
        MetricValueRow(value = daily?.restingHeartRate?.toString() ?: "—", unit = "bpm")
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (daily?.restingHeartRate != null) {
                "今日 ${daily.minHeartRate ?: "—"}–${daily.maxHeartRate ?: "—"} bpm"
            } else {
                "今日暂无心率记录"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(8.dp))
        Sparkline(
            values = series,
            color = MetricColors.heart,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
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
    val tint = MetricColors.stress
    MetricCardShell(
        kind = MetricKind.Stress,
        onClick = onClick,
        modifier = modifier,
        badge = {
            Pill(
                text = stressLabel(average),
                containerColor = tint.copy(alpha = 0.16f),
                contentColor = tint,
            )
        },
    ) {
        MetricValueRow(value = average?.toString() ?: "—", unit = null)
        Spacer(Modifier.height(2.dp))
        Text(
            text = daily?.stressMax?.let { "最高 $it" } ?: "今日暂无压力记录",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(10.dp))
        StressDistributionBar(daily)
    }
}

@Composable
private fun StressDistributionBar(daily: DailyHealth?) {
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val segments = buildList {
        val values = listOf(
            daily?.stressRestMinutes to Color(0xFF4FB68C),
            daily?.stressLowMinutes to Color(0xFF7BC7D8),
            daily?.stressMediumMinutes to MetricColors.intensity,
            daily?.stressHighMinutes to MetricColors.heart,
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
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(track),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEach { (fraction, color) ->
            Box(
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
    MetricCardShell(
        kind = MetricKind.BodyBattery,
        onClick = onClick,
        modifier = modifier,
    ) {
        MetricValueRow(value = battery?.latest?.toString() ?: "—", unit = "/ 100")
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (battery != null) {
                "最高 ${battery.max ?: "—"} · 最低 ${battery.min ?: "—"}"
            } else {
                "今日暂无身体电量"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(8.dp))
        Sparkline(
            values = series,
            color = MetricColors.bodyBattery,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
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
    MetricCardShell(
        kind = MetricKind.Respiration,
        onClick = onClick,
        modifier = modifier,
    ) {
        MetricValueRow(value = formatDecimal(daily?.respirationAverage, 0), unit = "次/分")
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (daily?.respirationAverage != null) {
                "范围 ${formatDecimal(daily.respirationMin, 0)}–${formatDecimal(daily.respirationMax, 0)} 次/分"
            } else {
                "今日暂无呼吸记录"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(8.dp))
        Sparkline(
            values = series,
            color = MetricColors.respiration,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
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
    MetricCardShell(
        kind = MetricKind.Hydration,
        onClick = onClick,
        modifier = modifier,
    ) {
        MetricValueRow(value = formatInt(consumed), unit = "ml")
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (goal != null) "目标 ${formatLiters(goal)}" else "尚未设置饮水目标",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(10.dp))
        LinearProgressBar(
            progress = fraction,
            color = MetricColors.hydration,
            height = 8.dp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (goal != null && goal > 0) "${(fraction * 100).toInt().coerceIn(0, 100)}% 已完成" else "—",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    MetricCardShell(
        kind = MetricKind.SpO2,
        onClick = onClick,
        modifier = modifier,
    ) {
        MetricValueRow(value = formatDecimal(daily?.spo2Average, 0), unit = "%")
        Spacer(Modifier.height(2.dp))
        Text(
            text = daily?.spo2Lowest?.let { "最低 ${formatDecimal(it, 0)}%" } ?: "今日血氧",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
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
    if (compact) {
        MetricCardShell(
            kind = MetricKind.Intensity,
            onClick = onClick,
            modifier = modifier,
        ) {
            MetricValueRow(value = daily?.intensityMinutesRaw?.toString() ?: "—", unit = "分钟")
            Spacer(Modifier.height(2.dp))
            Text(
                text = "中等 ${daily?.moderateIntensityMinutes ?: 0} · 高强度 ${daily?.vigorousIntensityMinutes ?: 0}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(10.dp))
            LinearProgressBar(
                progress = if (weeklyGoal > 0) weeklyWeighted.toFloat() / weeklyGoal else 0f,
                color = tint,
                height = 8.dp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "本周 $weeklyWeighted / $weeklyGoal 分钟",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    } else {
        HealthCard(
            modifier = modifier,
            onClick = onClick,
            contentPadding = PaddingValues(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = Icons.Default.Whatshot, tint = tint, size = 34.dp, iconSize = 19.dp)
                Spacer(Modifier.width(9.dp))
                Text(
                    text = metricTitle(MetricKind.Intensity),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricValueRow(value = daily?.intensityMinutesRaw?.toString() ?: "—", unit = "分钟")
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "本周目标 $weeklyGoal 分钟",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (weeklyWeighted >= weeklyGoal) "已达标" else "还差 ${weeklyGoal - weeklyWeighted} 分钟",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tint,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressBar(
                progress = if (weeklyGoal > 0) weeklyWeighted.toFloat() / weeklyGoal else 0f,
                color = tint,
                height = 8.dp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "中等 ${daily?.moderateIntensityMinutes ?: 0} 分钟 · 高强度 ${daily?.vigorousIntensityMinutes ?: 0} 分钟（本周按 2 倍计入目标）",
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    HealthCard(
        modifier = Modifier.width(232.dp),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = activityIcon(activity.typeKey),
                tint = activityColor(activity.typeKey),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (activity.name.isBlank()) activityTypeLabel(activity.typeKey) else activity.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (activity.name == activityTypeLabel(activity.typeKey)) {
                        formatClock(activity.start)
                    } else {
                        "${formatClock(activity.start)} · ${activityTypeLabel(activity.typeKey)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            SmallMetric(
                label = "距离",
                value = formatDistance(activity.distanceMeters, imperial),
                modifier = Modifier.weight(1f),
            )
            SmallMetric(
                label = "用时",
                value = formatClockDuration(activity.durationSeconds),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SmallMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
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

@Suppress("unused")
private fun daysBetween(from: LocalDate, to: LocalDate): Long = ChronoUnit.DAYS.between(from, to)
