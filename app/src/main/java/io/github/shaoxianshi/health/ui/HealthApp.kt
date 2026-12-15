package io.github.shaoxianshi.health.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shaoxianshi.health.ui.calendar.CalendarScreen
import io.github.shaoxianshi.health.ui.components.IconBadge
import io.github.shaoxianshi.health.ui.components.LoadingScreen
import io.github.shaoxianshi.health.ui.health.HealthScreen
import io.github.shaoxianshi.health.ui.metric.MetricDetailScreen
import io.github.shaoxianshi.health.ui.onboarding.OnboardingScreen
import io.github.shaoxianshi.health.ui.settings.SettingsScreen
import io.github.shaoxianshi.health.ui.sports.ActivityDetailScreen
import io.github.shaoxianshi.health.ui.sports.SportsScreen
import io.github.shaoxianshi.health.ui.theme.HealthTheme
import io.github.shaoxianshi.health.ui.theme.MetricColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun HealthApp(viewModel: HealthViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAppForeground()
    }

    HealthTheme(dynamicColor = state.dynamicColor) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            when (state.stage) {
                AppStage.Onboarding -> {
                    BackHandler(enabled = state.onboardingCanDismiss) {
                        viewModel.cancelOnboarding()
                    }
                    OnboardingScreen(
                        state = state,
                        onConnect = viewModel::connect,
                        onDismiss = viewModel::cancelOnboarding,
                    )
                }

                AppStage.Loading -> LoadingScreen()

                AppStage.FatalError -> FatalErrorScreen(
                    message = state.fatalError ?: "同步失败，请稍后重试。",
                    onRetry = viewModel::retryFatal,
                    onReplaceKey = viewModel::startReplaceKey,
                )

                AppStage.Ready -> {
                    val snapshot = state.snapshot
                    if (snapshot == null || snapshot.profile == null) {
                        LoadingScreen()
                    } else {
                        ReadyContent(state = state, viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadyContent(state: HealthUiState, viewModel: HealthViewModel) {
    val snapshot = state.snapshot ?: return
    val today = LocalDate.now(snapshot.profile?.zoneId ?: ZoneId.systemDefault())
    val selectedTab = state.selectedTab
    val maskedKey = remember(state.showSettings, snapshot.syncedAtMillis) { viewModel.maskedApiKey() }
    val tokenExpiry = remember(state.showSettings, snapshot.syncedAtMillis) { viewModel.tokenExpiresAtMillis() }

    Box(modifier = Modifier.fillMaxSize()) {
        when (selectedTab) {
            MainTab.Health -> HealthScreen(
                snapshot = snapshot,
                today = today,
                isSyncing = state.isSyncing,
                syncError = state.syncError,
                onRefresh = viewModel::refresh,
                onRetry = viewModel::retryLastSync,
                onOpenSettings = viewModel::openSettings,
                onOpenMetric = viewModel::openMetric,
                onOpenActivity = viewModel::openActivity,
            )

            MainTab.Sports -> SportsScreen(
                snapshot = snapshot,
                today = today,
                isSyncing = state.isSyncing,
                syncError = state.syncError,
                onRefresh = viewModel::refresh,
                onRetry = viewModel::retryLastSync,
                onOpenSettings = viewModel::openSettings,
                onOpenActivity = viewModel::openActivity,
            )

            MainTab.Calendar -> CalendarScreen(
                snapshot = snapshot,
                today = today,
                visibleMonth = state.visibleMonth ?: YearMonth.from(state.selectedDate ?: today),
                selectedDate = state.selectedDate ?: today,
                isSyncing = state.isSyncing,
                syncError = state.syncError,
                onRefresh = viewModel::refresh,
                onRetry = viewModel::retryLastSync,
                onOpenSettings = viewModel::openSettings,
                onSelectDate = viewModel::selectDate,
                onShowMonth = viewModel::showMonth,
                onGoToToday = viewModel::goToToday,
                onOpenActivity = viewModel::openActivity,
            )
        }

        HealthBottomBar(
            selectedTab = selectedTab,
            onSelectTab = viewModel::selectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // 全屏覆盖层按固定优先级绘制在主界面之上：设置 > 指标趋势 > 运动详情。
        when {
            state.showSettings -> {
                BackHandler { viewModel.closeSettings() }
                SettingsScreen(
                    snapshot = snapshot,
                    maskedKey = maskedKey,
                    tokenExpiresAtMillis = tokenExpiry,
                    isSyncing = state.isSyncing,
                    syncError = state.syncError,
                    dynamicColor = state.dynamicColor,
                    onClose = viewModel::closeSettings,
                    onSyncNow = viewModel::refresh,
                    onRetry = viewModel::retryLastSync,
                    onReplaceKey = viewModel::startReplaceKey,
                    onDisconnect = viewModel::disconnect,
                    onToggleDynamicColor = viewModel::setDynamicColor,
                )
            }

            state.openMetric != null -> {
                BackHandler { viewModel.closeMetric() }
                MetricDetailScreen(
                    snapshot = snapshot,
                    today = today,
                    kind = state.openMetric,
                    onBack = viewModel::closeMetric,
                )
            }

            state.openActivityId != null -> {
                val activity = snapshot.activity(state.openActivityId)
                if (activity == null) {
                    LaunchedEffect(state.openActivityId) { viewModel.closeActivity() }
                } else {
                    BackHandler { viewModel.closeActivity() }
                    ActivityDetailScreen(
                        activity = activity,
                        imperial = snapshot.profile?.usesImperialUnits ?: false,
                        onBack = viewModel::closeActivity,
                    )
                }
            }
        }
    }
}

@Composable
private fun FatalErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onReplaceKey: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconBadge(
            icon = Icons.Default.CloudOff,
            tint = MetricColors.neutral,
            size = 64.dp,
            iconSize = 32.dp,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "无法加载健康数据",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(17.dp),
        ) {
            Text("重试同步", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onReplaceKey,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(17.dp),
        ) {
            Text("更换 API Key")
        }
    }
}

@Composable
private fun HealthBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
            shadowElevation = 10.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MainTab.entries.forEach { tab ->
                    BottomBarItem(
                        tab = tab,
                        selected = tab == selectedTab,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        label = "bottomBarContainer",
    )
    val content by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "bottomBarContent",
    )
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(container)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tabIcon(tab),
            contentDescription = tabLabel(tab),
            tint = content,
            modifier = Modifier.size(21.dp),
        )
        if (selected) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = tabLabel(tab),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = content,
                maxLines = 1,
            )
        }
    }
}

private fun tabLabel(tab: MainTab): String = when (tab) {
    MainTab.Health -> "健康"
    MainTab.Sports -> "运动"
    MainTab.Calendar -> "日历"
}

private fun tabIcon(tab: MainTab): ImageVector = when (tab) {
    MainTab.Health -> Icons.Default.MonitorHeart
    MainTab.Sports -> Icons.AutoMirrored.Filled.DirectionsRun
    MainTab.Calendar -> Icons.Default.CalendarMonth
}
