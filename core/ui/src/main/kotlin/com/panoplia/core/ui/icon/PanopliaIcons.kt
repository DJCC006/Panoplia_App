package com.panoplia.core.ui.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Íconos de trazo limpio del sistema de diseño. Las features los usan desde aquí para que el
 * juego de íconos se cambie en un solo lugar (D-065).
 */
object PanopliaIcons {
    // Barra inferior: trazo cuando no está elegida, relleno cuando sí.
    val Today: ImageVector = Icons.Outlined.Home
    val TodaySelected: ImageVector = Icons.Filled.Home
    val Reading: ImageVector = Icons.AutoMirrored.Outlined.MenuBook
    val ReadingSelected: ImageVector = Icons.AutoMirrored.Filled.MenuBook
    val Memorize: ImageVector = Icons.Outlined.StarOutline
    val MemorizeSelected: ImageVector = Icons.Filled.Star
    val Armor: ImageVector = Icons.Outlined.Shield
    val ArmorSelected: ImageVector = Icons.Filled.Shield
    val Settings: ImageVector = Icons.Outlined.Settings
    val SettingsSelected: ImageVector = Icons.Filled.Settings

    // Generales.
    val Add: ImageVector = Icons.Outlined.Add
    val Remove: ImageVector = Icons.Outlined.Remove
    val Check: ImageVector = Icons.Outlined.Check
    val Chevron: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight
    val Book: ImageVector = Icons.AutoMirrored.Outlined.MenuBook
    val Alarm: ImageVector = Icons.Outlined.Alarm
    val Moon: ImageVector = Icons.Outlined.DarkMode
    val Rules: ImageVector = Icons.Outlined.Balance
    val Backup: ImageVector = Icons.Outlined.CloudUpload
    val Award: ImageVector = Icons.Outlined.WorkspacePremium
    val Tag: ImageVector = Icons.Outlined.Sell
    val Review: ImageVector = Icons.Outlined.Autorenew
    val Calendar: ImageVector = Icons.Outlined.CalendarMonth
    val Streak: ImageVector = Icons.Outlined.LocalFireDepartment
    val Lock: ImageVector = Icons.Outlined.Lock
    val Timer: ImageVector = Icons.Outlined.Timer
    val Prayer: ImageVector = Icons.Outlined.VolunteerActivism
    val Shield: ImageVector = Icons.Outlined.Shield
}
