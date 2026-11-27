package com.picaphoto.ui.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.picaphoto.R
import com.picaphoto.domain.PhotoResult
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.design.DesignTokens
import com.picaphoto.ui.design.PicaphotoTheme
import com.picaphoto.ui.viewmodel.OrganizerPanelMode
import com.picaphoto.ui.viewmodel.PhotoDateFilter
import com.picaphoto.ui.viewmodel.PhotoSortDirection
import com.picaphoto.ui.viewmodel.PhotoSortField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class PicaNavTab {
    PHOTOS,
    HOME,
    CAMERA,
}

@Composable
fun PicaCherryBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Image(
            painter = painterResource(id = AppIcons.Drawables.HeaderCherryBg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .height(430.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(430.dp)
                .background(PicaphotoTheme.extendedColors.headerScrimBrush),
        )
        content()
    }
}

@Composable
fun rememberAnimatedAiBrush(
    periodDp: Dp = 160.dp,
    durationMs: Int = 2400,
): Brush {
    val periodPx = with(LocalDensity.current) { periodDp.toPx().coerceAtLeast(1f) }
    val transition = rememberInfiniteTransition(label = "ai_gradient")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = periodPx,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ai_gradient_shift",
    )
    return Brush.linearGradient(
        colors = listOf(
            Color(0xFFED3BAC),
            Color(0xFF7127CF),
            Color(0xFFED3BAC),
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + periodPx, 0f),
        tileMode = TileMode.Repeated,
    )
}

/**
 * Shared scaffold for drawers (People, Places, Albums, Dates, GIFs, Videos, Settings, and
 * Settings child screens): keeps the cherry header anchored while the rounded sheet slides up
 * smoothly from the bottom with a centered downward chevron circle pill as the back/close button.
 * When [showMorphingAiPill] is true, the Home search box morphs smoothly into the top-bar Search pill.
 */
