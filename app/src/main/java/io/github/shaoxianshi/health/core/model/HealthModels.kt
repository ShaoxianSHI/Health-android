package io.github.shaoxianshi.health.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt

data class UserProfile(
    val timeZoneId: String = "UTC",
    val measurementSystem: String = "metric",
    val locale: String = "zh_CN",
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
) {
    val zoneId: ZoneId
        get() = runCatching { ZoneId.of(timeZoneId) }.getOrDefault(ZoneId.systemDefault())

    val usesImperialUnits: Boolean
        get() = measurementSystem.equals("statute_us", ignoreCase = true) ||
            measurementSystem.equals("imperial", ignoreCase = true)
}

data class BodyBatterySummary(
    val latest: Int? = null,
    val min: Int? = null,
    val max: Int? = null,
    val charged: Int? = null,
    val drained: Int? = null,
)

data class DailyHealth(
    val date: LocalDate,
    val steps: Int? = null,
    val stepGoal: Int? = null,
    val stepDistanceMeters: Double? = null,
    val floorsAscended: Int? = null,
    val floorsGoal: Int? = null,
    val restingCalories: Int? = null,
    val activeCalories: Int? = null,
    val totalCalories: Int? = null,
    val restingHeartRate: Int? = null,
    val minHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val stressAverage: Int? = null,
    val stressMax: Int? = null,
    val stressQualifier: String? = null,
    val stressRestMinutes: Int? = null,
    val stressLowMinutes: Int? = null,
    val stressMediumMinutes: Int? = null,
    val stressHighMinutes: Int? = null,
    val bodyBattery: BodyBatterySummary? = null,
    val respirationAverage: Double? = null,
    val respirationMin: Double? = null,
    val respirationMax: Double? = null,
    val hydrationMl: Int? = null,
    val hydrationGoalMl: Int? = null,
    val moderateIntensityMinutes: Int? = null,
    val vigorousIntensityMinutes: Int? = null,
    val intensityGoal: Int? = null,
    val spo2Average: Double? = null,
    val spo2Lowest: Double? = null,
) {
    /** 当天原始中高强度分钟数（不高强度 ×2），用于“中等 / 高强度”分项展示。 */
    val intensityMinutesRaw: Int?
        get() = if (moderateIntensityMinutes == null && vigorousIntensityMinutes == null) {
            null
        } else {
            (moderateIntensityMinutes ?: 0) + (vigorousIntensityMinutes ?: 0)
        }

    /** Garmin 规则：高强度分钟按 2 倍计入每周强度目标。 */
    val intensityMinutesWeighted: Int?
        get() = if (moderateIntensityMinutes == null && vigorousIntensityMinutes == null) {
            null
        } else {
            (moderateIntensityMinutes ?: 0) + 2 * (vigorousIntensityMinutes ?: 0)
        }

    val hasAnyData: Boolean
        get() = steps != null || restingHeartRate != null || stressAverage != null ||
            bodyBattery?.latest != null || respirationAverage != null

    fun kmDistance(imperial: Boolean): Double? {
        val meters = stepDistanceMeters ?: return null
        return if (imperial) meters / 1609.344 else meters / 1000.0
    }
}

