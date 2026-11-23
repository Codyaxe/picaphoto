package com.picaphoto.ui.navigation

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import com.picaphoto.ui.design.DesignTokens
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.picaphoto.AppContainer
import com.picaphoto.R
import com.picaphoto.ui.components.PicaBottomNavBar
import com.picaphoto.ui.components.PicaNavTab
import com.picaphoto.ui.screens.CameraScreen
import com.picaphoto.ui.screens.IndexingScreen
import com.picaphoto.ui.screens.OnboardingScreen
import com.picaphoto.ui.screens.PeopleScreen
import com.picaphoto.ui.screens.PermissionsDrawerScreen
import com.picaphoto.ui.screens.PhotoViewerScreen
import com.picaphoto.ui.screens.PhotosScreen
import com.picaphoto.ui.screens.SearchScreen
import com.picaphoto.ui.screens.SettingsScreen
import com.picaphoto.ui.viewmodel.AppViewModelFactory
import com.picaphoto.ui.viewmodel.IndexingViewModel
import com.picaphoto.ui.viewmodel.PeopleViewModel
import com.picaphoto.ui.viewmodel.PermissionChecker
import com.picaphoto.ui.viewmodel.PhotoCategoryFilter
import com.picaphoto.ui.viewmodel.PhotoViewerViewModel
import com.picaphoto.ui.viewmodel.PhotoViewerViewModelFactory
import com.picaphoto.ui.viewmodel.PhotosViewModel
import com.picaphoto.ui.viewmodel.SearchViewModel
import com.picaphoto.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

object Routes {
    const val ONBOARDING = "onboarding"
    const val SEARCH = "search"
    const val PHOTOS = "photos"
    const val CAMERA = "camera"
    const val INDEXING = "indexing"
    const val PEOPLE = "people"
    const val SETTINGS = "settings"
    const val PERMISSIONS = "permissions"
    const val VIEWER = "viewer/{photoId}"

    fun viewer(photoId: Long): String = "viewer/$photoId"
}

