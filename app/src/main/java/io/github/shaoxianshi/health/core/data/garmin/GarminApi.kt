package io.github.shaoxianshi.health.core.data.garmin

import io.github.shaoxianshi.health.core.model.ActivityDetailPatch
import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.BodyBatteryReport
import io.github.shaoxianshi.health.core.model.DailyHealth
import io.github.shaoxianshi.health.core.model.GeoPoint
import io.github.shaoxianshi.health.core.model.HeartRateZoneConfig
import io.github.shaoxianshi.health.core.model.HeartRateSeries
import io.github.shaoxianshi.health.core.model.HrvRecord
import io.github.shaoxianshi.health.core.model.HrvSeries
import io.github.shaoxianshi.health.core.model.SleepRecord
import io.github.shaoxianshi.health.core.model.SpO2Series
import io.github.shaoxianshi.health.core.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.Base64

data class AccessToken(
    val value: String,
    val expiresAtMillis: Long,
)

class GarminApiException(
    val kind: Kind,
    val httpCode: Int? = null,
    cause: Throwable? = null,
) : Exception("Garmin API error: $kind${httpCode?.let { " ($it)" }.orEmpty()}", cause) {
    enum class Kind {
        InvalidApiKey,
        Unauthorized,
        RateLimited,
        Network,
        Server,
        Parse,
        Unknown,
    }
}

/**
 * Garmin Connect Personal API 的最小客户端。
 *
 * 只做两件事：用 Personal API Key 换取 24 小时 Bearer Token；用 Token 读取只读数据。
 * 不依赖 Android SDK，方便在 JVM 单元测试里直接对真实接口做冒烟测试。
 */
