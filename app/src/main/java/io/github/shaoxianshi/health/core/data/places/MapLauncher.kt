package io.github.shaoxianshi.health.core.data.places

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import java.util.Locale

/** 一次「在地图中打开」的目标：有坐标优先用坐标，没有就用地点名称搜索。 */
data class MapTarget(
    val latitude: Double?,
    val longitude: Double?,
    val label: String,
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null
}

/**
 * 外部地图打开。只认已知地图应用，不把裸 `geo:` 交给系统：
 * 设备上的其他应用（例如 Aves）也可能注册 `geo:`，会被系统当成默认处理者。
 */
object MapLauncher {
    private val MAP_PACKAGES = listOf(
        "com.google.android.apps.maps",
        "com.autonavi.minimap",
        "com.baidu.BaiduMap",
        "com.tencent.map",
        "com.here.app.maps",
        "com.mapswithme.maps.pro",
        "ru.yandex.yandexmaps",
    )

    /** 当前会优先使用的地图包。 */
    fun installedPackage(context: Context): String? {
        return MAP_PACKAGES.firstOrNull { pkg ->
            runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess
        }
    }

    fun open(context: Context, target: MapTarget): Boolean {
        return if (target.hasCoordinates) {
            openCoordinates(
                context = context,
                latitude = target.latitude!!,
                longitude = target.longitude!!,
                label = target.label,
            )
        } else {
            openSearch(context, target.label)
        }
    }

    fun openCoordinates(
        context: Context,
        latitude: Double,
        longitude: Double,
        label: String,
    ): Boolean {
        val pm = context.packageManager
        val candidates = MAP_PACKAGES.mapNotNull { pkg ->
            coordinateIntent(pkg, latitude, longitude, label)
                ?.takeIf { it.resolveActivity(pm) != null }
        }
        return launch(context, candidates)
    }

    /**
     * 没有 GPS 时用地点名称搜索。
     * Google 用 geo 搜索，高德/百度/腾讯走各自的 keyword / geocoder deep link。
     */
    fun openSearch(context: Context, label: String): Boolean {
        if (label.isBlank()) return false
        val pm = context.packageManager
        val candidates = MAP_PACKAGES.mapNotNull { pkg ->
            searchIntent(pkg, label)
                ?.takeIf { it.resolveActivity(pm) != null }
        }
        return launch(context, candidates)
    }

    private fun launch(context: Context, candidates: List<Intent>): Boolean {
        if (candidates.isEmpty()) return false
        val intent = if (candidates.size == 1) {
            candidates.first()
        } else {
            Intent.createChooser(candidates.first(), null).apply {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, candidates.drop(1).toTypedArray())
            }
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun coordinateIntent(
        pkg: String,
        latitude: Double,
        longitude: Double,
        label: String,
    ): Intent? {
        // 国内底图是 GCJ-02；Garmin 返回 WGS-84，先转换再交给地图，避免偏几百米。
        val (gcjLat, gcjLon) = Gcj02.wgsToGcj(latitude, longitude)
        val lat = String.format(Locale.US, "%.6f", gcjLat)
        val lon = String.format(Locale.US, "%.6f", gcjLon)
        val encodedLabel = Uri.encode(label)
        val uri = when (pkg) {
            "com.autonavi.minimap" ->
                "androidamap://viewMap?sourceApplication=Health" +
                    "&poiname=$encodedLabel&lat=$lat&lon=$lon&dev=0"

            "com.baidu.BaiduMap" ->
                "baidumap://map/marker?location=$lat,$lon" +
                    "&title=$encodedLabel&content=$encodedLabel" +
                    "&coord_type=gcj02&src=android.health"

            "com.tencent.map" ->
                "qqmap://map/marker?marker=coord:$lat,$lon;title:$encodedLabel" +
                    "&referer=Health"

            else -> "geo:$lat,$lon?q=$lat,$lon($encodedLabel)"
        }
        return Intent(Intent.ACTION_VIEW, uri.toUri()).setPackage(pkg)
    }

    private fun searchIntent(pkg: String, label: String): Intent? {
        val encoded = Uri.encode(label)
        val uri = when (pkg) {
            "com.autonavi.minimap" ->
                "androidamap://keywordNavi?sourceApplication=Health&keyword=$encoded"

            "com.baidu.BaiduMap" ->
                "baidumap://map/geocoder?address=$encoded&src=android.health"

            "com.tencent.map" ->
                "qqmap://map/search?keyword=$encoded&referer=Health"

            else -> "geo:0,0?q=$encoded"
        }
        return Intent(Intent.ACTION_VIEW, uri.toUri()).setPackage(pkg)
    }
}
