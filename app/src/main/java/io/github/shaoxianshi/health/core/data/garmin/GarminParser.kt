package io.github.shaoxianshi.health.core.data.garmin

import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.BodyBatterySummary
import io.github.shaoxianshi.health.core.model.DailyHealth
import io.github.shaoxianshi.health.core.model.HrvRecord
import io.github.shaoxianshi.health.core.model.SleepRecord
import io.github.shaoxianshi.health.core.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * 把 Garmin 的原始 JSON 转成稳定的领域模型。
 *
 * 原则：
 * - 所有字段都可空。Garmin 的数据完整度取决于设备、权限与佩戴情况，缺失就是缺失，不补 0。
 * - Garmin 的“本地时间戳”是把本地墙上时间编码成 UTC epoch 毫秒；这里统一按 UTC 取字段，
 *   避免被手机时区二次偏移。
 */
object GarminParser {
    private val localDateTimeFormats = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
        DateTimeFormatter.ISO_LOCAL_DATE_TIME,
    )

    fun parseProfile(json: String): UserProfile {
        val root = JSONObject(json)
        val firstDay = root.obj("firstDayOfWeek")?.str("dayName")
            ?.uppercase()
            ?.let { name -> runCatching { DayOfWeek.valueOf(name) }.getOrNull() }
            ?: DayOfWeek.MONDAY
        return UserProfile(
            timeZoneId = root.str("timeZone") ?: "UTC",
            measurementSystem = root.str("measurementSystem") ?: "metric",
            locale = root.str("preferredLocale") ?: "zh_CN",
            firstDayOfWeek = firstDay,
        )
    }

    fun parseDailySummaries(json: String): List<DailyHealth> {
        val root = JSONObject(json)
        val data = root.optJSONArray("data") ?: return emptyList()
        return buildList {
            for (index in 0 until data.length()) {
                val item = data.optJSONObject(index) ?: continue
                parseDaily(item)?.let(::add)
            }
        }.sortedBy { it.date }
    }

    private fun parseDaily(item: JSONObject): DailyHealth? {
        val date = item.str("calendarDate")?.let(::parseDateOrNull) ?: return null
        val movement = item.obj("movement")
        val steps = movement?.obj("steps")
        val floors = movement?.obj("floorsAscended")
        val calories = item.obj("calories")
        val heartRate = item.obj("heartRate")
        val stress = item.obj("stress")
        val bodyBattery = item.obj("bodyBattery")
        val respiration = item.obj("respiration")
        val hydration = item.obj("hydration")
        val intensity = item.obj("intensityMinutes")
        val pulseOx = item.obj("pulseOx")

        return DailyHealth(
            date = date,
            steps = steps?.int("value"),
            stepGoal = steps?.int("goal"),
            stepDistanceMeters = steps?.dbl("distanceInMeters"),
            floorsAscended = floors?.int("value"),
            floorsGoal = floors?.int("goal"),
            restingCalories = calories?.int("burnedResting"),
            activeCalories = calories?.int("burnedActive"),
            totalCalories = calories?.int("burnedTotal"),
            restingHeartRate = heartRate?.int("restingValue"),
            minHeartRate = heartRate?.int("minValue"),
            maxHeartRate = heartRate?.int("maxValue"),
            stressAverage = stress?.int("avgLevel"),
            stressMax = stress?.int("maxLevel"),
            stressQualifier = stress?.str("qualifier"),
            stressRestMinutes = stress?.int("restDurationInMillis")?.let(::millisToMinutes),
            stressLowMinutes = stress?.int("lowStressDurationInMillis")?.let(::millisToMinutes),
            stressMediumMinutes = stress?.int("mediumStressDurationInMillis")?.let(::millisToMinutes),
            stressHighMinutes = stress?.int("highStressDurationInMillis")?.let(::millisToMinutes),
            bodyBattery = bodyBattery?.let {
                BodyBatterySummary(
                    latest = it.int("latestValue"),
                    min = it.int("minValue"),
                    max = it.int("maxValue"),
                    charged = it.int("chargedValue"),
                    drained = it.int("drainedValue"),
                )
            },
            respirationAverage = respiration?.dbl("avgValue"),
            respirationMin = respiration?.dbl("minValue"),
            respirationMax = respiration?.dbl("maxValue"),
            hydrationMl = hydration?.int("consumedInMl"),
            hydrationGoalMl = hydration?.int("goalInMl"),
            moderateIntensityMinutes = intensity?.int("moderate"),
            vigorousIntensityMinutes = intensity?.int("vigorous"),
            intensityGoal = intensity?.int("goal"),
            spo2Average = pulseOx?.dbl("averageSpO2"),
            spo2Lowest = pulseOx?.dbl("lowestSpO2"),
        )
    }

    fun parseSleep(json: String): List<SleepRecord> {
        val array = topLevelArray(json, "sleepSummaries") ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                parseSleepNight(item)?.let(::add)
            }
        }.sortedBy { it.date }
    }

    private fun parseSleepNight(item: JSONObject): SleepRecord? {
        val date = item.str("calendarDate")?.let(::parseDateOrNull) ?: return null
        val overall = item.obj("sleepScores")?.obj("overall")
        return SleepRecord(
            date = date,
            score = overall?.int("value"),
            scoreQualifier = overall?.str("qualifierKey"),
            totalMinutes = item.int("sleepTimeSeconds")?.let(::secondsToWholeMinutes),
            deepMinutes = item.int("deepSleepSeconds")?.let(::secondsToWholeMinutes),
            lightMinutes = item.int("lightSleepSeconds")?.let(::secondsToWholeMinutes),
            remMinutes = item.int("remSleepSeconds")?.let(::secondsToWholeMinutes),
            awakeMinutes = item.int("awakeSleepSeconds")?.let(::secondsToWholeMinutes),
            napMinutes = item.int("napTimeSeconds")?.let(::secondsToWholeMinutes),
            start = item.long("sleepStartTimestampLocal")?.let(::localWallTime),
            end = item.long("sleepEndTimestampLocal")?.let(::localWallTime),
            needMinutes = item.obj("sleepNeed")?.int("actual"),
            avgHeartRate = item.dbl("avgHeartRate"),
            avgStress = item.dbl("avgSleepStress"),
            avgRespiration = item.dbl("averageRespirationValue"),
            awakeCount = item.int("awakeCount"),
        )
    }

    fun parseHrv(json: String): List<HrvRecord> {
        val root = JSONObject(json)
        val array = root.optJSONArray("hrvSummaries") ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val date = item.str("calendarDate")?.let(::parseDateOrNull) ?: continue
                val baseline = item.obj("baseline")
                add(
                    HrvRecord(
                        date = date,
                        lastNightAvg = item.int("lastNightAvg"),
                        weeklyAvg = item.int("weeklyAvg"),
                        fiveMinHigh = item.int("lastNight5MinHigh"),
                        baselineLowUpper = baseline?.int("lowUpper"),
                        baselineBalancedLow = baseline?.int("balancedLow"),
                        baselineBalancedHigh = baseline?.int("balancedUpper"),
                        status = item.str("status"),
                        feedbackPhrase = item.str("feedbackPhrase"),
                    ),
                )
            }
        }.sortedBy { it.date }
    }

    fun parseActivities(json: String): List<ActivityRecord> {
        val array = runCatching { JSONArray(json) }.getOrNull()
            ?: JSONObject(json).optJSONArray("activityList")
            ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                parseActivity(item)?.let(::add)
            }
        }.sortedByDescending { it.start }
    }

    private fun parseActivity(item: JSONObject): ActivityRecord? {
        val id = item.long("activityId") ?: return null
        val start = item.str("startTimeLocal")?.let(::parseLocalDateTime)
            ?: item.long("beginTimestamp")?.let { localWallTime(it) }
            ?: return null
        val type = item.obj("activityType")
        val zones = (1..5).map { item.dbl("hrTimeInZone_$it") ?: 0.0 }
        val typeKey = type?.str("typeKey") ?: "other"
        val cadence = item.dbl("averageRunningCadenceInStepsPerMinute")
            ?: item.dbl("averageBikeCadence")
        return ActivityRecord(
            id = id,
            name = item.str("activityName") ?: "运动",
            typeKey = typeKey,
            typeId = type?.int("typeId"),
            start = start,
            durationSeconds = item.dbl("duration"),
            movingSeconds = item.dbl("movingDuration"),
            elapsedSeconds = item.dbl("elapsedDuration"),
            distanceMeters = item.dbl("distance"),
            calories = item.dbl("calories"),
            averageHeartRate = item.dbl("averageHR"),
            maxHeartRate = item.dbl("maxHR"),
            trainingLoad = item.dbl("activityTrainingLoad"),
            aerobicTrainingEffect = item.dbl("aerobicTrainingEffect"),
            anaerobicTrainingEffect = item.dbl("anaerobicTrainingEffect"),
            trainingEffectLabel = item.str("trainingEffectLabel"),
            hrZoneSeconds = if (zones.any { it > 0.0 }) zones else emptyList(),
            bodyBatteryDelta = item.int("differenceBodyBattery"),
            elevationGainMeters = item.dbl("elevationGain"),
            elevationLossMeters = item.dbl("elevationLoss"),
            averageSpeedMps = item.dbl("averageSpeed"),
            maxSpeedMps = item.dbl("maxSpeed"),
            cadence = cadence,
            averagePowerWatts = item.dbl("avgPower"),
            normalizedPowerWatts = item.dbl("normPower"),
            startLatitude = item.dbl("startLatitude"),
            startLongitude = item.dbl("startLongitude"),
            locationName = item.str("locationName"),
        )
    }

    fun parseHeartRateValues(json: String): List<Pair<Long, Int>> {
        val root = JSONObject(json)
        val values = root.optJSONArray("heartRateValues") ?: return emptyList()
        return buildList {
            for (index in 0 until values.length()) {
                val pair = values.optJSONArray(index) ?: continue
                if (pair.length() < 2 || pair.isNull(0) || pair.isNull(1)) continue
                add(pair.optLong(0) to pair.optInt(1))
            }
        }
    }

    private fun topLevelArray(json: String, fallbackKey: String): JSONArray? {
        val trimmed = json.trim()
        if (trimmed.startsWith("[")) {
            return runCatching { JSONArray(trimmed) }.getOrNull()
        }
        return JSONObject(trimmed).optJSONArray(fallbackKey)
    }

    private fun parseDateOrNull(raw: String): LocalDate? =
        runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()

    private fun parseLocalDateTime(raw: String): LocalDateTime? {
        val normalized = raw.trim()
        return localDateTimeFormats.firstNotNullOfOrNull { formatter ->
            runCatching { LocalDateTime.parse(normalized, formatter) }.getOrNull()
        }
    }

    /** 把 Garmin 的“本地墙上时间 epoch 毫秒”按 UTC 读取为 LocalDateTime。 */
    private fun localWallTime(epochMillis: Long): LocalDateTime =
        Instant.ofEpochMilli(epochMillis).atOffset(ZoneOffset.UTC).toLocalDateTime()

    private fun millisToMinutes(millis: Int): Int = (millis / 60_000.0).roundToInt()

    private fun secondsToWholeMinutes(seconds: Int): Int = (seconds / 60.0).roundToInt()

    // ---- org.json 的可空读取工具 ----

    private fun JSONObject?.obj(key: String): JSONObject? = this?.optJSONObject(key)

    private fun JSONObject?.str(key: String): String? {
        val value = this?.opt(key) ?: return null
        if (value == JSONObject.NULL) return null
        return value.toString().takeIf { it.isNotBlank() }
    }

    private fun JSONObject?.int(key: String): Int? {
        if (this == null || !has(key) || isNull(key)) return null
        val value = opt(key)
        return when (value) {
            is Number -> value.toInt()
            is String -> value.toIntOrNull()
            else -> null
        }
    }

    private fun JSONObject?.long(key: String): Long? {
        if (this == null || !has(key) || isNull(key)) return null
        val value = opt(key)
        return when (value) {
            is Number -> value.toLong()
            is String -> value.toLongOrNull()
            else -> null
        }
    }

    private fun JSONObject?.dbl(key: String): Double? {
        if (this == null || !has(key) || isNull(key)) return null
        val value = opt(key)
        val parsed = when (value) {
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull()
            else -> null
        }
        return parsed?.takeIf { it.isFinite() }
    }
}
