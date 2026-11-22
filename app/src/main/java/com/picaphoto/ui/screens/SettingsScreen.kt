package com.picaphoto.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.picaphoto.BuildConfig
import com.picaphoto.R
import com.picaphoto.ui.components.StatusBanner
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.viewmodel.SettingsUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    versionName: String = BuildConfig.VERSION_NAME,
    onChargingOnlyChanged: (Boolean) -> Unit,
    onCompanionVoiceChanged: (Boolean) -> Unit,
    onReindexClick: () -> Unit,
    onDeleteAllData: () -> Unit,
    onOpenPermissions: () -> Unit,
    onToggleDebugPanel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmDeleteAll by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings_title)) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(DesignTokens.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
        ) {
            if (state.isDemoMode) {
                StatusBanner(
                    icon = AppIcons.Sparkle,
                    text = "${stringResource(R.string.settings_demo_banner_title)} — ${stringResource(R.string.settings_demo_banner_body)}",
                )
            }

            SettingsSectionTitle(text = stringResource(R.string.settings_section_indexing))
            SettingsCard {
                SettingsToggleRow(
                    icon = AppIcons.Charging,
                    title = stringResource(R.string.indexing_charging_only),
                    subtitle = stringResource(R.string.indexing_charging_only_desc),
                    checked = state.settings.chargingOnlyIndexing,
                    onCheckedChange = onChargingOnlyChanged,
                )
                HorizontalDivider()
                SettingsActionRow(
                    icon = AppIcons.Refresh,
                    title = stringResource(R.string.settings_reindex),
                    subtitle = stringResource(R.string.settings_reindex_desc),
                    actionLabel = stringResource(R.string.indexing_scan_now),
                    onClick = onReindexClick,
                )
            }

            SettingsSectionTitle(text = stringResource(R.string.settings_section_companion))
            SettingsCard {
                SettingsToggleRow(
                    icon = if (state.settings.companionVoiceEnabled) AppIcons.VolumeOn else AppIcons.VolumeOff,
                    title = stringResource(R.string.settings_voice_enabled),
                    subtitle = stringResource(R.string.settings_voice_enabled_desc),
                    checked = state.settings.companionVoiceEnabled,
                    onCheckedChange = onCompanionVoiceChanged,
                )
            }

            SettingsSectionTitle(text = stringResource(R.string.settings_section_privacy))
            SettingsCard {
                SettingsActionRow(
                    icon = AppIcons.PhotoLibrary,
                    title = stringResource(R.string.settings_permissions_revisit),
                    subtitle = stringResource(R.string.perm_photos_desc),
                    actionLabel = stringResource(R.string.action_continue),
                    onClick = onOpenPermissions,
                )
                HorizontalDivider()
                SettingsActionRow(
                    icon = AppIcons.Delete,
                    title = stringResource(R.string.settings_delete_all),
                    subtitle = stringResource(R.string.settings_delete_all_desc),
                    actionLabel = stringResource(R.string.action_delete),
                    isDestructive = true,
                    onClick = { confirmDeleteAll = true },
                )
            }

            SettingsSectionTitle(text = stringResource(R.string.settings_section_about))
            SettingsCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DesignTokens.Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.settings_version_format, versionName),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = onToggleDebugPanel,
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

            if (state.debugVisible) {
                DebugPerfPanel(state = state)
            }
        }
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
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
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(DesignTokens.IconSize.md),
        )
        Column(modifier = Modifier.weight(1f)) {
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
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(DesignTokens.IconSize.md),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(onClick = onClick, shape = MaterialTheme.shapes.medium) {
            Text(
                text = actionLabel,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DebugPerfPanel(state: SettingsUiState) {
    val realTag = stringResource(R.string.settings_debug_real)
    val fakeTag = stringResource(R.string.settings_debug_fake)
    fun tag(flag: Boolean) = if (flag) realTag else fakeTag

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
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
                    tint = MaterialTheme.colorScheme.tertiary,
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
            )
            Text(
                text = stringResource(
                    R.string.settings_debug_index,
                    state.perf.lastIndexPhotoMs,
                    state.perf.indexingPhotosPerSec,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(R.string.settings_debug_transcript, state.perf.lastTranscriptDelayMs),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(R.string.settings_debug_voice, state.perf.lastVoiceLineDelayMs),
                style = MaterialTheme.typography.bodySmall,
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

@Preview(showBackground = true, name = "Settings Light")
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
        )
    }
}
