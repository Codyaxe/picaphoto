package com.picaphoto.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.domain.FaceGroupSummary
import com.picaphoto.domain.FaceItem
import com.picaphoto.ui.components.EmptyStateCard
import com.picaphoto.ui.components.PicaCategoryDrawerSheet
import com.picaphoto.ui.components.StatusBanner
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.viewmodel.PeopleUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PeopleScreen(
    state: PeopleUiState,
    onOpenGroup: (Long) -> Unit = {},
    onRenameGroup: (Long, String) -> Unit,
    onMergeGroups: (sourceId: Long, targetId: Long) -> Unit,
    onOpenSplit: (FaceGroupSummary) -> Unit,
    onDismissSplit: () -> Unit,
    onSplitFaceOut: (Long) -> Unit,
    onDeleteAllFaceData: () -> Unit,
    onAiSearchPillClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    closeRequestToken: Int = 0,
    fadeInFromWhiteOnOpen: Boolean = false,
    onConsumedWhiteEntry: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var renamingGroup by remember { mutableStateOf<FaceGroupSummary?>(null) }
    var mergingSource by remember { mutableStateOf<FaceGroupSummary?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    PicaCategoryDrawerSheet(
        onAiSearchPillClick = onAiSearchPillClick,
        onSettingsClick = onSettingsClick,
        onCloseDrawer = onBack ?: {},
        closeRequestToken = closeRequestToken,
        skipReplayOnReturn = true,
        fadeInFromWhiteOnOpen = fadeInFromWhiteOnOpen,
        onConsumedWhiteEntry = onConsumedWhiteEntry,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.Spacing.s15, vertical = DesignTokens.Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
        ) {
            Text(
                text = stringResource(R.string.people_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (state.groups.isNotEmpty()) {
                IconButton(
                    onClick = { confirmDeleteAll = true },
                    modifier = Modifier.size(DesignTokens.IconSize.md),
                ) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = stringResource(R.string.people_delete_all),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(DesignTokens.IconSize.organizer),
                    )
                }
            }
        }

        StatusBanner(
            icon = AppIcons.Info,
            text = stringResource(R.string.people_disclaimer),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = DesignTokens.Spacing.s15),
        )

        if (state.groups.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateCard(
                    icon = AppIcons.People,
                    title = stringResource(R.string.people_empty_title),
                    body = stringResource(R.string.people_empty_body),
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                contentPadding = PaddingValues(
                    start = DesignTokens.Spacing.s15,
                    end = DesignTokens.Spacing.s15,
                    bottom = DesignTokens.Spacing.lg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                items(state.groups, key = { it.id }) { group ->
                    FaceGroupTile(
                        group = group,
                        canMerge = state.groups.size > 1,
                        onClick = { onOpenGroup(group.id) },
                        onRename = { renamingGroup = group },
                        onMerge = { mergingSource = group },
                        onSplit = { onOpenSplit(group) },
                    )
                }
            }
        }
    }

    renamingGroup?.let { group ->
        RenameGroupDialog(
            group = group,
            onDismiss = { renamingGroup = null },
            onSave = { name ->
                onRenameGroup(group.id, name)
                renamingGroup = null
            },
        )
    }

    mergingSource?.let { source ->
        MergeGroupDialog(
            source = source,
            targets = state.groups.filter { it.id != source.id },
            onDismiss = { mergingSource = null },
            onSelectTarget = { targetId ->
                onMergeGroups(source.id, targetId)
                mergingSource = null
            },
        )
    }

    state.activeSplitGroup?.let { splitGroup ->
        SplitFacesDialog(
            group = splitGroup,
            faces = state.selectedGroupFaces,
            onDismiss = onDismissSplit,
            onSplitFace = onSplitFaceOut,
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text(text = stringResource(R.string.people_delete_all_title)) },
            text = { Text(text = stringResource(R.string.people_delete_all_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteAll = false
                        onDeleteAllFaceData()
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

/**
 * Full-page child view (matching Settings child screens) displaying a person's detected circular
 * faces strip and scrollable photo gallery, with a top-left Back button returning to People.
 */
@Composable
fun PersonDetailScreen(
    state: PeopleUiState,
    groupId: Long,
    onRenameGroup: (Long, String) -> Unit,
    onMergeGroups: (sourceId: Long, targetId: Long) -> Unit,
    onOpenSplit: (FaceGroupSummary) -> Unit,
    onDismissSplit: () -> Unit,
    onSplitFaceOut: (Long) -> Unit,
    onPhotoClick: (photoId: Long, scopedPhotoIds: List<Long>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageColor = MaterialTheme.colorScheme.background
    val backIconRes = if (PicaphotoTheme.isDarkTheme) {
        AppIcons.Drawables.BackWhite
    } else {
        AppIcons.Drawables.BackArrow
    }

    val group = state.groups.firstOrNull { it.id == groupId } ?: state.selectedPersonGroup
    val faces = state.selectedPersonFaces
    val uniquePhotos = remember(faces) { faces.distinctBy { it.photoId } }
    val scopedPhotoIds = remember(uniquePhotos) { uniquePhotos.map { it.photoId } }
    val canMerge = state.groups.size > 1

    var renamingGroup by remember { mutableStateOf<FaceGroupSummary?>(null) }
    var mergingSource by remember { mutableStateOf<FaceGroupSummary?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageColor)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Full-page Settings-style top bar with Back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.Spacing.s20, vertical = DesignTokens.Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.CenterStart,
            ) {
                Image(
                    painter = painterResource(id = backIconRes),
                    contentDescription = stringResource(R.string.action_back),
                    colorFilter = if (PicaphotoTheme.isDarkTheme) {
                        ColorFilter.tint(MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                    modifier = Modifier.size(width = 22.dp, height = 22.dp),
                )
            }

            if (group != null) {
                val label = group.name ?: stringResource(R.string.viewer_unnamed_person, group.id)
                CroppedFaceCircle(
                    photoUri = group.samplePhotoUri,
                    bbox = group.sampleFaceBbox,
                    contentDescription = label,
                    modifier = Modifier.size(44.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.people_appearances_count, faces.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs)) {
                    FaceActionPillButton(
                        icon = AppIcons.Edit,
                        contentDescription = stringResource(R.string.people_rename),
                        onClick = { renamingGroup = group },
                    )
                    if (canMerge) {
                        FaceActionPillButton(
                            icon = AppIcons.Merge,
                            contentDescription = stringResource(R.string.people_merge),
                            onClick = { mergingSource = group },
                        )
                    }
                    if (faces.size > 1) {
                        FaceActionPillButton(
                            icon = AppIcons.Split,
                            contentDescription = stringResource(R.string.people_split),
                            onClick = { onOpenSplit(group) },
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.people_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (group == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateCard(
                    icon = AppIcons.People,
                    title = stringResource(R.string.people_empty_title),
                    body = stringResource(R.string.people_empty_body),
                )
            }
        } else {
            val label = group.name ?: stringResource(R.string.viewer_unnamed_person, group.id)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
            ) {
                if (faces.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.people_faces_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = DesignTokens.Spacing.s20),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = DesignTokens.Spacing.s20),
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(faces, key = { it.faceId }) { face ->
                            CroppedFaceCircle(
                                photoUri = face.photoUri,
                                bbox = face.bbox,
                                contentDescription = label,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clickable { onPhotoClick(face.photoId, scopedPhotoIds) },
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.people_photos_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = DesignTokens.Spacing.s20),
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
                    contentPadding = PaddingValues(
                        start = DesignTokens.Spacing.s20,
                        end = DesignTokens.Spacing.s20,
                        bottom = DesignTokens.Spacing.xl,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    items(uniquePhotos, key = { it.photoId }) { face ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(DesignTokens.Radii.sm))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onPhotoClick(face.photoId, scopedPhotoIds) },
                        ) {
                            AsyncImage(
                                model = face.photoUri,
                                contentDescription = label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }

    renamingGroup?.let { target ->
        RenameGroupDialog(
            group = target,
            onDismiss = { renamingGroup = null },
            onSave = { name ->
                onRenameGroup(target.id, name)
                renamingGroup = null
            },
        )
    }

    mergingSource?.let { source ->
        MergeGroupDialog(
            source = source,
            targets = state.groups.filter { it.id != source.id },
            onDismiss = { mergingSource = null },
            onSelectTarget = { targetId ->
                onMergeGroups(source.id, targetId)
                mergingSource = null
            },
        )
    }

    state.activeSplitGroup?.let { splitGroup ->
        SplitFacesDialog(
            group = splitGroup,
            faces = state.selectedGroupFaces,
            onDismiss = onDismissSplit,
            onSplitFace = onSplitFaceOut,
        )
    }
}

@Composable
private fun FaceGroupTile(
    group: FaceGroupSummary,
    canMerge: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onMerge: () -> Unit,
    onSplit: () -> Unit,
) {
    val label = group.name ?: stringResource(R.string.viewer_unnamed_person, group.id)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(DesignTokens.Radii.md))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(DesignTokens.Radii.md),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = DesignTokens.ComponentSize.borderThin,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(DesignTokens.Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
            ) {
                FaceActionPillButton(
                    icon = AppIcons.Edit,
                    contentDescription = stringResource(R.string.people_rename),
                    onClick = onRename,
                )
                if (canMerge) {
                    FaceActionPillButton(
                        icon = AppIcons.Merge,
                        contentDescription = stringResource(R.string.people_merge),
                        onClick = onMerge,
                    )
                }
                if (group.photoCount > 1) {
                    FaceActionPillButton(
                        icon = AppIcons.Split,
                        contentDescription = stringResource(R.string.people_split),
                        onClick = onSplit,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = DesignTokens.Spacing.md,
                        end = DesignTokens.Spacing.md,
                        top = DesignTokens.Spacing.xxl,
                        bottom = DesignTokens.Spacing.md,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm, Alignment.CenterVertically),
            ) {
                CroppedFaceCircle(
                    photoUri = group.samplePhotoUri,
                    bbox = group.sampleFaceBbox,
                    contentDescription = label,
                    modifier = Modifier.size(92.dp),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xxs),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.people_face_count, group.photoCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Circular AI face portrait that crops directly around the detected face bounding box
 * (stored in the 512px reference space used during indexing) so every face tile pinpoints
 * the actual face rather than showing an uncropped photo center.
 */
@Composable
private fun CroppedFaceCircle(
    photoUri: String?,
    bbox: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val croppedFace by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = photoUri,
        key2 = bbox,
    ) {
        value = if (!photoUri.isNullOrBlank() && !bbox.isNullOrBlank()) {
            loadCroppedFaceBitmap(context, photoUri, bbox)
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val faceBmp = croppedFace
        when {
            faceBmp != null -> {
                Image(
                    bitmap = faceBmp,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            !photoUri.isNullOrBlank() -> {
                AsyncImage(
                    model = photoUri,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Icon(
                    imageVector = AppIcons.Face,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(DesignTokens.IconSize.lg),
                )
            }
        }
    }
}

private suspend fun loadCroppedFaceBitmap(
    context: Context,
    photoUri: String,
    bbox: String,
): ImageBitmap? = withContext(Dispatchers.IO) {
    val parts = bbox.split(",").mapNotNull { it.trim().toFloatOrNull() }
    if (parts.size != 4) return@withContext null
    val uri = runCatching { Uri.parse(photoUri) }.getOrNull() ?: return@withContext null

    // Indexing runs ML Kit face detection on a maxDimension=512 decoded bitmap.
    // Decode at up to 1024px for sharper portraits and map the 512-space bbox proportionally.
    val decoded = runCatching {
        var refWidth = 0
        var refHeight = 0
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bmp = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            val origW = info.size.width
            val origH = info.size.height
            val longest = maxOf(origW, origH)
            val indexScale = if (longest > 512) 512f / longest.toFloat() else 1f
            refWidth = (origW * indexScale).toInt().coerceAtLeast(1)
            refHeight = (origH * indexScale).toInt().coerceAtLeast(1)

            val displayScale = if (longest > 1024) 1024f / longest.toFloat() else 1f
            decoder.setTargetSize(
                (origW * displayScale).toInt().coerceAtLeast(1),
                (origH * displayScale).toInt().coerceAtLeast(1),
            )
        }
        Triple(bmp, refWidth.coerceAtLeast(1), refHeight.coerceAtLeast(1))
    }.getOrElse {
        // BitmapFactory fallback
        val bmp = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sampleSize = 1
            while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > 512) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull() ?: return@withContext null
        Triple(bmp, bmp.width.coerceAtLeast(1), bmp.height.coerceAtLeast(1))
    }

    val (sourceBitmap, refW, refH) = decoded
    try {
        val scaleX = sourceBitmap.width.toFloat() / refW.toFloat()
        val scaleY = sourceBitmap.height.toFloat() / refH.toFloat()

        val left = (parts[0] * scaleX).coerceIn(0f, sourceBitmap.width.toFloat())
        val top = (parts[1] * scaleY).coerceIn(0f, sourceBitmap.height.toFloat())
        val right = (parts[2] * scaleX).coerceIn(0f, sourceBitmap.width.toFloat())
        val bottom = (parts[3] * scaleY).coerceIn(0f, sourceBitmap.height.toFloat())

        val rawW = (right - left).coerceAtLeast(1f)
        val rawH = (bottom - top).coerceAtLeast(1f)
        if (rawW <= 2f || rawH <= 2f) return@withContext null

        val centerX = (left + right) / 2f
        val centerY = (top + bottom) / 2f
        // Expand box by 1.45x into a centered square so hair/chin sit comfortably inside the circle.
        val maxSide = minOf(sourceBitmap.width, sourceBitmap.height).toFloat()
        val side = (maxOf(rawW, rawH) * 1.45f).coerceIn(16f, maxSide)
        val sideInt = side.toInt().coerceIn(1, minOf(sourceBitmap.width, sourceBitmap.height))

        val cropX = (centerX - sideInt / 2f)
            .toInt()
            .coerceIn(0, (sourceBitmap.width - sideInt).coerceAtLeast(0))
        val cropY = (centerY - sideInt / 2f)
            .toInt()
            .coerceIn(0, (sourceBitmap.height - sideInt).coerceAtLeast(0))

        val cropped = Bitmap.createBitmap(sourceBitmap, cropX, cropY, sideInt, sideInt)
        cropped.asImageBitmap()
    } catch (_: Throwable) {
        null
    } finally {
        if (!sourceBitmap.isRecycled) {
            sourceBitmap.recycle()
        }
    }
}

@Composable
private fun FaceActionPillButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val pillColor = if (PicaphotoTheme.isDarkTheme) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.background.copy(alpha = 0.85f)
    }
    Surface(
        shape = CircleShape,
        color = pillColor,
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(DesignTokens.IconSize.sm),
            )
        }
    }
}

@Composable
private fun RenameGroupDialog(
    group: FaceGroupSummary,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember(group.id) { mutableStateOf(group.name.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(text = stringResource(R.string.people_rename_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(text = stringResource(R.string.people_rename_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }) {
                Text(text = stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun MergeGroupDialog(
    source: FaceGroupSummary,
    targets: List<FaceGroupSummary>,
    onDismiss: () -> Unit,
    onSelectTarget: (Long) -> Unit,
) {
    val sourceLabel = source.name ?: stringResource(R.string.viewer_unnamed_person, source.id)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(text = stringResource(R.string.people_merge_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm)) {
                Text(text = stringResource(R.string.people_merge_desc, sourceLabel))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs)) {
                    items(targets, key = { it.id }) { target ->
                        val targetLabel = target.name ?: stringResource(R.string.viewer_unnamed_person, target.id)
                        TextButton(
                            onClick = { onSelectTarget(target.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = "$targetLabel (${target.photoCount})")
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun SplitFacesDialog(
    group: FaceGroupSummary,
    faces: List<FaceItem>,
    onDismiss: () -> Unit,
    onSplitFace: (Long) -> Unit,
) {
    val groupLabel = group.name ?: stringResource(R.string.viewer_unnamed_person, group.id)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(text = stringResource(R.string.people_split_title, groupLabel)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm)) {
                items(faces, key = { it.faceId }) { face ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        ) {
                            CroppedFaceCircle(
                                photoUri = face.photoUri,
                                bbox = face.bbox,
                                contentDescription = stringResource(R.string.people_face_item, face.faceId),
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = stringResource(R.string.people_face_item, face.faceId),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        TextButton(onClick = { onSplitFace(face.faceId) }) {
                            Text(text = stringResource(R.string.people_split_action))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_close))
            }
        },
    )
}

@Preview(showBackground = true, name = "People Light")
@Composable
private fun PeopleLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        PeopleScreen(
            state = PreviewFixtures.samplePeopleState,
            onRenameGroup = { _, _ -> },
            onMergeGroups = { _, _ -> },
            onOpenSplit = {},
            onDismissSplit = {},
            onSplitFaceOut = {},
            onDeleteAllFaceData = {},
        )
    }
}

@Preview(showBackground = true, name = "People Dark")
@Composable
private fun PeopleDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        PeopleScreen(
            state = PreviewFixtures.samplePeopleState,
            onRenameGroup = { _, _ -> },
            onMergeGroups = { _, _ -> },
            onOpenSplit = {},
            onDismissSplit = {},
            onSplitFaceOut = {},
            onDeleteAllFaceData = {},
        )
    }
}