data class SleepRecord(
    val date: LocalDate,
    val score: Int? = null,
    val scoreQualifier: String? = null,
    val totalMinutes: Int? = null,
    val deepMinutes: Int? = null,
    val lightMinutes: Int? = null,
    val remMinutes: Int? = null,
    val awakeMinutes: Int? = null,
    val napMinutes: Int? = null,
    val start: LocalDateTime? = null,
    val end: LocalDateTime? = null,
    val needMinutes: Int? = null,
    val avgHeartRate: Double? = null,
    val avgStress: Double? = null,
    val avgRespiration: Double? = null,
    val awakeCount: Int? = null,
    val needBaselineMinutes: Int? = null,
    val nextNeedMinutes: Int? = null,
    val scoreDurationQualifier: String? = null,
    val scoreStressQualifier: String? = null,
    val scoreAwakeQualifier: String? = null,
    val scoreRestlessnessQualifier: String? = null,
    val spo2Average: Double? = null,
    val spo2Lowest: Double? = null,
    val spo2Highest: Double? = null,
    val breathingDisruptionSeverity: String? = null,
) {
    val stageTotalMinutes: Int
        get() = (deepMinutes ?: 0) + (lightMinutes ?: 0) + (remMinutes ?: 0) + (awakeMinutes ?: 0)

    fun stageFraction(minutes: Int?): Float {
        val total = stageTotalMinutes
        if (total <= 0 || minutes == null) return 0f
        return minutes.toFloat() / total.toFloat()
    }
}

data class HrvRecord(
    val date: LocalDate,
    val lastNightAvg: Int? = null,
    val weeklyAvg: Int? = null,
    val fiveMinHigh: Int? = null,
    val baselineLowUpper: Int? = null,
    val baselineBalancedLow: Int? = null,
    val baselineBalancedHigh: Int? = null,
    val status: String? = null,
    val feedbackPhrase: String? = null,
)

data class HrvBaseline(
    val lowUpper: Int?,
    val balancedLow: Int?,
    val balancedHigh: Int?,
)

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
)

data class ActivityDetailPatch(
    val description: String? = null,
    val minHeartRate: Double? = null,
    val averageMovingSpeedMps: Double? = null,
    val minElevationMeters: Double? = null,
    val maxElevationMeters: Double? = null,
    val averageElevationMeters: Double? = null,
    val maxVerticalSpeedMps: Double? = null,
    val bmrCalories: Double? = null,
    val waterEstimatedMl: Double? = null,
    val moderateIntensityMinutes: Int? = null,
    val vigorousIntensityMinutes: Int? = null,
    val directWorkoutFeel: Int? = null,
    val directWorkoutRpe: Int? = null,
    val lapCount: Int? = null,
)

