package io.github.shaoxianshi.health.ui.metric

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.shaoxianshi.health.ui.MetricKind
import io.github.shaoxianshi.health.ui.theme.MetricColors

fun metricTitle(kind: MetricKind): String = when (kind) {
    MetricKind.Steps -> "步数"
    MetricKind.Sleep -> "睡眠"
    MetricKind.RestingHeartRate -> "静息心率"
    MetricKind.Stress -> "压力"
    MetricKind.BodyBattery -> "身体电量"
    MetricKind.Respiration -> "呼吸"
    MetricKind.Hydration -> "水分"
    MetricKind.Intensity -> "强度分钟"
    MetricKind.SpO2 -> "血氧"
}

fun metricIcon(kind: MetricKind): ImageVector = when (kind) {
    MetricKind.Steps -> Icons.AutoMirrored.Filled.DirectionsWalk
    MetricKind.Sleep -> Icons.Default.Bedtime
    MetricKind.RestingHeartRate -> Icons.Default.Favorite
    MetricKind.Stress -> Icons.Default.Waves
    MetricKind.BodyBattery -> Icons.Default.BatteryChargingFull
    MetricKind.Respiration -> Icons.Default.Air
    MetricKind.Hydration -> Icons.Default.WaterDrop
    MetricKind.Intensity -> Icons.Default.Whatshot
    MetricKind.SpO2 -> Icons.Default.Bloodtype
}

fun metricColor(kind: MetricKind): Color = when (kind) {
    MetricKind.Steps -> MetricColors.steps
    MetricKind.Sleep -> MetricColors.sleep
    MetricKind.RestingHeartRate -> MetricColors.heart
    MetricKind.Stress -> MetricColors.stress
    MetricKind.BodyBattery -> MetricColors.bodyBattery
    MetricKind.Respiration -> MetricColors.respiration
    MetricKind.Hydration -> MetricColors.hydration
    MetricKind.Intensity -> MetricColors.intensity
    MetricKind.SpO2 -> MetricColors.heart
}

/** 指标解释：详情页底部的一两句话，说明 Garmin 字段含义，不提供医疗建议。 */
fun metricExplainer(kind: MetricKind): String = when (kind) {
    MetricKind.Steps -> "来自 Garmin 每日汇总的步数、目标与估算距离。"
    MetricKind.Sleep -> "睡眠按醒来日期归档；评分、时长与各阶段均来自 Garmin 睡眠摘要。"
    MetricKind.RestingHeartRate -> "静息心率取自每日汇总；趋势展示最近 7 天的记录。"
    MetricKind.Stress -> "压力值基于心率变异性（HRV）估算，0–25 放松、26–50 适中、51–75 偏高、76–100 很高。"
    MetricKind.BodyBattery -> "身体电量是 Garmin 对能量储备的估算（0–100），受睡眠、压力与活动影响。"
    MetricKind.Respiration -> "呼吸频率为睡眠或静息期间的每分钟呼吸次数，来自每日汇总。"
    MetricKind.Hydration -> "水分摄入与目标来自 Garmin 的水分记录，需要你在 Garmin Connect 中记录饮水。"
    MetricKind.Intensity -> "中等强度按 1 倍、高强度按 2 倍计入每周 150 分钟目标（Garmin 规则）。"
    MetricKind.SpO2 -> "血氧数据只在设备支持且你开启了脉搏血氧监测时出现。"
}
