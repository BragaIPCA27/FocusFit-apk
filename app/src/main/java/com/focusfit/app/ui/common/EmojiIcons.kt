package com.focusfit.app.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Egg
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Pool
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.SportsMartialArts
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.SportsTennis
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The app's emojis (sports, sessions, suggestions) as Material icons, so the UI uses one visual
 * language. Returns null for anything unknown, e.g. an emoji the user picked: callers show it as text.
 */
fun emojiIcon(emoji: String): ImageVector? = when (emoji.removeSuffix("️")) {
    "🥋" -> Icons.Outlined.SportsMartialArts
    "🏋" -> Icons.Outlined.FitnessCenter
    "🏃" -> Icons.AutoMirrored.Outlined.DirectionsRun
    "🏊" -> Icons.Outlined.Pool
    "🚴" -> Icons.Outlined.DirectionsBike
    "🧘" -> Icons.Outlined.SelfImprovement
    "⚽" -> Icons.Outlined.SportsSoccer
    "🎾" -> Icons.Outlined.SportsTennis
    "🏀" -> Icons.Outlined.SportsBasketball
    "🏅" -> Icons.Outlined.EmojiEvents
    "🎯" -> Icons.Outlined.TrackChanges
    "⚡" -> Icons.Outlined.Bolt
    "🚶", "👟" -> Icons.AutoMirrored.Outlined.DirectionsWalk
    "🌳" -> Icons.Outlined.Park
    "🏢" -> Icons.Outlined.Apartment
    "🔁" -> Icons.Outlined.Replay
    "💧" -> Icons.Outlined.WaterDrop
    "🍗" -> Icons.Outlined.Restaurant
    "🥚" -> Icons.Outlined.Egg
    "⚖" -> Icons.Outlined.MonitorWeight
    "😴" -> Icons.Outlined.Bedtime
    "😌" -> Icons.Outlined.Spa
    "📖" -> Icons.AutoMirrored.Outlined.MenuBook
    "⬇" -> Icons.Outlined.Download
    else -> null
}
