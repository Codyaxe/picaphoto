package com.picaphoto.ui.navigation

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.picaphoto.ui.design.AppIcons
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
import com.picaphoto.ui.screens.PersonDetailScreen
import com.picaphoto.ui.screens.PersonalSettingsScreen
import com.picaphoto.ui.screens.PhotoViewerScreen
import com.picaphoto.ui.screens.PhotosScreen
import com.picaphoto.ui.screens.SearchScreen
import com.picaphoto.ui.screens.SettingsScreen
import com.picaphoto.ui.screens.VoiceSearchScreen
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
    const val PERSON_DETAIL = "person/{groupId}"
    const val SETTINGS = "settings"
    const val PERSONAL_SETTINGS = "personal_settings"
    const val PERMISSIONS = "permissions"
    const val VIEWER = "viewer/{photoId}"

    fun personDetail(groupId: Long): String = "person/$groupId"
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

    var permissionSnapshot by remember { mutableStateOf(PermissionChecker.readSnapshot(context)) }
    var drawerCloseRequestToken by remember { mutableIntStateOf(0) }
    var homeRevealToken by remember { mutableIntStateOf(0) }
    var chatOriginRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var returningFromAiChatToDrawer by remember { mutableStateOf(false) }
    var micBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var activeViewerPhotoIds by remember { mutableStateOf<List<Long>?>(null) }
    var viewerSessionToken by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    fun openPhotoViewer(photoId: Long, scopedPhotoIds: List<Long>? = null) {
        activeViewerPhotoIds = scopedPhotoIds?.distinct()?.takeIf { it.isNotEmpty() }
        viewerSessionToken++
        navController.navigate(Routes.viewer(photoId))
    }

    val voiceTransition = remember { Animatable(if (searchUiState.isListening) 1f else 0f) }
    LaunchedEffect(searchUiState.isListening) {
        if (searchUiState.isListening) {
            voiceTransition.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 700, easing = DesignTokens.Motion.standardEasing),
            )
        } else {
            voiceTransition.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 580, easing = DesignTokens.Motion.standardEasing),
            )
        }
    }

    val showBottomBar = currentRoute in setOf(Routes.SEARCH, Routes.PHOTOS, Routes.PEOPLE, Routes.CAMERA)
    val selectedTab: PicaNavTab? = when (currentRoute) {
        Routes.PHOTOS -> PicaNavTab.PHOTOS
        Routes.PEOPLE -> null
        Routes.CAMERA -> PicaNavTab.CAMERA
        Routes.SEARCH -> when {
            searchUiState.isViewingAllResults -> null
            searchUiState.isChatMode && searchUiState.chatEntryFromAiPill ->
                if (chatOriginRoute == Routes.PHOTOS) PicaNavTab.PHOTOS else null
            else -> PicaNavTab.HOME
        }
        else -> null
    }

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

    var lastPermissionPromptAtMs by remember { mutableStateOf(0L) }

    fun openAppPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    val photosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        permissionSnapshot = PermissionChecker.readSnapshot(context)
        searchViewModel.refreshPermissions()
        photosViewModel.refreshPermissions()
        val elapsed = SystemClock.elapsedRealtime() - lastPermissionPromptAtMs
        val anyGranted = grants.values.any { it }
        if (!anyGranted && elapsed < 350L) {
            openAppPermissionSettings()
        }
    }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionSnapshot = PermissionChecker.readSnapshot(context)
        searchViewModel.refreshPermissions()
        photosViewModel.refreshPermissions()
        val elapsed = SystemClock.elapsedRealtime() - lastPermissionPromptAtMs
        if (!granted && elapsed < 350L) {
            openAppPermissionSettings()
        }
    }

    fun requestMultiplePermissionsWithFallback(perms: Array<String>) {
        lastPermissionPromptAtMs = SystemClock.elapsedRealtime()
        photosLauncher.launch(perms)
    }

    fun requestSinglePermissionWithFallback(perm: String) {
        lastPermissionPromptAtMs = SystemClock.elapsedRealtime()
        singlePermissionLauncher.launch(perm)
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

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    PicaBottomNavBar(
                        selectedTab = selectedTab,
                        onSelectPhotos = {
                            chatOriginRoute = null
                            returningFromAiChatToDrawer = false
                            photosViewModel.setCategory(PhotoCategoryFilter.ALL)
                            navigateTopTab(Routes.PHOTOS)
                        },
                        onSelectHome = {
                            chatOriginRoute = null
                            returningFromAiChatToDrawer = false
                            if (currentRoute == Routes.PHOTOS || currentRoute == Routes.PEOPLE) {
                                drawerCloseRequestToken++
                            } else {
                                if (searchUiState.isViewingAllResults) {
                                    searchViewModel.closeSeeAllResults()
                                }
                                navigateTopTab(Routes.SEARCH)
                            }
                        },
                        onSelectCamera = {
                            chatOriginRoute = null
                            returningFromAiChatToDrawer = false
                            navigateTopTab(Routes.CAMERA)
                        },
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
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                SearchScreen(
                    state = searchUiState,
                    companionSkin = container.companionSkin,
                    onQueryChange = searchViewModel::onQueryChanged,
                    onSubmitSearch = { searchViewModel.submitSearch() },
                    onClearQuery = searchViewModel::onClearQuery,
                    onOpenChatMode = {
                        chatOriginRoute = null
                        searchViewModel.openChatMode(fromAiPill = false)
                    },
                    onExitChatMode = {
                        val origin = chatOriginRoute
                        chatOriginRoute = null
                        searchViewModel.exitChatMode()
                        if (origin == Routes.PHOTOS || origin == Routes.PEOPLE) {
                            returningFromAiChatToDrawer = true
                            navController.navigate(origin) {
                                popUpTo(Routes.SEARCH) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        }
                    },
                    onToggleChatExpanded = searchViewModel::toggleChatExpanded,
                    onOpenSeeAllResults = searchViewModel::openSeeAllResults,
                    onCloseSeeAllResults = searchViewModel::closeSeeAllResults,
                    onCycleResultSort = searchViewModel::cycleResultSort,
                    onToggleResultPlaceFilter = searchViewModel::toggleResultPlaceFilter,
                    onCycleResultGridColumns = searchViewModel::cycleResultGridColumns,
                    onSetResultSort = searchViewModel::setResultSort,
                    onSetResultOnlyWithPlace = searchViewModel::setResultOnlyWithPlace,
                    onSetResultGridColumns = searchViewModel::setResultGridColumns,
                    onStartPushToTalk = searchViewModel::startPushToTalk,
                    onStopPushToTalk = searchViewModel::stopPushToTalk,
                    onCancelPushToTalk = searchViewModel::cancelPushToTalk,
                    onEditTranscript = searchViewModel::onEditTranscript,
                    onDismissTranscript = searchViewModel::onDismissTranscript,
                    onPhotoClick = { photoId ->
                        openPhotoViewer(photoId, scopedPhotoIds = null)
                    },
                    onPhotoClickInCollection = { photoId, scopedIds ->
                        openPhotoViewer(photoId, scopedPhotoIds = scopedIds)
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
                    homeRevealToken = homeRevealToken,
                    onMicBoundsChanged = { bounds -> micBoundsInRoot = bounds },
                )
            }

            composable(
                route = Routes.PHOTOS,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                val photosState by photosViewModel.state.collectAsStateWithLifecycle()
                PhotosScreen(
                    state = photosState,
                    onAiSearchPillClick = {
                        chatOriginRoute = Routes.PHOTOS
                        returningFromAiChatToDrawer = false
                        searchViewModel.openChatMode(fromAiPill = true)
                        navigateHome(resetToDashboard = false)
                    },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                    onTogglePlaceFilter = photosViewModel::togglePlaceFilter,
                    onToggleSortOrder = photosViewModel::toggleSortOrder,
                    onCycleGridColumns = photosViewModel::cycleGridColumns,
                    onSetSortField = photosViewModel::setSortField,
                    onSetSortDirection = photosViewModel::setSortDirection,
                    onSelectPlace = photosViewModel::setSelectedPlace,
                    onSelectDateFilter = photosViewModel::setDateFilter,
                    onToggleOnlyWithNamedPeople = {
                        photosViewModel.setOnlyWithNamedPeople(!photosState.onlyWithNamedPeople)
                    },
                    onSelectPersonName = photosViewModel::setSelectedPersonName,
                    onClearAllFilters = photosViewModel::clearAllFilters,
                    onSetGridColumns = photosViewModel::setGridColumns,
                    onSelectAlbum = photosViewModel::selectAlbum,
                    onCreateAlbum = photosViewModel::createAlbum,
                    onRenameAlbum = photosViewModel::renameAlbum,
                    onMovePhotosToAlbum = photosViewModel::movePhotosToAlbum,
                    onDeletePhotos = photosViewModel::deletePhotos,
                    onPhotoClick = { photoId ->
                        openPhotoViewer(photoId, scopedPhotoIds = null)
                    },
                    onPhotoClickInCollection = { photoId, scopedIds ->
                        openPhotoViewer(photoId, scopedPhotoIds = scopedIds)
                    },
                    onRequestVideoPermission = {
                        requestMultiplePermissionsWithFallback(PermissionChecker.videoPermissionsToRequest())
                    },
                    onBack = {
                        homeRevealToken++
                        navigateHome()
                    },
                    closeRequestToken = drawerCloseRequestToken,
                    fadeInFromWhiteOnOpen = returningFromAiChatToDrawer,
                    onConsumedWhiteEntry = { returningFromAiChatToDrawer = false },
                )
            }

            composable(Routes.CAMERA) {
                CameraScreen(
                    lastPhoto = searchUiState.recentPhotos.firstOrNull(),
                    onPhotoCaptured = { savedUri ->
                        if (savedUri != null) {
                            scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.camera_captured_notice))
                            }
                            if (permissionSnapshot.canReadPhotos) {
                                container.indexingScheduler.triggerImmediateScan(
                                    chargingOnly = false,
                                    ignorePause = false,
                                    replaceExisting = false,
                                )
                            }
                        }
                    },
                    onLastPhotoClick = { photoId ->
                        openPhotoViewer(photoId, scopedPhotoIds = null)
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
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                val uiState by peopleViewModel.state.collectAsStateWithLifecycle()
                PeopleScreen(
                    state = uiState,
                    onOpenGroup = { groupId ->
                        peopleViewModel.openPersonGroup(groupId)
                        navController.navigate(Routes.personDetail(groupId))
                    },
                    onRenameGroup = peopleViewModel::renameGroup,
                    onMergeGroups = peopleViewModel::mergeGroups,
                    onOpenSplit = peopleViewModel::openSplitDialog,
                    onDismissSplit = peopleViewModel::dismissSplitDialog,
                    onSplitFaceOut = peopleViewModel::splitFaceOut,
                    onDeleteAllFaceData = peopleViewModel::deleteAllFaceData,
                    onAiSearchPillClick = {
                        chatOriginRoute = Routes.PEOPLE
                        returningFromAiChatToDrawer = false
                        searchViewModel.openChatMode(fromAiPill = true)
                        navigateHome(resetToDashboard = false)
                    },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                    onBack = {
                        if (navController.previousBackStackEntry?.destination?.route == Routes.SEARCH) {
                            homeRevealToken++
                        }
                        navController.popBackStack()
                    },
                    closeRequestToken = drawerCloseRequestToken,
                    fadeInFromWhiteOnOpen = returningFromAiChatToDrawer,
                    onConsumedWhiteEntry = { returningFromAiChatToDrawer = false },
                )
            }

            composable(
                route = Routes.PERSON_DETAIL,
                arguments = listOf(navArgument("groupId") { type = NavType.LongType }),
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) { entry ->
                val groupId = entry.arguments?.getLong("groupId") ?: -1L
                val uiState by peopleViewModel.state.collectAsStateWithLifecycle()
                LaunchedEffect(groupId) {
                    if (groupId >= 0L) {
                        peopleViewModel.openPersonGroup(groupId)
                    }
                }
                PersonDetailScreen(
                    state = uiState,
                    groupId = groupId,
                    onRenameGroup = peopleViewModel::renameGroup,
                    onMergeGroups = peopleViewModel::mergeGroups,
                    onOpenSplit = peopleViewModel::openSplitDialog,
                    onDismissSplit = peopleViewModel::dismissSplitDialog,
                    onSplitFaceOut = peopleViewModel::splitFaceOut,
                    onPhotoClick = { photoId, scopedIds ->
                        openPhotoViewer(photoId, scopedPhotoIds = scopedIds)
                    },
                    onBack = {
                        peopleViewModel.closePersonGroup()
                        navController.popBackStack()
                    },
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
                    onOpenPersonal = { navController.navigate(Routes.PERSONAL_SETTINGS) },
                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                    onOpenIndexing = { navController.navigate(Routes.INDEXING) },
                    onToggleDebugPanel = settingsViewModel::toggleDebugPanel,
                    onBack = {
                        if (navController.previousBackStackEntry?.destination?.route == Routes.SEARCH) {
                            homeRevealToken++
                        }
                        navController.popBackStack()
                    },
                )
            }

            composable(
                route = Routes.PERSONAL_SETTINGS,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                val uiState by settingsViewModel.state.collectAsStateWithLifecycle()
                PersonalSettingsScreen(
                    state = uiState,
                    onDisplayNameChanged = settingsViewModel::setUserDisplayName,
                    onThemeModeChanged = settingsViewModel::setThemeMode,
                    onCompanionVoiceChanged = settingsViewModel::setCompanionVoiceEnabled,
                    onAutoSendVoiceChanged = settingsViewModel::setAutoSendVoice,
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
                        requestMultiplePermissionsWithFallback(PermissionChecker.photoPermissionsToRequest())
                    },
                    onRequestVideos = {
                        requestMultiplePermissionsWithFallback(PermissionChecker.videoPermissionsToRequest())
                    },
                    onRequestLocation = {
                        requestSinglePermissionWithFallback(Manifest.permission.ACCESS_MEDIA_LOCATION)
                    },
                    onRequestMic = {
                        requestSinglePermissionWithFallback(Manifest.permission.RECORD_AUDIO)
                    },
                    onRequestCamera = {
                        requestSinglePermissionWithFallback(Manifest.permission.CAMERA)
                    },
                    onOpenSystemSettings = { openAppPermissionSettings() },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.VIEWER,
                arguments = listOf(navArgument("photoId") { type = NavType.LongType }),
            ) { entry ->
                val photoId = entry.arguments?.getLong("photoId") ?: -1L
                val scopedIdsSnapshot = remember(entry.id) { activeViewerPhotoIds }
                val viewerVm: PhotoViewerViewModel = viewModel(
                    key = "viewer_${photoId}_${viewerSessionToken}",
                    factory = PhotoViewerViewModelFactory(photoId, container, scopedIdsSnapshot),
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
                        val current = detail
                        val uriStr = current?.uri
                        if (!uriStr.isNullOrBlank()) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = if (current.isVideo) "video/*" else "image/*"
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

        val vt = voiceTransition.value
        val showVoiceLayer = searchUiState.isListening || vt > 0.005f
        if (showVoiceLayer) {
            BackHandler(enabled = searchUiState.isListening) {
                searchViewModel.cancelPushToTalk()
            }

            if (vt >= 0.45f) {
                VoiceSearchScreen(
                    partialTranscript = searchUiState.voiceTranscript,
                    micAmplitude = searchUiState.mouthOpen,
                    onStopAndSearch = searchViewModel::stopPushToTalk,
                    onCancel = searchViewModel::cancelPushToTalk,
                )
            }

            val voiceBlackAlpha = if (vt <= 0.45f) {
                (vt / 0.45f).coerceIn(0f, 1f)
            } else {
                (1f - (vt - 0.45f) / 0.55f).coerceIn(0f, 1f)
            }
            if (voiceBlackAlpha > 0.005f) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DesignTokens.LightColors.pureBlack.copy(alpha = voiceBlackAlpha))
                        .pointerInput(Unit) { detectTapGestures { } },
                ) {
                    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    val orbT = (vt / 0.55f).coerceIn(0f, 1f)
                    val startMicSize = DesignTokens.ComponentSize.micButton
                    val endMicSize = DesignTokens.ComponentSize.voiceMicOuter
                    val orbSize = lerp(startMicSize, endMicSize, orbT)

                    val measuredMic = micBoundsInRoot
                    val startX = if (measuredMic != null) {
                        with(density) { measuredMic.left.toDp() }
                    } else {
                        maxWidth - DesignTokens.Spacing.s20 - startMicSize
                    }
                    val startY = if (measuredMic != null) {
                        with(density) { measuredMic.top.toDp() }
                    } else {
                        maxHeight - 160.dp
                    }
                    val endX = (maxWidth - endMicSize) / 2f
                    val endY = statusBarTop + 382.dp
                    val orbX = lerp(startX, endX, orbT)
                    val orbY = lerp(startY, endY, orbT)
                    val orbAlpha = (1f - orbT).coerceIn(0f, 1f)
                    if (orbAlpha > 0.02f && vt <= 0.55f) {
                        Box(
                            modifier = Modifier
                                .offset(x = orbX, y = orbY)
                                .size(orbSize)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = orbAlpha)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = AppIcons.Drawables.MicWhite),
                                contentDescription = null,
                                modifier = Modifier.size(lerp(24.dp, 64.dp, orbT)),
                            )
                        }
                    }
                }
            }
        }
    }
}