data class ActivityRecord(
    val id: Long,
    val name: String,
    val typeKey: String,
    val typeId: Int? = null,
    val start: LocalDateTime,
    val durationSeconds: Double? = null,
    val movingSeconds: Double? = null,
    val elapsedSeconds: Double? = null,
    val distanceMeters: Double? = null,
    val calories: Double? = null,
    val averageHeartRate: Double? = null,
    val maxHeartRate: Double? = null,
    val trainingLoad: Double? = null,
    val aerobicTrainingEffect: Double? = null,
    val anaerobicTrainingEffect: Double? = null,
    val trainingEffectLabel: String? = null,
    val hrZoneSeconds: List<Double> = emptyList(),
    val bodyBatteryDelta: Int? = null,
    val elevationGainMeters: Double? = null,
    val elevationLossMeters: Double? = null,
    val averageSpeedMps: Double? = null,
    val maxSpeedMps: Double? = null,
    val cadence: Double? = null,
    val averagePowerWatts: Double? = null,
    val normalizedPowerWatts: Double? = null,
    val description: String? = null,
    val minHeartRate: Double? = null,
    val averageMovingSpeedMps: Double? = null,
    val minElevationMeters: Double? = null,
    val maxElevationMeters: Double? = null,
    val averageElevationMeters: Double? = null,
    val maxVerticalSpeedMps: Double? = null,
    val bmrCalories: Double? = null,
    val waterEstimatedMl: Double? = null,
    val moderateIntensityMinutes: Int? = null,
    val vigorousIntensityMinutes: Int? = null,
    val directWorkoutFeel: Int? = null,
    val directWorkoutRpe: Int? = null,
    val lapCount: Int? = null,
    val detailLoaded: Boolean = false,
    val startLatitude: Double? = null,
    val startLongitude: Double? = null,
    val locationName: String? = null,
    val isFavorite: Boolean = false,
    val isPr: Boolean = false,
    val routePoints: List<GeoPoint> = emptyList(),
) {
    val date: LocalDate get() = start.toLocalDate()

    val intensityMinutesWeighted: Int?
        get() = if (moderateIntensityMinutes == null && vigorousIntensityMinutes == null) {
            null
        } else {
            (moderateIntensityMinutes ?: 0) + 2 * (vigorousIntensityMinutes ?: 0)
        }

    fun withDetail(detail: ActivityDetailPatch): ActivityRecord = copy(
        description = detail.description ?: description,
        minHeartRate = detail.minHeartRate ?: minHeartRate,
        averageMovingSpeedMps = detail.averageMovingSpeedMps ?: averageMovingSpeedMps,
        minElevationMeters = detail.minElevationMeters ?: minElevationMeters,
        maxElevationMeters = detail.maxElevationMeters ?: maxElevationMeters,
        averageElevationMeters = detail.averageElevationMeters ?: averageElevationMeters,
        maxVerticalSpeedMps = detail.maxVerticalSpeedMps ?: maxVerticalSpeedMps,
        bmrCalories = detail.bmrCalories ?: bmrCalories,
        waterEstimatedMl = detail.waterEstimatedMl ?: waterEstimatedMl,
        moderateIntensityMinutes = detail.moderateIntensityMinutes ?: moderateIntensityMinutes,
        vigorousIntensityMinutes = detail.vigorousIntensityMinutes ?: vigorousIntensityMinutes,
        directWorkoutFeel = detail.directWorkoutFeel ?: directWorkoutFeel,
        directWorkoutRpe = detail.directWorkoutRpe ?: directWorkoutRpe,
        lapCount = detail.lapCount ?: lapCount,
        detailLoaded = true,
    )

    val hasHeartRateZones: Boolean
        get() = hrZoneSeconds.isNotEmpty() && hrZoneSeconds.sum() > 0.0

    val hasStartCoordinates: Boolean
        get() {
            val lat = startLatitude ?: return false
            val lon = startLongitude ?: return false
            if (lat == 0.0 && lon == 0.0) return false
            return lat in -90.0..90.0 && lon in -180.0..180.0
        }
}

data class HeartRateSample(
    val timestampMillis: Long,
    val bpm: Int,
)

data class HeartRateSeries(
    val date: LocalDate,
    val minHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val restingHeartRate: Int? = null,
    val samples: List<HeartRateSample> = emptyList(),
)

data class SpO2Sample(
    val timestampMillis: Long,
    val spo2: Double,
    val altitudeMeters: Double? = null,
)

data class SpO2Series(
    val date: LocalDate,
    val average: Double? = null,
    val lowest: Double? = null,
    val latest: Double? = null,
    val sleepAverage: Double? = null,
    val sevenDayAverage: Double? = null,
    val samples: List<SpO2Sample> = emptyList(),
)

data class HrvSample(
    val timestampMillis: Long,
    val value: Int,
)

data class HrvSeries(
    val date: LocalDate,
    val samples: List<HrvSample> = emptyList(),
)

data class BodyBatterySample(
    val timestampMillis: Long,
    val level: Int,
)

data class BodyBatteryEvent(
    val eventType: String,
    val startTimeMillis: Long? = null,
    val durationMillis: Long? = null,
    val impact: Int? = null,
    val activityName: String? = null,
    val activityType: String? = null,
)

data class BodyBatteryReport(
    val date: LocalDate,
    val charged: Int? = null,
    val drained: Int? = null,
    val samples: List<BodyBatterySample> = emptyList(),
    val events: List<BodyBatteryEvent> = emptyList(),
)

data class HeartRateZoneConfig(
    val sport: String = "DEFAULT",
    val trainingMethod: String? = null,
    val maxHeartRate: Int? = null,
    val restingHeartRate: Int? = null,
    val lactateThresholdHeartRate: Int? = null,
    val zoneFloors: List<Int> = emptyList(),
)

