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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.picaphoto.R
import com.picaphoto.domain.PermissionSnapshot
import com.picaphoto.domain.PhotoAccessLevel
import com.picaphoto.ui.companion.CompanionExpression
import com.picaphoto.ui.companion.CompanionSkin
import com.picaphoto.ui.companion.MockupCompanionSkin
import com.picaphoto.ui.components.PermissionStatusPill
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme

@Composable
fun OnboardingScreen(
    permissions: PermissionSnapshot,
    companionSkin: CompanionSkin,
    onRequestPhotos: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestMic: () -> Unit,
    onSkipOptional: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(DesignTokens.Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
        ) {
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.sm))
            companionSkin.Render(
                expression = if (permissions.canReadPhotos) CompanionExpression.HAPPY else CompanionExpression.IDLE,
                mouthOpen = 0f,
                modifier = Modifier.size(DesignTokens.ComponentSize.companionLarge),
            )

            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            PermissionExplanationCard(
                icon = AppIcons.PhotoLibrary,
                title = stringResource(R.string.perm_photos_title),
                description = if (permissions.photoAccess == PhotoAccessLevel.PARTIAL) {
                    stringResource(R.string.perm_photos_partial)
                } else {
                    stringResource(R.string.perm_photos_desc)
                },
                statusLabel = when (permissions.photoAccess) {
                    PhotoAccessLevel.FULL -> stringResource(R.string.perm_status_granted)
                    PhotoAccessLevel.PARTIAL -> stringResource(R.string.perm_status_partial)
                    PhotoAccessLevel.NONE -> stringResource(R.string.perm_status_denied)
                },
                isGranted = permissions.photoAccess == PhotoAccessLevel.FULL,
                isPartial = permissions.photoAccess == PhotoAccessLevel.PARTIAL,
                actionLabel = stringResource(R.string.onboarding_request_photos),
                showSkip = false,
                onAction = onRequestPhotos,
                onSkip = {},
            )

            PermissionExplanationCard(
                icon = AppIcons.LocationOn,
                title = stringResource(R.string.perm_location_title),
                description = stringResource(R.string.perm_location_desc),
                statusLabel = if (permissions.hasMediaLocation) {
                    stringResource(R.string.perm_status_granted)
                } else {
                    stringResource(R.string.perm_status_denied)
                },
                isGranted = permissions.hasMediaLocation,
                isPartial = false,
                actionLabel = stringResource(R.string.onboarding_request_location),
                showSkip = !permissions.hasMediaLocation,
                onAction = onRequestLocation,
                onSkip = onSkipOptional,
            )

            PermissionExplanationCard(
                icon = AppIcons.Mic,
                title = stringResource(R.string.perm_mic_title),
                description = stringResource(R.string.perm_mic_desc),
                statusLabel = if (permissions.hasRecordAudio) {
                    stringResource(R.string.perm_status_granted)
                } else {
                    stringResource(R.string.perm_status_denied)
                },
                isGranted = permissions.hasRecordAudio,
                isPartial = false,
                actionLabel = stringResource(R.string.onboarding_request_mic),
                showSkip = !permissions.hasRecordAudio,
                onAction = onRequestMic,
                onSkip = onSkipOptional,
            )

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.sm))

            Button(
                onClick = onContinue,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.onboarding_start_button))
            }
        }
    }
}

@Composable
private fun PermissionExplanationCard(
    icon: ImageVector,
    title: String,
    description: String,
    statusLabel: String,
    isGranted: Boolean,
    isPartial: Boolean,
    actionLabel: String,
    showSkip: Boolean,
    onAction: () -> Unit,
    onSkip: () -> Unit,
) {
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
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(DesignTokens.IconSize.md),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                PermissionStatusPill(
                    label = statusLabel,
                    isGranted = isGranted,
                    isPartial = isPartial,
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!isGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onAction,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(text = actionLabel)
                    }
                    if (showSkip) {
                        TextButton(onClick = onSkip) {
                            Text(text = stringResource(R.string.action_skip))
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Onboarding Light")
@Composable
private fun OnboardingLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        OnboardingScreen(
            permissions = PermissionSnapshot(
                photoAccess = PhotoAccessLevel.PARTIAL,
                hasMediaLocation = false,
                hasRecordAudio = false,
            ),
            companionSkin = MockupCompanionSkin,
            onRequestPhotos = {},
            onRequestLocation = {},
            onRequestMic = {},
            onSkipOptional = {},
            onContinue = {},
        )
    }
}

@Preview(showBackground = true, name = "Onboarding Dark")
@Composable
private fun OnboardingDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        OnboardingScreen(
            permissions = PreviewFixtures.samplePermissions,
            companionSkin = MockupCompanionSkin,
            onRequestPhotos = {},
            onRequestLocation = {},
            onRequestMic = {},
            onSkipOptional = {},
            onContinue = {},
        )
    }
}
