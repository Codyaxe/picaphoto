package com.picaphoto.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.camera.CameraController
import com.picaphoto.domain.PhotoResult
import com.picaphoto.ui.components.PicaBottomNavBar
import com.picaphoto.ui.components.PicaNavTab
import com.picaphoto.ui.components.PicaPillActionButton
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import kotlinx.coroutines.launch

/**
 * In-app dark photography studio view implementing Camera (44:1890) with live Camera2
 * viewfinder preview, front/back switch, aspect ratio toggle, grid overlay, and still JPEG capture.
 */
@Composable
fun CameraScreen(
    lastPhoto: PhotoResult?,
    onPhotoCaptured: (Uri?) -> Unit,
    onLastPhotoClick: (Long) -> Unit,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    onSelectPhotos: () -> Unit,
    onSelectHome: () -> Unit,
    showEmbeddedBottomBar: Boolean = false,
    enableLiveCamera: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }
    var lastCapturedPreviewUri by remember { mutableStateOf<Uri?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(enableLiveCamera) {
        if (enableLiveCamera && !hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val cameraController = remember(enableLiveCamera) {
        if (enableLiveCamera) CameraController(context) else null
    }
    DisposableEffect(cameraController) {
        onDispose {
            cameraController?.release()
        }
    }

    // Cycles: 0 -> 4:3, 1 -> 1:1, 2 -> 3:4 tall
    var aspectIndex by remember { mutableIntStateOf(2) }
    val targetRatio = when (aspectIndex) {
        0 -> 4f / 3f
        1 -> 1f
        else -> 3f / 4f
    }
    val aspectLabel = when (aspectIndex) {
        0 -> "4:3"
        1 -> "1:1"
        else -> "3:4"
    }
    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 260, easing = DesignTokens.Motion.standardEasing),
        label = "camera_aspect",
    )

    val flashAnim = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val shutterInteraction = remember { MutableInteractionSource() }
    val shutterPressed by shutterInteraction.collectIsPressedAsState()
    val shutterScale by animateFloatAsState(
        targetValue = if (shutterPressed) 0.90f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "shutter_scale",
    )

    val triggerCapture: () -> Unit = {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        } else {
            scope.launch {
                flashAnim.snapTo(0.8f)
                flashAnim.animateTo(0f, tween(durationMillis = 220))
            }
            cameraController?.captureStillPhoto { savedUri ->
                if (savedUri != null) {
                    lastCapturedPreviewUri = savedUri
                }
                onPhotoCaptured(savedUri)
            }
        }
    }

    val recentPreviewModel: Any? = lastCapturedPreviewUri ?: lastPhoto?.uri?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF161024),
                        DesignTokens.LightColors.onBackground,
                        Color(0xFF0E0A17),
                    ),
                ),
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Dark header: balanced back pill + PicaPhoto gradient wordmark + Settings gear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(DesignTokens.ComponentSize.headerHeight)
                .padding(horizontal = DesignTokens.Spacing.s20),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(DesignTokens.DarkColors.surfaceVariant)
                    .border(
                        width = 1.dp,
                        color = DesignTokens.LightColors.strokeLight.copy(alpha = 0.28f),
                        shape = CircleShape,
                    )
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = AppIcons.Drawables.BackWhite),
                    contentDescription = stringResource(R.string.action_back),
                    modifier = Modifier.size(width = 16.dp, height = 14.dp),
                )
            }

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium.copy(
                    brush = PicaphotoTheme.extendedColors.cameraWordmarkBrush,
                ),
            )

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(DesignTokens.DarkColors.surfaceVariant)
                    .border(
                        width = 1.dp,
                        color = DesignTokens.LightColors.strokeLight.copy(alpha = 0.28f),
                        shape = CircleShape,
                    )
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = AppIcons.Drawables.SettingsGear),
                    contentDescription = stringResource(R.string.nav_settings),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Live Viewfinder Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = DesignTokens.Spacing.s20, vertical = DesignTokens.Spacing.sm),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(animatedRatio, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(DesignTokens.Radii.viewerPhoto))
                    .background(DesignTokens.DarkColors.surfaceVariant)
                    .border(
                        width = 1.dp,
                        color = DesignTokens.LightColors.strokeLight.copy(alpha = 0.30f),
                        shape = RoundedCornerShape(DesignTokens.Radii.viewerPhoto),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (enableLiveCamera && hasCameraPermission && cameraController != null) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).also { tv ->
                                cameraController.attachAndStart(tv, useFrontCamera)
                            }
                        },
                        update = { tv ->
                            cameraController.switchCamera(useFrontCamera)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (!enableLiveCamera) {
                    Image(
                        painter = painterResource(id = AppIcons.Drawables.SampleLakeDusk),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(DesignTokens.Spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md, Alignment.CenterVertically),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = DesignTokens.DarkColors.primary,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = stringResource(R.string.camera_permission_prompt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DesignTokens.LightColors.pureWhite,
                            textAlign = TextAlign.Center,
                        )
                        PicaPillActionButton(
                            text = stringResource(R.string.camera_allow_button),
                            useGradient = false,
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        )
                    }
                }

                // Subtle studio vignette scrim for crisp HUD contrast
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x550E0A17),
                                    Color.Transparent,
                                    Color(0x770E0A17),
                                ),
                            ),
                        ),
                )

                // Viewfinder corner reticles & optional 3x3 rule-of-thirds grid
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (showGrid) {
                        val gridColor = Color.White.copy(alpha = 0.22f)
                        val stroke = 1.dp.toPx()
                        drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = stroke)
                        drawLine(gridColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = stroke)
                        drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = stroke)
                        drawLine(gridColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = stroke)
                    }

                    val pad = 18.dp.toPx()
                    val arm = 20.dp.toPx()
                    val cornerStroke = 2.dp.toPx()
                    val cornerColor = Color.White.copy(alpha = 0.65f)
                    drawLine(cornerColor, Offset(pad, pad), Offset(pad + arm, pad), cornerStroke, StrokeCap.Round)
                    drawLine(cornerColor, Offset(pad, pad), Offset(pad, pad + arm), cornerStroke, StrokeCap.Round)
                    drawLine(cornerColor, Offset(w - pad, pad), Offset(w - pad - arm, pad), cornerStroke, StrokeCap.Round)
                    drawLine(cornerColor, Offset(w - pad, pad), Offset(w - pad, pad + arm), cornerStroke, StrokeCap.Round)
                    drawLine(cornerColor, Offset(pad, h - pad), Offset(pad + arm, h - pad), cornerStroke, StrokeCap.Round)
                    drawLine(cornerColor, Offset(pad, h - pad), Offset(pad, h - pad - arm), cornerStroke, StrokeCap.Round)
                    drawLine(cornerColor, Offset(w - pad, h - pad), Offset(w - pad - arm, h - pad), cornerStroke, StrokeCap.Round)
                    drawLine(cornerColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - arm), cornerStroke, StrokeCap.Round)
                }

                // Bottom HUD pill bar inside viewfinder: Aspect Ratio + Flip Camera + Grid Toggle
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = DesignTokens.Spacing.md, vertical = DesignTokens.Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(DesignTokens.Radii.cta))
                            .background(Color(0x99161024))
                            .border(
                                width = 1.dp,
                                color = DesignTokens.LightColors.strokeLight.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(DesignTokens.Radii.cta),
                            )
                            .clickable { aspectIndex = (aspectIndex + 1) % 3 }
                            .padding(horizontal = DesignTokens.Spacing.md, vertical = 6.dp),
                    ) {
                        Text(
                            text = aspectLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = DesignTokens.LightColors.pureWhite,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0x99161024))
                                .border(
                                    width = 1.dp,
                                    color = DesignTokens.LightColors.strokeLight.copy(alpha = 0.3f),
                                    shape = CircleShape,
                                )
                                .clickable { useFrontCamera = !useFrontCamera },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = stringResource(R.string.camera_flip_cd),
                                tint = DesignTokens.LightColors.pureWhite,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (showGrid) MaterialTheme.colorScheme.primary.copy(alpha = 0.78f) else Color(0x99161024),
                                )
                                .border(
                                    width = 1.dp,
                                    color = DesignTokens.LightColors.strokeLight.copy(alpha = 0.3f),
                                    shape = CircleShape,
                                )
                                .clickable { showGrid = !showGrid },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                                contentDescription = stringResource(R.string.camera_grid_cd),
                                tint = DesignTokens.LightColors.pureWhite,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (flashAnim.value > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DesignTokens.LightColors.pureWhite.copy(alpha = flashAnim.value)),
                    )
                }
            }
        }

        // Balanced studio shutter dock: Recent Shot — Tactile Shutter — Photos shortcut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
                .padding(horizontal = DesignTokens.Spacing.s30),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(DesignTokens.Radii.md))
                        .background(DesignTokens.DarkColors.surfaceVariant)
                        .border(
                            width = 1.5.dp,
                            color = DesignTokens.LightColors.pureWhite.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(DesignTokens.Radii.md),
                        )
                        .clickable(enabled = lastPhoto != null) {
                            lastPhoto?.let { onLastPhotoClick(it.id) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (recentPreviewModel != null) {
                        AsyncImage(
                            model = recentPreviewModel,
                            contentDescription = stringResource(R.string.camera_last_photo_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.camera_recent_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = DesignTokens.DarkColors.onSurfaceVariant,
                )
            }

            // Capture Shutter Button
            Box(
                modifier = Modifier
                    .size(DesignTokens.ComponentSize.shutterOuter)
                    .graphicsLayer {
                        scaleX = shutterScale
                        scaleY = shutterScale
                    }
                    .clip(CircleShape)
                    .background(DesignTokens.LightColors.pureWhite)
                    .clickable(
                        interactionSource = shutterInteraction,
                        indication = null,
                        onClick = triggerCapture,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(DesignTokens.LightColors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(PicaphotoTheme.extendedColors.heroTextBrush),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(DesignTokens.DarkColors.surfaceVariant)
                        .border(
                            width = 1.dp,
                            color = DesignTokens.LightColors.strokeLight.copy(alpha = 0.35f),
                            shape = CircleShape,
                        )
                        .clickable(onClick = onSelectPhotos),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(R.string.camera_photos_label),
                        tint = DesignTokens.LightColors.pureWhite,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.camera_photos_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = DesignTokens.DarkColors.onSurfaceVariant,
                )
            }
        }

        if (showEmbeddedBottomBar) {
            PicaBottomNavBar(
                selectedTab = PicaNavTab.CAMERA,
                onSelectPhotos = onSelectPhotos,
                onSelectHome = onSelectHome,
                onSelectCamera = triggerCapture,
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
            onPhotoCaptured = {},
            onLastPhotoClick = {},
            onBack = {},
            onSettingsClick = {},
            onSelectPhotos = {},
            onSelectHome = {},
            showEmbeddedBottomBar = true,
            enableLiveCamera = false,
        )
    }
}

