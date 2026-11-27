package com.picaphoto.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.domain.PhotoAccessLevel
import com.picaphoto.domain.PhotoResult
import com.picaphoto.ui.companion.CompanionExpression
import com.picaphoto.ui.companion.CompanionSkin
import com.picaphoto.ui.companion.MockupCompanionSkin
import com.picaphoto.ui.components.PicaChatAvatar
import com.picaphoto.ui.components.PicaCherryBackdrop
import com.picaphoto.ui.components.PicaDrawerChevronPill
import com.picaphoto.ui.components.PicaPhotoOrganizerOverlay
import com.picaphoto.ui.components.PicaSearchInputRow
import com.picaphoto.ui.components.PicaSpeechBubble
import com.picaphoto.ui.components.PicaTopHeaderBar
import com.picaphoto.ui.components.SquarePhotoTile
import com.picaphoto.ui.components.StatusBanner
import com.picaphoto.ui.components.rememberAnimatedAiBrush
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.viewmodel.ChatMessage
import com.picaphoto.ui.viewmodel.OrganizerPanelMode
import com.picaphoto.ui.viewmodel.PhotoCategoryFilter
import com.picaphoto.ui.viewmodel.PhotoDateFilter
import com.picaphoto.ui.viewmodel.PhotoSortDirection
import com.picaphoto.ui.viewmodel.PhotoSortField
import com.picaphoto.ui.viewmodel.SearchResultSort
import com.picaphoto.ui.viewmodel.SearchUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Implements the Figma Home (9:54), Chat Mode (37:870), Expanded Chat Mode (44:1359),
 * Search Result (44:1447), and See All Search Result (44:1591) screens.
 */