@Composable
fun PicaCategoryDrawerSheet(
    onAiSearchPillClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onCloseDrawer: () -> Unit = {},
    closeRequestToken: Int = 0,
    showMorphingAiPill: Boolean = true,
    showSettingsIcon: Boolean = true,
    skipReplayOnReturn: Boolean = false,
    fadeInFromWhiteOnOpen: Boolean = false,
    onConsumedWhiteEntry: () -> Unit = {},
    sheetColor: Color = MaterialTheme.colorScheme.background,
    modifier: Modifier = Modifier,
    drawerKey: Any? = Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    var hasPlayedOpen by rememberSaveable(drawerKey) { mutableStateOf(false) }
    val enterFromWhite = remember(drawerKey) { fadeInFromWhiteOnOpen }
    val shouldAnimateEnter = remember(drawerKey) { !enterFromWhite && !(skipReplayOnReturn && hasPlayedOpen) }
    val drawerProgress = remember(drawerKey) {
        Animatable(if (shouldAnimateEnter) 0f else 1f)
    }
    val entryWhiteAlpha = remember(drawerKey) {
        Animatable(if (enterFromWhite) 1f else 0f)
    }
    val scope = rememberCoroutineScope()
    val animatedAiBrush = rememberAnimatedAiBrush()
    val launchChatProgress = remember(drawerKey) { Animatable(0f) }
    val isLaunchingChat = remember(drawerKey) { mutableStateOf(false) }
    val initialCloseToken = remember(drawerKey) { closeRequestToken }
    val isClosingState = remember { mutableStateOf(false) }

    LaunchedEffect(drawerKey) {
        isClosingState.value = false
        isLaunchingChat.value = false
        launchChatProgress.snapTo(0f)
        if (enterFromWhite) {
            hasPlayedOpen = true
            drawerProgress.snapTo(1f)
            entryWhiteAlpha.snapTo(1f)
            entryWhiteAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 240, easing = DesignTokens.Motion.standardEasing),
            )
            onConsumedWhiteEntry()
        } else if (shouldAnimateEnter) {
            hasPlayedOpen = true
            drawerProgress.snapTo(0f)
            drawerProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = DesignTokens.Motion.drawerSlideMs,
                    easing = DesignTokens.Motion.standardEasing,
                ),
            )
        } else {
            drawerProgress.snapTo(1f)
        }
    }

    val closeWithAnimation: () -> Unit = {
        if (!isClosingState.value && !isLaunchingChat.value) {
            isClosingState.value = true
            scope.launch {
                drawerProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = DesignTokens.Motion.normalMs,
                        easing = DesignTokens.Motion.standardEasing,
                    ),
                )
                onCloseDrawer()
            }
        }
    }

    val launchToAiChat: () -> Unit = {
        if (!isClosingState.value && !isLaunchingChat.value) {
            isLaunchingChat.value = true
            scope.launch {
                launchChatProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 320,
                        easing = DesignTokens.Motion.standardEasing,
                    ),
                )
                onAiSearchPillClick()
            }
        }
    }

    LaunchedEffect(closeRequestToken) {
        if (closeRequestToken != initialCloseToken) {
            closeWithAnimation()
        }
    }

    BackHandler(enabled = !isClosingState.value) {
        closeWithAnimation()
    }

    PicaCherryBackdrop(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val companionStageDp = 216.dp
            val companionStagePx = with(density) { companionStageDp.toPx() }.coerceAtLeast(1f)
            val dismissThresholdPx = with(density) { 78.dp.toPx() }
            var dragOffsetPx by remember(drawerKey) { mutableFloatStateOf(0f) }
            val progress = (drawerProgress.value - (dragOffsetPx / companionStagePx)).coerceIn(0f, 1f)
            val swipeModifier = Modifier.pointerInput(drawerKey) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        if (!isClosingState.value && !isLaunchingChat.value) {
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                        }
                    },
                    onDragEnd = {
                        if (dragOffsetPx > dismissThresholdPx) {
                            val currentFrac = (drawerProgress.value - (dragOffsetPx / companionStagePx)).coerceIn(0f, 1f)
                            dragOffsetPx = 0f
                            scope.launch {
                                drawerProgress.snapTo(currentFrac)
                                closeWithAnimation()
                            }
                        } else {
                            dragOffsetPx = 0f
                        }
                    },
                    onDragCancel = { dragOffsetPx = 0f },
                )
            }
            val headerHeight = DesignTokens.ComponentSize.headerHeight
            val pillWidth = 108.dp
            val pillHeight = DesignTokens.ComponentSize.aiPillHeight
            val homeSearchLeft = DesignTokens.Spacing.s15 + DesignTokens.Spacing.s10
            val homeSearchWidth = (maxWidth - 114.dp).coerceAtLeast(pillWidth)
            val homeSearchTop = headerHeight + companionStageDp + DesignTokens.Spacing.s15
            val pillLeft = (maxWidth - pillWidth) / 2f
            val pillTop = (headerHeight - pillHeight) / 2f

            val morphX = lerp(homeSearchLeft, pillLeft, progress)
            val morphY = lerp(homeSearchTop, pillTop, progress)
            val morphWidth = lerp(homeSearchWidth, pillWidth, progress)
            val morphHeight = lerp(DesignTokens.ComponentSize.searchBoxHeight, pillHeight, progress)

            Column(modifier = Modifier.fillMaxSize()) {
                PicaTopHeaderBar(
                    showAiSearchPill = false,
                    showSettingsIcon = showSettingsIcon,
                    onAiSearchPillClick = {},
                    onSettingsClick = onSettingsClick,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset {
                                IntOffset(0, ((1f - progress) * companionStagePx).roundToInt())
                            },
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 12.dp),
                            shape = RoundedCornerShape(
                                topStart = DesignTokens.Radii.sheet,
                                topEnd = DesignTokens.Radii.sheet,
                            ),
                            color = sheetColor,
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = DesignTokens.Spacing.s15)
                                        .padding(horizontal = DesignTokens.Spacing.s15)
                                        .graphicsLayer {
                                            alpha = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                        },
                                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                    content = content,
                                )

                                // Swipe-down gesture strip across top curve + drawer header title row
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .align(Alignment.TopCenter)
                                        .then(swipeModifier),
                                )
                            }
                        }

                        // Centered downward chevron circle pill (tap OR swipe down to close)
                        PicaDrawerChevronPill(
                            rotationDegrees = 180f,
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .graphicsLayer {
                                    alpha = (progress * 1.4f).coerceIn(0f, 1f)
                                }
                                .then(swipeModifier)
                                .clickable(onClick = closeWithAnimation),
                        )
                    }
                }
            }

            if (showMorphingAiPill) {
                val chatMorph = launchChatProgress.value
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val overlayMaxHeight = (maxHeight - statusBarTop).coerceAtLeast(1.dp)
                val transitionVeilColor = if (PicaphotoTheme.isDarkTheme) {
                    DesignTokens.LightColors.pureBlack
                } else {
                    DesignTokens.picaWhite
                }
                val whiteFadeAlpha = maxOf(
                    ((chatMorph - 0.12f) / 0.88f).coerceIn(0f, 1f),
                    entryWhiteAlpha.value,
                )
                if (whiteFadeAlpha > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(transitionVeilColor.copy(alpha = whiteFadeAlpha)),
                    )
                }

                // Morphing overlay: travels from Home search box -> top-bar AI pill -> chat search field while fading to white
                val chatTargetY = (overlayMaxHeight - DesignTokens.Spacing.s10 - DesignTokens.ComponentSize.searchBoxHeight)
                    .coerceAtLeast(pillTop + 120.dp)
                val finalX = lerp(morphX, homeSearchLeft, chatMorph)
                val finalY = lerp(morphY, chatTargetY, chatMorph)
                val finalWidth = lerp(morphWidth, homeSearchWidth, chatMorph)
                val finalHeight = lerp(morphHeight, DesignTokens.ComponentSize.searchBoxHeight, chatMorph)
                val gradAlpha = ((progress * 1.1f) * (1f - chatMorph * 1.25f)).coerceIn(0f, 1f)
                val fieldBgAlpha = if (chatMorph > 0.01f) ((chatMorph - 0.20f) / 0.80f).coerceIn(0f, 1f) else 1f
                val pillContentAlpha = (((progress - 0.30f) / 0.70f) * (1f - chatMorph * 1.8f)).coerceIn(0f, 1f)
                val enterFieldContentAlpha = if (chatMorph > 0.01f) ((chatMorph - 0.32f) / 0.68f).coerceIn(0f, 1f) else 0f
                val searchAlpha = maxOf(
                    ((1f - progress * 2.1f) * (1f - chatMorph)).coerceIn(0f, 1f),
                    enterFieldContentAlpha,
                )

                // Unified Search+Mic morph: mic circle glides with the descending search field as one unit
                val unitT = (1f - progress).coerceIn(0f, 1f)
                val showUnitMic = chatMorph < 0.01f && unitT > 0.08f
                if (showUnitMic) {
                    val micSize = lerp(pillHeight, DesignTokens.ComponentSize.micButton, unitT)
                    val micX = lerp(
                        pillLeft + pillWidth - pillHeight,
                        homeSearchLeft + homeSearchWidth + DesignTokens.Spacing.s10,
                        unitT,
                    )
                    val micY = morphY + (morphHeight - micSize) / 2f
                    val micAlpha = ((unitT - 0.08f) / 0.42f).coerceIn(0f, 1f)
                    if (micAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .statusBarsPadding()
                                .offset(x = micX, y = micY)
                                .size(micSize)
                                .graphicsLayer { alpha = micAlpha }
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = AppIcons.Drawables.MicWhite),
                                contentDescription = null,
                                modifier = Modifier.size(
                                    width = lerp(10.dp, 18.dp, unitT),
                                    height = lerp(16.dp, DesignTokens.IconSize.mic, unitT),
                                ),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .statusBarsPadding()
                        .offset(x = finalX, y = finalY)
                        .size(width = finalWidth, height = finalHeight)
                        .clip(RoundedCornerShape(DesignTokens.Radii.searchBox))
                        .background(
                            if (chatMorph > 0.01f) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = fieldBgAlpha)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        )
                        .background(brush = animatedAiBrush, alpha = gradAlpha)
                        .clickable(enabled = !isLaunchingChat.value, onClick = launchToAiChat),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchAlpha > 0.01f) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = DesignTokens.Spacing.s10)
                                .graphicsLayer { alpha = searchAlpha },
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
                                text = stringResource(R.string.home_search_placeholder),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
}

