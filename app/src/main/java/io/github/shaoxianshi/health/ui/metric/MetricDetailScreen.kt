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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.ui.MetricKind
import io.github.shaoxianshi.health.ui.components.CardShape
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.components.IconBadge
import io.github.shaoxianshi.health.ui.theme.formatDecimal
import io.github.shaoxianshi.health.ui.theme.formatInt
import io.github.shaoxianshi.health.ui.theme.formatLiters
import io.github.shaoxianshi.health.ui.theme.formatMinutesCompact
import io.github.shaoxianshi.health.ui.theme.formatMonthDay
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
    val values = series.mapNotNull { it.value }
    val latestPoint = series.lastOrNull { it.value != null }
    val latest = latestPoint?.value
    val latestDate = latestPoint?.date
    val subtitle = metricSubtitle(kind, snapshot, today, daily, sleep)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = metricTitle(kind),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CardShape,
                color = tint.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, tint.copy(alpha = 0.20f)),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = metricIcon(kind), tint = tint, size = 40.dp, iconSize = 22.dp)
                        Spacer(Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (latestDate != null) "最近记录 · ${formatMonthDay(latestDate)}" else "暂无记录",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = metricTitle(kind),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = latest?.let { metricValueText(kind, it) } ?: "—",
                            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            lineHeight = 50.sp,
                        )
                        metricUnit(kind)?.let { unit ->
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = unit,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HealthCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
            ) {
                Text(
                    text = "最近 14 天",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (kind == MetricKind.Sleep) "每日睡眠评分；没有睡眠记录的一天留空。" else "每日数值；没有记录的一天留空。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                TrendBarChart(
                    points = series,
                    color = tint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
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
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Text(
                        text = "区间统计",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        SummaryValue(
                            label = "最低",
                            value = values.min(),
                            kind = kind,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryValue(
                            label = "平均",
                            value = values.average(),
                            kind = kind,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryValue(
                            label = "最高",
                            value = values.max(),
                            kind = kind,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            HealthCard(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    IconBadge(
                        icon = Icons.Default.Info,
                        tint = tint,
                        size = 32.dp,
                        iconSize = 17.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = metricExplainer(kind),
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                text = "数据来自 Garmin Connect · 只读同步 · 不构成医疗建议",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 24.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SummaryValue(
    label: String,
    value: Double,
    kind: MetricKind,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = metricValueText(kind, value),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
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
    val emptyColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val values = points.mapNotNull { it.value }
    if (values.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "最近 14 天还没有这项数据",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                val isLast = index == points.indexOfLast { it.value != null }
                drawRoundRect(
                    color = if (isLast) color else color.copy(alpha = 0.55f),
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
}

private fun metricValueText(kind: MetricKind, value: Double): String = when (kind) {
    MetricKind.Steps, MetricKind.Hydration, MetricKind.Sleep, MetricKind.Intensity ->
        formatInt(value.roundToInt())
    MetricKind.RestingHeartRate, MetricKind.Stress, MetricKind.BodyBattery,
    MetricKind.Respiration, MetricKind.SpO2 -> formatDecimal(value, 0)
}

private fun metricSubtitle(
    kind: MetricKind,
    snapshot: HealthSnapshot,
    today: LocalDate,
    daily: io.github.shaoxianshi.health.core.model.DailyHealth?,
    sleep: io.github.shaoxianshi.health.core.model.SleepRecord?,
): String = when (kind) {
    MetricKind.Steps -> daily?.stepGoal?.let { "目标 ${formatInt(it)} 步" } ?: "今日步数"
    MetricKind.Sleep -> sleep?.totalMinutes?.let { "睡眠时长 ${formatMinutesCompact(it)}" } ?: "暂无睡眠记录"
    MetricKind.RestingHeartRate -> if (daily?.restingHeartRate != null) {
        "当日范围 ${daily.minHeartRate ?: "—"}–${daily.maxHeartRate ?: "—"} bpm"
    } else {
        "暂无静息心率记录"
    }
    MetricKind.Stress -> if (daily?.stressAverage != null) {
        "${stressLabel(daily.stressAverage)} · 最高 ${daily.stressMax ?: "—"}"
    } else {
        "暂无压力记录"
    }
    MetricKind.BodyBattery -> if (daily?.bodyBattery?.latest != null) {
        "最高 ${daily.bodyBattery.max ?: "—"} · 最低 ${daily.bodyBattery.min ?: "—"}"
    } else {
        "暂无身体电量记录"
    }
    MetricKind.Respiration -> if (daily?.respirationAverage != null) {
        "范围 ${formatDecimal(daily.respirationMin, 0)}–${formatDecimal(daily.respirationMax, 0)} 次/分"
    } else {
        "暂无呼吸记录"
    }
    MetricKind.Hydration -> daily?.hydrationGoalMl?.let { "目标 ${formatLiters(it)}" } ?: "尚未设置饮水目标"
    MetricKind.Intensity -> "中等 ${daily?.moderateIntensityMinutes ?: 0} 分钟 · 高强度 ${daily?.vigorousIntensityMinutes ?: 0} 分钟"
    MetricKind.SpO2 -> daily?.spo2Lowest?.let { "最低 ${formatDecimal(it, 0)}%" } ?: "暂无血氧记录"
}
