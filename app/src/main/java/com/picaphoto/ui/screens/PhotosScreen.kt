package com.picaphoto.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
 * Implements Figma "Photos (Date default)" (37:585) and "Album" (37:1108).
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
    onPhotoClick: (Long) -> Unit,
    onBack: () -> Unit = {},
    closeRequestToken: Int = 0,
    fadeInFromWhiteOnOpen: Boolean = false,
    onConsumedWhiteEntry: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var activeOrganizerMode by remember { mutableStateOf<OrganizerPanelMode?>(null) }

    val activeAlbum = state.selectedAlbumId?.let { id ->
        state.albums.firstOrNull { it.id == id }
    }
    val isAlbumsOverview = state.category == PhotoCategoryFilter.ALBUMS && activeAlbum == null

    val headerTitle = when {
        activeAlbum != null -> activeAlbum.name
        state.category == PhotoCategoryFilter.PLACES -> stringResource(R.string.photos_places_title)
        state.category == PhotoCategoryFilter.ALBUMS -> stringResource(R.string.photos_albums_title)
        state.category == PhotoCategoryFilter.GIFS -> stringResource(R.string.photos_gifs_title)
        state.category == PhotoCategoryFilter.VIDEOS -> stringResource(R.string.photos_videos_title)
        else -> stringResource(R.string.photos_all_title)
    }

    Box(modifier = modifier.fillMaxSize()) {
        PicaCategoryDrawerSheet(
            onAiSearchPillClick = onAiSearchPillClick,
            onSettingsClick = onSettingsClick,
            onCloseDrawer = {
                if (activeAlbum != null) onSelectAlbum(null) else onBack()
            },
            closeRequestToken = closeRequestToken,
            fadeInFromWhiteOnOpen = fadeInFromWhiteOnOpen,
            onConsumedWhiteEntry = onConsumedWhiteEntry,
            drawerKey = state.category,
        ) {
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
                    modifier = Modifier.weight(1f),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.clickable { activeOrganizerMode = OrganizerPanelMode.FILTER }) {
                        Image(
                            painter = painterResource(id = AppIcons.Drawables.Filter),
                            contentDescription = stringResource(R.string.photos_filter_cd),
                            modifier = Modifier.size(DesignTokens.IconSize.organizer),
                        )
                        if (state.hasActiveFilters) {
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
                        modifier = Modifier
                            .size(DesignTokens.IconSize.organizer)
                            .clickable { activeOrganizerMode = OrganizerPanelMode.SORT },
                    )
                    Image(
                        painter = painterResource(id = AppIcons.Drawables.ViewGrid),
                        contentDescription = stringResource(R.string.photos_grid_cd),
                        modifier = Modifier
                            .size(DesignTokens.IconSize.organizer)
                            .clickable { activeOrganizerMode = OrganizerPanelMode.VIEW },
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

            when {
                isAlbumsOverview -> {
                    AlbumsGridContent(
                        albums = state.albums,
                        columns = state.gridColumns,
                        onSelectAlbum = { album -> onSelectAlbum(album.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                activeAlbum != null -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(state.gridColumns),
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        contentPadding = PaddingValues(
                            start = DesignTokens.Spacing.s15,
                            end = DesignTokens.Spacing.s15,
                            bottom = DesignTokens.Spacing.lg,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(activeAlbum.photos, key = { it.id }) { photo ->
                            SquarePhotoTile(
                                photo = photo,
                                onClick = { onPhotoClick(photo.id) },
                            )
                        }
                    }
                }
                state.sections.isEmpty() -> {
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
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(state.gridColumns),
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        contentPadding = PaddingValues(
                            start = DesignTokens.Spacing.s15,
                            end = DesignTokens.Spacing.s15,
                            bottom = DesignTokens.Spacing.lg,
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
                                    onClick = { onPhotoClick(photo.id) },
                                )
                            }
                        }
                    }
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
}

@Composable
private fun AlbumsGridContent(
    albums: List<AlbumSummary>,
    columns: Int,
    onSelectAlbum: (AlbumSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (albums.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            EmptyStateCard(
                icon = AppIcons.PhotoLibrary,
                title = stringResource(R.string.photos_empty_title),
                body = stringResource(R.string.photos_empty_body),
            )
        }
        return
    }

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
        items(albums, key = { it.id }) { album ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(DesignTokens.Radii.sm))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onSelectAlbum(album) },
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
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                                    ),
                                ),
                            ),
                    )
                }
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(DesignTokens.Spacing.s15),
                )
            }
        }
    }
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
