package com.picaphoto.ui.screens

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.picaphoto.BuildConfig
import com.picaphoto.R
import com.picaphoto.ui.components.PicaCherryBackdrop
import com.picaphoto.ui.components.PicaTopHeaderBar
import com.picaphoto.ui.components.StatusBanner
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.viewmodel.SettingsUiState
import java.text.DateFormat
import java.util.Date

/**
 * Implements Figma "Settings" (node 44:1787) while preserving all controls, attribution,
 * data-deletion confirmation, and the hidden long-press debug panel.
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
    onOpenPermissions: () -> Unit,
    onOpenIndexing: () -> Unit = {},
    onToggleDebugPanel: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }

    val lastUpdatedText = if (state.lastScanAt > 0L) {
        val formatted = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(state.lastScanAt))
        stringResource(R.string.settings_last_updated, formatted)
    } else {
        stringResource(R.string.indexing_never_scanned)
    }

    PicaCherryBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header ("PicaPhoto" without gear icon per Figma 44:1787)
            PicaTopHeaderBar(
                showAiSearchPill = false,
                onAiSearchPillClick = {},
                onSettingsClick = {},
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(
                    topStart = DesignTokens.Radii.sheet,
                    topEnd = DesignTokens.Radii.sheet,
                ),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = DesignTokens.Spacing.s15, bottom = DesignTokens.Spacing.xl)
                        .padding(horizontal = DesignTokens.Spacing.s15),
                ) {
                    // Header row: Back arrow + "Settings" (24sp Medium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DesignTokens.Spacing.s15, vertical = DesignTokens.Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(25.dp),
                    ) {
                        if (onBack != null) {
                            Image(
                                painter = painterResource(id = AppIcons.Drawables.BackArrow),
                                contentDescription = stringResource(R.string.action_back),
                                modifier = Modifier
                                    .size(width = 23.dp, height = 24.dp)
                                    .clickable(onClick = onBack),
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = DesignTokens.AppTypography.headlineMedium.fontSize,
                                lineHeight = DesignTokens.AppTypography.headlineMedium.lineHeight,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    if (state.isDemoMode) {
                        StatusBanner(
                            icon = AppIcons.Sparkle,
                            text = "${stringResource(R.string.settings_demo_banner_title)} — ${stringResource(R.string.settings_demo_banner_body)}",
                            modifier = Modifier.padding(
                                horizontal = DesignTokens.Spacing.s10,
                                vertical = DesignTokens.Spacing.sm,
                            ),
                        )
                    }

                    // 1. Offline Mode (always-on offline indicator pill)
                    SettingsFigmaToggleRow(
                        iconRes = AppIcons.Drawables.SettingsOffline,
                        title = stringResource(R.string.settings_offline_mode),
                        subtitle = stringResource(R.string.settings_offline_mode_desc),
                        checked = true,
                        onClick = {},
                    )

                    // 2. Photo Indexing -> IndexingScreen
                    SettingsFigmaNavRow(
                        iconRes = AppIcons.Drawables.SettingsIndexing,
                        title = stringResource(R.string.settings_photo_indexing),
                        subtitle = lastUpdatedText,
                        onClick = onOpenIndexing,
                    )

                    // 3. Privacy & Permissions -> Onboarding permissions
                    SettingsFigmaNavRow(
                        iconRes = AppIcons.Drawables.SettingsPrivacy,
                        title = stringResource(R.string.settings_privacy_permissions),
                        subtitle = stringResource(R.string.settings_privacy_permissions_desc),
                        onClick = onOpenPermissions,
                    )

                    // 4. About Picaphoto (tap for About/Attribution, long-press for hidden Debug Panel)
                    SettingsFigmaNavRow(
                        iconRes = AppIcons.Drawables.SettingsAbout,
                        title = stringResource(R.string.settings_about_title),
                        subtitle = stringResource(R.string.settings_version_offline, versionName),
                        onClick = { showAboutSheet = true },
                        onLongClick = onToggleDebugPanel,
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = DesignTokens.Spacing.sm),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )

                    // Operational controls (Charging-only, Companion Voice, Re-index, Delete local data)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DesignTokens.Spacing.s10),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = DesignTokens.Spacing.md)) {
                                Text(
                                    text = stringResource(R.string.indexing_charging_only),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.indexing_charging_only_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.settings.chargingOnlyIndexing,
                                onCheckedChange = onChargingOnlyChanged,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = DesignTokens.Spacing.md)) {
                                Text(
                                    text = stringResource(R.string.settings_voice_enabled),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.settings_voice_enabled_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.settings.companionVoiceEnabled,
                                onCheckedChange = onCompanionVoiceChanged,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        ) {
                            OutlinedButton(
                                onClick = onReindexClick,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(R.string.settings_reindex))
                            }
                            OutlinedButton(
                                onClick = { confirmDeleteAll = true },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_delete_all),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    if (state.debugVisible) {
                        DebugPerfPanel(
                            state = state,
                            modifier = Modifier.padding(top = DesignTokens.Spacing.lg),
                        )
                    }
                }
            }
        }
    }

    if (showAboutSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAboutSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(
                topStart = DesignTokens.Radii.sheet,
                topEnd = DesignTokens.Radii.sheet,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DesignTokens.Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
            ) {
                Text(
                    text = stringResource(R.string.settings_about_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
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
private fun SettingsFigmaToggleRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(DesignTokens.ComponentSize.settingsRowHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = DesignTokens.Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = Modifier.size(25.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Figma gradient pill toggle
        Box(
            modifier = Modifier
                .size(width = 47.dp, height = 25.dp)
                .clip(CircleShape)
                .background(PicaphotoTheme.extendedColors.buttonBrush)
                .padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsFigmaNavRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(DesignTokens.ComponentSize.settingsRowHeight)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = DesignTokens.Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = Modifier.size(25.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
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
            modifier = Modifier
                .size(width = 11.dp, height = 8.dp)
                .rotate(90f),
        )
    }
}

@Composable
private fun DebugPerfPanel(
    state: SettingsUiState,
    modifier: Modifier = Modifier,
) {
    val realTag = stringResource(R.string.settings_debug_real)
    val fakeTag = stringResource(R.string.settings_debug_fake)
    fun tag(flag: Boolean) = if (flag) realTag else fakeTag

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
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