@Composable
private fun darkLavenderOrWhite(): Color = if (PicaphotoTheme.isDarkTheme) {
    DesignTokens.picaLavender
} else {
    DesignTokens.picaWhite
}

@Composable
fun PicaTopHeaderBar(
    showAiSearchPill: Boolean,
    onAiSearchPillClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    showSettingsIcon: Boolean = true,
) {
    val animatedAiBrush = if (showAiSearchPill) rememberAnimatedAiBrush() else null
    val headerForeground = darkLavenderOrWhite()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(DesignTokens.ComponentSize.headerHeight)
            .padding(horizontal = DesignTokens.Spacing.s30),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium,
            color = headerForeground,
        )

        if (showAiSearchPill && animatedAiBrush != null) {
            Row(
                modifier = Modifier
                    .height(DesignTokens.ComponentSize.aiPillHeight)
                    .clip(RoundedCornerShape(DesignTokens.Radii.searchBox))
                    .background(animatedAiBrush)
                    .clickable(onClick = onAiSearchPillClick)
                    .padding(horizontal = DesignTokens.Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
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

        if (showSettingsIcon) {
            Image(
                painter = painterResource(id = AppIcons.Drawables.SettingsGear),
                contentDescription = stringResource(R.string.nav_settings),
                colorFilter = ColorFilter.tint(headerForeground),
                modifier = Modifier
                    .size(DesignTokens.IconSize.settings)
                    .clickable(onClick = onSettingsClick),
            )
        } else {
            Spacer(modifier = Modifier.size(DesignTokens.IconSize.settings))
        }
    }
}

@Composable
fun PicaBottomNavBar(
    selectedTab: PicaNavTab?,
    onSelectPhotos: () -> Unit,
    onSelectHome: () -> Unit,
    onSelectCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(
            thickness = DesignTokens.ComponentSize.borderThin,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(DesignTokens.ComponentSize.navBarHeight)
                .padding(horizontal = DesignTokens.Spacing.s15),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s30, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PicaNavBarItem(
                label = stringResource(R.string.nav_photos),
                iconRes = if (selectedTab == PicaNavTab.PHOTOS) {
                    AppIcons.Drawables.NavPhotosActive
                } else {
                    AppIcons.Drawables.NavPhotosInactive
                },
                selected = selectedTab == PicaNavTab.PHOTOS,
                onClick = onSelectPhotos,
            )
            PicaNavBarItem(
                label = stringResource(R.string.nav_home),
                iconRes = if (selectedTab == PicaNavTab.HOME) {
                    AppIcons.Drawables.NavHomeActive
                } else {
                    AppIcons.Drawables.NavHomeInactive
                },
                selected = selectedTab == PicaNavTab.HOME,
                onClick = onSelectHome,
            )
            PicaNavBarItem(
                label = stringResource(R.string.nav_camera),
                iconRes = if (selectedTab == PicaNavTab.CAMERA) {
                    AppIcons.Drawables.NavCameraActive
                } else {
                    AppIcons.Drawables.NavCamera
                },
                selected = selectedTab == PicaNavTab.CAMERA,
                onClick = onSelectCamera,
            )
        }
    }
}

