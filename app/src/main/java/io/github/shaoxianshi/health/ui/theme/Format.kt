package io.github.shaoxianshi.health.ui.theme

import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val ZH: Locale = Locale.SIMPLIFIED_CHINESE
private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm", ZH)
private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("M月d日 HH:mm", ZH)

fun formatInt(value: Int?): String = value?.let { NumberFormat.getIntegerInstance(ZH).format(it) } ?: "—"

fun formatDecimal(value: Double?, decimals: Int = 1): String {
    if (value == null || !value.isFinite()) return "—"
    return String.format(Locale.US, "%.${decimals}f", value)
}

fun formatSignedInt(value: Int?): String = when {
    value == null -> "—"
    value > 0 -> "+$value"
    else -> value.toString()
}

fun formatMonthDay(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

fun formatWeekday(date: LocalDate): String =
    date.dayOfWeek.getDisplayName(TextStyle.SHORT, ZH)

fun formatDateWithWeekday(date: LocalDate): String =
    "${formatMonthDay(date)} · ${formatWeekday(date)}"

fun formatMonthTitle(month: java.time.YearMonth): String =
    "${month.year}年${month.monthValue}月"

fun formatClock(time: LocalDateTime): String = time.format(TIME_FORMATTER)

fun formatDateTime(epochMillis: Long?, zone: ZoneId = ZoneId.systemDefault()): String {
    if (epochMillis == null || epochMillis <= 0L) return "—"
    return Instant.ofEpochMilli(epochMillis).atZone(zone).format(DATE_TIME_FORMATTER)
}

fun formatSyncTime(epochMillis: Long?, zone: ZoneId = ZoneId.systemDefault()): String {
    if (epochMillis == null || epochMillis <= 0L) return "尚未同步"
    return Instant.ofEpochMilli(epochMillis).atZone(zone).format(TIME_FORMATTER)
}

/** 把秒格式化为计时器样式：15:32 或 1:02:15。 */
fun formatClockDuration(seconds: Double?): String {
    if (seconds == null || !seconds.isFinite() || seconds < 0) return "—"
    val total = seconds.roundToInt()
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val secs = total % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, secs)
    }
}

/** 总时长概括：11 小时 38 分 / 38 分钟。 */
fun formatHoursMinutes(seconds: Double?): String {
    if (seconds == null || !seconds.isFinite() || seconds <= 0) return "—"
    val totalMinutes = (seconds / 60.0).roundToInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "$hours 小时 $minutes 分"
        hours > 0 -> "$hours 小时"
        else -> "$minutes 分钟"
    }
}

fun formatMinutes(totalMinutes: Int?): String {
    if (totalMinutes == null || totalMinutes < 0) return "—"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "$hours 小时 $minutes 分"
        hours > 0 -> "$hours 小时"
        else -> "$minutes 分钟"
    }
}

