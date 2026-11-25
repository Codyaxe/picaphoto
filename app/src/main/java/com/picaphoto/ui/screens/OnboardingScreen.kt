package com.picaphoto.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.picaphoto.R
import com.picaphoto.domain.PermissionSnapshot
import com.picaphoto.domain.PhotoAccessLevel
import com.picaphoto.ui.companion.CompanionSkin
import com.picaphoto.ui.companion.MockupCompanionSkin
import com.picaphoto.ui.components.PermissionStatusPill
import com.picaphoto.ui.components.PicaPillActionButton
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    permissions: PermissionSnapshot,
    companionSkin: CompanionSkin,
    onRequestPhotos: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestMic: () -> Unit,
    onSkipOptional: () -> Unit,
    onContinue: () -> Unit,
    initialShowPermissionsSheet: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showPermissionsSheet by remember { mutableStateOf(initialShowPermissionsSheet) }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed Figma onboarding artwork (cherry blossoms, hills, Pica)
        Image(
            painter = painterResource(id = AppIcons.Drawables.OnboardingBg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = DesignTokens.Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Header: Camera logo + Hero gradient title & subtitle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 52.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = AppIcons.Drawables.LogoCamera),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(DesignTokens.IconSize.logo),
                )
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.xs))
                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = DesignTokens.HeroTitleStyle.copy(
                        brush = PicaphotoTheme.extendedColors.heroTextBrush,
                    ),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.onboarding_subtitle),
                    style = DesignTokens.HeroSubtitleStyle.copy(
                        brush = PicaphotoTheme.extendedColors.heroTextBrush,
                    ),
                    textAlign = TextAlign.Center,
                )
            }

            // Bottom CTA Button ("Get Started")
            Box(
                modifier = Modifier
                    .padding(bottom = 48.dp)
                    .width(DesignTokens.ComponentSize.onboardingCtaWidth)
                    .height(DesignTokens.ComponentSize.onboardingCtaHeight)
                    .shadow(
                        elevation = DesignTokens.Elevation.cta,
                        shape = RoundedCornerShape(DesignTokens.Radii.cta),
                    )
                    .clip(RoundedCornerShape(DesignTokens.Radii.cta))
                    .background(PicaphotoTheme.extendedColors.buttonBrush)
                    .border(
                        width = DesignTokens.ComponentSize.borderThin,
                        color = DesignTokens.LightColors.strokeLight,
                        shape = RoundedCornerShape(DesignTokens.Radii.cta),
                    )
                    .clickable { showPermissionsSheet = true },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.onboarding_get_started),
                    style = DesignTokens.CtaLabelStyle,
                    color = DesignTokens.LightColors.pureWhite,
                )
            }
        }
    }

    if (showPermissionsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPermissionsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(
                topStart = DesignTokens.Radii.sheet,
                topEnd = DesignTokens.Radii.sheet,
            ),
        ) {
            PermissionsSheetContent(
                permissions = permissions,
                onRequestPhotos = onRequestPhotos,
                onRequestLocation = onRequestLocation,
                onRequestMic = onRequestMic,
                onSkipOptional = {
                    showPermissionsSheet = false
                    onSkipOptional()
                },
                onContinue = {
                    showPermissionsSheet = false
                    onContinue()
                },
            )
        }
    }
}

