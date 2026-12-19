package com.chuhari.village.data

import com.chuhari.village.model.*
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirebaseRtdbRepository {

    data class SectionCallbacks(
        val onUsers: (List<KnownUserRecord>) -> Unit,
        val onAdmins: (List<AdminRecord>) -> Unit,
        val onVehicles: (List<Vehicle>) -> Unit,
        val onBookings: (List<VehicleBooking>) -> Unit,
        val onSchools: (List<School>) -> Unit,
        val onSchoolInquiries: (List<CoachingInquiry>) -> Unit,
        val onCoachings: (List<CoachingCenter>) -> Unit,
        val onCoachingInquiries: (List<CoachingInquiry>) -> Unit,
        val onComplaints: (List<Complaint>) -> Unit,
        val onNews: (List<NewsItem>) -> Unit,
        val onStores: (List<VillageStore>) -> Unit,
        val onCoordinators: (List<VillageCoordinator>) -> Unit,
        val onFurniture: (List<FurnitureProduct>) -> Unit,
        val onBazaar: (List<BazaarItem>) -> Unit,
        val onServices: (List<ServiceProvider>) -> Unit,
        val onDoctors: (List<VillageDoctor>) -> Unit,
        val onEmergency: (List<EmergencyContact>) -> Unit,
        val onGallery: (List<GalleryPhoto>) -> Unit,
        val onAds: (List<VillageAd>) -> Unit,
        val onDeveloperTeam: (List<DeveloperTeamMember>) -> Unit = {}
    )

    private val database: FirebaseDatabase by lazy {
        FirebaseDatabase.getInstance(VillageSampleData.RTDB_URL).also { db ->
            runCatching { db.setPersistenceEnabled(true) }
        }
    }

    private val rootRef: DatabaseReference get() = database.reference
    // Background coroutine scope so Firebase DataSnapshot parsing NEVER blocks the Main UI thread
    private val parseScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activeListenersByPath = mutableMapOf<String, Pair<DatabaseReference, ValueEventListener>>()
    private var currentUserListener: Pair<DatabaseReference, ValueEventListener>? = null
    private var currentAdminRecordListener: Pair<DatabaseReference, ValueEventListener>? = null
    private var superAdminConfigListener: Pair<DatabaseReference, ValueEventListener>? = null

    @Volatile
    private var latestAdminRoleByUid: Map<String, UserRole> = emptyMap()

    @Volatile
    private var superAdminEmails: Set<String> = emptySet()

    @Volatile
    private var configuredAdminTokens: Set<String> = emptySet()

    @Volatile
    private var configuredMukhiyaTokens: Set<String> = emptySet()

    @Volatile
    private var currentUid: String = ""

    private var callbacks: SectionCallbacks? = null

    fun clearAllListeners() {
        parseScope.coroutineContext.cancelChildren()
        synchronized(activeListenersByPath) {
            activeListenersByPath.values.forEach { (ref, listener) -> ref.removeEventListener(listener) }
            activeListenersByPath.clear()
        }
        currentUserListener?.let { (ref, listener) -> ref.removeEventListener(listener) }
        currentUserListener = null
        currentAdminRecordListener?.let { (ref, listener) -> ref.removeEventListener(listener) }
        currentAdminRecordListener = null
        superAdminConfigListener?.let { (ref, listener) -> ref.removeEventListener(listener) }
        superAdminConfigListener = null
    }

    private fun parseEmailSet(configSnap: DataSnapshot, singleKey: String, listKey: String): Set<String> {
        val result = mutableSetOf<String>()
        val single = configSnap.str(singleKey)
        single.split(",", ";", " ")
            .map { it.trim().lowercase() }
            .filter { it.contains("@") }
            .forEach { result.add(it) }
        configSnap.child(listKey).children.forEach { c ->
            val v = c.value?.toString()?.trim()?.lowercase().orEmpty()
            if (v.contains("@")) result.add(v)
        }
        val listAsSingle = configSnap.str(listKey)
        listAsSingle.split(",", ";", " ")
            .map { it.trim().lowercase() }
            .filter { it.contains("@") }
            .forEach { result.add(it) }
        return result
    }

    private fun parseTokenNode(configSnap: DataSnapshot, nodeKey: String): Set<String> {
        val result = mutableSetOf<String>()
        val node = configSnap.child(nodeKey)
        if (!node.exists()) return result
        val directVal = node.value
        if (directVal is String) {
            directVal.split(",", ";", " ")
                .map { it.trim().lowercase() }
                .filter { it.isNotBlank() }
                .forEach { result.add(it) }
        } else {
            node.children.forEach { c ->
                val raw = c.value
                when (raw) {
                    is String -> raw.split(",", ";")
                        .map { it.trim().lowercase() }
                        .filter { it.isNotBlank() }
                        .forEach { result.add(it) }
                    is Boolean -> if (raw) c.key?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let { result.add(it) }
                    is Number -> result.add(raw.toString().trim().lowercase())
                }
            }
        }
        return result
    }

    private fun refreshConfigRoles(configSnap: DataSnapshot) {
        superAdminEmails = parseEmailSet(configSnap, "superAdminEmail", "superAdminEmails")
        configuredAdminTokens = parseEmailSet(configSnap, "adminEmail", "adminEmails") +
            parseTokenNode(configSnap, "admins")
        configuredMukhiyaTokens = parseEmailSet(configSnap, "mukhiyaEmail", "mukhiyaEmails") +
            parseTokenNode(configSnap, "mukhiyas")
    }

    private fun isConfiguredSuperAdmin(email: String): Boolean {
        val normalized = email.trim().lowercase()
        return normalized.isNotBlank() && normalized in superAdminEmails
    }

    private fun isConfiguredAdmin(userId: String, email: String, uid: String): Boolean {
        val idNorm = userId.trim().lowercase()
        val emailNorm = email.trim().lowercase()
        val uidNorm = uid.trim().lowercase()
        return (idNorm.isNotBlank() && idNorm in configuredAdminTokens) ||
            (emailNorm.isNotBlank() && emailNorm in configuredAdminTokens) ||
            (uidNorm.isNotBlank() && uidNorm in configuredAdminTokens)
    }

    private fun isConfiguredMukhiya(userId: String, email: String, uid: String): Boolean {
        val idNorm = userId.trim().lowercase()
        val emailNorm = email.trim().lowercase()
        val uidNorm = uid.trim().lowercase()
        return (idNorm.isNotBlank() && idNorm in configuredMukhiyaTokens) ||
            (emailNorm.isNotBlank() && emailNorm in configuredMukhiyaTokens) ||
            (uidNorm.isNotBlank() && uidNorm in configuredMukhiyaTokens)
    }

    private fun emailToKey(email: String): String =
        email.trim().lowercase().replace(".", ",").replace("#", "_").replace("$", "_").replace("[", "_").replace("]", "_")

    // ==================== USER AUTH PROFILE & LIVE ROLE SYNC ====================

    fun ensureUserAndListen(
        firebaseUser: FirebaseUser,
        onSessionUpdated: (UserSession) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = firebaseUser.uid
        val email = firebaseUser.email.orEmpty().trim()
        val displayName = firebaseUser.displayName?.trim().orEmpty().ifBlank {
            email.substringBefore("@").ifBlank { "Chuhari User" }
        }

        val configRef = rootRef.child("config")
        configRef.keepSynced(true)

        // Step 1: Fetch `/config` (superAdminEmail, admins/{admin1,admin2,...}, mukhiyas)
        configRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(configSnap: DataSnapshot) {
                refreshConfigRoles(configSnap)
                val isPrimarySuperAdmin = isConfiguredSuperAdmin(email)

                val userRef = rootRef.child("users").child(uid)
                userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val existingId = snapshot.str("userId")
                        val pendingKey = emailToKey(email)
                        rootRef.child("pendingRoles").child(pendingKey).addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(pendingSnap: DataSnapshot) {
                                val pendingRole = if (pendingSnap.exists()) {
                                    runCatching { UserRole.valueOf(pendingSnap.str("role").uppercase()) }.getOrNull()
                                } else null

                                val uniqueId = if (existingId.isNotBlank()) existingId else generateUniqueUserId(isPrimarySuperAdmin)
                                if (!snapshot.exists()) {
                                    // PURE PROFILE ONLY under `/users/$uid` — NO `role` or `permissions` stored here!
                                    val userMap = mapOf<String, Any>(
                                        "uid" to uid,
                                        "userId" to uniqueId,
                                        "name" to displayName,
                                        "email" to email,
                                        "phone" to "",
                                        "wardAddress" to "चुहड़ी गाँव, पश्चिम चंपारण",
                                        "createdAt" to ServerValue.TIMESTAMP
                                    )
                                    userRef.setValue(userMap)
                                    rootRef.child("userIds").child(uniqueId).setValue(uid)
                                } else {
                                    // Clean up any legacy role/permission fields from `/users/$uid` automatically!
                                    val cleanup = mutableMapOf<String, Any?>()
                                    if (snapshot.hasChild("role")) cleanup["role"] = null
                                    if (snapshot.hasChild("roleManuallySet")) cleanup["roleManuallySet"] = null
                                    if (snapshot.hasChild("roleSource")) cleanup["roleSource"] = null
                                    if (snapshot.hasChild("permissions")) cleanup["permissions"] = null
                                    if (existingId.isBlank()) cleanup["userId"] = uniqueId
                                    if (cleanup.isNotEmpty()) {
                                        userRef.updateChildren(cleanup)
                                    }
                                    rootRef.child("userIds").child(uniqueId).setValue(uid)
                                }

                                // If a pre-login pending role (ADMIN or MUKHIYA) was queued for this email, move it into `/admins/$uid`
                                if (pendingSnap.exists()) {
                                    if (pendingRole == UserRole.ADMIN || pendingRole == UserRole.MUKHIYA) {
                                        val nowDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                                        val perms = if (pendingSnap.child("permissions").exists()) {
                                            parseAdminPermissions(pendingSnap.child("permissions"))
                                        } else if (pendingRole == UserRole.MUKHIYA) {
                                            AdminPermissions(false, false, false, false, false, true)
                                        } else {
                                            AdminPermissions()
                                        }
                                        rootRef.child("admins").child(uid).setValue(
                                            mapOf(
                                                "uid" to uid,
                                                "userId" to uniqueId,
                                                "name" to (snapshot.str("name").ifBlank { displayName }),
                                                "email" to email,
                                                "phone" to snapshot.str("phone"),
                                                "role" to pendingRole.name,
                                                "assignedBy" to pendingSnap.str("assignedBy"),
                                                "assignedAt" to nowDate,
                                                "permissions" to permissionsToMap(perms)
                                            )
                                        )
                                    }
                                    rootRef.child("pendingRoles").child(pendingKey).removeValue()
                                }

                                attachCurrentUserAndConfigListeners(uid, email, displayName, onSessionUpdated, onError)
                            }

                            override fun onCancelled(error: DatabaseError) {
                                attachCurrentUserAndConfigListeners(uid, email, displayName, onSessionUpdated, onError)
                            }
                        })
                    }

                    override fun onCancelled(error: DatabaseError) {
                        onError(error.message)
                    }
                })
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        })
    }

    private fun attachCurrentUserAndConfigListeners(
        uid: String,
        fallbackEmail: String,
        fallbackName: String,
        onSessionUpdated: (UserSession) -> Unit,
        onError: (String) -> Unit
    ) {
        currentUserListener?.let { (ref, l) -> ref.removeEventListener(l) }
        currentAdminRecordListener?.let { (ref, l) -> ref.removeEventListener(l) }
        superAdminConfigListener?.let { (ref, l) -> ref.removeEventListener(l) }

        var lastUserSnapshot: DataSnapshot? = null
        var lastAdminRecordSnapshot: DataSnapshot? = null
        val userRef = rootRef.child("users").child(uid)
        val adminRecordRef = rootRef.child("admins").child(uid)
        userRef.keepSynced(true)
        adminRecordRef.keepSynced(true)

        fun emitSession(snapshot: DataSnapshot) {
            val email = snapshot.str("email").ifBlank { fallbackEmail }
            val userId = snapshot.str("userId").ifBlank { "CHU-USR-0000" }

            // SINGLE SOURCE OF TRUTH (NEVER reads `/users/$uid/role`!):
            // 1. SUPER_ADMIN -> strictly `/config/superAdminEmail`
            // 2. ADMIN       -> `/config/admins` (admin1, admin2...) OR `/admins/$uid` (role == ADMIN)
            // 3. MUKHIYA     -> `/config/mukhiyas` OR `/admins/$uid` (role == MUKHIYA) (plus live `/coordinators` in ViewModel)
            // 4. CUSTOMER    -> default for everyone else!
            val adminRecRole = lastAdminRecordSnapshot
                ?.takeIf { it.exists() }
                ?.str("role")
                ?.trim()
                ?.uppercase()
                ?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }

            val role = when {
                isConfiguredSuperAdmin(email) -> UserRole.SUPER_ADMIN
                isConfiguredAdmin(userId, email, uid) -> UserRole.ADMIN
                adminRecRole == UserRole.ADMIN -> UserRole.ADMIN
                isConfiguredMukhiya(userId, email, uid) -> UserRole.MUKHIYA
                adminRecRole == UserRole.MUKHIYA -> UserRole.MUKHIYA
                else -> UserRole.CUSTOMER
            }

            val adminPermSnap = lastAdminRecordSnapshot?.child("permissions")
            val livePerms = when {
                role != UserRole.ADMIN -> null
                isConfiguredAdmin(userId, email, uid) && (adminPermSnap == null || !adminPermSnap.exists()) -> AdminPermissions()
                adminPermSnap != null && adminPermSnap.exists() -> parseAdminPermissions(adminPermSnap)
                else -> AdminPermissions()
            }

            val session = UserSession(
                uid = uid,
                userId = userId,
                role = role,
                name = snapshot.str("name").ifBlank { fallbackName },
                email = email,
                phone = snapshot.str("phone"),
                wardAddress = snapshot.str("wardAddress").ifBlank { "चुहड़ी गाँव, पश्चिम चंपारण" },
                adminPermissions = livePerms
            )
            onSessionUpdated(session)
        }

        // Live listener 1: `/config` (superAdminEmail + admins/{admin1,admin2...} + mukhiyas)
        val configRef = rootRef.child("config")
        configRef.keepSynced(true)
        val configListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                refreshConfigRoles(snapshot)
                lastUserSnapshot?.let { emitSession(it) }
            }

            override fun onCancelled(error: DatabaseError) { /* Keep last known config */ }
        }
        configRef.addValueEventListener(configListener)
        superAdminConfigListener = configRef to configListener

        // Live listener 2: `/admins/$uid` (in-app promoted Admin/Mukhiya record & permissions)
        val adminRecordListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                lastAdminRecordSnapshot = snapshot
                lastUserSnapshot?.let { emitSession(it) }
            }

            override fun onCancelled(error: DatabaseError) { /* Keep last known admin record */ }
        }
        adminRecordRef.addValueEventListener(adminRecordListener)
        currentAdminRecordListener = adminRecordRef to adminRecordListener

        // Live listener 3: `/users/$uid` (profile info only)
        val userListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                lastUserSnapshot = snapshot
                emitSession(snapshot)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        userRef.addValueEventListener(userListener)
        currentUserListener = userRef to userListener
    }

    fun updateUserProfile(uid: String, name: String, phone: String, wardAddress: String) {
        val updates = mapOf(
            "name" to name.trim(),
            "phone" to phone.trim(),
            "wardAddress" to wardAddress.trim()
        )
        rootRef.child("users").child(uid).updateChildren(updates)
    }

    fun deleteUserProfileAndId(uid: String, userId: String, onComplete: (Boolean) -> Unit) {
        val updates = mutableMapOf<String, Any?>(
            "users/$uid" to null
        )
        if (userId.isNotBlank()) {
            updates["userIds/$userId"] = null
        }
        rootRef.updateChildren(updates)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun promoteUserRoleByUserId(
        targetUserIdOrEmail: String,
        newRole: UserRole,
        assignedBy: String,
        permissions: AdminPermissions = AdminPermissions(),
        onComplete: (Boolean, BiText) -> Unit
    ) {
        val raw = targetUserIdOrEmail.trim()
        if (raw.isBlank()) {
            onComplete(false, bi("कृपया सही User ID या Email दर्ज करें।", "Please enter a valid User ID or Email."))
            return
        }
        // Support promoting directly by Email (works even if user hasn't signed in yet!)
        if (raw.contains("@")) {
            val targetEmail = raw.lowercase()
            rootRef.child("users").addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(usersSnap: DataSnapshot) {
                    val matchedUid = usersSnap.children.firstOrNull { c ->
                        c.str("email").trim().lowercase() == targetEmail
                    }?.key
                    if (!matchedUid.isNullOrBlank()) {
                        applyRoleAndAdminRecord(
                            targetUid = matchedUid,
                            newRole = newRole,
                            assignedBy = assignedBy,
                            permissions = permissions,
                            onComplete = onComplete
                        )
                    } else {
                        // Save under /pendingRoles so role applies automatically when this email logs in!
                        val key = emailToKey(targetEmail)
                        val pendingValue: Any? = if (newRole == UserRole.CUSTOMER) {
                            null
                        } else {
                            mapOf(
                                "email" to targetEmail,
                                "role" to newRole.name,
                                "assignedBy" to assignedBy,
                                "permissions" to permissionsToMap(permissions)
                            )
                        }
                        rootRef.child("pendingRoles").child(key).setValue(pendingValue)
                            .addOnSuccessListener {
                                onComplete(
                                    true,
                                    bi("$targetEmail को ${newRole.label.hi} सेट कर दिया गया ✓ (लॉगिन करते ही लागू हो जाएगा)", "$targetEmail assigned as ${newRole.label.en} ✓ (activates on login)")
                                )
                            }
                            .addOnFailureListener { e ->
                                onComplete(false, bi("त्रुटि: ${e.message}", "Error: ${e.message}"))
                            }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    onComplete(false, bi("त्रुटि: ${error.message}", "Error: ${error.message}"))
                }
            })
            return
        }

        val cleanId = raw.uppercase()
        rootRef.child("userIds").child(cleanId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val targetUid = snapshot.value?.toString()
                if (targetUid.isNullOrBlank()) {
                    onComplete(false, bi("User ID '$cleanId' नहीं मिली। आप सीधे Email से भी प्रमोट कर सकते हैं।", "User ID '$cleanId' not found. You can also promote directly by Email."))
                    return
                }
                applyRoleAndAdminRecord(
                    targetUid = targetUid,
                    newRole = newRole,
                    assignedBy = assignedBy,
                    permissions = permissions,
                    onComplete = onComplete
                )
            }

            override fun onCancelled(error: DatabaseError) {
                onComplete(false, bi("त्रुटि: ${error.message}", "Error: ${error.message}"))
            }
        })
    }

    fun applyRoleAndAdminRecord(
        targetUid: String,
        newRole: UserRole,
        assignedBy: String,
        permissions: AdminPermissions = AdminPermissions(),
        onComplete: (Boolean, BiText) -> Unit
    ) {
        rootRef.child("users").child(targetUid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(userSnap: DataSnapshot) {
                val targetEmail = userSnap.str("email")
                val userName = userSnap.str("name").ifBlank { userSnap.str("userId").ifBlank { targetUid } }
                val userId = userSnap.str("userId")
                val phone = userSnap.str("phone")

                if (isConfiguredSuperAdmin(targetEmail) && newRole != UserRole.SUPER_ADMIN) {
                    onComplete(false, bi("मुख्य Super Admin का रोल नहीं बदला जा सकता।", "Primary Super Admin role cannot be downgraded."))
                    return
                }

                val nowDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                val permMap = permissionsToMap(permissions)

                // NEVER store `role` or `permissions` inside `/users/$targetUid` — ONLY in `/admins/$targetUid`!
                val updates = mutableMapOf<String, Any?>(
                    "users/$targetUid/role" to null,
                    "users/$targetUid/roleManuallySet" to null,
                    "users/$targetUid/roleSource" to null,
                    "users/$targetUid/permissions" to null
                )

                when (newRole) {
                    UserRole.ADMIN -> {
                        updates["admins/$targetUid"] = mapOf(
                            "uid" to targetUid,
                            "userId" to userId,
                            "name" to userName,
                            "email" to targetEmail,
                            "phone" to phone,
                            "role" to UserRole.ADMIN.name,
                            "assignedBy" to assignedBy,
                            "assignedAt" to nowDate,
                            "permissions" to permMap
                        )
                    }
                    UserRole.MUKHIYA -> {
                        updates["admins/$targetUid"] = mapOf(
                            "uid" to targetUid,
                            "userId" to userId,
                            "name" to userName,
                            "email" to targetEmail,
                            "phone" to phone,
                            "role" to UserRole.MUKHIYA.name,
                            "assignedBy" to assignedBy,
                            "assignedAt" to nowDate,
                            "permissions" to permissionsToMap(
                                AdminPermissions(
                                    canUploadGallery = false,
                                    canAddStore = false,
                                    canManageCoordinators = false,
                                    canAddDriver = false,
                                    canAddSchool = false,
                                    canManageComplaints = true
                                )
                            )
                        )
                    }
                    else -> {
                        // Demoted / Revoked back to normal Customer -> remove from `/admins` completely!
                        updates["admins/$targetUid"] = null
                    }
                }

                rootRef.updateChildren(updates)
                    .addOnSuccessListener {
                        onComplete(
                            true,
                            bi("$userName ($userId) को ${newRole.label.hi} अपडेट किया गया ✓", "$userName ($userId) updated to ${newRole.label.en} ✓")
                        )
                    }
                    .addOnFailureListener { e ->
                        onComplete(false, bi("त्रुटि: ${e.message}", "Error: ${e.message}"))
                    }
            }

            override fun onCancelled(error: DatabaseError) {
                onComplete(false, bi("त्रुटि: ${error.message}", "Error: ${error.message}"))
            }
        })
    }

    fun updateAdminPermissions(
        targetUid: String,
        permissions: AdminPermissions,
        onComplete: (Boolean, BiText) -> Unit
    ) {
        val permMap = permissionsToMap(permissions)
        rootRef.child("admins").child(targetUid).child("permissions").setValue(permMap)
            .addOnSuccessListener {
                onComplete(true, bi("एडमिन एक्सेस अपडेट हो गया ✓", "Admin access permissions updated ✓"))
            }
            .addOnFailureListener { e ->
                onComplete(false, bi("त्रुटि: ${e.message}", "Error: ${e.message}"))
            }
    }

    private fun permissionsToMap(p: AdminPermissions): Map<String, Boolean> = mapOf(
        "canUploadGallery" to p.canUploadGallery,
        "canAddStore" to p.canAddStore,
        "canManageCoordinators" to p.canManageCoordinators,
        "canAddDriver" to p.canAddDriver,
        "canAddSchool" to p.canAddSchool,
        "canManageComplaints" to p.canManageComplaints
    )

    private fun parseAdminPermissions(snap: DataSnapshot): AdminPermissions = AdminPermissions(
        canUploadGallery = snap.boolVal("canUploadGallery", true),
        canAddStore = snap.boolVal("canAddStore", true),
        canManageCoordinators = snap.boolVal("canManageCoordinators", true),
        canAddDriver = snap.boolVal("canAddDriver", true),
        canAddSchool = snap.boolVal("canAddSchool", true),
        canManageComplaints = snap.boolVal("canManageComplaints", false)
    )

    // ==================== LIVE LAZY COLLECTION LISTENERS ====================

    fun configureCallbacks(sectionCallbacks: SectionCallbacks) {
        callbacks = sectionCallbacks
    }

    fun startHomeListeners(uid: String) {
        database.goOnline()
        val uidChanged = currentUid != uid
        currentUid = uid
        if (uidChanged) {
            // Refresh UID-dependent upvote/like flags if already attached
            reattachIfPresent("complaints")
            reattachIfPresent("galleryPhotos")
        }
        // Only attach the 4 Home sections at cold start for instant, lag-free startup!
        ensureSection("news")
        ensureSection("villageAds")
        ensureSection("complaints")
        ensureSection("bookings")
    }

    private fun reattachIfPresent(path: String) {
        val wasAttached = synchronized(activeListenersByPath) {
            val existing = activeListenersByPath.remove(path)
            existing?.let { (ref, l) -> ref.removeEventListener(l) }
            existing != null
        }
        if (wasAttached) {
            ensureSection(path)
        }
    }

    fun ensureSection(path: String) {
        val cb = callbacks ?: return
        synchronized(activeListenersByPath) {
            if (activeListenersByPath.containsKey(path)) return
        }
        when (path) {
            "users" -> listen("users") { snap ->
                val adminMap = latestAdminRoleByUid
                cb.onUsers(snap.children.mapNotNull { c ->
                    val uid = c.key ?: return@mapNotNull null
                    val userId = c.str("userId")
                    if (userId.isBlank()) return@mapNotNull null
                    val userEmail = c.str("email")
                    val effectiveRole = when {
                        isConfiguredSuperAdmin(userEmail) -> UserRole.SUPER_ADMIN
                        isConfiguredAdmin(userId, userEmail, uid) -> UserRole.ADMIN
                        adminMap[uid] == UserRole.ADMIN -> UserRole.ADMIN
                        isConfiguredMukhiya(userId, userEmail, uid) -> UserRole.MUKHIYA
                        adminMap[uid] == UserRole.MUKHIYA -> UserRole.MUKHIYA
                        else -> UserRole.CUSTOMER
                    }
                    KnownUserRecord(
                        uid = uid,
                        userId = userId,
                        name = c.str("name").ifBlank { "User" },
                        email = userEmail,
                        phone = c.str("phone"),
                        role = effectiveRole
                    )
                }.reversed())
            }

            "admins" -> listen("admins") { snap ->
                val parsed = snap.children.mapNotNull { c ->
                    val uid = c.key ?: return@mapNotNull null
                    val role = runCatching { UserRole.valueOf(c.str("role")) }.getOrDefault(UserRole.ADMIN)
                    AdminRecord(
                        uid = uid,
                        userId = c.str("userId"),
                        name = c.str("name").ifBlank { "Admin" },
                        email = c.str("email"),
                        phone = c.str("phone"),
                        role = role,
                        assignedBy = c.str("assignedBy"),
                        assignedAt = c.str("assignedAt"),
                        permissions = parseAdminPermissions(c.child("permissions"))
                    )
                }.reversed()
                latestAdminRoleByUid = parsed.associate { it.uid to it.role }
                cb.onAdmins(parsed)
            }

            "vehicles" -> listen("vehicles") { snap ->
                cb.onVehicles(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val name = c.str("name")
                    if (name.isBlank()) return@mapNewestFirst null
                    val driver = c.str("driverName")
                    val rate = c.str("rateLabel")
                    val cap = c.str("capacity")
                    val note = c.str("specialNote")
                    Vehicle(
                        id = id,
                        name = bi(name, name),
                        type = runCatching { VehicleType.valueOf(c.str("type")) }.getOrDefault(VehicleType.AUTO),
                        driverName = bi(driver, driver),
                        phone = c.str("phone"),
                        rateLabel = bi(rate, rate),
                        capacity = bi(cap, cap),
                        rating = c.floatVal("rating", 4.9f),
                        tripsCount = c.intVal("tripsCount", 0),
                        isAvailable = c.boolVal("isAvailable", true),
                        vehicleNumber = c.str("vehicleNumber"),
                        specialNote = bi(note, note),
                        approvalStatus = runCatching { VehicleApprovalStatus.valueOf(c.str("approvalStatus")) }
                            .getOrDefault(VehicleApprovalStatus.PENDING),
                        ownerName = c.str("ownerName"),
                        ownerPhone = c.str("ownerPhone"),
                        managerUserId = c.firstNonBlank("managerUserId", "manageUserId", "managerId", "ownerUserId", "userId").orEmpty()
                    )
                })
            }

            "bookings" -> listen("bookings") { snap ->
                cb.onBookings(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    VehicleBooking(
                        id = id,
                        vehicleId = c.str("vehicleId"),
                        vehicleName = c.str("vehicleName"),
                        driverName = c.str("driverName"),
                        driverPhone = c.str("driverPhone"),
                        pickup = c.str("pickup"),
                        drop = c.str("drop"),
                        dateTime = c.str("dateTime"),
                        passengerName = c.str("passengerName"),
                        notes = c.str("notes"),
                        createdAt = c.str("createdAt")
                    )
                })
            }

            "schools" -> listen("schools") { snap ->
                cb.onSchools(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val name = c.str("name")
                    if (name.isBlank()) return@mapNewestFirst null
                    val facs = c.str("facilities").split(",").map { it.trim() }.filter { it.isNotBlank() }.map { bi(it, it) }
                    val reviews = c.child("reviews").mapNewestFirst { r ->
                        val rId = r.key ?: return@mapNewestFirst null
                        val rel = r.str("relation").ifBlank { "अभिभावक" }
                        SchoolReview(
                            id = rId,
                            reviewerName = r.str("reviewerName"),
                            relation = bi(rel, rel),
                            rating = r.intVal("rating", 5),
                            comment = r.str("comment"),
                            date = r.str("date")
                        )
                    }
                    val toppers = parseToppers(c.child("toppers"))
                    val photos = parseInstitutePhotos(c.child("galleryPhotos"))
                    School(
                        id = id,
                        name = bi(name, name),
                        category = runCatching { SchoolCategory.valueOf(c.str("category")) }.getOrDefault(SchoolCategory.PRIMARY),
                        medium = bi(c.str("medium"), c.str("medium")),
                        classes = bi(c.str("classes"), c.str("classes")),
                        feeRange = bi(c.str("feeRange"), c.str("feeRange")),
                        address = bi(c.str("address"), c.str("address")),
                        principalName = bi(c.str("principalName"), c.str("principalName")),
                        phone = c.str("phone"),
                        facilities = facs,
                        reviews = reviews,
                        toppers = toppers,
                        galleryPhotos = photos,
                        managerUserId = c.firstNonBlank("managerUserId", "manageUserId", "managerId", "ownerUserId", "userId").orEmpty(),
                        timing = bi(c.str("timing"), c.str("timing")),
                        notice = c.str("notice"),
                        admissionOpen = c.boolVal("admissionOpen", true)
                    )
                })
            }

            "schoolInquiries" -> listen("schoolInquiries") { snap -> cb.onSchoolInquiries(parseInquiries(snap)) }

            "coachings" -> listen("coachings") { snap ->
                cb.onCoachings(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val name = c.str("name")
                    if (name.isBlank()) return@mapNewestFirst null
                    val highs = c.str("highlights").split(",").map { it.trim() }.filter { it.isNotBlank() }.map { bi(it, it) }
                    CoachingCenter(
                        id = id,
                        name = bi(name, name),
                        ownerName = bi(c.str("ownerName"), c.str("ownerName")),
                        category = runCatching { CoachingCategory.valueOf(c.str("category")) }.getOrDefault(CoachingCategory.BOARD_EXAM),
                        subjects = bi(c.str("subjects"), c.str("subjects")),
                        classes = bi(c.str("classes"), c.str("classes")),
                        feeRange = bi(c.str("feeRange"), c.str("feeRange")),
                        timing = bi(c.str("timing"), c.str("timing")),
                        address = bi(c.str("address"), c.str("address")),
                        phone = c.str("phone"),
                        highlights = highs,
                        toppers = parseToppers(c.child("toppers")),
                        galleryPhotos = parseInstitutePhotos(c.child("galleryPhotos")),
                        managerUserId = c.firstNonBlank("managerUserId", "manageUserId", "managerId", "ownerUserId", "userId").orEmpty(),
                        notice = c.str("notice"),
                        admissionOpen = c.boolVal("admissionOpen", true)
                    )
                })
            }

            "coachingInquiries" -> listen("coachingInquiries") { snap -> cb.onCoachingInquiries(parseInquiries(snap)) }

            "complaints" -> listen("complaints") { snap ->
                val uidNow = currentUid
                cb.onComplaints(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val title = c.str("title")
                    if (title.isBlank()) return@mapNewestFirst null
                    val remark = c.str("officialRemark")
                    val upvotedMap = c.child("upvotedBy")
                    val upCount = upvotedMap.childrenCount.toInt().coerceAtLeast(c.intVal("upvotes", 0))
                    val isUp = uidNow.isNotBlank() && upvotedMap.boolVal(uidNow, false)
                    Complaint(
                        id = id,
                        title = title,
                        description = c.str("description"),
                        category = runCatching { ComplaintCategory.valueOf(c.str("category")) }.getOrDefault(ComplaintCategory.OTHER),
                        wardLocation = c.str("wardLocation"),
                        reporterName = c.str("reporterName"),
                        reporterPhone = c.str("reporterPhone"),
                        status = runCatching { ComplaintStatus.valueOf(c.str("status")) }.getOrDefault(ComplaintStatus.SUBMITTED),
                        date = c.str("date"),
                        upvotes = upCount,
                        isUpvoted = isUp,
                        officialRemark = if (remark.isNotBlank()) bi(remark, remark) else null
                    )
                })
            }

            "news" -> listen("news") { snap ->
                cb.onNews(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val title = c.str("title")
                    if (title.isBlank()) return@mapNewestFirst null
                    val body = c.str("fullBody")
                    val summary = c.str("summary").ifBlank { body.take(125) }
                    val date = c.str("dateLabel")
                    val author = c.str("author")
                    NewsItem(
                        id = id,
                        title = bi(title, title),
                        summary = bi(summary, summary),
                        fullBody = bi(body, body),
                        category = runCatching { NewsCategory.valueOf(c.str("category")) }.getOrDefault(NewsCategory.SHOP_SERVICE),
                        dateLabel = bi(date, date),
                        author = bi(author, author),
                        isBreaking = c.boolVal("isBreaking", false),
                        shopOrOrgName = c.str("shopOrOrgName"),
                        contactPhone = c.str("contactPhone"),
                        location = c.str("location")
                    )
                })
            }

            "stores" -> listen("stores") { snap ->
                cb.onStores(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val name = c.str("storeName")
                    if (name.isBlank()) return@mapNewestFirst null
                    VillageStore(
                        id = id,
                        storeName = bi(name, name),
                        category = runCatching { StoreCategory.valueOf(c.str("category")) }.getOrDefault(StoreCategory.KIRANA),
                        ownerName = bi(c.str("ownerName"), c.str("ownerName")),
                        phone = c.str("phone"),
                        address = bi(c.str("address"), c.str("address")),
                        timing = bi(c.str("timing"), c.str("timing")),
                        itemsSummary = bi(c.str("itemsSummary"), c.str("itemsSummary")),
                        hasHomeDelivery = c.boolVal("hasHomeDelivery", false),
                        ownerPhotoPath = c.firstNonBlank("imageUrl", "ownerPhotoUrl", "photoUrl", "url", "ownerPhotoPath"),
                        accentHex = c.longVal("accentHex", 0xFF156B45),
                        managerUserId = c.firstNonBlank("managerUserId", "manageUserId", "managerId", "ownerUserId", "userId").orEmpty()
                    )
                })
            }

            "coordinators" -> listen("coordinators") { snap ->
                cb.onCoordinators(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val name = c.str("name")
                    if (name.isBlank()) return@mapNewestFirst null
                    VillageCoordinator(
                        id = id,
                        name = bi(name, name),
                        position = bi(c.str("position"), c.str("position")),
                        roleType = runCatching { CoordinatorRoleType.valueOf(c.str("roleType")) }.getOrDefault(CoordinatorRoleType.MUKHIYA_SARPANCH),
                        phone = c.str("phone"),
                        address = bi(c.str("address"), c.str("address")),
                        officeTiming = bi(c.str("officeTiming"), c.str("officeTiming")),
                        responsibilities = bi(c.str("responsibilities"), c.str("responsibilities")),
                        photoPath = c.firstNonBlank("imageUrl", "photoUrl", "url", "photoPath"),
                        accentHex = c.longVal("accentHex", 0xFF1565C0),
                        managerUserId = c.firstNonBlank("managerUserId", "manageUserId", "managerId", "ownerUserId", "userId").orEmpty()
                    )
                })
            }

            "furnitureProducts" -> listen("furnitureProducts") { snap ->
                cb.onFurniture(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val name = c.str("name")
                    if (name.isBlank()) return@mapNewestFirst null
                    FurnitureProduct(
                        id = id,
                        name = bi(name, name),
                        category = runCatching { FurnitureCategory.valueOf(c.str("category")) }.getOrDefault(FurnitureCategory.WOOD_BED),
                        materialTag = bi(c.str("materialTag"), c.str("materialTag")),
                        priceLabel = bi(c.str("priceLabel"), c.str("priceLabel")),
                        description = bi(c.str("description"), c.str("description")),
                        dimensions = bi(c.str("dimensions"), c.str("dimensions"))
                    )
                })
            }

            "bazaarItems" -> listen("bazaarItems") { snap ->
                cb.onBazaar(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val title = c.str("title")
                    if (title.isBlank()) return@mapNewestFirst null
                    BazaarItem(
                        id = id,
                        title = title,
                        priceLabel = c.str("priceLabel"),
                        category = runCatching { BazaarCategory.valueOf(c.str("category")) }.getOrDefault(BazaarCategory.OTHER),
                        description = c.str("description"),
                        sellerName = c.str("sellerName"),
                        sellerPhone = c.str("sellerPhone"),
                        location = c.str("location"),
                        postedTime = c.str("postedTime"),
                        sellerUid = c.str("sellerUid"),
                        imageUrl = c.firstNonBlank("imageUrl", "imageURL", "photoUrl", "url")
                    )
                })
            }

            "serviceProviders" -> listen("serviceProviders") { snap ->
                cb.onServices(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val name = c.str("name")
                    if (name.isBlank()) return@mapNewestFirst null
                    ServiceProvider(
                        id = id,
                        name = bi(name, name),
                        profession = bi(c.str("profession"), c.str("profession")),
                        category = runCatching { ServiceCategory.valueOf(c.str("category")) }.getOrDefault(ServiceCategory.ELECTRICIAN),
                        phone = c.str("phone"),
                        experience = bi(c.str("experience"), c.str("experience")),
                        area = bi(c.str("area"), c.str("area")),
                        rating = c.floatVal("rating", 4.8f),
                        visitingCharge = bi(c.str("visitingCharge"), c.str("visitingCharge"))
                    )
                })
            }

            "villageDoctors" -> listen("villageDoctors") { snap ->
                cb.onDoctors(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val name = c.str("name")
                    if (name.isBlank()) return@mapNewestFirst null
                    val clinic = c.str("clinicOrShopName")
                    val spec = c.str("specialization")
                    val addr = c.str("address")
                    val time = c.str("timing")
                    VillageDoctor(
                        id = id,
                        name = bi(name, name),
                        clinicOrShopName = bi(clinic, clinic),
                        specialization = bi(spec, spec),
                        phone = c.str("phone"),
                        address = bi(addr, addr),
                        timing = bi(time, time),
                        isAvailable24x7 = c.boolVal("isAvailable24x7", false)
                    )
                })
            }

            "emergencyContacts" -> listen("emergencyContacts") { snap ->
                cb.onEmergency(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val title = c.str("title")
                    if (title.isBlank()) return@mapNewestFirst null
                    EmergencyContact(
                        id = id,
                        title = bi(title, title),
                        subtitle = bi(c.str("subtitle"), c.str("subtitle")),
                        phone = c.str("phone"),
                        isUrgent = c.boolVal("isUrgent", false)
                    )
                })
            }

            "galleryPhotos" -> listen("galleryPhotos") { snap ->
                val uidNow = currentUid
                cb.onGallery(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val title = c.str("title")
                    if (title.isBlank()) return@mapNewestFirst null
                    val likedMap = c.child("likedBy")
                    val likesCount = likedMap.childrenCount.toInt().coerceAtLeast(c.intVal("likes", 0))
                    val isLiked = uidNow.isNotBlank() && likedMap.boolVal(uidNow, false)
                    GalleryPhoto(
                        id = id,
                        title = bi(title, title),
                        caption = bi(c.str("caption"), c.str("caption")),
                        category = runCatching { GalleryCategory.valueOf(c.str("category")) }.getOrDefault(GalleryCategory.FESTIVAL),
                        uploaderName = c.str("uploaderName"),
                        location = c.str("location"),
                        dateLabel = c.str("dateLabel"),
                        likes = likesCount,
                        isLiked = isLiked,
                        localImagePath = c.firstNonBlank("imageUrl", "photoUrl", "url", "localImagePath"),
                        accentHex = c.longVal("accentHex", 0xFF156B45)
                    )
                })
            }

            "villageAds" -> listen("villageAds") { snap ->
                cb.onAds(snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val src = c.firstNonBlank("imageUrl", "imageURL", "photoUrl", "photoURL", "url", "img", "localImagePath")
                        ?: return@mapNewestFirst null
                    VillageAd(
                        id = id,
                        drawableName = null,
                        localImagePath = src,
                        phone = c.str("phone")
                    )
                })
            }

            "developerTeam" -> listen("developerTeam") { snap ->
                val list = snap.mapNewestFirst { c ->
                    val id = c.key ?: return@mapNewestFirst null
                    val name = c.str("name")
                    if (name.isBlank()) return@mapNewestFirst null
                    DeveloperTeamMember(
                        id = id,
                        name = name,
                        roleType = runCatching { TeamMemberRole.valueOf(c.str("roleType")) }.getOrDefault(TeamMemberRole.TEAM_MEMBER),
                        roleTitle = c.str("roleTitle"),
                        bio = c.str("bio"),
                        photoPath = c.firstNonBlank("imageUrl", "photoUrl", "url", "photoPath"),
                        phone = c.str("phone"),
                        email = c.str("email"),
                        websiteOrSocial = c.str("websiteOrSocial")
                    )
                }
                cb.onDeveloperTeam(list)
            }
        }
    }

    // ==================== WRITE OPERATIONS TO FIREBASE RTDB ====================

    fun saveVehicle(v: Vehicle) {
        rootRef.child("vehicles").child(v.id).setValue(
            mapOf(
                "name" to v.name.hi,
                "type" to v.type.name,
                "driverName" to v.driverName.hi,
                "phone" to v.phone,
                "rateLabel" to v.rateLabel.hi,
                "capacity" to v.capacity.hi,
                "rating" to v.rating,
                "tripsCount" to v.tripsCount,
                "isAvailable" to v.isAvailable,
                "vehicleNumber" to v.vehicleNumber,
                "specialNote" to v.specialNote.hi,
                "approvalStatus" to v.approvalStatus.name,
                "ownerName" to v.ownerName,
                "ownerPhone" to v.ownerPhone,
                "managerUserId" to v.managerUserId,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun updateVehicleFields(vehicleId: String, updates: Map<String, Any>) {
        rootRef.child("vehicles").child(vehicleId).updateChildren(updates)
    }

    fun deleteVehicle(vehicleId: String) {
        rootRef.child("vehicles").child(vehicleId).removeValue()
    }

    fun saveBooking(b: VehicleBooking) {
        rootRef.child("bookings").child(b.id).setValue(
            mapOf(
                "vehicleId" to b.vehicleId,
                "vehicleName" to b.vehicleName,
                "driverName" to b.driverName,
                "driverPhone" to b.driverPhone,
                "pickup" to b.pickup,
                "drop" to b.drop,
                "dateTime" to b.dateTime,
                "passengerName" to b.passengerName,
                "notes" to b.notes,
                "createdAt" to b.createdAt,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun saveSchool(s: School) {
        rootRef.child("schools").child(s.id).setValue(
            mapOf(
                "name" to s.name.hi,
                "category" to s.category.name,
                "medium" to s.medium.hi,
                "classes" to s.classes.hi,
                "feeRange" to s.feeRange.hi,
                "address" to s.address.hi,
                "principalName" to s.principalName.hi,
                "phone" to s.phone,
                "facilities" to s.facilities.joinToString(",") { it.hi },
                "managerUserId" to s.managerUserId,
                "timing" to s.timing.hi,
                "notice" to s.notice,
                "admissionOpen" to s.admissionOpen,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun addSchoolReview(schoolId: String, r: SchoolReview) {
        rootRef.child("schools").child(schoolId).child("reviews").child(r.id).setValue(
            mapOf(
                "reviewerName" to r.reviewerName,
                "relation" to r.relation.hi,
                "rating" to r.rating,
                "comment" to r.comment,
                "date" to r.date,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun saveCoaching(c: CoachingCenter) {
        rootRef.child("coachings").child(c.id).setValue(
            mapOf(
                "name" to c.name.hi,
                "ownerName" to c.ownerName.hi,
                "category" to c.category.name,
                "subjects" to c.subjects.hi,
                "classes" to c.classes.hi,
                "feeRange" to c.feeRange.hi,
                "timing" to c.timing.hi,
                "address" to c.address.hi,
                "phone" to c.phone,
                "highlights" to c.highlights.joinToString(",") { it.hi },
                "managerUserId" to c.managerUserId,
                "notice" to c.notice,
                "admissionOpen" to c.admissionOpen,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun updateCoachingFields(coachingId: String, updates: Map<String, Any>) {
        rootRef.child("coachings").child(coachingId).updateChildren(updates)
    }

    fun updateSchoolFields(schoolId: String, updates: Map<String, Any>) {
        rootRef.child("schools").child(schoolId).updateChildren(updates)
    }

    fun updateStoreFields(storeId: String, updates: Map<String, Any>) {
        rootRef.child("stores").child(storeId).updateChildren(updates)
    }

    fun updateCoordinatorFields(coordinatorId: String, updates: Map<String, Any>) {
        rootRef.child("coordinators").child(coordinatorId).updateChildren(updates)
    }

    fun addTopper(node: String, ownerId: String, topper: CoachingTopper) {
        val photoVal = topper.photoPath ?: ""
        val map = mutableMapOf<String, Any>(
            "studentName" to topper.studentName.hi,
            "marks" to topper.marks,
            "examAndYear" to topper.examAndYear.hi,
            "achievement" to topper.achievement.hi,
            "photoPath" to photoVal,
            "accentHex" to topper.accentHex,
            "timestamp" to System.currentTimeMillis()
        )
        if (photoVal.startsWith("http://", ignoreCase = true) || photoVal.startsWith("https://", ignoreCase = true)) {
            map["imageUrl"] = photoVal
        }
        rootRef.child(node).child(ownerId).child("toppers").child(topper.id).setValue(map)
    }

    fun deleteTopper(node: String, ownerId: String, topperId: String) {
        rootRef.child(node).child(ownerId).child("toppers").child(topperId).removeValue()
    }

    fun addInstitutePhoto(node: String, ownerId: String, photo: InstitutePhoto) {
        val imgVal = photo.localImagePath ?: ""
        val map = mutableMapOf<String, Any>(
            "caption" to photo.caption.hi,
            "localImagePath" to imgVal,
            "accentHex" to photo.accentHex,
            "dateLabel" to photo.dateLabel,
            "timestamp" to System.currentTimeMillis()
        )
        if (imgVal.startsWith("http://", ignoreCase = true) || imgVal.startsWith("https://", ignoreCase = true)) {
            map["imageUrl"] = imgVal
        }
        rootRef.child(node).child(ownerId).child("galleryPhotos").child(photo.id).setValue(map)
    }

    fun deleteInstitutePhoto(node: String, ownerId: String, photoId: String) {
        rootRef.child(node).child(ownerId).child("galleryPhotos").child(photoId).removeValue()
    }

    fun deleteInquiry(node: String, inquiryId: String) {
        rootRef.child(node).child(inquiryId).removeValue()
    }

    fun saveInquiry(node: String, q: CoachingInquiry) {
        rootRef.child(node).child(q.id).setValue(
            mapOf(
                "coachingId" to q.coachingId,
                "coachingName" to q.coachingName,
                "type" to q.type.name,
                "studentName" to q.studentName,
                "parentName" to q.parentName,
                "studentClass" to q.studentClass,
                "phone" to q.phone,
                "preferredTimeOrBatch" to q.preferredTimeOrBatch,
                "notes" to q.notes,
                "date" to q.date,
                "status" to q.status.name,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun updateInquiryStatus(node: String, inquiryId: String, status: CoachingInquiryStatus) {
        rootRef.child(node).child(inquiryId).child("status").setValue(status.name)
    }

    fun saveComplaint(c: Complaint, reporterUid: String) {
        val map = mutableMapOf<String, Any>(
            "title" to c.title,
            "description" to c.description,
            "category" to c.category.name,
            "wardLocation" to c.wardLocation,
            "reporterName" to c.reporterName,
            "reporterPhone" to c.reporterPhone,
            "status" to c.status.name,
            "date" to c.date,
            "upvotes" to 1,
            "officialRemark" to (c.officialRemark?.hi ?: ""),
            "timestamp" to System.currentTimeMillis()
        )
        if (reporterUid.isNotBlank()) {
            map["upvotedBy"] = mapOf(reporterUid to true)
        }
        rootRef.child("complaints").child(c.id).setValue(map)
    }

    fun updateComplaintAction(complaintId: String, status: ComplaintStatus, remark: String) {
        rootRef.child("complaints").child(complaintId).updateChildren(
            mapOf("status" to status.name, "officialRemark" to remark)
        )
    }

    fun toggleComplaintUpvote(complaintId: String, uid: String, currentlyUpvoted: Boolean) {
        if (uid.isBlank()) return
        val ref = rootRef.child("complaints").child(complaintId).child("upvotedBy").child(uid)
        if (currentlyUpvoted) ref.removeValue() else ref.setValue(true)
    }

    fun saveNews(n: NewsItem) {
        rootRef.child("news").child(n.id).setValue(
            mapOf(
                "title" to n.title.hi,
                "summary" to n.summary.hi,
                "fullBody" to n.fullBody.hi,
                "category" to n.category.name,
                "dateLabel" to n.dateLabel.hi,
                "author" to n.author.hi,
                "isBreaking" to n.isBreaking,
                "shopOrOrgName" to n.shopOrOrgName,
                "contactPhone" to n.contactPhone,
                "location" to n.location,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun saveStore(s: VillageStore) {
        rootRef.child("stores").child(s.id).setValue(
            mapOf(
                "storeName" to s.storeName.hi,
                "category" to s.category.name,
                "ownerName" to s.ownerName.hi,
                "phone" to s.phone,
                "address" to s.address.hi,
                "timing" to s.timing.hi,
                "itemsSummary" to s.itemsSummary.hi,
                "hasHomeDelivery" to s.hasHomeDelivery,
                "ownerPhotoPath" to (s.ownerPhotoPath ?: ""),
                "accentHex" to s.accentHex,
                "managerUserId" to s.managerUserId,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun deleteStore(storeId: String) {
        rootRef.child("stores").child(storeId).removeValue()
    }

    fun saveCoordinator(c: VillageCoordinator) {
        rootRef.child("coordinators").child(c.id).setValue(
            mapOf(
                "name" to c.name.hi,
                "position" to c.position.hi,
                "roleType" to c.roleType.name,
                "phone" to c.phone,
                "address" to c.address.hi,
                "officeTiming" to c.officeTiming.hi,
                "responsibilities" to c.responsibilities.hi,
                "photoPath" to (c.photoPath ?: ""),
                "accentHex" to c.accentHex,
                "managerUserId" to c.managerUserId,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun deleteCoordinator(coordinatorId: String) {
        rootRef.child("coordinators").child(coordinatorId).removeValue()
    }

    fun saveFurnitureProduct(p: FurnitureProduct) {
        rootRef.child("furnitureProducts").child(p.id).setValue(
            mapOf(
                "name" to p.name.hi,
                "category" to p.category.name,
                "materialTag" to p.materialTag.hi,
                "priceLabel" to p.priceLabel.hi,
                "description" to p.description.hi,
                "dimensions" to p.dimensions.hi,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun saveBazaarItem(item: BazaarItem) {
        rootRef.child("bazaarItems").child(item.id).setValue(
            mapOf(
                "title" to item.title,
                "priceLabel" to item.priceLabel,
                "category" to item.category.name,
                "description" to item.description,
                "sellerName" to item.sellerName,
                "sellerPhone" to item.sellerPhone,
                "location" to item.location,
                "postedTime" to item.postedTime,
                "sellerUid" to item.sellerUid,
                "imageUrl" to (item.imageUrl ?: ""),
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun saveGalleryPhoto(p: GalleryPhoto, uploaderUid: String) {
        val map = mutableMapOf<String, Any>(
            "title" to p.title.hi,
            "caption" to p.caption.hi,
            "category" to p.category.name,
            "uploaderName" to p.uploaderName,
            "location" to p.location,
            "dateLabel" to p.dateLabel,
            "likes" to 1,
            "localImagePath" to (p.localImagePath ?: ""),
            "accentHex" to p.accentHex,
            "timestamp" to System.currentTimeMillis()
        )
        if (uploaderUid.isNotBlank()) {
            map["likedBy"] = mapOf(uploaderUid to true)
        }
        rootRef.child("galleryPhotos").child(p.id).setValue(map)
    }

    fun toggleGalleryLike(photoId: String, uid: String, currentlyLiked: Boolean) {
        if (uid.isBlank()) return
        val ref = rootRef.child("galleryPhotos").child(photoId).child("likedBy").child(uid)
        if (currentlyLiked) ref.removeValue() else ref.setValue(true)
    }

    fun saveAdBanner(ad: VillageAd) {
        val src = ad.localImagePath.orEmpty().trim()
        val isUrl = src.startsWith("http://", ignoreCase = true) || src.startsWith("https://", ignoreCase = true)
        rootRef.child("villageAds").child(ad.id).setValue(
            mapOf(
                "imageUrl" to if (isUrl) src else "",
                "drawableName" to (ad.drawableName ?: ""),
                "localImagePath" to if (isUrl) "" else src,
                "phone" to ad.phone,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun deleteAdBanner(adId: String) {
        rootRef.child("villageAds").child(adId).removeValue()
    }

    fun deleteSchool(schoolId: String) {
        rootRef.child("schools").child(schoolId).removeValue()
    }

    fun deleteCoaching(coachingId: String) {
        rootRef.child("coachings").child(coachingId).removeValue()
    }

    fun deleteComplaint(complaintId: String) {
        rootRef.child("complaints").child(complaintId).removeValue()
    }

    fun deleteNews(newsId: String) {
        rootRef.child("news").child(newsId).removeValue()
    }

    fun deleteGalleryPhoto(photoId: String) {
        rootRef.child("galleryPhotos").child(photoId).removeValue()
    }

    fun deleteFurnitureProduct(productId: String) {
        rootRef.child("furnitureProducts").child(productId).removeValue()
    }

    fun deleteBazaarItem(itemId: String) {
        rootRef.child("bazaarItems").child(itemId).removeValue()
    }

    fun deleteServiceProvider(providerId: String) {
        rootRef.child("serviceProviders").child(providerId).removeValue()
    }

    fun deleteEmergencyContact(contactId: String) {
        rootRef.child("emergencyContacts").child(contactId).removeValue()
    }

    fun saveVillageDoctor(doc: VillageDoctor) {
        rootRef.child("villageDoctors").child(doc.id).setValue(
            mapOf(
                "name" to doc.name.hi,
                "clinicOrShopName" to doc.clinicOrShopName.hi,
                "specialization" to doc.specialization.hi,
                "phone" to doc.phone,
                "address" to doc.address.hi,
                "timing" to doc.timing.hi,
                "isAvailable24x7" to doc.isAvailable24x7,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun deleteVillageDoctor(doctorId: String) {
        rootRef.child("villageDoctors").child(doctorId).removeValue()
    }

    fun updateNewsFields(newsId: String, updates: Map<String, Any>) {
        rootRef.child("news").child(newsId).updateChildren(updates)
    }

    fun updateFurnitureProductFields(productId: String, updates: Map<String, Any>) {
        rootRef.child("furnitureProducts").child(productId).updateChildren(updates)
    }

    fun updateBazaarItemFields(itemId: String, updates: Map<String, Any>) {
        rootRef.child("bazaarItems").child(itemId).updateChildren(updates)
    }

    fun updateServiceProviderFields(providerId: String, updates: Map<String, Any>) {
        rootRef.child("serviceProviders").child(providerId).updateChildren(updates)
    }

    fun updateVillageDoctorFields(doctorId: String, updates: Map<String, Any>) {
        rootRef.child("villageDoctors").child(doctorId).updateChildren(updates)
    }

    fun updateEmergencyContactFields(contactId: String, updates: Map<String, Any>) {
        rootRef.child("emergencyContacts").child(contactId).updateChildren(updates)
    }

    fun updateGalleryPhotoFields(photoId: String, updates: Map<String, Any>) {
        rootRef.child("galleryPhotos").child(photoId).updateChildren(updates)
    }

    fun saveServiceProvider(sp: ServiceProvider) {
        rootRef.child("serviceProviders").child(sp.id).setValue(
            mapOf(
                "name" to sp.name.hi,
                "profession" to sp.profession.hi,
                "category" to sp.category.name,
                "phone" to sp.phone,
                "experience" to sp.experience.hi,
                "area" to sp.area.hi,
                "rating" to sp.rating,
                "visitingCharge" to sp.visitingCharge.hi,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun saveEmergencyContact(contact: EmergencyContact) {
        rootRef.child("emergencyContacts").child(contact.id).setValue(
            mapOf(
                "title" to contact.title.hi,
                "subtitle" to contact.subtitle.hi,
                "phone" to contact.phone,
                "isUrgent" to contact.isUrgent,
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun saveDeveloperTeamMember(member: DeveloperTeamMember) {
        val photoVal = member.photoPath.orEmpty().trim()
        val isUrl = photoVal.startsWith("http://", true) || photoVal.startsWith("https://", true)
        rootRef.child("developerTeam").child(member.id).setValue(
            mapOf(
                "name" to member.name.trim(),
                "roleType" to member.roleType.name,
                "roleTitle" to member.roleTitle.trim(),
                "bio" to member.bio.trim(),
                "photoPath" to photoVal,
                "imageUrl" to if (isUrl) photoVal else "",
                "phone" to member.phone.trim(),
                "email" to member.email.trim(),
                "websiteOrSocial" to member.websiteOrSocial.trim(),
                "timestamp" to System.currentTimeMillis()
            )
        )
    }

    fun updateDeveloperTeamMemberFields(memberId: String, updates: Map<String, Any>) {
        rootRef.child("developerTeam").child(memberId).updateChildren(updates)
    }

    fun deleteDeveloperTeamMember(memberId: String) {
        rootRef.child("developerTeam").child(memberId).removeValue()
    }

    // ==================== HELPERS ====================

    private fun listen(path: String, keepSynced: Boolean = false, onData: (DataSnapshot) -> Unit) {
        synchronized(activeListenersByPath) {
            if (activeListenersByPath.containsKey(path)) return
            val ref = rootRef.child(path)
            if (keepSynced) {
                ref.keepSynced(true)
            }
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    // Parse snapshot on Dispatchers.Default so Main UI thread stays 100% free!
                    parseScope.launch {
                        runCatching { onData(snapshot) }
                    }
                }
                override fun onCancelled(error: DatabaseError) { /* Keep last state */ }
            }
            ref.addValueEventListener(listener)
            activeListenersByPath[path] = ref to listener
        }
    }

    private fun <T> DataSnapshot.mapNewestFirst(transform: (DataSnapshot) -> T?): List<T> {
        val indexed = children.toList().mapIndexedNotNull { idx, child ->
            val item = transform(child) ?: return@mapIndexedNotNull null
            Triple(child.sortTimestampMillis(), idx, item)
        }
        return indexed
            .sortedWith(compareByDescending<Triple<Long, Int, T>> { it.first }.thenByDescending { it.second })
            .map { it.third }
    }

    private fun DataSnapshot.sortTimestampMillis(): Long {
        // 1. Prefer explicit numeric timestamp fields
        for (field in listOf("timestamp", "createdAtMillis", "postedAt", "createdAt", "updatedAt")) {
            val v = longVal(field, 0L)
            if (v > 1_000_000_000_000L) return v          // Epoch millis
            if (v > 1_000_000_000L) return v * 1000L      // Epoch seconds
        }
        // 2. Extract embedded 13-digit epoch millis from key (e.g., news_1797..., notice_1797..., gal_1797...)
        val keyStr = key.orEmpty()
        val epochMatch = Regex("""(\d{13})""").find(keyStr)
        epochMatch?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { return it }

        // 3. Fallback: parse human-readable date/time strings (e.g., "16 Dec, 12:30 AM", "16 Dec 2026")
        val rawDate = firstNonBlank("dateLabel", "date", "createdAt", "postedTime").orEmpty()
            .substringAfter("•", "")
            .trim()
            .ifBlank { firstNonBlank("dateLabel", "date", "createdAt", "postedTime").orEmpty().trim() }
        if (rawDate.isNotBlank()) {
            val patterns = listOf(
                "dd MMM yyyy, hh:mm a",
                "dd MMM yyyy, h:mm a",
                "dd MMM yyyy",
                "dd MMM, hh:mm a",
                "dd MMM, h:mm a",
                "dd MMM",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
            )
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            for (pattern in patterns) {
                val parsed = runCatching {
                    val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = true }
                    sdf.parse(rawDate)
                }.getOrNull()
                if (parsed != null) {
                    val cal = java.util.Calendar.getInstance().apply { time = parsed }
                    if (!pattern.contains("yyyy")) {
                        cal.set(java.util.Calendar.YEAR, currentYear)
                    }
                    return cal.timeInMillis
                }
            }
        }
        return 0L
    }

    private fun parseToppers(snap: DataSnapshot): List<CoachingTopper> =
        snap.mapNewestFirst { t ->
            val id = t.key ?: return@mapNewestFirst null
            val name = t.str("studentName")
            if (name.isBlank()) return@mapNewestFirst null
            CoachingTopper(
                id = id,
                studentName = bi(name, name),
                marks = t.str("marks"),
                examAndYear = bi(t.str("examAndYear"), t.str("examAndYear")),
                achievement = bi(t.str("achievement"), t.str("achievement")),
                photoPath = t.firstNonBlank("imageUrl", "photoUrl", "url", "photoPath"),
                accentHex = t.longVal("accentHex", 0xFFE07314)
            )
        }

    private fun parseInstitutePhotos(snap: DataSnapshot): List<InstitutePhoto> =
        snap.mapNewestFirst { p ->
            val id = p.key ?: return@mapNewestFirst null
            val cap = p.str("caption")
            InstitutePhoto(
                id = id,
                caption = bi(cap, cap),
                localImagePath = p.firstNonBlank("imageUrl", "photoUrl", "url", "localImagePath"),
                accentHex = p.longVal("accentHex", 0xFF156B45),
                dateLabel = p.str("dateLabel")
            )
        }

    private fun parseInquiries(snap: DataSnapshot): List<CoachingInquiry> =
        snap.mapNewestFirst { c ->
            val id = c.key ?: return@mapNewestFirst null
            CoachingInquiry(
                id = id,
                coachingId = c.str("coachingId"),
                coachingName = c.str("coachingName"),
                type = runCatching { CoachingInquiryType.valueOf(c.str("type")) }.getOrDefault(CoachingInquiryType.ADMISSION),
                studentName = c.str("studentName"),
                parentName = c.str("parentName"),
                studentClass = c.str("studentClass"),
                phone = c.str("phone"),
                preferredTimeOrBatch = c.str("preferredTimeOrBatch"),
                notes = c.str("notes"),
                date = c.str("date"),
                status = runCatching { CoachingInquiryStatus.valueOf(c.str("status")) }.getOrDefault(CoachingInquiryStatus.NEW)
            )
        }

    private fun generateUniqueUserId(isSuperAdmin: Boolean): String {
        val prefix = if (isSuperAdmin) "CHU-SUP" else "CHU-USR"
        return "$prefix-${(1000..9999).random()}"
    }

    private fun DataSnapshot.str(key: String): String {
        val raw = child(key).value ?: return ""
        return when (raw) {
            is String -> raw
            is Number, is Boolean -> raw.toString()
            else -> ""
        }
    }

    private fun DataSnapshot.firstNonBlank(vararg keys: String): String? {
        for (k in keys) {
            val direct = str(k).trim()
            if (direct.isNotBlank()) return direct
        }
        // Case-insensitive fallback (e.g., imageURL, ImageUrl, photoURL, URL)
        val lowered = keys.map { it.lowercase() }.toSet()
        for (c in children) {
            val childKey = c.key?.lowercase() ?: continue
            if (childKey in lowered) {
                val raw = c.value?.toString()?.trim()
                if (!raw.isNullOrBlank()) return raw
            }
        }
        return null
    }

    private fun DataSnapshot.intVal(key: String, default: Int): Int {
        val raw = child(key).value ?: return default
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull() ?: default
            else -> default
        }
    }

    private fun DataSnapshot.longVal(key: String, default: Long): Long {
        val raw = child(key).value ?: return default
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull() ?: default
            else -> default
        }
    }

    private fun DataSnapshot.floatVal(key: String, default: Float): Float {
        val raw = child(key).value ?: return default
        return when (raw) {
            is Number -> raw.toFloat()
            is String -> raw.trim().toFloatOrNull() ?: default
            else -> default
        }
    }

    private fun DataSnapshot.boolVal(key: String, default: Boolean): Boolean {
        val raw = child(key).value ?: return default
        return when (raw) {
            is Boolean -> raw
            is String -> raw.trim().equals("true", ignoreCase = true)
            is Number -> raw.toInt() != 0
            else -> default
        }
    }
}
