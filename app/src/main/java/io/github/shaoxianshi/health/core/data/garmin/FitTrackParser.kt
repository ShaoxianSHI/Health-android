package io.github.shaoxianshi.health.core.data.garmin

import io.github.shaoxianshi.health.core.model.GeoPoint
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt

/**
 * 从 Garmin 运动 ZIP（内含一个 .fit 文件）中解析 record 消息的 GPS 坐标。
 *
 * 只实现读取 position_lat / position_long 需要的最小 FIT 协议子集：
 * 文件头、definition message、data message、compressed timestamp header。
 */
internal object FitTrackParser {
    private const val RECORD_MESSAGE_NUMBER = 20
    private const val INVALID_SINT32 = 0x7FFFFFFF
    private const val MAX_POINTS = 160

    private data class FieldDef(val number: Int, val size: Int)
    private data class Definition(
        val bigEndian: Boolean,
        val globalMessageNumber: Int,
        val fields: List<FieldDef>,
        val developerFieldSizes: List<Int>,
    )

    fun parseActivityFile(bytes: ByteArray): List<GeoPoint> {
        val fitBytes = if (isZip(bytes)) extractFit(bytes) else bytes
        return fitBytes?.let(::parseFit)?.let(::downsample).orEmpty()
    }

    private fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()

    private fun extractFit(zipBytes: ByteArray): ByteArray? {
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory && entry.name.endsWith(".fit", ignoreCase = true)) {
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = zip.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    return output.toByteArray()
                }
            }
        }
        return null
    }

    private fun parseFit(data: ByteArray): List<GeoPoint> {
        if (data.size < 12) return emptyList()
        val headerSize = data[0].toInt() and 0xFF
        if (headerSize < 12 || headerSize > data.size) return emptyList()
        val dataSize = readUInt32(data, 4, bigEndian = false)
        val end = minOf(headerSize.toLong() + dataSize.toLong(), data.size.toLong()).toInt()
        val definitions = mutableMapOf<Int, Definition>()
        val points = mutableListOf<GeoPoint>()
        var position = headerSize
        while (position < end) {
            val header = data[position++].toInt() and 0xFF
            if (header and 0x80 != 0) {
                val localType = (header shr 5) and 0x03
                val definition = definitions[localType] ?: break
                val next = readDataMessage(data, position, end, definition, points)
                if (next <= position) break
                position = next
                continue
            }
            val localType = header and 0x0F
            val isDefinition = header and 0x40 != 0
            val hasDeveloperData = header and 0x20 != 0
            if (isDefinition) {
                if (position + 5 > end) break
                val bigEndian = data[position + 1].toInt() and 0xFF == 1
                val globalMessageNumber = readUInt16(data, position + 2, bigEndian)
                val fieldCount = data[position + 4].toInt() and 0xFF
                var cursor = position + 5
                if (cursor + fieldCount * 3 > end) break
                val fields = buildList {
                    repeat(fieldCount) {
                        val number = data[cursor].toInt() and 0xFF
                        val size = data[cursor + 1].toInt() and 0xFF
                        cursor += 3 // number + size + base type
                        add(FieldDef(number, size))
                    }
                }
                val developerFieldSizes = mutableListOf<Int>()
                if (hasDeveloperData) {
                    if (cursor >= end) break
                    val developerFieldCount = data[cursor].toInt() and 0xFF
                    cursor += 1
                    if (cursor + developerFieldCount * 3 > end) break
                    repeat(developerFieldCount) {
                        developerFieldSizes += data[cursor + 1].toInt() and 0xFF
                        cursor += 3
                    }
                }
                definitions[localType] = Definition(
                    bigEndian = bigEndian,
                    globalMessageNumber = globalMessageNumber,
                    fields = fields,
                    developerFieldSizes = developerFieldSizes,
                )
                position = cursor
            } else {
                val definition = definitions[localType] ?: break
                val next = readDataMessage(data, position, end, definition, points)
                if (next <= position) break
                position = next
            }
        }
        return points
    }

    private fun readDataMessage(
        data: ByteArray,
        start: Int,
        end: Int,
        definition: Definition,
        points: MutableList<GeoPoint>,
    ): Int {
        var cursor = start
        var latRaw: Int? = null
        var lonRaw: Int? = null
        for (field in definition.fields) {
            if (cursor + field.size > end) return cursor
            if (definition.globalMessageNumber == RECORD_MESSAGE_NUMBER && field.size == 4) {
                when (field.number) {
                    0 -> latRaw = readInt32(data, cursor, definition.bigEndian)
                    1 -> lonRaw = readInt32(data, cursor, definition.bigEndian)
                }
            }
            cursor += field.size
        }
        val developerBytes = definition.developerFieldSizes.sum()
        if (cursor + developerBytes > end) return cursor
        cursor += developerBytes

        val lat = latRaw
        val lon = lonRaw
        if (
            definition.globalMessageNumber == RECORD_MESSAGE_NUMBER &&
            lat != null && lon != null &&
            lat != INVALID_SINT32 && lon != INVALID_SINT32
        ) {
            val latitude = lat * (180.0 / 2_147_483_648.0)
            val longitude = lon * (180.0 / 2_147_483_648.0)
            val valid = latitude in -90.0..90.0 &&
                longitude in -180.0..180.0 &&
                !(latitude == 0.0 && longitude == 0.0)
            if (valid) {
                val last = points.lastOrNull()
                if (last == null || last.latitude != latitude || last.longitude != longitude) {
                    points += GeoPoint(latitude = latitude, longitude = longitude)
                }
            }
        }
        return cursor
    }

    private fun downsample(points: List<GeoPoint>): List<GeoPoint> {
        if (points.size <= MAX_POINTS) return points
        val step = (points.size - 1).toDouble() / (MAX_POINTS - 1)
        return (0 until MAX_POINTS).map { index ->
            points[(index * step).roundToInt().coerceIn(0, points.lastIndex)]
        }
    }

    private fun readUInt16(data: ByteArray, offset: Int, bigEndian: Boolean): Int = if (bigEndian) {
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
    } else {
        (data[offset].toInt() and 0xFF) or ((data[offset + 1].toInt() and 0xFF) shl 8)
    }

    private fun readUInt32(data: ByteArray, offset: Int, bigEndian: Boolean): Long {
        val b0 = data[offset].toLong() and 0xFF
        val b1 = data[offset + 1].toLong() and 0xFF
        val b2 = data[offset + 2].toLong() and 0xFF
        val b3 = data[offset + 3].toLong() and 0xFF
        return if (bigEndian) {
            (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
        } else {
            b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
        }
    }

    private fun readInt32(data: ByteArray, offset: Int, bigEndian: Boolean): Int {
        val b0 = data[offset].toInt() and 0xFF
        val b1 = data[offset + 1].toInt() and 0xFF
        val b2 = data[offset + 2].toInt() and 0xFF
        val b3 = data[offset + 3].toInt() and 0xFF
        return if (bigEndian) {
            (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
        } else {
            b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
        }
    }
}
