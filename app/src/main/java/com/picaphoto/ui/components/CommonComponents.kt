package com.picaphoto.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.domain.PhotoResult
import com.picaphoto.ui.companion.CompanionExpression
import com.picaphoto.ui.companion.CompanionSkin
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun CompanionBannerCard(
    skin: CompanionSkin,
    expression: CompanionExpression,
    mouthOpen: Float,
    bubbleText: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = DesignTokens.ComponentSize.borderThin,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
        tonalElevation = DesignTokens.Elevation.low,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DesignTokens.Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            skin.Render(
                expression = expression,
                mouthOpen = mouthOpen,
                modifier = Modifier.size(DesignTokens.ComponentSize.companionCompact),
            )
            Spacer(modifier = Modifier.width(DesignTokens.Spacing.md))
            Surface(
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = bubbleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(
                        horizontal = DesignTokens.Spacing.md,
                        vertical = DesignTokens.Spacing.sm,
                    ),
                )
            }
        }
    }
}

@Composable
fun StatusBanner(
    icon: ImageVector,
    text: String,
    containerColor: Color = PicaphotoTheme.extendedColors.warningContainer,
    contentColor: Color = PicaphotoTheme.extendedColors.onWarningContainer,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = DesignTokens.Spacing.md,
                    vertical = DesignTokens.Spacing.sm,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(DesignTokens.IconSize.sm),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = DesignTokens.PillShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(DesignTokens.ComponentSize.micButton),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(DesignTokens.IconSize.lg),
                )
            }
        }
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.xs))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun PhotoTile(
    photo: PhotoResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formattedDate = if (photo.dateTaken > 0L) {
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(photo.dateTaken))
    } else {
        stringResource(R.string.viewer_unknown_date)
    }

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = photo.uri,
                contentDescription = stringResource(R.string.search_photo_cd, formattedDate),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (!photo.city.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(DesignTokens.Spacing.xs),
                ) {
                    Text(
                        text = photo.city,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            horizontal = DesignTokens.Spacing.xs,
                            vertical = DesignTokens.Spacing.xxs,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionStatusPill(
    label: String,
    isGranted: Boolean,
    isPartial: Boolean = false,
) {
    val (bg, fg) = when {
        isGranted -> PicaphotoTheme.extendedColors.successContainer to PicaphotoTheme.extendedColors.onSuccessContainer
        isPartial -> PicaphotoTheme.extendedColors.warningContainer to PicaphotoTheme.extendedColors.onWarningContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = DesignTokens.PillShape,
        color = bg,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(
                horizontal = DesignTokens.Spacing.sm,
                vertical = DesignTokens.Spacing.xs,
            ),
        )
    }
}
