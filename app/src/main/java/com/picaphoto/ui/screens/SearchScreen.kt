package com.picaphoto.ui.screens

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.picaphoto.R
import com.picaphoto.domain.PhotoAccessLevel
import com.picaphoto.ui.companion.CompanionSkin
import com.picaphoto.ui.companion.MockupCompanionSkin
import com.picaphoto.ui.components.CompanionBannerCard
import com.picaphoto.ui.components.EmptyStateCard
import com.picaphoto.ui.components.PhotoTile
import com.picaphoto.ui.components.StatusBanner
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.viewmodel.SearchUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    state: SearchUiState,
    companionSkin: CompanionSkin,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearQuery: () -> Unit,
    onStartPushToTalk: () -> Unit,
    onStopPushToTalk: () -> Unit,
    onEditTranscript: (String) -> Unit,
    onDismissTranscript: () -> Unit,
    onPhotoClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingTranscript by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.app_name)) },
                actions = {
                    if (state.isDemoMode) {
                        AssistChip(
                            onClick = {},
                            label = { Text(text = stringResource(R.string.search_demo_chip)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = AppIcons.Sparkle,
                                    contentDescription = null,
                                    modifier = Modifier.size(DesignTokens.IconSize.sm),
                                )
                            },
                            modifier = Modifier.padding(end = DesignTokens.Spacing.sm),
                        )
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
            CompanionBannerCard(
                skin = companionSkin,
                expression = state.companionExpression,
                mouthOpen = state.mouthOpen,
                bubbleText = state.companionBubble,
            )

            SearchPermissionBanners(state = state)

            SearchInputBar(
                query = state.query,
                isListening = state.isListening,
                micEnabled = state.permissions.hasRecordAudio,
                onQueryChange = onQueryChange,
                onSubmit = onSubmitSearch,
                onClear = onClearQuery,
                onPressMic = onStartPushToTalk,
                onReleaseMic = onStopPushToTalk,
            )

            val transcript = state.voiceTranscript
            if (!transcript.isNullOrBlank()) {
                InputChip(
                    selected = true,
                    onClick = { editingTranscript = true },
                    label = {
                        Text(text = stringResource(R.string.search_transcript_label, transcript))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(DesignTokens.IconSize.sm),
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = onDismissTranscript,
                            modifier = Modifier.size(DesignTokens.IconSize.md),
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                modifier = Modifier.size(DesignTokens.IconSize.sm),
                            )
                        }
                    },
                )
            }

            SearchResultsArea(
                state = state,
                onPhotoClick = onPhotoClick,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (editingTranscript) {
        EditTranscriptDialog(
            initial = state.voiceTranscript.orEmpty(),
            onDismiss = { editingTranscript = false },
            onSave = { updated ->
                editingTranscript = false
                onEditTranscript(updated)
            },
        )
    }
}

@Composable
private fun SearchPermissionBanners(state: SearchUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs)) {
        if (!state.permissions.canReadPhotos) {
            StatusBanner(
                icon = AppIcons.Warning,
                text = stringResource(R.string.search_permission_revoked),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        } else if (state.permissions.photoAccess == PhotoAccessLevel.PARTIAL) {
            StatusBanner(
                icon = AppIcons.PhotoLibrary,
                text = stringResource(R.string.search_partial_access_banner),
            )
        }
        if (!state.permissions.hasMediaLocation) {
            StatusBanner(
                icon = AppIcons.LocationOff,
                text = stringResource(R.string.search_location_disabled_banner),
            )
        }
        if (!state.permissions.hasRecordAudio) {
            StatusBanner(
                icon = AppIcons.MicOff,
                text = stringResource(R.string.search_mic_disabled_banner),
            )
        }
    }
}

@Composable
private fun SearchInputBar(
    query: String,
    isListening: Boolean,
    micEnabled: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onPressMic: () -> Unit,
    onReleaseMic: () -> Unit,
) {
    val micCd = stringResource(R.string.search_mic_cd)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.large,
            singleLine = true,
            placeholder = {
                Text(
                    text = if (isListening) {
                        stringResource(R.string.search_mic_listening)
                    } else {
                        stringResource(R.string.search_placeholder)
                    },
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = AppIcons.Search,
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = stringResource(R.string.search_clear_cd),
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        )

        val micBg = when {
            !micEnabled -> MaterialTheme.colorScheme.surfaceVariant
            isListening -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.primary
        }
        val micFg = when {
            !micEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
            isListening -> MaterialTheme.colorScheme.onSecondary
            else -> MaterialTheme.colorScheme.onPrimary
        }

        Surface(
            shape = DesignTokens.PillShape,
            color = micBg,
            tonalElevation = DesignTokens.Elevation.medium,
            modifier = Modifier
                .size(DesignTokens.ComponentSize.micButton)
                .semantics { contentDescription = micCd }
                .pointerInput(micEnabled) {
                    if (micEnabled) {
                        detectTapGestures(
                            onPress = {
                                onPressMic()
                                tryAwaitRelease()
                                onReleaseMic()
                            },
                        )
                    }
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (micEnabled) AppIcons.Mic else AppIcons.MicOff,
                    contentDescription = null,
                    tint = micFg,
                    modifier = Modifier.size(DesignTokens.IconSize.md),
                )
            }
        }
    }
}

@Composable
private fun SearchResultsArea(
    state: SearchUiState,
    onPhotoClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        when {
            state.isSearching -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            !state.hasSearched -> {
                val body = if (state.indexedPhotoCount == 0) {
                    stringResource(R.string.search_no_photos_indexed)
                } else {
                    stringResource(R.string.search_empty_body)
                }
                EmptyStateCard(
                    icon = AppIcons.Search,
                    title = stringResource(R.string.search_empty_title),
                    body = body,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            state.results.isEmpty() -> {
                EmptyStateCard(
                    icon = AppIcons.PhotoLibrary,
                    title = stringResource(R.string.search_no_results_title),
                    body = stringResource(R.string.search_no_results_body),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = stringResource(R.string.search_results_count, state.results.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = DesignTokens.Spacing.sm),
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(DesignTokens.ComponentSize.gridMinCell),
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                        contentPadding = PaddingValues(bottom = DesignTokens.Spacing.lg),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(state.results, key = { it.id }) { photo ->
                            PhotoTile(
                                photo = photo,
                                onClick = { onPhotoClick(photo.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditTranscriptDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.search_transcript_edit_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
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

@Preview(showBackground = true, name = "Search Light")
@Composable
private fun SearchLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        SearchScreen(
            state = PreviewFixtures.sampleSearchState,
            companionSkin = MockupCompanionSkin,
            onQueryChange = {},
            onSubmitSearch = {},
            onClearQuery = {},
            onStartPushToTalk = {},
            onStopPushToTalk = {},
            onEditTranscript = {},
            onDismissTranscript = {},
            onPhotoClick = {},
        )
    }
}

@Preview(showBackground = true, name = "Search Dark")
@Composable
private fun SearchDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        SearchScreen(
            state = PreviewFixtures.sampleSearchState.copy(
                results = emptyList(),
                permissions = PreviewFixtures.samplePermissions.copy(
                    hasMediaLocation = false,
                    hasRecordAudio = false,
                ),
            ),
            companionSkin = MockupCompanionSkin,
            onQueryChange = {},
            onSubmitSearch = {},
            onClearQuery = {},
            onStartPushToTalk = {},
            onStopPushToTalk = {},
            onEditTranscript = {},
            onDismissTranscript = {},
            onPhotoClick = {},
        )
    }
}