@Composable
fun PicaphotoApp(
    container: AppContainer,
    initialOnboardingCompleted: Boolean,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val factory = remember(container) { AppViewModelFactory(container) }

    val startRoute = if (initialOnboardingCompleted) Routes.SEARCH else Routes.ONBOARDING
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val searchViewModel: SearchViewModel = viewModel(factory = factory)
    val photosViewModel: PhotosViewModel = viewModel(factory = factory)
    val indexingViewModel: IndexingViewModel = viewModel(factory = factory)
    val peopleViewModel: PeopleViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

    val searchUiState by searchViewModel.state.collectAsStateWithLifecycle()

    val showBottomBar = currentRoute in setOf(Routes.SEARCH, Routes.PHOTOS, Routes.PEOPLE, Routes.CAMERA) &&
        !searchUiState.isListening
    val selectedTab: PicaNavTab? = when (currentRoute) {
        Routes.PHOTOS -> PicaNavTab.PHOTOS
        Routes.PEOPLE -> null
        Routes.CAMERA -> PicaNavTab.CAMERA
        Routes.SEARCH -> if (searchUiState.isViewingAllResults) null else PicaNavTab.HOME
        else -> null
    }

    var permissionSnapshot by remember { mutableStateOf(PermissionChecker.readSnapshot(context)) }
    var drawerCloseRequestToken by remember { mutableIntStateOf(0) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permissionSnapshot = PermissionChecker.readSnapshot(context)
        searchViewModel.refreshPermissions()
        photosViewModel.refreshPermissions()
    }

    LaunchedEffect(initialOnboardingCompleted, permissionSnapshot.canReadPhotos) {
        if (initialOnboardingCompleted && permissionSnapshot.canReadPhotos) {
            val settings = container.settingsStore.current()
            if (!settings.indexingPaused) {
                container.indexingScheduler.schedulePeriodic(settings.chargingOnlyIndexing)
                container.indexingScheduler.triggerImmediateScan(
                    chargingOnly = false,
                    ignorePause = false,
                    replaceExisting = false,
                )
            }
        }
    }

    val photosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permissionSnapshot = PermissionChecker.readSnapshot(context)
        searchViewModel.refreshPermissions()
        photosViewModel.refreshPermissions()
    }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        permissionSnapshot = PermissionChecker.readSnapshot(context)
        searchViewModel.refreshPermissions()
        photosViewModel.refreshPermissions()
    }

    fun navigateHome(resetToDashboard: Boolean = true) {
        if (resetToDashboard) {
            if (searchUiState.isViewingAllResults) {
                searchViewModel.closeSeeAllResults()
            }
            if (searchUiState.isChatMode) {
                searchViewModel.exitChatMode()
            }
        }
        val popped = navController.popBackStack(Routes.SEARCH, inclusive = false)
        if (!popped) {
            navController.navigate(Routes.SEARCH) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun navigateTopTab(route: String) {
        if (route == Routes.SEARCH) {
            navigateHome(resetToDashboard = true)
            return
        }
        navController.navigate(route) {
            popUpTo(Routes.SEARCH) {
                inclusive = false
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun launchSystemCamera() {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        val launched = runCatching {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!launched) {
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.camera_unavailable_notice))
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                PicaBottomNavBar(
                    selectedTab = selectedTab,
                    onSelectPhotos = {
                        photosViewModel.setCategory(PhotoCategoryFilter.ALL)
                        navigateTopTab(Routes.PHOTOS)
                    },
                    onSelectHome = {
                        if (currentRoute == Routes.PHOTOS || currentRoute == Routes.PEOPLE) {
                            drawerCloseRequestToken++
                        } else {
                            if (searchUiState.isViewingAllResults) {
                                searchViewModel.closeSeeAllResults()
                            }
                            navigateTopTab(Routes.SEARCH)
                        }
                    },
                    onSelectCamera = { navigateTopTab(Routes.CAMERA) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            composable(Routes.ONBOARDING) {
                val completeOnboarding: () -> Unit = {
                    scope.launch {
                        container.settingsStore.setOnboardingCompleted(true)
                        if (permissionSnapshot.canReadPhotos) {
                            val settings = container.settingsStore.current()
                            container.indexingScheduler.schedulePeriodic(settings.chargingOnlyIndexing)
                            container.indexingScheduler.triggerImmediateScan(
                                chargingOnly = false,
                                ignorePause = false,
                                replaceExisting = false,
                            )
                        }
                        navController.navigate(Routes.SEARCH) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                }
                OnboardingScreen(
                    permissions = permissionSnapshot,
                    companionSkin = container.companionSkin,
                    onRequestPhotos = {
                        photosLauncher.launch(PermissionChecker.photoPermissionsToRequest())
                    },
                    onRequestLocation = {
                        singlePermissionLauncher.launch(Manifest.permission.ACCESS_MEDIA_LOCATION)
                    },
                    onRequestMic = {
                        singlePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onSkipOptional = completeOnboarding,
                    onContinue = completeOnboarding,
                )
            }

            composable(
                route = Routes.SEARCH,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = {
                    if (searchUiState.isChatMode && searchUiState.chatEntryFromAiPill) {
                        scaleIn(
                            initialScale = 0.84f,
                            transformOrigin = TransformOrigin(0.5f, 0.05f),
                            animationSpec = tween(
                                durationMillis = DesignTokens.Motion.drawerSlideMs,
                                easing = DesignTokens.Motion.standardEasing,
                            ),
                        ) + slideInVertically(
                            initialOffsetY = { -it / 6 },
                            animationSpec = tween(
                                durationMillis = DesignTokens.Motion.drawerSlideMs,
                                easing = DesignTokens.Motion.standardEasing,
                            ),
                        ) + fadeIn(tween(DesignTokens.Motion.normalMs))
                    } else {
                        EnterTransition.None
                    }
                },
                popExitTransition = { ExitTransition.None },
            ) {
                SearchScreen(
                    state = searchUiState,
                    companionSkin = container.companionSkin,
                    onQueryChange = searchViewModel::onQueryChanged,
                    onSubmitSearch = { searchViewModel.submitSearch() },
                    onClearQuery = searchViewModel::onClearQuery,
                    onOpenChatMode = { searchViewModel.openChatMode(fromAiPill = false) },
                    onExitChatMode = searchViewModel::exitChatMode,
                    onToggleChatExpanded = searchViewModel::toggleChatExpanded,
                    onOpenSeeAllResults = searchViewModel::openSeeAllResults,
                    onCloseSeeAllResults = searchViewModel::closeSeeAllResults,
                    onCycleResultSort = searchViewModel::cycleResultSort,
                    onToggleResultPlaceFilter = searchViewModel::toggleResultPlaceFilter,
                    onCycleResultGridColumns = searchViewModel::cycleResultGridColumns,
                    onStartPushToTalk = searchViewModel::startPushToTalk,
                    onStopPushToTalk = searchViewModel::stopPushToTalk,
                    onCancelPushToTalk = searchViewModel::cancelPushToTalk,
                    onEditTranscript = searchViewModel::onEditTranscript,
                    onDismissTranscript = searchViewModel::onDismissTranscript,
                    onPhotoClick = { photoId ->
                        navController.navigate(Routes.viewer(photoId))
                    },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenPeople = { navController.navigate(Routes.PEOPLE) },
                    onOpenPhotosCategory = { category ->
                        photosViewModel.setCategory(category)
                        navigateTopTab(Routes.PHOTOS)
                    },
                    onOpenRecentSeeAll = {
                        photosViewModel.setCategory(PhotoCategoryFilter.ALL)
                        navigateTopTab(Routes.PHOTOS)
                    },
                    onRecycleBinClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.utility_recycle_notice),
                            )
                        }
                    },
                    onVaultClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.utility_vault_notice),
                            )
                        }
                    },
                )
            }

            composable(
                route = Routes.PHOTOS,
                enterTransition = { EnterTransition.None },
                exitTransition = {
                    if (searchUiState.isChatMode && searchUiState.chatEntryFromAiPill) {
                        scaleOut(
                            targetScale = 0.94f,
                            transformOrigin = TransformOrigin(0.5f, 0.05f),
                            animationSpec = tween(DesignTokens.Motion.normalMs),
                        ) + fadeOut(tween(DesignTokens.Motion.normalMs))
                    } else {
                        ExitTransition.None
                    }
                },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = {
                    if (searchUiState.isChatMode && searchUiState.chatEntryFromAiPill) {
                        scaleOut(
                            targetScale = 0.94f,
                            transformOrigin = TransformOrigin(0.5f, 0.05f),
                            animationSpec = tween(DesignTokens.Motion.normalMs),
                        ) + fadeOut(tween(DesignTokens.Motion.normalMs))
                    } else {
                        ExitTransition.None
                    }
                },
            ) {
                val photosState by photosViewModel.state.collectAsStateWithLifecycle()
                PhotosScreen(
                    state = photosState,
                    onAiSearchPillClick = {
                        searchViewModel.openChatMode(fromAiPill = true)
                        navigateHome(resetToDashboard = false)
                    },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                    onTogglePlaceFilter = photosViewModel::togglePlaceFilter,
                    onToggleSortOrder = photosViewModel::toggleSortOrder,
                    onCycleGridColumns = photosViewModel::cycleGridColumns,
                    onSelectAlbum = photosViewModel::selectAlbum,
                    onPhotoClick = { photoId ->
                        navController.navigate(Routes.viewer(photoId))
                    },
                    onBack = { navigateHome() },
                    closeRequestToken = drawerCloseRequestToken,
                )
            }

            composable(Routes.CAMERA) {
                CameraScreen(
                    lastPhoto = searchUiState.recentPhotos.firstOrNull(),
                    onCaptureClick = { launchSystemCamera() },
                    onLastPhotoClick = { photoId ->
                        navController.navigate(Routes.viewer(photoId))
                    },
                    onBack = { navigateTopTab(Routes.SEARCH) },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                    onSelectPhotos = {
                        photosViewModel.setCategory(PhotoCategoryFilter.ALL)
                        navigateTopTab(Routes.PHOTOS)
                    },
                    onSelectHome = { navigateTopTab(Routes.SEARCH) },
                )
            }

            composable(
                route = Routes.INDEXING,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                val uiState by indexingViewModel.state.collectAsStateWithLifecycle()
                IndexingScreen(
                    state = uiState,
                    onTogglePause = indexingViewModel::togglePause,
                    onScanNow = indexingViewModel::scanNow,
                    onChargingOnlyChanged = indexingViewModel::setChargingOnly,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.PEOPLE,
                enterTransition = { EnterTransition.None },
                exitTransition = {
                    if (searchUiState.isChatMode && searchUiState.chatEntryFromAiPill) {
                        scaleOut(
                            targetScale = 0.94f,
                            transformOrigin = TransformOrigin(0.5f, 0.05f),
                            animationSpec = tween(DesignTokens.Motion.normalMs),
                        ) + fadeOut(tween(DesignTokens.Motion.normalMs))
                    } else {
                        ExitTransition.None
                    }
                },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = {
                    if (searchUiState.isChatMode && searchUiState.chatEntryFromAiPill) {
                        scaleOut(
                            targetScale = 0.94f,
                            transformOrigin = TransformOrigin(0.5f, 0.05f),
                            animationSpec = tween(DesignTokens.Motion.normalMs),
                        ) + fadeOut(tween(DesignTokens.Motion.normalMs))
                    } else {
                        ExitTransition.None
                    }
                },
            ) {
                val uiState by peopleViewModel.state.collectAsStateWithLifecycle()
                PeopleScreen(
                    state = uiState,
                    onRenameGroup = peopleViewModel::renameGroup,
                    onMergeGroups = peopleViewModel::mergeGroups,
                    onOpenSplit = peopleViewModel::openSplitDialog,
                    onDismissSplit = peopleViewModel::dismissSplitDialog,
                    onSplitFaceOut = peopleViewModel::splitFaceOut,
                    onDeleteAllFaceData = peopleViewModel::deleteAllFaceData,
                    onAiSearchPillClick = {
                        searchViewModel.openChatMode(fromAiPill = true)
                        navigateHome(resetToDashboard = false)
                    },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                    onBack = { navController.popBackStack() },
                    closeRequestToken = drawerCloseRequestToken,
                )
            }

            composable(
                route = Routes.SETTINGS,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                val uiState by settingsViewModel.state.collectAsStateWithLifecycle()
                SettingsScreen(
                    state = uiState,
                    onChargingOnlyChanged = settingsViewModel::setChargingOnly,
                    onCompanionVoiceChanged = settingsViewModel::setCompanionVoiceEnabled,
                    onReindexClick = settingsViewModel::triggerReindex,
                    onDeleteAllData = settingsViewModel::deleteAllLocalData,
                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                    onOpenIndexing = { navController.navigate(Routes.INDEXING) },
                    onToggleDebugPanel = settingsViewModel::toggleDebugPanel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.PERMISSIONS,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                PermissionsDrawerScreen(
                    permissions = permissionSnapshot,
                    onRequestPhotos = {
                        photosLauncher.launch(PermissionChecker.photoPermissionsToRequest())
                    },
                    onRequestLocation = {
                        singlePermissionLauncher.launch(Manifest.permission.ACCESS_MEDIA_LOCATION)
                    },
                    onRequestMic = {
                        singlePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.VIEWER,
                arguments = listOf(navArgument("photoId") { type = NavType.LongType }),
            ) { entry ->
                val photoId = entry.arguments?.getLong("photoId") ?: -1L
                val viewerVm: PhotoViewerViewModel = viewModel(
                    key = "viewer_$photoId",
                    factory = PhotoViewerViewModelFactory(photoId, container),
                )
                val detail by viewerVm.detail.collectAsStateWithLifecycle()
                val hasLoc by viewerVm.hasLocationPermission.collectAsStateWithLifecycle()
                val prevId by viewerVm.prevPhotoId.collectAsStateWithLifecycle()
                val nextId by viewerVm.nextPhotoId.collectAsStateWithLifecycle()

                PhotoViewerScreen(
                    detail = detail,
                    hasLocationPermission = hasLoc,
                    hasPrev = prevId != null,
                    hasNext = nextId != null,
                    onPrevPhoto = { prevId?.let { viewerVm.loadPhoto(it) } },
                    onNextPhoto = { nextId?.let { viewerVm.loadPhoto(it) } },
                    onShare = {
                        val uriStr = detail?.uri
                        if (!uriStr.isNullOrBlank()) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/*"
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(uriStr))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, null))
                            }
                        }
                    },
                    onDelete = {
                        detail?.let { current ->
                            viewerVm.deletePhotoFromIndex(current.id) {
                                navController.popBackStack()
                            }
                        }
                    },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
