package io.github.shaoxianshi.health.core.data.garmin

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.net.toUri

/**
 * 跳转到 Garmin Connect：设备安装了 Garmin Connect App 就打开 App，
 * 没有安装（或无法启动）时退回浏览器打开 Garmin Connect 网页。
 */
object GarminConnectLauncher {
    const val APP_PACKAGE = "com.garmin.android.apps.connectmobile"
    const val WEB_URL = "https://connect.garmin.com/modern/"

    /**
     * 读取 Garmin Connect 的应用图标；未安装或读取失败时返回 null，
     * 顶部按钮会退回默认的外链图标。
     */
    fun loadAppIcon(context: Context, sizePx: Int): Bitmap? {
        if (sizePx <= 0) return null
        val appContext = context.applicationContext
        val drawable = runCatching {
            appContext.packageManager.getApplicationIcon(APP_PACKAGE)
        }.getOrNull() ?: return null
        return runCatching {
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }

    fun open(context: Context): Boolean {
        val appContext = context.applicationContext
        val launchIntent = runCatching {
            appContext.packageManager.getLaunchIntentForPackage(APP_PACKAGE)
        }.getOrNull()?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchIntent != null) {
            try {
                appContext.startActivity(launchIntent)
                return true
            } catch (_: ActivityNotFoundException) {
                // 继续尝试浏览器兜底。
            } catch (_: SecurityException) {
                // 继续尝试浏览器兜底。
            }
        }
        val webIntent = Intent(Intent.ACTION_VIEW, WEB_URL.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            appContext.startActivity(webIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
