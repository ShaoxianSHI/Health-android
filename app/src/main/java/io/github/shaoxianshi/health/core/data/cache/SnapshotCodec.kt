package io.github.shaoxianshi.health.core.data.cache

import io.github.shaoxianshi.health.core.model.ActivityRecord
import io.github.shaoxianshi.health.core.model.BodyBatteryEvent
import io.github.shaoxianshi.health.core.model.BodyBatteryReport
import io.github.shaoxianshi.health.core.model.BodyBatterySample
import io.github.shaoxianshi.health.core.model.BodyBatterySummary
import io.github.shaoxianshi.health.core.model.DailyHealth
import io.github.shaoxianshi.health.core.model.DateRange
import io.github.shaoxianshi.health.core.model.GeoPoint
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.core.model.HeartRateSample
import io.github.shaoxianshi.health.core.model.HeartRateSeries
import io.github.shaoxianshi.health.core.model.HeartRateZoneConfig
import io.github.shaoxianshi.health.core.model.HrvRecord
import io.github.shaoxianshi.health.core.model.HrvSample
import io.github.shaoxianshi.health.core.model.HrvSeries
import io.github.shaoxianshi.health.core.model.SleepRecord
import io.github.shaoxianshi.health.core.model.SpO2Sample
import io.github.shaoxianshi.health.core.model.SpO2Series
import io.github.shaoxianshi.health.core.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * v0.1 的本机快照格式（单个 JSON 文件）。
 *
 * 数据量只有最近若干天的健康摘要与活动，用一个原子写入的快照文件足够；
 * 等历史范围扩展到一年以上、需要按天分页查询时再迁移到 Room（见设计文档）。
 */
object SnapshotCodec {
    private const val VERSION = 6

    fun encode(snapshot: HealthSnapshot): String {
        return JSONObject().apply {
            put("version", VERSION)
            put("profile", snapshot.profile?.let(::encodeProfile) ?: JSONObject.NULL)
            put("daily", JSONArray(snapshot.daily.map(::encodeDaily)))
            put("sleep", JSONArray(snapshot.sleep.map(::encodeSleep)))
            put("hrv", JSONArray(snapshot.hrv.map(::encodeHrv)))
            put("activities", JSONArray(snapshot.activities.map(::encodeActivity)))
            put("heartRateSeries", JSONArray(snapshot.heartRateSeries.map(::encodeHeartRateSeries)))
            put("spo2Series", JSONArray(snapshot.spo2Series.map(::encodeSpO2Series)))
            put("hrvSeries", JSONArray(snapshot.hrvSeries.map(::encodeHrvSeries)))
            put("bodyBatteryReports", JSONArray(snapshot.bodyBatteryReports.map(::encodeBodyBatteryReport)))
            put("heartRateZones", JSONArray(snapshot.heartRateZones.map(::encodeHeartRateZone)))
            put(
                "loadedRanges",
                JSONArray(
                    snapshot.loadedRanges.map { range ->
                        JSONArray().put(range.from.toString()).put(range.to.toString())
                    },
                ),
            )
            put("loadedFrom", snapshot.loadedFrom?.toString() ?: JSONObject.NULL)
            put("loadedTo", snapshot.loadedTo?.toString() ?: JSONObject.NULL)
            put("syncedAtMillis", snapshot.syncedAtMillis)
        }.toString()
    }

