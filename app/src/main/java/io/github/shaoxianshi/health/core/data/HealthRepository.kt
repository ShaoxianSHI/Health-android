package io.github.shaoxianshi.health.core.data

import io.github.shaoxianshi.health.core.data.cache.SnapshotCache
import io.github.shaoxianshi.health.core.data.garmin.AccessToken
import io.github.shaoxianshi.health.core.data.garmin.GarminApi
import io.github.shaoxianshi.health.core.data.garmin.GarminApiException
import io.github.shaoxianshi.health.core.data.settings.CachedToken
import io.github.shaoxianshi.health.core.data.settings.CredentialStore
import io.github.shaoxianshi.health.core.data.settings.maskApiKey
import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.BodyBatteryReport
import io.github.shaoxianshi.health.core.model.DateRange
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.core.model.HeartRateSeries
import io.github.shaoxianshi.health.core.model.HrvSeries
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

/** API Key 被撤销、过期或无权访问。需要用户回 Garmin Connect 重新创建 Key。 */
class SessionExpiredException(cause: Throwable? = null) : Exception("Garmin session expired", cause)

class GarminNotConnectedException : Exception("No Garmin API key")

/**
 * 健康数据的唯一入口：凭据管理、Token 换取与刷新、按日期范围拉取、合并并写入离线快照。
 *
 * 页面只认识 [HealthSnapshot]，不直接接触 HTTP、Token 或 Garmin JSON。
 */
