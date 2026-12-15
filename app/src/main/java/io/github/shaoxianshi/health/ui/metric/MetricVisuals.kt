package io.github.shaoxianshi.health.ui.metric

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Timeline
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
    MetricKind.Hrv -> "HRV"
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
    MetricKind.Hrv -> Icons.Default.Timeline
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
    MetricKind.Hrv -> MetricColors.hrv
}
