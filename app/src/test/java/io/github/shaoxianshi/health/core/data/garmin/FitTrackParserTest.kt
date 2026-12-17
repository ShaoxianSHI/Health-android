package io.github.shaoxianshi.health.core.data.garmin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class FitTrackParserTest {
    @Test
    fun parsesGpsPointsFromFitRecordMessages() {
        val fit = buildFit(
            latitude = 22.5431,
            longitude = 114.0579,
            secondLatitude = 22.5435,
            secondLongitude = 114.0585,
        )
        val points = FitTrackParser.parseActivityFile(fit)
        assertEquals(2, points.size)
        assertEquals(22.5431, points[0].latitude, 0.0001)
        assertEquals(114.0579, points[0].longitude, 0.0001)
        assertEquals(22.5435, points[1].latitude, 0.0001)
        assertEquals(114.0585, points[1].longitude, 0.0001)
    }

    @Test
    fun invalidOrZeroPointsAreSkipped() {
        val fit = buildFit(
            latitude = 0.0,
            longitude = 0.0,
            secondLatitude = 22.5435,
            secondLongitude = 114.0585,
        )
        val points = FitTrackParser.parseActivityFile(fit)
        assertEquals(1, points.size)
        assertTrue(points[0].latitude > 22.0)
    }

    private fun buildFit(
        latitude: Double,
        longitude: Double,
        secondLatitude: Double,
        secondLongitude: Double,
    ): ByteArray {
        val data = ByteArrayOutputStream()
        // Definition message: local type 0, little endian, global message 20 (record), 2 fields.
        data.write(0x40)
        data.write(0x00)
        data.write(0x00)
        data.write(20)
        data.write(0)
        data.write(2)
        // field 0: position_lat, size 4, sint32; field 1: position_long, size 4, sint32
        data.write(0); data.write(4); data.write(0x85)
        data.write(1); data.write(4); data.write(0x85)
        writeRecord(data, latitude, longitude)
        writeRecord(data, secondLatitude, secondLongitude)

        val payload = data.toByteArray()
        val fit = ByteArrayOutputStream()
        fit.write(14)
        fit.write(0x10)
        fit.write(0); fit.write(0)
        fit.write(payload.size and 0xFF)
        fit.write((payload.size shr 8) and 0xFF)
        fit.write((payload.size shr 16) and 0xFF)
        fit.write((payload.size shr 24) and 0xFF)
        fit.write(".FIT".toByteArray(Charsets.US_ASCII))
        fit.write(0); fit.write(0)
        fit.write(payload)
        fit.write(0); fit.write(0)
        return fit.toByteArray()
    }

    private fun writeRecord(out: ByteArrayOutputStream, latitude: Double, longitude: Double) {
        out.write(0x00)
        writeInt32(out, toSemicircles(latitude))
        writeInt32(out, toSemicircles(longitude))
    }

    private fun toSemicircles(degrees: Double): Int =
        Math.round(degrees * (2_147_483_648.0 / 180.0)).toInt()

    private fun writeInt32(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
        out.write((value shr 16) and 0xFF)
        out.write((value shr 24) and 0xFF)
    }
}