class GarminApi(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    suspend fun exchangeToken(apiKey: String): AccessToken = withContext(Dispatchers.IO) {
        val raw = try {
            request(
                path = TOKEN_PATH,
                method = "POST",
                authorization = "ApiKey ${apiKey.trim()}",
                tokenRequest = true,
            )
        } catch (e: GarminApiException) {
            throw e
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            throw GarminApiException(GarminApiException.Kind.Unknown, cause = e)
        }
        val token = raw.trim()
        if (token.isBlank()) {
            throw GarminApiException(GarminApiException.Kind.Parse)
        }
        AccessToken(
            value = token,
            expiresAtMillis = jwtExpiryMillis(token) ?: (nowMillis() + FALLBACK_TOKEN_LIFETIME_MS),
        )
    }

    suspend fun fetchProfile(token: String): UserProfile = parse("profile") {
        GarminParser.parseProfile(getJson("/userprofile-service/userprofile/settings", token))
    }

    suspend fun fetchDailySummaries(
        token: String,
        from: LocalDate,
        to: LocalDate,
    ): List<DailyHealth> = parse("daily summaries") {
        GarminParser.parseDailySummaries(
            getJson(
                "/usersummary-service/v2/dailysummaries?startDate=${from}&endDate=${to}",
                token,
            ),
        )
    }

    suspend fun fetchSleep(
        token: String,
        from: LocalDate,
        to: LocalDate,
    ): List<SleepRecord> = parse("sleep") {
        GarminParser.parseSleep(
            getJson(
                "/sleep-service/sleep/dailySleepSummariesByDate?startDate=$from&endDate=$to",
                token,
            ),
        )
    }

    suspend fun fetchHrv(
        token: String,
        from: LocalDate,
        to: LocalDate,
    ): List<HrvRecord> = parse("hrv") {
        GarminParser.parseHrv(getJson("/hrv-service/hrv/daily/$from/$to", token))
    }

    suspend fun fetchActivities(
        token: String,
        from: LocalDate,
        to: LocalDate,
        start: Int = 0,
        limit: Int = 100,
    ): List<ActivityRecord> = parse("activities") {
        val query = buildString {
            append("start=").append(start)
            append("&limit=").append(limit)
            append("&startDate=").append(from)
            append("&endDate=").append(to)
        }
        GarminParser.parseActivities(
            getJson("/activitylist-service/activities/search/activities?$query", token),
        )
    }

    /** 某天的全天心率采样，用于详情页的日内曲线。 */
    suspend fun fetchHeartRateSeries(token: String, date: LocalDate): HeartRateSeries = parse("heart rate") {
        val json = getJson("/wellness-service/wellness/dailyHeartRate?date=$date", token)
        GarminParser.parseHeartRateSeries(json, date)
    }

    /** 某天的血氧小时均值曲线。 */
    suspend fun fetchSpo2Series(token: String, date: LocalDate): SpO2Series = parse("spo2") {
        val json = getJson("/wellness-service/wellness/daily/spo2acclimation/$date", token)
        GarminParser.parseSpo2Series(json, date)
    }

    /** 某晚的 HRV 5 分钟采样曲线（按醒来日期）。 */
    suspend fun fetchHrvSeries(token: String, date: LocalDate): HrvSeries = parse("hrv detail") {
        val json = getJson("/hrv-service/hrv/$date", token)
        GarminParser.parseHrvSeries(json, date)
    }

    /** 单次运动详情（RPE、主观感受、最低心率、海拔极值等）。 */
    suspend fun fetchActivityDetail(token: String, activityId: Long): ActivityDetailPatch = parse("activity detail") {
        GarminParser.parseActivityDetail(getJson("/activity-service/activity/$activityId", token))
    }

    /** 用户心率区间配置（每个运动类型一套，含 DEFAULT）。 */
    suspend fun fetchHeartRateZones(token: String): List<HeartRateZoneConfig> = parse("heart rate zones") {
        GarminParser.parseHeartRateZones(getJson("/biometric-service/heartRateZones/v2", token))
    }

    /** 每日身体电量报告：日内采样点与事件影响（单次最多 31 天）。 */
    suspend fun fetchBodyBatteryReports(
        token: String,
        from: LocalDate,
        to: LocalDate,
    ): List<BodyBatteryReport> = parse("body battery") {
        GarminParser.parseBodyBatteryReports(
            getJson(
                "/wellness-service/wellness/bodyBattery/reports/daily?startDate=$from&endDate=$to",
                token,
            ),
        )
    }

    /** 下载运动 FIT 压缩包并解析 GPS 轨迹（服务端降采样）。 */
    suspend fun fetchActivityTrack(token: String, activityId: Long): List<GeoPoint> = parse("activity track") {
        val bytes = getBytes("/download-service/files/activity/$activityId", token)
        FitTrackParser.parseActivityFile(bytes)
    }

    private suspend fun getJson(path: String, token: String): String = withContext(Dispatchers.IO) {
        request(path, "GET", "Bearer $token", tokenRequest = false)
    }

    private suspend fun getBytes(path: String, token: String): ByteArray = withContext(Dispatchers.IO) {
        requestBytes(path, "Bearer $token")
    }

    private fun requestBytes(path: String, authorization: String): ByteArray {
        val url = URL(baseUrl.trimEnd('/') + path)
        var connection: HttpURLConnection? = null
        try {
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Authorization", authorization)
                setRequestProperty("Accept", "*/*")
                setRequestProperty("Cache-Control", "no-cache")
            }
            val code = connection.responseCode
            if (code in 200..299) {
                return connection.inputStream.use { it.readBytes() }
            }
            connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val buffer = CharArray(4096)
                reader.read(buffer)
            }
            throw mapHttpError(code, tokenRequest = false)
        } catch (e: GarminApiException) {
            throw e
        } catch (e: IOException) {
            throw GarminApiException(GarminApiException.Kind.Network, cause = e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun request(
        path: String,
        method: String,
        authorization: String,
        tokenRequest: Boolean,
    ): String {
        val url = URL(baseUrl.trimEnd('/') + path)
        var connection: HttpURLConnection? = null
        try {
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Authorization", authorization)
                setRequestProperty("Accept", if (tokenRequest) "text/plain, */*" else "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }
            val code = connection.responseCode
            if (code in 200..299) {
                return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            // 错误响应体最多读 4 KB，避免服务端返回大页面。
            connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val buffer = CharArray(4096)
                reader.read(buffer)
            }
            throw mapHttpError(code, tokenRequest)
        } catch (e: GarminApiException) {
            throw e
        } catch (e: IOException) {
            throw GarminApiException(GarminApiException.Kind.Network, cause = e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun mapHttpError(code: Int, tokenRequest: Boolean): GarminApiException {
        val kind = when {
            tokenRequest && (code == 400 || code == 401 || code == 403 || code == 526) ->
                GarminApiException.Kind.InvalidApiKey
            code == 401 || code == 403 -> GarminApiException.Kind.Unauthorized
            code == 429 -> GarminApiException.Kind.RateLimited
            code in 500..599 -> GarminApiException.Kind.Server
            else -> GarminApiException.Kind.Unknown
        }
        return GarminApiException(kind, code)
    }

    private inline fun <T> parse(label: String, block: () -> T): T {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: GarminApiException) {
            throw e
        } catch (e: Exception) {
            throw GarminApiException(
                GarminApiException.Kind.Parse,
                cause = IllegalArgumentException("Failed to parse $label", e),
            )
        }
    }

    private fun jwtExpiryMillis(token: String): Long? {
        return runCatching {
            val payload = token.split('.').getOrNull(1) ?: return@runCatching null
            val decoded = String(Base64.getUrlDecoder().decode(payload), Charsets.UTF_8)
            val expSeconds = JSONObject(decoded).optLong("exp", 0L)
            if (expSeconds > 0L) expSeconds * 1000L else null
        }.getOrNull()
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://personal.connectapi.garmin.com"
        const val TOKEN_PATH = "/personalapitoken-service/personal-api/personal-api-key/token"
        private const val FALLBACK_TOKEN_LIFETIME_MS = 23L * 60L * 60L * 1000L
    }
}
