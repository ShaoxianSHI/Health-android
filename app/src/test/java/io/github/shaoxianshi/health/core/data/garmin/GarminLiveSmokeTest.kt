package io.github.shaoxianshi.health.core.data.garmin

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 可选的在线冒烟测试：只有设置 GARMIN_PERSONAL_API_KEY 环境变量时才运行。
 *
 * 不打印 Key、Token 或任何个人健康数值，只验证真实 Garmin 接口能换取 Token 并解析数据。
 * 例：GARMIN_PERSONAL_API_KEY='GCDC_...' ./gradlew testDebugUnitTest --tests '*GarminLiveSmokeTest'
 */
class GarminLiveSmokeTest {
    @Test
    fun liveEndpointsReturnParsableData() = runBlocking {
        val apiKey = System.getenv("GARMIN_PERSONAL_API_KEY")
        assumeTrue("GARMIN_PERSONAL_API_KEY is not set; skipping live smoke test", !apiKey.isNullOrBlank())

        val api = GarminApi()
        val token = api.exchangeToken(apiKey!!)
        assertTrue(token.value.isNotBlank())
        assertTrue(token.expiresAtMillis > System.currentTimeMillis())

        val profile = api.fetchProfile(token.value)
        assertTrue(profile.timeZoneId.isNotBlank())

        val to = LocalDate.now(profile.zoneId)
        val from = to.minusDays(6)
        val daily = api.fetchDailySummaries(token.value, from, to)
        val sleep = api.fetchSleep(token.value, from, to)
        val hrv = api.fetchHrv(token.value, from, to)
        val activities = api.fetchActivities(token.value, from, to, limit = 20)
        val bodyBattery = api.fetchBodyBatteryReports(token.value, to, to)
        val zones = api.fetchHeartRateZones(token.value)
        val firstDetail = activities.firstOrNull()?.let { api.fetchActivityDetail(token.value, it.id) }

        assertTrue(daily.isNotEmpty() || sleep.isNotEmpty() || activities.isNotEmpty())
        assertTrue(zones.isNotEmpty())
        println(
            "Garmin live smoke OK: daily=${daily.size}, sleep=${sleep.size}, " +
                "hrv=${hrv.size}, activities=${activities.size}, bodyBattery=${bodyBattery.size}, " +
                "zones=${zones.size}, activityDetail=${firstDetail != null}, tz=${profile.timeZoneId}",
        )
    }
}
