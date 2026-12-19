package io.github.shaoxianshi.health.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.shaoxianshi.health.AppContainer
import io.github.shaoxianshi.health.core.data.GarminNotConnectedException
import io.github.shaoxianshi.health.core.data.HealthRepository
import io.github.shaoxianshi.health.core.data.SessionExpiredException
import io.github.shaoxianshi.health.core.data.garmin.GarminApiException
import io.github.shaoxianshi.health.core.model.DateRange
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

enum class AppStage { Loading, Onboarding, Ready, FatalError }

enum class MainTab { Health, Sports, Calendar }

enum class MetricKind { Steps, Sleep, RestingHeartRate, Stress, BodyBattery, Respiration, Hydration, Intensity, SpO2, Hrv }

data class HealthUiState(
    val stage: AppStage = AppStage.Loading,
    val snapshot: HealthSnapshot? = null,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val onboardingConnecting: Boolean = false,
    val onboardingError: String? = null,
    val onboardingCanDismiss: Boolean = false,
    val onboardingNotice: String? = null,
    val selectedTab: MainTab = MainTab.Health,
    val selectedDate: LocalDate? = null,
    val visibleMonth: YearMonth? = null,
    val openActivityId: Long? = null,
    val openMetric: MetricKind? = null,
    val showSettings: Boolean = false,
    val fatalError: String? = null,
)

