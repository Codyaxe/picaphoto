package com.picaphoto.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.picaphoto.R
import com.picaphoto.domain.IndexingPhase
import com.picaphoto.domain.IndexingUiState
import com.picaphoto.ui.components.EmptyStateCard
import com.picaphoto.ui.components.PicaGradientSwitch
import com.picaphoto.ui.components.PicaPillActionButton
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun IndexingScreen(
    state: IndexingUiState,
    onTogglePause: () -> Unit,
    onScanNow: () -> Unit,
    onChargingOnlyChanged: (Boolean) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val pageColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageColor)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Full-page Settings child top bar with Back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.Spacing.s20, vertical = DesignTokens.Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.lg),
        ) {
            if (onBack != null) {
                val backIconRes = if (PicaphotoTheme.isDarkTheme) {
                    AppIcons.Drawables.BackWhite
                } else {
                    AppIcons.Drawables.BackArrow
                }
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
            }
            Text(
                text = stringResource(R.string.indexing_title),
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
                .padding(bottom = DesignTokens.Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
        ) {
            IndexingProgressCard(
                state = state,
                pageColor = cardColor,
                onTogglePause = onTogglePause,
                onScanNow = onScanNow,
            )

            ChargingOnlyCard(
                chargingOnly = state.chargingOnly,
                pageColor = cardColor,
                onChargingOnlyChanged = onChargingOnlyChanged,
            )

            if (state.totalCount == 0 && state.lastScanAt > 0L) {
                EmptyStateCard(
                    icon = AppIcons.PhotoLibrary,
                    title = stringResource(R.string.indexing_zero_photos),
                    body = stringResource(R.string.search_no_photos_indexed),
                )
            }
        }
    }
}

@Composable
private fun IndexingProgressCard(
    state: IndexingUiState,
    pageColor: Color,
    onTogglePause: () -> Unit,
    onScanNow: () -> Unit,
) {
    val phaseText = when (state.phase) {
        IndexingPhase.RUNNING -> stringResource(R.string.indexing_status_running)
        IndexingPhase.PAUSED -> stringResource(R.string.indexing_status_paused)
        IndexingPhase.WAITING_FOR_CHARGER -> stringResource(R.string.indexing_status_waiting_charge)
        IndexingPhase.IDLE -> stringResource(R.string.indexing_status_idle)
    }

    val lastScanLabel = if (state.lastScanAt > 0L) {
        val formatted = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(state.lastScanAt))
        stringResource(R.string.indexing_last_scan, formatted)
    } else {
        stringResource(R.string.indexing_never_scanned)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DesignTokens.Radii.md),
        color = pageColor,
        border = BorderStroke(DesignTokens.ComponentSize.borderThin, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DesignTokens.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = phaseText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = DesignTokens.PillShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = stringResource(R.string.indexing_rate_format, state.photosPerSec),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(
                            horizontal = DesignTokens.Spacing.sm,
                            vertical = DesignTokens.Spacing.xs,
                        ),
                    )
                }
            }

            // Gradient pill progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DesignTokens.ComponentSize.progressHeight)
                    .clip(DesignTokens.PillShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                val fraction = state.progressFraction.coerceIn(0f, 1f)
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(DesignTokens.PillShape)
                            .background(PicaphotoTheme.extendedColors.buttonBrush),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xxs)) {
                Text(
                    text = stringResource(
                        R.string.indexing_progress_counts,
                        state.indexedCount,
                        state.totalCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = lastScanLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
            ) {
                PicaPillActionButton(
                    text = if (state.phase == IndexingPhase.PAUSED) {
                        stringResource(R.string.indexing_resume)
                    } else {
                        stringResource(R.string.indexing_pause)
                    },
                    onClick = onTogglePause,
                    isPrimary = false,
                    leadingIcon = if (state.phase == IndexingPhase.PAUSED) AppIcons.Play else AppIcons.Pause,
                    modifier = Modifier.weight(1f),
                )

                PicaPillActionButton(
                    text = stringResource(R.string.indexing_scan_now),
                    onClick = onScanNow,
                    isPrimary = true,
                    leadingIcon = AppIcons.Refresh,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ChargingOnlyCard(
    chargingOnly: Boolean,
    pageColor: Color,
    onChargingOnlyChanged: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChargingOnlyChanged(!chargingOnly) },
        shape = RoundedCornerShape(DesignTokens.Radii.md),
        color = pageColor,
        border = BorderStroke(DesignTokens.ComponentSize.borderThin, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DesignTokens.Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
        ) {
            Icon(
                imageVector = AppIcons.Charging,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(DesignTokens.IconSize.md),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xxs),
            ) {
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
            PicaGradientSwitch(
                checked = chargingOnly,
                onCheckedChange = onChargingOnlyChanged,
            )
        }
    }
}

@Preview(showBackground = true, name = "Indexing Light")
@Composable
private fun IndexingLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        IndexingScreen(
            state = PreviewFixtures.sampleIndexingState,
            onTogglePause = {},
            onScanNow = {},
            onChargingOnlyChanged = {},
        )
    }
}

@Preview(showBackground = true, name = "Indexing Dark")
@Composable
private fun IndexingDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        IndexingScreen(
            state = PreviewFixtures.sampleIndexingState.copy(phase = IndexingPhase.PAUSED),
            onTogglePause = {},
            onScanNow = {},
            onChargingOnlyChanged = {},
        )
    }
}
