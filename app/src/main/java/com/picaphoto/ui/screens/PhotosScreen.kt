package com.picaphoto.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.ui.components.EmptyStateCard
import com.picaphoto.ui.components.PicaCategoryDrawerSheet
import com.picaphoto.ui.components.PicaPhotoOrganizerOverlay
import com.picaphoto.ui.components.PicaPillActionButton
import com.picaphoto.ui.components.SquarePhotoTile
import com.picaphoto.ui.components.StatusBanner
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.viewmodel.AlbumSummary
import com.picaphoto.ui.viewmodel.OrganizerPanelMode
import com.picaphoto.ui.viewmodel.PhotoCategoryFilter
import com.picaphoto.ui.viewmodel.PhotoDateFilter
import com.picaphoto.ui.viewmodel.PhotoSortDirection
import com.picaphoto.ui.viewmodel.PhotoSortField
import com.picaphoto.ui.viewmodel.PhotosUiState

/**
 * Implements Figma "Photos (Date default)" (37:585) and "Album" (37:1108)
 * with custom album creation/renaming and multi-select move/delete support.
 */
@Composable
fun PhotosScreen(
    state: PhotosUiState,
    onAiSearchPillClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onTogglePlaceFilter: () -> Unit,
    onToggleSortOrder: () -> Unit,
    onCycleGridColumns: () -> Unit,
    onSetSortField: (PhotoSortField) -> Unit = {},
    onSetSortDirection: (PhotoSortDirection) -> Unit = {},
    onSelectPlace: (String?) -> Unit = {},
    onSelectDateFilter: (PhotoDateFilter, Int?) -> Unit = { _, _ -> },
    onToggleOnlyWithNamedPeople: () -> Unit = {},
    onSelectPersonName: (String?) -> Unit = {},
    onClearAllFilters: () -> Unit = {},
    onSetGridColumns: (Int) -> Unit = {},
    onSelectAlbum: (String?) -> Unit = {},
    onCreateAlbum: (String, Collection<Long>) -> Unit = { _, _ -> },
    onRenameAlbum: (AlbumSummary, String) -> Unit = { _, _ -> },
    onMovePhotosToAlbum: (Collection<Long>, AlbumSummary) -> Unit = { _, _ -> },
    onDeletePhotos: (Collection<Long>) -> Unit = {},
    onPhotoClick: (Long) -> Unit,
    onPhotoClickInCollection: (Long, List<Long>) -> Unit = { id, _ -> onPhotoClick(id) },
    onRequestVideoPermission: () -> Unit = {},
    onBack: () -> Unit = {},
    closeRequestToken: Int = 0,
    fadeInFromWhiteOnOpen: Boolean = false,
    onConsumedWhiteEntry: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var activeOrganizerMode by remember { mutableStateOf<OrganizerPanelMode?>(null) }
    var selectedPhotoIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var pendingMovePhotoIdsForNewAlbum by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var renamingAlbum by remember { mutableStateOf<AlbumSummary?>(null) }
    var showMovePickerDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val isSelectionMode = selectedPhotoIds.isNotEmpty()
    val activeAlbum = state.selectedAlbumId?.let { id ->
        state.albums.firstOrNull { it.id == id }
    }
    val isAlbumsOverview = state.category == PhotoCategoryFilter.ALBUMS

    val visiblePhotoIds = remember(activeAlbum, state.sections) {
        if (activeAlbum != null) {
            activeAlbum.photos.map { it.id }
        } else {
            state.sections.flatMap { sec -> sec.photos.map { it.id } }
        }
    }

    val toggleSelectPhoto: (Long) -> Unit = { photoId ->
        selectedPhotoIds = if (photoId in selectedPhotoIds) {
            selectedPhotoIds - photoId
        } else {
            selectedPhotoIds + photoId
        }
    }

    val headerTitle = when (state.category) {
        PhotoCategoryFilter.PLACES -> stringResource(R.string.photos_places_title)
        PhotoCategoryFilter.ALBUMS -> stringResource(R.string.photos_albums_title)
        PhotoCategoryFilter.GIFS -> stringResource(R.string.photos_gifs_title)
        PhotoCategoryFilter.VIDEOS -> stringResource(R.string.photos_videos_title)
        else -> stringResource(R.string.photos_all_title)
    }

    Box(modifier = modifier.fillMaxSize()) {
        PicaCategoryDrawerSheet(
            onAiSearchPillClick = onAiSearchPillClick,
            onSettingsClick = onSettingsClick,
            onCloseDrawer = {
                selectedPhotoIds = emptySet()
                onBack()
            },
            closeRequestToken = closeRequestToken,
            fadeInFromWhiteOnOpen = fadeInFromWhiteOnOpen,
            onConsumedWhiteEntry = onConsumedWhiteEntry,
            drawerKey = state.category,
        ) {
            // Header bar: switches smoothly to Selection Header when photos are selected
            if (isSelectionMode && activeAlbum == null) {
                SelectionHeaderRow(
                    selectedCount = selectedPhotoIds.size,
                    allSelected = selectedPhotoIds.size >= visiblePhotoIds.size && visiblePhotoIds.isNotEmpty(),
                    onClearSelection = { selectedPhotoIds = emptySet() },
                    onToggleSelectAll = {
                        selectedPhotoIds = if (selectedPhotoIds.size >= visiblePhotoIds.size) {
                            emptySet()
                        } else {
                            visiblePhotoIds.toSet()
                        }
                    },
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DesignTokens.Spacing.s15, vertical = DesignTokens.Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                ) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    OrganizerToolbarIcons(
                        hasActiveFilters = state.hasActiveFilters,
                        onOpenFilter = { activeOrganizerMode = OrganizerPanelMode.FILTER },
                        onOpenSort = { activeOrganizerMode = OrganizerPanelMode.SORT },
                        onOpenView = { activeOrganizerMode = OrganizerPanelMode.VIEW },
                    )
                }
            }

            if (!state.hasMediaLocation && state.category == PhotoCategoryFilter.PLACES) {
                StatusBanner(
                    icon = AppIcons.LocationOff,
                    text = stringResource(R.string.search_location_disabled_banner),
                    modifier = Modifier.padding(horizontal = DesignTokens.Spacing.s15),
                )
            }

            if (!state.canReadVideos && state.category == PhotoCategoryFilter.VIDEOS) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DesignTokens.Spacing.s15),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
                ) {
                    StatusBanner(
                        icon = Icons.Rounded.Videocam,
                        text = stringResource(R.string.videos_permission_banner),
                    )
                    PicaPillActionButton(
                        text = stringResource(R.string.videos_allow_button),
                        isPrimary = true,
                        useGradient = false,
                        onClick = onRequestVideoPermission,
                    )
                }
            }

            when {
                isAlbumsOverview -> {
                    AlbumsGridContent(
                        albums = state.albums,
                        columns = state.gridColumns,
                        onCreateAlbumClick = {
                            pendingMovePhotoIdsForNewAlbum = emptySet()
                            showCreateAlbumDialog = true
                        },
                        onSelectAlbum = { album ->
                            selectedPhotoIds = emptySet()
                            onSelectAlbum(album.id)
                        },
                        onRenameAlbumClick = { album -> renamingAlbum = album },
                        modifier = Modifier.weight(1f),
                    )
                }
                state.sections.isEmpty() -> {
                    val (emptyIcon, emptyTitle, emptyBody) = when (state.category) {
                        PhotoCategoryFilter.GIFS -> Triple(
                            Icons.Rounded.GifBox,
                            stringResource(R.string.gifs_empty_title),
                            stringResource(R.string.gifs_empty_body),
                        )
                        PhotoCategoryFilter.VIDEOS -> Triple(
                            Icons.Rounded.Videocam,
                            stringResource(R.string.videos_empty_title),
                            stringResource(R.string.videos_empty_body),
                        )
                        PhotoCategoryFilter.PLACES -> Triple(
                            AppIcons.LocationOn,
                            stringResource(R.string.places_empty_title),
                            stringResource(R.string.places_empty_body),
                        )
                        else -> Triple(
                            AppIcons.PhotoLibrary,
                            stringResource(R.string.photos_empty_title),
                            stringResource(R.string.photos_empty_body),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyStateCard(
                            icon = emptyIcon,
                            title = emptyTitle,
                            body = emptyBody,
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(state.gridColumns),
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        contentPadding = PaddingValues(
                            start = DesignTokens.Spacing.s15,
                            end = DesignTokens.Spacing.s15,
                            bottom = if (isSelectionMode) 96.dp else DesignTokens.Spacing.lg,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        for (section in state.sections) {
                            item(
                                key = "header_${section.label}",
                                span = { GridItemSpan(state.gridColumns) },
                            ) {
                                Text(
                                    text = section.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(top = DesignTokens.Spacing.xs),
                                )
                            }
                            items(section.photos, key = { it.id }) { photo ->
                                SquarePhotoTile(
                                    photo = photo,
                                    selectionMode = isSelectionMode,
                                    selected = photo.id in selectedPhotoIds,
                                    onClick = {
                                        if (isSelectionMode) {
                                            toggleSelectPhoto(photo.id)
                                        } else {
                                            onPhotoClickInCollection(photo.id, visiblePhotoIds)
                                        }
                                    },
                                    onLongClick = { toggleSelectPhoto(photo.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-white child view for an open Album (matching Settings child screens with Back button)
        AnimatedVisibility(
            visible = activeAlbum != null,
            enter = slideInHorizontally(
                initialOffsetX = { it / 4 },
                animationSpec = tween(DesignTokens.Motion.normalMs, easing = DesignTokens.Motion.standardEasing),
            ) + fadeIn(tween(DesignTokens.Motion.fastMs)),
            exit = slideOutHorizontally(
                targetOffsetX = { it / 4 },
                animationSpec = tween(220, easing = DesignTokens.Motion.standardEasing),
            ) + fadeOut(tween(DesignTokens.Motion.fastMs)),
        ) {
            activeAlbum?.let { album ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding(),
                ) {
                    if (isSelectionMode) {
                        SelectionHeaderRow(
                            selectedCount = selectedPhotoIds.size,
                            allSelected = selectedPhotoIds.size >= album.photos.size && album.photos.isNotEmpty(),
                            onClearSelection = { selectedPhotoIds = emptySet() },
                            onToggleSelectAll = {
                                selectedPhotoIds = if (selectedPhotoIds.size >= album.photos.size) {
                                    emptySet()
                                } else {
                                    album.photos.map { it.id }.toSet()
                                }
                            },
                            modifier = Modifier.padding(vertical = DesignTokens.Spacing.sm),
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DesignTokens.Spacing.s20, vertical = DesignTokens.Spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                        ) {
                            val albumBackRes = if (PicaphotoTheme.isDarkTheme) {
                                AppIcons.Drawables.BackWhite
                            } else {
                                AppIcons.Drawables.BackArrow
                            }
                            Image(
                                painter = painterResource(id = albumBackRes),
                                contentDescription = stringResource(R.string.action_back),
                                colorFilter = if (PicaphotoTheme.isDarkTheme) {
                                    ColorFilter.tint(MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable {
                                        selectedPhotoIds = emptySet()
                                        onSelectAlbum(null)
                                    },
                            )
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { renamingAlbum = album },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Edit,
                                    contentDescription = stringResource(R.string.album_rename_cd),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            OrganizerToolbarIcons(
                                hasActiveFilters = state.hasActiveFilters,
                                onOpenFilter = { activeOrganizerMode = OrganizerPanelMode.FILTER },
                                onOpenSort = { activeOrganizerMode = OrganizerPanelMode.SORT },
                                onOpenView = { activeOrganizerMode = OrganizerPanelMode.VIEW },
                            )
                        }
                    }

                    if (album.photos.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            EmptyStateCard(
                                icon = AppIcons.PhotoLibrary,
                                title = stringResource(R.string.photos_empty_title),
                                body = stringResource(R.string.photos_empty_body),
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(state.gridColumns),
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                            contentPadding = PaddingValues(
                                start = DesignTokens.Spacing.s20,
                                end = DesignTokens.Spacing.s20,
                                bottom = if (isSelectionMode) 96.dp else DesignTokens.Spacing.lg,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(album.photos, key = { it.id }) { photo ->
                                SquarePhotoTile(
                                    photo = photo,
                                    selectionMode = isSelectionMode,
                                    selected = photo.id in selectedPhotoIds,
                                    onClick = {
                                        if (isSelectionMode) {
                                            toggleSelectPhoto(photo.id)
                                        } else {
                                            onPhotoClickInCollection(photo.id, visiblePhotoIds)
                                        }
                                    },
                                    onLongClick = { toggleSelectPhoto(photo.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        BackHandler(enabled = activeAlbum != null && !isSelectionMode) {
            selectedPhotoIds = emptySet()
            onSelectAlbum(null)
        }
        BackHandler(enabled = isSelectionMode) {
            selectedPhotoIds = emptySet()
        }

        // Animated Multi-Select Action Dock (Move to Album / Delete)
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(220, easing = DesignTokens.Motion.standardEasing),
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(180, easing = DesignTokens.Motion.standardEasing),
            ) + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = DesignTokens.Spacing.lg, vertical = DesignTokens.Spacing.md),
        ) {
            Surface(
                shape = RoundedCornerShape(DesignTokens.Radii.sheet),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = DesignTokens.Elevation.high,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DesignTokens.Spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                ) {
                    PicaPillActionButton(
                        text = stringResource(R.string.photos_move_to_album),
                        isPrimary = true,
                        useGradient = false,
                        leadingIcon = Icons.AutoMirrored.Rounded.DriveFileMove,
                        onClick = { showMovePickerDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    PicaPillActionButton(
                        text = stringResource(R.string.action_delete),
                        isPrimary = false,
                        isDestructive = true,
                        leadingIcon = AppIcons.Delete,
                        onClick = { showDeleteConfirmDialog = true },
                    )
                }
            }
        }

        PicaPhotoOrganizerOverlay(
            activeMode = activeOrganizerMode,
            onModeChange = { activeOrganizerMode = it },
            onDismiss = { activeOrganizerMode = null },
            sortField = state.sortField,
            onSortFieldChange = onSetSortField,
            sortDirection = state.sortDirection,
            onSortDirectionChange = onSetSortDirection,
            hasMediaLocation = state.hasMediaLocation,
            onlyWithPlace = state.onlyWithPlace,
            onToggleOnlyWithPlace = onTogglePlaceFilter,
            selectedPlace = state.selectedPlace,
            availablePlaces = state.availablePlaces,
            onSelectPlace = onSelectPlace,
            dateFilter = state.dateFilter,
            selectedYear = state.selectedYear,
            availableYears = state.availableYears,
            onSelectDateFilter = onSelectDateFilter,
            onlyWithNamedPeople = state.onlyWithNamedPeople,
            selectedPersonName = state.selectedPersonName,
            availablePeopleNames = state.availablePeopleNames,
            onToggleOnlyWithNamedPeople = onToggleOnlyWithNamedPeople,
            onSelectPersonName = onSelectPersonName,
            hasActiveFilters = state.hasActiveFilters,
            onClearFilters = onClearAllFilters,
            gridColumns = state.gridColumns,
            onSelectGridColumns = onSetGridColumns,
        )
    }

    if (showCreateAlbumDialog) {
        AlbumNameDialog(
            title = stringResource(R.string.album_create_title),
            initialName = "",
            confirmLabel = stringResource(R.string.album_create_action),
            onDismiss = {
                showCreateAlbumDialog = false
                pendingMovePhotoIdsForNewAlbum = emptySet()
            },
            onConfirm = { newName ->
                onCreateAlbum(newName, pendingMovePhotoIdsForNewAlbum)
                if (pendingMovePhotoIdsForNewAlbum.isNotEmpty()) {
                    selectedPhotoIds = emptySet()
                }
                showCreateAlbumDialog = false
                pendingMovePhotoIdsForNewAlbum = emptySet()
            },
        )
    }

    renamingAlbum?.let { target ->
        AlbumNameDialog(
            title = stringResource(R.string.album_rename_title),
            initialName = target.name,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { renamingAlbum = null },
            onConfirm = { updated ->
                onRenameAlbum(target, updated)
                renamingAlbum = null
            },
        )
    }

    if (showMovePickerDialog) {
        MoveToAlbumDialog(
            selectedCount = selectedPhotoIds.size,
            albums = state.albums,
            onDismiss = { showMovePickerDialog = false },
            onCreateNewAlbum = {
                showMovePickerDialog = false
                pendingMovePhotoIdsForNewAlbum = selectedPhotoIds
                showCreateAlbumDialog = true
            },
            onSelectAlbum = { targetAlbum ->
                onMovePhotosToAlbum(selectedPhotoIds, targetAlbum)
                selectedPhotoIds = emptySet()
                showMovePickerDialog = false
            },
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = {
                Text(text = stringResource(R.string.photos_delete_selected_title, selectedPhotoIds.size))
            },
            text = {
                Text(text = stringResource(R.string.photos_delete_selected_body))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePhotos(selectedPhotoIds)
                        selectedPhotoIds = emptySet()
                        showDeleteConfirmDialog = false
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumsGridContent(
    albums: List<AlbumSummary>,
    columns: Int,
    onCreateAlbumClick: () -> Unit,
    onSelectAlbum: (AlbumSummary) -> Unit,
    onRenameAlbumClick: (AlbumSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns.coerceIn(2, 4)),
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
        contentPadding = PaddingValues(
            start = DesignTokens.Spacing.s15,
            end = DesignTokens.Spacing.s15,
            bottom = DesignTokens.Spacing.lg,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        // First square tile: "+ New Album" button directly on the Albums content grid
        item(key = "add_new_album_tile") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(DesignTokens.Radii.sm))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    .border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(DesignTokens.Radii.sm),
                    )
                    .clickable(onClick = onCreateAlbumClick)
                    .padding(DesignTokens.Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs, Alignment.CenterVertically),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.album_new_tile_label),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.album_new_tile_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        items(albums, key = { it.id }) { album ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(DesignTokens.Radii.sm))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .combinedClickable(
                        onClick = { onSelectAlbum(album) },
                        onLongClick = { onRenameAlbumClick(album) },
                    ),
            ) {
                if (album.coverUri.isNotBlank()) {
                    AsyncImage(
                        model = album.coverUri,
                        contentDescription = album.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xAA161024),
                                    ),
                                ),
                            ),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .clickable { onRenameAlbumClick(album) },
                    contentAlignment = Alignment.Center,
                ) {
                    val coverFg = if (PicaphotoTheme.isDarkTheme) DesignTokens.picaLavender else DesignTokens.picaWhite
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = stringResource(R.string.album_rename_cd),
                        tint = coverFg,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(DesignTokens.Spacing.s10),
                ) {
                    val coverTextColor = if (PicaphotoTheme.isDarkTheme) DesignTokens.picaLavender else DesignTokens.picaWhite
                    Text(
                        text = album.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (album.coverUri.isNotBlank()) {
                            coverTextColor
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.album_photo_count, album.photos.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (album.coverUri.isNotBlank()) {
                            coverTextColor.copy(alpha = 0.80f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionHeaderRow(
    selectedCount: Int,
    allSelected: Boolean,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Spacing.s15, vertical = DesignTokens.Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onClearSelection),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Close,
                contentDescription = stringResource(R.string.action_close),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = stringResource(R.string.photos_selected_count, selectedCount),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onToggleSelectAll) {
            Text(text = stringResource(R.string.photos_select_all))
        }
    }
}

@Composable
private fun OrganizerToolbarIcons(
    hasActiveFilters: Boolean,
    onOpenFilter: () -> Unit,
    onOpenSort: () -> Unit,
    onOpenView: () -> Unit,
) {
    val toolbarTint = ColorFilter.tint(MaterialTheme.colorScheme.onBackground)
    Row(
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.clickable(onClick = onOpenFilter)) {
            Image(
                painter = painterResource(id = AppIcons.Drawables.Filter),
                contentDescription = stringResource(R.string.photos_filter_cd),
                colorFilter = toolbarTint,
                modifier = Modifier.size(DesignTokens.IconSize.organizer),
            )
            if (hasActiveFilters) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary),
                )
            }
        }
        Image(
            painter = painterResource(id = AppIcons.Drawables.Sort),
            contentDescription = stringResource(R.string.photos_sort_cd),
            colorFilter = toolbarTint,
            modifier = Modifier
                .size(DesignTokens.IconSize.organizer)
                .clickable(onClick = onOpenSort),
        )
        Image(
            painter = painterResource(id = AppIcons.Drawables.ViewGrid),
            contentDescription = stringResource(R.string.photos_grid_cd),
            colorFilter = toolbarTint,
            modifier = Modifier
                .size(DesignTokens.IconSize.organizer)
                .clickable(onClick = onOpenView),
        )
    }
}

@Composable
private fun AlbumNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(text = title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(text = stringResource(R.string.album_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                enabled = text.trim().isNotEmpty(),
                onClick = { onConfirm(text.trim()) },
            ) {
                Text(text = confirmLabel)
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
private fun MoveToAlbumDialog(
    selectedCount: Int,
    albums: List<AlbumSummary>,
    onDismiss: () -> Unit,
    onCreateNewAlbum: () -> Unit,
    onSelectAlbum: (AlbumSummary) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(text = stringResource(R.string.photos_move_picker_title, selectedCount)) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
            ) {
                item(key = "create_new_album_option") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DesignTokens.Radii.md))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                            .clickable(onClick = onCreateNewAlbum)
                            .padding(horizontal = DesignTokens.Spacing.md, vertical = DesignTokens.Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.photos_move_to_new_album),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                items(albums, key = { it.id }) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DesignTokens.Radii.md))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onSelectAlbum(album) }
                            .padding(horizontal = DesignTokens.Spacing.md, vertical = DesignTokens.Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = album.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(R.string.album_photo_count, album.photos.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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

@Preview(showBackground = true, name = "Photos (37:585)")
@Composable
private fun PhotosLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        PhotosScreen(
            state = PreviewFixtures.samplePhotosState,
            onAiSearchPillClick = {},
            onSettingsClick = {},
            onTogglePlaceFilter = {},
            onToggleSortOrder = {},
            onCycleGridColumns = {},
            onPhotoClick = {},
        )
    }
}

@Preview(showBackground = true, name = "All Albums (37:1108)")
@Composable
private fun AlbumsLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        PhotosScreen(
            state = PreviewFixtures.sampleAlbumsState,
            onAiSearchPillClick = {},
            onSettingsClick = {},
            onTogglePlaceFilter = {},
            onToggleSortOrder = {},
            onCycleGridColumns = {},
            onPhotoClick = {},
        )
    }
}

@Preview(showBackground = true, name = "Photos Dark")
@Composable
private fun PhotosDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        PhotosScreen(
            state = PreviewFixtures.samplePhotosState,
            onAiSearchPillClick = {},
            onSettingsClick = {},
            onTogglePlaceFilter = {},
            onToggleSortOrder = {},
            onCycleGridColumns = {},
            onPhotoClick = {},
        )
    }
}