    fun decode(raw: String): HealthSnapshot? = runCatching {
        val root = JSONObject(raw)
        val profile = root.optJSONObject("profile")?.let(::decodeProfile)
        HealthSnapshot(
            profile = profile,
            daily = root.optJSONArray("daily")?.objects().orEmpty().map(::decodeDaily).sortedBy { it.date },
            sleep = root.optJSONArray("sleep")?.objects().orEmpty().map(::decodeSleep).sortedBy { it.date },
            hrv = root.optJSONArray("hrv")?.objects().orEmpty().map(::decodeHrv).sortedBy { it.date },
            activities = root.optJSONArray("activities")?.objects().orEmpty().mapNotNull(::decodeActivity)
                .sortedByDescending { it.start },
            heartRateSeries = root.optJSONArray("heartRateSeries")?.objects().orEmpty()
                .map(::decodeHeartRateSeries)
                .sortedBy { it.date },
            spo2Series = root.optJSONArray("spo2Series")?.objects().orEmpty()
                .map(::decodeSpO2Series)
                .sortedBy { it.date },
            hrvSeries = root.optJSONArray("hrvSeries")?.objects().orEmpty()
                .map(::decodeHrvSeries)
                .sortedBy { it.date },
            bodyBatteryReports = root.optJSONArray("bodyBatteryReports")?.objects().orEmpty()
                .mapNotNull(::decodeBodyBatteryReport)
                .sortedBy { it.date },
            heartRateZones = root.optJSONArray("heartRateZones")?.objects().orEmpty()
                .map(::decodeHeartRateZone),
            loadedRanges = decodeRanges(root.optJSONArray("loadedRanges")),
            loadedFrom = root.optStringOrNull("loadedFrom")?.let(::parseDate),
            loadedTo = root.optStringOrNull("loadedTo")?.let(::parseDate),
            syncedAtMillis = root.optLong("syncedAtMillis", 0L),
        )
    }.getOrNull()

    private fun encodeProfile(profile: UserProfile): JSONObject = JSONObject().apply {
        put("timeZoneId", profile.timeZoneId)
        put("measurementSystem", profile.measurementSystem)
        put("locale", profile.locale)
        put("firstDayOfWeek", profile.firstDayOfWeek.name)
    }

    private fun decodeProfile(json: JSONObject): UserProfile = UserProfile(
        timeZoneId = json.optString("timeZoneId", "UTC"),
        measurementSystem = json.optString("measurementSystem", "metric"),
        locale = json.optString("locale", "zh_CN"),
        firstDayOfWeek = runCatching { DayOfWeek.valueOf(json.optString("firstDayOfWeek")) }
            .getOrDefault(DayOfWeek.MONDAY),
    )

    private fun encodeDaily(item: DailyHealth): JSONObject = JSONObject().apply {
        put("date", item.date.toString())
        putOpt("steps", item.steps)
        putOpt("stepGoal", item.stepGoal)
        putOpt("stepDistanceMeters", item.stepDistanceMeters)
        putOpt("floorsAscended", item.floorsAscended)
        putOpt("floorsGoal", item.floorsGoal)
        putOpt("restingCalories", item.restingCalories)
        putOpt("activeCalories", item.activeCalories)
        putOpt("totalCalories", item.totalCalories)
        putOpt("restingHeartRate", item.restingHeartRate)
        putOpt("minHeartRate", item.minHeartRate)
        putOpt("maxHeartRate", item.maxHeartRate)
        putOpt("stressAverage", item.stressAverage)
        putOpt("stressMax", item.stressMax)
        putOpt("stressQualifier", item.stressQualifier)
        putOpt("stressRestMinutes", item.stressRestMinutes)
        putOpt("stressLowMinutes", item.stressLowMinutes)
        putOpt("stressMediumMinutes", item.stressMediumMinutes)
        putOpt("stressHighMinutes", item.stressHighMinutes)
        put(
            "bodyBattery",
            item.bodyBattery?.let { battery ->
                JSONObject().apply {
                    putOpt("latest", battery.latest)
                    putOpt("min", battery.min)
                    putOpt("max", battery.max)
                    putOpt("charged", battery.charged)
                    putOpt("drained", battery.drained)
                }
            } ?: JSONObject.NULL,
        )
        putOpt("respirationAverage", item.respirationAverage)
        putOpt("respirationMin", item.respirationMin)
        putOpt("respirationMax", item.respirationMax)
        putOpt("hydrationMl", item.hydrationMl)
        putOpt("hydrationGoalMl", item.hydrationGoalMl)
        putOpt("moderateIntensityMinutes", item.moderateIntensityMinutes)
        putOpt("vigorousIntensityMinutes", item.vigorousIntensityMinutes)
        putOpt("intensityGoal", item.intensityGoal)
        putOpt("spo2Average", item.spo2Average)
        putOpt("spo2Lowest", item.spo2Lowest)
    }