@Composable
fun SearchScreen(
    state: SearchUiState,
    companionSkin: CompanionSkin,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearQuery: () -> Unit,
    onOpenChatMode: () -> Unit,
    onExitChatMode: () -> Unit,
    onToggleChatExpanded: () -> Unit,
    onOpenSeeAllResults: () -> Unit,
    onCloseSeeAllResults: () -> Unit,
    onCycleResultSort: () -> Unit,
    onToggleResultPlaceFilter: () -> Unit,
    onCycleResultGridColumns: () -> Unit,
    onSetResultSort: (SearchResultSort) -> Unit = {},
    onSetResultOnlyWithPlace: (Boolean) -> Unit = {},
    onSetResultGridColumns: (Int) -> Unit = {},
    onStartPushToTalk: () -> Unit,
    onStopPushToTalk: () -> Unit,
    onCancelPushToTalk: () -> Unit = {},
    onEditTranscript: (String) -> Unit,
    onDismissTranscript: () -> Unit,
    onPhotoClick: (Long) -> Unit,
    onPhotoClickInCollection: (Long, List<Long>) -> Unit = { id, _ -> onPhotoClick(id) },
    onOpenSettings: () -> Unit,
    onOpenPeople: () -> Unit,
    onOpenPhotosCategory: (PhotoCategoryFilter) -> Unit,
    onOpenRecentSeeAll: () -> Unit,
    onRecycleBinClick: () -> Unit,
    onVaultClick: () -> Unit,
    homeRevealToken: Int = 0,
    onMicBoundsChanged: (Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var editingTranscript by remember { mutableStateOf(false) }
    var lastChatFromAiPill by remember { mutableStateOf(false) }
    if (state.isChatMode) {
        lastChatFromAiPill = state.chatEntryFromAiPill
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val aiPillWhiteAlpha = remember {
        Animatable(if (state.isChatMode && state.chatEntryFromAiPill) 1f else 0f)
    }
    val exitToAiPillAnim = remember { Animatable(0f) }
    var isExitingToAiPill by remember { mutableStateOf(false) }
    var searchFieldBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var overlayBoundsInRoot by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(state.isChatMode, state.chatEntryFromAiPill) {
        if (state.isChatMode) {
            isExitingToAiPill = false
            exitToAiPillAnim.snapTo(0f)
            if (state.chatEntryFromAiPill) {
                aiPillWhiteAlpha.snapTo(1f)
                aiPillWhiteAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 260, easing = DesignTokens.Motion.standardEasing),
                )
            }
        }
    }

    val handleExitChatMode: () -> Unit = {
        if (lastChatFromAiPill) {
            if (!isExitingToAiPill) {
                isExitingToAiPill = true
                scope.launch {
                    exitToAiPillAnim.snapTo(0f)
                    exitToAiPillAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 360, easing = DesignTokens.Motion.standardEasing),
                    )
                    onExitChatMode()
                    delay(180)
                    exitToAiPillAnim.snapTo(0f)
                    isExitingToAiPill = false
                }
            }
        } else {
            onExitChatMode()
        }
    }

    BackHandler(enabled = state.isChatMode && !state.isListening && !state.isViewingAllResults && !isExitingToAiPill) {
        handleExitChatMode()
    }

    PicaCherryBackdrop(modifier = modifier) {
        AnimatedContent(
            targetState = state.isViewingAllResults,
            transitionSpec = {
                if (targetState) {
                    (slideInVertically(
                        initialOffsetY = { it / 6 },
                        animationSpec = tween(DesignTokens.Motion.normalMs, easing = DesignTokens.Motion.standardEasing),
                    ) + fadeIn(tween(DesignTokens.Motion.fastMs))) togetherWith
                        fadeOut(tween(DesignTokens.Motion.fastMs))
                } else {
                    fadeIn(tween(DesignTokens.Motion.normalMs)) togetherWith
                        (slideOutVertically(
                            targetOffsetY = { it / 6 },
                            animationSpec = tween(DesignTokens.Motion.normalMs, easing = DesignTokens.Motion.standardEasing),
                        ) + fadeOut(tween(DesignTokens.Motion.fastMs)))
                }
            },
            label = "see_all_transition",
        ) { viewingAll ->
            if (viewingAll) {
                SeeAllSearchResultContent(
                    state = state,
                    onBack = onCloseSeeAllResults,
                    onSettingsClick = onOpenSettings,
                    onToggleFilter = onToggleResultPlaceFilter,
                    onSetOnlyWithPlace = onSetResultOnlyWithPlace,
                    onSetSort = onSetResultSort,
                    onSetGrid = onSetResultGridColumns,
                    onPhotoClick = onPhotoClickInCollection,
                )
            } else {
                HomeAndChatUnifiedContent(
                    state = state,
                    lastChatFromAiPill = lastChatFromAiPill,
                    companionSkin = companionSkin,
                    onSettingsClick = onOpenSettings,
                    onQueryChange = onQueryChange,
                    onSubmitSearch = onSubmitSearch,
                    onClearQuery = onClearQuery,
                    onOpenChatMode = onOpenChatMode,
                    onExitChatMode = handleExitChatMode,
                    onToggleExpanded = onToggleChatExpanded,
                    onStartPushToTalk = onStartPushToTalk,
                    onStopPushToTalk = onStopPushToTalk,
                    onOpenEditTranscript = { editingTranscript = true },
                    onDismissTranscript = onDismissTranscript,
                    onSeeAllResults = onOpenSeeAllResults,
                    onOpenPeople = onOpenPeople,
                    onOpenPhotosCategory = onOpenPhotosCategory,
                    onOpenRecentSeeAll = onOpenRecentSeeAll,
                    onPhotoClick = onPhotoClick,
                    onPhotoClickInCollection = onPhotoClickInCollection,
                    onRecycleBinClick = onRecycleBinClick,
                    onVaultClick = onVaultClick,
                    homeRevealToken = homeRevealToken,
                    onMicBoundsChanged = onMicBoundsChanged,
                    onSearchFieldBoundsChanged = { searchFieldBoundsInRoot = it },
                    hideSearchField = isExitingToAiPill || exitToAiPillAnim.value > 0.005f,
                )
            }
        }

        val exitMorph = exitToAiPillAnim.value
        val transitionVeilColor = if (PicaphotoTheme.isDarkTheme) {
            DesignTokens.LightColors.pureBlack
        } else {
            DesignTokens.picaWhite
        }
        val chatWhiteAlpha = maxOf(
            aiPillWhiteAlpha.value,
            if (exitMorph > 0.005f) ((exitMorph - 0.08f) / 0.92f).coerceIn(0f, 1f) else 0f,
        )
        if (chatWhiteAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(transitionVeilColor.copy(alpha = chatWhiteAlpha)),
            )
        }

        // Reverse morph: chat search field floats up into top-bar AI Search pill while background fades to white
        if (exitMorph > 0.005f) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .onGloballyPositioned { overlayBoundsInRoot = it.boundsInRoot() },
            ) {
                val animatedAiBrush = rememberAnimatedAiBrush()
                val headerHeight = DesignTokens.ComponentSize.headerHeight
                val pillWidth = 108.dp
                val pillHeight = DesignTokens.ComponentSize.aiPillHeight
                val pillLeft = (maxWidth - pillWidth) / 2f
                val pillTop = (headerHeight - pillHeight) / 2f

                val fallbackWidth = (maxWidth - 114.dp).coerceAtLeast(pillWidth)
                val fallbackLeft = DesignTokens.Spacing.s15 + DesignTokens.Spacing.s10
                val fallbackTop = (maxHeight - DesignTokens.Spacing.s10 - DesignTokens.ComponentSize.searchBoxHeight)
                    .coerceAtLeast(pillTop + 120.dp)

                val measuredField = searchFieldBoundsInRoot
                val measuredOverlay = overlayBoundsInRoot
                val startX = if (measuredField != null && measuredOverlay != null) {
                    with(density) { (measuredField.left - measuredOverlay.left).toDp() }
                } else {
                    fallbackLeft
                }
                val startY = if (measuredField != null && measuredOverlay != null) {
                    with(density) { (measuredField.top - measuredOverlay.top).toDp() }
                } else {
                    fallbackTop
                }
                val startWidth = if (measuredField != null) {
                    with(density) { measuredField.width.toDp() }
                } else {
                    fallbackWidth
                }
                val startHeight = if (measuredField != null) {
                    with(density) { measuredField.height.toDp() }
                } else {
                    DesignTokens.ComponentSize.searchBoxHeight
                }

                val currentX = lerp(startX, pillLeft, exitMorph)
                val currentY = lerp(startY, pillTop, exitMorph)
                val currentWidth = lerp(startWidth, pillWidth, exitMorph)
                val currentHeight = lerp(startHeight, pillHeight, exitMorph)

                val fieldBgAlpha = (1f - ((exitMorph - 0.15f) / 0.85f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
                val gradAlpha = ((exitMorph - 0.10f) / 0.90f).coerceIn(0f, 1f)
                val fieldContentAlpha = (1f - exitMorph * 1.8f).coerceIn(0f, 1f)
                val pillContentAlpha = ((exitMorph - 0.30f) / 0.70f).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .offset(x = currentX, y = currentY)
                        .size(width = currentWidth, height = currentHeight)
                        .clip(RoundedCornerShape(DesignTokens.Radii.searchBox))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = fieldBgAlpha))
                        .background(brush = animatedAiBrush, alpha = gradAlpha),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (fieldContentAlpha > 0.01f) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = DesignTokens.Spacing.s10)
                                .graphicsLayer { alpha = fieldContentAlpha },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
                        ) {
                            Box(
                                modifier = Modifier.width(40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(id = AppIcons.Drawables.SearchPurple),
                                    contentDescription = null,
                                    modifier = Modifier.size(DesignTokens.IconSize.search),
                                )
                            }
                            Text(
                                text = state.query.ifEmpty { stringResource(R.string.home_search_placeholder) },
                                style = if (state.query.isEmpty()) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                                color = if (state.query.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (pillContentAlpha > 0.01f) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = DesignTokens.Spacing.md)
                                .graphicsLayer { alpha = pillContentAlpha },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm, Alignment.CenterHorizontally),
                        ) {
                            Image(
                                painter = painterResource(id = AppIcons.Drawables.SearchWhite),
                                contentDescription = null,
                                modifier = Modifier.size(DesignTokens.IconSize.sm),
                            )
                            Text(
                                text = stringResource(R.string.home_search_pill),
                                style = MaterialTheme.typography.labelSmall,
                                color = DesignTokens.picaWhite,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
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

/**
 * Unified Home <-> Chat container:
 * - Pica & her talk bubble smoothly zoom & reposition as companion stage shifts (216dp <-> 270dp),
 *   and scale cleanly out/in when expanding/collapsing chat.
 * - The Search field physically travels down from top of the sheet to the bottom, revealing
 *   "Pica AI Search" + the chat transcript box directly behind it.
 * - Entering via the top AI Search pill skips the Home morph so the pill reveal stays distinct.
 */
@Composable
private fun HomeAndChatUnifiedContent(
    state: SearchUiState,
    lastChatFromAiPill: Boolean,
    companionSkin: CompanionSkin,
    onSettingsClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearQuery: () -> Unit,
    onOpenChatMode: () -> Unit,
    onExitChatMode: () -> Unit,
    onToggleExpanded: () -> Unit,
    onStartPushToTalk: () -> Unit,
    onStopPushToTalk: () -> Unit,
    onOpenEditTranscript: () -> Unit,
    onDismissTranscript: () -> Unit,
    onSeeAllResults: () -> Unit,
    onOpenPeople: () -> Unit,
    onOpenPhotosCategory: (PhotoCategoryFilter) -> Unit,
    onOpenRecentSeeAll: () -> Unit,
    onPhotoClick: (Long) -> Unit,
    onPhotoClickInCollection: (Long, List<Long>) -> Unit,
    onRecycleBinClick: () -> Unit,
    onVaultClick: () -> Unit,
    homeRevealToken: Int,
    onMicBoundsChanged: (Rect) -> Unit,
    onSearchFieldBoundsChanged: (Rect) -> Unit,
    hideSearchField: Boolean,
) {
    val density = LocalDensity.current
    var handledRevealToken by rememberSaveable { mutableIntStateOf(homeRevealToken) }
    val homeRevealAnim = remember { Animatable(1f) }
    LaunchedEffect(homeRevealToken) {
        if (homeRevealToken > handledRevealToken && !state.isChatMode) {
            homeRevealAnim.snapTo(0f)
            handledRevealToken = homeRevealToken
            homeRevealAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 420,
                    easing = DesignTokens.Motion.standardEasing,
                ),
            )
        } else {
            handledRevealToken = homeRevealToken
        }
    }
    LaunchedEffect(state.isChatMode) {
        if (state.isChatMode && homeRevealAnim.value < 1f) {
            homeRevealAnim.snapTo(1f)
        }
    }
    val revealProgress = if (homeRevealToken > handledRevealToken && !state.isChatMode) 0f else homeRevealAnim.value

    val chatProgressAnim = remember { Animatable(if (state.isChatMode) 1f else 0f) }
    LaunchedEffect(state.isChatMode, state.chatEntryFromAiPill) {
        if (state.isChatMode) {
            if (state.chatEntryFromAiPill) {
                chatProgressAnim.snapTo(1f)
            } else {
                chatProgressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = DesignTokens.Motion.slowMs,
                        easing = DesignTokens.Motion.standardEasing,
                    ),
                )
            }
        } else {
            chatProgressAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 360,
                    easing = DesignTokens.Motion.standardEasing,
                ),
            )
        }
    }

    val expandProgress by animateFloatAsState(
        targetValue = if (state.isChatMode && state.isChatExpanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = DesignTokens.Motion.normalMs,
            easing = DesignTokens.Motion.standardEasing,
        ),
        label = "chat_expand_progress",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (state.isChatExpanded) 180f else 0f,
        animationSpec = tween(DesignTokens.Motion.normalMs),
        label = "chevron_rotate",
    )

    val chatProgress = chatProgressAnim.value
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val navBarTotalBottom = DesignTokens.ComponentSize.navBarHeight +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val extraImeLift = if (state.isChatMode) (imeBottom - navBarTotalBottom).coerceAtLeast(0.dp) else 0.dp
    val isKeyboardOpen = extraImeLift > 4.dp

    // Swipe gesture drag offset for Chat sheet (swipe up to expand, swipe down to collapse/exit)
    var chatDragOffsetPx by remember { mutableFloatStateOf(0f) }
    val chatDragOffsetDp = with(density) { chatDragOffsetPx.toDp() }
    val dragTriggerPx = with(density) { 48.dp.toPx() }

    val companionBaseHeight = lerp(216.dp, 270.dp, chatProgress)
    val effectiveExpand = if (isKeyboardOpen && state.isChatMode) maxOf(expandProgress, 0.72f) else expandProgress
    val sheetTopY = (companionBaseHeight * (1f - effectiveExpand) + chatDragOffsetDp)
        .coerceIn(0.dp, companionBaseHeight + 56.dp)

    val stageScale = (1f - effectiveExpand * 0.14f).coerceIn(0.84f, 1f)
    val stageAlpha = (1f - effectiveExpand * 1.45f).coerceIn(0f, 1f)

    // After drawer closes back to Home, Pica + speech bubble emerge upward from behind the search+mic seam
    val picaReveal = (revealProgress / 0.72f).coerceIn(0f, 1f)
    val bubbleReveal = ((revealProgress - 0.14f) / 0.72f).coerceIn(0f, 1f)
    val picaRevealOffsetY = lerp(92.dp, 0.dp, picaReveal)
    val picaRevealScale = 0.76f + 0.24f * picaReveal
    val picaRevealAlpha = (picaReveal * 1.4f).coerceIn(0f, 1f)
    val bubbleRevealShiftPx = with(density) { 48.dp.toPx() * (1f - bubbleReveal) }
    val bubbleRevealScale = 0.72f + 0.28f * bubbleReveal
    val bubbleRevealAlpha = (bubbleReveal * 1.5f).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxSize()) {
        PicaTopHeaderBar(
            showAiSearchPill = false,
            onAiSearchPillClick = {},
            onSettingsClick = onSettingsClick,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            // Layer 1 (behind sheet): keeps fixed companion stage height so expanding/collapsing
            // glides the sheet smoothly over Pica without compressing or clipping her corner sprite,
            // and extends slightly behind the sheet's top curve so there is zero torso gap in Chat Mode.
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(companionBaseHeight + 48.dp)
                    .padding(horizontal = DesignTokens.Spacing.s15)
                    .graphicsLayer {
                        scaleX = stageScale
                        scaleY = stageScale
                        alpha = stageAlpha
                        transformOrigin = TransformOrigin(0.42f, 0.52f)
                    },
            ) {
                // Responsive sizing preserving pica_eyes_open.png's exact 823:869 aspect ratio so
                // her raised index fingertip (normalized x=0.881, y=0.476) is exact on every phone.
                val spriteAspect = 869f / 823f
                val picaWidth = minOf(
                    lerp(186.dp, 224.dp, chatProgress),
                    maxWidth * (0.50f + 0.06f * chatProgress),
                )
                val picaHeight = picaWidth * spriteAspect
                val picaOffsetX = lerp((-14).dp, (-22).dp, chatProgress)
                val picaBottomBleed = lerp(8.dp, 26.dp, chatProgress)
                val picaTop = (companionBaseHeight + picaBottomBleed - picaHeight).coerceAtLeast(4.dp)

                companionSkin.Render(
                    expression = state.companionExpression,
                    mouthOpen = state.mouthOpen,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = picaOffsetX, y = picaTop + picaRevealOffsetY)
                        .graphicsLayer {
                            scaleX = picaRevealScale
                            scaleY = picaRevealScale
                            alpha = picaRevealAlpha
                            transformOrigin = TransformOrigin(0.45f, 0.90f)
                        }
                        .size(width = picaWidth, height = picaHeight),
                )

                // Exact fingertip anchor: bubble tail (x=-10dp, y=-12dp from BottomStart) points
                // straight at Pica's raised index finger tip across all phone widths & text lengths.
                val fingerX = picaOffsetX + picaWidth * 0.881f
                val fingerY = picaTop + picaHeight * 0.476f
                val bubbleLeft = (fingerX + 14.dp).coerceAtMost((maxWidth - 132.dp).coerceAtLeast(0.dp))
                val bubbleWidth = (maxWidth - bubbleLeft).coerceIn(132.dp, 240.dp)
                val fingerAnchorHeight = (fingerY + 24.dp).coerceIn(132.dp, companionBaseHeight - 10.dp)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = bubbleLeft)
                        .width(bubbleWidth)
                        .height(fingerAnchorHeight),
                ) {
                    PicaSpeechBubble(
                        text = state.companionBubble,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationY = bubbleRevealShiftPx
                                scaleX = bubbleRevealScale
                                scaleY = bubbleRevealScale
                                alpha = bubbleRevealAlpha
                                transformOrigin = TransformOrigin(0.05f, 0.90f)
                            },
                    )
                }
            }

            // Layer 2: Overlapping rounded sheet with centered chevron & animated Search -> Chat reveal
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = sheetTopY),
            ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = lerp(0.dp, 12.dp, chatProgress)),
                shape = RoundedCornerShape(
                    topStart = DesignTokens.Radii.sheet,
                    topEnd = DesignTokens.Radii.sheet,
                ),
                color = MaterialTheme.colorScheme.background,
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = DesignTokens.Spacing.s15),
                ) {
                    val innerTop = DesignTokens.Spacing.s15
                    val innerBottom = DesignTokens.Spacing.s10 + extraImeLift
                    val searchStartTop = innerTop
                    val searchEndTop = (maxHeight - innerBottom - DesignTokens.ComponentSize.searchBoxHeight)
                        .coerceAtLeast(searchStartTop)
                    val currentSearchTop = lerp(searchStartTop, searchEndTop, chatProgress)
                    val chatBoxFullHeight = (searchEndTop - innerTop - DesignTokens.Spacing.xs).coerceAtLeast(1.dp)
                    val chatBoxRevealedHeight = (currentSearchTop - innerTop - DesignTokens.Spacing.xs).coerceAtLeast(0.dp)

                    // 1. Home dashboard layer (moves down & fades out behind the moving search box,
                    //    and unpacks downward from under the search+mic bar when returning from drawers)
                    val homeAlpha = (1f - chatProgress * 2.2f).coerceIn(0f, 1f)
                    if (homeAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = currentSearchTop + DesignTokens.ComponentSize.searchBoxHeight)
                                .clipToBounds(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        top = DesignTokens.Spacing.s10,
                                        bottom = DesignTokens.Spacing.lg,
                                    )
                                    .graphicsLayer { alpha = homeAlpha },
                                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                            ) {
                                HomePermissionWarnings(state = state)

                                // 2x3 Category Grid ("surface buttons" emerge downward from search+mic area)
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .emergeFromSearch(revealProgress, 0.00f, 0.62f, with(density) { 34.dp.toPx() })
                                            .padding(horizontal = DesignTokens.Spacing.s10),
                                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                    ) {
                                        CategoryTile(
                                            label = stringResource(R.string.home_cat_people),
                                            iconRes = AppIcons.Drawables.CatPeople,
                                            onClick = onOpenPeople,
                                            modifier = Modifier.weight(1f),
                                        )
                                        CategoryTile(
                                            label = stringResource(R.string.home_cat_places),
                                            iconRes = AppIcons.Drawables.CatPlaces,
                                            onClick = { onOpenPhotosCategory(PhotoCategoryFilter.PLACES) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .emergeFromSearch(revealProgress, 0.10f, 0.74f, with(density) { 44.dp.toPx() })
                                            .padding(horizontal = DesignTokens.Spacing.s10),
                                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                    ) {
                                        CategoryTile(
                                            label = stringResource(R.string.home_cat_albums),
                                            iconRes = AppIcons.Drawables.CatAlbums,
                                            onClick = { onOpenPhotosCategory(PhotoCategoryFilter.ALBUMS) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        CategoryTile(
                                            label = stringResource(R.string.home_cat_dates),
                                            iconRes = AppIcons.Drawables.CatDates,
                                            onClick = { onOpenPhotosCategory(PhotoCategoryFilter.DATES) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .emergeFromSearch(revealProgress, 0.20f, 0.86f, with(density) { 54.dp.toPx() })
                                            .padding(horizontal = DesignTokens.Spacing.s10),
                                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                    ) {
                                        CategoryTile(
                                            label = stringResource(R.string.home_cat_gifs),
                                            iconRes = AppIcons.Drawables.CatGifs,
                                            onClick = { onOpenPhotosCategory(PhotoCategoryFilter.GIFS) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        CategoryTile(
                                            label = stringResource(R.string.home_cat_videos),
                                            iconRes = AppIcons.Drawables.CatVideos,
                                            onClick = { onOpenPhotosCategory(PhotoCategoryFilter.VIDEOS) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }

                                // Recent Photos carousel (emerges downward from search+mic area)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .emergeFromSearch(revealProgress, 0.28f, 0.95f, with(density) { 56.dp.toPx() })
                                        .padding(horizontal = DesignTokens.Spacing.s15, vertical = DesignTokens.Spacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_recent_photos),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable(onClick = onOpenRecentSeeAll)
                                            .padding(DesignTokens.Spacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_see_all),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Image(
                                            painter = painterResource(id = AppIcons.Drawables.ChevronRight),
                                            contentDescription = null,
                                            colorFilter = if (PicaphotoTheme.isDarkTheme) {
                                                ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant)
                                            } else {
                                                null
                                            },
                                            modifier = Modifier.size(DesignTokens.IconSize.sm),
                                        )
                                    }
                                }

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                ) {
                                    if (state.recentPhotos.isEmpty()) {
                                        items(5) {
                                            Box(
                                                modifier = Modifier
                                                    .size(
                                                        width = DesignTokens.ComponentSize.recentThumbWidth,
                                                        height = DesignTokens.ComponentSize.recentThumbHeight,
                                                    )
                                                    .clip(RoundedCornerShape(DesignTokens.Radii.sm))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                            )
                                        }
                                    } else {
                                        items(state.recentPhotos, key = { it.id }) { photo ->
                                            Box(
                                                modifier = Modifier
                                                    .size(
                                                        width = DesignTokens.ComponentSize.recentThumbWidth,
                                                        height = DesignTokens.ComponentSize.recentThumbHeight,
                                                    )
                                                    .clip(RoundedCornerShape(DesignTokens.Radii.sm))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                                    .clickable { onPhotoClick(photo.id) },
                                            ) {
                                                if (photo.uri.isNotBlank()) {
                                                    AsyncImage(
                                                        model = photo.uri,
                                                        contentDescription = photo.city,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                                UtilityMenuRow(
                                    iconRes = AppIcons.Drawables.RecycleBin,
                                    label = stringResource(R.string.home_recycle_bin),
                                    onClick = onRecycleBinClick,
                                    modifier = Modifier.emergeFromSearch(
                                        revealProgress,
                                        0.38f,
                                        1.00f,
                                        with(density) { 56.dp.toPx() },
                                    ),
                                )
                                UtilityMenuRow(
                                    iconRes = AppIcons.Drawables.Vault,
                                    label = stringResource(R.string.home_vault),
                                    onClick = onVaultClick,
                                    modifier = Modifier.emergeFromSearch(
                                        revealProgress,
                                        0.42f,
                                        1.00f,
                                        with(density) { 56.dp.toPx() },
                                    ),
                                )
                            }
                        }
                    }

                    // 2. Chat box layer (progressively revealed above the descending search bar)
                    if (chatProgress > 0.02f && chatBoxRevealedHeight > 1.dp) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = innerTop)
                                .height(chatBoxRevealedHeight)
                                .clipToBounds(),
                            contentAlignment = Alignment.TopStart,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .requiredHeight(chatBoxFullHeight)
                                    .graphicsLayer {
                                        alpha = ((chatProgress - 0.08f) / 0.92f).coerceIn(0f, 1f)
                                    },
                            ) {
                                // Header: "Pica AI Search" gradient + Back arrow (swipe up/down to expand/collapse/exit)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .pointerInput(state.isChatMode, state.isChatExpanded) {
                                            detectVerticalDragGestures(
                                                onDragEnd = {
                                                    if (chatDragOffsetPx < -dragTriggerPx && !state.isChatExpanded) {
                                                        onToggleExpanded()
                                                    } else if (chatDragOffsetPx > dragTriggerPx) {
                                                        if (state.isChatExpanded) onToggleExpanded() else onExitChatMode()
                                                    }
                                                    chatDragOffsetPx = 0f
                                                },
                                                onDragCancel = { chatDragOffsetPx = 0f },
                                                onVerticalDrag = { _, dragAmount ->
                                                    chatDragOffsetPx = (chatDragOffsetPx + dragAmount)
                                                        .coerceIn(-dragTriggerPx * 1.8f, dragTriggerPx * 2.2f)
                                                },
                                            )
                                        }
                                        .padding(horizontal = DesignTokens.Spacing.s15),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.chat_title),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            brush = rememberAnimatedAiBrush(),
                                        ),
                                    )
                                    IconButton(onClick = onExitChatMode) {
                                        val backRes = if (PicaphotoTheme.isDarkTheme) {
                                            AppIcons.Drawables.BackWhite
                                        } else {
                                            AppIcons.Drawables.BackArrow
                                        }
                                        Image(
                                            painter = painterResource(id = backRes),
                                            contentDescription = stringResource(R.string.action_back),
                                            colorFilter = if (PicaphotoTheme.isDarkTheme) {
                                                ColorFilter.tint(MaterialTheme.colorScheme.primary)
                                            } else {
                                                null
                                            },
                                            modifier = Modifier.size(width = 18.dp, height = 16.dp),
                                        )
                                    }
                                }

                                // Chat transcript list
                                val chatListState = rememberLazyListState()
                                val totalChatItems = state.chatMessages.size + if (state.isSearching) 1 else 0
                                LaunchedEffect(totalChatItems, isKeyboardOpen) {
                                    if (totalChatItems > 0) {
                                        chatListState.animateScrollToItem(totalChatItems - 1)
                                    }
                                }
                                LazyColumn(
                                    state = chatListState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(horizontal = DesignTokens.Spacing.s10),
                                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                    contentPadding = PaddingValues(vertical = DesignTokens.Spacing.xs),
                                ) {
                                    items(state.chatMessages, key = { it.id }) { msg ->
                                        when (msg) {
                                            is ChatMessage.CompanionPrompt -> {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    PicaChatAvatar()
                                                    Surface(
                                                        shape = RoundedCornerShape(DesignTokens.Radii.bubble),
                                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Text(
                                                            text = msg.text,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(
                                                                horizontal = DesignTokens.Spacing.s15,
                                                                vertical = DesignTokens.Spacing.s10,
                                                            ),
                                                        )
                                                    }
                                                }
                                            }
                                            is ChatMessage.UserQuery -> {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End,
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(DesignTokens.Radii.bubble),
                                                        color = PicaphotoTheme.extendedColors.surfaceAccent,
                                                        modifier = Modifier.widthIn(max = 240.dp),
                                                    ) {
                                                        Text(
                                                            text = msg.text,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(
                                                                horizontal = DesignTokens.Spacing.s15,
                                                                vertical = DesignTokens.Spacing.s10,
                                                            ),
                                                        )
                                                    }
                                                }
                                            }
                                            is ChatMessage.PhotoResults -> {
                                                ChatPhotoResultsBubble(
                                                    photos = msg.photos,
                                                    emptyMessage = msg.emptyMessage,
                                                    onPhotoClick = { photoId ->
                                                        onPhotoClickInCollection(photoId, msg.photos.map { it.id })
                                                    },
                                                    onSeeAllClick = onSeeAllResults,
                                                )
                                            }
                                        }
                                    }
                                    if (state.isSearching) {
                                        item(key = "pica_thinking_bubble") {
                                            PicaThinkingDotsBubble()
                                        }
                                    }
                                }

                                // Status row ("Thinking..." / editable transcript chip / warnings)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = DesignTokens.Spacing.s15, vertical = DesignTokens.Spacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
                                ) {
                                    if (state.isSearching) {
                                        Text(
                                            text = stringResource(R.string.chat_thinking),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    val transcript = state.voiceTranscript
                                    if (!transcript.isNullOrBlank()) {
                                        InputChip(
                                            selected = true,
                                            onClick = onOpenEditTranscript,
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
                                    HomePermissionWarnings(state = state)
                                }
                            }
                        }
                    }

                    // 3. Shared Search input bar (morphs/slides down from top of sheet to bottom of sheet)
                    PicaSearchInputRow(
                        query = state.query,
                        isListening = state.isListening,
                        micEnabled = state.permissions.hasRecordAudio,
                        onQueryChange = onQueryChange,
                        onSubmit = onSubmitSearch,
                        onClear = onClearQuery,
                        onPressMic = onStartPushToTalk,
                        onReleaseMic = onStopPushToTalk,
                        onFieldFocusedOrTapped = if (!state.isChatMode) onOpenChatMode else null,
                        isChatMode = state.isChatMode,
                        onMicBoundsChanged = onMicBoundsChanged,
                        onSearchFieldBoundsChanged = onSearchFieldBoundsChanged,
                        hideSearchField = hideSearchField,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = currentSearchTop),
                    )
                }
            }

            // Centered expand/collapse chevron circle pill (tap or swipe up/down in Chat Mode)
            if (chatProgress > 0.05f) {
                PicaDrawerChevronPill(
                    rotationDegrees = chevronRotation,
                    contentDescription = stringResource(R.string.chat_toggle_expand_cd),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer {
                            alpha = chatProgress
                            scaleX = 0.7f + 0.3f * chatProgress
                            scaleY = 0.7f + 0.3f * chatProgress
                        }
                        .pointerInput(state.isChatMode, state.isChatExpanded) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (chatDragOffsetPx < -dragTriggerPx && !state.isChatExpanded) {
                                        onToggleExpanded()
                                    } else if (chatDragOffsetPx > dragTriggerPx) {
                                        if (state.isChatExpanded) onToggleExpanded() else onExitChatMode()
                                    }
                                    chatDragOffsetPx = 0f
                                },
                                onDragCancel = { chatDragOffsetPx = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    chatDragOffsetPx = (chatDragOffsetPx + dragAmount)
                                        .coerceIn(-dragTriggerPx * 1.8f, dragTriggerPx * 2.2f)
                                },
                            )
                        }
                        .clickable(enabled = state.isChatMode, onClick = onToggleExpanded),
                )
            }
        }
        }
    }
}