@Composable
fun PermissionsDrawerScreen(
    permissions: PermissionSnapshot,
    onRequestPhotos: () -> Unit,
    onRequestVideos: () -> Unit = onRequestPhotos,
    onRequestLocation: () -> Unit,
    onRequestMic: () -> Unit,
    onRequestCamera: () -> Unit = {},
    onOpenSystemSettings: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageColor = if (PicaphotoTheme.isDarkTheme) {
        MaterialTheme.colorScheme.background
    } else {
        DesignTokens.LightColors.pureWhite
    }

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
            val backIconRes = if (PicaphotoTheme.isDarkTheme) {
                AppIcons.Drawables.BackWhite
            } else {
                AppIcons.Drawables.BackArrow
            }
            Image(
                painter = painterResource(id = backIconRes),
                contentDescription = stringResource(R.string.action_back),
                modifier = Modifier
                    .size(width = 22.dp, height = 22.dp)
                    .clickable(onClick = onBack),
            )
            Text(
                text = stringResource(R.string.settings_privacy_permissions),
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
            Text(
                text = stringResource(R.string.onboarding_permissions_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            PermissionCardsList(
                permissions = permissions,
                onRequestPhotos = onRequestPhotos,
                onRequestVideos = onRequestVideos,
                onRequestLocation = onRequestLocation,
                onRequestMic = onRequestMic,
                onRequestCamera = onRequestCamera,
                onOpenSystemSettings = onOpenSystemSettings,
                includeExtendedMediaAndCamera = true,
                showSkipActions = false,
                onSkipOptional = {},
            )
        }
    }
}

@Composable
private fun PermissionsSheetContent(
    permissions: PermissionSnapshot,
    onRequestPhotos: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestMic: () -> Unit,
    onSkipOptional: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DesignTokens.Spacing.lg)
            .padding(bottom = DesignTokens.Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
    ) {
        Text(
            text = stringResource(R.string.onboarding_permissions_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.onboarding_permissions_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        PermissionCardsList(
            permissions = permissions,
            onRequestPhotos = onRequestPhotos,
            onRequestLocation = onRequestLocation,
            onRequestMic = onRequestMic,
            showSkipActions = true,
            onSkipOptional = onSkipOptional,
        )

        PicaPillActionButton(
            text = stringResource(R.string.onboarding_start_button),
            onClick = onContinue,
            isPrimary = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PermissionCardsList(
    permissions: PermissionSnapshot,
    onRequestPhotos: () -> Unit,
    onRequestVideos: () -> Unit = onRequestPhotos,
    onRequestLocation: () -> Unit,
    onRequestMic: () -> Unit,
    onRequestCamera: () -> Unit = {},
    onOpenSystemSettings: (() -> Unit)? = null,
    includeExtendedMediaAndCamera: Boolean = false,
    showSkipActions: Boolean,
    onSkipOptional: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md)) {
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

        if (includeExtendedMediaAndCamera) {
            PermissionExplanationCard(
                icon = Icons.Rounded.Videocam,
                title = stringResource(R.string.perm_videos_title),
                description = stringResource(R.string.perm_videos_desc),
                statusLabel = if (permissions.canReadVideos) {
                    stringResource(R.string.perm_status_granted)
                } else {
                    stringResource(R.string.perm_status_denied)
                },
                isGranted = permissions.canReadVideos,
                isPartial = false,
                actionLabel = stringResource(R.string.videos_allow_button),
                showSkip = false,
                onAction = onRequestVideos,
                onSkip = {},
            )
        }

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
            showSkip = showSkipActions && !permissions.hasMediaLocation,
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
            showSkip = showSkipActions && !permissions.hasRecordAudio,
            onAction = onRequestMic,
            onSkip = onSkipOptional,
        )

        if (includeExtendedMediaAndCamera) {
            PermissionExplanationCard(
                icon = Icons.Rounded.PhotoCamera,
                title = stringResource(R.string.perm_camera_title),
                description = stringResource(R.string.perm_camera_desc),
                statusLabel = if (permissions.hasCamera) {
                    stringResource(R.string.perm_status_granted)
                } else {
                    stringResource(R.string.perm_status_denied)
                },
                isGranted = permissions.hasCamera,
                isPartial = false,
                actionLabel = stringResource(R.string.perm_request_camera),
                showSkip = false,
                onAction = onRequestCamera,
                onSkip = {},
            )

            if (onOpenSystemSettings != null) {
                val cardColor = if (PicaphotoTheme.isDarkTheme) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    DesignTokens.LightColors.pureWhite
                }
                androidx.compose.material3.Surface(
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(DesignTokens.IconSize.md),
                            )
                            Text(
                                text = stringResource(R.string.perm_open_system_settings),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.perm_open_system_settings_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PicaPillActionButton(
                            text = stringResource(R.string.perm_open_system_settings),
                            onClick = onOpenSystemSettings,
                            isPrimary = false,
                        )
                    }
                }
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
    val cardColor = if (PicaphotoTheme.isDarkTheme) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        DesignTokens.LightColors.pureWhite
    }
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DesignTokens.Radii.md),
        color = cardColor,
        border = BorderStroke(DesignTokens.ComponentSize.borderThin, MaterialTheme.colorScheme.outlineVariant),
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
                    PicaPillActionButton(
                        text = actionLabel,
                        onClick = onAction,
                        isPrimary = true,
                    )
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

@Preview(showBackground = true, name = "Onboarding Hero (9:67)")
@Composable
private fun OnboardingLightPreview() {
    PicaphotoTheme(darkTheme = false) {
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

@Preview(showBackground = true, name = "Onboarding Permissions Dark")
@Composable
private fun OnboardingDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        PermissionsSheetContent(
            permissions = PermissionSnapshot(
                photoAccess = PhotoAccessLevel.PARTIAL,
                hasMediaLocation = false,
                hasRecordAudio = false,
            ),
            onRequestPhotos = {},
            onRequestLocation = {},
            onRequestMic = {},
            onSkipOptional = {},
            onContinue = {},
        )
    }
}
