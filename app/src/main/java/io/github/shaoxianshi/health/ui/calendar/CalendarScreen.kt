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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.DailyHealth
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.core.model.HrvRecord
import io.github.shaoxianshi.health.core.model.SleepRecord
import io.github.shaoxianshi.health.ui.components.HealthCard
import io.github.shaoxianshi.health.ui.components.PageHeader
import io.github.shaoxianshi.health.ui.components.Pill
import io.github.shaoxianshi.health.ui.components.SectionHeader
import io.github.shaoxianshi.health.ui.components.StatGrid
import io.github.shaoxianshi.health.ui.components.SyncErrorBanner
import io.github.shaoxianshi.health.ui.components.sleepDetailStats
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
import io.github.shaoxianshi.health.ui.theme.hrvStatusLabel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.ceil

private val DeepSleepColor = Color(0xFF4F5BC4)
private val LightSleepColor = Color(0xFF9AA6EE)
private val RemSleepColor = Color(0xFF56C4D6)
private val AwakeSleepColor = Color(0xFFE0AE4A)

// 与 Gallery Android 一致：用固定 epoch 把月份映射成 Pager 页码，
// 这样箭头按钮、左右滑动和「今天」都落在同一套可恢复的页码上。
private val MONTH_EPOCH: YearMonth = YearMonth.of(1900, 1)
private const val MONTH_PAGE_COUNT = 4_800

internal fun monthAtPage(page: Int): YearMonth = MONTH_EPOCH.plusMonths(page.toLong())

