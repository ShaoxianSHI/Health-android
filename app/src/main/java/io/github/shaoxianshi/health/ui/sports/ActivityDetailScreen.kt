package io.github.shaoxianshi.health.ui.sports

import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shaoxianshi.health.core.data.places.MapLauncher
import io.github.shaoxianshi.health.core.data.places.MapTarget
import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.GeoPoint
import io.github.shaoxianshi.health.core.model.HeartRateZoneConfig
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
import io.github.shaoxianshi.health.ui.theme.formatInt
import io.github.shaoxianshi.health.ui.theme.formatPaceOrSpeed
import io.github.shaoxianshi.health.ui.theme.formatSignedInt
import io.github.shaoxianshi.health.ui.theme.trainingEffectLabel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt

private data class DetailStat(
    val icon: ImageVector,
    val tint: Color,
    val value: String,
    val unit: String? = null,
    val description: String,
)

@Composable
fun ActivityDetailScreen(
    activity: ActivityRecord,
    imperial: Boolean,
    heartRateZones: List<HeartRateZoneConfig>,
    onBack: () -> Unit,
    onRequestTrack: (Long) -> Unit,
    onRequestDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(activity.id, activity.detailLoaded) {
        if (!activity.detailLoaded) {
            onRequestDetail(activity.id)
        }
    }
    LaunchedEffect(activity.id) {
        if (activity.hasStartCoordinates && activity.routePoints.isEmpty()) {
            onRequestTrack(activity.id)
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
            Spacer(Modifier.width(4.dp))
            Text(
                text = "运动详情",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
            ActivityHeroCard(activity = activity, imperial = imperial)
            val stats = buildStats(activity, imperial)
            if (stats.isNotEmpty()) {
                CoreMetricsCard(stats = stats)
            }
            if (activity.aerobicTrainingEffect != null || activity.anaerobicTrainingEffect != null) {
                TrainingEffectCard(activity = activity)
            }
            if (activity.hasHeartRateZones) {
                val zoneConfig = heartRateZones.firstOrNull {
                    it.sport.equals(activity.typeKey, ignoreCase = true)
                } ?: heartRateZones.firstOrNull {
                    it.sport.equals("DEFAULT", ignoreCase = true)
                } ?: heartRateZones.firstOrNull()
                HeartRateZonesCard(activity = activity, config = zoneConfig)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ActivityHeroCard(activity: ActivityRecord, imperial: Boolean) {
    val context = LocalContext.current
    val tint = activityColor(activity.typeKey)
    val typeLabel = activityTypeLabel(activity.typeKey)
    val title = activity.name.takeIf { it.isNotBlank() && it != typeLabel } ?: typeLabel
    val canOpenMap = activity.hasStartCoordinates || !activity.locationName.isNullOrBlank()
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = activityIcon(activity.typeKey),
                contentDescription = typeLabel,
                tint = tint,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (canOpenMap) {
                        IconButton(
                            onClick = {
                                val target = MapTarget(
                                    latitude = activity.startLatitude.takeIf { activity.hasStartCoordinates },
                                    longitude = activity.startLongitude.takeIf { activity.hasStartCoordinates },
                                    label = activity.locationName?.takeIf { it.isNotBlank() } ?: title,
                                )
                                if (!MapLauncher.open(context, target)) {
                                    Toast.makeText(
                                        context,
                                        "未找到可用的地图应用",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Map,
                                contentDescription = "在地图中打开运动起点",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${formatDateWithWeekday(activity.date)} · ${formatClock(activity.start)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (activity.isFavorite || activity.isPr) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (activity.isFavorite) {
                            Pill(
                                text = "收藏",
                                icon = Icons.Default.Star,
                                containerColor = MetricColors.intensity.copy(alpha = 0.14f),
                                contentColor = MetricColors.intensity,
                            )
                        }
                        if (activity.isPr) {
                            Pill(
                                text = "个人纪录",
                                icon = Icons.Default.EmojiEvents,
                                containerColor = MetricColors.steps.copy(alpha = 0.14f),
                                contentColor = MetricColors.steps,
                            )
                        }
                    }
                }
            }
        }
        activity.locationName?.let { location ->
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = "地点",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = location,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        activity.description?.takeIf { it.isNotBlank() }?.let { description ->
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Default.Notes,
                    contentDescription = "备注",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (activity.distanceMeters != null && activity.distanceMeters > 1.0) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = formatDecimal(distanceValue(activity.distanceMeters, imperial), 2),
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface,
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
                if (activity.routePoints.isNotEmpty()) {
                    Spacer(Modifier.width(12.dp))
                    ActivityRoutePreview(
                        points = activity.routePoints,
                        color = tint,
                        modifier = Modifier
                            .width(76.dp)
                            .height(46.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityRoutePreview(
    points: List<GeoPoint>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.semantics { contentDescription = "GPS 轨迹" }) {
        val latMin = points.minOf { it.latitude }
        val latMax = points.maxOf { it.latitude }
        val lonMin = points.minOf { it.longitude }
        val lonMax = points.maxOf { it.longitude }
        val meanLatRadians = ((latMin + latMax) / 2.0) * PI / 180.0
        val lonScale = cos(meanLatRadians).coerceAtLeast(0.1)
        val xSpan = (lonMax - lonMin) * lonScale
        val ySpan = latMax - latMin
        val maxSpan = maxOf(xSpan, ySpan).takeIf { it > 1e-9 } ?: 1e-9
        val padding = 4.dp.toPx()
        val usableWidth = (size.width - padding * 2).coerceAtLeast(1f)
        val usableHeight = (size.height - padding * 2).coerceAtLeast(1f)
        val scale = min(usableWidth / maxSpan, usableHeight / maxSpan)
        val drawWidth = xSpan * scale
        val drawHeight = ySpan * scale
        val offsetX = padding + (usableWidth - drawWidth) / 2f
        val offsetY = padding + (usableHeight - drawHeight) / 2f
        val mapped = points.map { point ->
            Offset(
                x = (offsetX + (point.longitude - lonMin) * lonScale * scale).toFloat(),
                y = (offsetY + (latMax - point.latitude) * scale).toFloat(),
            )
        }
        val strokeWidth = 2.dp.toPx()
        for (index in 1 until mapped.size) {
            drawLine(
                color = color,
                start = mapped[index - 1],
                end = mapped[index],
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(color = color, radius = 2.5.dp.toPx(), center = mapped.first())
        if (mapped.size > 1) {
            drawCircle(color = color, radius = 2.dp.toPx(), center = mapped.last())
        }
    }
}

private fun buildStats(activity: ActivityRecord, imperial: Boolean): List<DetailStat?> {
    val isFootSport = activity.typeKey in setOf(
        "running", "trail_running", "treadmill_running", "track_running",
        "walking", "hiking", "generic",
    )
    val singles = mutableListOf<DetailStat>()
    val pairs = mutableListOf<Pair<DetailStat, DetailStat>>()

    fun addPairOrSingles(first: DetailStat?, second: DetailStat?) {
        if (first != null && second != null) {
            pairs += first to second
        } else {
            first?.let { singles += it }
            second?.let { singles += it }
        }
    }

    // 时间类：两个时间成对放到第 2、3 列；三个时间时保留主要用时在第 1 列，
    // 另外两个（移动用时、总经过时间）成对。
    val durationStat = DetailStat(
        icon = Icons.Default.Timer,
        tint = MetricColors.neutral,
        value = formatClockDuration(activity.durationSeconds),
        description = "用时",
    )
    val movingStat = activity.movingSeconds?.takeIf { it > 0 }?.let {
        if (activity.durationSeconds != null && kotlin.math.abs(it - activity.durationSeconds) > 30) {
            DetailStat(
                icon = Icons.Default.Timelapse,
                tint = MetricColors.neutral,
                value = formatClockDuration(it),
                description = "移动用时",
            )
        } else {
            null
        }
    }
    val elapsedStat = activity.elapsedSeconds?.takeIf { it > 0 }?.let {
        val duration = activity.durationSeconds
        if (duration == null || kotlin.math.abs(it - duration) > 30) {
            DetailStat(
                icon = Icons.Default.Schedule,
                tint = MetricColors.neutral,
                value = formatClockDuration(it),
                description = "总经过时间",
            )
        } else {
            null
        }
    }
    val timeStats = listOfNotNull(durationStat, movingStat, elapsedStat)
    if (timeStats.size != 2) {
        singles += durationStat
    }
    if (activity.distanceMeters != null && activity.distanceMeters > 1.0) {
        singles += DetailStat(
            icon = Icons.Default.Route,
            tint = MetricColors.distance,
            value = formatDecimal(distanceValue(activity.distanceMeters, imperial), 2),
            unit = distanceUnit(imperial),
            description = "距离",
        )
    }
    when (timeStats.size) {
        3 -> pairs += timeStats[1] to timeStats[2]
        2 -> pairs += timeStats[0] to timeStats[1]
        else -> Unit
    }

    // 速度类：平均速度/配速 + 最高速度。
    val averageSpeedStat = activity.averageSpeedMps?.takeIf { it > 0 }?.let { speed ->
        if (isFootSport) {
            val full = formatPaceOrSpeed(activity.typeKey, speed, imperial)
            val pieces = full.split(' ', limit = 2)
            val unit = pieces.getOrNull(1) ?: if (imperial) "/mi" else "/km"
            DetailStat(
                icon = Icons.Default.Speed,
                tint = MetricColors.respiration,
                value = pieces[0],
                unit = unit,
                description = "平均配速",
            )
        } else {
            DetailStat(
                icon = Icons.Default.Speed,
                tint = MetricColors.respiration,
                value = formatDecimal(if (imperial) speed * 2.236936 else speed * 3.6, 1),
                unit = if (imperial) "mph" else "km/h",
                description = "平均速度",
            )
        }
    }
    val maxSpeedStat = activity.maxSpeedMps?.takeIf { it > 0 }?.let { speed ->
        DetailStat(
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            tint = MetricColors.respiration,
            value = formatDecimal(if (imperial) speed * 2.236936 else speed * 3.6, 1),
            unit = if (imperial) "mph" else "km/h",
            description = "最高速度",
        )
    }
    addPairOrSingles(averageSpeedStat, maxSpeedStat)

    // 平均移动速度/配速：只有和整体平均速度差异明显时才单独展示，避免重复堆数字。
    activity.averageMovingSpeedMps?.takeIf { it > 0 }?.let { movingSpeed ->
        val overall = activity.averageSpeedMps
        if (overall == null || abs(movingSpeed - overall) > 0.05) {
            if (isFootSport) {
                val full = formatPaceOrSpeed(activity.typeKey, movingSpeed, imperial)
                val pieces = full.split(' ', limit = 2)
                singles += DetailStat(
                    icon = Icons.Default.Speed,
                    tint = MetricColors.respiration,
                    value = pieces[0],
                    unit = pieces.getOrNull(1) ?: if (imperial) "/mi" else "/km",
                    description = "移动平均配速",
                )
            } else {
                singles += DetailStat(
                    icon = Icons.Default.Speed,
                    tint = MetricColors.respiration,
                    value = formatDecimal(if (imperial) movingSpeed * 2.236936 else movingSpeed * 3.6, 1),
                    unit = if (imperial) "mph" else "km/h",
                    description = "移动平均速度",
                )
            }
        }
    }

    // 心率类：平均心率 + 最大心率固定成对。
    pairs += DetailStat(
        icon = Icons.Default.FavoriteBorder,
        tint = MetricColors.heart,
        value = activity.averageHeartRate?.let { formatDecimal(it, 0) } ?: "—",
        unit = if (activity.averageHeartRate != null) "bpm" else null,
        description = "平均心率",
    ) to DetailStat(
        icon = Icons.Default.Favorite,
        tint = MetricColors.heart,
        value = activity.maxHeartRate?.let { formatDecimal(it, 0) } ?: "—",
        unit = if (activity.maxHeartRate != null) "bpm" else null,
        description = "最大心率",
    )

    singles += DetailStat(
        icon = Icons.Default.LocalFireDepartment,
        tint = MetricColors.calories,
        value = activity.calories?.let { formatInt(it.roundToInt()) } ?: "—",
        unit = if (activity.calories != null) "千卡" else null,
        description = "热量",
    )
    activity.trainingLoad?.let {
        singles += DetailStat(
            icon = Icons.Default.Bolt,
            tint = MetricColors.intensity,
            value = formatDecimal(it, 0),
            description = "训练负荷",
        )
    }
    activity.minHeartRate?.takeIf { it > 0 }?.let {
        singles += DetailStat(
            icon = Icons.Default.MonitorHeart,
            tint = MetricColors.heart,
            value = formatDecimal(it, 0),
            unit = "bpm",
            description = "最低心率",
        )
    }
    activity.intensityMinutesWeighted?.takeIf { it > 0 }?.let {
        singles += DetailStat(
            icon = Icons.Default.Whatshot,
            tint = MetricColors.intensity,
            value = it.toString(),
            unit = "分钟",
            description = "强度分钟",
        )
    }
    // Garmin 把 RPE 1–10 存成 10–100；展示时换算回 1–10 并标明 / 10。
    activity.directWorkoutRpe?.takeIf { it >= 10 }?.let { raw ->
        val rpeText = if (raw % 10 == 0) (raw / 10).toString() else formatDecimal(raw / 10.0, 1)
        singles += DetailStat(
            icon = Icons.Default.FitnessCenter,
            tint = MetricColors.stress,
            value = rpeText,
            unit = "/ 10",
            description = "自觉用力程度 RPE",
        )
    }
    activity.directWorkoutFeel?.let { feel ->
        singles += DetailStat(
            icon = Icons.Default.Mood,
            tint = MetricColors.hrv,
            value = workoutFeelLabel(feel),
            description = "主观感受",
        )
    }
    activity.waterEstimatedMl?.takeIf { it > 0 }?.let {
        singles += DetailStat(
            icon = Icons.Default.WaterDrop,
            tint = MetricColors.hydration,
            value = formatInt(it.roundToInt()),
            unit = "ml",
            description = "预计饮水",
        )
    }

    // 海拔类：累计爬升 + 累计下降。
    val elevationGainStat = activity.elevationGainMeters?.takeIf { it > 0 }?.let {
        DetailStat(
            icon = Icons.Default.Terrain,
            tint = MetricColors.bodyBattery,
            value = formatInt(it.roundToInt()),
            unit = "米",
            description = "累计爬升",
        )
    }
    val elevationLossStat = activity.elevationLossMeters?.takeIf { it > 0 }?.let {
        DetailStat(
            icon = Icons.Default.Terrain,
            tint = MetricColors.distance,
            value = formatInt(it.roundToInt()),
            unit = "米",
            description = "累计下降",
        )
    }
    addPairOrSingles(elevationGainStat, elevationLossStat)
    val minElevation = activity.minElevationMeters
    val maxElevation = activity.maxElevationMeters
    if (minElevation != null && maxElevation != null) {
        singles += DetailStat(
            icon = Icons.Default.Terrain,
            tint = MetricColors.bodyBattery,
            value = "${formatInt(minElevation.roundToInt())}–${formatInt(maxElevation.roundToInt())}",
            unit = "米",
            description = "海拔范围",
        )
    } else {
        activity.averageElevationMeters?.let {
            singles += DetailStat(
                icon = Icons.Default.Terrain,
                tint = MetricColors.bodyBattery,
                value = formatInt(it.roundToInt()),
                unit = "米",
                description = "平均海拔",
            )
        }
    }

    activity.cadence?.takeIf { it > 0 }?.let {
        val cycling = activity.typeKey.contains("cycl")
        singles += DetailStat(
            icon = Icons.AutoMirrored.Filled.DirectionsRun,
            tint = MetricColors.stress,
            value = formatDecimal(it, 0),
            unit = if (cycling) "rpm" else "步/分",
            description = if (cycling) "平均踏频" else "平均步频",
        )
    }

    // 功率类：平均功率 + 标准化功率。
    val averagePowerStat = activity.averagePowerWatts?.takeIf { it > 0 }?.let {
        DetailStat(
            icon = Icons.Default.Bolt,
            tint = MetricColors.intensity,
            value = formatInt(it.roundToInt()),
            unit = "瓦",
            description = "平均功率",
        )
    }
    val normalizedPowerStat = activity.normalizedPowerWatts?.takeIf { it > 0 }?.let {
        DetailStat(
            icon = Icons.Default.Bolt,
            tint = MetricColors.intensity,
            value = formatInt(it.roundToInt()),
            unit = "瓦",
            description = "标准化功率",
        )
    }
    addPairOrSingles(averagePowerStat, normalizedPowerStat)

    activity.bodyBatteryDelta?.let {
        singles += DetailStat(
            icon = Icons.Default.BatteryChargingFull,
            tint = MetricColors.bodyBattery,
            value = formatSignedInt(it),
            description = "身体电量影响",
        )
    }

    // 每行固定 [单独指标, 配对指标1, 配对指标2]；没有单独指标时第一列留空。
    val result = mutableListOf<DetailStat?>()
    var singleIndex = 0
    for ((first, second) in pairs) {
        result += singles.getOrNull(singleIndex)
        singleIndex += 1
        result += first
        result += second
    }
    while (singleIndex < singles.size) {
        result += singles[singleIndex]
        singleIndex += 1
    }
    return result
}

@Composable
private fun CoreMetricsCard(stats: List<DetailStat?>) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            stats.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { stat ->
                        if (stat != null) {
                            DetailStatView(stat = stat, modifier = Modifier.weight(1f))
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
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
    val spoken = listOfNotNull(stat.description, stat.value, stat.unit).joinToString(" ")
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = stat.icon,
            contentDescription = null,
            tint = stat.tint,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = stat.value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 17.sp,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        if (stat.unit != null) {
            Spacer(Modifier.width(3.dp))
            Text(
                text = stat.unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TrainingEffectCard(activity: ActivityRecord) {
    val aerobic = activity.aerobicTrainingEffect
    val anaerobic = activity.anaerobicTrainingEffect
    val tint = activityColor(activity.typeKey)
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(
            text = "训练效果",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            TrainingEffectGauge(
                title = "有氧",
                value = aerobic,
                description = aerobic?.let {
                    if (activity.trainingEffectLabel != null) {
                        trainingEffectLabel(activity.trainingEffectLabel)
                    } else {
                        trainingEffectScaleLabel(it)
                    }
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
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value?.let { formatDecimal(it, 1) } ?: "—",
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressBar(
            progress = ((value ?: 0.0) / 5.0).toFloat(),
            color = color,
            modifier = Modifier.fillMaxWidth(),
            height = 6.dp,
        )
        Spacer(Modifier.height(6.dp))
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
private fun HeartRateZonesCard(activity: ActivityRecord, config: HeartRateZoneConfig?) {
    val zones = activity.hrZoneSeconds
    val total = zones.sum().takeIf { it > 0.0 } ?: return
    fun zoneRangeLabel(index: Int): String? {
        val floors = config?.zoneFloors.orEmpty()
        val start = floors.getOrNull(index) ?: return null
        val next = floors.getOrNull(index + 1)
        return when {
            next != null && next > start -> "$start–${next - 1}"
            next == null && config?.maxHeartRate != null && config.maxHeartRate > start ->
                "$start–${config.maxHeartRate}"
            else -> "$start+"
        }
    }
    val zoneColors = listOf(
        Color(0xFF32ADE6),
        Color(0xFF34C759),
        Color(0xFFFFCC00),
        Color(0xFFFF9500),
        Color(0xFFFF3B30),
    )
    val zoneNames = listOf("Z1", "Z2", "Z3", "Z4", "Z5")

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(
            text = "心率区间",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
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
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(zoneColors[index]),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = zoneNames[index],
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    zoneRangeLabel(index)?.let { range ->
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = range,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = formatClockDuration(seconds),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = if (seconds > 0.0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.width(56.dp),
                        textAlign = TextAlign.End,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = String.format(Locale.US, "%d%%", (seconds / total * 100).roundToInt()),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(34.dp),
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}

/** Garmin 主观感受：0 / 25 / 50 / 75 / 100 分别对应很弱到很强。 */
private fun workoutFeelLabel(value: Int): String = when {
    value <= 0 -> "很弱"
    value <= 25 -> "较弱"
    value <= 50 -> "一般"
    value <= 75 -> "较强"
    else -> "很强"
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