    private fun decodeDaily(json: JSONObject): DailyHealth = DailyHealth(
        date = LocalDate.parse(json.getString("date")),
        steps = json.optIntOrNull("steps"),
        stepGoal = json.optIntOrNull("stepGoal"),
        stepDistanceMeters = json.optDoubleOrNull("stepDistanceMeters"),
        floorsAscended = json.optIntOrNull("floorsAscended"),
        floorsGoal = json.optIntOrNull("floorsGoal"),
        restingCalories = json.optIntOrNull("restingCalories"),
        activeCalories = json.optIntOrNull("activeCalories"),
        totalCalories = json.optIntOrNull("totalCalories"),
        restingHeartRate = json.optIntOrNull("restingHeartRate"),
        minHeartRate = json.optIntOrNull("minHeartRate"),
        maxHeartRate = json.optIntOrNull("maxHeartRate"),
        stressAverage = json.optIntOrNull("stressAverage"),
        stressMax = json.optIntOrNull("stressMax"),
        stressQualifier = json.optStringOrNull("stressQualifier"),
        stressRestMinutes = json.optIntOrNull("stressRestMinutes"),
        stressLowMinutes = json.optIntOrNull("stressLowMinutes"),
        stressMediumMinutes = json.optIntOrNull("stressMediumMinutes"),
        stressHighMinutes = json.optIntOrNull("stressHighMinutes"),
        bodyBattery = json.optJSONObject("bodyBattery")?.let { battery ->
            BodyBatterySummary(
                latest = battery.optIntOrNull("latest"),
                min = battery.optIntOrNull("min"),
                max = battery.optIntOrNull("max"),
                charged = battery.optIntOrNull("charged"),
                drained = battery.optIntOrNull("drained"),
            )
        },
        respirationAverage = json.optDoubleOrNull("respirationAverage"),
        respirationMin = json.optDoubleOrNull("respirationMin"),
        respirationMax = json.optDoubleOrNull("respirationMax"),
        hydrationMl = json.optIntOrNull("hydrationMl"),
        hydrationGoalMl = json.optIntOrNull("hydrationGoalMl"),
        moderateIntensityMinutes = json.optIntOrNull("moderateIntensityMinutes"),
        vigorousIntensityMinutes = json.optIntOrNull("vigorousIntensityMinutes"),
        intensityGoal = json.optIntOrNull("intensityGoal"),
        spo2Average = json.optDoubleOrNull("spo2Average"),
        spo2Lowest = json.optDoubleOrNull("spo2Lowest"),
    )

    private fun encodeSleep(item: SleepRecord): JSONObject = JSONObject().apply {
        put("date", item.date.toString())
        putOpt("score", item.score)
        putOpt("scoreQualifier", item.scoreQualifier)
        putOpt("totalMinutes", item.totalMinutes)
        putOpt("deepMinutes", item.deepMinutes)
        putOpt("lightMinutes", item.lightMinutes)
        putOpt("remMinutes", item.remMinutes)
        putOpt("awakeMinutes", item.awakeMinutes)
        putOpt("napMinutes", item.napMinutes)
        putOpt("start", item.start?.toString())
        putOpt("end", item.end?.toString())
        putOpt("needMinutes", item.needMinutes)
        putOpt("avgHeartRate", item.avgHeartRate)
        putOpt("avgStress", item.avgStress)
        putOpt("avgRespiration", item.avgRespiration)
        putOpt("awakeCount", item.awakeCount)
        putOpt("needBaselineMinutes", item.needBaselineMinutes)
        putOpt("nextNeedMinutes", item.nextNeedMinutes)
        putOpt("scoreDurationQualifier", item.scoreDurationQualifier)
        putOpt("scoreStressQualifier", item.scoreStressQualifier)
        putOpt("scoreAwakeQualifier", item.scoreAwakeQualifier)
        putOpt("scoreRestlessnessQualifier", item.scoreRestlessnessQualifier)
        putOpt("spo2Average", item.spo2Average)
        putOpt("spo2Lowest", item.spo2Lowest)
        putOpt("spo2Highest", item.spo2Highest)
        putOpt("breathingDisruptionSeverity", item.breathingDisruptionSeverity)
    }

