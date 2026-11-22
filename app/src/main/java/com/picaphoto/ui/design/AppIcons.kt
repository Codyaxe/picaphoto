package com.picaphoto.ui.design

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Centralized icon registry. Screens and components must reference icons only through AppIcons.
 */
object AppIcons {
    val Search: ImageVector = Icons.Rounded.Search
    val Back: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack
    val Close: ImageVector = Icons.Rounded.Close
    val Mic: ImageVector = Icons.Rounded.Mic
    val MicOff: ImageVector = Icons.Rounded.MicOff
    val PhotoLibrary: ImageVector = Icons.Rounded.PhotoLibrary
    val LocationOn: ImageVector = Icons.Rounded.LocationOn
    val LocationOff: ImageVector = Icons.Rounded.LocationOff
    val Calendar: ImageVector = Icons.Rounded.CalendarMonth
    val People: ImageVector = Icons.Rounded.People
    val Face: ImageVector = Icons.Rounded.Face
    val Settings: ImageVector = Icons.Rounded.Settings
    val Indexing: ImageVector = Icons.Rounded.Storage
    val Pause: ImageVector = Icons.Rounded.Pause
    val Play: ImageVector = Icons.Rounded.PlayArrow
    val Refresh: ImageVector = Icons.Rounded.Refresh
    val Charging: ImageVector = Icons.Rounded.BatteryChargingFull
    val Edit: ImageVector = Icons.Rounded.Edit
    val Merge: ImageVector = Icons.AutoMirrored.Rounded.CallMerge
    val Split: ImageVector = Icons.AutoMirrored.Rounded.CallSplit
    val Delete: ImageVector = Icons.Rounded.DeleteForever
    val VolumeOn: ImageVector = Icons.AutoMirrored.Rounded.VolumeUp
    val VolumeOff: ImageVector = Icons.AutoMirrored.Rounded.VolumeOff
    val Info: ImageVector = Icons.Rounded.Info
    val Warning: ImageVector = Icons.Rounded.WarningAmber
    val Check: ImageVector = Icons.Rounded.CheckCircle
    val Sparkle: ImageVector = Icons.Rounded.AutoAwesome
    val Debug: ImageVector = Icons.Rounded.BugReport
}
