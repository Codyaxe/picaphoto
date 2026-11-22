package com.picaphoto.ui.navigation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.picaphoto.ui.design.AppIcons
import com.picaphoto.ui.screens.IndexingScreen
import com.picaphoto.ui.screens.OnboardingScreen
import com.picaphoto.ui.screens.PeopleScreen
import com.picaphoto.ui.screens.PhotoViewerScreen
import com.picaphoto.ui.screens.SearchScreen
import com.picaphoto.ui.screens.SettingsScreen
import com.picaphoto.ui.viewmodel.AppViewModelFactory
import com.picaphoto.ui.viewmodel.IndexingViewModel
import com.picaphoto.ui.viewmodel.PeopleViewModel
import com.picaphoto.ui.viewmodel.PermissionChecker
import com.picaphoto.ui.viewmodel.PhotoViewerViewModel
import com.picaphoto.ui.viewmodel.PhotoViewerViewModelFactory
import com.picaphoto.ui.viewmodel.SearchViewModel
import com.picaphoto.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

object Routes {
    const val ONBOARDING = "onboarding"
    const val SEARCH = "search"
    const val INDEXING = "indexing"
    const val PEOPLE = "people"
    const val SETTINGS = "settings"
    const val VIEWER = "viewer/{photoId}"

    fun viewer(photoId: Long): String = "viewer/$photoId"
}

private data class TopDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val TopDestinations = listOf(
    TopDestination(Routes.SEARCH, R.string.nav_search, AppIcons.Search),
    TopDestination(Routes.INDEXING, R.string.nav_indexing, AppIcons.Indexing),
    TopDestination(Routes.PEOPLE, R.string.nav_people, AppIcons.People),
    TopDestination(Routes.SETTINGS, R.string.nav_settings, AppIcons.Settings),
)

@Composable
fun PicaphotoApp(
    container: AppContainer,
    initialOnboardingCompleted: Boolean,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val factory = remember(container) { AppViewModelFactory(container) }

    val startRoute = if (initialOnboardingCompleted) Routes.SEARCH else Routes.ONBOARDING
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in TopDestinations.map { it.route }

    var permissionSnapshot by remember { mutableStateOf(PermissionChecker.readSnapshot(context)) }

    val searchViewModel: SearchViewModel = viewModel(factory = factory)
    val indexingViewModel: IndexingViewModel = viewModel(factory = factory)
    val peopleViewModel: PeopleViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permissionSnapshot = PermissionChecker.readSnapshot(context)
        searchViewModel.refreshPermissions()
    }

    // Trigger periodic scheduling and on-open scan once photo permission is active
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
    }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        permissionSnapshot = PermissionChecker.readSnapshot(context)
        searchViewModel.refreshPermissions()
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    for (dest in TopDestinations) {
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = { Text(text = stringResource(dest.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.ONBOARDING) {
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
                    onSkipOptional = {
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
                    },
                    onContinue = {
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
                    },
                )
            }

            composable(Routes.SEARCH) {
                val uiState by searchViewModel.state.collectAsStateWithLifecycle()
                SearchScreen(
                    state = uiState,
                    companionSkin = container.companionSkin,
                    onQueryChange = searchViewModel::onQueryChanged,
                    onSubmitSearch = { searchViewModel.submitSearch() },
                    onClearQuery = searchViewModel::onClearQuery,
                    onStartPushToTalk = searchViewModel::startPushToTalk,
                    onStopPushToTalk = searchViewModel::stopPushToTalk,
                    onEditTranscript = searchViewModel::onEditTranscript,
                    onDismissTranscript = searchViewModel::onDismissTranscript,
                    onPhotoClick = { photoId ->
                        navController.navigate(Routes.viewer(photoId))
                    },
                )
            }

            composable(Routes.INDEXING) {
                val uiState by indexingViewModel.state.collectAsStateWithLifecycle()
                IndexingScreen(
                    state = uiState,
                    onTogglePause = indexingViewModel::togglePause,
                    onScanNow = indexingViewModel::scanNow,
                    onChargingOnlyChanged = indexingViewModel::setChargingOnly,
                )
            }

            composable(Routes.PEOPLE) {
                val uiState by peopleViewModel.state.collectAsStateWithLifecycle()
                PeopleScreen(
                    state = uiState,
                    onRenameGroup = peopleViewModel::renameGroup,
                    onMergeGroups = peopleViewModel::mergeGroups,
                    onOpenSplit = peopleViewModel::openSplitDialog,
                    onDismissSplit = peopleViewModel::dismissSplitDialog,
                    onSplitFaceOut = peopleViewModel::splitFaceOut,
                    onDeleteAllFaceData = peopleViewModel::deleteAllFaceData,
                )
            }

            composable(Routes.SETTINGS) {
                val uiState by settingsViewModel.state.collectAsStateWithLifecycle()
                SettingsScreen(
                    state = uiState,
                    onChargingOnlyChanged = settingsViewModel::setChargingOnly,
                    onCompanionVoiceChanged = settingsViewModel::setCompanionVoiceEnabled,
                    onReindexClick = settingsViewModel::triggerReindex,
                    onDeleteAllData = settingsViewModel::deleteAllLocalData,
                    onOpenPermissions = { navController.navigate(Routes.ONBOARDING) },
                    onToggleDebugPanel = settingsViewModel::toggleDebugPanel,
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
                PhotoViewerScreen(
                    detail = detail,
                    hasLocationPermission = hasLoc,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