@Composable
private fun PicaThinkingDotsBubble() {
    val transition = rememberInfiniteTransition(label = "pica_thinking_dots")
    val density = LocalDensity.current
    val jumpPx = with(density) { 6.dp.toPx() }
    val baseColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
    val highlightColor = MaterialTheme.colorScheme.primary

    val dotPhases = List(3) { idx ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480, easing = DesignTokens.Motion.standardEasing),
                repeatMode = RepeatMode.Reverse,
                initialStartOffset = StartOffset(idx * 150),
            ),
            label = "thinking_dot_$idx",
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PicaChatAvatar()
        Surface(
            shape = RoundedCornerShape(DesignTokens.Radii.bubble),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = DesignTokens.Spacing.lg,
                    vertical = DesignTokens.Spacing.s15,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
            ) {
                for (phaseState in dotPhases) {
                    val p = phaseState.value
                    val dotColor = lerpColor(baseColor, highlightColor, p)
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer {
                                translationY = -jumpPx * p
                                val s = 0.86f + 0.28f * p
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    label: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .height(DesignTokens.ComponentSize.categoryTileHeight)
            .clip(RoundedCornerShape(DesignTokens.Radii.tile))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(DesignTokens.Spacing.s10),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = label,
            modifier = Modifier.size(DesignTokens.IconSize.category),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun Modifier.emergeFromSearch(
    reveal: Float,
    start: Float,
    end: Float,
    shiftPx: Float,
): Modifier {
    if (reveal >= 0.999f) return this
    val t = ((reveal - start) / (end - start)).coerceIn(0f, 1f)
    return graphicsLayer {
        translationY = -shiftPx * (1f - t)
        val scale = 0.90f + 0.10f * t
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0.5f, 0f)
        alpha = (t * 1.5f).coerceIn(0f, 1f)
    }
}

@Composable
private fun UtilityMenuRow(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Spacing.s10)
            .height(DesignTokens.ComponentSize.utilityRowHeight)
            .clip(RoundedCornerShape(DesignTokens.Radii.tile))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = DesignTokens.Spacing.xxl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(19.dp),
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            colorFilter = if (PicaphotoTheme.isDarkTheme) {
                ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
            } else {
                null
            },
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Image(
            painter = painterResource(id = AppIcons.Drawables.ChevronRight),
            contentDescription = null,
            colorFilter = if (PicaphotoTheme.isDarkTheme) {
                ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                null
            },
            modifier = Modifier.size(DesignTokens.IconSize.sm),
        )
    }
}

