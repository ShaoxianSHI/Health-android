package io.github.shaoxianshi.health.core.data.garmin

import io.github.shaoxianshi.health.core.model.BodyBatterySummary
import io.github.shaoxianshi.health.core.model.GeoPoint
import io.github.shaoxianshi.health.core.model.HealthSnapshot
import io.github.shaoxianshi.health.core.model.UserProfile
import io.github.shaoxianshi.health.core.data.cache.SnapshotCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class GarminParserTest {
    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/$name")) { "Missing fixture $name" }.readText()

    @Test
    fun profileParsesTimezoneAndWeekStart() {
        val profile = GarminParser.parseProfile(fixture("profile.json"))
        assertEquals("Asia/Hong_Kong", profile.timeZoneId)
        assertEquals("metric", profile.measurementSystem)
        assertEquals("zh_CN", profile.locale)
        assertEquals(DayOfWeek.SUNDAY, profile.firstDayOfWeek)
        assertFalse(profile.usesImperialUnits)
    }

    @Test
    fun dailySummariesParseNestedFieldsAndKeepMissingValuesNull() {
        val daily = GarminParser.parseDailySummaries(fixture("summaries.json"))
        assertEquals(2, daily.size)
        assertEquals(LocalDate.of(2026, 12, 13), daily[0].date)
        assertEquals(LocalDate.of(2026, 12, 14), daily[1].date)

        val older = daily[0]
        assertEquals(813, older.steps)
        assertEquals(3860, older.stepGoal)
        assertEquals(31, older.bodyBattery?.latest)
        assertEquals(500, older.hydrationMl)
        assertEquals(0, older.intensityMinutesWeighted)
        assertNull(older.floorsAscended)
        assertNull(older.spo2Average)

        val latest = daily[1]
        assertEquals(2208, latest.steps)
        assertEquals(3250, latest.stepGoal)
        assertEquals(1778.0, latest.stepDistanceMeters!!, 0.001)
        assertEquals(3, latest.floorsAscended)
        assertEquals(1543, latest.restingCalories)
        assertEquals(335, latest.activeCalories)
        assertEquals(1878, latest.totalCalories)
        assertEquals(51, latest.restingHeartRate)
        assertEquals(50, latest.minHeartRate)
        assertEquals(150, latest.maxHeartRate)
        assertEquals(38, latest.stressAverage)
        assertEquals(92, latest.stressMax)
        assertEquals("balanced", latest.stressQualifier)
        assertEquals(443, latest.stressRestMinutes)
        assertEquals(119, latest.stressLowMinutes)
        assertEquals(322, latest.stressMediumMinutes)
        assertEquals(55, latest.stressHighMinutes)
        assertEquals(BodyBatterySummary(22, 22, 84, 53, 62), latest.bodyBattery)
        assertEquals(16.0, latest.respirationAverage!!, 0.001)
        assertEquals(7.0, latest.respirationMin!!, 0.001)
        assertEquals(23.0, latest.respirationMax!!, 0.001)
        assertEquals(0, latest.hydrationMl)
        assertEquals(3173, latest.hydrationGoalMl)
        assertEquals(2, latest.moderateIntensityMinutes)
        assertEquals(21, latest.vigorousIntensityMinutes)
        assertEquals(23, latest.intensityMinutesRaw)
        assertEquals(44, latest.intensityMinutesWeighted)
        assertEquals(150, latest.intensityGoal)
        // 真实响应里 pulseOx 可能只有海拔，没有血氧：必须保持 null，而不是 0。
        assertNull(latest.spo2Average)
        assertNull(latest.spo2Lowest)
        assertEquals(1.778, latest.kmDistance(imperial = false)!!, 0.001)
        assertEquals(1.1048, latest.kmDistance(imperial = true)!!, 0.001)
    }

    @Test
    fun sleepParsesStagesScoresAndLocalWallTime() {
        val sleep = GarminParser.parseSleep(fixture("sleep.json"))
        assertEquals(2, sleep.size)
        assertEquals(LocalDate.of(2026, 12, 13), sleep[0].date)
        assertEquals(LocalDate.of(2026, 12, 14), sleep[1].date)

        val older = sleep[0]
        assertEquals(398, older.totalMinutes)
        assertEquals(10, older.napMinutes)

        val latest = sleep[1]
        assertEquals(349, latest.totalMinutes)
        assertEquals(139, latest.deepMinutes)
        assertEquals(147, latest.lightMinutes)
        assertEquals(63, latest.remMinutes)
        assertEquals(27, latest.awakeMinutes)
        assertEquals(72, latest.score)
        assertEquals("FAIR", latest.scoreQualifier)
        assertEquals(530, latest.needMinutes)
        assertEquals(56.0, latest.avgHeartRate!!, 0.001)
        assertEquals(15.0, latest.avgRespiration!!, 0.001)
        assertEquals(LocalDateTime.of(2026, 12, 14, 1, 5, 4), latest.start)
        assertEquals(LocalDateTime.of(2026, 12, 14, 7, 21, 4), latest.end)
        assertEquals(376, latest.stageTotalMinutes)
        assertEquals(480, latest.needBaselineMinutes)
        assertEquals(540, latest.nextNeedMinutes)
        assertEquals("FAIR", latest.scoreDurationQualifier)
        assertEquals("GOOD", latest.scoreStressQualifier)
        assertEquals("GOOD", latest.scoreAwakeQualifier)
        assertEquals("FAIR", latest.scoreRestlessnessQualifier)
        assertEquals(96.5, latest.spo2Average!!, 0.001)
        assertEquals(93.0, latest.spo2Lowest!!, 0.001)
        assertEquals(99.0, latest.spo2Highest!!, 0.001)
        assertEquals("LOW", latest.breathingDisruptionSeverity)
        assertNull(older.needBaselineMinutes)
        assertNull(older.scoreDurationQualifier)
    }

    @Test
    fun hrvParsesSummaryAndBaseline() {
        val hrv = GarminParser.parseHrv(fixture("hrv.json"))
        assertEquals(2, hrv.size)
        assertNull(hrv[0].lastNightAvg)
        val latest = hrv[1]
        assertEquals(LocalDate.of(2026, 12, 14), latest.date)
        assertEquals(46, latest.lastNightAvg)
        assertEquals(40, latest.weeklyAvg)
        assertEquals(85, latest.fiveMinHigh)
        assertEquals(36, latest.baselineLowUpper)
        assertEquals(37, latest.baselineBalancedLow)
        assertEquals(45, latest.baselineBalancedHigh)
        assertEquals("BALANCED", latest.status)
        assertEquals("HRV_BALANCED_6", latest.feedbackPhrase)
    }

    @Test
    fun activitiesParseZonesAndAreSortedNewestFirst() {
        val activities = GarminParser.parseActivities(fixture("activities.json"))
        assertEquals(3, activities.size)
        assertEquals(listOf(900002L, 900001L, 900003L), activities.map { it.id })

        val ride = activities[0]
        assertEquals("cycling", ride.typeKey)
        assertEquals(LocalDateTime.of(2026, 12, 14, 20, 7, 30), ride.start)
        assertEquals(3866.1, ride.distanceMeters!!, 0.01)
        assertEquals(931.93, ride.durationSeconds!!, 0.01)
        assertEquals(141.0, ride.calories!!, 0.01)
        assertEquals(122.0, ride.averageHeartRate!!, 0.01)
        assertEquals(-1, ride.bodyBatteryDelta)
        assertEquals(1.4, ride.aerobicTrainingEffect!!, 0.01)
        assertEquals("RECOVERY", ride.trainingEffectLabel)
        assertTrue(ride.hasHeartRateZones)
        assertEquals(231.0, ride.hrZoneSeconds[0], 0.01)
        assertEquals(0.0, ride.hrZoneSeconds[4], 0.01)
        assertTrue(ride.isFavorite)
        assertTrue(ride.isPr)
        assertEquals(22.5431, ride.startLatitude!!, 0.0001)
        assertEquals(114.0579, ride.startLongitude!!, 0.0001)
        assertTrue(ride.hasStartCoordinates)

        val run = activities[1]
        assertEquals("running", run.typeKey)
        assertEquals(LocalDate.of(2026, 12, 13), run.date)
        assertFalse(run.hasHeartRateZones)
        assertTrue(run.isFavorite)
        assertTrue(run.isPr)

        val strength = activities[2]
        assertNull(strength.distanceMeters)
        assertNull(strength.averageSpeedMps)
        assertFalse(strength.isFavorite)
        assertFalse(strength.isPr)
        assertFalse(strength.hasStartCoordinates)
    }

    @Test
    fun intradaySeriesParseSamplesAndSkipMissingValues() {
        val spo2 = GarminParser.parseSpo2Series(fixture("spo2.json"), LocalDate.of(2026, 12, 1))
        assertEquals(LocalDate.of(2026, 12, 14), spo2.date)
        assertNull(spo2.average)
        assertEquals(listOf(96.0, 98.0, 97.0), spo2.samples.map { it.spo2 })
        assertEquals(50.0, spo2.samples[0].altitudeMeters!!, 0.001)
        assertNull(spo2.samples[1].altitudeMeters)

        val hrv = GarminParser.parseHrvSeries(fixture("hrv_detail.json"), LocalDate.of(2026, 12, 1))
        assertEquals(LocalDate.of(2026, 12, 14), hrv.date)
        assertEquals(listOf(42, 50), hrv.samples.map { it.value })
        assertEquals(1_797_203_100_000L, hrv.samples[0].timestampMillis)
    }

    @Test
    fun heartRateSeriesParsesSummaryAndSkipsMissingSamples() {
        val series = GarminParser.parseHeartRateSeries(
            fixture("heart_rate.json"),
            LocalDate.of(2026, 12, 1),
        )
        assertEquals(LocalDate.of(2026, 12, 14), series.date)
        assertEquals(48, series.minHeartRate)
        assertEquals(106, series.maxHeartRate)
        assertEquals(55, series.restingHeartRate)
        assertEquals(3, series.samples.size)
        assertEquals(1797210000000L, series.samples[0].timestampMillis)
        assertEquals(60, series.samples[0].bpm)
        assertEquals(70, series.samples[2].bpm)
    }

    @Test
    fun activityDetailPatchEnrichesExistingRecord() {
        val existing = GarminParser.parseActivities(fixture("activities.json")).first { it.id == 900002L }
        assertFalse(existing.detailLoaded)
        assertNull(existing.directWorkoutRpe)

        val patch = GarminParser.parseActivityDetail(fixture("activity_detail.json"))
        val enriched = existing.withDetail(patch)
        assertTrue(enriched.detailLoaded)
        assertEquals("晚间通勤", enriched.description)
        assertEquals(88.0, enriched.minHeartRate!!, 0.001)
        assertEquals(4.3, enriched.averageMovingSpeedMps!!, 0.001)
        assertEquals(20.0, enriched.minElevationMeters!!, 0.001)
        assertEquals(42.0, enriched.maxElevationMeters!!, 0.001)
        assertEquals(28.0, enriched.averageElevationMeters!!, 0.001)
        assertEquals(0.4, enriched.maxVerticalSpeedMps!!, 0.001)
        assertEquals(52.0, enriched.bmrCalories!!, 0.001)
        assertEquals(165.0, enriched.waterEstimatedMl!!, 0.001)
        assertEquals(4, enriched.moderateIntensityMinutes)
        assertEquals(7, enriched.vigorousIntensityMinutes)
        assertEquals(18, enriched.intensityMinutesWeighted)
        assertEquals(3, enriched.directWorkoutFeel)
        assertEquals(6, enriched.directWorkoutRpe)
        assertEquals(1, enriched.lapCount)
        // 详情补丁不应丢列表里已有字段。
        assertEquals(existing.name, enriched.name)
        assertEquals(existing.distanceMeters, enriched.distanceMeters)
        assertEquals(existing.hrZoneSeconds, enriched.hrZoneSeconds)
    }

    @Test
    fun heartRateZonesParseFloorsAndReferenceValues() {
        val zones = GarminParser.parseHeartRateZones(fixture("heart_rate_zones.json"))
        assertEquals(1, zones.size)
        val zone = zones[0]
        assertEquals("DEFAULT", zone.sport)
        assertEquals("HR_MAX", zone.trainingMethod)
        assertEquals(195, zone.maxHeartRate)
        assertEquals(59, zone.restingHeartRate)
        assertNull(zone.lactateThresholdHeartRate)
        assertEquals(listOf(98, 117, 137, 156, 176), zone.zoneFloors)
    }

    @Test
    fun bodyBatteryReportsParseSamplesAndEvents() {
        val reports = GarminParser.parseBodyBatteryReports(fixture("body_battery.json"))
        assertEquals(1, reports.size)
        val report = reports[0]
        assertEquals(LocalDate.of(2026, 12, 14), report.date)
        assertEquals(53, report.charged)
        assertEquals(62, report.drained)

        assertEquals(4, report.samples.size)
        assertEquals(listOf(5, 29, 64, 61), report.samples.map { it.level })
        assertEquals(report.samples.map { it.timestampMillis }.sorted(), report.samples.map { it.timestampMillis })

        assertEquals(2, report.events.size)
        val sleep = report.events[0]
        assertEquals("SLEEP", sleep.eventType)
        assertEquals(48, sleep.impact)
        assertEquals(22_560_000L, sleep.durationMillis)
        assertNotNull(sleep.startTimeMillis)
        val activity = report.events[1]
        assertEquals("ACTIVITY", activity.eventType)
        assertEquals(-5, activity.impact)
        assertEquals("骑行", activity.activityName)
        assertEquals("cycling", activity.activityType)
    }

    @Test
    fun snapshotRoundTripKeepsAllFieldsAndRanges() {
        val profile = UserProfile(
            timeZoneId = "Asia/Hong_Kong",
            measurementSystem = "metric",
            locale = "zh_CN",
            firstDayOfWeek = DayOfWeek.SUNDAY,
        )
        val track = listOf(
            GeoPoint(latitude = 22.5431, longitude = 114.0579),
            GeoPoint(latitude = 22.5435, longitude = 114.0585),
        )
        val detail = GarminParser.parseActivityDetail(fixture("activity_detail.json"))
        val activities = GarminParser.parseActivities(fixture("activities.json")).map { activity ->
            if (activity.id == 900002L) activity.withDetail(detail).copy(routePoints = track) else activity
        }
        val snapshot = HealthSnapshot(
            profile = profile,
            daily = GarminParser.parseDailySummaries(fixture("summaries.json")),
            sleep = GarminParser.parseSleep(fixture("sleep.json")),
            hrv = GarminParser.parseHrv(fixture("hrv.json")),
            activities = activities,
            heartRateSeries = listOf(
                GarminParser.parseHeartRateSeries(
                    fixture("heart_rate.json"),
                    LocalDate.of(2026, 12, 14),
                ),
            ),
            spo2Series = listOf(
                GarminParser.parseSpo2Series(
                    fixture("spo2.json"),
                    LocalDate.of(2026, 12, 14),
                ),
            ),
            hrvSeries = listOf(
                GarminParser.parseHrvSeries(
                    fixture("hrv_detail.json"),
                    LocalDate.of(2026, 12, 14),
                ),
            ),
            bodyBatteryReports = GarminParser.parseBodyBatteryReports(fixture("body_battery.json")),
            heartRateZones = GarminParser.parseHeartRateZones(fixture("heart_rate_zones.json")),
            loadedRanges = listOf(
                io.github.shaoxianshi.health.core.model.DateRange(
                    LocalDate.of(2026, 11, 15),
                    LocalDate.of(2026, 12, 14),
                ),
            ),
            loadedFrom = LocalDate.of(2026, 11, 15),
            loadedTo = LocalDate.of(2026, 12, 14),
            syncedAtMillis = 1_797_250_000_000L,
        )
        val encoded = SnapshotCodec.encode(snapshot)
        val decoded = SnapshotCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(snapshot, decoded)
        assertTrue(encoded.contains("startLatitude"))
        assertTrue(encoded.contains("bodyBatteryReports"))
        assertTrue(encoded.contains("heartRateZones"))
        assertTrue(encoded.contains("directWorkoutRpe"))
        assertTrue(encoded.contains("scoreDurationQualifier"))
        assertTrue(decoded!!.covers(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 12, 1)))
        assertFalse(decoded.covers(LocalDate.of(2026, 11, 14), LocalDate.of(2026, 12, 1)))
        assertNull(SnapshotCodec.decode("not json"))
    }
}
