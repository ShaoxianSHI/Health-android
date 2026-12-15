package io.github.shaoxianshi.health.ui.sports

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.shaoxianshi.health.ui.theme.MetricColors
import io.github.shaoxianshi.health.ui.theme.SportGroup
import io.github.shaoxianshi.health.ui.theme.sportGroup

fun activityColor(typeKey: String): Color = when (sportGroup(typeKey)) {
    SportGroup.Run -> MetricColors.steps
    SportGroup.Cycle -> MetricColors.hydration
    SportGroup.Walk -> MetricColors.bodyBattery
    SportGroup.Strength -> MetricColors.stress
    SportGroup.Other, SportGroup.All -> MetricColors.neutral
}

fun activityIcon(typeKey: String): ImageVector = when (typeKey) {
    "cycling", "indoor_cycling", "road_biking", "mountain_biking", "gravel_cycling" -> Icons.AutoMirrored.Filled.DirectionsBike
    "running", "trail_running", "treadmill_running", "track_running" -> Icons.AutoMirrored.Filled.DirectionsRun
    "walking" -> Icons.AutoMirrored.Filled.DirectionsWalk
    "hiking" -> Icons.Default.Hiking
    "strength_training", "indoor_cardio", "hiit" -> Icons.Default.FitnessCenter
    "swimming", "open_water_swimming", "lap_swimming" -> Icons.Default.Pool
    "yoga", "pilates" -> Icons.Default.SelfImprovement
    else -> Icons.Default.Favorite
}