// ChatModeContent merged into HomeAndChatUnifiedContent above for continuous morph transitions.

@Composable
private fun ChatPhotoResultsBubble(
    photos: List<PhotoResult>,
    emptyMessage: String?,
    onPhotoClick: (Long) -> Unit,
    onSeeAllClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PicaChatAvatar()
        if (photos.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(DesignTokens.Radii.bubble),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = emptyMessage ?: stringResource(R.string.search_no_results_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(
                        horizontal = DesignTokens.Spacing.s15,
                        vertical = DesignTokens.Spacing.s10,
                    ),
                )
            }
        } else {
            val previewPhotos = photos.take(6)
            val overflow = (photos.size - 5).coerceAtLeast(0)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
            ) {
                Surface(
                    shape = RoundedCornerShape(DesignTokens.Radii.bubble),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = DesignTokens.Spacing.s15,
                            vertical = DesignTokens.Spacing.s10,
                        ),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                    ) {
                        for (rowIndex in 0 until (previewPhotos.size + 2) / 3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                            ) {
                                for (col in 0 until 3) {
                                    val idx = rowIndex * 3 + col
                                    if (idx < previewPhotos.size) {
                                        val isLastOverflow = idx == 5 && photos.size > 6
                                        SquarePhotoTile(
                                            photo = previewPhotos[idx],
                                            placeholderColor = PicaphotoTheme.extendedColors.primarySoft,
                                            overlayText = if (isLastOverflow) {
                                                stringResource(R.string.chat_more_count, overflow)
                                            } else {
                                                null
                                            },
                                            onClick = {
                                                if (isLastOverflow) {
                                                    onSeeAllClick()
                                                } else {
                                                    onPhotoClick(previewPhotos[idx].id)
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onSeeAllClick)
                        .padding(DesignTokens.Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.home_see_all),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Image(
                        painter = painterResource(id = AppIcons.Drawables.ChevronRight),
                        contentDescription = null,
                        colorFilter = if (PicaphotoTheme.isDarkTheme) {
                            ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            null
                        },
                        modifier = Modifier.size(DesignTokens.IconSize.sm),
                    )
                }
            }
        }
    }
}

@Composable
private fun SeeAllSearchResultContent(
    state: SearchUiState,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    onToggleFilter: () -> Unit,
    onSetOnlyWithPlace: (Boolean) -> Unit,
    onSetSort: (SearchResultSort) -> Unit,
    onSetGrid: (Int) -> Unit,
    onPhotoClick: (Long, List<Long>) -> Unit,
) {
    var activeOrganizerMode by remember { mutableStateOf<OrganizerPanelMode?>(null) }
    var sheetDragOffsetPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 84.dp.toPx() }

    BackHandler(enabled = activeOrganizerMode == null) {
        onBack()
    }

    val sortDirection = when (state.resultSort) {
        SearchResultSort.OLDEST -> PhotoSortDirection.ASCENDING
        else -> PhotoSortDirection.DESCENDING
    }

    val displayed = remember(state.results, state.resultSort, state.resultOnlyWithPlace) {
        val filtered = if (state.resultOnlyWithPlace && state.permissions.hasMediaLocation) {
            state.results.filter { !it.city.isNullOrBlank() || !it.placeName.isNullOrBlank() }
        } else {
            state.results
        }
        when (state.resultSort) {
            SearchResultSort.RELEVANCE -> filtered
            SearchResultSort.NEWEST -> filtered.sortedByDescending { it.dateTaken }
            SearchResultSort.OLDEST -> filtered.sortedBy { it.dateTaken }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            PicaTopHeaderBar(
                showAiSearchPill = false,
                onAiSearchPillClick = {},
                onSettingsClick = onSettingsClick,
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer { translationY = sheetDragOffsetPx },
                shape = RoundedCornerShape(
                    topStart = DesignTokens.Radii.sheet,
                    topEnd = DesignTokens.Radii.sheet,
                ),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = DesignTokens.Spacing.s10)
                        .padding(horizontal = DesignTokens.Spacing.s15),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                ) {
                    // Swipe-down drag handle + header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (sheetDragOffsetPx > dismissThresholdPx) {
                                            onBack()
                                        }
                                        sheetDragOffsetPx = 0f
                                    },
                                    onDragCancel = { sheetDragOffsetPx = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        sheetDragOffsetPx = (sheetDragOffsetPx + dragAmount).coerceAtLeast(0f)
                                    },
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(bottom = DesignTokens.Spacing.xs)
                                .size(width = 38.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DesignTokens.Spacing.s15, vertical = DesignTokens.Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                        ) {
                            Text(
                                text = stringResource(R.string.photos_search_result_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            val toolbarTint = ColorFilter.tint(MaterialTheme.colorScheme.onBackground)
                            Box(modifier = Modifier.clickable { activeOrganizerMode = OrganizerPanelMode.FILTER }) {
                                Image(
                                    painter = painterResource(id = AppIcons.Drawables.Filter),
                                    contentDescription = stringResource(R.string.photos_filter_cd),
                                    colorFilter = toolbarTint,
                                    modifier = Modifier.size(DesignTokens.IconSize.organizer),
                                )
                                if (state.resultOnlyWithPlace) {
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
                                    .clickable { activeOrganizerMode = OrganizerPanelMode.SORT },
                            )
                            Image(
                                painter = painterResource(id = AppIcons.Drawables.ViewGrid),
                                contentDescription = stringResource(R.string.photos_grid_cd),
                                colorFilter = toolbarTint,
                                modifier = Modifier
                                    .size(DesignTokens.IconSize.organizer)
                                    .clickable { activeOrganizerMode = OrganizerPanelMode.VIEW },
                            )
                            val seeAllBackRes = if (PicaphotoTheme.isDarkTheme) {
                                AppIcons.Drawables.BackWhite
                            } else {
                                AppIcons.Drawables.BackArrow
                            }
                            Image(
                                painter = painterResource(id = seeAllBackRes),
                                contentDescription = stringResource(R.string.action_back),
                                colorFilter = if (PicaphotoTheme.isDarkTheme) {
                                    ColorFilter.tint(MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .size(width = 18.dp, height = 16.dp)
                                    .clickable(onClick = onBack),
                            )
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(state.resultGridColumns.coerceIn(2, 4)),
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                        contentPadding = PaddingValues(
                            start = DesignTokens.Spacing.s15,
                            end = DesignTokens.Spacing.s15,
                            bottom = DesignTokens.Spacing.lg,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(displayed, key = { it.id }) { photo ->
                            SquarePhotoTile(
                                photo = photo,
                                onClick = { onPhotoClick(photo.id, displayed.map { it.id }) },
                            )
                        }
                    }
                }
            }
        }

        PicaPhotoOrganizerOverlay(
            activeMode = activeOrganizerMode,
            onModeChange = { activeOrganizerMode = it },
            onDismiss = { activeOrganizerMode = null },
            sortField = PhotoSortField.DATE,
            onSortFieldChange = {},
            sortDirection = sortDirection,
            onSortDirectionChange = { dir ->
                onSetSort(
                    if (dir == PhotoSortDirection.ASCENDING) {
                        SearchResultSort.OLDEST
                    } else {
                        SearchResultSort.NEWEST
                    },
                )
            },
            showNameSortOption = false,
            showAdvancedFilters = false,
            hasMediaLocation = state.permissions.hasMediaLocation,
            onlyWithPlace = state.resultOnlyWithPlace,
            onToggleOnlyWithPlace = { onSetOnlyWithPlace(true) },
            selectedPlace = null,
            availablePlaces = emptyList(),
            onSelectPlace = { onSetOnlyWithPlace(false) },
            dateFilter = PhotoDateFilter.ALL,
            selectedYear = null,
            availableYears = emptyList(),
            onSelectDateFilter = { _, _ -> },
            onlyWithNamedPeople = false,
            selectedPersonName = null,
            availablePeopleNames = emptyList(),
            onToggleOnlyWithNamedPeople = {},
            onSelectPersonName = {},
            hasActiveFilters = state.resultOnlyWithPlace,
            onClearFilters = { onSetOnlyWithPlace(false) },
            gridColumns = state.resultGridColumns,
            onSelectGridColumns = onSetGrid,
        )
    }
}

@Composable
private fun HomePermissionWarnings(state: SearchUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs)) {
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
            )
        }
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
private fun EditTranscriptDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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

