package io.github.shaoxianshi.health.ui.metric

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaoxianshi.health.core.model.BodyBatteryEvent
import io.github.shaoxianshi.health.core.model.BodyBatterySample
import io.github.shaoxianshi.health.core.model.BodyBatterySummary
import io.github.shaoxianshi.health.core.model.DailyHealth
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.core.model.HrvRecord
import io.github.shaoxianshi.health.core.model.SleepRecord
import io.github.shaoxianshi.health.ui.MetricKind
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.components.StatGrid
import io.github.shaoxianshi.health.ui.components.StatItem
import io.github.shaoxianshi.health.ui.components.sleepDetailStats
import io.github.shaoxianshi.health.ui.sports.activityColor
import io.github.shaoxianshi.health.ui.sports.activityIcon
import io.github.shaoxianshi.health.ui.theme.formatClock
import io.github.shaoxianshi.health.ui.theme.formatDateWithWeekday
import io.github.shaoxianshi.health.ui.theme.formatDecimal
import io.github.shaoxianshi.health.ui.theme.formatDistance
import io.github.shaoxianshi.health.ui.theme.MetricColors
import io.github.shaoxianshi.health.ui.theme.formatHoursMinutes
import io.github.shaoxianshi.health.ui.theme.formatInt
import io.github.shaoxianshi.health.ui.theme.formatLiters
import io.github.shaoxianshi.health.ui.theme.formatMinutesCompact
import io.github.shaoxianshi.health.ui.theme.formatMonthDay
import io.github.shaoxianshi.health.ui.theme.formatSignedInt
import io.github.shaoxianshi.health.ui.theme.hrvStatusLabel
import io.github.shaoxianshi.health.ui.theme.sleepScoreLabel
import io.github.shaoxianshi.health.ui.theme.stressLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

private data class TrendPoint(val date: LocalDate, val value: Double?)
private data class CurveSample(val timestampMillis: Long, val value: Float)
private const val HEART_RATE_GAP_MS = 30L * 60L * 1000L
private const val HOURLY_GAP_MS = 2L * 60L * 60L * 1000L
private const val BODY_BATTERY_GAP_MS = 12L * 60L * 60L * 1000L
private val SleepDeepColor = Color(0xFF4F5BC4)
private val SleepLightColor = Color(0xFF9AA6EE)
private val SleepRemColor = Color(0xFF56C4D6)
private val SleepAwakeColor = Color(0xFFE0AE4A)

