package com.picaphoto.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.domain.PhotoDetail
import com.picaphoto.ui.components.EmptyStateCard
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PhotoViewerScreen(
    detail: PhotoDetail?,
    hasLocationPermission: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.viewer_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = AppIcons.Back,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (detail == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateCard(
                    icon = AppIcons.PhotoLibrary,
                    title = stringResource(R.string.viewer_not_found),
                    body = "",
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(DesignTokens.Spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = detail.uri,
                    contentDescription = stringResource(R.string.viewer_title),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            PhotoMetadataSheet(
                detail = detail,
                hasLocationPermission = hasLocationPermission,
            )
        }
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
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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

@Preview(showBackground = true, name = "Photo Viewer Light")
@Composable
private fun PhotoViewerLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        PhotoViewerScreen(
            detail = PreviewFixtures.samplePhotoDetail,
            hasLocationPermission = true,
            onBack = {},
        )
    }
}

@Preview(showBackground = true, name = "Photo Viewer Dark")
@Composable
private fun PhotoViewerDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        PhotoViewerScreen(
            detail = PreviewFixtures.samplePhotoDetail,
            hasLocationPermission = false,
            onBack = {},
        )
    }
}