@Preview(showBackground = true, name = "Home (9:54)")
@Composable
private fun HomeLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        SearchScreen(
            state = PreviewFixtures.sampleHomeState,
            companionSkin = MockupCompanionSkin,
            onQueryChange = {},
            onSubmitSearch = {},
            onClearQuery = {},
            onOpenChatMode = {},
            onExitChatMode = {},
            onToggleChatExpanded = {},
            onOpenSeeAllResults = {},
            onCloseSeeAllResults = {},
            onCycleResultSort = {},
            onToggleResultPlaceFilter = {},
            onCycleResultGridColumns = {},
            onStartPushToTalk = {},
            onStopPushToTalk = {},
            onEditTranscript = {},
            onDismissTranscript = {},
            onPhotoClick = {},
            onOpenSettings = {},
            onOpenPeople = {},
            onOpenPhotosCategory = {},
            onOpenRecentSeeAll = {},
            onRecycleBinClick = {},
            onVaultClick = {},
        )
    }
}

@Preview(showBackground = true, name = "Chat Mode (37:870)")
@Composable
private fun ChatModeLightPreview() {
    PicaphotoTheme(darkTheme = false) {
        SearchScreen(
            state = PreviewFixtures.sampleChatModeState,
            companionSkin = MockupCompanionSkin,
            onQueryChange = {},
            onSubmitSearch = {},
            onClearQuery = {},
            onOpenChatMode = {},
            onExitChatMode = {},
            onToggleChatExpanded = {},
            onOpenSeeAllResults = {},
            onCloseSeeAllResults = {},
            onCycleResultSort = {},
            onToggleResultPlaceFilter = {},
            onCycleResultGridColumns = {},
            onStartPushToTalk = {},
            onStopPushToTalk = {},
            onEditTranscript = {},
            onDismissTranscript = {},
            onPhotoClick = {},
            onOpenSettings = {},
            onOpenPeople = {},
            onOpenPhotosCategory = {},
            onOpenRecentSeeAll = {},
            onRecycleBinClick = {},
            onVaultClick = {},
        )
    }
}

