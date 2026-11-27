package com.picaphoto.ui.screens

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import android.widget.ImageView
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.domain.PhotoDetail
import com.picaphoto.ui.components.EmptyStateCard
import com.picaphoto.ui.components.PicaDrawerChevronPill
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Implements Figma "Photo View" (node 44:1669) with prev/next arrows, Share, Info sheet, and Delete.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoViewerScreen(
    detail: PhotoDetail?,
    hasLocationPermission: Boolean,
    hasPrev: Boolean = false,
    hasNext: Boolean = false,
    onPrevPhoto: () -> Unit = {},
    onNextPhoto: () -> Unit = {},
    onShare: () -> Unit = {},
    onDelete: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showInfoSheet by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Light/Dark top header: readable gradient "PicaPhoto" + settings gear
        val isDark = PicaphotoTheme.isDarkTheme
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
                    brush = if (isDark) {
                        PicaphotoTheme.extendedColors.cameraWordmarkBrush
                    } else {
                        PicaphotoTheme.extendedColors.buttonBrush
                    },
                ),
            )
            Image(
                painter = painterResource(
                    id = if (isDark) AppIcons.Drawables.SettingsGear else AppIcons.Drawables.SettingsPurple,
                ),
                contentDescription = stringResource(R.string.nav_settings),
                colorFilter = if (isDark) ColorFilter.tint(MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier
                    .size(DesignTokens.IconSize.settings)
                    .clickable(onClick = onSettingsClick),
            )
        }

        if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateCard(
                    icon = AppIcons.PhotoLibrary,
                    title = stringResource(R.string.viewer_not_found),
                    body = "",
                )
            }
            return@Column
        }

        // Photo stage with pinch-to-zoom, double-tap zoom, pan, back button, and prev/next chevrons
        var scale by remember(detail.id) { mutableFloatStateOf(1f) }
        var offset by remember(detail.id) { mutableStateOf(Offset.Zero) }
        var stageSize by remember { mutableStateOf(IntSize.Zero) }
        val isZoomed = scale > 1.05f

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = DesignTokens.Spacing.s10),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = DesignTokens.Spacing.s10, top = DesignTokens.Spacing.xs)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(
                        id = if (isDark) AppIcons.Drawables.BackWhite else AppIcons.Drawables.BackPurple,
                    ),
                    contentDescription = stringResource(R.string.action_back),
                    colorFilter = if (isDark) ColorFilter.tint(MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.size(width = 18.dp, height = 16.dp),
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = DesignTokens.Spacing.sm)
                    .fillMaxWidth()
                    .height(DesignTokens.ComponentSize.photoStageHeight)
                    .clip(RoundedCornerShape(DesignTokens.Radii.viewerPhoto))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .onSizeChanged { stageSize = it }
                    .pointerInput(detail.id) {
                        detectTapGestures(
                            onDoubleTap = { tapPos ->
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    val targetScale = 2.5f
                                    val centerX = stageSize.width / 2f
                                    val centerY = stageSize.height / 2f
                                    val maxX = ((stageSize.width * (targetScale - 1f)) / 2f).coerceAtLeast(0f)
                                    val maxY = ((stageSize.height * (targetScale - 1f)) / 2f).coerceAtLeast(0f)
                                    val dx = ((centerX - tapPos.x) * (targetScale - 1f)).coerceIn(-maxX, maxX)
                                    val dy = ((centerY - tapPos.y) * (targetScale - 1f)).coerceIn(-maxY, maxY)
                                    scale = targetScale
                                    offset = Offset(dx, dy)
                                }
                            },
                        )
                    }
                    .pointerInput(detail.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            if (newScale <= 1.01f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                val maxX = ((stageSize.width * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                                val maxY = ((stageSize.height * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                                val nextX = (offset.x + pan.x).coerceIn(-maxX, maxX)
                                val nextY = (offset.y + pan.y).coerceIn(-maxY, maxY)
                                scale = newScale
                                offset = Offset(nextX, nextY)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val photoModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
                val isGif = !detail.isVideo && detail.mimeType.equals("image/gif", ignoreCase = true)
                when {
                    detail.isVideo && detail.uri.isNotBlank() -> {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx).apply {
                                        setAnchorView(this@apply)
                                    }
                                    setMediaController(controller)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        start()
                                    }
                                }
                            },
                            update = { view ->
                                if (view.tag != detail.uri) {
                                    view.tag = detail.uri
                                    view.setVideoURI(Uri.parse(detail.uri))
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    isGif && detail.uri.isNotBlank() -> {
                        val context = LocalContext.current
                        val drawable by produceState<android.graphics.drawable.Drawable?>(
                            initialValue = null,
                            key1 = detail.uri,
                        ) {
                            value = withContext(Dispatchers.IO) {
                                runCatching {
                                    val src = ImageDecoder.createSource(context.contentResolver, Uri.parse(detail.uri))
                                    ImageDecoder.decodeDrawable(src)
                                }.getOrNull()
                            }
                        }
                        val loadedDrawable = drawable
                        if (loadedDrawable != null) {
                            AndroidView(
                                factory = { ctx ->
                                    ImageView(ctx).apply {
                                        scaleType = ImageView.ScaleType.FIT_CENTER
                                    }
                                },
                                update = { iv ->
                                    if (iv.drawable !== loadedDrawable) {
                                        iv.setImageDrawable(loadedDrawable)
                                        (loadedDrawable as? AnimatedImageDrawable)?.start()
                                    }
                                },
                                modifier = photoModifier,
                            )
                        } else {
                            AsyncImage(
                                model = detail.uri,
                                contentDescription = stringResource(R.string.viewer_title),
                                contentScale = ContentScale.Fit,
                                modifier = photoModifier,
                            )
                        }
                    }
                    detail.uri.isNotBlank() -> {
                        AsyncImage(
                            model = detail.uri,
                            contentDescription = stringResource(R.string.viewer_title),
                            contentScale = ContentScale.Fit,
                            modifier = photoModifier,
                        )
                    }
                    else -> {
                        Image(
                            painter = painterResource(id = AppIcons.Drawables.SampleLakeDusk),
                            contentDescription = stringResource(R.string.viewer_title),
                            contentScale = ContentScale.Fit,
                            modifier = photoModifier,
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isZoomed,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = DesignTokens.Spacing.md),
                ) {
                    Surface(
                        shape = DesignTokens.PillShape,
                        color = DesignTokens.LightColors.pureBlack.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clip(DesignTokens.PillShape)
                            .clickable {
                                scale = 1f
                                offset = Offset.Zero
                            },
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", scale)}× • ${stringResource(R.string.viewer_zoom_reset)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) DesignTokens.picaLavender else DesignTokens.picaWhite,
                            modifier = Modifier.padding(
                                horizontal = DesignTokens.Spacing.md,
                                vertical = DesignTokens.Spacing.xs,
                            ),
                        )
                    }
                }
            }

            if (hasPrev && !isZoomed) {
                if (isDark) {
                    PicaDrawerChevronPill(
                        rotationDegrees = -90f,
                        contentDescription = stringResource(R.string.viewer_prev_cd),
                        pillSize = 29.dp,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clickable(onClick = onPrevPhoto),
                    )
                } else {
                    Image(
                        painter = painterResource(id = AppIcons.Drawables.ChevronRightPill),
                        contentDescription = stringResource(R.string.viewer_prev_cd),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(29.dp)
                            .rotate(-90f)
                            .clickable(onClick = onPrevPhoto),
                    )
                }
            }

            if (hasNext && !isZoomed) {
                if (isDark) {
                    PicaDrawerChevronPill(
                        rotationDegrees = 90f,
                        contentDescription = stringResource(R.string.viewer_next_cd),
                        pillSize = 29.dp,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clickable(onClick = onNextPhoto),
                    )
                } else {
                    Image(
                        painter = painterResource(id = AppIcons.Drawables.ChevronRightPill),
                        contentDescription = stringResource(R.string.viewer_next_cd),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(29.dp)
                            .rotate(90f)
                            .clickable(onClick = onNextPhoto),
                    )
                }
            }
        }

        // Bottom Photo Actions bar: Share, Info, Delete
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(DesignTokens.ComponentSize.photoActionBarHeight)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 48.dp, vertical = DesignTokens.Spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isDark) {
                ViewerDarkActionButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.viewer_share),
                    onClick = onShare,
                )
                ViewerDarkActionButton(
                    icon = Icons.Rounded.Info,
                    contentDescription = stringResource(R.string.viewer_info),
                    onClick = { showInfoSheet = true },
                )
                ViewerDarkActionButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.viewer_delete),
                    onClick = { confirmDelete = true },
                )
            } else {
                Image(
                    painter = painterResource(id = AppIcons.Drawables.PhotoShare),
                    contentDescription = stringResource(R.string.viewer_share),
                    modifier = Modifier
                        .size(DesignTokens.ComponentSize.photoActionButton)
                        .clip(CircleShape)
                        .clickable(onClick = onShare),
                )
                Image(
                    painter = painterResource(id = AppIcons.Drawables.PhotoInfo),
                    contentDescription = stringResource(R.string.viewer_info),
                    modifier = Modifier
                        .size(DesignTokens.ComponentSize.photoActionButton)
                        .clip(CircleShape)
                        .clickable { showInfoSheet = true },
                )
                Image(
                    painter = painterResource(id = AppIcons.Drawables.PhotoDelete),
                    contentDescription = stringResource(R.string.viewer_delete),
                    modifier = Modifier
                        .size(DesignTokens.ComponentSize.photoActionButton)
                        .clip(CircleShape)
                        .clickable { confirmDelete = true },
                )
            }
        }
    }

    if (showInfoSheet && detail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(
                topStart = DesignTokens.Radii.sheet,
                topEnd = DesignTokens.Radii.sheet,
            ),
        ) {
            PhotoMetadataSheet(
                detail = detail,
                hasLocationPermission = hasLocationPermission,
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text(text = stringResource(R.string.viewer_delete_confirm_title)) },
            text = { Text(text = stringResource(R.string.viewer_delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoMetadataSheet(
    detail: PhotoDetail,
    hasLocationPermission: Boolean,
) {
    val dateText = if (detail.dateTaken > 0L) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(detail.dateTaken))
    } else {
        stringResource(R.string.viewer_unknown_date)
    }

    val placeText = when {
        !hasLocationPermission -> stringResource(R.string.viewer_place_disabled)
        !detail.placeName.isNullOrBlank() -> detail.placeName
        !detail.city.isNullOrBlank() -> detail.city
        else -> stringResource(R.string.viewer_unknown_place)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.lg),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DesignTokens.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
        ) {
            MetadataRow(
                icon = AppIcons.Calendar,
                label = stringResource(R.string.viewer_date_label),
                value = dateText,
            )
            MetadataRow(
                icon = if (hasLocationPermission) AppIcons.LocationOn else AppIcons.LocationOff,
                label = stringResource(R.string.viewer_place_label),
                value = placeText,
            )
            Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                ) {
                    Icon(
                        imageVector = AppIcons.People,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(DesignTokens.IconSize.sm),
                    )
                    Text(
                        text = stringResource(R.string.viewer_people_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (detail.people.isEmpty()) {
                    Text(
                        text = stringResource(R.string.viewer_no_people),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
                    ) {
                        for (person in detail.people) {
                            val displayName = person.name
                                ?: stringResource(R.string.viewer_unnamed_person, person.groupId)
                            AssistChip(
                                onClick = {},
                                label = { Text(text = displayName) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = AppIcons.Face,
                                        contentDescription = null,
                                        modifier = Modifier.size(DesignTokens.IconSize.sm),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerDarkActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .size(DesignTokens.ComponentSize.photoActionButton)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun MetadataRow(
    icon: ImageVector,
    label: String,
    value: String,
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
            modifier = Modifier.size(DesignTokens.IconSize.sm),
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview(showBackground = true, name = "Photo View (44:1669)")
@Composable
private fun PhotoViewerLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        PhotoViewerScreen(
            detail = PreviewFixtures.samplePhotoDetail,
            hasLocationPermission = true,
            hasPrev = true,
            hasNext = true,
            onBack = {},
        )
    }
}

@Preview(showBackground = true, name = "Photo View Dark")
@Composable
private fun PhotoViewerDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        PhotoViewerScreen(
            detail = PreviewFixtures.samplePhotoDetail,
            hasLocationPermission = false,
            hasPrev = true,
            hasNext = false,
            onBack = {},
        )
    }
}
