package io.github.shaoxianshi.health.ui.sports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.ui.components.CardShape
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.components.LinearProgressBar
import io.github.shaoxianshi.health.ui.components.Pill
import io.github.shaoxianshi.health.ui.theme.MetricColors
import io.github.shaoxianshi.health.ui.theme.activityTypeLabel
import io.github.shaoxianshi.health.ui.theme.distanceUnit
import io.github.shaoxianshi.health.ui.theme.distanceValue
import io.github.shaoxianshi.health.ui.theme.formatClock
import io.github.shaoxianshi.health.ui.theme.formatClockDuration
import io.github.shaoxianshi.health.ui.theme.formatDateWithWeekday
import io.github.shaoxianshi.health.ui.theme.formatDecimal
import io.github.shaoxianshi.health.ui.theme.formatDistance
import io.github.shaoxianshi.health.ui.theme.formatInt
import io.github.shaoxianshi.health.ui.theme.formatPaceOrSpeed
import io.github.shaoxianshi.health.ui.theme.formatSignedInt
import io.github.shaoxianshi.health.ui.theme.formatSpeedKmh
import io.github.shaoxianshi.health.ui.theme.trainingEffectLabel
import java.util.Locale
import kotlin.math.roundToInt

private data class DetailStat(
    val label: String,
    val value: String,
    val unit: String? = null,
)