internal fun pageOfMonth(month: YearMonth): Int =
    ChronoUnit.MONTHS.between(MONTH_EPOCH, month).toInt()
        .coerceIn(0, MONTH_PAGE_COUNT - 1)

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 136.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                PageHeader(
                    title = "日历",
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
            item(key = "month") {
                MonthGrid(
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
                SelectedDayHeader(date = selected, hrv = hrv)
            }
            when {
                !covered && !hasAny && isSyncing -> {
                    item(key = "loading_month") { LoadingMonthCard() }
                }
                !hasAny -> {
                    item(key = "empty_day") {
                        EmptyDayCard(
                            title = when {
                                selected == today -> "今日暂无数据"
                                !covered -> "尚未同步"
                                else -> "当日无记录"
                            },
                        )
                    }
                }
                else -> {
                    if (daily != null || sleep != null) {
                        item(key = "day_stats") {
                            DayStatsCard(daily = daily, sleep = sleep)
                        }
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
        }
    }
}

@Composable
private fun MonthGrid(
    snapshot: HealthSnapshot,
    today: LocalDate,
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onShowMonth: (YearMonth) -> Unit,
    onGoToToday: () -> Unit,
) {
    val currentMonth = YearMonth.from(today)
    val pagerState = rememberPagerState(
        initialPage = pageOfMonth(visibleMonth),
        pageCount = { pageOfMonth(currentMonth) + 1 },
    )

    // 外部切换月份（箭头 / 回到今天）时让 Pager 平滑跟过去。
    LaunchedEffect(visibleMonth) {
        val target = pageOfMonth(visibleMonth)
        if (pagerState.settledPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    // 滑动翻页真正落定后才通知 ViewModel，拖动不足阈值回弹时不触发加载。
    LaunchedEffect(pagerState.settledPage) {
        val settledMonth = monthAtPage(pagerState.settledPage)
        if (settledMonth != visibleMonth) {
            onShowMonth(settledMonth)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onShowMonth(visibleMonth.minusMonths(1)) },
                enabled = visibleMonth.isAfter(MONTH_EPOCH),
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "上个月",
                    tint = if (visibleMonth.isAfter(MONTH_EPOCH)) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                )
            }
            Text(
                text = formatMonthTitle(visibleMonth),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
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
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                )
            }
            IconButton(onClick = onGoToToday) {
                Icon(
                    imageVector = Icons.Default.Today,
                    contentDescription = "回到今天",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val month = monthAtPage(page)
            MonthPage(
                snapshot = snapshot,
                today = today,
                month = month,
                selectedDate = selectedDate.takeIf { month == visibleMonth },
                onSelectDate = onSelectDate,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonthLegendIcon(Icons.AutoMirrored.Filled.DirectionsWalk, MetricColors.steps, "有运动")
            Spacer(Modifier.width(18.dp))
            MonthLegendIcon(Icons.Default.Bedtime, MetricColors.sleep, "有睡眠")
            Spacer(Modifier.width(18.dp))
            MonthLegendIcon(Icons.Default.BatteryChargingFull, MetricColors.bodyBattery, "有身体电量")
        }
    }
}

@Composable
private fun MonthPage(
    snapshot: HealthSnapshot,
    today: LocalDate,
    month: YearMonth,
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate) -> Unit,
) {
    val firstDay = snapshot.profile?.firstDayOfWeek ?: DayOfWeek.MONDAY
    val weekdays = (0..6).map { offset ->
        DayOfWeek.of(((firstDay.value - 1 + offset) % 7) + 1)
    }
    val firstOfMonth = month.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - firstDay.value + 7) % 7
    val dayCount = month.lengthOfMonth()
    val rowCount = ceil((leadingBlanks + dayCount) / 7.0).toInt()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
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
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (column in 0..6) {
                        val cellIndex = row * 7 + column
                        val dayNumber = cellIndex - leadingBlanks + 1
                        if (dayNumber in 1..dayCount) {
                            val date = month.atDay(dayNumber)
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
    }
}

@Composable
private fun MonthLegendIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    description: String,
) {
    Icon(
        imageVector = icon,
        contentDescription = description,
        tint = tint,
        modifier = Modifier.size(15.dp),
    )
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
    val shape = RoundedCornerShape(10.dp)
    val border = if (isToday && !selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    Surface(
        onClick = onClick,
        enabled = !isFuture,
        modifier = modifier.height(50.dp),
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        border = border,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium,
                ),
                color = when {
                    selected -> Color.White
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
                            .background(if (selected) Color.White.copy(alpha = 0.9f) else color),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDayHeader(
    date: LocalDate,
    hrv: HrvRecord?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatDateWithWeekday(date),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (hrv?.status != null) {
            val tint = MetricColors.hrv
            Pill(
                text = hrvStatusLabel(hrv.status),
                icon = Icons.Default.Timeline,
                containerColor = tint.copy(alpha = 0.14f),
                contentColor = tint,
            )
        }
    }
}

@Composable
private fun LoadingMonthCard() {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "正在加载",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyDayCard(title: String) {
    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 28.dp, horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.EventBusy,
                contentDescription = null,
                tint = MetricColors.neutral,
                modifier = Modifier.size(36.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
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
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            DayIconStat(
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                tint = MetricColors.steps,
                value = formatInt(daily?.steps),
                unit = if (daily?.steps != null) "步" else null,
                modifier = Modifier.weight(1f),
            )
            DayIconStat(
                icon = Icons.Default.Bedtime,
                tint = MetricColors.sleep,
                value = sleep?.totalMinutes?.let { formatMinutesCompact(it) } ?: "—",
                unit = null,
                modifier = Modifier.weight(1.15f),
            )
            DayIconStat(
                icon = Icons.Default.BatteryChargingFull,
                tint = MetricColors.bodyBattery,
                value = daily?.bodyBattery?.latest?.toString() ?: "—",
                unit = if (daily?.bodyBattery?.latest != null) "/100" else null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DayIconStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: String,
    unit: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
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
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Bedtime,
                contentDescription = null,
                tint = MetricColors.sleep,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "睡眠",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (sleep.score != null) {
                Pill(
                    text = sleep.score.toString(),
                    icon = Icons.Default.Star,
                    containerColor = MetricColors.sleep.copy(alpha = 0.14f),
                    contentColor = MetricColors.sleep,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatMinutes(sleep.totalMinutes),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (sleep.start != null && sleep.end != null) {
                Text(
                    text = "${formatTime(sleep.start)} – ${formatTime(sleep.end)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        SleepStageSegments(sleep)
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            StageLegend("深睡", sleep.deepMinutes, DeepSleepColor, Modifier.weight(1f))
            StageLegend("浅睡", sleep.lightMinutes, LightSleepColor, Modifier.weight(1f))
            StageLegend("REM", sleep.remMinutes, RemSleepColor, Modifier.weight(1f))
            StageLegend("清醒", sleep.awakeMinutes, AwakeSleepColor, Modifier.weight(1f))
        }
        val detailStats = sleepDetailStats(sleep)
        if (detailStats.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            StatGrid(items = detailStats, modifier = Modifier.fillMaxWidth())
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
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = activityIcon(activity.typeKey),
                contentDescription = typeLabel,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatClock(activity.start),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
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
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = formatClockDuration(activity.durationSeconds),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun formatTime(time: java.time.LocalDateTime): String =
    String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
