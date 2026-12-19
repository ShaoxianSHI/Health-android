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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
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
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt

private data class MetricCell(
    val icon: ImageVector,
    val label: String,
    val value: String,
    val unit: String? = null,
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
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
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

            val dataCells = buildDataCells(activity, imperial)
            if (dataCells.isNotEmpty()) {
                MetricSectionCard(title = "运动数据", cells = dataCells)
            }

            val trainingCells = buildTrainingCells(activity)
            val hasTrainingEffect = activity.aerobicTrainingEffect != null ||
                activity.anaerobicTrainingEffect != null
            if (hasTrainingEffect || trainingCells.isNotEmpty()) {
                TrainingAndFeelingCard(
                    activity = activity,
                    cells = trainingCells,
                    hasTrainingEffect = hasTrainingEffect,
                )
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
                                imageVector = Icons.Rounded.Map,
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
                                icon = Icons.Rounded.Star,
                                containerColor = MetricColors.intensity.copy(alpha = 0.14f),
                                contentColor = MetricColors.intensity,
                            )
                        }
                        if (activity.isPr) {
                            Pill(
                                text = "个人纪录",
                                icon = Icons.Rounded.EmojiEvents,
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
                    imageVector = Icons.Rounded.Place,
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
                    imageVector = Icons.Rounded.Notes,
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

private fun buildDataCells(activity: ActivityRecord, imperial: Boolean): List<MetricCell> = buildList {
    val isFootSport = activity.typeKey in setOf(
        "running", "trail_running", "treadmill_running", "track_running",
        "walking", "hiking", "generic",
    )

    if (activity.distanceMeters != null && activity.distanceMeters > 1.0) {
        add(
            MetricCell(
                icon = Icons.Rounded.Route,
                label = "距离",
                value = formatDecimal(distanceValue(activity.distanceMeters, imperial), 2),
                unit = distanceUnit(imperial),
            ),
        )
    }
    add(
        MetricCell(
            icon = Icons.Rounded.Timer,
            label = "用时",
            value = formatClockDuration(activity.durationSeconds),
        ),
    )
    val moving = activity.movingSeconds?.takeIf { it > 0 }?.takeIf {
        activity.durationSeconds != null && kotlin.math.abs(it - activity.durationSeconds) > 30
    }
    if (moving != null) {
        add(
            MetricCell(
                icon = Icons.Rounded.HourglassBottom,
                label = "移动用时",
                value = formatClockDuration(moving),
            ),
        )
    }
    val elapsed = activity.elapsedSeconds?.takeIf { it > 0 }?.takeIf {
        val duration = activity.durationSeconds
        duration == null || kotlin.math.abs(it - duration) > 30
    }
    if (elapsed != null) {
        add(
            MetricCell(
                icon = Icons.Rounded.Schedule,
                label = "总经过时间",
                value = formatClockDuration(elapsed),
            ),
        )
    }

    val avgSpeed = activity.averageSpeedMps?.takeIf { it > 0 }
    if (avgSpeed != null) {
        val (value, unit) = speedValue(activity.typeKey, avgSpeed, imperial, isFootSport)
        add(
            MetricCell(
                icon = Icons.Rounded.Speed,
                label = if (isFootSport) "平均配速" else "平均速度",
                value = value,
                unit = unit,
            ),
        )
    }
    val maxSpeed = activity.maxSpeedMps?.takeIf { it > 0 }
    if (maxSpeed != null) {
        val (value, unit) = speedValue(activity.typeKey, maxSpeed, imperial, isFootSport)
        add(
            MetricCell(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                label = if (isFootSport) "最高配速" else "最高速度",
                value = value,
                unit = unit,
            ),
        )
    }

    activity.averageHeartRate?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.MonitorHeart,
                label = "平均心率",
                value = formatDecimal(it, 0),
                unit = "bpm",
            ),
        )
    }
    activity.maxHeartRate?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.Favorite,
                label = "最高心率",
                value = formatDecimal(it, 0),
                unit = "bpm",
            ),
        )
    }
    activity.minHeartRate?.takeIf { it > 0 }?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.FavoriteBorder,
                label = "最低心率",
                value = formatDecimal(it, 0),
                unit = "bpm",
            ),
        )
    }

    activity.elevationGainMeters?.takeIf { it > 0 }?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.Terrain,
                label = "累计爬升",
                value = formatInt(it.roundToInt()),
                unit = "米",
            ),
        )
    }
    activity.elevationLossMeters?.takeIf { it > 0 }?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.Terrain,
                label = "累计下降",
                value = formatInt(it.roundToInt()),
                unit = "米",
            ),
        )
    }
    val minElevation = activity.minElevationMeters
    val maxElevation = activity.maxElevationMeters
    if (minElevation != null && maxElevation != null) {
        add(
            MetricCell(
                icon = Icons.Rounded.Terrain,
                label = "海拔范围",
                value = "${formatInt(minElevation.roundToInt())}–${formatInt(maxElevation.roundToInt())}",
                unit = "米",
            ),
        )
    } else {
        activity.averageElevationMeters?.let {
            add(
                MetricCell(
                    icon = Icons.Rounded.Terrain,
                    label = "平均海拔",
                    value = formatInt(it.roundToInt()),
                    unit = "米",
                ),
            )
        }
    }

    activity.cadence?.takeIf { it > 0 }?.let {
        val cycling = activity.typeKey.contains("cycl")
        add(
            MetricCell(
                icon = Icons.Rounded.Autorenew,
                label = if (cycling) "平均踏频" else "平均步频",
                value = formatDecimal(it, 0),
                unit = if (cycling) "rpm" else "步/分",
            ),
        )
    }
    activity.averagePowerWatts?.takeIf { it > 0 }?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.ElectricBolt,
                label = "平均功率",
                value = formatInt(it.roundToInt()),
                unit = "瓦",
            ),
        )
    }
    activity.normalizedPowerWatts?.takeIf { it > 0 }?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.ElectricBolt,
                label = "标准化功率",
                value = formatInt(it.roundToInt()),
                unit = "瓦",
            ),
        )
    }
    activity.waterEstimatedMl?.takeIf { it > 0 }?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.WaterDrop,
                label = "预计饮水",
                value = formatInt(it.roundToInt()),
                unit = "ml",
            ),
        )
    }
}

