package com.chuhari.village.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chuhari.village.model.BiText
import com.chuhari.village.model.bi
import com.chuhari.village.ui.screens.*
import com.chuhari.village.ui.theme.ChuhariVillageTheme
import com.chuhari.village.viewmodel.VillageUiState
import com.chuhari.village.viewmodel.VillageViewModel

private data class BottomNavTab(
    val route: String,
    val label: BiText,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab("home", bi("होम", "Home"), Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab("travel", bi("गाड़ी", "Travel"), Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar),
    BottomNavTab("news", bi("समाचार", "News"), Icons.Filled.Newspaper, Icons.Outlined.Newspaper),
    BottomNavTab("complaints", bi("शिकायत", "Issues"), Icons.Filled.Campaign, Icons.Outlined.Campaign),
    BottomNavTab("profile", bi("प्रोफ़ाइल", "Profile"), Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun ChuhariVillageApp(
    initialTab: String? = null,
    onInitialTabConsumed: () -> Unit = {},
    viewModel: VillageViewModel = viewModel()
) {
    // Collect lightweight AuthNavState ONLY — root NEVER recomposes on weather/news/list updates!
    val navState by viewModel.authNavState.collectAsState()

    // 1. Login Screen (Continue with Google + Continue as Guest)
    if (!navState.canEnterApp) {
        LoginScreen(
            language = navState.language,
            isLoading = navState.isAuthLoading,
            errorMessage = navState.authError,
            onToggleLanguage = viewModel::toggleLanguage,
            onContinueWithGoogle = viewModel::signInWithGoogle,
            onContinueAsGuest = viewModel::continueAsGuest
        )
        return
    }

    // 2. Separate Dedicated Admin / Super Admin UI vs Normal User UI
    if (navState.showAdminPanel) {
        AdminPanelAppHost(
            viewModel = viewModel,
            initialTab = initialTab,
            onInitialTabConsumed = onInitialTabConsumed
        )
    } else {
        NormalUserAppHost(
            viewModel = viewModel,
            initialTab = initialTab,
            onInitialTabConsumed = onInitialTabConsumed
        )
    }
}

@Composable
private fun AdminPanelAppHost(
    viewModel: VillageViewModel,
    initialTab: String? = null,
    onInitialTabConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "admin_home"

    LaunchedEffect(currentRoute) {
        viewModel.ensureSectionLoaded(currentRoute)
    }

    LaunchedEffect(initialTab) {
        if (initialTab == "news" || initialTab == "complaints") {
            navController.navigate(initialTab) { launchSingleTop = true }
            onInitialTabConsumed()
        }
    }

    NavHost(
        navController = navController,
        startDestination = "admin_home",
        enterTransition = { fadeIn(animationSpec = tween(110)) },
        exitTransition = { fadeOut(animationSpec = tween(70)) },
        popEnterTransition = { fadeIn(animationSpec = tween(90)) },
        popExitTransition = { fadeOut(animationSpec = tween(70)) }
    ) {
        composable("admin_home") {
            val state by viewModel.uiState.collectAsState()
            AdminDashboardScreen(
                uiState = state,
                onToggleLanguage = viewModel::toggleLanguage,
                onSwitchToNormalUser = { viewModel.setAdminNormalUserView(true) },
                onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                onLogout = viewModel::logout,
                onPromoteUserRole = viewModel::promoteUserRole,
                onUpdateAdminPermissions = viewModel::updateAdminPermissions,
                onChangeAdminRole = viewModel::changeAdminRole,
                onAssignCoachingManager = viewModel::assignCoachingManager,
                onAssignSchoolManager = viewModel::assignSchoolManager,
                onAssignStoreManager = viewModel::assignStoreManager,
                onAssignCoordinatorManager = viewModel::assignCoordinatorManager,
                onAssignVehicleManager = viewModel::assignVehicleManager,
                onUploadAdBanner = viewModel::uploadAdBanner,
                onUploadAdBannerUrl = viewModel::uploadAdBannerByUrl
            )
        }
        composable("travel") {
            val state by viewModel.uiState.collectAsState()
            TravelScreen(
                uiState = state,
                onBookVehicle = viewModel::bookVehicle,
                onRegisterMyVehicle = viewModel::registerMyVehicle,
                onApproveVehicle = viewModel::approveVehicle,
                onRejectVehicle = viewModel::rejectVehicle,
                onToggleVehicleAvailability = viewModel::toggleVehicleAvailability,
                onUpdateMyVehicle = viewModel::updateMyVehicle,
                onDeleteMyVehicle = viewModel::deleteMyVehicle,
                onBack = { navController.popBackStack() }
            )
        }
        composable("complaints") {
            val state by viewModel.uiState.collectAsState()
            ComplaintsScreen(
                uiState = state,
                onSubmitComplaint = viewModel::submitComplaint,
                onToggleUpvote = viewModel::toggleComplaintUpvote,
                onMukhiyaAction = viewModel::updateComplaintAction,
                onDeleteComplaint = viewModel::deleteComplaint,
                onBack = { navController.popBackStack() }
            )
        }
        composable("news") {
            val state by viewModel.uiState.collectAsState()
            NewsScreen(
                uiState = state,
                onPostNews = viewModel::postVillageNews,
                onUpdateNews = viewModel::updateVillageNews,
                onDeleteNews = viewModel::deleteNews
            )
        }
        composable("schools") {
            val state by viewModel.uiState.collectAsState()
            SchoolsScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddReview = viewModel::addSchoolReview,
                onAddSchool = viewModel::addSchool,
                onAddSchoolTopper = { sId, uri, sn, mk, ex, ach ->
                    viewModel.addSchoolTopper(sId, uri, sn, mk, ex, ach)
                },
                onSubmitSchoolInquiry = viewModel::submitSchoolInquiry,
                onUpdateSchoolInquiryStatus = viewModel::updateSchoolInquiryStatus,
                onUploadSchoolPhoto = { schoolId, uri, caption ->
                    viewModel.uploadInstitutePhoto(schoolId, isSchool = true, imageUri = uri, caption = caption)
                },
                onDeleteSchool = viewModel::deleteSchool,
                onOpenSchoolStudio = { id -> navController.navigate("manage_school/$id") { launchSingleTop = true } }
            )
        }
        composable("coaching") {
            val state by viewModel.uiState.collectAsState()
            CoachingScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddCoaching = viewModel::addCoachingCenter,
                onAddTopper = { cId, uri, sn, mk, ex, ach ->
                    viewModel.addCoachingTopper(cId, uri, sn, mk, ex, ach)
                },
                onSubmitInquiry = viewModel::submitCoachingInquiry,
                onUpdateInquiryStatus = viewModel::updateCoachingInquiryStatus,
                onUploadCoachingPhoto = { coachingId, uri, caption ->
                    viewModel.uploadInstitutePhoto(coachingId, isSchool = false, imageUri = uri, caption = caption)
                },
                onDeleteCoaching = viewModel::deleteCoaching,
                onOpenCoachingStudio = { id -> navController.navigate("manage_coaching/$id") { launchSingleTop = true } }
            )
        }
        composable("gallery") {
            val state by viewModel.uiState.collectAsState()
            GalleryScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onUploadPhoto = viewModel::uploadGalleryPhoto,
                onToggleLike = viewModel::toggleGalleryLike,
                onUpdatePhoto = viewModel::updateGalleryPhoto,
                onDeletePhoto = viewModel::deleteGalleryPhoto
            )
        }
        composable("stores") {
            val state by viewModel.uiState.collectAsState()
            VillageStoresScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddStore = viewModel::addVillageStore,
                onUpdateStore = viewModel::updateStoreDetails,
                onDeleteStore = viewModel::deleteVillageStore
            )
        }
        composable("coordinators") {
            val state by viewModel.uiState.collectAsState()
            VillageCoordinatorsScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddCoordinator = viewModel::addVillageCoordinator,
                onUpdateCoordinator = viewModel::updateCoordinatorDetails,
                onDeleteCoordinator = viewModel::deleteVillageCoordinator
            )
        }
        composable("furniture") {
            val state by viewModel.uiState.collectAsState()
            FurnitureStoreScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddProduct = viewModel::addFurnitureProduct,
                onUpdateProduct = viewModel::updateFurnitureProduct,
                onDeleteProduct = viewModel::deleteFurnitureProduct
            )
        }
        composable("mistri") {
            val state by viewModel.uiState.collectAsState()
            MistriScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddServiceProvider = viewModel::addServiceProvider,
                onUpdateServiceProvider = viewModel::updateServiceProvider,
                onDeleteServiceProvider = viewModel::deleteServiceProvider
            )
        }
        composable("emergency") {
            val state by viewModel.uiState.collectAsState()
            EmergencyScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddVillageDoctor = viewModel::addVillageDoctor,
                onUpdateVillageDoctor = viewModel::updateVillageDoctor,
                onDeleteVillageDoctor = viewModel::deleteVillageDoctor,
                onAddEmergencyContact = viewModel::addEmergencyContact,
                onUpdateEmergencyContact = viewModel::updateEmergencyContact,
                onDeleteEmergencyContact = viewModel::deleteEmergencyContact
            )
        }
        composable("bazaar") {
            val state by viewModel.uiState.collectAsState()
            BazaarScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddBazaarItem = viewModel::addBazaarItem,
                onUpdateBazaarItem = viewModel::updateBazaarItem,
                onDeleteBazaarItem = viewModel::deleteBazaarItem
            )
        }
        composable("profile") {
            val state by viewModel.uiState.collectAsState()
            ProfileScreen(
                uiState = state,
                onToggleLanguage = viewModel::toggleLanguage,
                onUpdateProfile = viewModel::updateProfileDetails,
                onLogout = viewModel::logout,
                onBackToAdminPanel = if (state.isAdminRole) ({ navController.popBackStack() }) else null,
                onOpenMukhiyaDashboard = { navController.navigate("mukhiya_dashboard") { launchSingleTop = true } },
                onOpenCoachingStudio = { id -> navController.navigate("manage_coaching/$id") { launchSingleTop = true } },
                onOpenSchoolStudio = { id -> navController.navigate("manage_school/$id") { launchSingleTop = true } },
                onUpdateCoachingDetails = { id, n, o, p, t, f, s, a ->
                    viewModel.updateCoachingDetails(id, n, o, p, t, f, s, a)
                },
                onUploadCoachingPhoto = { cId, uri, cap ->
                    viewModel.uploadInstitutePhoto(cId, isSchool = false, imageUri = uri, caption = cap)
                },
                onUpdateCoachingInquiryStatus = viewModel::updateCoachingInquiryStatus,
                onUpdateSchoolDetails = { id, n, pr, ph, f, a ->
                    viewModel.updateSchoolDetails(id, n, pr, ph, f, a)
                },
                onUploadSchoolPhoto = { sId, uri, cap ->
                    viewModel.uploadInstitutePhoto(sId, isSchool = true, imageUri = uri, caption = cap)
                },
                onUpdateSchoolInquiryStatus = viewModel::updateSchoolInquiryStatus,
                onUpdateStoreDetails = { id, n, p, t, items, del ->
                    viewModel.updateStoreDetails(id, n, p, t, items, del)
                },
                onToggleVehicleAvailability = viewModel::toggleVehicleAvailability,
                onUpdateMyVehicle = viewModel::updateMyVehicle,
                onDeleteMyVehicle = viewModel::deleteMyVehicle,
                onOpenDeveloperTeam = { navController.navigate("developer_team") { launchSingleTop = true } },
                onDeleteAccount = viewModel::deleteAccount
            )
        }
        composable("developer_team") {
            val state by viewModel.uiState.collectAsState()
            DeveloperTeamScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddMember = viewModel::addDeveloperTeamMember,
                onUpdateMember = viewModel::updateDeveloperTeamMember,
                onDeleteMember = viewModel::deleteDeveloperTeamMember
            )
        }
        composable("mukhiya_dashboard") {
            val state by viewModel.uiState.collectAsState()
            MukhiyaDashboardScreen(
                uiState = state,
                onBackToNormalView = { navController.popBackStack() },
                onMukhiyaAction = viewModel::updateComplaintAction,
                onPostMukhiyaNotice = { t, d -> viewModel.postMukhiyaNotice(t, d) },
                onUpdateCoordinatorDetails = { id, n, p, a, t, r ->
                    viewModel.updateCoordinatorDetails(id, n, p, a, t, r)
                }
            )
        }
        composable("manage_coaching/{coachingId}") { entry ->
            val coachingId = entry.arguments?.getString("coachingId").orEmpty()
            val state by viewModel.uiState.collectAsState()
            CoachingOwnerStudioScreen(
                coachingId = coachingId,
                uiState = state,
                onBack = { navController.popBackStack() },
                onUpdateCoachingFull = { id, n, o, p, t, f, s, a, cat, cls, highs, notice, open ->
                    viewModel.updateCoachingDetails(id, n, o, p, t, f, s, a, cat, cls, highs, notice, open)
                },
                onToggleAdmissionOpen = viewModel::toggleCoachingAdmissionOpen,
                onUpdateNotice = viewModel::updateCoachingNotice,
                onAddTopper = viewModel::addCoachingTopper,
                onDeleteTopper = viewModel::deleteCoachingTopper,
                onUploadPhoto = { cId, uri, cap, url ->
                    viewModel.uploadInstitutePhoto(cId, isSchool = false, imageUri = uri, caption = cap, imageUrl = url)
                },
                onDeletePhoto = { cId, pId -> viewModel.deleteInstitutePhoto(cId, isSchool = false, photoId = pId) },
                onUpdateInquiryStatus = viewModel::updateCoachingInquiryStatus,
                onDeleteInquiry = viewModel::deleteCoachingInquiry
            )
        }
        composable("manage_school/{schoolId}") { entry ->
            val schoolId = entry.arguments?.getString("schoolId").orEmpty()
            val state by viewModel.uiState.collectAsState()
            SchoolOwnerStudioScreen(
                schoolId = schoolId,
                uiState = state,
                onBack = { navController.popBackStack() },
                onUpdateSchoolFull = { id, n, pr, ph, f, a, cat, med, cls, tm, facs, notice, open ->
                    viewModel.updateSchoolDetails(id, n, pr, ph, f, a, cat, med, cls, tm, facs, notice, open)
                },
                onToggleAdmissionOpen = viewModel::toggleSchoolAdmissionOpen,
                onUpdateNotice = viewModel::updateSchoolNotice,
                onAddTopper = viewModel::addSchoolTopper,
                onDeleteTopper = viewModel::deleteSchoolTopper,
                onUploadPhoto = { sId, uri, cap, url ->
                    viewModel.uploadInstitutePhoto(sId, isSchool = true, imageUri = uri, caption = cap, imageUrl = url)
                },
                onDeletePhoto = { sId, pId -> viewModel.deleteInstitutePhoto(sId, isSchool = true, photoId = pId) },
                onUpdateInquiryStatus = viewModel::updateSchoolInquiryStatus,
                onDeleteInquiry = viewModel::deleteSchoolInquiry
            )
        }
    }
}

