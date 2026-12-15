package io.github.shaoxianshi.health.ui.metric

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaoxianshi.health.core.model.DailyHealth
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.core.model.HrvRecord
import io.github.shaoxianshi.health.core.model.SleepRecord
import io.github.shaoxianshi.health.ui.MetricKind
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.theme.formatDecimal
import io.github.shaoxianshi.health.ui.theme.formatInt
import io.github.shaoxianshi.health.ui.theme.formatLiters
import io.github.shaoxianshi.health.ui.theme.formatMinutesCompact
import io.github.shaoxianshi.health.ui.theme.formatMonthDay
import io.github.shaoxianshi.health.ui.theme.hrvStatusLabel
import io.github.shaoxianshi.health.ui.theme.stressLabel
import java.time.LocalDate
import kotlin.math.roundToInt

private data class TrendPoint(val date: LocalDate, val value: Double?)

@Composable
fun MetricDetailScreen(
    snapshot: HealthSnapshot,
    today: LocalDate,
    kind: MetricKind,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = metricColor(kind)
    val series = metricSeries(snapshot, today, kind, days = 14)
    val daily = snapshot.dailyOn(today) ?: snapshot.latestDaily()
    val sleep = snapshot.sleepOn(today) ?: snapshot.latestSleep()
    val hrv = snapshot.hrvOn(today) ?: snapshot.latestHrv()
    val values = series.mapNotNull { it.value }
    val latestPoint = series.lastOrNull { it.value != null }
    val latest = latestPoint?.value
    val subtitle = metricSubtitle(kind, daily, sleep, hrv)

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
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = latest?.let { metricValueText(kind, it) } ?: "—",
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
    Canvas(modifier = modifier) {
        val count = points.size.coerceAtLeast(1)
        val slot = size.width / count
        val barWidth = (slot * 0.52f).coerceAtLeast(4f)
        val baseY = size.height - 2.dp.toPx()
        val lastIndex = points.indexOfLast { it.value != null }
        points.forEachIndexed { index, point ->
            val centerX = slot * index + slot / 2f
            val value = point.value
            if (value == null) {
                drawCircle(
                    color = emptyColor,
                    radius = 2.dp.toPx(),
                    center = Offset(centerX, baseY - 2.dp.toPx()),
                )
            } else {
                val fraction = (value / maxValue).toFloat().coerceIn(0f, 1f)
                val barHeight = (size.height * fraction).coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                    color = if (index == lastIndex) color else color.copy(alpha = 0.45f),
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
    MetricKind.Sleep -> sleep?.totalMinutes?.let { "睡眠时长 ${formatMinutesCompact(it)}" }.orEmpty()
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