class HealthViewModel(
    private val repository: HealthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HealthUiState())
    val state: StateFlow<HealthUiState> = _state.asStateFlow()

    private val syncMutex = Mutex()
    private val pendingHeartRateDates = mutableSetOf<LocalDate>()
    private val pendingHrvDates = mutableSetOf<LocalDate>()
    private val pendingBodyBatteryDates = mutableSetOf<LocalDate>()
    private val pendingTrackActivityIds = mutableSetOf<Long>()
    private val pendingDetailActivityIds = mutableSetOf<Long>()
    private var lastRequestedRange: DateRange? = null

    init {
        viewModelScope.launch { bootstrap() }
    }

    private suspend fun bootstrap() {
        val hasKey = repository.hasApiKey()
        val cached = repository.loadSnapshot()
        if (!hasKey) {
            _state.update {
                it.copy(stage = AppStage.Onboarding, snapshot = null)
            }
            return
        }
        if (cached?.profile != null) {
            val today = todayFor(cached)
            _state.update {
                it.copy(
                    stage = AppStage.Ready,
                    snapshot = cached,
                    selectedDate = today,
                    visibleMonth = YearMonth.from(today),
                )
            }
            // 先展示缓存（离线可用），再静默刷新最近 30 天。
            requestSync(cached, defaultRange(today), showLoadingIfEmpty = false)
        } else {
            _state.update { it.copy(stage = AppStage.Loading, snapshot = cached) }
            requestSync(cached, defaultRange(todayFor(cached)), showLoadingIfEmpty = true)
        }
    }

    fun connect(rawApiKey: String) {
        if (_state.value.onboardingConnecting) return
        _state.update {
            it.copy(onboardingConnecting = true, onboardingError = null, onboardingNotice = null)
        }
        viewModelScope.launch {
            try {
                val fresh = repository.connect(rawApiKey)
                val today = todayFor(fresh)
                _state.update {
                    it.copy(
                        stage = AppStage.Ready,
                        snapshot = fresh,
                        selectedTab = MainTab.Health,
                        selectedDate = today,
                        visibleMonth = YearMonth.from(today),
                        onboardingConnecting = false,
                        onboardingError = null,
                        onboardingCanDismiss = false,
                        onboardingNotice = null,
                        showSettings = false,
                        openActivityId = null,
                        openMetric = null,
                        syncError = null,
                    )
                }
                requestSync(fresh, defaultRange(today), showLoadingIfEmpty = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        onboardingConnecting = false,
                        onboardingError = connectErrorMessage(e),
                    )
                }
            }
        }
    }

    fun cancelOnboarding() {
        val current = _state.value
        if (!current.onboardingCanDismiss) return
        _state.update {
            it.copy(
                stage = AppStage.Ready,
                onboardingConnecting = false,
                onboardingError = null,
                onboardingNotice = null,
                onboardingCanDismiss = false,
            )
        }
    }

    fun startReplaceKey() {
        _state.update {
            it.copy(
                stage = AppStage.Onboarding,
                onboardingCanDismiss = it.snapshot?.profile != null,
                onboardingConnecting = false,
                onboardingError = null,
                onboardingNotice = null,
                showSettings = false,
                openActivityId = null,
                openMetric = null,
            )
        }
    }

    fun refresh() {
        val current = _state.value
        if (current.stage != AppStage.Ready || current.isSyncing) return
        val range = defaultRange(todayFor(current.snapshot))
        requestSync(current.snapshot, range, showLoadingIfEmpty = false)
    }

    fun retryLastSync() {
        val current = _state.value
        if (current.isSyncing) return
        val range = lastRequestedRange ?: defaultRange(todayFor(current.snapshot))
        requestSync(current.snapshot, range, showLoadingIfEmpty = current.snapshot?.profile == null)
    }

    /** 回到前台时，如果距离上次同步超过 15 分钟就静默刷新。 */
    fun onAppForeground() {
        val current = _state.value
        if (current.stage != AppStage.Ready || current.isSyncing) return
        val lastSync = current.snapshot?.syncedAtMillis ?: 0L
        if (System.currentTimeMillis() - lastSync > STALE_AFTER_MS) {
            refresh()
        }
    }

    fun retryFatal() {
        val current = _state.value
        val range = defaultRange(todayFor(current.snapshot))
        _state.update { it.copy(stage = AppStage.Loading, fatalError = null) }
        requestSync(current.snapshot, range, showLoadingIfEmpty = true)
    }

    private fun requestSync(base: HealthSnapshot?, range: DateRange, showLoadingIfEmpty: Boolean) {
        lastRequestedRange = range
        viewModelScope.launch {
            syncMutex.withLock {
                _state.update { it.copy(isSyncing = true, syncError = null) }
                try {
                    // 排队期间可能已有新快照写入，进入临界区后取最新值。
                    val latestBase = _state.value.snapshot ?: base
                    val merged = repository.sync(latestBase, range.from, range.to)
                    val today = todayFor(merged)
                    _state.update { current ->
                        val selected = current.selectedDate ?: today
                        current.copy(
                            stage = AppStage.Ready,
                            snapshot = merged,
                            isSyncing = false,
                            syncError = null,
                            fatalError = null,
                            selectedDate = selected,
                            visibleMonth = current.visibleMonth ?: YearMonth.from(selected),
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: SessionExpiredException) {
                    expireSession()
                } catch (e: GarminNotConnectedException) {
                    expireSession()
                } catch (e: Exception) {
                    val message = syncErrorMessage(e)
                    _state.update { current ->
                        if (showLoadingIfEmpty && current.snapshot?.profile == null) {
                            current.copy(
                                stage = AppStage.FatalError,
                                isSyncing = false,
                                fatalError = message,
                            )
                        } else {
                            current.copy(
                                stage = if (current.snapshot?.profile != null) AppStage.Ready else current.stage,
                                isSyncing = false,
                                syncError = message,
                            )
                        }
                    }
                }
            }
        }
    }

    private suspend fun expireSession() {
        runCatching { repository.disconnect() }
        _state.value = HealthUiState(
            stage = AppStage.Onboarding,
            onboardingNotice = "API Key 已失效或已过期。请到 Garmin Connect 重新创建一个 Personal API Key 后再连接。",
        )
    }

    fun disconnect() {
        viewModelScope.launch {
            runCatching { repository.disconnect() }
            _state.value = HealthUiState(
                stage = AppStage.Onboarding,
            )
        }
    }

    fun selectTab(tab: MainTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun selectDate(date: LocalDate) {
        _state.update { it.copy(selectedDate = date) }
    }

    /** 指标详情里切换到某个历史日期时，按需补拉那天的心率曲线。 */
    fun ensureHeartRateSeries(date: LocalDate) {
        val current = _state.value
        if (current.stage != AppStage.Ready) return
        val snapshot = current.snapshot ?: return
        if (snapshot.heartRateOn(date) != null) return
        if (!pendingHeartRateDates.add(date)) return
        viewModelScope.launch {
            try {
                syncMutex.withLock {
                    val latest = _state.value.snapshot ?: return@withLock
                    if (latest.heartRateOn(date) != null) return@withLock
                    val updated = repository.loadHeartRateSeries(latest, date)
                    if (updated !== latest) {
                        _state.update { state ->
                            if (state.snapshot == null) state else state.copy(snapshot = updated)
                        }
                    }
                }
            } finally {
                pendingHeartRateDates.remove(date)
            }
        }
    }

    /** 指标详情里切换到某个历史日期时，按需补拉那晚的 HRV 采样曲线。 */
    fun ensureHrvSeries(date: LocalDate) {
        val current = _state.value
        if (current.stage != AppStage.Ready) return
        val snapshot = current.snapshot ?: return
        if (snapshot.hrvSeriesOn(date) != null) return
        if (!pendingHrvDates.add(date)) return
        viewModelScope.launch {
            try {
                syncMutex.withLock {
                    val latest = _state.value.snapshot ?: return@withLock
                    if (latest.hrvSeriesOn(date) != null) return@withLock
                    val updated = repository.loadHrvSeries(latest, date)
                    if (updated !== latest) {
                        _state.update { state ->
                            if (state.snapshot == null) state else state.copy(snapshot = updated)
                        }
                    }
                }
            } finally {
                pendingHrvDates.remove(date)
            }
        }
    }

    /** 指标详情里切换到某个历史日期时，按需补拉那天的身体电量日内曲线与事件。 */
    fun ensureBodyBatteryReport(date: LocalDate) {
        val current = _state.value
        if (current.stage != AppStage.Ready) return
        val snapshot = current.snapshot ?: return
        if (snapshot.bodyBatteryOn(date) != null) return
        if (!pendingBodyBatteryDates.add(date)) return
        viewModelScope.launch {
            try {
                syncMutex.withLock {
                    val latest = _state.value.snapshot ?: return@withLock
                    if (latest.bodyBatteryOn(date) != null) return@withLock
                    val updated = repository.loadBodyBatteryReport(latest, date)
                    if (updated !== latest) {
                        _state.update { state ->
                            if (state.snapshot == null) state else state.copy(snapshot = updated)
                        }
                    }
                }
            } finally {
                pendingBodyBatteryDates.remove(date)
            }
        }
    }

    /** 打开运动详情时按需补拉该次运动的扩展字段（RPE、最低心率、海拔极值等）。 */
    fun ensureActivityDetail(activityId: Long) {
        val current = _state.value
        if (current.stage != AppStage.Ready) return
        val snapshot = current.snapshot ?: return
        val activity = snapshot.activity(activityId) ?: return
        if (activity.detailLoaded) return
        if (!pendingDetailActivityIds.add(activityId)) return
        viewModelScope.launch {
            try {
                syncMutex.withLock {
                    val latest = _state.value.snapshot ?: return@withLock
                    val latestActivity = latest.activity(activityId) ?: return@withLock
                    if (latestActivity.detailLoaded) return@withLock
                    val updated = repository.loadActivityDetail(latest, activityId)
                    if (updated !== latest) {
                        _state.update { state ->
                            if (state.snapshot == null) state else state.copy(snapshot = updated)
                        }
                    }
                }
            } finally {
                pendingDetailActivityIds.remove(activityId)
            }
        }
    }

    /**
     * 切换到某个月。若该月尚未缓存，则按整月拉取一次 summary / sleep / hrv / activities。
     */
    fun showMonth(month: YearMonth) {
        val current = _state.value
        val snapshot = current.snapshot
        val today = todayFor(snapshot)
        val currentMonth = YearMonth.from(today)
        val target = if (month.isAfter(currentMonth)) currentMonth else month
        val selected = current.selectedDate
        val nextSelected = when {
            selected != null && YearMonth.from(selected) == target -> selected
            target == currentMonth -> today
            else -> firstDateWithData(snapshot, target) ?: target.atDay(1)
        }
        _state.update {
            it.copy(visibleMonth = target, selectedDate = nextSelected)
        }
        val from = target.atDay(1)
        val to = minOf(target.atEndOfMonth(), today)
        if (from.isAfter(to)) return
        if (snapshot != null && snapshot.covers(from, to)) return
        requestSync(snapshot, DateRange(from, to), showLoadingIfEmpty = false)
    }

    /** 打开运动详情时按需拉取该次运动的 GPS 轨迹。 */
    fun ensureActivityTrack(activityId: Long) {
        val current = _state.value
        if (current.stage != AppStage.Ready) return
        val snapshot = current.snapshot ?: return
        val activity = snapshot.activity(activityId) ?: return
        if (activity.routePoints.isNotEmpty() || !activity.hasStartCoordinates) return
        if (!pendingTrackActivityIds.add(activityId)) return
        viewModelScope.launch {
            try {
                syncMutex.withLock {
                    val latest = _state.value.snapshot ?: return@withLock
                    val latestActivity = latest.activity(activityId) ?: return@withLock
                    if (latestActivity.routePoints.isNotEmpty()) return@withLock
                    val updated = repository.loadActivityTrack(latest, activityId)
                    if (updated !== latest) {
                        _state.update { state ->
                            if (state.snapshot == null) state else state.copy(snapshot = updated)
                        }
                    }
                }
            } finally {
                pendingTrackActivityIds.remove(activityId)
            }
        }
    }

    fun goToToday() {
        val today = todayFor(_state.value.snapshot)
        _state.update { it.copy(selectedDate = today) }
        showMonth(YearMonth.from(today))
        _state.update { it.copy(selectedDate = today) }
    }

    fun openSettings() {
        _state.update {
            it.copy(showSettings = true, openActivityId = null, openMetric = null)
        }
    }

    fun closeSettings() {
        _state.update { it.copy(showSettings = false) }
    }

    fun openActivity(id: Long) {
        _state.update { it.copy(openActivityId = id, openMetric = null) }
    }

    fun closeActivity() {
        _state.update { it.copy(openActivityId = null) }
    }

    fun openMetric(kind: MetricKind) {
        _state.update { it.copy(openMetric = kind) }
    }

    fun closeMetric() {
        _state.update { it.copy(openMetric = null) }
    }

    fun today(): LocalDate = todayFor(_state.value.snapshot)

    fun maskedApiKey(): String = repository.maskedApiKey() ?: ""

    fun tokenExpiresAtMillis(): Long? = repository.tokenExpiresAtMillis()

    private fun todayFor(snapshot: HealthSnapshot?): LocalDate {
        val zone: ZoneId = snapshot?.profile?.zoneId ?: ZoneId.systemDefault()
        return LocalDate.now(zone)
    }

    private fun defaultRange(today: LocalDate): DateRange =
        DateRange(from = today.minusDays(INITIAL_SYNC_DAYS - 1L), to = today)

    private fun firstDateWithData(snapshot: HealthSnapshot?, month: YearMonth): LocalDate? {
        if (snapshot == null) return null
        val dates = buildList {
            addAll(snapshot.daily.map { it.date })
            addAll(snapshot.sleep.map { it.date })
            addAll(snapshot.activities.map { it.date })
        }
        return dates.filter { YearMonth.from(it) == month }.minOrNull()
    }

    private fun connectErrorMessage(error: Exception): String = when {
        error is SessionExpiredException -> INVALID_KEY_MESSAGE
        error is GarminApiException && error.kind == GarminApiException.Kind.InvalidApiKey -> INVALID_KEY_MESSAGE
        else -> syncErrorMessage(error)
    }

    private fun syncErrorMessage(error: Exception): String = when (error) {
        is SessionExpiredException -> "API Key 已失效，请重新连接 Garmin。"
        is GarminApiException -> when (error.kind) {
            GarminApiException.Kind.InvalidApiKey, GarminApiException.Kind.Unauthorized -> "API Key 无效或已过期，请重新创建。"
            GarminApiException.Kind.Network -> "无法连接 Garmin，请检查网络后重试。"
            GarminApiException.Kind.RateLimited -> "请求过于频繁，请稍后再试。"
            GarminApiException.Kind.Server -> "Garmin 服务暂时不可用，请稍后重试。"
            GarminApiException.Kind.Parse -> "Garmin 返回了无法识别的数据，请稍后重试。"
            GarminApiException.Kind.Unknown -> if (error.httpCode != null) {
                "同步失败（Garmin 返回 ${error.httpCode}），请稍后重试。"
            } else {
                "同步失败，请稍后重试。"
            }
        }
        else -> "同步失败，请稍后重试。"
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HealthViewModel::class.java)) {
                return HealthViewModel(container.repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    private companion object {
        const val INITIAL_SYNC_DAYS = 30L
        const val STALE_AFTER_MS = 15L * 60L * 1000L
        const val INVALID_KEY_MESSAGE =
            "这个 API Key 无效或已过期。请在 Garmin Connect 重新创建后再试，注意不要多复制空格。"
    }
}