@Composable
private fun NormalUserAppHost(
    viewModel: VillageViewModel,
    initialTab: String? = null,
    onInitialTabConsumed: () -> Unit = {}
) {
    // Collect ONLY AuthNavState here so Scaffold + BottomBar NEVER recompose when lists/weather update!
    val navState by viewModel.authNavState.collectAsState()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    // Lazily attach the Firebase RTDB listener for whichever screen the user navigates to
    LaunchedEffect(currentRoute) {
        viewModel.ensureSectionLoaded(currentRoute)
    }

    LaunchedEffect(initialTab) {
        if (initialTab == "news" || initialTab == "complaints") {
            navController.navigate(initialTab) {
                launchSingleTop = true
            }
            onInitialTabConsumed()
        }
    }

    fun navigateTo(route: String) {
        if (bottomTabs.any { it.route == route }) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.8.dp)
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 0.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF0F4C5C),
                                    selectedTextColor = Color(0xFF0F4C5C),
                                    indicatorColor = Color(0xFF0F4C5C).copy(alpha = 0.13f),
                                    unselectedIconColor = Color(0xFF64748B),
                                    unselectedTextColor = Color(0xFF64748B)
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label.get(navState.language)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label.get(navState.language),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = "home",
                enterTransition = { fadeIn(animationSpec = tween(110)) },
                exitTransition = { fadeOut(animationSpec = tween(70)) },
                popEnterTransition = { fadeIn(animationSpec = tween(90)) },
                popExitTransition = { fadeOut(animationSpec = tween(70)) }
            ) {
                composable("home") {
                    val state by viewModel.uiState.collectAsState()
                    HomeScreen(
                        uiState = state,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onNavigate = ::navigateTo,
                        onLogout = viewModel::logout,
                        onUploadAdBanner = viewModel::uploadAdBanner,
                        onUploadAdBannerUrl = viewModel::uploadAdBannerByUrl,
                        onDeleteAdBanner = viewModel::deleteAdBanner,
                        onPostMukhiyaNotice = { t, d -> viewModel.postMukhiyaNotice(t, d) },
                        onRefreshWeather = viewModel::refreshWeather,
                        onEnsureSearchLoaded = viewModel::ensureAllSearchableLoaded,
                        onBackToAdminPanel = if (state.isAdminRole) ({ viewModel.setAdminNormalUserView(false) }) else null
                    )
                }
                composable("travel") {
                    val state by viewModel.uiState.collectAsState()
                    TravelScreen(
                        uiState = state,
                        onBookVehicle = viewModel::bookVehicle,
                        onRegisterMyVehicle = viewModel::registerMyVehicle,
                        onApproveVehicle = viewModel::approveVehicle,
                        onRejectVehicle = viewModel::rejectVehicle,
                        onToggleVehicleAvailability = viewModel::toggleVehicleAvailability,
                        onUpdateMyVehicle = viewModel::updateMyVehicle,
                        onDeleteMyVehicle = viewModel::deleteMyVehicle,
                        onRequireLogin = viewModel::requestLoginForAction
                    )
                }
                composable("news") {
                    val state by viewModel.uiState.collectAsState()
                    NewsScreen(
                        uiState = state,
                        onPostNews = viewModel::postVillageNews,
                        onUpdateNews = viewModel::updateVillageNews,
                        onDeleteNews = viewModel::deleteNews,
                        onRequireLogin = viewModel::requestLoginForAction
                    )
                }
                composable("complaints") {
                    val state by viewModel.uiState.collectAsState()
                    ComplaintsScreen(
                        uiState = state,
                        onSubmitComplaint = viewModel::submitComplaint,
                        onToggleUpvote = viewModel::toggleComplaintUpvote,
                        onMukhiyaAction = viewModel::updateComplaintAction,
                        onDeleteComplaint = viewModel::deleteComplaint,
                        onRequireLogin = viewModel::requestLoginForAction
                    )
                }
                composable("profile") {
                    val state by viewModel.uiState.collectAsState()
                    ProfileScreen(
                        uiState = state,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onUpdateProfile = viewModel::updateProfileDetails,
                        onLogout = viewModel::logout,
                        onContinueWithGoogle = viewModel::signInWithGoogle,
                        onBackToAdminPanel = if (state.isAdminRole) ({ viewModel.setAdminNormalUserView(false) }) else null,
                        onOpenMukhiyaDashboard = { navigateTo("mukhiya_dashboard") },
                        onOpenCoachingStudio = { id -> navigateTo("manage_coaching/$id") },
                        onOpenSchoolStudio = { id -> navigateTo("manage_school/$id") },
                        onUpdateCoachingDetails = { id, n, o, p, t, f, s, a ->
                            viewModel.updateCoachingDetails(id, n, o, p, t, f, s, a)
                        },
                        onUploadCoachingPhoto = { cId, uri, cap ->
                            viewModel.uploadInstitutePhoto(cId, isSchool = false, imageUri = uri, caption = cap)
                        },
                        onUpdateCoachingInquiryStatus = viewModel::updateCoachingInquiryStatus,
                        onUpdateSchoolDetails = { id, n, pr, ph, f, a ->
                            viewModel.updateSchoolDetails(id, n, pr, ph, f, a)
                        },
                        onUploadSchoolPhoto = { sId, uri, cap ->
                            viewModel.uploadInstitutePhoto(sId, isSchool = true, imageUri = uri, caption = cap)
                        },
                        onUpdateSchoolInquiryStatus = viewModel::updateSchoolInquiryStatus,
                        onUpdateStoreDetails = { id, n, p, t, items, del ->
                    viewModel.updateStoreDetails(id, n, p, t, items, del)
                },
                        onToggleVehicleAvailability = viewModel::toggleVehicleAvailability,
                        onUpdateMyVehicle = viewModel::updateMyVehicle,
                        onDeleteMyVehicle = viewModel::deleteMyVehicle,
                        onOpenDeveloperTeam = { navigateTo("developer_team") },
                        onDeleteAccount = viewModel::deleteAccount
                    )
                }
                composable("developer_team") {
                    val state by viewModel.uiState.collectAsState()
                    DeveloperTeamScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onAddMember = viewModel::addDeveloperTeamMember,
                        onUpdateMember = viewModel::updateDeveloperTeamMember,
                        onDeleteMember = viewModel::deleteDeveloperTeamMember
                    )
                }
                composable("mukhiya_dashboard") {
                    val state by viewModel.uiState.collectAsState()
                    MukhiyaDashboardScreen(
                        uiState = state,
                        onBackToNormalView = { navController.popBackStack() },
                        onMukhiyaAction = viewModel::updateComplaintAction,
                        onPostMukhiyaNotice = { t, d -> viewModel.postMukhiyaNotice(t, d) },
                        onUpdateCoordinatorDetails = { id, n, p, a, t, r ->
                    viewModel.updateCoordinatorDetails(id, n, p, a, t, r)
                }
                    )
                }
                composable("manage_coaching/{coachingId}") { entry ->
                    val coachingId = entry.arguments?.getString("coachingId").orEmpty()
                    val state by viewModel.uiState.collectAsState()
                    CoachingOwnerStudioScreen(
                        coachingId = coachingId,
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onUpdateCoachingFull = { id, n, o, p, t, f, s, a, cat, cls, highs, notice, open ->
                            viewModel.updateCoachingDetails(id, n, o, p, t, f, s, a, cat, cls, highs, notice, open)
                        },
                        onToggleAdmissionOpen = viewModel::toggleCoachingAdmissionOpen,
                        onUpdateNotice = viewModel::updateCoachingNotice,
                        onAddTopper = viewModel::addCoachingTopper,
                        onDeleteTopper = viewModel::deleteCoachingTopper,
                        onUploadPhoto = { cId, uri, cap, url ->
                            viewModel.uploadInstitutePhoto(cId, isSchool = false, imageUri = uri, caption = cap, imageUrl = url)
                        },
                        onDeletePhoto = { cId, pId -> viewModel.deleteInstitutePhoto(cId, isSchool = false, photoId = pId) },
                        onUpdateInquiryStatus = viewModel::updateCoachingInquiryStatus,
                        onDeleteInquiry = viewModel::deleteCoachingInquiry
                    )
                }
                composable("manage_school/{schoolId}") { entry ->
                    val schoolId = entry.arguments?.getString("schoolId").orEmpty()
                    val state by viewModel.uiState.collectAsState()
                    SchoolOwnerStudioScreen(
                        schoolId = schoolId,
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onUpdateSchoolFull = { id, n, pr, ph, f, a, cat, med, cls, tm, facs, notice, open ->
                            viewModel.updateSchoolDetails(id, n, pr, ph, f, a, cat, med, cls, tm, facs, notice, open)
                        },
                        onToggleAdmissionOpen = viewModel::toggleSchoolAdmissionOpen,
                        onUpdateNotice = viewModel::updateSchoolNotice,
                        onAddTopper = viewModel::addSchoolTopper,
                        onDeleteTopper = viewModel::deleteSchoolTopper,
                        onUploadPhoto = { sId, uri, cap, url ->
                            viewModel.uploadInstitutePhoto(sId, isSchool = true, imageUri = uri, caption = cap, imageUrl = url)
                        },
                        onDeletePhoto = { sId, pId -> viewModel.deleteInstitutePhoto(sId, isSchool = true, photoId = pId) },
                        onUpdateInquiryStatus = viewModel::updateSchoolInquiryStatus,
                        onDeleteInquiry = viewModel::deleteSchoolInquiry
                    )
                }
                composable("schools") {
                    val state by viewModel.uiState.collectAsState()
                    SchoolsScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onAddReview = viewModel::addSchoolReview,
                        onAddSchool = viewModel::addSchool,
                        onAddSchoolTopper = { sId, uri, sn, mk, ex, ach ->
                            viewModel.addSchoolTopper(sId, uri, sn, mk, ex, ach)
                        },
                        onSubmitSchoolInquiry = viewModel::submitSchoolInquiry,
                        onUpdateSchoolInquiryStatus = viewModel::updateSchoolInquiryStatus,
                        onUploadSchoolPhoto = { schoolId, uri, caption ->
                            viewModel.uploadInstitutePhoto(schoolId, isSchool = true, imageUri = uri, caption = caption)
                        },
                        onDeleteSchool = viewModel::deleteSchool,
                        onOpenSchoolStudio = { id -> navigateTo("manage_school/$id") },
                        onRequireLogin = viewModel::requestLoginForAction
                    )
                }
                composable("coaching") {
                    val state by viewModel.uiState.collectAsState()
                    CoachingScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onAddCoaching = viewModel::addCoachingCenter,
                        onAddTopper = { cId, uri, sn, mk, ex, ach ->
                            viewModel.addCoachingTopper(cId, uri, sn, mk, ex, ach)
                        },
                        onSubmitInquiry = viewModel::submitCoachingInquiry,
                        onUpdateInquiryStatus = viewModel::updateCoachingInquiryStatus,
                        onUploadCoachingPhoto = { coachingId, uri, caption ->
                            viewModel.uploadInstitutePhoto(coachingId, isSchool = false, imageUri = uri, caption = caption)
                        },
                        onDeleteCoaching = viewModel::deleteCoaching,
                        onOpenCoachingStudio = { id -> navigateTo("manage_coaching/$id") },
                        onRequireLogin = viewModel::requestLoginForAction
                    )
                }
                composable("emergency") {
                    val state by viewModel.uiState.collectAsState()
                    EmergencyScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onAddVillageDoctor = viewModel::addVillageDoctor,
                        onUpdateVillageDoctor = viewModel::updateVillageDoctor,
                        onDeleteVillageDoctor = viewModel::deleteVillageDoctor,
                        onAddEmergencyContact = viewModel::addEmergencyContact,
                        onUpdateEmergencyContact = viewModel::updateEmergencyContact,
                        onDeleteEmergencyContact = viewModel::deleteEmergencyContact
                    )
                }
                composable("mistri") {
                    val state by viewModel.uiState.collectAsState()
                    MistriScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onAddServiceProvider = viewModel::addServiceProvider,
                        onUpdateServiceProvider = viewModel::updateServiceProvider,
                        onDeleteServiceProvider = viewModel::deleteServiceProvider
                    )
                }
                composable("furniture") {
                    val state by viewModel.uiState.collectAsState()
                    FurnitureStoreScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onAddProduct = viewModel::addFurnitureProduct,
                        onUpdateProduct = viewModel::updateFurnitureProduct,
                        onDeleteProduct = viewModel::deleteFurnitureProduct,
                        onRequireLogin = viewModel::requestLoginForAction
                    )
                }
                composable("bazaar") {
                    val state by viewModel.uiState.collectAsState()
                    BazaarScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onAddBazaarItem = viewModel::addBazaarItem,
                        onUpdateBazaarItem = viewModel::updateBazaarItem,
                        onDeleteBazaarItem = viewModel::deleteBazaarItem,
                        onRequireLogin = viewModel::requestLoginForAction
                    )
                }
                composable("gallery") {
                    val state by viewModel.uiState.collectAsState()
                    GalleryScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onUploadPhoto = viewModel::uploadGalleryPhoto,
                        onToggleLike = viewModel::toggleGalleryLike,
                        onUpdatePhoto = viewModel::updateGalleryPhoto,
                        onDeletePhoto = viewModel::deleteGalleryPhoto
                    )
                }
                composable("stores") {
                    val state by viewModel.uiState.collectAsState()
                    VillageStoresScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onAddStore = viewModel::addVillageStore,
                        onUpdateStore = viewModel::updateStoreDetails,
                        onDeleteStore = viewModel::deleteVillageStore
                    )
                }
                composable("coordinators") {
                    val state by viewModel.uiState.collectAsState()
                    VillageCoordinatorsScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onAddCoordinator = viewModel::addVillageCoordinator,
                        onUpdateCoordinator = viewModel::updateCoordinatorDetails,
                        onDeleteCoordinator = viewModel::deleteVillageCoordinator
                    )
                }
            }
        }
    }

    // Global Guest Login Required Dialog — appears whenever a Guest attempts any action
    navState.loginPromptAction?.let { actionLabel ->
        val context = LocalContext.current
        val lang = navState.language
        AlertDialog(
            onDismissRequest = { if (!navState.isAuthLoading) viewModel.dismissLoginPrompt() },
            icon = {
                Icon(
                    imageVector = Icons.Filled.LockPerson,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    text = bi("लॉगिन ज़रूरी है", "Login Required").get(lang),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = bi(
                            "${actionLabel.hi} के लिए कृपया अपने Google अकाउंट से लॉगिन करें।",
                            "Please sign in with your Google account for ${actionLabel.en}."
                        ).get(lang),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val errText = navState.authError
                    if (errText != null) {
                        Text(
                            text = errText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        context.findLoginActivity()?.let(viewModel::signInWithGoogle)
                    },
                    enabled = !navState.isAuthLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1A73E8),
                        contentColor = Color.White
                    )
                ) {
                    if (navState.isAuthLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = bi("Google से लॉगिन करें", "Continue with Google").get(lang),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissLoginPrompt,
                    enabled = !navState.isAuthLoading
                ) {
                    Text(bi("बाद में", "Later").get(lang))
                }
            }
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    ChuhariVillageTheme {
        HomeScreen(
            uiState = VillageUiState(),
            onToggleLanguage = {},
            onNavigate = {}
        )
    }
}