fun formatMinutesCompact(totalMinutes: Int?): String {
    if (totalMinutes == null || totalMinutes < 0) return "—"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

fun formatLiters(ml: Int?): String {
    if (ml == null) return "—"
    return String.format(Locale.US, "%.2f L", ml / 1000.0)
}

fun distanceValue(meters: Double?, imperial: Boolean): Double? {
    if (meters == null || !meters.isFinite()) return null
    return if (imperial) meters / 1609.344 else meters / 1000.0
}

fun distanceUnit(imperial: Boolean): String = if (imperial) "英里" else "公里"

fun formatDistance(meters: Double?, imperial: Boolean, decimals: Int = 2): String {
    val value = distanceValue(meters, imperial) ?: return "—"
    return "${formatDecimal(value, decimals)} ${distanceUnit(imperial)}"
}

fun formatSpeedKmh(metersPerSecond: Double?, imperial: Boolean): String {
    if (metersPerSecond == null || !metersPerSecond.isFinite()) return "—"
    return if (imperial) {
        "${formatDecimal(metersPerSecond * 2.236936, 1)} mph"
    } else {
        "${formatDecimal(metersPerSecond * 3.6, 1)} km/h"
    }
}

/** 跑步/步行显示配速，其余运动显示平均速度。 */
fun formatPaceOrSpeed(
    typeKey: String,
    averageSpeedMps: Double?,
    imperial: Boolean,
): String {
    if (averageSpeedMps == null || !averageSpeedMps.isFinite() || averageSpeedMps <= 0.0) return "—"
    val isFootSport = typeKey in setOf(
        "running", "trail_running", "treadmill_running", "track_running",
        "walking", "hiking", "generic",
    )
    if (!isFootSport) return formatSpeedKmh(averageSpeedMps, imperial)
    val secondsPerUnit = if (imperial) 1609.344 / averageSpeedMps else 1000.0 / averageSpeedMps
    val minutes = (secondsPerUnit / 60.0).toInt()
    val seconds = (secondsPerUnit - minutes * 60).roundToInt().coerceIn(0, 59)
    val unit = if (imperial) "mi" else "km"
    return String.format(Locale.US, "%d'%02d\"/%s", minutes, seconds, unit)
}

fun sleepScoreLabel(score: Int?, qualifier: String?): String {
    qualifier?.uppercase()?.let { key ->
        when (key) {
            "EXCELLENT" -> return "优秀"
            "GOOD" -> return "良好"
            "FAIR" -> return "一般"
            "POOR" -> return "较差"
        }
    }
    return when {
        score == null -> "—"
        score >= 80 -> "良好"
        score >= 60 -> "一般"
        else -> "偏低"
    }
}

fun stressLabel(average: Int?): String = when {
    average == null -> "—"
    average < 26 -> "放松"
    average <= 50 -> "适中"
    average <= 75 -> "偏高"
    else -> "很高"
}

fun hrvStatusLabel(status: String?): String = when (status?.uppercase()) {
    "BALANCED" -> "均衡"
    "UNBALANCED" -> "失衡"
    "LOW" -> "偏低"
    "POOR" -> "较差"
    else -> "暂无"
}

fun hrvStatusTone(status: String?): StatusTone = when (status?.uppercase()) {
    "BALANCED" -> StatusTone.Good
    "UNBALANCED" -> StatusTone.Warn
    "LOW", "POOR" -> StatusTone.Bad
    else -> StatusTone.Neutral
}

enum class StatusTone { Good, Warn, Bad, Neutral }

fun trainingEffectLabel(label: String?): String = when (label?.uppercase()) {
    "RECOVERY" -> "恢复"
    "BASE" -> "基础"
    "TEMPO" -> "节奏"
    "THRESHOLD" -> "阈值"
    "VO2MAX" -> "最大摄氧量"
    "ANAEROBIC_CAPACITY" -> "无氧耐力"
    "MAINTAINING" -> "保持"
    "OVERREACHING" -> "过度负荷"
    null -> "训练效果"
    else -> label
}

fun activityTypeLabel(typeKey: String): String = when (typeKey) {
    "running" -> "跑步"
    "trail_running" -> "越野跑"
    "treadmill_running" -> "跑步机"
    "track_running" -> "田径场跑步"
    "cycling" -> "骑行"
    "indoor_cycling" -> "室内骑行"
    "road_biking" -> "公路骑行"
    "mountain_biking" -> "山地骑行"
    "gravel_cycling" -> "砾石路骑行"
    "walking" -> "步行"
    "hiking" -> "徒步"
    "strength_training" -> "力量训练"
    "indoor_cardio" -> "室内有氧"
    "elliptical" -> "椭圆机"
    "swimming" -> "游泳"
    "open_water_swimming" -> "公开水域游泳"
    "lap_swimming" -> "泳池游泳"
    "yoga" -> "瑜伽"
    "pilates" -> "普拉提"
    "hiit" -> "高强度间歇"
    "rowing" -> "划船"
    "skiing" -> "滑雪"
    "snowboarding" -> "单板滑雪"
    else -> "运动"
}

enum class SportGroup { All, Run, Cycle, Walk, Strength, Other }

fun sportGroup(typeKey: String): SportGroup = when (typeKey) {
    "running", "trail_running", "treadmill_running", "track_running" -> SportGroup.Run
    "cycling", "indoor_cycling", "road_biking", "mountain_biking", "gravel_cycling" -> SportGroup.Cycle
    "walking", "hiking" -> SportGroup.Walk
    "strength_training", "indoor_cardio", "elliptical", "hiit" -> SportGroup.Strength
    else -> SportGroup.Other
}

fun sportGroupLabel(group: SportGroup): String = when (group) {
    SportGroup.All -> "全部"
    SportGroup.Run -> "跑步"
    SportGroup.Cycle -> "骑行"
    SportGroup.Walk -> "步行"
    SportGroup.Strength -> "力量"
    SportGroup.Other -> "其他"
}

fun weekdayShort(day: DayOfWeek?): String =
    (day ?: DayOfWeek.MONDAY).getDisplayName(TextStyle.SHORT, ZH)
