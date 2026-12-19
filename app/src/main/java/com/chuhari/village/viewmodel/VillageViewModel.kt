package com.chuhari.village.viewmodel

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chuhari.village.data.FirebaseRtdbRepository
import com.chuhari.village.data.VillagePreferences
import com.chuhari.village.data.VillageWeather
import com.chuhari.village.data.WeatherRepository
import com.chuhari.village.model.*
import com.chuhari.village.notifications.VillageFirebaseMessagingService
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class AuthNavState(
    val language: AppLanguage = AppLanguage.HINDI,
    val canEnterApp: Boolean = false,
    val showAdminPanel: Boolean = false,
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val loginPromptAction: BiText? = null
)

@Immutable
data class VillageUiState(
    val language: AppLanguage = AppLanguage.HINDI,
    val weather: VillageWeather? = null,
    val isWeatherLoading: Boolean = true,
    val session: UserSession? = null,
    val isGuestMode: Boolean = false,
    val loginPromptAction: BiText? = null,
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val isViewingAsNormalUser: Boolean = false,
    val knownUsers: List<KnownUserRecord> = emptyList(),
    val adminRecords: List<AdminRecord> = emptyList(),
    val vehicles: List<Vehicle> = emptyList(),
    val bookings: List<VehicleBooking> = emptyList(),
    val schools: List<School> = emptyList(),
    val complaints: List<Complaint> = emptyList(),
    val news: List<NewsItem> = emptyList(),
    val villageDoctors: List<VillageDoctor> = emptyList(),
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val serviceProviders: List<ServiceProvider> = emptyList(),
    val bazaarItems: List<BazaarItem> = emptyList(),
    val galleryPhotos: List<GalleryPhoto> = emptyList(),
    val villageAds: List<VillageAd> = emptyList(),
    val furnitureProducts: List<FurnitureProduct> = emptyList(),
    val villageStores: List<VillageStore> = emptyList(),
    val villageCoordinators: List<VillageCoordinator> = emptyList(),
    val coachingCenters: List<CoachingCenter> = emptyList(),
    val coachingInquiries: List<CoachingInquiry> = emptyList(),
    val schoolInquiries: List<CoachingInquiry> = emptyList(),
    val developerTeam: List<DeveloperTeamMember> = emptyList()
) {
    val isGuest: Boolean get() = isGuestMode && session == null
    val canEnterApp: Boolean get() = session != null || isGuestMode

    val myManagedCoordinators: List<VillageCoordinator>
        get() = villageCoordinators.filter { it.isManagedBy(session) }

    val isMukhiyaByCoordinator: Boolean
        get() = session != null && myManagedCoordinators.isNotEmpty()

    val isMukhiyaAccess: Boolean
        get() = session != null && (session.role == UserRole.MUKHIYA || isMukhiyaByCoordinator)

    val currentRole: UserRole
        get() {
            val base = session?.role ?: UserRole.CUSTOMER
            return if (base == UserRole.CUSTOMER && isMukhiyaByCoordinator) UserRole.MUKHIYA else base
        }

    val isAdminRole: Boolean get() = session != null && (currentRole == UserRole.ADMIN || currentRole == UserRole.SUPER_ADMIN)
    val showAdminPanel: Boolean get() = isAdminRole && !isViewingAsNormalUser

    // Live per-admin permissions synced in real time from Firebase `/admins` & `/users`
    val canManageAds: Boolean get() = session?.canManageAds == true
    val canUploadGallery: Boolean get() = session?.canUploadGallery == true
    val canAddStore: Boolean get() = session?.canAddStore == true
    val canManageCoordinators: Boolean get() = session?.canManageCoordinators == true
    val canAddDriver: Boolean get() = session?.canAddDriver == true
    val canAddSchool: Boolean get() = session?.canAddSchool == true
    val canManageComplaints: Boolean get() = session?.canManageComplaints == true || isMukhiyaByCoordinator

    val myManagedCoachings: List<CoachingCenter>
        get() = coachingCenters.filter { it.isManagedBy(session) }

    val myManagedSchools: List<School>
        get() = schools.filter { it.isManagedBy(session) }

    val myManagedStores: List<VillageStore>
        get() = villageStores.filter { it.isManagedBy(session) }

    val myManagedVehicles: List<Vehicle>
        get() = vehicles.filter { it.isOwnedBy(session) }

    val hasAnySwitchableDashboard: Boolean
        get() = isAdminRole || isMukhiyaAccess ||
            myManagedCoachings.isNotEmpty() ||
            myManagedSchools.isNotEmpty() ||
            myManagedStores.isNotEmpty() ||
            myManagedVehicles.isNotEmpty()
}

class VillageViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = VillagePreferences(application)
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val rtdb = FirebaseRtdbRepository()
    private val weatherRepo = WeatherRepository()

    private val _uiState = MutableStateFlow(VillageUiState(language = prefs.loadLanguage()))
    val uiState: StateFlow<VillageUiState> = _uiState.asStateFlow()

    // Lightweight auth/nav-only StateFlow so root App + Scaffold/BottomBar NEVER recompose when data lists or weather update!
    val authNavState: StateFlow<AuthNavState> = _uiState
        .map { s ->
            AuthNavState(
                language = s.language,
                canEnterApp = s.canEnterApp,
                showAdminPanel = s.showAdminPanel,
                isAuthLoading = s.isAuthLoading,
                authError = s.authError,
                loginPromptAction = s.loginPromptAction
            )
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AuthNavState(language = _uiState.value.language)
        )

    private var activeListenerUid: String? = null

    init {
        configureRtdbCallbacks()
        val currentUser = auth.currentUser
        if (currentUser != null) {
            onFirebaseUserSignedIn(currentUser)
        } else {
            // Check if a pending Google OAuth flow completed while Activity was recreated
            auth.pendingAuthResult
                ?.addOnSuccessListener { res ->
                    res.user?.let { onFirebaseUserSignedIn(it) }
                }
                ?.addOnFailureListener { e ->
                    _uiState.update { it.copy(isAuthLoading = false, authError = e.localizedMessage) }
                }
            // Start only the 4 fast Home listeners on startup; other sections lazy-load on navigation!
            startDataListeners(currentUid = "")
        }
        startLiveWeatherUpdates()
    }

    private fun configureRtdbCallbacks() {
        rtdb.configureCallbacks(
            FirebaseRtdbRepository.SectionCallbacks(
                onUsers = { list -> _uiState.update { if (it.knownUsers == list) it else it.copy(knownUsers = list) } },
                onAdmins = { list -> _uiState.update { if (it.adminRecords == list) it else it.copy(adminRecords = list) } },
                onVehicles = { list -> _uiState.update { if (it.vehicles == list) it else it.copy(vehicles = list) } },
                onBookings = { list -> _uiState.update { if (it.bookings == list) it else it.copy(bookings = list) } },
                onSchools = { list -> _uiState.update { if (it.schools == list) it else it.copy(schools = list) } },
                onSchoolInquiries = { list -> _uiState.update { if (it.schoolInquiries == list) it else it.copy(schoolInquiries = list) } },
                onCoachings = { list -> _uiState.update { if (it.coachingCenters == list) it else it.copy(coachingCenters = list) } },
                onCoachingInquiries = { list -> _uiState.update { if (it.coachingInquiries == list) it else it.copy(coachingInquiries = list) } },
                onComplaints = { list -> _uiState.update { if (it.complaints == list) it else it.copy(complaints = list) } },
                onNews = { list -> _uiState.update { if (it.news == list) it else it.copy(news = list) } },
                onStores = { list -> _uiState.update { if (it.villageStores == list) it else it.copy(villageStores = list) } },
                onCoordinators = { list -> _uiState.update { if (it.villageCoordinators == list) it else it.copy(villageCoordinators = list) } },
                onFurniture = { list -> _uiState.update { if (it.furnitureProducts == list) it else it.copy(furnitureProducts = list) } },
                onBazaar = { list -> _uiState.update { if (it.bazaarItems == list) it else it.copy(bazaarItems = list) } },
                onServices = { list -> _uiState.update { if (it.serviceProviders == list) it else it.copy(serviceProviders = list) } },
                onDoctors = { list -> _uiState.update { if (it.villageDoctors == list) it else it.copy(villageDoctors = list) } },
                onEmergency = { list -> _uiState.update { if (it.emergencyContacts == list) it else it.copy(emergencyContacts = list) } },
                onGallery = { list -> _uiState.update { if (it.galleryPhotos == list) it else it.copy(galleryPhotos = list) } },
                onAds = { list -> _uiState.update { if (it.villageAds == list) it else it.copy(villageAds = list) } },
                onDeveloperTeam = { list -> _uiState.update { if (it.developerTeam == list) it else it.copy(developerTeam = list) } }
            )
        )
    }

    /**
     * Lazily attaches live Firebase listeners ONLY for the screen currently opened.
     * Once attached, the section stays synced in real time with zero main-thread parsing.
     */
    fun ensureSectionLoaded(route: String) {
        when (route) {
            "home" -> {
                rtdb.ensureSection("news")
                rtdb.ensureSection("villageAds")
                rtdb.ensureSection("complaints")
                rtdb.ensureSection("bookings")
            }
            "travel" -> {
                rtdb.ensureSection("vehicles")
                rtdb.ensureSection("bookings")
            }
            "schools" -> {
                rtdb.ensureSection("schools")
                rtdb.ensureSection("schoolInquiries")
            }
            "coaching" -> {
                rtdb.ensureSection("coachings")
                rtdb.ensureSection("coachingInquiries")
            }
            "stores" -> rtdb.ensureSection("stores")
            "coordinators" -> rtdb.ensureSection("coordinators")
            "furniture" -> rtdb.ensureSection("furnitureProducts")
            "bazaar" -> rtdb.ensureSection("bazaarItems")
            "mistri" -> rtdb.ensureSection("serviceProviders")
            "emergency" -> {
                rtdb.ensureSection("villageDoctors")
                rtdb.ensureSection("emergencyContacts")
            }
            "gallery" -> rtdb.ensureSection("galleryPhotos")
            "news" -> rtdb.ensureSection("news")
            "complaints" -> rtdb.ensureSection("complaints")
            "profile" -> {
                rtdb.ensureSection("coordinators")
                rtdb.ensureSection("complaints")
                rtdb.ensureSection("vehicles")
                rtdb.ensureSection("bookings")
                rtdb.ensureSection("coachings")
                rtdb.ensureSection("coachingInquiries")
                rtdb.ensureSection("schools")
                rtdb.ensureSection("schoolInquiries")
                rtdb.ensureSection("stores")
                rtdb.ensureSection("developerTeam")
            }
            "developer_team" -> {
                rtdb.ensureSection("developerTeam")
            }
            "mukhiya_dashboard" -> {
                rtdb.ensureSection("complaints")
                rtdb.ensureSection("news")
                rtdb.ensureSection("coordinators")
            }
            "admin_home" -> {
                rtdb.ensureSection("users")
                rtdb.ensureSection("admins")
                rtdb.ensureSection("vehicles")
                rtdb.ensureSection("schools")
                rtdb.ensureSection("schoolInquiries")
                rtdb.ensureSection("coachings")
                rtdb.ensureSection("coachingInquiries")
                rtdb.ensureSection("complaints")
                rtdb.ensureSection("villageAds")
                rtdb.ensureSection("stores")
                rtdb.ensureSection("coordinators")
                rtdb.ensureSection("galleryPhotos")
                rtdb.ensureSection("news")
                rtdb.ensureSection("developerTeam")
            }
            else -> {
                if (route.startsWith("manage_coaching")) {
                    rtdb.ensureSection("coachings")
                    rtdb.ensureSection("coachingInquiries")
                } else if (route.startsWith("manage_school")) {
                    rtdb.ensureSection("schools")
                    rtdb.ensureSection("schoolInquiries")
                }
            }
        }
    }

    /**
     * Loads all searchable village sections lazily the first time the user uses the
     * Home Screen Global Search Bar (still 0ms main-thread impact thanks to background parsing!).
     */
    fun ensureAllSearchableLoaded() {
        listOf(
            "vehicles", "schools", "coachings", "stores", "coordinators",
            "furnitureProducts", "serviceProviders", "bazaarItems",
            "villageDoctors", "emergencyContacts", "news", "complaints"
        ).forEach(rtdb::ensureSection)
    }

    private fun startLiveWeatherUpdates() {
        viewModelScope.launch {
            while (true) {
                fetchWeatherOnce()
                delay(10 * 60 * 1000L) // Refresh every 10 minutes automatically
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            fetchWeatherOnce()
        }
    }

    private suspend fun fetchWeatherOnce() {
        _uiState.update { it.copy(isWeatherLoading = true) }
        val live = weatherRepo.fetchChuhariWeather()
        _uiState.update { state ->
            state.copy(
                weather = live ?: state.weather,
                isWeatherLoading = false
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        rtdb.clearAllListeners()
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.HINDI) AppLanguage.ENGLISH else AppLanguage.HINDI
        prefs.saveLanguage(next)
        _uiState.update { it.copy(language = next) }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    // ==================== GUEST MODE & LOGIN PROMPT ====================

    fun continueAsGuest() {
        _uiState.update {
            it.copy(
                isGuestMode = true,
                isAuthLoading = false,
                authError = null,
                loginPromptAction = null
            )
        }
        // Reuse already-running public listeners instead of tearing down & re-fetching 18 nodes!
        if (activeListenerUid == null) {
            startDataListeners(currentUid = "")
        }
    }

    fun requestLoginForAction(actionLabel: BiText) {
        _uiState.update { it.copy(loginPromptAction = actionLabel, authError = null) }
    }

    fun dismissLoginPrompt() {
        _uiState.update { it.copy(loginPromptAction = null) }
    }

    // ==================== GOOGLE-ONLY SIGN IN ====================

    fun signInWithGoogle(activity: Activity) {
        _uiState.update { it.copy(isAuthLoading = true, authError = null) }

        val webClientId = runCatching {
            activity.getString(com.chuhari.village.R.string.default_web_client_id).trim()
        }.getOrDefault("")

        if (webClientId.isNotBlank()) {
            // Official Google Sign-In bottom-sheet via Credential Manager (works even with no cached creds!)
            viewModelScope.launch {
                try {
                    val credentialManager = CredentialManager.create(activity)
                    val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                        .build()
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(signInWithGoogleOption)
                        .build()

                    val result = credentialManager.getCredential(activity, request)
                    val credential = result.credential
                    if (credential is CustomCredential &&
                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    ) {
                        val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                        val firebaseCred = GoogleAuthProvider.getCredential(googleToken.idToken, null)
                        auth.signInWithCredential(firebaseCred)
                            .addOnSuccessListener { authResult ->
                                val user = authResult.user
                                if (user != null) {
                                    onFirebaseUserSignedIn(user)
                                } else {
                                    _uiState.update { it.copy(isAuthLoading = false, authError = "Google sign-in returned empty user.") }
                                }
                            }
                            .addOnFailureListener { e ->
                                _uiState.update { it.copy(isAuthLoading = false, authError = e.localizedMessage ?: "Google sign-in failed. Please try again.") }
                            }
                    } else {
                        _uiState.update { it.copy(isAuthLoading = false, authError = "Invalid Google credential received.") }
                    }
                } catch (_: GetCredentialCancellationException) {
                    // User closed Google picker — reset loading state cleanly with no error
                    _uiState.update { it.copy(isAuthLoading = false, authError = null) }
                } catch (_: Exception) {
                    // Fallback to Firebase OAuthProvider Google Sign-In
                    signInWithGoogleOAuthFallback(activity)
                }
            }
        } else {
            // Fallback via Firebase OAuthProvider when web client ID isn't in google-services.json yet
            signInWithGoogleOAuthFallback(activity)
        }
    }

    private fun signInWithGoogleOAuthFallback(activity: Activity) {
        val pending = auth.pendingAuthResult
        if (pending != null) {
            pending
                .addOnSuccessListener { authResult ->
                    val user = authResult.user
                    if (user != null) onFirebaseUserSignedIn(user)
                    else _uiState.update { it.copy(isAuthLoading = false, authError = "Google sign-in failed.") }
                }
                .addOnFailureListener { e ->
                    _uiState.update { it.copy(isAuthLoading = false, authError = friendlyAuthError(e)) }
                }
            return
        }

        val provider = OAuthProvider.newBuilder("google.com")
            .addCustomParameter("prompt", "select_account")
            .build()
        auth.startActivityForSignInWithProvider(activity, provider)
            .addOnSuccessListener { authResult ->
                val user = authResult.user
                if (user != null) {
                    onFirebaseUserSignedIn(user)
                } else {
                    _uiState.update { it.copy(isAuthLoading = false, authError = "Google sign-in failed.") }
                }
            }
            .addOnFailureListener { e ->
                val msg = e.localizedMessage.orEmpty()
                if (msg.contains("canceled", ignoreCase = true) || msg.contains("cancelled", ignoreCase = true)) {
                    _uiState.update { it.copy(isAuthLoading = false, authError = null) }
                } else {
                    _uiState.update { it.copy(isAuthLoading = false, authError = friendlyAuthError(e)) }
                }
            }
    }

    private fun friendlyAuthError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        val lang = _uiState.value.language
        return when {
            raw.contains("network", ignoreCase = true) ->
                bi("इंटरनेट कनेक्शन जाँचें और दोबारा कोशिश करें।", "Please check your internet connection and try again.").get(lang)
            raw.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) || raw.contains("not enabled", ignoreCase = true) ->
                bi("Google लॉगिन अभी सक्रिय नहीं है। कृपया कुछ देर बाद प्रयास करें।", "Google Sign-In is not enabled yet in project settings.").get(lang)
            else -> raw.ifBlank {
                bi("Google लॉगिन पूरा नहीं हो सका। कृपया दोबारा प्रयास करें।", "Google Sign-In could not be completed. Please try again.").get(lang)
            }
        }
    }

    private fun onFirebaseUserSignedIn(firebaseUser: FirebaseUser) {
        _uiState.update { it.copy(isAuthLoading = true, authError = null) }

        rtdb.ensureUserAndListen(
            firebaseUser = firebaseUser,
            onSessionUpdated = { session ->
                val isStillAdmin = session.role == UserRole.ADMIN || session.role == UserRole.SUPER_ADMIN
                _uiState.update { state ->
                    state.copy(
                        session = session,
                        isViewingAsNormalUser = if (isStillAdmin) state.isViewingAsNormalUser else false,
                        isGuestMode = false,
                        loginPromptAction = null,
                        isAuthLoading = false,
                        authError = null
                    )
                }
            },
            onError = { err ->
                _uiState.update { it.copy(isAuthLoading = false, authError = err) }
            }
        )

        startDataListeners(currentUid = firebaseUser.uid)
        VillageFirebaseMessagingService.subscribeToVillageTopics()
    }

    private fun startDataListeners(currentUid: String) {
        if (activeListenerUid == currentUid) return
        activeListenerUid = currentUid
        rtdb.startHomeListeners(uid = currentUid)
        if (currentUid.isNotBlank()) {
            // Attach lightweight ownership/role listeners after initial render (parsed off main thread on Dispatchers.Default)
            viewModelScope.launch {
                delay(500)
                if (activeListenerUid != currentUid) return@launch
                listOf(
                    "coordinators",
                    "coachings",
                    "schools",
                    "stores",
                    "vehicles"
                ).forEach(rtdb::ensureSection)
            }
        }
    }

    fun logout() {
        rtdb.clearAllListeners()
        activeListenerUid = null
        auth.signOut()
        val prev = _uiState.value
        _uiState.value = VillageUiState(
            language = prev.language,
            weather = prev.weather,
            isWeatherLoading = prev.isWeatherLoading
        )
        startDataListeners(currentUid = "")
    }

    fun deleteAccount(onResult: (Boolean, BiText) -> Unit) {
        val user = auth.currentUser
        val session = _uiState.value.session
        if (user == null || session == null) {
            onResult(false, bi("कोई सक्रिय खाता नहीं मिला।", "No active account found."))
            return
        }
        val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
        val isRecentSignIn = lastSignIn > 0L && (System.currentTimeMillis() - lastSignIn) < 4 * 60 * 1000L
        if (!isRecentSignIn) {
            onResult(
                false,
                bi(
                    "सुरक्षा के लिए कृपया एक बार लॉगआउट करके दोबारा Google से लॉगिन करें, फिर खाता हटाएं।",
                    "For security, please sign out, sign back in with Google, and then tap Delete Account."
                )
            )
            return
        }
        rtdb.deleteUserProfileAndId(session.uid, session.userId) { rtdbOk ->
            if (!rtdbOk) {
                onResult(
                    false,
                    bi("खाता डेटा हटाने में समस्या आई। कृपया इंटरनेट जांचकर पुनः प्रयास करें।", "Could not remove account data. Please check your connection and try again.")
                )
                return@deleteUserProfileAndId
            }
            user.delete()
                .addOnSuccessListener {
                    rtdb.clearAllListeners()
                    activeListenerUid = null
                    val prev = _uiState.value
                    _uiState.value = VillageUiState(
                        language = prev.language,
                        weather = prev.weather,
                        isWeatherLoading = prev.isWeatherLoading
                    )
                    startDataListeners(currentUid = "")
                    onResult(
                        true,
                        bi("आपका खाता और प्रोफ़ाइल डेटा हमेशा के लिए हटा दिया गया है।", "Your account and profile data have been permanently deleted.")
                    )
                }
                .addOnFailureListener {
                    onResult(
                        false,
                        bi(
                            "सुरक्षा के लिए कृपया एक बार लॉगआउट करके दोबारा Google से लॉगिन करें, फिर पुनः प्रयास करें।",
                            "Please sign out and sign back in with Google to finish deleting your account."
                        )
                    )
                }
        }
    }

    fun setAdminNormalUserView(asNormalUser: Boolean) {
        if (!_uiState.value.isAdminRole) {
            _uiState.update { it.copy(isViewingAsNormalUser = false) }
            return
        }
        _uiState.update { it.copy(isViewingAsNormalUser = asNormalUser) }
    }

    fun updateProfileDetails(name: String, phone: String, wardAddress: String): Boolean {
        val session = _uiState.value.session ?: return false
        rtdb.updateUserProfile(
            uid = session.uid,
            name = name.trim().ifBlank { session.name },
            phone = phone.trim(),
            wardAddress = wardAddress.trim().ifBlank { session.wardAddress }
        )
        return true
    }

    // ==================== SUPER ADMIN: PROMOTE & MANAGE ADMINS (LIVE RTDB) ====================

    fun promoteUserRole(
        targetUserId: String,
        newRole: UserRole,
        permissions: AdminPermissions = AdminPermissions(),
        onComplete: (Boolean, BiText) -> Unit
    ) {
        if (_uiState.value.currentRole != UserRole.SUPER_ADMIN) {
            onComplete(false, bi("केवल Super Admin ही रोल प्रमोट कर सकते हैं।", "Only Super Admin can promote user roles."))
            return
        }
        val by = _uiState.value.session?.email?.ifBlank { _uiState.value.session?.name.orEmpty() }.orEmpty()
        rtdb.promoteUserRoleByUserId(targetUserId, newRole, by, permissions, onComplete)
    }

    fun updateAdminPermissions(
        targetUid: String,
        permissions: AdminPermissions,
        onComplete: (Boolean, BiText) -> Unit
    ) {
        if (_uiState.value.currentRole != UserRole.SUPER_ADMIN) {
            onComplete(false, bi("केवल Super Admin ही एक्सेस बदल सकते हैं।", "Only Super Admin can modify admin access."))
            return
        }
        rtdb.updateAdminPermissions(targetUid, permissions, onComplete)
    }

    fun changeAdminRole(
        targetUid: String,
        newRole: UserRole,
        onComplete: (Boolean, BiText) -> Unit
    ) {
        if (_uiState.value.currentRole != UserRole.SUPER_ADMIN) {
            onComplete(false, bi("केवल Super Admin ही रोल बदल सकते हैं।", "Only Super Admin can change roles."))
            return
        }
        val by = _uiState.value.session?.email?.ifBlank { _uiState.value.session?.name.orEmpty() }.orEmpty()
        rtdb.applyRoleAndAdminRecord(targetUid, newRole, by, AdminPermissions(), onComplete)
    }

    // ==================== TRAVEL & VEHICLES (RTDB) ====================

    fun bookVehicle(
        vehicle: Vehicle,
        pickup: String,
        drop: String,
        dateTime: String,
        passengerName: String,
        notes: String
    ): VehicleBooking {
        val lang = _uiState.value.language
        val bookingId = "CH-TRV-${System.currentTimeMillis() % 100000}"
        val now = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
        val booking = VehicleBooking(
            id = bookingId,
            vehicleId = vehicle.id,
            vehicleName = vehicle.name.get(lang),
            driverName = vehicle.driverName.get(lang),
            driverPhone = vehicle.phone,
            pickup = pickup.trim(),
            drop = drop.trim(),
            dateTime = dateTime.trim(),
            passengerName = passengerName.trim(),
            notes = notes.trim(),
            createdAt = now
        )
        rtdb.saveBooking(booking)
        return booking
    }

    fun registerMyVehicle(
        vehicleName: String,
        type: VehicleType,
        driverName: String,
        phone: String,
        rateLabel: String,
        capacity: String,
        vehicleNumber: String,
        note: String
    ): Vehicle {
        val currentSession = _uiState.value.session
        val autoApproved = _uiState.value.canAddDriver
        val cleanV = vehicleName.trim()
        val cleanD = driverName.trim()
        val cleanRate = rateLabel.trim()
        val cleanCap = capacity.trim().ifBlank { "4 सवारी" }
        val cleanNote = note.trim().ifBlank { "चुहड़ी गाँव में उपलब्ध" }
        val vehicle = Vehicle(
            id = "veh_${System.currentTimeMillis()}",
            name = bi(cleanV, cleanV),
            type = type,
            driverName = bi(cleanD, cleanD),
            phone = phone.trim(),
            rateLabel = bi(cleanRate, cleanRate),
            capacity = bi(cleanCap, cleanCap),
            rating = 4.9f,
            tripsCount = 0,
            isAvailable = true,
            vehicleNumber = vehicleNumber.trim().ifBlank { "BR-22" },
            specialNote = bi(cleanNote, cleanNote),
            approvalStatus = if (autoApproved) VehicleApprovalStatus.APPROVED else VehicleApprovalStatus.PENDING,
            ownerName = currentSession?.name?.trim().orEmpty().ifBlank { cleanD },
            ownerPhone = currentSession?.phone?.trim().orEmpty().ifBlank { phone.trim() },
            managerUserId = currentSession?.userId.orEmpty()
        )
        rtdb.saveVehicle(vehicle)
        return vehicle
    }

    fun approveVehicle(vehicleId: String): Boolean {
        if (!_uiState.value.canAddDriver) return false
        rtdb.updateVehicleFields(vehicleId, mapOf("approvalStatus" to VehicleApprovalStatus.APPROVED.name))
        return true
    }

    fun rejectVehicle(vehicleId: String): Boolean {
        if (!_uiState.value.canAddDriver) return false
        rtdb.updateVehicleFields(vehicleId, mapOf("approvalStatus" to VehicleApprovalStatus.REJECTED.name))
        return true
    }

    fun toggleVehicleAvailability(vehicleId: String): Boolean {
        val target = _uiState.value.vehicles.find { it.id == vehicleId } ?: return false
        if (!canManageVehicle(target)) return false
        rtdb.updateVehicleFields(vehicleId, mapOf("isAvailable" to !target.isAvailable))
        return true
    }

    fun updateMyVehicle(
        vehicleId: String,
        vehicleName: String,
        type: VehicleType,
        driverName: String,
        phone: String,
        rateLabel: String,
        capacity: String,
        vehicleNumber: String,
        note: String
    ): Boolean {
        val target = _uiState.value.vehicles.find { it.id == vehicleId } ?: return false
        if (!canManageVehicle(target)) return false
        rtdb.updateVehicleFields(
            vehicleId,
            mapOf(
                "name" to vehicleName.trim(),
                "type" to type.name,
                "driverName" to driverName.trim(),
                "phone" to phone.trim(),
                "rateLabel" to rateLabel.trim(),
                "capacity" to capacity.trim().ifBlank { target.capacity.hi },
                "vehicleNumber" to vehicleNumber.trim().ifBlank { target.vehicleNumber },
                "specialNote" to note.trim().ifBlank { target.specialNote.hi }
            )
        )
        return true
    }

    fun deleteMyVehicle(vehicleId: String): Boolean {
        val target = _uiState.value.vehicles.find { it.id == vehicleId } ?: return false
        if (!canManageVehicle(target)) return false
        rtdb.deleteVehicle(vehicleId)
        return true
    }

    private fun canManageVehicle(vehicle: Vehicle): Boolean {
        val state = _uiState.value
        return state.canAddDriver || vehicle.isOwnedBy(state.session)
    }

    // ==================== SCHOOLS (RTDB) ====================

    private fun normalizeManagerRef(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.contains("@")) trimmed.lowercase() else trimmed.uppercase()
    }

    fun addSchool(
        name: String,
        category: SchoolCategory,
        medium: String,
        classes: String,
        feeRange: String,
        address: String,
        principalName: String,
        phone: String,
        facilitiesCsv: String,
        managerUserId: String = ""
    ): Boolean {
        if (!_uiState.value.canAddSchool) return false
        val facs = facilitiesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { bi(it, it) }
        val school = School(
            id = "sch_${System.currentTimeMillis()}",
            name = bi(name.trim(), name.trim()),
            category = category,
            medium = bi(medium.trim(), medium.trim()),
            classes = bi(classes.trim(), classes.trim()),
            feeRange = bi(feeRange.trim(), feeRange.trim()),
            address = bi(address.trim(), address.trim()),
            principalName = bi(principalName.trim(), principalName.trim()),
            phone = phone.trim(),
            facilities = facs,
            reviews = emptyList(),
            managerUserId = normalizeManagerRef(managerUserId)
        )
        rtdb.saveSchool(school)
        return true
    }

    fun addSchoolReview(
        schoolId: String,
        reviewerName: String,
        relation: BiText,
        rating: Int,
        comment: String
    ) {
        if (_uiState.value.session == null) {
            requestLoginForAction(bi("स्कूल का रिव्यू लिखने", "writing a school review"))
            return
        }
        val today = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val review = SchoolReview(
            id = "rev_${System.currentTimeMillis()}",
            reviewerName = reviewerName.trim(),
            relation = relation,
            rating = rating.coerceIn(1, 5),
            comment = comment.trim(),
            date = today
        )
        rtdb.addSchoolReview(schoolId, review)
    }

    fun addSchoolTopper(
        schoolId: String,
        photoUri: Uri?,
        studentName: String,
        marks: String,
        examAndYear: String,
        achievement: String,
        imageUrl: String = ""
    ): Boolean {
        val school = _uiState.value.schools.find { it.id == schoolId }
        val allowed = _uiState.value.canAddSchool || (school?.isManagedBy(_uiState.value.session) == true)
        if (!allowed) return false
        val cleanUrl = imageUrl.trim()
        val savedPhoto = when {
            cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true) -> cleanUrl
            photoUri != null -> saveResizedImageToInternalStorage(photoUri, "school_toppers")
            else -> null
        }
        val topper = CoachingTopper(
            id = "stop_${System.currentTimeMillis()}",
            studentName = bi(studentName.trim(), studentName.trim()),
            marks = marks.trim(),
            examAndYear = bi(examAndYear.trim(), examAndYear.trim()),
            achievement = bi(achievement.trim().ifBlank { marks.trim() }, achievement.trim().ifBlank { marks.trim() }),
            photoPath = savedPhoto,
            accentHex = 0xFF156B45
        )
        rtdb.addTopper("schools", schoolId, topper)
        return true
    }

    fun deleteSchoolTopper(schoolId: String, topperId: String): Boolean {
        val school = _uiState.value.schools.find { it.id == schoolId } ?: return false
        val allowed = _uiState.value.canAddSchool || school.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        rtdb.deleteTopper("schools", schoolId, topperId)
        return true
    }

    fun deleteSchoolInquiry(inquiryId: String): Boolean {
        val q = _uiState.value.schoolInquiries.find { it.id == inquiryId } ?: return false
        val targetSchool = _uiState.value.schools.find { it.id == q.coachingId }
        val allowed = _uiState.value.canAddSchool || (targetSchool?.isManagedBy(_uiState.value.session) == true)
        if (!allowed) return false
        rtdb.deleteInquiry("schoolInquiries", inquiryId)
        return true
    }

    fun submitSchoolInquiry(
        school: School,
        type: CoachingInquiryType,
        studentName: String,
        parentName: String,
        studentClass: String,
        phone: String,
        preferredTimeOrBatch: String,
        notes: String
    ): CoachingInquiry {
        val lang = _uiState.value.language
        val prefix = if (type == CoachingInquiryType.ADMISSION) "CH-SADM" else "CH-SCB"
        val id = "$prefix-${System.currentTimeMillis() % 100000}"
        val now = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
        val inquiry = CoachingInquiry(
            id = id,
            coachingId = school.id,
            coachingName = school.name.get(lang),
            type = type,
            studentName = studentName.trim(),
            parentName = parentName.trim(),
            studentClass = studentClass.trim(),
            phone = phone.trim(),
            preferredTimeOrBatch = preferredTimeOrBatch.trim(),
            notes = notes.trim(),
            date = now,
            status = CoachingInquiryStatus.NEW
        )
        rtdb.saveInquiry("schoolInquiries", inquiry)
        return inquiry
    }

    fun updateSchoolInquiryStatus(inquiryId: String, newStatus: CoachingInquiryStatus): Boolean {
        val q = _uiState.value.schoolInquiries.find { it.id == inquiryId } ?: return false
        val targetSchool = _uiState.value.schools.find { it.id == q.coachingId }
        val allowed = _uiState.value.canAddSchool || (targetSchool?.isManagedBy(_uiState.value.session) == true)
        if (!allowed) return false
        rtdb.updateInquiryStatus("schoolInquiries", inquiryId, newStatus)
        return true
    }

    // ==================== COACHING CENTERS (RTDB) ====================

    fun addCoachingCenter(
        name: String,
        ownerName: String,
        category: CoachingCategory,
        subjects: String,
        classes: String,
        feeRange: String,
        timing: String,
        address: String,
        phone: String,
        highlightsCsv: String,
        managerUserId: String = ""
    ): Boolean {
        if (!_uiState.value.canAddSchool) return false
        val highs = highlightsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { bi(it, it) }
        val center = CoachingCenter(
            id = "coach_${System.currentTimeMillis()}",
            name = bi(name.trim(), name.trim()),
            ownerName = bi(ownerName.trim(), ownerName.trim()),
            category = category,
            subjects = bi(subjects.trim().ifBlank { "सभी विषय" }, subjects.trim().ifBlank { "All Subjects" }),
            classes = bi(classes.trim().ifBlank { "कक्षा 6–12" }, classes.trim().ifBlank { "Class 6–12" }),
            feeRange = bi(feeRange.trim().ifBlank { "संपर्क करें" }, feeRange.trim().ifBlank { "Contact" }),
            timing = bi(timing.trim().ifBlank { "सुबह व शाम बैच" }, timing.trim().ifBlank { "Morning & Evening" }),
            address = bi(address.trim().ifBlank { "चुहड़ी गाँव" }, address.trim().ifBlank { "Chuhari" }),
            phone = phone.trim(),
            highlights = highs,
            toppers = emptyList(),
            managerUserId = normalizeManagerRef(managerUserId)
        )
        rtdb.saveCoaching(center)
        return true
    }

    fun addCoachingTopper(
        coachingId: String,
        photoUri: Uri?,
        studentName: String,
        marks: String,
        examAndYear: String,
        achievement: String,
        imageUrl: String = ""
    ): Boolean {
        val coaching = _uiState.value.coachingCenters.find { it.id == coachingId }
        val allowed = _uiState.value.canAddSchool || (coaching?.isManagedBy(_uiState.value.session) == true)
        if (!allowed) return false
        val cleanUrl = imageUrl.trim()
        val savedPhoto = when {
            cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true) -> cleanUrl
            photoUri != null -> saveResizedImageToInternalStorage(photoUri, "coaching_toppers")
            else -> null
        }
        val topper = CoachingTopper(
            id = "top_${System.currentTimeMillis()}",
            studentName = bi(studentName.trim(), studentName.trim()),
            marks = marks.trim(),
            examAndYear = bi(examAndYear.trim(), examAndYear.trim()),
            achievement = bi(achievement.trim().ifBlank { marks.trim() }, achievement.trim().ifBlank { marks.trim() }),
            photoPath = savedPhoto,
            accentHex = 0xFFE07314
        )
        rtdb.addTopper("coachings", coachingId, topper)
        return true
    }

    fun deleteCoachingTopper(coachingId: String, topperId: String): Boolean {
        val coaching = _uiState.value.coachingCenters.find { it.id == coachingId } ?: return false
        val allowed = _uiState.value.canAddSchool || coaching.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        rtdb.deleteTopper("coachings", coachingId, topperId)
        return true
    }

    fun deleteCoachingInquiry(inquiryId: String): Boolean {
        val q = _uiState.value.coachingInquiries.find { it.id == inquiryId } ?: return false
        val targetCoaching = _uiState.value.coachingCenters.find { it.id == q.coachingId }
        val allowed = _uiState.value.canAddSchool || (targetCoaching?.isManagedBy(_uiState.value.session) == true)
        if (!allowed) return false
        rtdb.deleteInquiry("coachingInquiries", inquiryId)
        return true
    }

    fun submitCoachingInquiry(
        coaching: CoachingCenter,
        type: CoachingInquiryType,
        studentName: String,
        parentName: String,
        studentClass: String,
        phone: String,
        preferredTimeOrBatch: String,
        notes: String
    ): CoachingInquiry {
        val lang = _uiState.value.language
        val prefix = if (type == CoachingInquiryType.ADMISSION) "CH-ADM" else "CH-CB"
        val id = "$prefix-${System.currentTimeMillis() % 100000}"
        val now = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
        val inquiry = CoachingInquiry(
            id = id,
            coachingId = coaching.id,
            coachingName = coaching.name.get(lang),
            type = type,
            studentName = studentName.trim(),
            parentName = parentName.trim(),
            studentClass = studentClass.trim(),
            phone = phone.trim(),
            preferredTimeOrBatch = preferredTimeOrBatch.trim(),
            notes = notes.trim(),
            date = now,
            status = CoachingInquiryStatus.NEW
        )
        rtdb.saveInquiry("coachingInquiries", inquiry)
        return inquiry
    }

    fun updateCoachingInquiryStatus(inquiryId: String, newStatus: CoachingInquiryStatus): Boolean {
        val q = _uiState.value.coachingInquiries.find { it.id == inquiryId } ?: return false
        val targetCoaching = _uiState.value.coachingCenters.find { it.id == q.coachingId }
        val allowed = _uiState.value.canAddSchool || (targetCoaching?.isManagedBy(_uiState.value.session) == true)
        if (!allowed) return false
        rtdb.updateInquiryStatus("coachingInquiries", inquiryId, newStatus)
        return true
    }

    fun assignCoachingManager(coachingId: String, userIdOrEmail: String): Boolean {
        if (!_uiState.value.canAddSchool) return false
        rtdb.updateCoachingFields(coachingId, mapOf("managerUserId" to normalizeManagerRef(userIdOrEmail)))
        return true
    }

    fun assignSchoolManager(schoolId: String, userIdOrEmail: String): Boolean {
        if (!_uiState.value.canAddSchool) return false
        rtdb.updateSchoolFields(schoolId, mapOf("managerUserId" to normalizeManagerRef(userIdOrEmail)))
        return true
    }

    fun assignStoreManager(storeId: String, userIdOrEmail: String): Boolean {
        if (!_uiState.value.canAddStore) return false
        rtdb.updateStoreFields(storeId, mapOf("managerUserId" to normalizeManagerRef(userIdOrEmail)))
        return true
    }

    fun assignCoordinatorManager(coordinatorId: String, userIdOrEmail: String): Boolean {
        if (!_uiState.value.canManageCoordinators) return false
        val normalized = normalizeManagerRef(userIdOrEmail)
        rtdb.updateCoordinatorFields(coordinatorId, mapOf("managerUserId" to normalized))
        return true
    }

    fun assignVehicleManager(vehicleId: String, userIdOrEmail: String): Boolean {
        if (!_uiState.value.canAddDriver) return false
        rtdb.updateVehicleFields(vehicleId, mapOf("managerUserId" to normalizeManagerRef(userIdOrEmail)))
        return true
    }

    fun updateSchoolDetails(
        schoolId: String,
        name: String,
        principalName: String,
        phone: String,
        feeRange: String,
        address: String,
        category: SchoolCategory? = null,
        medium: String? = null,
        classes: String? = null,
        timing: String? = null,
        facilitiesCsv: String? = null,
        notice: String? = null,
        admissionOpen: Boolean? = null
    ): Boolean {
        val target = _uiState.value.schools.find { it.id == schoolId } ?: return false
        val allowed = _uiState.value.canAddSchool || target.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        val updates = mutableMapOf<String, Any>(
            "name" to name.trim().ifBlank { target.name.hi },
            "principalName" to principalName.trim().ifBlank { target.principalName.hi },
            "phone" to phone.trim().ifBlank { target.phone },
            "feeRange" to feeRange.trim().ifBlank { target.feeRange.hi },
            "address" to address.trim().ifBlank { target.address.hi }
        )
        if (category != null) updates["category"] = category.name
        if (medium != null) updates["medium"] = medium.trim()
        if (classes != null) updates["classes"] = classes.trim()
        if (timing != null) updates["timing"] = timing.trim()
        if (facilitiesCsv != null) updates["facilities"] = facilitiesCsv.trim()
        if (notice != null) updates["notice"] = notice.trim()
        if (admissionOpen != null) updates["admissionOpen"] = admissionOpen
        rtdb.updateSchoolFields(schoolId, updates)
        return true
    }

    fun toggleSchoolAdmissionOpen(schoolId: String, isOpen: Boolean): Boolean {
        val target = _uiState.value.schools.find { it.id == schoolId } ?: return false
        val allowed = _uiState.value.canAddSchool || target.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        rtdb.updateSchoolFields(schoolId, mapOf("admissionOpen" to isOpen))
        return true
    }

    fun updateSchoolNotice(schoolId: String, notice: String): Boolean {
        val target = _uiState.value.schools.find { it.id == schoolId } ?: return false
        val allowed = _uiState.value.canAddSchool || target.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        rtdb.updateSchoolFields(schoolId, mapOf("notice" to notice.trim()))
        return true
    }

    fun updateStoreDetails(
        storeId: String,
        storeName: String,
        phone: String,
        timing: String,
        itemsSummary: String,
        hasHomeDelivery: Boolean,
        category: StoreCategory? = null,
        ownerName: String? = null,
        address: String? = null,
        photoUri: Uri? = null,
        photoUrl: String? = null,
        managerUserId: String? = null
    ): Boolean {
        val target = _uiState.value.villageStores.find { it.id == storeId } ?: return false
        val allowed = _uiState.value.canAddStore || target.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        val updates = mutableMapOf<String, Any>(
            "storeName" to storeName.trim().ifBlank { target.storeName.hi },
            "phone" to phone.trim().ifBlank { target.phone },
            "timing" to timing.trim().ifBlank { target.timing.hi },
            "itemsSummary" to itemsSummary.trim().ifBlank { target.itemsSummary.hi },
            "hasHomeDelivery" to hasHomeDelivery
        )
        if (category != null) updates["category"] = category.name
        if (ownerName != null) updates["ownerName"] = ownerName.trim().ifBlank { target.ownerName.hi }
        if (address != null) updates["address"] = address.trim().ifBlank { target.address.hi }
        if (managerUserId != null && _uiState.value.canAddStore) {
            updates["managerUserId"] = normalizeManagerRef(managerUserId)
        }
        val cleanUrl = photoUrl?.trim().orEmpty()
        if (cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true)) {
            updates["ownerPhotoPath"] = cleanUrl
            updates["imageUrl"] = cleanUrl
        } else if (photoUri != null) {
            saveResizedImageToInternalStorage(photoUri, "store_owners")?.let { saved ->
                updates["ownerPhotoPath"] = saved
            }
        }
        rtdb.updateStoreFields(storeId, updates)
        return true
    }

    fun updateCoordinatorDetails(
        coordinatorId: String,
        name: String,
        phone: String,
        address: String,
        officeTiming: String,
        responsibilities: String,
        position: String? = null,
        roleType: CoordinatorRoleType? = null,
        photoUri: Uri? = null,
        photoUrl: String? = null,
        managerUserId: String? = null
    ): Boolean {
        val target = _uiState.value.villageCoordinators.find { it.id == coordinatorId } ?: return false
        val allowed = _uiState.value.canManageCoordinators || target.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        val updates = mutableMapOf<String, Any>(
            "name" to name.trim().ifBlank { target.name.hi },
            "phone" to phone.trim().ifBlank { target.phone },
            "address" to address.trim().ifBlank { target.address.hi },
            "officeTiming" to officeTiming.trim().ifBlank { target.officeTiming.hi },
            "responsibilities" to responsibilities.trim().ifBlank { target.responsibilities.hi }
        )
        if (position != null) updates["position"] = position.trim().ifBlank { target.position.hi }
        if (roleType != null) updates["roleType"] = roleType.name
        if (managerUserId != null && _uiState.value.canManageCoordinators) {
            updates["managerUserId"] = normalizeManagerRef(managerUserId)
        }
        val cleanUrl = photoUrl?.trim().orEmpty()
        if (cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true)) {
            updates["photoPath"] = cleanUrl
            updates["imageUrl"] = cleanUrl
        } else if (photoUri != null) {
            saveResizedImageToInternalStorage(photoUri, "coordinators")?.let { saved ->
                updates["photoPath"] = saved
            }
        }
        rtdb.updateCoordinatorFields(coordinatorId, updates)
        return true
    }

    fun updateCoachingDetails(
        coachingId: String,
        name: String,
        ownerName: String,
        phone: String,
        timing: String,
        feeRange: String,
        subjects: String,
        address: String,
        category: CoachingCategory? = null,
        classes: String? = null,
        highlightsCsv: String? = null,
        notice: String? = null,
        admissionOpen: Boolean? = null
    ): Boolean {
        val target = _uiState.value.coachingCenters.find { it.id == coachingId } ?: return false
        val allowed = _uiState.value.canAddSchool || target.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        val updates = mutableMapOf<String, Any>(
            "name" to name.trim().ifBlank { target.name.hi },
            "ownerName" to ownerName.trim().ifBlank { target.ownerName.hi },
            "phone" to phone.trim().ifBlank { target.phone },
            "timing" to timing.trim().ifBlank { target.timing.hi },
            "feeRange" to feeRange.trim().ifBlank { target.feeRange.hi },
            "subjects" to subjects.trim().ifBlank { target.subjects.hi },
            "address" to address.trim().ifBlank { target.address.hi }
        )
        if (category != null) updates["category"] = category.name
        if (classes != null) updates["classes"] = classes.trim()
        if (highlightsCsv != null) updates["highlights"] = highlightsCsv.trim()
        if (notice != null) updates["notice"] = notice.trim()
        if (admissionOpen != null) updates["admissionOpen"] = admissionOpen
        rtdb.updateCoachingFields(coachingId, updates)
        return true
    }

    fun toggleCoachingAdmissionOpen(coachingId: String, isOpen: Boolean): Boolean {
        val target = _uiState.value.coachingCenters.find { it.id == coachingId } ?: return false
        val allowed = _uiState.value.canAddSchool || target.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        rtdb.updateCoachingFields(coachingId, mapOf("admissionOpen" to isOpen))
        return true
    }

    fun updateCoachingNotice(coachingId: String, notice: String): Boolean {
        val target = _uiState.value.coachingCenters.find { it.id == coachingId } ?: return false
        val allowed = _uiState.value.canAddSchool || target.isManagedBy(_uiState.value.session)
        if (!allowed) return false
        rtdb.updateCoachingFields(coachingId, mapOf("notice" to notice.trim()))
        return true
    }

    fun uploadInstitutePhoto(
        ownerId: String,
        isSchool: Boolean,
        imageUri: Uri?,
        caption: String,
        imageUrl: String = ""
    ): Boolean {
        val allowed = _uiState.value.canAddSchool ||
            (!isSchool && _uiState.value.coachingCenters.any { it.id == ownerId && it.isManagedBy(_uiState.value.session) }) ||
            (isSchool && _uiState.value.schools.any { it.id == ownerId && it.isManagedBy(_uiState.value.session) })
        if (!allowed) return false
        val cleanUrl = imageUrl.trim()
        val savedPath = when {
            cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true) -> cleanUrl
            imageUri != null -> saveResizedImageToInternalStorage(imageUri, "institute_photos") ?: return false
            else -> return false
        }
        val today = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val cleanCap = caption.trim().ifBlank { if (isSchool) "स्कूल फ़ोटो" else "कोचिंग फ़ोटो" }
        val photo = InstitutePhoto(
            id = "iph_${System.currentTimeMillis()}",
            caption = bi(cleanCap, cleanCap),
            localImagePath = savedPath,
            accentHex = if (isSchool) 0xFF6A1B9A else 0xFF1565C0,
            dateLabel = today
        )
        rtdb.addInstitutePhoto(if (isSchool) "schools" else "coachings", ownerId, photo)
        return true
    }

    fun deleteInstitutePhoto(ownerId: String, isSchool: Boolean, photoId: String): Boolean {
        val allowed = _uiState.value.canAddSchool ||
            (!isSchool && _uiState.value.coachingCenters.any { it.id == ownerId && it.isManagedBy(_uiState.value.session) }) ||
            (isSchool && _uiState.value.schools.any { it.id == ownerId && it.isManagedBy(_uiState.value.session) })
        if (!allowed) return false
        rtdb.deleteInstitutePhoto(if (isSchool) "schools" else "coachings", ownerId, photoId)
        return true
    }

    // ==================== COMPLAINTS (RTDB) ====================

    fun submitComplaint(
        title: String,
        description: String,
        category: ComplaintCategory,
        wardLocation: String,
        reporterName: String,
        reporterPhone: String
    ): Complaint {
        val id = "CH-CMP-${System.currentTimeMillis() % 100000}"
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val complaint = Complaint(
            id = id,
            title = title.trim(),
            description = description.trim(),
            category = category,
            wardLocation = wardLocation.trim(),
            reporterName = reporterName.trim(),
            reporterPhone = reporterPhone.trim(),
            status = ComplaintStatus.SUBMITTED,
            date = dateStr,
            upvotes = 1,
            isUpvoted = true,
            officialRemark = bi("आपकी शिकायत मुखिया जी के डेस्क पर भेज दी गई है।", "Sent to Mukhiya desk.")
        )
        rtdb.saveComplaint(complaint, _uiState.value.session?.uid.orEmpty())
        return complaint
    }

    fun updateComplaintAction(complaintId: String, newStatus: ComplaintStatus, officialRemark: String): Boolean {
        if (!_uiState.value.canManageComplaints) return false
        rtdb.updateComplaintAction(complaintId, newStatus, officialRemark.trim())
        return true
    }

    fun toggleComplaintUpvote(complaintId: String) {
        val uid = _uiState.value.session?.uid.orEmpty()
        if (uid.isBlank()) {
            requestLoginForAction(bi("शिकायत का समर्थन करने", "supporting a complaint"))
            return
        }
        val c = _uiState.value.complaints.find { it.id == complaintId } ?: return
        rtdb.toggleComplaintUpvote(complaintId, uid, c.isUpvoted)
    }

    // ==================== NEWS & MUKHIYA NOTICE (RTDB) ====================

    fun postVillageNews(
        title: String,
        fullBody: String,
        category: NewsCategory,
        posterName: String,
        shopOrOrgName: String,
        contactPhone: String,
        location: String
    ): NewsItem {
        val cleanTitle = title.trim()
        val cleanBody = fullBody.trim()
        val summaryStr = if (cleanBody.length > 130) cleanBody.take(127) + "..." else cleanBody
        val now = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
        val authorName = posterName.trim().ifBlank { _uiState.value.session?.name ?: "ग्रामवासी" }
        val item = NewsItem(
            id = "news_${System.currentTimeMillis()}",
            title = bi(cleanTitle, cleanTitle),
            summary = bi(summaryStr, summaryStr),
            fullBody = bi(cleanBody, cleanBody),
            category = category,
            dateLabel = bi(now, now),
            author = bi(authorName, authorName),
            isBreaking = false,
            shopOrOrgName = shopOrOrgName.trim(),
            contactPhone = contactPhone.trim(),
            location = location.trim().ifBlank { "चुहड़ी गाँव" }
        )
        prefs.markNewsAsSeen(item.id, VillagePreferences.newsSignature(cleanTitle, cleanBody, false))
        rtdb.saveNews(item)
        return item
    }

    fun postMukhiyaNotice(title: String, details: String): NewsItem {
        val session = _uiState.value.session
        val cleanTitle = title.trim()
        val cleanBody = details.trim()
        val summaryStr = if (cleanBody.length > 130) cleanBody.take(127) + "..." else cleanBody
        val now = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
        val authorName = session?.name?.ifBlank { "मुखिया जी" } ?: "मुखिया जी"
        val item = NewsItem(
            id = "notice_${System.currentTimeMillis()}",
            title = bi(cleanTitle, cleanTitle),
            summary = bi(summaryStr, summaryStr),
            fullBody = bi(cleanBody, cleanBody),
            category = NewsCategory.PANCHAYAT,
            dateLabel = bi("मुखिया नोटिस • $now", "Mukhiya Notice • $now"),
            author = bi("$authorName (मुखिया)", "$authorName (Mukhiya)"),
            isBreaking = true,
            shopOrOrgName = "ग्राम पंचायत कार्यालय, चुहड़ी",
            contactPhone = session?.phone.orEmpty(),
            location = "पंचायत भवन, चुहड़ी"
        )
        prefs.markNewsAsSeen(item.id, VillagePreferences.newsSignature(cleanTitle, cleanBody, true))
        rtdb.saveNews(item)
        return item
    }

    // ==================== STORES, COORDINATORS, FURNITURE, BAZAAR (RTDB) ====================

    fun addVillageStore(
        ownerPhotoUri: Uri?,
        storeName: String,
        category: StoreCategory,
        ownerName: String,
        phone: String,
        address: String,
        timing: String,
        itemsSummary: String,
        hasHomeDelivery: Boolean,
        managerUserId: String = ""
    ): Boolean {
        if (!_uiState.value.canAddStore) return false
        val savedPhoto = ownerPhotoUri?.let { saveResizedImageToInternalStorage(it, "store_owners") }
        val accent = when (category) {
            StoreCategory.KIRANA -> 0xFF156B45
            StoreCategory.MEDICAL -> 0xFFC62828
            StoreCategory.HARDWARE -> 0xFFD84315
            StoreCategory.GARMENTS -> 0xFFAD1457
            StoreCategory.ELECTRONICS -> 0xFF1565C0
            StoreCategory.SWEETS_DAIRY, StoreCategory.ALL -> 0xFFE07314
        }
        val cleanName = storeName.trim()
        val cleanOwner = ownerName.trim()
        val store = VillageStore(
            id = "st_${System.currentTimeMillis()}",
            storeName = bi(cleanName, cleanName),
            category = category,
            ownerName = bi(cleanOwner, cleanOwner),
            phone = phone.trim(),
            address = bi(address.trim().ifBlank { "चुहड़ी गाँव" }, address.trim().ifBlank { "Chuhari" }),
            timing = bi(timing.trim().ifBlank { "सुबह 8:00 – रात 8:30" }, timing.trim().ifBlank { "8 AM – 8:30 PM" }),
            itemsSummary = bi(itemsSummary.trim().ifBlank { cleanName }, itemsSummary.trim().ifBlank { cleanName }),
            hasHomeDelivery = hasHomeDelivery,
            ownerPhotoPath = savedPhoto,
            accentHex = accent,
            managerUserId = normalizeManagerRef(managerUserId)
        )
        rtdb.saveStore(store)
        return true
    }

    fun deleteVillageStore(storeId: String): Boolean {
        if (!_uiState.value.canAddStore) return false
        rtdb.deleteStore(storeId)
        return true
    }

    fun addVillageCoordinator(
        photoUri: Uri?,
        name: String,
        position: String,
        roleType: CoordinatorRoleType,
        phone: String,
        address: String,
        officeTiming: String,
        responsibilities: String,
        managerUserId: String = ""
    ): Boolean {
        if (!_uiState.value.canManageCoordinators) return false
        val savedPhoto = photoUri?.let { saveResizedImageToInternalStorage(it, "coordinators") }
        val accent = when (roleType) {
            CoordinatorRoleType.MUKHIYA_SARPANCH -> 0xFF156B45
            CoordinatorRoleType.PRAMUKH_BLOCK -> 0xFF6A1B9A
            CoordinatorRoleType.WARD_MEMBER -> 0xFF1565C0
            CoordinatorRoleType.PANCHAYAT_STAFF, CoordinatorRoleType.ALL -> 0xFF00695C
        }
        val normalizedManager = normalizeManagerRef(managerUserId)
        val coord = VillageCoordinator(
            id = "co_${System.currentTimeMillis()}",
            name = bi(name.trim(), name.trim()),
            position = bi(position.trim(), position.trim()),
            roleType = roleType,
            phone = phone.trim(),
            address = bi(address.trim().ifBlank { "चुहड़ी, पश्चिम चंपारण" }, address.trim().ifBlank { "Chuhari" }),
            officeTiming = bi(officeTiming.trim().ifBlank { "सुबह 9 – दोपहर 2" }, officeTiming.trim().ifBlank { "9 AM – 2 PM" }),
            responsibilities = bi(responsibilities.trim().ifBlank { position.trim() }, responsibilities.trim().ifBlank { position.trim() }),
            photoPath = savedPhoto,
            accentHex = accent,
            managerUserId = normalizedManager
        )
        rtdb.saveCoordinator(coord)
        return true
    }

    fun deleteVillageCoordinator(coordinatorId: String): Boolean {
        if (!_uiState.value.canManageCoordinators) return false
        rtdb.deleteCoordinator(coordinatorId)
        return true
    }

    fun addFurnitureProduct(
        name: String,
        category: FurnitureCategory,
        materialTag: String,
        priceLabel: String,
        description: String,
        dimensions: String
    ): Boolean {
        if (!isSuperAdmin()) return false
        val item = FurnitureProduct(
            id = "fur_${System.currentTimeMillis()}",
            name = bi(name.trim(), name.trim()),
            category = category,
            materialTag = bi(materialTag.trim().ifBlank { "सागवान / स्टील" }, materialTag.trim().ifBlank { "Sagwan / Steel" }),
            priceLabel = bi(priceLabel.trim(), priceLabel.trim()),
            description = bi(description.trim().ifBlank { name.trim() }, description.trim().ifBlank { name.trim() }),
            dimensions = bi(dimensions.trim().ifBlank { "कस्टम साइज़ उपलब्ध" }, dimensions.trim().ifBlank { "Custom size" })
        )
        rtdb.saveFurnitureProduct(item)
        return true
    }

    fun addBazaarItem(
        title: String,
        priceLabel: String,
        category: BazaarCategory,
        description: String,
        sellerName: String,
        sellerPhone: String,
        location: String,
        imageUrl: String? = null
    ): Boolean {
        val session = _uiState.value.session ?: return false
        val cleanImage = imageUrl?.trim()?.takeIf {
            it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
        }
        val item = BazaarItem(
            id = "bz_${System.currentTimeMillis()}",
            title = title.trim(),
            priceLabel = priceLabel.trim(),
            category = category,
            description = description.trim(),
            sellerName = sellerName.trim().ifBlank { session.name },
            sellerPhone = sellerPhone.trim(),
            location = location.trim().ifBlank { "चुहड़ी" },
            postedTime = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date()),
            sellerUid = session.uid,
            imageUrl = cleanImage
        )
        rtdb.saveBazaarItem(item)
        return true
    }

    // ==================== GALLERY & ADS (Metadata in RTDB, Images Local For Now) ====================

    fun uploadGalleryPhoto(
        imageUri: Uri,
        title: String,
        caption: String,
        category: GalleryCategory,
        uploaderName: String,
        location: String
    ): Boolean {
        if (!_uiState.value.canUploadGallery) return false
        val savedPath = saveResizedImageToInternalStorage(imageUri, "gallery_photos") ?: return false
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val accent = when (category) {
            GalleryCategory.FESTIVAL -> 0xFFE07314
            GalleryCategory.SPORTS -> 0xFF1565C0
            GalleryCategory.SCHOOL_EVENT -> 0xFF6A1B9A
            GalleryCategory.WEDDING -> 0xFFAD1457
            GalleryCategory.PANCHAYAT, GalleryCategory.ALL -> 0xFF156B45
        }
        val cleanTitle = title.trim()
        val cleanCaption = caption.trim().ifBlank { cleanTitle }
        val photo = GalleryPhoto(
            id = "gal_${System.currentTimeMillis()}",
            title = bi(cleanTitle, cleanTitle),
            caption = bi(cleanCaption, cleanCaption),
            category = category,
            uploaderName = uploaderName.trim(),
            location = location.trim().ifBlank { "चुहड़ी गाँव" },
            dateLabel = dateStr,
            likes = 1,
            isLiked = true,
            localImagePath = savedPath,
            accentHex = accent
        )
        rtdb.saveGalleryPhoto(photo, _uiState.value.session?.uid.orEmpty())
        return true
    }

    fun toggleGalleryLike(photoId: String) {
        val uid = _uiState.value.session?.uid.orEmpty()
        if (uid.isBlank()) {
            requestLoginForAction(bi("फ़ोटो लाइक करने", "liking gallery photos"))
            return
        }
        val p = _uiState.value.galleryPhotos.find { it.id == photoId } ?: return
        rtdb.toggleGalleryLike(photoId, uid, p.isLiked)
    }

    fun uploadAdBanner(imageUri: Uri, phone: String): Boolean {
        if (!_uiState.value.canManageAds) return false
        val savedPath = saveResizedImageToInternalStorage(imageUri, "ad_banners") ?: return false
        val ad = VillageAd(
            id = "ad_${System.currentTimeMillis()}",
            drawableName = null,
            localImagePath = savedPath,
            phone = phone.trim()
        )
        rtdb.saveAdBanner(ad)
        return true
    }

    fun uploadAdBannerByUrl(imageUrl: String, phone: String): Boolean {
        if (!_uiState.value.canManageAds) return false
        val cleanUrl = imageUrl.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) return false
        val ad = VillageAd(
            id = "ad_${System.currentTimeMillis()}",
            drawableName = null,
            localImagePath = cleanUrl,
            phone = phone.trim()
        )
        rtdb.saveAdBanner(ad)
        return true
    }

    fun deleteAdBanner(adId: String): Boolean {
        if (!_uiState.value.canManageAds) return false
        rtdb.deleteAdBanner(adId)
        return true
    }

    // ==================== SUPER ADMIN: DELETE ANY RECORD ====================

    private fun isSuperAdmin(): Boolean = _uiState.value.currentRole == UserRole.SUPER_ADMIN

    fun deleteSchool(schoolId: String): Boolean {
        if (!isSuperAdmin()) return false
        rtdb.deleteSchool(schoolId)
        return true
    }

    fun deleteCoaching(coachingId: String): Boolean {
        if (!isSuperAdmin()) return false
        rtdb.deleteCoaching(coachingId)
        return true
    }

    fun deleteComplaint(complaintId: String): Boolean {
        if (!isSuperAdmin()) return false
        rtdb.deleteComplaint(complaintId)
        return true
    }

    fun deleteNews(newsId: String): Boolean {
        if (!isSuperAdmin()) return false
        rtdb.deleteNews(newsId)
        return true
    }

    fun deleteGalleryPhoto(photoId: String): Boolean {
        if (!isSuperAdmin()) return false
        rtdb.deleteGalleryPhoto(photoId)
        return true
    }

    fun deleteFurnitureProduct(productId: String): Boolean {
        if (!isSuperAdmin()) return false
        rtdb.deleteFurnitureProduct(productId)
        return true
    }

    fun deleteBazaarItem(itemId: String): Boolean {
        val session = _uiState.value.session ?: return false
        val item = _uiState.value.bazaarItems.firstOrNull { it.id == itemId }
        val isOwner = item != null && item.sellerUid.isNotBlank() && item.sellerUid == session.uid
        if (!isSuperAdmin() && !isOwner) return false
        rtdb.deleteBazaarItem(itemId)
        return true
    }

    fun deleteServiceProvider(providerId: String): Boolean {
        if (!isSuperAdmin()) return false
        rtdb.deleteServiceProvider(providerId)
        return true
    }

    // ==================== EDIT EXISTING RECORDS (UNIVERSAL FOR AUTHORIZED USERS) ====================

    fun updateVillageNews(
        newsId: String,
        title: String,
        fullBody: String,
        category: NewsCategory,
        shopOrOrgName: String,
        contactPhone: String,
        location: String
    ): Boolean {
        val target = _uiState.value.news.find { it.id == newsId } ?: return false
        val session = _uiState.value.session ?: return false
        val isPoster = target.author.hi.equals(session.name.trim(), ignoreCase = true) ||
            (session.phone.isNotBlank() && target.contactPhone.trim() == session.phone.trim())
        val allowed = _uiState.value.isAdminRole || _uiState.value.isMukhiyaAccess || isPoster
        if (!allowed) return false
        val cleanTitle = title.trim().ifBlank { target.title.hi }
        val cleanBody = fullBody.trim().ifBlank { target.fullBody.hi }
        val summaryStr = if (cleanBody.length > 130) cleanBody.take(127) + "..." else cleanBody
        rtdb.updateNewsFields(
            newsId,
            mapOf(
                "title" to cleanTitle,
                "summary" to summaryStr,
                "fullBody" to cleanBody,
                "category" to category.name,
                "shopOrOrgName" to shopOrOrgName.trim(),
                "contactPhone" to contactPhone.trim(),
                "location" to location.trim().ifBlank { target.location }
            )
        )
        return true
    }

    fun updateFurnitureProduct(
        productId: String,
        name: String,
        category: FurnitureCategory,
        materialTag: String,
        priceLabel: String,
        description: String,
        dimensions: String
    ): Boolean {
        val target = _uiState.value.furnitureProducts.find { it.id == productId } ?: return false
        if (!isSuperAdmin()) return false
        rtdb.updateFurnitureProductFields(
            productId,
            mapOf(
                "name" to name.trim().ifBlank { target.name.hi },
                "category" to category.name,
                "materialTag" to materialTag.trim().ifBlank { target.materialTag.hi },
                "priceLabel" to priceLabel.trim().ifBlank { target.priceLabel.hi },
                "description" to description.trim().ifBlank { target.description.hi },
                "dimensions" to dimensions.trim().ifBlank { target.dimensions.hi }
            )
        )
        return true
    }

    fun updateBazaarItem(
        itemId: String,
        title: String,
        priceLabel: String,
        category: BazaarCategory,
        description: String,
        sellerName: String,
        sellerPhone: String,
        location: String,
        imageUrl: String?
    ): Boolean {
        val target = _uiState.value.bazaarItems.find { it.id == itemId } ?: return false
        val session = _uiState.value.session ?: return false
        val isOwner = target.sellerUid.isNotBlank() && target.sellerUid == session.uid
        if (!_uiState.value.isAdminRole && !isOwner) return false
        val cleanImg = imageUrl?.trim()?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }.orEmpty()
        rtdb.updateBazaarItemFields(
            itemId,
            mapOf(
                "title" to title.trim().ifBlank { target.title },
                "priceLabel" to priceLabel.trim().ifBlank { target.priceLabel },
                "category" to category.name,
                "description" to description.trim(),
                "sellerName" to sellerName.trim().ifBlank { target.sellerName },
                "sellerPhone" to sellerPhone.trim().ifBlank { target.sellerPhone },
                "location" to location.trim().ifBlank { target.location },
                "imageUrl" to cleanImg
            )
        )
        return true
    }

    fun updateServiceProvider(
        providerId: String,
        name: String,
        profession: String,
        category: ServiceCategory,
        phone: String,
        experience: String,
        area: String,
        visitingCharge: String
    ): Boolean {
        val target = _uiState.value.serviceProviders.find { it.id == providerId } ?: return false
        if (!_uiState.value.canAddStore && !_uiState.value.isAdminRole) return false
        rtdb.updateServiceProviderFields(
            providerId,
            mapOf(
                "name" to name.trim().ifBlank { target.name.hi },
                "profession" to profession.trim().ifBlank { target.profession.hi },
                "category" to category.name,
                "phone" to phone.trim().ifBlank { target.phone },
                "experience" to experience.trim().ifBlank { target.experience.hi },
                "area" to area.trim().ifBlank { target.area.hi },
                "visitingCharge" to visitingCharge.trim().ifBlank { target.visitingCharge.hi }
            )
        )
        return true
    }

    fun updateVillageDoctor(
        doctorId: String,
        name: String,
        clinicOrShopName: String,
        specialization: String,
        phone: String,
        address: String,
        timing: String,
        isAvailable24x7: Boolean
    ): Boolean {
        val target = _uiState.value.villageDoctors.find { it.id == doctorId } ?: return false
        if (!_uiState.value.canAddStore && !_uiState.value.isAdminRole) return false
        rtdb.updateVillageDoctorFields(
            doctorId,
            mapOf(
                "name" to name.trim().ifBlank { target.name.hi },
                "clinicOrShopName" to clinicOrShopName.trim().ifBlank { target.clinicOrShopName.hi },
                "specialization" to specialization.trim().ifBlank { target.specialization.hi },
                "phone" to phone.trim().ifBlank { target.phone },
                "address" to address.trim().ifBlank { target.address.hi },
                "timing" to timing.trim().ifBlank { target.timing.hi },
                "isAvailable24x7" to isAvailable24x7
            )
        )
        return true
    }

    fun updateEmergencyContact(
        contactId: String,
        title: String,
        subtitle: String,
        phone: String,
        isUrgent: Boolean
    ): Boolean {
        val target = _uiState.value.emergencyContacts.find { it.id == contactId } ?: return false
        if (!_uiState.value.canAddStore && !_uiState.value.isAdminRole) return false
        rtdb.updateEmergencyContactFields(
            contactId,
            mapOf(
                "title" to title.trim().ifBlank { target.title.hi },
                "subtitle" to subtitle.trim(),
                "phone" to phone.trim().ifBlank { target.phone },
                "isUrgent" to isUrgent
            )
        )
        return true
    }

    fun addDeveloperTeamMember(
        photoUri: Uri?,
        photoUrl: String?,
        name: String,
        roleType: TeamMemberRole,
        roleTitle: String,
        bio: String,
        phone: String,
        email: String,
        websiteOrSocial: String
    ): Boolean {
        if (!isSuperAdmin()) return false
        val cleanUrl = photoUrl?.trim().orEmpty()
        val finalPhoto = when {
            cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true) -> cleanUrl
            photoUri != null -> saveResizedImageToInternalStorage(photoUri, "developer_team")
            else -> null
        }
        val member = DeveloperTeamMember(
            id = "dev_${System.currentTimeMillis()}",
            name = name.trim(),
            roleType = roleType,
            roleTitle = roleTitle.trim().ifBlank { roleType.label.hi },
            bio = bio.trim(),
            photoPath = finalPhoto,
            phone = phone.trim(),
            email = email.trim(),
            websiteOrSocial = websiteOrSocial.trim()
        )
        rtdb.saveDeveloperTeamMember(member)
        return true
    }

    fun updateDeveloperTeamMember(
        memberId: String,
        photoUri: Uri?,
        photoUrl: String?,
        name: String,
        roleType: TeamMemberRole,
        roleTitle: String,
        bio: String,
        phone: String,
        email: String,
        websiteOrSocial: String
    ): Boolean {
        if (!isSuperAdmin()) return false
        // If Super Admin edits one of the demo cards before adding to Firebase, save it as a real RTDB entry!
        val existing = _uiState.value.developerTeam.find { it.id == memberId }
        val cleanUrl = photoUrl?.trim().orEmpty()
        val finalPhoto = when {
            cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true) -> cleanUrl
            photoUri != null -> saveResizedImageToInternalStorage(photoUri, "developer_team") ?: existing?.photoPath
            else -> existing?.photoPath
        }
        if (existing == null) {
            val member = DeveloperTeamMember(
                id = "dev_${System.currentTimeMillis()}",
                name = name.trim(),
                roleType = roleType,
                roleTitle = roleTitle.trim().ifBlank { roleType.label.hi },
                bio = bio.trim(),
                photoPath = finalPhoto,
                phone = phone.trim(),
                email = email.trim(),
                websiteOrSocial = websiteOrSocial.trim()
            )
            rtdb.saveDeveloperTeamMember(member)
            return true
        }
        val updates = mutableMapOf<String, Any>(
            "name" to name.trim().ifBlank { existing.name },
            "roleType" to roleType.name,
            "roleTitle" to roleTitle.trim().ifBlank { roleType.label.hi },
            "bio" to bio.trim(),
            "phone" to phone.trim(),
            "email" to email.trim(),
            "websiteOrSocial" to websiteOrSocial.trim()
        )
        if (!finalPhoto.isNullOrBlank()) {
            updates["photoPath"] = finalPhoto
            if (finalPhoto.startsWith("http://", true) || finalPhoto.startsWith("https://", true)) {
                updates["imageUrl"] = finalPhoto
            }
        }
        rtdb.updateDeveloperTeamMemberFields(memberId, updates)
        return true
    }

    fun deleteDeveloperTeamMember(memberId: String): Boolean {
        if (!isSuperAdmin()) return false
        rtdb.deleteDeveloperTeamMember(memberId)
        return true
    }

    fun updateGalleryPhoto(
        photoId: String,
        title: String,
        caption: String,
        category: GalleryCategory,
        location: String,
        imageUrl: String? = null
    ): Boolean {
        val target = _uiState.value.galleryPhotos.find { it.id == photoId } ?: return false
        if (!_uiState.value.canUploadGallery) return false
        val updates = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { target.title.hi },
            "caption" to caption.trim(),
            "category" to category.name,
            "location" to location.trim().ifBlank { target.location }
        )
        val cleanUrl = imageUrl?.trim().orEmpty()
        if (cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true)) {
            updates["imageUrl"] = cleanUrl
            updates["localImagePath"] = cleanUrl
        }
        rtdb.updateGalleryPhotoFields(photoId, updates)
        return true
    }

    fun deleteEmergencyContact(contactId: String): Boolean {
        if (!isSuperAdmin()) return false
        rtdb.deleteEmergencyContact(contactId)
        return true
    }

    fun addServiceProvider(
        name: String,
        profession: String,
        category: ServiceCategory,
        phone: String,
        experience: String,
        area: String,
        visitingCharge: String
    ): Boolean {
        if (!_uiState.value.canAddStore) return false
        val sp = ServiceProvider(
            id = "sp_${System.currentTimeMillis()}",
            name = bi(name.trim(), name.trim()),
            profession = bi(profession.trim(), profession.trim()),
            category = category,
            phone = phone.trim(),
            experience = bi(experience.trim().ifBlank { "अनुभवी" }, experience.trim().ifBlank { "Experienced" }),
            area = bi(area.trim().ifBlank { "चुहड़ी" }, area.trim().ifBlank { "Chuhari" }),
            rating = 5.0f,
            visitingCharge = bi(visitingCharge.trim().ifBlank { "कॉल पर तय" }, visitingCharge.trim().ifBlank { "On call" })
        )
        rtdb.saveServiceProvider(sp)
        return true
    }

    fun addEmergencyContact(
        title: String,
        subtitle: String,
        phone: String,
        isUrgent: Boolean
    ): Boolean {
        if (!_uiState.value.canAddStore) return false
        val contact = EmergencyContact(
            id = "em_${System.currentTimeMillis()}",
            title = bi(title.trim(), title.trim()),
            subtitle = bi(subtitle.trim().ifBlank { title.trim() }, subtitle.trim().ifBlank { title.trim() }),
            phone = phone.trim(),
            isUrgent = isUrgent
        )
        rtdb.saveEmergencyContact(contact)
        return true
    }

    fun addVillageDoctor(
        name: String,
        clinicOrShopName: String,
        specialization: String,
        phone: String,
        address: String,
        timing: String,
        isAvailable24x7: Boolean
    ): Boolean {
        if (!_uiState.value.isAdminRole && !_uiState.value.canAddStore) return false
        val cleanName = name.trim()
        val cleanClinic = clinicOrShopName.trim().ifBlank { cleanName }
        val cleanSpec = specialization.trim().ifBlank { "जनरल फिजिशियन" }
        val cleanAddr = address.trim().ifBlank { "चुहड़ी" }
        val cleanTime = timing.trim().ifBlank { if (isAvailable24x7) "24×7 उपलब्ध" else "सुबह 8 – शाम 8" }
        val doctor = VillageDoctor(
            id = "doc_${System.currentTimeMillis()}",
            name = bi(cleanName, cleanName),
            clinicOrShopName = bi(cleanClinic, cleanClinic),
            specialization = bi(cleanSpec, cleanSpec),
            phone = phone.trim(),
            address = bi(cleanAddr, cleanAddr),
            timing = bi(cleanTime, cleanTime),
            isAvailable24x7 = isAvailable24x7
        )
        rtdb.saveVillageDoctor(doctor)
        return true
    }

    fun deleteVillageDoctor(doctorId: String): Boolean {
        if (!_uiState.value.isAdminRole && !_uiState.value.canAddStore) return false
        rtdb.deleteVillageDoctor(doctorId)
        return true
    }

    private fun saveResizedImageToInternalStorage(uri: Uri, folderName: String): String? {
        return runCatching {
            val resolver = getApplication<Application>().contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

            val maxDim = 1280
            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxDim || (bounds.outHeight / sampleSize) > maxDim) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val dir = File(getApplication<Application>().filesDir, folderName)
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, "img_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            bitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }
}