private fun buildTrainingCells(activity: ActivityRecord): List<MetricCell> = buildList {
    activity.calories?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.LocalFireDepartment,
                label = "热量",
                value = formatInt(it.roundToInt()),
                unit = "千卡",
            ),
        )
    }
    activity.trainingLoad?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.Bolt,
                label = "训练负荷",
                value = formatDecimal(it, 0),
            ),
        )
    }
    activity.intensityMinutesWeighted?.takeIf { it > 0 }?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.DirectionsRun,
                label = "强度分钟",
                value = it.toString(),
                unit = "分钟",
            ),
        )
    }
    activity.bodyBatteryDelta?.let {
        add(
            MetricCell(
                icon = Icons.Rounded.BatteryChargingFull,
                label = "身体电量影响",
                value = formatSignedInt(it),
            ),
        )
    }
    // Garmin 把 RPE 1–10 存成 10–100；展示时换算回 1–10 并标明 / 10。
    activity.directWorkoutRpe?.takeIf { it >= 10 }?.let { raw ->
        val rpeText = if (raw % 10 == 0) (raw / 10).toString() else formatDecimal(raw / 10.0, 1)
        add(
            MetricCell(
                icon = Icons.Rounded.FitnessCenter,
                label = "用力程度 RPE",
                value = rpeText,
                unit = "/ 10",
            ),
        )
    }
    activity.directWorkoutFeel?.let { feel ->
        add(
            MetricCell(
                icon = Icons.Rounded.Mood,
                label = "主观感受",
                value = workoutFeelLabel(feel),
            ),
        )
    }
}

/** 把速度格式化为（数值, 单位）；跑步/步行显示配速，其余显示速度。 */
private fun speedValue(
    typeKey: String,
    speedMps: Double,
    imperial: Boolean,
    isFootSport: Boolean,
): Pair<String, String> {
    if (isFootSport) {
        val full = formatPaceOrSpeed(typeKey, speedMps, imperial)
        val pieces = full.split(' ', limit = 2)
        return pieces[0] to (pieces.getOrNull(1) ?: if (imperial) "/mi" else "/km")
    }
    val value = formatDecimal(if (imperial) speedMps * 2.236936 else speedMps * 3.6, 1)
    return value to if (imperial) "mph" else "km/h"
}

@Composable
private fun MetricSectionCard(title: String, cells: List<MetricCell>) {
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
        MetricGrid(cells = cells)
    }
}

@Composable
private fun TrainingAndFeelingCard(
    activity: ActivityRecord,
    cells: List<MetricCell>,
    hasTrainingEffect: Boolean,
) {
    val tint = activityColor(activity.typeKey)
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(
            text = "训练与感受",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (hasTrainingEffect) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                TrainingEffectGauge(
                    title = "有氧",
                    value = activity.aerobicTrainingEffect,
                    description = activity.aerobicTrainingEffect?.let {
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
                    value = activity.anaerobicTrainingEffect,
                    description = activity.anaerobicTrainingEffect?.let { trainingEffectScaleLabel(it) } ?: "暂无数据",
                    color = MetricColors.heart,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (cells.isNotEmpty()) {
            if (hasTrainingEffect) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Spacer(Modifier.height(14.dp))
            MetricGrid(cells = cells)
        }
    }
}

/**
 * 统一的活动指标单元格：同一套 Rounded 图标、统一 16dp 尺寸与中性色，
 * 上方是「图标 + 指标名」，下方是数值与单位，避免只靠图标猜含义。
 */
@Composable
private fun MetricGrid(cells: List<MetricCell>) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        cells.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { cell ->
                    MetricCellView(cell = cell, modifier = Modifier.weight(1f))
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MetricCellView(cell: MetricCell, modifier: Modifier = Modifier) {
    val spoken = listOfNotNull(cell.label, cell.value, cell.unit).joinToString(" ")
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = cell.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = cell.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = cell.value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            if (cell.unit != null) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = cell.unit,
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
