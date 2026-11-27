package com.picaphoto.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.picaphoto.BuildConfig
import com.picaphoto.R
import com.picaphoto.data.AppThemeMode
import com.picaphoto.ui.components.PicaCategoryDrawerSheet
import com.picaphoto.ui.components.PicaGradientSwitch
import com.picaphoto.ui.components.PicaPillActionButton
import com.picaphoto.ui.components.StatusBanner
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.viewmodel.SettingsUiState
import java.text.DateFormat
import java.util.Date

/**
 * Settings drawer with clean pure-white surface in light mode, tight typography,
 * and centered downward chevron drawer dismissal.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    versionName: String = BuildConfig.VERSION_NAME,
    onChargingOnlyChanged: (Boolean) -> Unit,
    onCompanionVoiceChanged: (Boolean) -> Unit,
    onReindexClick: () -> Unit,
    onDeleteAllData: () -> Unit,
    onOpenPersonal: () -> Unit = {},
    onOpenPermissions: () -> Unit,
    onOpenIndexing: () -> Unit = {},
    onToggleDebugPanel: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    val pageBackground = MaterialTheme.colorScheme.background
    val sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow

    val themeLabel = when (state.settings.themeMode) {
        AppThemeMode.SYSTEM -> stringResource(R.string.personal_theme_system)
        AppThemeMode.LIGHT -> stringResource(R.string.personal_theme_light)
        AppThemeMode.DARK -> stringResource(R.string.personal_theme_dark)
    }
    val personalSubtitle = if (state.settings.userDisplayName.isNotBlank()) {
        "${state.settings.userDisplayName} • $themeLabel"
    } else {
        stringResource(R.string.settings_personal_desc)
    }

    val lastUpdatedText = if (state.lastScanAt > 0L) {
        val formatted = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(state.lastScanAt))
        stringResource(R.string.settings_last_updated, formatted)
    } else {
        stringResource(R.string.indexing_never_scanned)
    }

    PicaCategoryDrawerSheet(
        onCloseDrawer = onBack ?: {},
        showMorphingAiPill = false,
        showSettingsIcon = false,
        skipReplayOnReturn = true,
        sheetColor = pageBackground,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.Spacing.s15, vertical = DesignTokens.Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DesignTokens.Spacing.s15)
                .padding(bottom = DesignTokens.Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
        ) {
            if (state.isDemoMode) {
                StatusBanner(
                    icon = AppIcons.Sparkle,
                    text = "${stringResource(R.string.settings_demo_banner_title)} — ${stringResource(R.string.settings_demo_banner_body)}",
                )
            }

            SettingsDrawerVectorNavRow(
                icon = Icons.Outlined.Person,
                title = stringResource(R.string.settings_personal),
                subtitle = personalSubtitle,
                onClick = onOpenPersonal,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsDrawerToggleRow(
                iconRes = AppIcons.Drawables.SettingsOffline,
                title = stringResource(R.string.settings_offline_mode),
                subtitle = stringResource(R.string.settings_offline_mode_desc),
                checked = true,
                enabled = false,
                onCheckedChange = {},
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsDrawerNavRow(
                iconRes = AppIcons.Drawables.SettingsIndexing,
                title = stringResource(R.string.settings_photo_indexing),
                subtitle = lastUpdatedText,
                onClick = onOpenIndexing,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsDrawerNavRow(
                iconRes = AppIcons.Drawables.SettingsPrivacy,
                title = stringResource(R.string.settings_privacy_permissions),
                subtitle = stringResource(R.string.settings_privacy_permissions_desc),
                onClick = onOpenPermissions,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsDrawerNavRow(
                iconRes = AppIcons.Drawables.SettingsAbout,
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(R.string.settings_version_offline, versionName),
                onClick = { showAboutSheet = true },
                onLongClick = onToggleDebugPanel,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsPreferenceToggleRow(
                title = stringResource(R.string.indexing_charging_only),
                subtitle = stringResource(R.string.indexing_charging_only_desc),
                checked = state.settings.chargingOnlyIndexing,
                onCheckedChange = onChargingOnlyChanged,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingsPreferenceToggleRow(
                title = stringResource(R.string.settings_voice_enabled),
                subtitle = stringResource(R.string.settings_voice_enabled_desc),
                checked = state.settings.companionVoiceEnabled,
                onCheckedChange = onCompanionVoiceChanged,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = DesignTokens.Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
            ) {
                PicaPillActionButton(
                    text = stringResource(R.string.settings_reindex),
                    onClick = onReindexClick,
                    isPrimary = true,
                    modifier = Modifier.weight(1f),
                )
                PicaPillActionButton(
                    text = stringResource(R.string.settings_delete_all),
                    onClick = { confirmDeleteAll = true },
                    isDestructive = true,
                    modifier = Modifier.weight(1f),
                )
            }

            if (state.debugVisible) {
                DebugPerfPanel(
                    state = state,
                    surfaceColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.padding(top = DesignTokens.Spacing.sm),
                )
            }
        }
    }

    if (showAboutSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAboutSheet = false },
            sheetState = sheetState,
            containerColor = sheetContainerColor,
            shape = RoundedCornerShape(
                topStart = DesignTokens.Radii.sheet,
                topEnd = DesignTokens.Radii.sheet,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DesignTokens.Spacing.xl)
                    .padding(bottom = DesignTokens.Spacing.xxl),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
            ) {
                Text(
                    text = stringResource(R.string.settings_about_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.settings_version_format, versionName),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = {
                            showAboutSheet = false
                            onToggleDebugPanel()
                        },
                    ),
                )
                Text(
                    text = stringResource(R.string.settings_attribution_geonames),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.settings_attribution_models),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            containerColor = sheetContainerColor,
            title = { Text(text = stringResource(R.string.settings_delete_confirm_title)) },
            text = { Text(text = stringResource(R.string.settings_delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteAll = false
                        onDeleteAllData()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsDrawerToggleRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (enabled) Modifier.clickable { onCheckedChange(!checked) } else Modifier,
            )
            .padding(vertical = DesignTokens.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            colorFilter = if (PicaphotoTheme.isDarkTheme) {
                ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
            } else {
                null
            },
            modifier = Modifier.size(DesignTokens.IconSize.md),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xxs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PicaGradientSwitch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsDrawerNavRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DesignTokens.Radii.sm))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = DesignTokens.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            colorFilter = if (PicaphotoTheme.isDarkTheme) {
                ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
            } else {
                null
            },
            modifier = Modifier.size(DesignTokens.IconSize.md),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xxs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Image(
            painter = painterResource(id = AppIcons.Drawables.ChevronRightAccent),
            contentDescription = null,
            colorFilter = if (PicaphotoTheme.isDarkTheme) {
                ColorFilter.tint(MaterialTheme.colorScheme.primary)
            } else {
                null
            },
            modifier = Modifier
                .size(width = 11.dp, height = 8.dp)
                .rotate(90f),
        )
    }
}

@Composable
private fun SettingsDrawerVectorNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DesignTokens.Radii.sm))
            .clickable(onClick = onClick)
            .padding(vertical = DesignTokens.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(DesignTokens.IconSize.md),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xxs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Image(
            painter = painterResource(id = AppIcons.Drawables.ChevronRightAccent),
            contentDescription = null,
            colorFilter = if (PicaphotoTheme.isDarkTheme) {
                ColorFilter.tint(MaterialTheme.colorScheme.primary)
            } else {
                null
            },
            modifier = Modifier
                .size(width = 11.dp, height = 8.dp)
                .rotate(90f),
        )
    }
}

/**
 * Full-page Settings child screen for Personal Settings: display name, theme mode,
 * companion voice, and voice auto-send preferences.
 */
