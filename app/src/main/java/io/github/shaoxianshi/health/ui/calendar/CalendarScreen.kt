package io.github.shaoxianshi.health.ui.calendar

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.components.IconBadge
import io.github.shaoxianshi.health.ui.components.LinearProgressBar
import io.github.shaoxianshi.health.ui.components.PageHeader
import io.github.shaoxianshi.health.ui.components.Pill
import io.github.shaoxianshi.health.ui.components.SectionHeader
import io.github.shaoxianshi.health.ui.components.SyncErrorBanner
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
import io.github.shaoxianshi.health.ui.theme.formatMinutes
import io.github.shaoxianshi.health.ui.theme.formatMinutesCompact
import io.github.shaoxianshi.health.ui.theme.formatMonthTitle
import io.github.shaoxianshi.health.ui.theme.formatSyncTime
import io.github.shaoxianshi.health.ui.theme.hrvStatusLabel
import io.github.shaoxianshi.health.ui.theme.sleepScoreLabel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil

private val DeepSleepColor = Color(0xFF4F5BC4)
private val LightSleepColor = Color(0xFF9AA6EE)
private val RemSleepColor = Color(0xFF56C4D6)
private val AwakeSleepColor = Color(0xFFE0AE4A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    snapshot: HealthSnapshot,
    today: LocalDate,
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    isSyncing: Boolean,
    syncError: String?,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onShowMonth: (YearMonth) -> Unit,
    onGoToToday: () -> Unit,
    onOpenActivity: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = snapshot.profile?.zoneId ?: ZoneId.systemDefault()
    val imperial = snapshot.profile?.usesImperialUnits ?: false
    val selected = selectedDate.takeIf { YearMonth.from(it) == visibleMonth } ?: today
    val daily = snapshot.dailyOn(selected)
    val sleep = snapshot.sleepOn(selected)
    val hrv = snapshot.hrvOn(selected)
    val activities = snapshot.activitiesOn(selected)
    val covered = snapshot.covers(selected, selected)
    val hasAny = daily != null || sleep != null || activities.isNotEmpty() || hrv != null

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
                    title = "日历",
                    subtitle = "${formatMonthTitle(visibleMonth)} · ${
                        if (isSyncing) "正在同步…" else "更新于 ${formatSyncTime(snapshot.syncedAtMillis, zone)}"
                    }",
                    onOpenSettings = onOpenSettings,
                )
            }
            if (syncError != null) {
                item(key = "sync_error") {
                    SyncErrorBanner(message = syncError, onRetry = onRetry)
                }
            }
            item(key = "month") {
                MonthCard(
                    snapshot = snapshot,
                    today = today,
                    visibleMonth = visibleMonth,
                    selectedDate = selected,
                    onSelectDate = onSelectDate,
                    onShowMonth = onShowMonth,
                    onGoToToday = onGoToToday,
                )
            }
            item(key = "selected_header") {
                SelectedDayHeader(
                    date = selected,
                    today = today,
                    hrv = hrv,
                )
            }
            when {
                !covered && !hasAny && isSyncing -> {
                    item(key = "loading_month") {
                        LoadingMonthCard()
                    }
                }
                !hasAny -> {
                    item(key = "empty_day") {
                        EmptyDayCard(
                            isToday = selected == today,
                            covered = covered,
                        )
                    }
                }
                else -> {
                    item(key = "day_stats") {
                        DayStatsCard(daily = daily, sleep = sleep)
                    }
                    if (sleep != null) {
                        item(key = "day_sleep") {
                            DaySleepCard(sleep = sleep)
                        }
                    }
                    if (activities.isNotEmpty()) {
                        item(key = "day_activities_header") {
                            SectionHeader(
                                title = "当天运动",
                                modifier = Modifier.padding(top = 2.dp),
                                trailing = {
                                    Text(
                                        text = "${activities.size} 次",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                            )
                        }
                        activities.forEach { activity ->
                            item(key = "day_activity_${activity.id}") {
                                CalendarActivityRow(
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
                    text = "按月查看每日健康与运动 · 点选日期查看当天记录",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MonthCard(
    snapshot: HealthSnapshot,
    today: LocalDate,
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onShowMonth: (YearMonth) -> Unit,
    onGoToToday: () -> Unit,
) {
    val firstDay = snapshot.profile?.firstDayOfWeek ?: DayOfWeek.MONDAY
    val weekdays = (0..6).map { offset ->
        DayOfWeek.of(((firstDay.value - 1 + offset) % 7) + 1)
    }
    val firstOfMonth = visibleMonth.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - firstDay.value + 7) % 7
    val dayCount = visibleMonth.lengthOfMonth()
    val rowCount = ceil((leadingBlanks + dayCount) / 7.0).toInt()
    val currentMonth = YearMonth.from(today)

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onShowMonth(visibleMonth.minusMonths(1)) }) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "上个月",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = formatMonthTitle(visibleMonth),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { onShowMonth(visibleMonth.plusMonths(1)) },
                enabled = visibleMonth.isBefore(currentMonth),
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "下个月",
                    tint = if (visibleMonth.isBefore(currentMonth)) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                    },
                )
            }
            TextButton(
                onClick = onGoToToday,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "今天",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, Locale.SIMPLIFIED_CHINESE).takeLast(1),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (row in 0 until rowCount) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (column in 0..6) {
                        val cellIndex = row * 7 + column
                        val dayNumber = cellIndex - leadingBlanks + 1
                        if (dayNumber in 1..dayCount) {
                            val date = visibleMonth.atDay(dayNumber)
                            val daily = snapshot.dailyOn(date)
                            val sleep = snapshot.sleepOn(date)
                            val hrv = snapshot.hrvOn(date)
                            val activities = snapshot.activitiesOn(date)
                            val dots = buildList {
                                if (activities.isNotEmpty()) add(MetricColors.steps)
                                if (sleep != null) add(MetricColors.sleep)
                                if (daily?.bodyBattery?.latest != null) add(MetricColors.bodyBattery)
                                if (isEmpty() && (daily != null || hrv != null)) add(MetricColors.neutral)
                            }.take(3)
                            DayCell(
                                date = date,
                                today = today,
                                selected = date == selectedDate,
                                dots = dots,
                                onClick = { onSelectDate(date) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(color = MetricColors.steps, label = "运动")
            Spacer(Modifier.width(14.dp))
            LegendDot(color = MetricColors.sleep, label = "睡眠")
            Spacer(Modifier.width(14.dp))
            LegendDot(color = MetricColors.bodyBattery, label = "身体电量")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    today: LocalDate,
    selected: Boolean,
    dots: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFuture = date.isAfter(today)
    val isToday = date == today
    val shape = RoundedCornerShape(16.dp)
    val border = if (isToday && !selected) {
        BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }
    Surface(
        onClick = onClick,
        enabled = !isFuture,
        modifier = modifier
            .height(52.dp)
            .padding(horizontal = 2.dp),
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = border,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                    isFuture -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)
                    isToday -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.height(5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dots.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDayHeader(
    date: LocalDate,
    today: LocalDate,
    hrv: HrvRecord?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatDateWithWeekday(date),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = when (date) {
                    today -> "今天"
                    today.minusDays(1) -> "昨天"
                    else -> "${date.year} 年"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (hrv?.status != null) {
            val label = hrvStatusLabel(hrv.status)
            val tint = when (hrv.status.uppercase()) {
                "BALANCED" -> MetricColors.bodyBattery
                "UNBALANCED" -> MetricColors.intensity
                else -> MetricColors.heart
            }
            Pill(
                text = "HRV $label",
                containerColor = tint.copy(alpha = 0.15f),
                contentColor = tint,
            )
        }
    }
}

@Composable
private fun LoadingMonthCard() {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "正在加载这个月的数据…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyDayCard(isToday: Boolean, covered: Boolean) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBadge(
                icon = Icons.Default.EventBusy,
                tint = MetricColors.neutral,
                size = 48.dp,
                iconSize = 24.dp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "这一天还没有健康数据",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    isToday -> "今天的数据可能还没同步，下拉刷新试试。"
                    !covered -> "这个月的数据尚未同步，请检查网络后重试。"
                    else -> "可能是没有佩戴设备，或者当天没有记录。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DayStatsCard(daily: DailyHealth?, sleep: SleepRecord?) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            CalendarStat(
                label = "步数",
                value = formatInt(daily?.steps),
                unit = if (daily?.steps != null) "步" else null,
                modifier = Modifier.weight(1f),
            )
            CalendarStat(
                label = "睡眠",
                value = sleep?.totalMinutes?.let { formatMinutesCompact(it) } ?: "—",
                unit = null,
                modifier = Modifier.weight(1.15f),
            )
            CalendarStat(
                label = "身体电量",
                value = daily?.bodyBattery?.latest?.toString() ?: "—",
                unit = if (daily?.bodyBattery?.latest != null) "/100" else null,
                modifier = Modifier.weight(1f),
            )
        }
        val goal = daily?.stepGoal
        val steps = daily?.steps
        if (steps != null && goal != null && goal > 0) {
            Spacer(Modifier.height(14.dp))
            LinearProgressBar(
                progress = steps.toFloat() / goal,
                color = MetricColors.steps,
                height = 4.dp,
            )
        }
    }
}

@Composable
private fun CalendarStat(
    label: String,
    value: String,
    unit: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            if (unit != null) {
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
private fun DaySleepCard(sleep: SleepRecord) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = Icons.Default.Bedtime,
                tint = MetricColors.sleep,
                size = 34.dp,
                iconSize = 19.dp,
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = "睡眠",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (sleep.score != null) {
                Pill(
                    text = "评分 ${sleep.score} · ${sleepScoreLabel(sleep.score, sleep.scoreQualifier)}",
                    containerColor = MetricColors.sleep.copy(alpha = 0.15f),
                    contentColor = MetricColors.sleep,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatMinutes(sleep.totalMinutes),
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
            )
            if (sleep.start != null && sleep.end != null) {
                Text(
                    text = "${formatTime(sleep.start)} – ${formatTime(sleep.end)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        SleepStageSegments(sleep)
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StageLegend("深睡", sleep.deepMinutes, DeepSleepColor, Modifier.weight(1f))
            StageLegend("浅睡", sleep.lightMinutes, LightSleepColor, Modifier.weight(1f))
            StageLegend("REM", sleep.remMinutes, RemSleepColor, Modifier.weight(1f))
            StageLegend("清醒", sleep.awakeMinutes, AwakeSleepColor, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SleepStageSegments(sleep: SleepRecord) {
    val segments = buildList {
        val deep = sleep.stageFraction(sleep.deepMinutes)
        val light = sleep.stageFraction(sleep.lightMinutes)
        val rem = sleep.stageFraction(sleep.remMinutes)
        val awake = sleep.stageFraction(sleep.awakeMinutes)
        if (deep > 0f) add(deep to DeepSleepColor)
        if (light > 0f) add(light to LightSleepColor)
        if (rem > 0f) add(rem to RemSleepColor)
        if (awake > 0f) add(awake to AwakeSleepColor)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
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
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun CalendarActivityRow(
    activity: ActivityRecord,
    imperial: Boolean,
    onClick: () -> Unit,
) {
    val tint = activityColor(activity.typeKey)
    val typeLabel = activityTypeLabel(activity.typeKey)
    val title = activity.name.takeIf { it.isNotBlank() && it != typeLabel } ?: typeLabel
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = activityIcon(activity.typeKey),
                tint = tint,
                size = 40.dp,
                iconSize = 22.dp,
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (title == typeLabel) {
                        formatClock(activity.start)
                    } else {
                        "${formatClock(activity.start)} · $typeLabel"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (activity.distanceMeters != null && activity.distanceMeters > 1.0) {
                        formatDistance(activity.distanceMeters, imperial)
                    } else {
                        activity.calories?.let { "${formatDecimal(it, 0)} 千卡" } ?: "—"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = formatClockDuration(activity.durationSeconds),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun formatTime(time: java.time.LocalDateTime): String =
    String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
