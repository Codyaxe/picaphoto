package com.picaphoto.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.domain.FaceGroupSummary
import com.picaphoto.domain.FaceItem
import com.picaphoto.ui.components.EmptyStateCard
import com.picaphoto.ui.components.StatusBanner
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.viewmodel.PeopleUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(
    state: PeopleUiState,
    onRenameGroup: (Long, String) -> Unit,
    onMergeGroups: (sourceId: Long, targetId: Long) -> Unit,
    onOpenSplit: (FaceGroupSummary) -> Unit,
    onDismissSplit: () -> Unit,
    onSplitFaceOut: (Long) -> Unit,
    onDeleteAllFaceData: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var renamingGroup by remember { mutableStateOf<FaceGroupSummary?>(null) }
    var mergingSource by remember { mutableStateOf<FaceGroupSummary?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.people_title)) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = AppIcons.Back,
                                contentDescription = stringResource(R.string.action_back),
                            )
                        }
                    }
                },
                actions = {
                    if (state.groups.isNotEmpty()) {
                        IconButton(onClick = { confirmDeleteAll = true }) {
                            Icon(
                                imageVector = AppIcons.Delete,
                                contentDescription = stringResource(R.string.people_delete_all),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = DesignTokens.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
        ) {
            StatusBanner(
                icon = AppIcons.Info,
                text = stringResource(R.string.people_disclaimer),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )

            if (state.groups.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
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
                    columns = GridCells.Adaptive(DesignTokens.ComponentSize.peopleGridMinCell),
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                    contentPadding = PaddingValues(bottom = DesignTokens.Spacing.lg),
                    modifier = Modifier.weight(1f),
                ) {
                    items(state.groups, key = { it.id }) { group ->
                        FaceGroupCard(
                            group = group,
                            canMerge = state.groups.size > 1,
                            onRename = { renamingGroup = group },
                            onMerge = { mergingSource = group },
                            onSplit = { onOpenSplit(group) },
                        )
                    }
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

@Composable
private fun FaceGroupCard(
    group: FaceGroupSummary,
    canMerge: Boolean,
    onRename: () -> Unit,
    onMerge: () -> Unit,
    onSplit: () -> Unit,
) {
    val label = group.name ?: stringResource(R.string.viewer_unnamed_person, group.id)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DesignTokens.Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
        ) {
            Surface(
                shape = DesignTokens.PillShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(DesignTokens.ComponentSize.faceThumb),
            ) {
                if (!group.samplePhotoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = group.samplePhotoUri,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(DesignTokens.PillShape),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Face,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(DesignTokens.IconSize.lg),
                        )
                    }
                }
            }

            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.people_face_count, group.photoCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onRename) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = stringResource(R.string.people_rename),
                        modifier = Modifier.size(DesignTokens.IconSize.sm),
                    )
                }
                if (canMerge) {
                    IconButton(onClick = onMerge) {
                        Icon(
                            imageVector = AppIcons.Merge,
                            contentDescription = stringResource(R.string.people_merge),
                            modifier = Modifier.size(DesignTokens.IconSize.sm),
                        )
                    }
                }
                if (group.photoCount > 1) {
                    IconButton(onClick = onSplit) {
                        Icon(
                            imageVector = AppIcons.Split,
                            contentDescription = stringResource(R.string.people_split),
                            modifier = Modifier.size(DesignTokens.IconSize.sm),
                        )
                    }
                }
            }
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
        title = { Text(text = stringResource(R.string.people_split_title, groupLabel)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm)) {
                items(faces, key = { it.faceId }) { face ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.people_face_item, face.faceId),
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