@Composable
fun PersonalSettingsScreen(
    state: SettingsUiState,
    onDisplayNameChanged: (String) -> Unit,
    onThemeModeChanged: (AppThemeMode) -> Unit,
    onCompanionVoiceChanged: (Boolean) -> Unit,
    onAutoSendVoiceChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant
    val backIconRes = if (PicaphotoTheme.isDarkTheme) {
        AppIcons.Drawables.BackWhite
    } else {
        AppIcons.Drawables.BackArrow
    }

    var nameInput by remember(state.settings.userDisplayName) {
        mutableStateOf(state.settings.userDisplayName)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageColor)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.Spacing.s20, vertical = DesignTokens.Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.lg),
        ) {
            Image(
                painter = painterResource(id = backIconRes),
                contentDescription = stringResource(R.string.action_back),
                colorFilter = if (PicaphotoTheme.isDarkTheme) {
                    ColorFilter.tint(MaterialTheme.colorScheme.primary)
                } else {
                    null
                },
                modifier = Modifier
                    .size(width = 22.dp, height = 22.dp)
                    .clickable(onClick = onBack),
            )
            Text(
                text = stringResource(R.string.personal_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DesignTokens.Spacing.s20)
                .padding(bottom = DesignTokens.Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.lg),
        ) {
            // Profile Section
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(DesignTokens.Radii.md),
                color = cardColor,
                border = BorderStroke(
                    DesignTokens.ComponentSize.borderThin,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DesignTokens.Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.personal_profile_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { updated ->
                            nameInput = updated
                            onDisplayNameChanged(updated)
                        },
                        label = { Text(text = stringResource(R.string.personal_display_name)) },
                        placeholder = { Text(text = stringResource(R.string.personal_display_name_hint)) },
                        singleLine = true,
                        trailingIcon = if (nameInput.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = {
                                        nameInput = ""
                                        onDisplayNameChanged("")
                                    },
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = stringResource(R.string.action_clear),
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(R.string.personal_display_name_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Appearance Section
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(DesignTokens.Radii.md),
                color = cardColor,
                border = BorderStroke(
                    DesignTokens.ComponentSize.borderThin,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DesignTokens.Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                ) {
                    Text(
                        text = stringResource(R.string.personal_appearance_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.personal_theme_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                    ) {
                        val themeOptions = listOf(
                            AppThemeMode.SYSTEM to stringResource(R.string.personal_theme_system),
                            AppThemeMode.LIGHT to stringResource(R.string.personal_theme_light),
                            AppThemeMode.DARK to stringResource(R.string.personal_theme_dark),
                        )
                        themeOptions.forEach { (mode, label) ->
                            val selected = state.settings.themeMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(DesignTokens.PillShape)
                                    .clickable { onThemeModeChanged(mode) },
                                shape = DesignTokens.PillShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = DesignTokens.Spacing.s10),
                                )
                            }
                        }
                    }
                }
            }

            // Companion & Voice Section
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(DesignTokens.Radii.md),
                color = cardColor,
                border = BorderStroke(
                    DesignTokens.ComponentSize.borderThin,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DesignTokens.Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.personal_voice_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SettingsPreferenceToggleRow(
                        title = stringResource(R.string.settings_voice_enabled),
                        subtitle = stringResource(R.string.settings_voice_enabled_desc),
                        checked = state.settings.companionVoiceEnabled,
                        onCheckedChange = onCompanionVoiceChanged,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsPreferenceToggleRow(
                        title = stringResource(R.string.personal_voice_auto_send),
                        subtitle = stringResource(R.string.personal_voice_auto_send_desc),
                        checked = state.settings.autoSendVoice,
                        onCheckedChange = onAutoSendVoiceChanged,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsPreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = DesignTokens.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = DesignTokens.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xxs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PicaGradientSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun DebugPerfPanel(
    state: SettingsUiState,
    surfaceColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val realTag = stringResource(R.string.settings_debug_real)
    val fakeTag = stringResource(R.string.settings_debug_fake)
    fun tag(flag: Boolean) = if (flag) realTag else fakeTag

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DesignTokens.Radii.md),
        color = surfaceColor,
        border = BorderStroke(DesignTokens.ComponentSize.borderThin, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DesignTokens.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
            ) {
                Icon(
                    imageVector = AppIcons.Debug,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(DesignTokens.IconSize.sm),
                )
                Text(
                    text = stringResource(R.string.settings_debug_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stringResource(R.string.settings_debug_search, state.perf.lastSearchMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    R.string.settings_debug_index,
                    state.perf.lastIndexPhotoMs,
                    state.perf.indexingPhotosPerSec,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_debug_transcript, state.perf.lastTranscriptDelayMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_debug_voice, state.perf.lastVoiceLineDelayMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    R.string.settings_debug_models,
                    tag(state.assets.hasImageEncoder),
                    tag(state.assets.hasTextEncoder),
                    tag(state.assets.hasFaceEmbedder),
                    tag(state.assets.hasVoskModel),
                    tag(state.assets.hasGazetteer),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, name = "Settings (44:1787)")
@Composable
private fun SettingsLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        SettingsScreen(
            state = PreviewFixtures.sampleSettingsState,
            versionName = "1.0.0",
            onChargingOnlyChanged = {},
            onCompanionVoiceChanged = {},
            onReindexClick = {},
            onDeleteAllData = {},
            onOpenPermissions = {},
            onToggleDebugPanel = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true, name = "Settings Dark")
@Composable
private fun SettingsDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        SettingsScreen(
            state = PreviewFixtures.sampleSettingsState,
            versionName = "1.0.0",
            onChargingOnlyChanged = {},
            onCompanionVoiceChanged = {},
            onReindexClick = {},
            onDeleteAllData = {},
            onOpenPermissions = {},
            onToggleDebugPanel = {},
            onBack = {},
        )
    }
}