class HealthRepository(
    private val api: GarminApi,
    private val credentials: CredentialStore,
    private val cache: SnapshotCache,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    fun hasApiKey(): Boolean = credentials.hasApiKey()

    fun maskedApiKey(): String? = credentials.readApiKey()?.let(::maskApiKey)

    fun tokenExpiresAtMillis(): Long? =
        credentials.readApiKey()?.let { credentials.readToken(it)?.expiresAtMillis }

    suspend fun loadSnapshot(): HealthSnapshot? = cache.read()

    /**
     * 用 Personal API Key 验证连接并保存凭据。任何一步失败都不会覆盖旧的可用凭据。
     */
    suspend fun connect(rawApiKey: String): HealthSnapshot = withContext(ioDispatcher) {
        val apiKey = normalizeApiKey(rawApiKey)
        if (apiKey.isBlank()) throw GarminApiException(GarminApiException.Kind.InvalidApiKey)
        val token = api.exchangeToken(apiKey)
        val profile = try {
            api.fetchProfile(token.value)
        } catch (e: GarminApiException) {
            if (e.kind == GarminApiException.Kind.Unauthorized) {
                throw GarminApiException(GarminApiException.Kind.InvalidApiKey, e.httpCode, e)
            }
            throw e
        }
        cache.clear()
        credentials.saveApiKey(apiKey)
        credentials.saveToken(apiKey, token.toCached())
        val snapshot = HealthSnapshot(profile = profile, syncedAtMillis = 0L)
        cache.write(snapshot)
        snapshot
    }

    /**
     * 拉取 [from]..[to]（含两端）并按天/按活动合并进现有快照。
     *
     * 每次同步会更新该范围内缺失或被删除的记录；范围外的历史数据保持不变。
     * Token 过期会自动用 Key 重新换取；数据请求 401 时强制换一次 Token 重试。
     */
    suspend fun sync(snapshot: HealthSnapshot?, from: LocalDate, to: LocalDate): HealthSnapshot {
        require(!to.isBefore(from)) { "Invalid sync range: $from..$to" }
        val base = snapshot ?: cache.read() ?: HealthSnapshot()
        val profile = base.profile ?: withToken { token -> api.fetchProfile(token) }

        val daily = splitRange(from, to, maxDays = 90).flatMap { range ->
            withToken { token -> api.fetchDailySummaries(token, range.from, range.to) }
        }
        val sleep = splitRange(from, to, maxDays = 30).flatMap { range ->
            withToken { token -> api.fetchSleep(token, range.from, range.to) }
        }
        val hrv = splitRange(from, to, maxDays = 180).flatMap { range ->
            withToken { token -> api.fetchHrv(token, range.from, range.to) }
        }
        val activities = splitRange(from, to, maxDays = 60).flatMap { range ->
            fetchAllActivities(range)
        }
        // 日内曲线按天拉取，只在本次范围包含“今天”时补一条，避免历史月份同步发 30+ 次请求。
        // 这些曲线是增强数据，单个失败不阻塞其余健康数据同步。
        val today = Instant.ofEpochMilli(nowMillis()).atZone(profile.zoneId).toLocalDate()
        val includeToday = today in from..to
        val heartRateSeries = if (includeToday) {
            optionalFetch { withToken { token -> api.fetchHeartRateSeries(token, today) } }
        } else {
            null
        }
        val spo2Series = if (includeToday) {
            optionalFetch { withToken { token -> api.fetchSpo2Series(token, today) } }
        } else {
            null
        }
        val hrvSeries = if (includeToday) {
            optionalFetch { withToken { token -> api.fetchHrvSeries(token, today) } }
        } else {
            null
        }
        val bodyBatteryReports = if (includeToday) {
            optionalFetch { withToken { token -> api.fetchBodyBatteryReports(token, today, today) } }
        } else {
            null
        }
        val heartRateZones = optionalFetch { withToken { token -> api.fetchHeartRateZones(token) } }

        val ranges = mergeRanges(base.loadedRanges, DateRange(from, to))
        val cachedTracks = base.activities
            .filter { it.routePoints.isNotEmpty() }
            .associate { it.id to it.routePoints }
        val merged = HealthSnapshot(
            profile = profile,
            daily = (base.daily.filterOutRange(from, to) { it.date } + daily).distinctBy { it.date }.sortedBy { it.date },
            sleep = (base.sleep.filterOutRange(from, to) { it.date } + sleep).distinctBy { it.date }.sortedBy { it.date },
            hrv = (base.hrv.filterOutRange(from, to) { it.date } + hrv).distinctBy { it.date }.sortedBy { it.date },
            activities = (base.activities.filterOutRange(from, to) { it.date } + activities)
                .distinctBy { it.id }
                .map { activity ->
                    val cachedTrack = cachedTracks[activity.id].orEmpty()
                    if (activity.routePoints.isEmpty() && cachedTrack.isNotEmpty()) {
                        activity.copy(routePoints = cachedTrack)
                    } else {
                        activity
                    }
                }
                .sortedByDescending { it.start },
            heartRateSeries = mergeHeartRateSeries(
                existing = base.heartRateSeries,
                fetched = heartRateSeries,
                keepFrom = today.minusDays(HEART_RATE_KEEP_DAYS),
            ),
            spo2Series = spo2Series?.let { listOf(it) } ?: base.spo2Series,
            hrvSeries = mergeHrvSeries(
                existing = base.hrvSeries,
                fetched = hrvSeries,
                keepFrom = today.minusDays(HRV_KEEP_DAYS),
            ),
            bodyBatteryReports = mergeBodyBatteryReports(
                existing = base.bodyBatteryReports,
                fetched = bodyBatteryReports,
                keepFrom = today.minusDays(BODY_BATTERY_KEEP_DAYS),
            ),
            heartRateZones = heartRateZones?.takeIf { it.isNotEmpty() } ?: base.heartRateZones,
            loadedRanges = ranges,
            loadedFrom = ranges.minOfOrNull { it.from },
            loadedTo = ranges.maxOfOrNull { it.to },
            syncedAtMillis = nowMillis(),
        )
        cache.write(merged)
        return merged
    }

    /** 按需补拉某一天的心率曲线并写入快照；已缓存或无数据时保持原快照。 */
    suspend fun loadHeartRateSeries(snapshot: HealthSnapshot, date: LocalDate): HealthSnapshot {
        if (snapshot.heartRateOn(date) != null) return snapshot
        val series = optionalFetch { withToken { token -> api.fetchHeartRateSeries(token, date) } }
            ?: return snapshot
        val hasData = series.samples.isNotEmpty() ||
            series.minHeartRate != null ||
            series.maxHeartRate != null ||
            series.restingHeartRate != null
        if (!hasData) return snapshot
        val updated = snapshot.copy(
            heartRateSeries = mergeHeartRateSeries(
                existing = snapshot.heartRateSeries,
                fetched = series,
                keepFrom = date.minusDays(HEART_RATE_KEEP_DAYS),
            ),
        )
        cache.write(updated)
        return updated
    }

    /** 按需补拉某晚的 HRV 采样曲线并写入快照。 */
    suspend fun loadHrvSeries(snapshot: HealthSnapshot, date: LocalDate): HealthSnapshot {
        if (snapshot.hrvSeriesOn(date) != null) return snapshot
        val series = optionalFetch { withToken { token -> api.fetchHrvSeries(token, date) } }
            ?: return snapshot
        if (series.samples.isEmpty()) return snapshot
        val updated = snapshot.copy(
            hrvSeries = mergeHrvSeries(
                existing = snapshot.hrvSeries,
                fetched = series,
                keepFrom = date.minusDays(HRV_KEEP_DAYS),
            ),
        )
        cache.write(updated)
        return updated
    }

    /** 按需补拉某天的身体电量日内曲线与事件并写入快照。 */
    suspend fun loadBodyBatteryReport(snapshot: HealthSnapshot, date: LocalDate): HealthSnapshot {
        if (snapshot.bodyBatteryOn(date) != null) return snapshot
        val reports = optionalFetch { withToken { token -> api.fetchBodyBatteryReports(token, date, date) } }
            ?: return snapshot
        val report = reports.firstOrNull { it.date == date } ?: return snapshot
        val hasData = report.samples.isNotEmpty() || report.events.isNotEmpty() ||
            report.charged != null || report.drained != null
        if (!hasData) return snapshot
        val updated = snapshot.copy(
            bodyBatteryReports = mergeBodyBatteryReports(
                existing = snapshot.bodyBatteryReports,
                fetched = listOf(report),
                keepFrom = date.minusDays(BODY_BATTERY_KEEP_DAYS),
            ),
        )
        cache.write(updated)
        return updated
    }

    /** 按需补拉某次运动的详情字段（RPE、最低心率、海拔极值等）并写入快照。 */
    suspend fun loadActivityDetail(snapshot: HealthSnapshot, activityId: Long): HealthSnapshot {
        val activity = snapshot.activity(activityId) ?: return snapshot
        if (activity.detailLoaded) return snapshot
        val detail = optionalFetch { withToken { token -> api.fetchActivityDetail(token, activityId) } }
            ?: return snapshot
        val updated = snapshot.copy(
            activities = snapshot.activities.map { item ->
                if (item.id == activityId) item.withDetail(detail) else item
            },
        )
        cache.write(updated)
        return updated
    }

    /** 按需补拉某次运动的 GPS 轨迹并写入快照。 */
    suspend fun loadActivityTrack(snapshot: HealthSnapshot, activityId: Long): HealthSnapshot {
        val activity = snapshot.activity(activityId) ?: return snapshot
        if (activity.routePoints.isNotEmpty()) return snapshot
        val points = optionalFetch { withToken { token -> api.fetchActivityTrack(token, activityId) } }
            ?: return snapshot
        if (points.isEmpty()) return snapshot
        val updated = snapshot.copy(
            activities = snapshot.activities.map { item ->
                if (item.id == activityId) item.copy(routePoints = points) else item
            },
        )
        cache.write(updated)
        return updated
    }

    suspend fun disconnect() = withContext(ioDispatcher) {
        credentials.clearAll()
        cache.clear()
    }

    private suspend fun <T> withToken(call: suspend (String) -> T): T = withContext(ioDispatcher) {
        val apiKey = credentials.readApiKey() ?: throw GarminNotConnectedException()
        val cached = credentials.readToken(apiKey)?.takeIf {
            it.expiresAtMillis > nowMillis() + TOKEN_REFRESH_MARGIN_MS
        }
        val current = cached ?: exchange(apiKey).also { credentials.saveToken(apiKey, it) }
        try {
            call(current.token)
        } catch (e: GarminApiException) {
            if (e.kind != GarminApiException.Kind.Unauthorized) throw e
            // 访问令牌可能被提前撤销：强制换一次；仍 401 就判定 Key 失效。
            val refreshed = exchange(apiKey)
            credentials.saveToken(apiKey, refreshed)
            try {
                call(refreshed.token)
            } catch (e2: GarminApiException) {
                if (e2.kind == GarminApiException.Kind.Unauthorized ||
                    e2.kind == GarminApiException.Kind.InvalidApiKey
                ) {
                    throw SessionExpiredException(e2)
                }
                throw e2
            }
        }
    }

    private suspend fun <T> optionalFetch(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /** 活动列表每页最多 100 条；按 start 翻页，单个分片最多翻 5 页（500 条）。 */
    private suspend fun fetchAllActivities(range: DateRange): List<ActivityRecord> {
        val result = mutableListOf<ActivityRecord>()
        for (pageIndex in 0 until MAX_ACTIVITY_PAGES) {
            val start = pageIndex * ACTIVITY_PAGE_SIZE
            val page = withToken { token ->
                api.fetchActivities(
                    token = token,
                    from = range.from,
                    to = range.to,
                    start = start,
                    limit = ACTIVITY_PAGE_SIZE,
                )
            }
            result += page
            if (page.size < ACTIVITY_PAGE_SIZE) break
        }
        return result
    }

    private suspend fun exchange(apiKey: String): CachedToken {
        return try {
            api.exchangeToken(apiKey).toCached()
        } catch (e: GarminApiException) {
            if (e.kind == GarminApiException.Kind.InvalidApiKey ||
                e.kind == GarminApiException.Kind.Unauthorized
            ) {
                throw SessionExpiredException(e)
            }
            throw e
        }
    }

    private fun AccessToken.toCached(): CachedToken = CachedToken(value, expiresAtMillis)

    private companion object {
        const val TOKEN_REFRESH_MARGIN_MS = 5L * 60L * 1000L
        const val ACTIVITY_PAGE_SIZE = 100
        const val MAX_ACTIVITY_PAGES = 5
        const val HEART_RATE_KEEP_DAYS = 60L
        const val HRV_KEEP_DAYS = 60L
        const val BODY_BATTERY_KEEP_DAYS = 31L

        fun normalizeApiKey(raw: String): String = raw.filterNot { it.isWhitespace() }
    }
}

private fun mergeHeartRateSeries(
    existing: List<HeartRateSeries>,
    fetched: HeartRateSeries?,
    keepFrom: LocalDate,
): List<HeartRateSeries> {
    val merged = if (fetched != null) {
        existing.filter { it.date != fetched.date } + fetched
    } else {
        existing
    }
    return merged.filter { !it.date.isBefore(keepFrom) }.sortedBy { it.date }
}

private fun mergeHrvSeries(
    existing: List<HrvSeries>,
    fetched: HrvSeries?,
    keepFrom: LocalDate,
): List<HrvSeries> {
    val merged = if (fetched != null) {
        existing.filter { it.date != fetched.date } + fetched
    } else {
        existing
    }
    return merged.filter { !it.date.isBefore(keepFrom) }.sortedBy { it.date }
}

private fun mergeBodyBatteryReports(
    existing: List<BodyBatteryReport>,
    fetched: List<BodyBatteryReport>?,
    keepFrom: LocalDate,
): List<BodyBatteryReport> {
    val incoming = fetched.orEmpty()
    val merged = if (incoming.isNotEmpty()) {
        existing.filter { old -> incoming.none { it.date == old.date } } + incoming
    } else {
        existing
    }
    return merged.filter { !it.date.isBefore(keepFrom) }.sortedBy { it.date }
}

internal fun splitRange(from: LocalDate, to: LocalDate, maxDays: Int): List<DateRange> {
    require(maxDays > 0)
    val result = mutableListOf<DateRange>()
    var cursor = from
    while (!cursor.isAfter(to)) {
        val end = minOf(cursor.plusDays((maxDays - 1).toLong()), to)
        result += DateRange(cursor, end)
        cursor = end.plusDays(1)
    }
    return result
}

internal fun mergeRanges(ranges: List<DateRange>, added: DateRange): List<DateRange> {
    val sorted = (ranges + added).sortedBy { it.from }
    val merged = mutableListOf<DateRange>()
    for (range in sorted) {
        val last = merged.lastOrNull()
        if (last != null && last.overlapsOrTouches(range)) {
            merged[merged.lastIndex] = DateRange(last.from, maxOf(last.to, range.to))
        } else {
            merged += range
        }
    }
    return merged
}

private fun <T> List<T>.filterOutRange(
    from: LocalDate,
    to: LocalDate,
    dateOf: (T) -> LocalDate,
): List<T> = filter { item ->
    val date = dateOf(item)
    date.isBefore(from) || date.isAfter(to)
}
