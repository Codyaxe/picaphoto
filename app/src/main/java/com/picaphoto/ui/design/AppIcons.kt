package com.picaphoto.ui.design

import androidx.annotation.DrawableRes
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
import com.picaphoto.R

/**
 * Centralized icon & artwork registry. Screens and components reference icons only through AppIcons.
 */
object AppIcons {
    // Material vector icons (used in utility screens & fallback controls)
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

    // Figma SVG/PNG drawables
    object Drawables {
        @DrawableRes val OnboardingBg: Int = R.drawable.bg_onboarding
        @DrawableRes val HeaderCherryBg: Int = R.drawable.bg_header_cherry
        @DrawableRes val PicaEyesOpen: Int = R.drawable.pica_eyes_open
        @DrawableRes val PicaEyesClosed: Int = R.drawable.pica_eyes_closed

        @DrawableRes val LogoCamera: Int = R.drawable.ic_logo_camera
        @DrawableRes val SettingsGear: Int = R.drawable.ic_settings
        @DrawableRes val BubbleTail: Int = R.drawable.ic_bubble_tail
        @DrawableRes val SearchPurple: Int = R.drawable.ic_search
        @DrawableRes val SearchWhite: Int = R.drawable.ic_search_white
        @DrawableRes val MicWhite: Int = R.drawable.ic_mic
        @DrawableRes val BackArrow: Int = R.drawable.ic_back
        @DrawableRes val ChevronUpPill: Int = R.drawable.ic_chevron_up
        @DrawableRes val ChevronRight: Int = R.drawable.ic_chevron_right

        @DrawableRes val CatPeople: Int = R.drawable.ic_cat_people
        @DrawableRes val CatPlaces: Int = R.drawable.ic_cat_places
        @DrawableRes val CatAlbums: Int = R.drawable.ic_cat_albums
        @DrawableRes val CatDates: Int = R.drawable.ic_cat_dates
        @DrawableRes val CatGifs: Int = R.drawable.ic_cat_gifs
        @DrawableRes val CatVideos: Int = R.drawable.ic_cat_videos
        @DrawableRes val RecycleBin: Int = R.drawable.ic_recycle_bin
        @DrawableRes val Vault: Int = R.drawable.ic_vault

        @DrawableRes val Filter: Int = R.drawable.ic_filter
        @DrawableRes val Sort: Int = R.drawable.ic_sort
        @DrawableRes val ViewGrid: Int = R.drawable.ic_view_grid

        @DrawableRes val NavPhotosActive: Int = R.drawable.ic_nav_photos_active
        @DrawableRes val NavPhotosInactive: Int = R.drawable.ic_nav_photos_inactive
        @DrawableRes val NavHomeActive: Int = R.drawable.ic_nav_home_active
        @DrawableRes val NavHomeInactive: Int = R.drawable.ic_nav_home_inactive
        @DrawableRes val NavCamera: Int = R.drawable.ic_nav_camera
        @DrawableRes val NavCameraActive: Int = R.drawable.ic_nav_camera_active

        @DrawableRes val VoiceBubbleTail: Int = R.drawable.ic_voice_bubble_tail
        @DrawableRes val VoiceMicLarge: Int = R.drawable.ic_voice_mic_large
        @DrawableRes val CancelX: Int = R.drawable.ic_cancel_x

        @DrawableRes val SettingsPurple: Int = R.drawable.ic_settings_purple
        @DrawableRes val BackPurple: Int = R.drawable.ic_back_purple
        @DrawableRes val BackWhite: Int = R.drawable.ic_back_white
        @DrawableRes val ChevronRightPill: Int = R.drawable.ic_chevron_right_pill
        @DrawableRes val PhotoShare: Int = R.drawable.ic_photo_share
        @DrawableRes val PhotoInfo: Int = R.drawable.ic_photo_info
        @DrawableRes val PhotoDelete: Int = R.drawable.ic_photo_delete
        @DrawableRes val SampleLakeDusk: Int = R.drawable.sample_lake_dusk

        @DrawableRes val SettingsOffline: Int = R.drawable.ic_settings_offline
        @DrawableRes val SettingsIndexing: Int = R.drawable.ic_settings_indexing
        @DrawableRes val SettingsPrivacy: Int = R.drawable.ic_settings_privacy
        @DrawableRes val SettingsAbout: Int = R.drawable.ic_settings_about
        @DrawableRes val ChevronRightAccent: Int = R.drawable.ic_chevron_right_accent
    }
}