data class DateRange(
    val from: LocalDate,
    val to: LocalDate,
) {
    fun contains(fromDate: LocalDate, toDate: LocalDate): Boolean =
        !fromDate.isBefore(from) && !toDate.isAfter(to)

    fun overlapsOrTouches(other: DateRange): Boolean =
        !other.from.isAfter(to.plusDays(1)) && !other.to.isBefore(from.minusDays(1))
}

data class HealthSnapshot(
    val profile: UserProfile? = null,
    val daily: List<DailyHealth> = emptyList(),
    val sleep: List<SleepRecord> = emptyList(),
    val hrv: List<HrvRecord> = emptyList(),
    val activities: List<ActivityRecord> = emptyList(),
    val heartRateSeries: List<HeartRateSeries> = emptyList(),
    val spo2Series: List<SpO2Series> = emptyList(),
    val hrvSeries: List<HrvSeries> = emptyList(),
    val bodyBatteryReports: List<BodyBatteryReport> = emptyList(),
    val heartRateZones: List<HeartRateZoneConfig> = emptyList(),
    val loadedRanges: List<DateRange> = emptyList(),
    val loadedFrom: LocalDate? = null,
    val loadedTo: LocalDate? = null,
    val syncedAtMillis: Long = 0L,
) {
    fun dailyOn(date: LocalDate): DailyHealth? = daily.firstOrNull { it.date == date }
    fun sleepOn(date: LocalDate): SleepRecord? = sleep.firstOrNull { it.date == date }
    fun hrvOn(date: LocalDate): HrvRecord? = hrv.firstOrNull { it.date == date }
    fun activitiesOn(date: LocalDate): List<ActivityRecord> = activities.filter { it.date == date }
    fun activity(id: Long): ActivityRecord? = activities.firstOrNull { it.id == id }
    fun heartRateOn(date: LocalDate): HeartRateSeries? =
        heartRateSeries.firstOrNull { it.date == date }
    fun spo2SeriesOn(date: LocalDate): SpO2Series? =
        spo2Series.firstOrNull { it.date == date }
    fun hrvSeriesOn(date: LocalDate): HrvSeries? =
        hrvSeries.firstOrNull { it.date == date }
    fun bodyBatteryOn(date: LocalDate): BodyBatteryReport? =
        bodyBatteryReports.firstOrNull { it.date == date }

    fun heartRateZonesFor(sport: String): HeartRateZoneConfig? =
        heartRateZones.firstOrNull { it.sport.equals(sport, ignoreCase = true) }
            ?: heartRateZones.firstOrNull { it.sport.equals("DEFAULT", ignoreCase = true) }
            ?: heartRateZones.firstOrNull()

    fun covers(from: LocalDate, to: LocalDate): Boolean =
        loadedRanges.any { it.contains(from, to) }

    fun latestDaily(): DailyHealth? = daily.lastOrNull()
    fun latestSleep(): SleepRecord? = sleep.lastOrNull()
    fun latestHrv(): HrvRecord? = hrv.lastOrNull()

    /** 截至 [date]（含）的最近 [days] 天每日数据，按日期升序。 */
    fun recentDaily(date: LocalDate, days: Int): List<DailyHealth> {
        val from = date.minusDays((days - 1).toLong())
        return daily.filter { !it.date.isBefore(from) && !it.date.isAfter(date) }
    }

    fun hrvBaseline(): HrvBaseline? {
        val record = latestHrv() ?: return null
        return HrvBaseline(
            lowUpper = record.baselineLowUpper,
            balancedLow = record.baselineBalancedLow,
            balancedHigh = record.baselineBalancedHigh,
        )
    }
}

internal fun secondsToMinutes(seconds: Double?): Int? =
    seconds?.let { (it / 60.0).roundToInt() }