@Composable
private fun PicaNavBarItem(
    label: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(DesignTokens.ComponentSize.navItemWidth)
            .height(DesignTokens.ComponentSize.navBarHeight)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = label,
            modifier = Modifier.size(DesignTokens.IconSize.lg),
        )
        if (selected) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.merge(
                    TextStyle(brush = PicaphotoTheme.extendedColors.buttonBrush),
                ),
            )
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PicaphotoTheme.extendedColors.mutedText,
            )
        }
    }
}

@Composable
fun PicaSpeechBubble(
    text: String,
    modifier: Modifier = Modifier,
) {
    val bubbleBg = if (PicaphotoTheme.isDarkTheme) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.background
    }
    val bubbleTextColor = if (PicaphotoTheme.isDarkTheme) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = AppIcons.Drawables.BubbleTail),
            contentDescription = null,
            colorFilter = ColorFilter.tint(bubbleBg),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-10).dp, y = (-12).dp)
                .size(width = 22.dp, height = 21.dp),
        )
        Surface(
            shape = RoundedCornerShape(DesignTokens.Radii.speech),
            color = bubbleBg,
            shadowElevation = DesignTokens.Elevation.bubble,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color = bubbleTextColor,
                modifier = Modifier.padding(
                    horizontal = DesignTokens.Spacing.lg,
                    vertical = DesignTokens.Spacing.s15,
                ),
            )
        }
    }
}

@Composable
fun PicaSearchInputRow(
    query: String,
    isListening: Boolean,
    micEnabled: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onPressMic: () -> Unit,
    onReleaseMic: () -> Unit,
    onFieldFocusedOrTapped: (() -> Unit)? = null,
    isChatMode: Boolean = false,
    onMicBoundsChanged: (Rect) -> Unit = {},
    onSearchFieldBoundsChanged: (Rect) -> Unit = {},
    hideSearchField: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val micCd = stringResource(R.string.search_mic_cd)
    val sendCd = stringResource(R.string.action_send)
    val placeholder = stringResource(R.string.home_search_placeholder)
    val showSendAction = isChatMode && query.isNotBlank()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(DesignTokens.ComponentSize.searchBoxHeight)
                .onGloballyPositioned { onSearchFieldBoundsChanged(it.boundsInRoot()) }
                .graphicsLayer { alpha = if (hideSearchField) 0f else 1f }
                .clip(RoundedCornerShape(DesignTokens.Radii.searchBox))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = DesignTokens.Spacing.s10),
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

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        enabled = onFieldFocusedOrTapped == null,
                        readOnly = onFieldFocusedOrTapped != null,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            imeAction = if (isChatMode) ImeAction.Send else ImeAction.Search,
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = { onSubmit() },
                            onSearch = { onSubmit() },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(DesignTokens.IconSize.md),
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = stringResource(R.string.search_clear_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(DesignTokens.IconSize.sm),
                        )
                    }
                }
            }

            if (onFieldFocusedOrTapped != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClick = onFieldFocusedOrTapped),
                )
            }
        }

        val micBg = when {
            showSendAction -> MaterialTheme.colorScheme.primary
            micEnabled -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceVariant
        }

        Box(
            modifier = Modifier
                .size(DesignTokens.ComponentSize.micButton)
                .onGloballyPositioned { onMicBoundsChanged(it.boundsInRoot()) }
                .clip(CircleShape)
                .background(micBg)
                .semantics { contentDescription = if (showSendAction) sendCd else micCd }
                .then(
                    if (showSendAction) {
                        Modifier.clickable(onClick = onSubmit)
                    } else {
                        Modifier.pointerInput(micEnabled) {
                            if (micEnabled) {
                                detectTapGestures(
                                    onPress = {
                                        val pressStartMs = System.currentTimeMillis()
                                        onPressMic()
                                        val released = tryAwaitRelease()
                                        val heldMs = System.currentTimeMillis() - pressStartMs
                                        // Short tap opens VoiceSearch and stays listening; hold >= 350ms acts as push-to-talk
                                        if (released && heldMs >= 350L) {
                                            onReleaseMic()
                                        }
                                    },
                                )
                            }
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = showSendAction,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                label = "mic_or_send_icon",
            ) { isSend ->
                if (isSend) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = DesignTokens.picaWhite,
                        modifier = Modifier.size(22.dp),
                    )
                } else if (micEnabled) {
                    Image(
                        painter = painterResource(id = AppIcons.Drawables.MicWhite),
                        contentDescription = null,
                        modifier = Modifier.size(width = 18.dp, height = DesignTokens.IconSize.mic),
                    )
                } else {
                    Icon(
                        imageVector = AppIcons.MicOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(DesignTokens.IconSize.md),
                    )
                }
            }
        }
    }
}