@Composable
fun MetricDetailScreen(
    snapshot: HealthSnapshot,
    today: LocalDate,
    kind: MetricKind,
    onBack: () -> Unit,
    onRequestHeartRate: (LocalDate) -> Unit,
    onRequestHrv: (LocalDate) -> Unit,
    onRequestBodyBattery: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = metricColor(kind)
    val imperial = snapshot.profile?.usesImperialUnits ?: false
    val series = metricSeries(snapshot, today, kind, days = 14)
    val values = series.mapNotNull { it.value }
    val latestPoint = series.lastOrNull { it.value != null }
    var pickedDate by remember(kind) { mutableStateOf<LocalDate?>(null) }
    val selectedDate = pickedDate ?: latestPoint?.date ?: today
    val selectedValue = series.firstOrNull { it.date == selectedDate }?.value
    val selectedDaily = snapshot.dailyOn(selectedDate)
    val selectedSleep = snapshot.sleepOn(selectedDate)
    val selectedHrv = snapshot.hrvOn(selectedDate)
    val selectedBodyBattery = snapshot.bodyBatteryOn(selectedDate)
    val subtitle = metricSubtitle(kind, selectedDaily, selectedSleep, selectedHrv)
    val sleepStats = if (kind == MetricKind.Sleep && selectedSleep != null) {
        sleepDetailStats(selectedSleep)
    } else {
        emptyList()
    }
    val hrvStats = if (kind == MetricKind.Hrv && selectedHrv != null) {
        hrvDetailStats(selectedHrv)
    } else {
        emptyList()
    }
    val dailyStats = when (kind) {
        MetricKind.Steps -> selectedDaily?.let { stepsDetailStats(it, imperial) }.orEmpty()
        MetricKind.BodyBattery -> selectedDaily?.bodyBattery?.let(::bodyBatteryDetailStats).orEmpty()
        else -> emptyList()
    }
    val zone = snapshot.profile?.zoneId ?: ZoneId.systemDefault()

    LaunchedEffect(kind, selectedDate) {
        if (kind == MetricKind.RestingHeartRate && snapshot.heartRateOn(selectedDate) == null) {
            onRequestHeartRate(selectedDate)
        }
        if (kind == MetricKind.Hrv && snapshot.hrvSeriesOn(selectedDate) == null) {
            onRequestHrv(selectedDate)
        }
        if (kind == MetricKind.BodyBattery && snapshot.bodyBatteryOn(selectedDate) == null) {
            onRequestBodyBattery(selectedDate)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = metricIcon(kind),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = metricTitle(kind),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HealthCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
            ) {
                Text(
                    text = if (selectedDate == today) {
                        "今日 · ${formatDateWithWeekday(selectedDate)}"
                    } else {
                        formatDateWithWeekday(selectedDate)
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = selectedValue?.let { metricValueText(kind, it) } ?: "—",
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 42.sp,
                    )
                    metricUnit(kind)?.let { unit ->
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (kind == MetricKind.Sleep && selectedSleep != null) {
                SleepDetailCard(sleep = selectedSleep, stats = sleepStats)
            }
            if (hrvStats.isNotEmpty()) {
                DetailStatsCard(title = "HRV 详情", stats = hrvStats)
            }
            when (kind) {
                MetricKind.RestingHeartRate -> HeartRateCurveCard(
                    snapshot = snapshot,
                    date = selectedDate,
                    today = today,
                    zone = zone,
                    color = tint,
                )
                MetricKind.SpO2 -> SpO2CurveCard(
                    snapshot = snapshot,
                    date = selectedDate,
                    today = today,
                    zone = zone,
                    color = tint,
                )
                MetricKind.Hrv -> HrvCurveCard(
                    snapshot = snapshot,
                    date = selectedDate,
                    today = today,
                    zone = zone,
                    color = tint,
                )
                else -> Unit
            }
            if (kind == MetricKind.BodyBattery && selectedBodyBattery != null) {
                val dayStart = selectedDate.atStartOfDay(zone).toInstant().toEpochMilli()
                val dayEnd = selectedDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val daySamples = selectedBodyBattery.samples
                    .filter { it.timestampMillis in dayStart until dayEnd }
                    .sortedBy { it.timestampMillis }
                if (daySamples.isNotEmpty()) {
                    BodyBatteryCurveCard(
                        samples = daySamples,
                        date = selectedDate,
                        today = today,
                        zone = zone,
                        color = tint,
                        dayStartMillis = dayStart,
                        dayEndMillis = dayEnd,
                    )
                }
                if (selectedBodyBattery.events.isNotEmpty()) {
                    BodyBatteryEventsCard(events = selectedBodyBattery.events, zone = zone)
                }
            }
            if (dailyStats.isNotEmpty()) {
                DetailStatsCard(
                    title = "当日详情",
                    stats = dailyStats,
                    columns = if (kind == MetricKind.BodyBattery) 4 else 3,
                )
            }

            HealthCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Text(
                    text = "最近 14 天",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(16.dp))
                TrendBarChart(
                    points = series,
                    selectedDate = selectedDate,
                    onSelectDate = { pickedDate = it },
                    color = tint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatMonthDay(series.first().date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatMonthDay(series.last().date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (values.isNotEmpty()) {
                HealthCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 16.dp, horizontal = 8.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        SummaryStat(
                            icon = Icons.Default.ArrowDownward,
                            description = "最低",
                            value = values.min(),
                            kind = kind,
                            tint = tint,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryStat(
                            icon = Icons.Default.Remove,
                            description = "平均",
                            value = values.average(),
                            kind = kind,
                            tint = tint,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryStat(
                            icon = Icons.Default.ArrowUpward,
                            description = "最高",
                            value = values.max(),
                            kind = kind,
                            tint = tint,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SleepDetailCard(
    sleep: SleepRecord,
    stats: List<StatItem>,
) {
    val hasScoreFactors = sleep.scoreDurationQualifier != null ||
        sleep.scoreStressQualifier != null ||
        sleep.scoreAwakeQualifier != null ||
        sleep.scoreRestlessnessQualifier != null
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "睡眠详情",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (sleep.start != null && sleep.end != null) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = "睡眠时段",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${formatClock(sleep.start)} – ${formatClock(sleep.end)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        SleepStageSegments(sleep)
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StageLegend("深睡", sleep.deepMinutes, SleepDeepColor, Modifier.weight(1f))
            StageLegend("浅睡", sleep.lightMinutes, SleepLightColor, Modifier.weight(1f))
            StageLegend("REM", sleep.remMinutes, SleepRemColor, Modifier.weight(1f))
            StageLegend("清醒", sleep.awakeMinutes, SleepAwakeColor, Modifier.weight(1f))
        }
        if (hasScoreFactors) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                SleepScoreFactor(
                    icon = Icons.Default.Timer,
                    label = "时长",
                    qualifier = sleep.scoreDurationQualifier,
                    tint = MetricColors.sleep,
                    modifier = Modifier.weight(1f),
                )
                SleepScoreFactor(
                    icon = Icons.Default.Waves,
                    label = "压力",
                    qualifier = sleep.scoreStressQualifier,
                    tint = MetricColors.stress,
                    modifier = Modifier.weight(1f),
                )
                SleepScoreFactor(
                    icon = Icons.Default.Visibility,
                    label = "清醒",
                    qualifier = sleep.scoreAwakeQualifier,
                    tint = MetricColors.intensity,
                    modifier = Modifier.weight(1f),
                )
                SleepScoreFactor(
                    icon = Icons.Default.SwapVert,
                    label = "不安",
                    qualifier = sleep.scoreRestlessnessQualifier,
                    tint = MetricColors.respiration,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (stats.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(14.dp))
            StatGrid(items = stats, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SleepScoreFactor(
    icon: ImageVector,
    label: String,
    qualifier: String?,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val spoken = "$label ${qualifier?.let { sleepScoreLabel(null, it) } ?: "暂无"}"
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = qualifier?.let { sleepScoreLabel(null, it) } ?: "—",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun SleepStageSegments(sleep: SleepRecord) {
    val segments = buildList {
        val deep = sleep.stageFraction(sleep.deepMinutes)
        val light = sleep.stageFraction(sleep.lightMinutes)
        val rem = sleep.stageFraction(sleep.remMinutes)
        val awake = sleep.stageFraction(sleep.awakeMinutes)
        if (deep > 0f) add(deep to SleepDeepColor)
        if (light > 0f) add(light to SleepLightColor)
        if (rem > 0f) add(rem to SleepRemColor)
        if (awake > 0f) add(awake to SleepAwakeColor)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.outlineVariant),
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
private fun StageLegend(
    label: String,
    minutes: Int?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = minutes?.let { formatMinutesCompact(it) } ?: "—",
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DetailStatsCard(
    title: String,
    stats: List<StatItem>,
    columns: Int = 3,
) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(14.dp))
        StatGrid(items = stats, columns = columns, modifier = Modifier.fillMaxWidth())
    }
}

private fun stepsDetailStats(daily: DailyHealth, imperial: Boolean): List<StatItem> = buildList {
    daily.stepDistanceMeters?.let { add(StatItem("距离", formatDistance(it, imperial))) }
    daily.activeCalories?.let { add(StatItem("活动消耗", "${formatInt(it)} 千卡")) }
    daily.restingCalories?.let { add(StatItem("静息消耗", "${formatInt(it)} 千卡")) }
    daily.totalCalories?.let { add(StatItem("总消耗", "${formatInt(it)} 千卡")) }
    daily.floorsAscended?.let { ascended ->
        val value = daily.floorsGoal?.let { goal -> "$ascended / $goal 层" } ?: "$ascended 层"
        add(StatItem("楼层", value))
    }
}

private fun bodyBatteryDetailStats(battery: BodyBatterySummary): List<StatItem> = buildList {
    battery.max?.let { add(StatItem("最高", it.toString())) }
    battery.min?.let { add(StatItem("最低", it.toString())) }
    battery.charged?.let { add(StatItem("充电", "+$it")) }
    battery.drained?.let { add(StatItem("耗电", "-$it")) }
}

private fun hrvDetailStats(hrv: HrvRecord): List<StatItem> = buildList {
    hrv.weeklyAvg?.let { add(StatItem("周均", "$it ms")) }
    hrv.fiveMinHigh?.let { add(StatItem("5 分钟最高", "$it ms")) }
    hrv.baselineLowUpper?.let { add(StatItem("偏低上限", "$it ms")) }
    if (hrv.baselineBalancedLow != null && hrv.baselineBalancedHigh != null) {
        add(StatItem("均衡基线", "${hrv.baselineBalancedLow}–${hrv.baselineBalancedHigh} ms"))
    }
}

private fun curveTitle(name: String, date: LocalDate, today: LocalDate): String =
    if (date == today) "今日${name}曲线" else "${formatMonthDay(date)} ${name}曲线"

@Composable
private fun BodyBatteryCurveCard(
    samples: List<BodyBatterySample>,
    date: LocalDate,
    today: LocalDate,
    zone: ZoneId,
    color: Color,
    dayStartMillis: Long,
    dayEndMillis: Long,
) {
    val levels = samples.map { it.level }
    CurveChartCard(
        title = curveTitle("电量", date, today),
        samples = samples.map { CurveSample(it.timestampMillis, it.level.toFloat()) },
        xStartMillis = dayStartMillis,
        xEndMillis = dayEndMillis,
        xLabels = listOf("00:00", "12:00", "24:00"),
        color = color,
        headerValue = "最高 ${levels.max()} · 最低 ${levels.min()}",
        emptyText = "暂无电量曲线数据",
        description = buildString {
            append(if (date == today) "今日身体电量曲线" else "${formatMonthDay(date)}身体电量曲线")
            append("，最高 ${levels.max()}，最低 ${levels.min()}")
        },
        zone = zone,
        fixedMin = 0f,
        fixedMax = 100f,
        gapMs = BODY_BATTERY_GAP_MS,
        interactive = true,
        interactiveUnit = "",
    )
}

private data class BodyBatteryEventVisual(
    val icon: ImageVector,
    val tint: Color,
    val title: String,
)

private fun bodyBatteryEventVisual(event: BodyBatteryEvent): BodyBatteryEventVisual {
    return when (event.eventType.uppercase()) {
        "SLEEP" -> BodyBatteryEventVisual(Icons.Default.Bedtime, MetricColors.sleep, "睡眠")
        "NAP" -> BodyBatteryEventVisual(Icons.Default.Bedtime, MetricColors.sleep, "小睡")
        "STRESS" -> BodyBatteryEventVisual(Icons.Default.Waves, MetricColors.stress, "压力")
        "RECOVERY" -> BodyBatteryEventVisual(Icons.Default.BatteryChargingFull, MetricColors.bodyBattery, "恢复")
        "ACTIVITY" -> {
            val key = event.activityType?.lowercase().orEmpty()
            BodyBatteryEventVisual(
                icon = if (key.isNotBlank()) activityIcon(key) else Icons.AutoMirrored.Filled.DirectionsRun,
                tint = if (key.isNotBlank()) activityColor(key) else MetricColors.steps,
                title = event.activityName?.takeIf { it.isNotBlank() } ?: "运动",
            )
        }
        else -> BodyBatteryEventVisual(
            icon = Icons.Default.Bolt,
            tint = MetricColors.bodyBattery,
            title = event.eventType.lowercase().replaceFirstChar { it.uppercase() },
        )
    }
}

@Composable
private fun BodyBatteryEventsCard(
    events: List<BodyBatteryEvent>,
    zone: ZoneId,
) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = MetricColors.bodyBattery,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "电量事件",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(6.dp))
        events.forEachIndexed { index, event ->
            val visual = bodyBatteryEventVisual(event)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = visual.title,
                    tint = visual.tint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = visual.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = buildList {
                        event.startTimeMillis?.let { millis ->
                            add(formatClock(Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()))
                        }
                        event.durationMillis?.takeIf { it > 0 }?.let { millis ->
                            add(formatHoursMinutes(millis / 1000.0))
                        }
                    }.joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                event.impact?.let { impact ->
                    Text(
                        text = formatSignedInt(impact),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = when {
                            impact > 0 -> MetricColors.bodyBattery
                            impact < 0 -> MetricColors.heart
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
            if (index != events.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 28.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

@Composable
private fun HeartRateCurveCard(
    snapshot: HealthSnapshot,
    date: LocalDate,
    today: LocalDate,
    zone: ZoneId,
    color: Color,
) {
    val series = snapshot.heartRateOn(date)
    val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val visibleSamples = series?.samples.orEmpty()
        .filter { it.timestampMillis >= dayStart && it.timestampMillis < dayEnd }
        .sortedBy { it.timestampMillis }
    val minBpm = series?.minHeartRate ?: visibleSamples.minOfOrNull { it.bpm }
    val maxBpm = series?.maxHeartRate ?: visibleSamples.maxOfOrNull { it.bpm }
    CurveChartCard(
        title = curveTitle("心率", date, today),
        samples = visibleSamples.map { CurveSample(it.timestampMillis, it.bpm.toFloat()) },
        xStartMillis = dayStart,
        xEndMillis = dayEnd,
        xLabels = listOf("00:00", "12:00", "24:00"),
        color = color,
        headerValue = if (minBpm != null && maxBpm != null) "$minBpm–$maxBpm bpm" else null,
        emptyText = if (date == today) "暂无心率曲线数据" else "该日暂无曲线数据",
        description = buildString {
            append(if (date == today) "今日心率曲线" else "${formatMonthDay(date)}心率曲线")
            if (minBpm != null && maxBpm != null) append("，最低 $minBpm，最高 $maxBpm bpm")
        },
        gapMs = HEART_RATE_GAP_MS,
        zone = zone,
        interactive = true,
        interactiveUnit = "bpm",
    )
}

@Composable
private fun SpO2CurveCard(
    snapshot: HealthSnapshot,
    date: LocalDate,
    today: LocalDate,
    zone: ZoneId,
    color: Color,
) {
    val series = snapshot.spo2SeriesOn(date)
    val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val visibleSamples = series?.samples.orEmpty()
        .filter { it.timestampMillis >= dayStart && it.timestampMillis < dayEnd }
        .sortedBy { it.timestampMillis }
    val values = visibleSamples.map { it.spo2 }
    CurveChartCard(
        title = curveTitle("血氧", date, today),
        samples = visibleSamples.map { CurveSample(it.timestampMillis, it.spo2.toFloat()) },
        xStartMillis = dayStart,
        xEndMillis = dayEnd,
        xLabels = listOf("00:00", "12:00", "24:00"),
        color = color,
        headerValue = if (values.isNotEmpty()) {
            "最低 ${formatDecimal(values.min(), 0)}% · 最高 ${formatDecimal(values.max(), 0)}%"
        } else {
            null
        },
        emptyText = if (date == today) "暂无血氧曲线数据" else "该日暂无曲线数据",
        description = buildString {
            append(if (date == today) "今日血氧曲线" else "${formatMonthDay(date)}血氧曲线")
            if (values.isNotEmpty()) {
                append("，最低 ${formatDecimal(values.min(), 0)}%，最高 ${formatDecimal(values.max(), 0)}%")
            }
        },
        gapMs = HOURLY_GAP_MS,
        zone = zone,
    )
}

@Composable
private fun HrvCurveCard(
    snapshot: HealthSnapshot,
    date: LocalDate,
    today: LocalDate,
    zone: ZoneId,
    color: Color,
) {
    val series = snapshot.hrvSeriesOn(date)
    val sorted = series?.samples.orEmpty().sortedBy { it.timestampMillis }
    val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val xStart = sorted.firstOrNull()?.timestampMillis ?: dayStart
    val xEnd = sorted.lastOrNull()?.timestampMillis?.takeIf { it > xStart } ?: (xStart + 1L)
    val midpoint = xStart + (xEnd - xStart) / 2
    val xLabels = if (sorted.isEmpty()) {
        listOf("00:00", "12:00", "24:00")
    } else {
        listOf(xStart, midpoint, xEnd).map { millis ->
            formatClock(Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime())
        }
    }
    val values = sorted.map { it.value }
    val title = if (date == today) {
        "昨夜 HRV 曲线"
    } else {
        "${formatMonthDay(date)} 夜间 HRV 曲线"
    }
    CurveChartCard(
        title = title,
        samples = sorted.map { CurveSample(it.timestampMillis, it.value.toFloat()) },
        xStartMillis = xStart,
        xEndMillis = xEnd,
        xLabels = xLabels,
        color = color,
        headerValue = if (values.isNotEmpty()) {
            "最低 ${values.min()} · 最高 ${values.max()} ms"
        } else {
            null
        },
        emptyText = if (date == today) "暂无 HRV 曲线数据" else "该日暂无曲线数据",
        description = buildString {
            append(title)
            if (values.isNotEmpty()) append("，最低 ${values.min()}，最高 ${values.max()} ms")
        },
        gapMs = HOURLY_GAP_MS,
        zone = zone,
        interactive = true,
        interactiveUnit = "ms",
    )
}

@Composable
private fun CurveChartCard(
    title: String,
    samples: List<CurveSample>,
    xStartMillis: Long,
    xEndMillis: Long,
    xLabels: List<String>,
    color: Color,
    headerValue: String?,
    emptyText: String,
    description: String,
    zone: ZoneId,
    fixedMin: Float? = null,
    fixedMax: Float? = null,
    gapMs: Long = HOURLY_GAP_MS,
    interactive: Boolean = false,
    interactiveUnit: String = "",
    interactiveFormatter: (Float) -> String = { it.roundToInt().toString() },
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val emptyColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val sortedSamples = remember(samples) { samples.sortedBy { it.timestampMillis } }
    var activeSample by remember(samples) { mutableStateOf<CurveSample?>(null) }
    val active = if (interactive) activeSample else null
    val activeHeader = active?.let { sample ->
        val time = formatClock(Instant.ofEpochMilli(sample.timestampMillis).atZone(zone).toLocalDateTime())
        "$time · ${interactiveFormatter(sample.value)} $interactiveUnit"
    }
    val shownHeader = activeHeader ?: headerValue

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (shownHeader != null) {
                Text(
                    text = shownHeader,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = if (active != null) color else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        if (samples.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = emptyColor,
                )
            }
        } else {
            val chartModifier = if (interactive) {
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .semantics { contentDescription = description }
                    .pointerInput(sortedSamples, xStartMillis, xEndMillis) {
                        val width = size.width.toFloat()
                        if (width <= 0f) return@pointerInput
                        val duration = (xEndMillis - xStartMillis).coerceAtLeast(1L).toFloat()
                        fun sampleAt(x: Float): CurveSample? {
                            val targetTime = xStartMillis +
                                (x.coerceIn(0f, width) / width) * duration
                            return sortedSamples.minByOrNull {
                                abs(it.timestampMillis - targetTime)
                            }
                        }
                        try {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                activeSample = sampleAt(down.position.x)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    activeSample = sampleAt(change.position.x)
                                    change.consume()
                                }
                                activeSample = null
                            }
                        } finally {
                            activeSample = null
                        }
                    }
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .semantics { contentDescription = description }
            }
            Canvas(modifier = chartModifier) {
                val duration = (xEndMillis - xStartMillis).coerceAtLeast(1L).toFloat()
                val rawMin = sortedSamples.minOf { it.value }
                val rawMax = sortedSamples.maxOf { it.value }
                val spread = (rawMax - rawMin).coerceAtLeast(1f)
                val minValue = fixedMin ?: (rawMin - spread * 0.12f)
                val maxValue = fixedMax ?: (rawMax + spread * 0.12f)
                val span = (maxValue - minValue).coerceAtLeast(1f)
                val verticalPadding = 4.dp.toPx()
                val usableHeight = size.height - verticalPadding * 2
                listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
                    val y = verticalPadding + usableHeight * fraction
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                val points = sortedSamples.map { sample ->
                    val xFraction = ((sample.timestampMillis - xStartMillis).toFloat() / duration)
                        .coerceIn(0f, 1f)
                    val yFraction = ((sample.value - minValue) / span).coerceIn(0f, 1f)
                    Offset(
                        x = xFraction * size.width,
                        y = verticalPadding + usableHeight * (1f - yFraction),
                    )
                }
                val strokeWidth = 2.dp.toPx()
                for (index in 1 until sortedSamples.size) {
                    val gap = sortedSamples[index].timestampMillis - sortedSamples[index - 1].timestampMillis
                    if (gap <= gapMs) {
                        drawLine(
                            color = color,
                            start = points[index - 1],
                            end = points[index],
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                    }
                }
                if (points.size == 1) {
                    drawCircle(color = color, radius = 3.dp.toPx(), center = points.first())
                }
                val activeIndex = active?.let { sample ->
                    sortedSamples.indexOfFirst { it.timestampMillis == sample.timestampMillis }
                } ?: -1
                if (activeIndex in points.indices) {
                    val activePoint = points[activeIndex]
                    drawLine(
                        color = color.copy(alpha = 0.65f),
                        start = Offset(activePoint.x, 0f),
                        end = Offset(activePoint.x, size.height),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            intervals = floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                            0f,
                        ),
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = 5.dp.toPx(),
                        center = activePoint,
                    )
                    drawCircle(
                        color = color,
                        radius = 3.dp.toPx(),
                        center = activePoint,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                xLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(
    icon: ImageVector,
    description: String,
    value: Double,
    kind: MetricKind,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val spoken = "$description ${metricValueText(kind, value)} ${metricUnit(kind).orEmpty()}"
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = metricValueText(kind, value),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            metricUnit(kind)?.let { unit ->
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
}

@Composable
private fun TrendBarChart(
    points: List<TrendPoint>,
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate) -> Unit,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val emptyColor = MaterialTheme.colorScheme.outlineVariant
    val emptyText = MaterialTheme.colorScheme.onSurfaceVariant
    val values = points.mapNotNull { it.value }
    if (values.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "暂无数据",
                style = MaterialTheme.typography.bodySmall,
                color = emptyText,
            )
        }
        return
    }
    val maxValue = values.max().takeIf { it > 0 } ?: 1.0
    Canvas(
        modifier = modifier.pointerInput(points) {
            val count = points.size.coerceAtLeast(1)
            detectTapGestures { offset ->
                val width = size.width.toFloat()
                if (width > 0f) {
                    val index = (offset.x / (width / count)).toInt().coerceIn(0, points.lastIndex)
                    onSelectDate(points[index].date)
                }
            }
        },
    ) {
        val count = points.size.coerceAtLeast(1)
        val slot = size.width / count
        val barWidth = (slot * 0.52f).coerceAtLeast(4f)
        val baseY = size.height - 2.dp.toPx()
        val selectedIndex = points.indexOfFirst { it.date == selectedDate }
        points.forEachIndexed { index, point ->
            val centerX = slot * index + slot / 2f
            val value = point.value
            if (value == null) {
                drawCircle(
                    color = if (index == selectedIndex) color.copy(alpha = 0.6f) else emptyColor,
                    radius = 2.dp.toPx(),
                    center = Offset(centerX, baseY - 2.dp.toPx()),
                )
            } else {
                val fraction = (value / maxValue).toFloat().coerceIn(0f, 1f)
                val barHeight = (size.height * fraction).coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                    color = if (index == selectedIndex) color else color.copy(alpha = 0.45f),
                    topLeft = Offset(centerX - barWidth / 2f, baseY - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }
    }
}

private fun metricSeries(
    snapshot: HealthSnapshot,
    today: LocalDate,
    kind: MetricKind,
    days: Int,
): List<TrendPoint> {
    return (days - 1 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val value: Double? = if (kind == MetricKind.Sleep) {
            snapshot.sleepOn(date)?.score?.toDouble()
        } else {
            val daily = snapshot.dailyOn(date)
            when (kind) {
                MetricKind.Steps -> daily?.steps?.toDouble()
                MetricKind.RestingHeartRate -> daily?.restingHeartRate?.toDouble()
                MetricKind.Stress -> daily?.stressAverage?.toDouble()
                MetricKind.BodyBattery -> daily?.bodyBattery?.latest?.toDouble()
                MetricKind.Respiration -> daily?.respirationAverage
                MetricKind.Hydration -> daily?.hydrationMl?.toDouble()
                MetricKind.Intensity -> daily?.intensityMinutesRaw?.toDouble()
                MetricKind.SpO2 -> daily?.spo2Average
                MetricKind.Hrv -> snapshot.hrvOn(date)?.lastNightAvg?.toDouble()
                MetricKind.Sleep -> null
            }
        }
        TrendPoint(date, value)
    }
}

private fun metricUnit(kind: MetricKind): String? = when (kind) {
    MetricKind.Steps -> "步"
    MetricKind.Sleep -> "分"
    MetricKind.RestingHeartRate -> "bpm"
    MetricKind.Stress -> null
    MetricKind.BodyBattery -> "/100"
    MetricKind.Respiration -> "次/分"
    MetricKind.Hydration -> "ml"
    MetricKind.Intensity -> "分钟"
    MetricKind.SpO2 -> "%"
    MetricKind.Hrv -> "ms"
}

private fun metricValueText(kind: MetricKind, value: Double): String = when (kind) {
    MetricKind.Steps, MetricKind.Hydration, MetricKind.Sleep, MetricKind.Intensity ->
        formatInt(value.roundToInt())
    MetricKind.RestingHeartRate, MetricKind.Stress, MetricKind.BodyBattery,
    MetricKind.Respiration, MetricKind.SpO2, MetricKind.Hrv -> formatDecimal(value, 0)
}

private fun metricSubtitle(
    kind: MetricKind,
    daily: DailyHealth?,
    sleep: SleepRecord?,
    hrv: HrvRecord?,
): String = when (kind) {
    MetricKind.Steps -> daily?.stepGoal?.let { "目标 ${formatInt(it)} 步" }.orEmpty()
    MetricKind.Sleep -> if (sleep != null) {
        buildList {
            sleep.score?.let { add(sleepScoreLabel(it, sleep.scoreQualifier)) }
            sleep.totalMinutes?.let { add("睡眠时长 ${formatMinutesCompact(it)}") }
        }.joinToString(" · ")
    } else {
        ""
    }
    MetricKind.RestingHeartRate -> if (daily?.restingHeartRate != null) {
        "范围 ${daily.minHeartRate ?: "—"}–${daily.maxHeartRate ?: "—"} bpm"
    } else {
        ""
    }
    MetricKind.Stress -> if (daily?.stressAverage != null) {
        "${stressLabel(daily.stressAverage)} · 最高 ${daily.stressMax ?: "—"}"
    } else {
        ""
    }
    MetricKind.BodyBattery -> if (daily?.bodyBattery?.latest != null) {
        "最高 ${daily.bodyBattery.max ?: "—"} · 最低 ${daily.bodyBattery.min ?: "—"}"
    } else {
        ""
    }
    MetricKind.Respiration -> if (daily?.respirationAverage != null) {
        "范围 ${formatDecimal(daily.respirationMin, 0)}–${formatDecimal(daily.respirationMax, 0)} 次/分"
    } else {
        ""
    }
    MetricKind.Hydration -> daily?.hydrationGoalMl?.let { "目标 ${formatLiters(it)}" }.orEmpty()
    MetricKind.Intensity -> if (daily != null) {
        "中等 ${daily.moderateIntensityMinutes ?: 0} · 高强度 ${daily.vigorousIntensityMinutes ?: 0} 分钟"
    } else {
        ""
    }
    MetricKind.SpO2 -> daily?.spo2Lowest?.let { "最低 ${formatDecimal(it, 0)}%" }.orEmpty()
    MetricKind.Hrv -> if (hrv != null) {
        buildList {
            hrv.status?.let { add(hrvStatusLabel(it)) }
            if (hrv.baselineBalancedLow != null && hrv.baselineBalancedHigh != null) {
                add("基线 ${hrv.baselineBalancedLow}–${hrv.baselineBalancedHigh} ms")
            }
        }.joinToString(" · ")
    } else {
        ""
    }
}
