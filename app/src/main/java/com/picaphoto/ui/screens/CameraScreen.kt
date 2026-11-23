package com.picaphoto.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.domain.PhotoResult
import com.picaphoto.ui.components.PicaBottomNavBar
import com.picaphoto.ui.components.PicaNavTab
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme

/**
 * Implements Figma "Camera" screen (node 44:1890).
 */
@Composable
fun CameraScreen(
    lastPhoto: PhotoResult?,
    onCaptureClick: () -> Unit,
    onLastPhotoClick: (Long) -> Unit,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    onSelectPhotos: () -> Unit,
    onSelectHome: () -> Unit,
    showEmbeddedBottomBar: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignTokens.LightColors.onBackground),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Dark header: "PicaPhoto" gradient wordmark + settings gear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(DesignTokens.ComponentSize.headerHeight)
                .padding(horizontal = DesignTokens.Spacing.s30),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium.copy(
                    brush = PicaphotoTheme.extendedColors.cameraWordmarkBrush,
                ),
            )
            Image(
                painter = painterResource(id = AppIcons.Drawables.SettingsGear),
                contentDescription = stringResource(R.string.nav_settings),
                modifier = Modifier
                    .size(DesignTokens.IconSize.settings)
                    .clickable(onClick = onSettingsClick),
            )
        }

        // Photo preview stage + Back arrow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = DesignTokens.Spacing.s15),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = DesignTokens.Spacing.xs, top = DesignTokens.Spacing.xs)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = AppIcons.Drawables.BackWhite),
                    contentDescription = stringResource(R.string.action_back),
                    modifier = Modifier.size(width = 18.dp, height = 16.dp),
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = DesignTokens.Spacing.xl)
                    .fillMaxWidth()
                    .height(DesignTokens.ComponentSize.cameraStageHeight)
                    .padding(horizontal = DesignTokens.Spacing.xs)
                    .clip(RoundedCornerShape(DesignTokens.Radii.viewerPhoto))
                    .background(DesignTokens.DarkColors.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (lastPhoto != null && lastPhoto.uri.isNotBlank()) {
                    AsyncImage(
                        model = lastPhoto.uri,
                        contentDescription = stringResource(R.string.camera_last_photo_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        painter = painterResource(id = AppIcons.Drawables.SampleLakeDusk),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Shutter row: spacer + layered capture button + Last Photo Taken thumbnail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(117.dp)
                .padding(horizontal = DesignTokens.Spacing.s15),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s30, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Top,
        ) {
            Spacer(modifier = Modifier.size(DesignTokens.ComponentSize.shutterOuter))

            // Capture Button
            Box(
                modifier = Modifier
                    .size(DesignTokens.ComponentSize.shutterOuter)
                    .clip(CircleShape)
                    .background(DesignTokens.LightColors.pureWhite)
                    .clickable(onClick = onCaptureClick),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 63.dp, height = 66.dp)
                        .clip(RoundedCornerShape(DesignTokens.Radii.shutter))
                        .background(DesignTokens.LightColors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 49.dp, height = 50.dp)
                            .clip(RoundedCornerShape(DesignTokens.Radii.shutter))
                            .background(PicaphotoTheme.extendedColors.heroTextBrush),
                    )
                }
            }

            // Last Photo Taken thumbnail
            Box(
                modifier = Modifier
                    .size(DesignTokens.ComponentSize.shutterOuter),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(DesignTokens.ComponentSize.lastPhotoThumb)
                        .clip(RoundedCornerShape(DesignTokens.Radii.lastPhoto))
                        .background(DesignTokens.LightColors.primaryContainer)
                        .clickable(enabled = lastPhoto != null) {
                            lastPhoto?.let { onLastPhotoClick(it.id) }
                        },
                ) {
                    if (lastPhoto != null && lastPhoto.uri.isNotBlank()) {
                        AsyncImage(
                            model = lastPhoto.uri,
                            contentDescription = stringResource(R.string.camera_last_photo_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }

        if (showEmbeddedBottomBar) {
            PicaBottomNavBar(
                selectedTab = PicaNavTab.CAMERA,
                onSelectPhotos = onSelectPhotos,
                onSelectHome = onSelectHome,
                onSelectCamera = onCaptureClick,
            )
        }
    }
}

@Preview(showBackground = true, name = "Camera (44:1890)")
@Composable
private fun CameraPreview() {
    PicaphotoTheme(darkTheme = false) {
        CameraScreen(
            lastPhoto = null,
            onCaptureClick = {},
            onLastPhotoClick = {},
            onBack = {},
            onSettingsClick = {},
            onSelectPhotos = {},
            onSelectHome = {},
            showEmbeddedBottomBar = true,
        )
    }
}