@Composable
fun ActivityDetailScreen(
    activity: ActivityRecord,
    imperial: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = activityColor(activity.typeKey)
    val typeLabel = activityTypeLabel(activity.typeKey)
    val title = activity.name.takeIf { it.isNotBlank() && it != typeLabel } ?: typeLabel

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
                text = "运动详情",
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
            ActivityHero(
                activity = activity,
                title = title,
                typeLabel = typeLabel,
                tint = tint,
                imperial = imperial,
            )
            CoreMetricsCard(activity = activity, imperial = imperial, tint = tint)
            if (activity.aerobicTrainingEffect != null || activity.anaerobicTrainingEffect != null) {
                TrainingEffectCard(activity = activity, tint = tint)
            }
            if (activity.hasHeartRateZones) {
                HeartRateZonesCard(activity = activity)
            }
            Text(
                text = "数据来自 Garmin Connect · 只读同步 · 不构成训练建议",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ActivityHero(
    activity: ActivityRecord,
    title: String,
    typeLabel: String,
    tint: Color,
    imperial: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.20f)),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(tint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = activityIcon(activity.typeKey),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${formatDateWithWeekday(activity.date)} · ${formatClock(activity.start)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (title != typeLabel || activity.locationName != null) {
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (title != typeLabel) {
                        Pill(
                            text = typeLabel,
                            containerColor = tint.copy(alpha = 0.18f),
                            contentColor = tint,
                        )
                    }
                    activity.locationName?.let { location ->
                        Text(
                            text = location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (activity.distanceMeters != null && activity.distanceMeters > 1.0) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatDecimal(distanceValue(activity.distanceMeters, imperial), 2),
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        lineHeight = 42.sp,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = distanceUnit(imperial),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CoreMetricsCard(
    activity: ActivityRecord,
    imperial: Boolean,
    tint: Color,
) {
    val isFootSport = activity.typeKey in setOf(
        "running", "trail_running", "treadmill_running", "track_running",
        "walking", "hiking", "generic",
    )
    val stats = buildList {
        if (activity.distanceMeters != null && activity.distanceMeters > 1.0) {
            add(
                DetailStat(
                    label = "距离",
                    value = formatDecimal(distanceValue(activity.distanceMeters, imperial), 2),
                    unit = distanceUnit(imperial),
                ),
            )
        }
        add(DetailStat(label = "用时", value = formatClockDuration(activity.durationSeconds)))
        activity.movingSeconds?.takeIf { it > 0 }?.let {
            if (activity.durationSeconds != null && kotlin.math.abs(it - activity.durationSeconds) > 30) {
                add(DetailStat(label = "移动用时", value = formatClockDuration(it)))
            }
        }
        activity.averageSpeedMps?.takeIf { it > 0 }?.let { speed ->
            if (isFootSport) {
                val full = formatPaceOrSpeed(activity.typeKey, speed, imperial)
                val pieces = full.split(' ', limit = 2)
                val unit = if (pieces.size == 2) pieces[1] else if (imperial) "/mi" else "/km"
                add(DetailStat(label = "平均配速", value = pieces[0], unit = unit))
            } else {
                add(
                    DetailStat(
                        label = "平均速度",
                        value = formatDecimal(if (imperial) speed * 2.236936 else speed * 3.6, 1),
                        unit = if (imperial) "mph" else "km/h",
                    ),
                )
            }
        }
        activity.maxSpeedMps?.takeIf { it > 0 }?.let { speed ->
            add(
                DetailStat(
                    label = "最高速度",
                    value = formatDecimal(if (imperial) speed * 2.236936 else speed * 3.6, 1),
                    unit = if (imperial) "mph" else "km/h",
                ),
            )
        }
        add(
            DetailStat(
                label = "平均心率",
                value = activity.averageHeartRate?.let { formatDecimal(it, 0) } ?: "—",
                unit = if (activity.averageHeartRate != null) "bpm" else null,
            ),
        )
        add(
            DetailStat(
                label = "最大心率",
                value = activity.maxHeartRate?.let { formatDecimal(it, 0) } ?: "—",
                unit = if (activity.maxHeartRate != null) "bpm" else null,
            ),
        )
        add(
            DetailStat(
                label = "热量",
                value = activity.calories?.let { formatInt(it.roundToInt()) } ?: "—",
                unit = if (activity.calories != null) "千卡" else null,
            ),
        )
        activity.trainingLoad?.let {
            add(DetailStat(label = "训练负荷", value = formatDecimal(it, 0)))
        }
        activity.elevationGainMeters?.takeIf { it > 0 }?.let {
            add(DetailStat(label = "累计爬升", value = formatInt(it.roundToInt()), unit = "米"))
        }
        activity.cadence?.takeIf { it > 0 }?.let {
            val cycling = activity.typeKey.contains("cycl")
            add(
                DetailStat(
                    label = if (cycling) "平均踏频" else "平均步频",
                    value = formatDecimal(it, 0),
                    unit = if (cycling) "rpm" else "步/分",
                ),
            )
        }
        activity.averagePowerWatts?.takeIf { it > 0 }?.let {
            add(DetailStat(label = "平均功率", value = formatInt(it.roundToInt()), unit = "瓦"))
        }
        activity.bodyBatteryDelta?.let {
            add(
                DetailStat(
                    label = "身体电量影响",
                    value = formatSignedInt(it),
                    unit = null,
                ),
            )
        }
    }
    val rows = stats.chunked(3)

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "核心数据",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tint),
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { stat ->
                        DetailStatView(stat = stat, modifier = Modifier.weight(1f))
                    }
                    repeat(3 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatView(stat: DetailStat, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stat.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stat.value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            if (stat.unit != null) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = stat.unit,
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
private fun TrainingEffectCard(activity: ActivityRecord, tint: Color) {
    val aerobic = activity.aerobicTrainingEffect
    val anaerobic = activity.anaerobicTrainingEffect
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        Text(
            text = "训练效果",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Garmin 对本次运动训练刺激的估算（0–5）",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            TrainingEffectGauge(
                title = "有氧",
                value = aerobic,
                description = aerobic?.let {
                    trainingEffectLabel(activity.trainingEffectLabel)
                        .takeIf { label -> activity.trainingEffectLabel != null }
                        ?: trainingEffectScaleLabel(it)
                } ?: "暂无数据",
                color = tint,
                modifier = Modifier.weight(1f),
            )
            TrainingEffectGauge(
                title = "无氧",
                value = anaerobic,
                description = anaerobic?.let { trainingEffectScaleLabel(it) } ?: "暂无数据",
                color = MetricColors.heart,
                modifier = Modifier.weight(1f),
            )
        }
        activity.trainingLoad?.let { load ->
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "训练负荷",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = formatDecimal(load, 1),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrainingEffectGauge(
    title: String,
    value: Double?,
    description: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value?.let { formatDecimal(it, 1) } ?: "—",
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressBar(
            progress = ((value ?: 0.0) / 5.0).toFloat(),
            color = color,
            height = 8.dp,
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeartRateZonesCard(activity: ActivityRecord) {
    val zones = activity.hrZoneSeconds
    val total = zones.sum().takeIf { it > 0.0 } ?: return
    val zoneColors = listOf(
        Color(0xFF5FB7D4),
        Color(0xFF4FB68C),
        Color(0xFFE0AE4A),
        Color(0xFFE58545),
        Color(0xFFE26377),
    )
    val zoneNames = listOf("Z1 热身", "Z2 轻松", "Z3 有氧", "Z4 阈值", "Z5 无氧")

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        Text(
            text = "心率区间",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "各心率区间累计用时",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(50)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            zones.forEachIndexed { index, seconds ->
                if (seconds > 0.0) {
                    Box(
                        modifier = Modifier
                            .weight((seconds / total).toFloat().coerceAtLeast(0.01f))
                            .fillMaxHeight()
                            .background(zoneColors[index]),
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            zones.forEachIndexed { index, seconds ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(zoneColors[index]),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = zoneNames[index],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = formatClockDuration(seconds),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = if (seconds > 0.0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        },
                        modifier = Modifier.width(56.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = String.format(Locale.US, "%d%%", (seconds / total * 100).roundToInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(34.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                }
            }
        }
    }
}

private fun trainingEffectScaleLabel(value: Double): String = when {
    value < 0.1 -> "无明显效果"
    value < 1.0 -> "轻微效果"
    value < 2.0 -> "维持水平"
    value < 3.0 -> "有所提升"
    value < 4.0 -> "显著提升"
    value < 4.9 -> "高度提升"
    else -> "过度负荷"
}

@Suppress("unused")
private fun speedText(mps: Double?, imperial: Boolean): String = formatSpeedKmh(mps, imperial)

@Suppress("unused")
private fun distanceText(meters: Double?, imperial: Boolean): String = formatDistance(meters, imperial)
