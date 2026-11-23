package com.picaphoto.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.picaphoto.R
import com.picaphoto.domain.IndexingPhase
import com.picaphoto.domain.IndexingUiState
import com.picaphoto.ui.components.EmptyStateCard
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndexingScreen(
    state: IndexingUiState,
    onTogglePause: () -> Unit,
    onScanNow: () -> Unit,
    onChargingOnlyChanged: (Boolean) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.indexing_title)) },
                navigationIcon = {
                    if (onBack != null) {
                        androidx.compose.material3.IconButton(onClick = onBack) {
                            Icon(
                                imageVector = AppIcons.Back,
                                contentDescription = stringResource(R.string.action_back),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(DesignTokens.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.lg),
        ) {
            IndexingProgressCard(
                state = state,
                onTogglePause = onTogglePause,
                onScanNow = onScanNow,
            )

            ChargingOnlyCard(
                chargingOnly = state.chargingOnly,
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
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
                Text(
                    text = stringResource(R.string.indexing_rate_format, state.photosPerSec),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            LinearProgressIndicator(
                progress = { state.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DesignTokens.ComponentSize.progressHeight)
                    .clip(DesignTokens.PillShape),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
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
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
            ) {
                OutlinedButton(
                    onClick = onTogglePause,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (state.phase == IndexingPhase.PAUSED) AppIcons.Play else AppIcons.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(DesignTokens.IconSize.sm),
                    )
                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.xs))
                    Text(
                        text = if (state.phase == IndexingPhase.PAUSED) {
                            stringResource(R.string.indexing_resume)
                        } else {
                            stringResource(R.string.indexing_pause)
                        },
                    )
                }

                Button(
                    onClick = onScanNow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = AppIcons.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(DesignTokens.IconSize.sm),
                    )
                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.xs))
                    Text(text = stringResource(R.string.indexing_scan_now))
                }
            }
        }
    }
}

@Composable
private fun ChargingOnlyCard(
    chargingOnly: Boolean,
    onChargingOnlyChanged: (Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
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
            Column(modifier = Modifier.weight(1f)) {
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