    private fun decodeSleep(json: JSONObject): SleepRecord = SleepRecord(
        date = LocalDate.parse(json.getString("date")),
        score = json.optIntOrNull("score"),
        scoreQualifier = json.optStringOrNull("scoreQualifier"),
        totalMinutes = json.optIntOrNull("totalMinutes"),
        deepMinutes = json.optIntOrNull("deepMinutes"),
        lightMinutes = json.optIntOrNull("lightMinutes"),
        remMinutes = json.optIntOrNull("remMinutes"),
        awakeMinutes = json.optIntOrNull("awakeMinutes"),
        napMinutes = json.optIntOrNull("napMinutes"),
        start = json.optStringOrNull("start")?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
        end = json.optStringOrNull("end")?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() },
        needMinutes = json.optIntOrNull("needMinutes"),
        avgHeartRate = json.optDoubleOrNull("avgHeartRate"),
        avgStress = json.optDoubleOrNull("avgStress"),
        avgRespiration = json.optDoubleOrNull("avgRespiration"),
        awakeCount = json.optIntOrNull("awakeCount"),
        needBaselineMinutes = json.optIntOrNull("needBaselineMinutes"),
        nextNeedMinutes = json.optIntOrNull("nextNeedMinutes"),
        scoreDurationQualifier = json.optStringOrNull("scoreDurationQualifier"),
        scoreStressQualifier = json.optStringOrNull("scoreStressQualifier"),
        scoreAwakeQualifier = json.optStringOrNull("scoreAwakeQualifier"),
        scoreRestlessnessQualifier = json.optStringOrNull("scoreRestlessnessQualifier"),
        spo2Average = json.optDoubleOrNull("spo2Average"),
        spo2Lowest = json.optDoubleOrNull("spo2Lowest"),
        spo2Highest = json.optDoubleOrNull("spo2Highest"),
        breathingDisruptionSeverity = json.optStringOrNull("breathingDisruptionSeverity"),
    )

    private fun encodeHrv(item: HrvRecord): JSONObject = JSONObject().apply {
        put("date", item.date.toString())
        putOpt("lastNightAvg", item.lastNightAvg)
        putOpt("weeklyAvg", item.weeklyAvg)
        putOpt("fiveMinHigh", item.fiveMinHigh)
        putOpt("baselineLowUpper", item.baselineLowUpper)
        putOpt("baselineBalancedLow", item.baselineBalancedLow)
        putOpt("baselineBalancedHigh", item.baselineBalancedHigh)
        putOpt("status", item.status)
        putOpt("feedbackPhrase", item.feedbackPhrase)
    }

    private fun decodeHrv(json: JSONObject): HrvRecord = HrvRecord(
        date = LocalDate.parse(json.getString("date")),
        lastNightAvg = json.optIntOrNull("lastNightAvg"),
        weeklyAvg = json.optIntOrNull("weeklyAvg"),
        fiveMinHigh = json.optIntOrNull("fiveMinHigh"),
        baselineLowUpper = json.optIntOrNull("baselineLowUpper"),
        baselineBalancedLow = json.optIntOrNull("baselineBalancedLow"),
        baselineBalancedHigh = json.optIntOrNull("baselineBalancedHigh"),
        status = json.optStringOrNull("status"),
        feedbackPhrase = json.optStringOrNull("feedbackPhrase"),
    )

    private fun encodeActivity(item: ActivityRecord): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("name", item.name)
        put("typeKey", item.typeKey)
        putOpt("typeId", item.typeId)
        put("start", item.start.toString())
        putOpt("durationSeconds", item.durationSeconds)
        putOpt("movingSeconds", item.movingSeconds)
        putOpt("elapsedSeconds", item.elapsedSeconds)
        putOpt("distanceMeters", item.distanceMeters)
        putOpt("calories", item.calories)
        putOpt("averageHeartRate", item.averageHeartRate)
        putOpt("maxHeartRate", item.maxHeartRate)
        putOpt("trainingLoad", item.trainingLoad)
        putOpt("aerobicTrainingEffect", item.aerobicTrainingEffect)
        putOpt("anaerobicTrainingEffect", item.anaerobicTrainingEffect)
        putOpt("trainingEffectLabel", item.trainingEffectLabel)
        put("hrZoneSeconds", JSONArray(item.hrZoneSeconds))
        putOpt("bodyBatteryDelta", item.bodyBatteryDelta)
        putOpt("elevationGainMeters", item.elevationGainMeters)
        putOpt("elevationLossMeters", item.elevationLossMeters)
        putOpt("averageSpeedMps", item.averageSpeedMps)
        putOpt("maxSpeedMps", item.maxSpeedMps)
        putOpt("cadence", item.cadence)
        putOpt("averagePowerWatts", item.averagePowerWatts)
        putOpt("normalizedPowerWatts", item.normalizedPowerWatts)
        putOpt("description", item.description)
        putOpt("minHeartRate", item.minHeartRate)
        putOpt("averageMovingSpeedMps", item.averageMovingSpeedMps)
        putOpt("minElevationMeters", item.minElevationMeters)
        putOpt("maxElevationMeters", item.maxElevationMeters)
        putOpt("averageElevationMeters", item.averageElevationMeters)
        putOpt("maxVerticalSpeedMps", item.maxVerticalSpeedMps)
        putOpt("bmrCalories", item.bmrCalories)
        putOpt("waterEstimatedMl", item.waterEstimatedMl)
        putOpt("moderateIntensityMinutes", item.moderateIntensityMinutes)
        putOpt("vigorousIntensityMinutes", item.vigorousIntensityMinutes)
        putOpt("directWorkoutFeel", item.directWorkoutFeel)
        putOpt("directWorkoutRpe", item.directWorkoutRpe)
        putOpt("lapCount", item.lapCount)
        put("detailLoaded", item.detailLoaded)
        // 仅保存运动起点坐标，用于详情页在外部地图中打开运动开始地点。
        putOpt("startLatitude", item.startLatitude)
        putOpt("startLongitude", item.startLongitude)
        putOpt("locationName", item.locationName)
        put("isFavorite", item.isFavorite)
        put("isPr", item.isPr)
        if (item.routePoints.isNotEmpty()) {
            put(
                "routePoints",
                JSONArray().apply {
                    item.routePoints.forEach { point ->
                        put(JSONArray().put(point.latitude).put(point.longitude))
                    }
                },
            )
        }
    }

    private fun decodeActivity(json: JSONObject): ActivityRecord? {
        val start = runCatching { LocalDateTime.parse(json.getString("start")) }.getOrNull() ?: return null
        val zones = json.optJSONArray("hrZoneSeconds")?.let { array ->
            buildList { for (i in 0 until array.length()) add(array.optDouble(i, 0.0)) }
        }.orEmpty()
        return ActivityRecord(
            id = json.getLong("id"),
            name = json.optString("name", "运动"),
            typeKey = json.optString("typeKey", "other"),
            typeId = json.optIntOrNull("typeId"),
            start = start,
            durationSeconds = json.optDoubleOrNull("durationSeconds"),
            movingSeconds = json.optDoubleOrNull("movingSeconds"),
            elapsedSeconds = json.optDoubleOrNull("elapsedSeconds"),
            distanceMeters = json.optDoubleOrNull("distanceMeters"),
            calories = json.optDoubleOrNull("calories"),
            averageHeartRate = json.optDoubleOrNull("averageHeartRate"),
            maxHeartRate = json.optDoubleOrNull("maxHeartRate"),
            trainingLoad = json.optDoubleOrNull("trainingLoad"),
            aerobicTrainingEffect = json.optDoubleOrNull("aerobicTrainingEffect"),
            anaerobicTrainingEffect = json.optDoubleOrNull("anaerobicTrainingEffect"),
            trainingEffectLabel = json.optStringOrNull("trainingEffectLabel"),
            hrZoneSeconds = zones,
            bodyBatteryDelta = json.optIntOrNull("bodyBatteryDelta"),
            elevationGainMeters = json.optDoubleOrNull("elevationGainMeters"),
            elevationLossMeters = json.optDoubleOrNull("elevationLossMeters"),
            averageSpeedMps = json.optDoubleOrNull("averageSpeedMps"),
            maxSpeedMps = json.optDoubleOrNull("maxSpeedMps"),
            cadence = json.optDoubleOrNull("cadence"),
            averagePowerWatts = json.optDoubleOrNull("averagePowerWatts"),
            normalizedPowerWatts = json.optDoubleOrNull("normalizedPowerWatts"),
            description = json.optStringOrNull("description"),
            minHeartRate = json.optDoubleOrNull("minHeartRate"),
            averageMovingSpeedMps = json.optDoubleOrNull("averageMovingSpeedMps"),
            minElevationMeters = json.optDoubleOrNull("minElevationMeters"),
            maxElevationMeters = json.optDoubleOrNull("maxElevationMeters"),
            averageElevationMeters = json.optDoubleOrNull("averageElevationMeters"),
            maxVerticalSpeedMps = json.optDoubleOrNull("maxVerticalSpeedMps"),
            bmrCalories = json.optDoubleOrNull("bmrCalories"),
            waterEstimatedMl = json.optDoubleOrNull("waterEstimatedMl"),
            moderateIntensityMinutes = json.optIntOrNull("moderateIntensityMinutes"),
            vigorousIntensityMinutes = json.optIntOrNull("vigorousIntensityMinutes"),
            directWorkoutFeel = json.optIntOrNull("directWorkoutFeel"),
            directWorkoutRpe = json.optIntOrNull("directWorkoutRpe"),
            lapCount = json.optIntOrNull("lapCount"),
            detailLoaded = json.optBoolean("detailLoaded", false),
            startLatitude = json.optDoubleOrNull("startLatitude"),
            startLongitude = json.optDoubleOrNull("startLongitude"),
            locationName = json.optStringOrNull("locationName"),
            isFavorite = json.optBoolean("isFavorite", false),
            isPr = json.optBoolean("isPr", false),
            routePoints = json.optJSONArray("routePoints")?.let { array ->
                buildList {
                    for (i in 0 until array.length()) {
                        val pair = array.optJSONArray(i) ?: continue
                        if (pair.length() < 2) continue
                        val lat = pair.optDouble(0)
                        val lon = pair.optDouble(1)
                        if (lat.isFinite() && lon.isFinite()) {
                            add(GeoPoint(latitude = lat, longitude = lon))
                        }
                    }
                }
            }.orEmpty(),
        )
    }

    private fun encodeHeartRateSeries(series: HeartRateSeries): JSONObject = JSONObject().apply {
        put("date", series.date.toString())
        putOpt("minHeartRate", series.minHeartRate)
        putOpt("maxHeartRate", series.maxHeartRate)
        putOpt("restingHeartRate", series.restingHeartRate)
        put(
            "samples",
            JSONArray().apply {
                series.samples.forEach { sample ->
                    put(JSONArray().put(sample.timestampMillis).put(sample.bpm))
                }
            },
        )
    }

    private fun decodeHeartRateSeries(json: JSONObject): HeartRateSeries = HeartRateSeries(
        date = LocalDate.parse(json.getString("date")),
        minHeartRate = json.optIntOrNull("minHeartRate"),
        maxHeartRate = json.optIntOrNull("maxHeartRate"),
        restingHeartRate = json.optIntOrNull("restingHeartRate"),
        samples = json.optJSONArray("samples")?.let { array ->
            buildList {
                for (i in 0 until array.length()) {
                    val pair = array.optJSONArray(i) ?: continue
                    if (pair.length() < 2) continue
                    add(HeartRateSample(timestampMillis = pair.optLong(0), bpm = pair.optInt(1)))
                }
            }
        }.orEmpty(),
    )

    private fun encodeSpO2Series(series: SpO2Series): JSONObject = JSONObject().apply {
        put("date", series.date.toString())
        putOpt("average", series.average)
        putOpt("lowest", series.lowest)
        putOpt("latest", series.latest)
        putOpt("sleepAverage", series.sleepAverage)
        putOpt("sevenDayAverage", series.sevenDayAverage)
        put(
            "samples",
            JSONArray().apply {
                series.samples.forEach { sample ->
                    put(
                        JSONArray().apply {
                            put(sample.timestampMillis)
                            put(sample.spo2)
                            if (sample.altitudeMeters != null) {
                                put(sample.altitudeMeters)
                            }
                        },
                    )
                }
            },
        )
    }

    private fun decodeSpO2Series(json: JSONObject): SpO2Series = SpO2Series(
        date = LocalDate.parse(json.getString("date")),
        average = json.optDoubleOrNull("average"),
        lowest = json.optDoubleOrNull("lowest"),
        latest = json.optDoubleOrNull("latest"),
        sleepAverage = json.optDoubleOrNull("sleepAverage"),
        sevenDayAverage = json.optDoubleOrNull("sevenDayAverage"),
        samples = json.optJSONArray("samples")?.let { array ->
            buildList {
                for (i in 0 until array.length()) {
                    val triple = array.optJSONArray(i) ?: continue
                    if (triple.length() < 2) continue
                    val spo2 = triple.optDouble(1).takeIf { it.isFinite() } ?: continue
                    val altitude = if (triple.length() > 2 && !triple.isNull(2)) {
                        triple.optDouble(2).takeIf { it.isFinite() }
                    } else {
                        null
                    }
                    add(
                        SpO2Sample(
                            timestampMillis = triple.optLong(0),
                            spo2 = spo2,
                            altitudeMeters = altitude,
                        ),
                    )
                }
            }
        }.orEmpty(),
    )

    private fun encodeHrvSeries(series: HrvSeries): JSONObject = JSONObject().apply {
        put("date", series.date.toString())
        put(
            "samples",
            JSONArray().apply {
                series.samples.forEach { sample ->
                    put(JSONArray().put(sample.timestampMillis).put(sample.value))
                }
            },
        )
    }

    private fun decodeHrvSeries(json: JSONObject): HrvSeries = HrvSeries(
        date = LocalDate.parse(json.getString("date")),
        samples = json.optJSONArray("samples")?.let { array ->
            buildList {
                for (i in 0 until array.length()) {
                    val pair = array.optJSONArray(i) ?: continue
                    if (pair.length() < 2) continue
                    add(HrvSample(timestampMillis = pair.optLong(0), value = pair.optInt(1)))
                }
            }
        }.orEmpty(),
    )

    private fun encodeBodyBatteryReport(report: BodyBatteryReport): JSONObject = JSONObject().apply {
        put("date", report.date.toString())
        putOpt("charged", report.charged)
        putOpt("drained", report.drained)
        put(
            "samples",
            JSONArray().apply {
                report.samples.forEach { sample ->
                    put(JSONArray().put(sample.timestampMillis).put(sample.level))
                }
            },
        )
        put(
            "events",
            JSONArray().apply {
                report.events.forEach { event ->
                    put(
                        JSONObject().apply {
                            put("eventType", event.eventType)
                            putOpt("startTimeMillis", event.startTimeMillis)
                            putOpt("durationMillis", event.durationMillis)
                            putOpt("impact", event.impact)
                            putOpt("activityName", event.activityName)
                            putOpt("activityType", event.activityType)
                        },
                    )
                }
            },
        )
    }

    private fun decodeBodyBatteryReport(json: JSONObject): BodyBatteryReport? {
        val date = parseDate(json.optString("date")) ?: return null
        return BodyBatteryReport(
            date = date,
            charged = json.optIntOrNull("charged"),
            drained = json.optIntOrNull("drained"),
            samples = json.optJSONArray("samples")?.let { array ->
                buildList {
                    for (i in 0 until array.length()) {
                        val pair = array.optJSONArray(i) ?: continue
                        if (pair.length() < 2) continue
                        val timestamp = pair.optLong(0)
                        if (timestamp > 0L) add(BodyBatterySample(timestamp, pair.optInt(1)))
                    }
                }
            }.orEmpty(),
            events = json.optJSONArray("events")?.objects().orEmpty().mapNotNull { event ->
                val type = event.optStringOrNull("eventType") ?: return@mapNotNull null
                BodyBatteryEvent(
                    eventType = type,
                    startTimeMillis = event.optLongOrNull("startTimeMillis"),
                    durationMillis = event.optLongOrNull("durationMillis"),
                    impact = event.optIntOrNull("impact"),
                    activityName = event.optStringOrNull("activityName"),
                    activityType = event.optStringOrNull("activityType"),
                )
            },
        )
    }

    private fun encodeHeartRateZone(zone: HeartRateZoneConfig): JSONObject = JSONObject().apply {
        put("sport", zone.sport)
        putOpt("trainingMethod", zone.trainingMethod)
        putOpt("maxHeartRate", zone.maxHeartRate)
        putOpt("restingHeartRate", zone.restingHeartRate)
        putOpt("lactateThresholdHeartRate", zone.lactateThresholdHeartRate)
        put("zoneFloors", JSONArray(zone.zoneFloors))
    }

    private fun decodeHeartRateZone(json: JSONObject): HeartRateZoneConfig = HeartRateZoneConfig(
        sport = json.optString("sport", "DEFAULT"),
        trainingMethod = json.optStringOrNull("trainingMethod"),
        maxHeartRate = json.optIntOrNull("maxHeartRate"),
        restingHeartRate = json.optIntOrNull("restingHeartRate"),
        lactateThresholdHeartRate = json.optIntOrNull("lactateThresholdHeartRate"),
        zoneFloors = json.optJSONArray("zoneFloors")?.let { array ->
            buildList { for (i in 0 until array.length()) add(array.optInt(i)) }
        }.orEmpty(),
    )

    private fun decodeRanges(array: JSONArray?): List<DateRange> {
        if (array == null) return emptyList()
        val result = mutableListOf<DateRange>()
        for (i in 0 until array.length()) {
            val pair = array.optJSONArray(i) ?: continue
            val from = parseDate(pair.optString(0)) ?: continue
            val to = parseDate(pair.optString(1)) ?: continue
            result += DateRange(from, to)
        }
        return result
    }

    private fun parseDate(raw: String): LocalDate? =
        runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()

    private fun JSONObject.putOpt(key: String, value: Any?) {
        put(key, value ?: JSONObject.NULL)
    }

    private fun JSONArray.objects(): List<JSONObject> =
        buildList { for (i in 0 until length()) optJSONObject(i)?.let(::add) }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val value = optDouble(key)
        return value.takeIf { it.isFinite() }
    }
}