@Composable
fun PicaChatAvatar(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(DesignTokens.ComponentSize.chatAvatar)
            .clip(CircleShape)
            .background(PicaphotoTheme.extendedColors.avatarBg),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Image(
            painter = painterResource(id = AppIcons.Drawables.PicaEyesClosed),
            contentDescription = stringResource(R.string.companion_avatar_cd),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SquarePhotoTile(
    photo: PhotoResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    overlayText: String? = null,
    onLongClick: (() -> Unit)? = null,
    selectionMode: Boolean = false,
    selected: Boolean = false,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(DesignTokens.Radii.sm))
            .background(placeholderColor)
            .then(
                if (selected) {
                    Modifier.border(
                        width = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(DesignTokens.Radii.sm),
                    )
                } else {
                    Modifier
                },
            )
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (photo.uri.isNotBlank()) {
            if (photo.isVideo) {
                VideoThumbnailImage(
                    videoUri = photo.uri,
                    contentDescription = photo.city ?: stringResource(R.string.viewer_title),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AsyncImage(
                    model = photo.uri,
                    contentDescription = photo.city ?: stringResource(R.string.viewer_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        val tileForeground = darkLavenderOrWhite()
        if (!selectionMode && photo.isVideo) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(DesignTokens.PillShape)
                    .background(DesignTokens.LightColors.pureBlack.copy(alpha = 0.65f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = tileForeground,
                    modifier = Modifier.size(12.dp),
                )
                if (photo.durationMillis > 0L) {
                    Text(
                        text = formatVideoDuration(photo.durationMillis),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = tileForeground,
                    )
                }
            }
        } else if (!selectionMode && photo.mimeType.equals("image/gif", ignoreCase = true)) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(DesignTokens.PillShape)
                    .background(DesignTokens.LightColors.pureBlack.copy(alpha = 0.65f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "GIF",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = tileForeground,
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            )
        }
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.38f),
                    )
                    .border(
                        width = 1.5.dp,
                        color = tileForeground,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        if (overlayText != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = overlayText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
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
        if (body.isNotBlank()) {
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.xs))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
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

/**
 * Figma gradient capsule switch shared across Settings and Indexing screens.
 */
@Composable
fun PicaGradientSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = tween(durationMillis = DesignTokens.Motion.fastMs),
        label = "pica_switch_thumb",
    )
    Box(
        modifier = modifier
            .size(width = 47.dp, height = 25.dp)
            .clip(CircleShape)
            .then(
                if (checked) {
                    Modifier.background(PicaphotoTheme.extendedColors.buttonBrush)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                },
            )
            .then(
                if (enabled) {
                    Modifier.clickable { onCheckedChange(!checked) }
                } else {
                    Modifier
                },
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(19.dp)
                .clip(CircleShape)
                .background(darkLavenderOrWhite()),
        )
    }
}

/**
 * Shared circular drawer/chat toggle chevron pill and Photo Viewer prev/next pill.
 * Light mode uses picaWhite (#FBF9FE) background with dark stroke (#1A0F30);
 * dark mode uses borderless DarkColors.background (#161024) with lavender (#D2AFFF) stroke.
 */
@Composable
fun PicaDrawerChevronPill(
    rotationDegrees: Float,
    contentDescription: String,
    modifier: Modifier = Modifier,
    pillSize: Dp = DesignTokens.IconSize.chevronPill,
) {
    val isDark = PicaphotoTheme.isDarkTheme
    val pillColor = if (isDark) {
        DesignTokens.DarkColors.background
    } else {
        DesignTokens.picaWhite
    }
    val chevronStrokeColor = if (isDark) {
        DesignTokens.picaLavender
    } else {
        DesignTokens.LightColors.onBackground
    }
    Surface(
        shape = CircleShape,
        color = pillColor,
        shadowElevation = DesignTokens.Elevation.low,
        modifier = modifier
            .size(pillSize)
            .clip(CircleShape),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .rotate(rotationDegrees)
                .semantics { this.contentDescription = contentDescription },
        ) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(w * 0.28f, h * 0.60f)
                lineTo(w * 0.50f, h * 0.40f)
                lineTo(w * 0.72f, h * 0.60f)
            }
            drawPath(
                path = path,
                color = chevronStrokeColor,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

/**
 * Rounded lavender card container shared across Settings, Indexing, and Permissions drawers.
 */
@Composable
fun PicaDrawerSectionSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DesignTokens.Radii.md),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DesignTokens.Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
            content = content,
        )
    }
}