@Preview(showBackground = true, name = "Search Result (44:1447)")
@Composable
private fun SearchResultExpandedPreview() {
    PicaphotoTheme(darkTheme = false) {
        SearchScreen(
            state = PreviewFixtures.sampleSearchResultsState,
            companionSkin = MockupCompanionSkin,
            onQueryChange = {},
            onSubmitSearch = {},
            onClearQuery = {},
            onOpenChatMode = {},
            onExitChatMode = {},
            onToggleChatExpanded = {},
            onOpenSeeAllResults = {},
            onCloseSeeAllResults = {},
            onCycleResultSort = {},
            onToggleResultPlaceFilter = {},
            onCycleResultGridColumns = {},
            onStartPushToTalk = {},
            onStopPushToTalk = {},
            onEditTranscript = {},
            onDismissTranscript = {},
            onPhotoClick = {},
            onOpenSettings = {},
            onOpenPeople = {},
            onOpenPhotosCategory = {},
            onOpenRecentSeeAll = {},
            onRecycleBinClick = {},
            onVaultClick = {},
        )
    }
}

@Preview(showBackground = true, name = "See All Search Result (44:1591)")
@Composable
private fun SeeAllSearchResultPreview() {
    PicaphotoTheme(darkTheme = false) {
        SearchScreen(
            state = PreviewFixtures.sampleSearchResultsState.copy(
                results = PreviewFixtures.sampleResults,
                isViewingAllResults = true,
            ),
            companionSkin = MockupCompanionSkin,
            onQueryChange = {},
            onSubmitSearch = {},
            onClearQuery = {},
            onOpenChatMode = {},
            onExitChatMode = {},
            onToggleChatExpanded = {},
            onOpenSeeAllResults = {},
            onCloseSeeAllResults = {},
            onCycleResultSort = {},
            onToggleResultPlaceFilter = {},
            onCycleResultGridColumns = {},
            onStartPushToTalk = {},
            onStopPushToTalk = {},
            onEditTranscript = {},
            onDismissTranscript = {},
            onPhotoClick = {},
            onOpenSettings = {},
            onOpenPeople = {},
            onOpenPhotosCategory = {},
            onOpenRecentSeeAll = {},
            onRecycleBinClick = {},
            onVaultClick = {},
        )
    }
}

@Preview(showBackground = true, name = "Home Dark")
@Composable
private fun HomeDarkPreview() {
    PicaphotoTheme(darkTheme = true) {
        SearchScreen(
            state = PreviewFixtures.sampleHomeState,
            companionSkin = MockupCompanionSkin,
            onQueryChange = {},
            onSubmitSearch = {},
            onClearQuery = {},
            onOpenChatMode = {},
            onExitChatMode = {},
            onToggleChatExpanded = {},
            onOpenSeeAllResults = {},
            onCloseSeeAllResults = {},
            onCycleResultSort = {},
            onToggleResultPlaceFilter = {},
            onCycleResultGridColumns = {},
            onStartPushToTalk = {},
            onStopPushToTalk = {},
            onEditTranscript = {},
            onDismissTranscript = {},
            onPhotoClick = {},
            onOpenSettings = {},
            onOpenPeople = {},
            onOpenPhotosCategory = {},
            onOpenRecentSeeAll = {},
            onRecycleBinClick = {},
            onVaultClick = {},
        )
    }
}