/**
 * Cohesive pill button matching PicaPhoto's Figma primary/tonal/destructive actions.
 */
@Composable
fun PicaPillActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    isDestructive: Boolean = false,
    useGradient: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val bgModifier = when {
        isPrimary && !isDestructive && useGradient -> Modifier.background(PicaphotoTheme.extendedColors.buttonBrush)
        isPrimary && !isDestructive -> Modifier.background(MaterialTheme.colorScheme.primary)
        isDestructive -> Modifier.background(MaterialTheme.colorScheme.errorContainer)
        else -> Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(DesignTokens.Radii.searchBox),
            )
    }
    val contentColor = when {
        isPrimary && !isDestructive && useGradient -> DesignTokens.picaWhite
        isPrimary && !isDestructive -> MaterialTheme.colorScheme.onPrimary
        isDestructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(DesignTokens.Radii.searchBox))
            .then(bgModifier)
            .clickable(onClick = onClick)
            .padding(horizontal = DesignTokens.Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.xs, Alignment.CenterHorizontally),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(DesignTokens.IconSize.sm),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Shared animated modal overlay for Sort (Date newer/older, Name A-Z, Descending/Ascending),
 * Filter (Place, Date, Named People), and View Mode (2 / 3 / 4 columns), with an explicit X button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PicaPhotoOrganizerOverlay(
    activeMode: OrganizerPanelMode?,
    onModeChange: (OrganizerPanelMode) -> Unit,
    onDismiss: () -> Unit,
    sortField: PhotoSortField,
    onSortFieldChange: (PhotoSortField) -> Unit,
    sortDirection: PhotoSortDirection,
    onSortDirectionChange: (PhotoSortDirection) -> Unit,
    hasMediaLocation: Boolean,
    onlyWithPlace: Boolean,
    onToggleOnlyWithPlace: () -> Unit,
    selectedPlace: String?,
    availablePlaces: List<String>,
    onSelectPlace: (String?) -> Unit,
    dateFilter: PhotoDateFilter,
    selectedYear: Int?,
    availableYears: List<Int>,
    onSelectDateFilter: (PhotoDateFilter, Int?) -> Unit,
    onlyWithNamedPeople: Boolean,
    selectedPersonName: String?,
    availablePeopleNames: List<String>,
    onToggleOnlyWithNamedPeople: () -> Unit,
    onSelectPersonName: (String?) -> Unit,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    gridColumns: Int,
    onSelectGridColumns: (Int) -> Unit,
    showNameSortOption: Boolean = true,
    showAdvancedFilters: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val visible = activeMode != null
    var lastMode by remember { mutableStateOf(OrganizerPanelMode.SORT) }
    if (activeMode != null) {
        lastMode = activeMode
    }

    BackHandler(enabled = visible) {
        onDismiss()
    }

    val panelBg = MaterialTheme.colorScheme.surfaceContainerLow

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220, easing = DesignTokens.Motion.standardEasing)),
            exit = fadeOut(tween(180, easing = DesignTokens.Motion.standardEasing)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DesignTokens.LightColors.pureBlack.copy(alpha = 0.42f))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                initialOffsetY = { it / 6 },
                animationSpec = tween(260, easing = DesignTokens.Motion.standardEasing),
            ) + scaleIn(
                initialScale = 0.94f,
                animationSpec = tween(260, easing = DesignTokens.Motion.standardEasing),
            ) + fadeIn(tween(220)),
            exit = slideOutVertically(
                targetOffsetY = { it / 8 },
                animationSpec = tween(200, easing = DesignTokens.Motion.standardEasing),
            ) + scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(200, easing = DesignTokens.Motion.standardEasing),
            ) + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = DesignTokens.Spacing.lg, vertical = DesignTokens.Spacing.lg),
        ) {
            val density = LocalDensity.current
            val organizerDismissThresholdPx = with(density) { 72.dp.toPx() }
            var organizerDragOffsetPx by remember(visible) { mutableFloatStateOf(0f) }

            Surface(
                shape = RoundedCornerShape(DesignTokens.Radii.sheet),
                color = panelBg,
                shadowElevation = DesignTokens.Elevation.high,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .graphicsLayer { translationY = organizerDragOffsetPx }
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = DesignTokens.Spacing.s20,
                            end = DesignTokens.Spacing.s20,
                            top = DesignTokens.Spacing.sm,
                            bottom = DesignTokens.Spacing.s20,
                        ),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                ) {
                    // Swipe-down grab bar + segmented Sort / Filter / View pill switcher + X close button
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(visible) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { _, dragAmount ->
                                        organizerDragOffsetPx = (organizerDragOffsetPx + dragAmount).coerceAtLeast(0f)
                                    },
                                    onDragEnd = {
                                        if (organizerDragOffsetPx > organizerDismissThresholdPx) {
                                            onDismiss()
                                        }
                                        organizerDragOffsetPx = 0f
                                    },
                                    onDragCancel = { organizerDragOffsetPx = 0f },
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                        ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(DesignTokens.Radii.cta))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val tabs = listOf(
                                OrganizerPanelMode.SORT to stringResource(R.string.organizer_tab_sort),
                                OrganizerPanelMode.FILTER to stringResource(R.string.organizer_tab_filter),
                                OrganizerPanelMode.VIEW to stringResource(R.string.organizer_tab_view),
                            )
                            for ((mode, label) in tabs) {
                                val selected = lastMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(DesignTokens.Radii.cta))
                                        .then(
                                            if (selected) {
                                                Modifier.background(PicaphotoTheme.extendedColors.buttonBrush)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { onModeChange(mode) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            DesignTokens.picaWhite
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(DesignTokens.IconSize.sm),
                            )
                        }
                    }
                    }

                    AnimatedContent(
                        targetState = lastMode,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                        },
                        label = "organizer_tab_content",
                    ) { mode ->
                        when (mode) {
                            OrganizerPanelMode.SORT -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                                ) {
                                    if (showNameSortOption) {
                                        Text(
                                            text = stringResource(R.string.organizer_sort_by),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                        ) {
                                            OrganizerOptionChip(
                                                label = stringResource(R.string.organizer_sort_date),
                                                selected = sortField == PhotoSortField.DATE,
                                                onClick = { onSortFieldChange(PhotoSortField.DATE) },
                                                modifier = Modifier.weight(1f),
                                            )
                                            OrganizerOptionChip(
                                                label = stringResource(R.string.organizer_sort_name),
                                                selected = sortField == PhotoSortField.NAME,
                                                onClick = { onSortFieldChange(PhotoSortField.NAME) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    Text(
                                        text = stringResource(R.string.organizer_sort_order),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                    ) {
                                        val descLabel = if (sortField == PhotoSortField.DATE) {
                                            stringResource(R.string.photos_sort_newest)
                                        } else {
                                            stringResource(R.string.organizer_order_descending)
                                        }
                                        val ascLabel = if (sortField == PhotoSortField.DATE) {
                                            stringResource(R.string.photos_sort_oldest)
                                        } else {
                                            stringResource(R.string.organizer_order_ascending)
                                        }
                                        OrganizerOptionChip(
                                            label = descLabel,
                                            selected = sortDirection == PhotoSortDirection.DESCENDING,
                                            onClick = { onSortDirectionChange(PhotoSortDirection.DESCENDING) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        OrganizerOptionChip(
                                            label = ascLabel,
                                            selected = sortDirection == PhotoSortDirection.ASCENDING,
                                            onClick = { onSortDirectionChange(PhotoSortDirection.ASCENDING) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            OrganizerPanelMode.FILTER -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                                ) {
                                    Text(
                                        text = stringResource(R.string.organizer_filter_place),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    if (!hasMediaLocation) {
                                        StatusBanner(
                                            icon = AppIcons.LocationOff,
                                            text = stringResource(R.string.search_location_disabled_banner),
                                        )
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                                        ) {
                                            OrganizerOptionChip(
                                                label = stringResource(R.string.organizer_filter_any),
                                                selected = !onlyWithPlace && selectedPlace == null,
                                                onClick = { onSelectPlace(null) },
                                            )
                                            OrganizerOptionChip(
                                                label = stringResource(R.string.organizer_filter_has_place),
                                                selected = onlyWithPlace && selectedPlace == null,
                                                onClick = onToggleOnlyWithPlace,
                                            )
                                            if (showAdvancedFilters) {
                                                for (place in availablePlaces.take(12)) {
                                                    OrganizerOptionChip(
                                                        label = place,
                                                        selected = selectedPlace.equals(place, ignoreCase = true),
                                                        onClick = { onSelectPlace(place) },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (showAdvancedFilters) {
                                        Text(
                                            text = stringResource(R.string.organizer_filter_date),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                                        ) {
                                            OrganizerOptionChip(
                                                label = stringResource(R.string.organizer_filter_any),
                                                selected = dateFilter == PhotoDateFilter.ALL,
                                                onClick = { onSelectDateFilter(PhotoDateFilter.ALL, null) },
                                            )
                                            OrganizerOptionChip(
                                                label = stringResource(R.string.organizer_filter_last_7_days),
                                                selected = dateFilter == PhotoDateFilter.LAST_7_DAYS,
                                                onClick = { onSelectDateFilter(PhotoDateFilter.LAST_7_DAYS, null) },
                                            )
                                            OrganizerOptionChip(
                                                label = stringResource(R.string.organizer_filter_last_30_days),
                                                selected = dateFilter == PhotoDateFilter.LAST_30_DAYS,
                                                onClick = { onSelectDateFilter(PhotoDateFilter.LAST_30_DAYS, null) },
                                            )
                                            for (yr in availableYears.take(8)) {
                                                OrganizerOptionChip(
                                                    label = yr.toString(),
                                                    selected = dateFilter == PhotoDateFilter.YEAR && selectedYear == yr,
                                                    onClick = { onSelectDateFilter(PhotoDateFilter.YEAR, yr) },
                                                )
                                            }
                                        }

                                        Text(
                                            text = stringResource(R.string.organizer_filter_people),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        if (availablePeopleNames.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.organizer_filter_no_named_people),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        } else {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                                                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
                                            ) {
                                                OrganizerOptionChip(
                                                    label = stringResource(R.string.organizer_filter_any),
                                                    selected = !onlyWithNamedPeople && selectedPersonName == null,
                                                    onClick = { onSelectPersonName(null) },
                                                )
                                                OrganizerOptionChip(
                                                    label = stringResource(R.string.organizer_filter_any_named_person),
                                                    selected = onlyWithNamedPeople && selectedPersonName == null,
                                                    onClick = onToggleOnlyWithNamedPeople,
                                                )
                                                for (person in availablePeopleNames.take(16)) {
                                                    OrganizerOptionChip(
                                                        label = person,
                                                        selected = selectedPersonName.equals(person, ignoreCase = true),
                                                        onClick = { onSelectPersonName(person) },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (hasActiveFilters) {
                                        PicaPillActionButton(
                                            text = stringResource(R.string.organizer_filter_clear_all),
                                            isPrimary = false,
                                            onClick = onClearFilters,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }

                            OrganizerPanelMode.VIEW -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.md),
                                ) {
                                    Text(
                                        text = stringResource(R.string.organizer_view_columns_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s10),
                                    ) {
                                        for (cols in listOf(2, 3, 4)) {
                                            OrganizerGridModeCard(
                                                columns = cols,
                                                selected = gridColumns == cols,
                                                onClick = { onSelectGridColumns(cols) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganizerOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgModifier = if (selected) {
        Modifier.background(MaterialTheme.colorScheme.primaryContainer)
    } else {
        Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
    }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(DesignTokens.Radii.md))
            .then(bgModifier)
            .border(
                width = 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(DesignTokens.Radii.md),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = DesignTokens.Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OrganizerGridModeCard(
    columns: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cellColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DesignTokens.Radii.md))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            )
            .border(
                width = 1.5.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(DesignTokens.Radii.md),
            )
            .clickable(onClick = onClick)
            .padding(vertical = DesignTokens.Spacing.md, horizontal = DesignTokens.Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.sm),
    ) {
        // Mini column grid icon (2x2, 3x3, or 4x4)
        Column(
            modifier = Modifier.size(34.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            repeat(columns) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    repeat(columns) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(2.dp))
                                .background(cellColor),
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.organizer_view_cols_format, columns),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

private object VideoThumbnailCache {
    val lru = object : LruCache<String, ImageBitmap>(80) {}
}

@Composable
private fun VideoThumbnailImage(
    videoUri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(
        initialValue = VideoThumbnailCache.lru.get(videoUri),
        key1 = videoUri,
    ) {
        val cached = VideoThumbnailCache.lru.get(videoUri)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val parsed = Uri.parse(videoUri)
                val bmp: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching {
                        context.contentResolver.loadThumbnail(parsed, Size(384, 384), null)
                    }.getOrNull()
                } else {
                    null
                } ?: run {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, parsed)
                        retriever.getFrameAtTime(0L)
                    } finally {
                        retriever.release()
                    }
                }
                bmp?.asImageBitmap()
            }.getOrNull()
        }
        if (decoded != null) {
            VideoThumbnailCache.lru.put(videoUri, decoded)
        }
        value = decoded
    }

    val bmp = thumbnail
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

private fun formatVideoDuration(durationMillis: Long): String {
    val totalSec = (durationMillis / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val hours = mins / 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, mins % 60L, secs)
    } else {
        "%d:%02d".format(mins, secs)
    }
}
