package com.chuhari.village.model

import androidx.compose.runtime.Immutable

enum class AppLanguage {
    HINDI, ENGLISH
}

enum class UserRole(val label: BiText, val subtitle: BiText) {
    CUSTOMER(
        bi("नागरिक (Customer)", "Villager / Customer"),
        bi("गाड़ी बुकिंग, स्कूल रिव्यू, शिकायत व न्यूज़ देखें", "Book travel, review schools, file complaints & browse")
    ),
    MUKHIYA(
        bi("मुखिया जी (Mukhiya)", "Village Mukhiya"),
        bi("गाँव की सभी शिकायतें देखें और उन पर एक्शन लें", "View all village complaints & take official action")
    ),
    ADMIN(
        bi("एडमिन (Admin)", "Village Admin"),
        bi("गैलरी फ़ोटो, स्टोर, ड्राइवर और स्कूल जोड़ें", "Upload gallery photos, add stores, drivers & schools")
    ),
    SUPER_ADMIN(
        bi("सुपर एडमिन (Super Admin)", "Super Admin"),
        bi("विज्ञापन (Ads) पोस्ट करें और पूरे ऐप का पूर्ण नियंत्रण", "Post banner ads & full control over every feature")
    );

    val canManageAds: Boolean get() = this == SUPER_ADMIN
    val canUploadGallery: Boolean get() = this == ADMIN || this == SUPER_ADMIN
    val canAddStore: Boolean get() = this == ADMIN || this == SUPER_ADMIN
    val canManageCoordinators: Boolean get() = this == ADMIN || this == SUPER_ADMIN
    val canAddDriver: Boolean get() = this == ADMIN || this == SUPER_ADMIN
    val canAddSchool: Boolean get() = this == ADMIN || this == SUPER_ADMIN
    val canManageComplaints: Boolean get() = this == MUKHIYA || this == SUPER_ADMIN
}

@Immutable
data class AdminPermissions(
    val canUploadGallery: Boolean = true,
    val canAddStore: Boolean = true,
    val canManageCoordinators: Boolean = true,
    val canAddDriver: Boolean = true,
    val canAddSchool: Boolean = true,
    val canManageComplaints: Boolean = false
)

@Immutable
data class AdminRecord(
    val uid: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: UserRole = UserRole.ADMIN,
    val assignedBy: String = "",
    val assignedAt: String = "",
    val permissions: AdminPermissions = AdminPermissions()
)

@Immutable
data class UserSession(
    val uid: String = "",
    val userId: String,
    val role: UserRole,
    val name: String,
    val email: String = "",
    val phone: String = "",
    val wardAddress: String = "चुहड़ी गाँव",
    val adminPermissions: AdminPermissions? = null
) {
    val canManageAds: Boolean get() = role == UserRole.SUPER_ADMIN
    val canUploadGallery: Boolean get() = when (role) {
        UserRole.SUPER_ADMIN -> true
        UserRole.ADMIN -> adminPermissions?.canUploadGallery ?: true
        else -> false
    }
    val canAddStore: Boolean get() = when (role) {
        UserRole.SUPER_ADMIN -> true
        UserRole.ADMIN -> adminPermissions?.canAddStore ?: true
        else -> false
    }
    val canManageCoordinators: Boolean get() = when (role) {
        UserRole.SUPER_ADMIN -> true
        UserRole.ADMIN -> adminPermissions?.canManageCoordinators ?: true
        else -> false
    }
    val canAddDriver: Boolean get() = when (role) {
        UserRole.SUPER_ADMIN -> true
        UserRole.ADMIN -> adminPermissions?.canAddDriver ?: true
        else -> false
    }
    val canAddSchool: Boolean get() = when (role) {
        UserRole.SUPER_ADMIN -> true
        UserRole.ADMIN -> adminPermissions?.canAddSchool ?: true
        else -> false
    }
    val canManageComplaints: Boolean get() = when (role) {
        UserRole.SUPER_ADMIN, UserRole.MUKHIYA -> true
        UserRole.ADMIN -> adminPermissions?.canManageComplaints ?: false
        else -> false
    }
}

@Immutable
data class KnownUserRecord(
    val uid: String = "",
    val userId: String,
    val name: String,
    val email: String = "",
    val phone: String = "",
    val role: UserRole
)

@Immutable
data class BiText(val hi: String, val en: String) {
    fun get(lang: AppLanguage): String = if (lang == AppLanguage.HINDI) hi else en
}

fun bi(hi: String, en: String) = BiText(hi, en)

// ==================== TRAVEL & VEHICLES ====================

enum class VehicleType(val label: BiText) {
    ALL(bi("सभी गाड़ी", "All Vehicles")),
    AUTO(bi("ऑटो / ई-रिक्शा", "Auto / E-Rickshaw")),
    CAR(bi("कार / बोलेरो", "Car / Bolero")),
    TRACTOR(bi("ट्रैक्टर / ट्रॉली", "Tractor / Trolley")),
    TEMPO(bi("टेम्पो / पिकअप", "Tempo / Pickup")),
    BUS(bi("बस / शादी बुकिंग", "Bus / Shaadi"))
}

enum class VehicleApprovalStatus(val label: BiText) {
    PENDING(bi("अप्रूवल बाकी", "Pending Approval")),
    APPROVED(bi("मंजूर • लाइव", "Approved • Live")),
    REJECTED(bi("अस्वीकृत", "Rejected"))
}

fun matchesManagerRef(managerRef: String, session: UserSession?): Boolean {
    if (session == null) return false
    val raw = managerRef.trim()
    if (raw.isBlank()) return false
    return raw.split(",", ";").any { part ->
        val token = part.trim()
        token.isNotBlank() && (
            token.equals(session.userId.trim(), ignoreCase = true) ||
                (session.email.isNotBlank() && token.equals(session.email.trim(), ignoreCase = true)) ||
                (session.uid.isNotBlank() && token == session.uid.trim())
            )
    }
}

@Immutable
data class Vehicle(
    val id: String,
    val name: BiText,
    val type: VehicleType,
    val driverName: BiText,
    val phone: String,
    val rateLabel: BiText,
    val capacity: BiText,
    val rating: Float,
    val tripsCount: Int,
    val isAvailable: Boolean,
    val vehicleNumber: String,
    val specialNote: BiText,
    val approvalStatus: VehicleApprovalStatus = VehicleApprovalStatus.APPROVED,
    val ownerName: String = "",
    val ownerPhone: String = "",
    val managerUserId: String = ""
) {
    fun isOwnedBy(session: UserSession?): Boolean {
        if (session == null) return false
        if (matchesManagerRef(managerUserId, session)) return true
        if (ownerPhone.isNotBlank() && session.phone.isNotBlank()) {
            return ownerPhone.trim() == session.phone.trim()
        }
        return ownerName.isNotBlank() && ownerName.equals(session.name.trim(), ignoreCase = true)
    }
}

@Immutable
data class VehicleBooking(
    val id: String,
    val vehicleId: String,
    val vehicleName: String,
    val driverName: String,
    val driverPhone: String,
    val pickup: String,
    val drop: String,
    val dateTime: String,
    val passengerName: String,
    val notes: String,
    val status: BiText = bi("कन्फर्म हो गई", "Confirmed"),
    val createdAt: String
)

@Immutable
data class BusTiming(
    val route: BiText,
    val departureTimes: String,
    val fare: String,
    val stand: BiText
)

// ==================== SCHOOLS & REVIEWS (SCHOOLS ONLY) ====================

enum class SchoolCategory(val label: BiText) {
    ALL(bi("सभी स्कूल", "All Schools")),
    PRIMARY(bi("प्राइमरी / मिडिल", "Primary / Middle")),
    HIGH_SCHOOL(bi("हाई स्कूल (+2)", "High School (+2)")),
    PRIVATE_SCHOOL(bi("प्राइवेट / CBSE", "Private / CBSE"))
}

@Immutable
data class SchoolReview(
    val id: String,
    val reviewerName: String,
    val relation: BiText, // e.g., Parent, Student
    val rating: Int,
    val comment: String,
    val date: String
)

@Immutable
data class InstitutePhoto(
    val id: String,
    val caption: BiText,
    val localImagePath: String? = null,
    val accentHex: Long = 0xFF156B45,
    val dateLabel: String = ""
)

@Immutable
data class School(
    val id: String,
    val name: BiText,
    val category: SchoolCategory,
    val medium: BiText,
    val classes: BiText,
    val feeRange: BiText,
    val address: BiText,
    val principalName: BiText,
    val phone: String,
    val facilities: List<BiText>,
    val reviews: List<SchoolReview>,
    val toppers: List<CoachingTopper> = emptyList(),
    val galleryPhotos: List<InstitutePhoto> = emptyList(),
    val managerUserId: String = "",
    val timing: BiText = bi("", ""),
    val notice: String = "",
    val admissionOpen: Boolean = true
) {
    val averageRating: Float
        get() = if (reviews.isEmpty()) 0f else reviews.map { it.rating }.average().toFloat()

    fun isManagedBy(session: UserSession?): Boolean = matchesManagerRef(managerUserId, session)
}

// ==================== COMPLAINTS & PANCHAYAT ====================

enum class ComplaintCategory(val label: BiText) {
    ALL(bi("सभी", "All")),
    ROAD(bi("सड़क / रास्ता", "Road")),
    ELECTRICITY(bi("बिजली / ट्रांसफार्मर", "Electricity")),
    WATER(bi("पानी / हैंडपंप", "Water")),
    DRAINAGE(bi("नाली / सफाई", "Drainage")),
    STREET_LIGHT(bi("स्ट्रीट लाइट", "Street Light")),
    OTHER(bi("अन्य समस्या", "Other"))
}

enum class ComplaintStatus(val label: BiText, val stepIndex: Int) {
    SUBMITTED(bi("दर्ज हुई", "Submitted"), 0),
    IN_PROGRESS(bi("कार्य प्रगति पर", "In Progress"), 1),
    RESOLVED(bi("समाधान हो गया", "Resolved"), 2)
}

@Immutable
data class Complaint(
    val id: String,
    val title: String,
    val description: String,
    val category: ComplaintCategory,
    val wardLocation: String,
    val reporterName: String,
    val reporterPhone: String,
    val status: ComplaintStatus,
    val date: String,
    val upvotes: Int,
    val isUpvoted: Boolean = false,
    val officialRemark: BiText? = null
)

// ==================== NEWS & NOTICES ====================

enum class NewsCategory(val label: BiText) {
    ALL(bi("सभी खबरें", "All News")),
    VACANCY(bi("नौकरी / वेकेंसी", "Jobs / Vacancy")),
    SHOP_SERVICE(bi("दुकान / प्रमाण-पत्र", "Shop / Certificates")),
    ALERT(bi("ज़रूरी सूचना", "Urgent Alert")),
    PANCHAYAT(bi("ग्राम सभा", "Panchayat")),
    SCHEMES(bi("सरकारी योजना", "Govt Schemes")),
    EVENTS(bi("त्योहार व खेल", "Events & Sports"))
}

@Immutable
data class NewsItem(
    val id: String,
    val title: BiText,
    val summary: BiText,
    val fullBody: BiText,
    val category: NewsCategory,
    val dateLabel: BiText,
    val author: BiText,
    val isBreaking: Boolean = false,
    val shopOrOrgName: String = "",
    val contactPhone: String = "",
    val location: String = ""
)

// ==================== EMERGENCY CONTACTS & VILLAGE DOCTORS ====================

@Immutable
data class VillageDoctor(
    val id: String,
    val name: BiText,
    val clinicOrShopName: BiText,
    val specialization: BiText,
    val phone: String,
    val address: BiText,
    val timing: BiText,
    val isAvailable24x7: Boolean = false
)

@Immutable
data class EmergencyContact(
    val id: String,
    val title: BiText,
    val subtitle: BiText,
    val phone: String,
    val isUrgent: Boolean = false
)

// ==================== LOCAL SERVICES / MISTRI ====================

enum class ServiceCategory(val label: BiText) {
    ALL(bi("सभी सेवाएं", "All")),
    ELECTRICIAN(bi("इलेक्ट्रीशियन", "Electrician")),
    PLUMBER(bi("प्लंबर / मोटर", "Plumber")),
    MISTRI(bi("राजमिस्त्री", "Mason / Mistri")),
    MECHANIC(bi("मैकेनिक", "Mechanic")),
    SHAADI(bi("टेंट / हलवाई / DJ", "Tent / Halwai / DJ")),
    DOCTOR(bi("डॉक्टर / मेडिकल", "Doctor / Medical"))
}

@Immutable
data class ServiceProvider(
    val id: String,
    val name: BiText,
    val profession: BiText,
    val category: ServiceCategory,
    val phone: String,
    val experience: BiText,
    val area: BiText,
    val rating: Float,
    val visitingCharge: BiText
)

// ==================== MANDI BHAV & GOVT SCHEMES ====================

@Immutable
data class MandiRate(
    val cropName: BiText,
    val unit: BiText,
    val minPrice: Int,
    val maxPrice: Int,
    val trendDelta: Int // positive = up, negative = down, 0 = stable
)

@Immutable
data class GovtScheme(
    val id: String,
    val name: BiText,
    val benefit: BiText,
    val documentsNeeded: BiText,
    val whereToApply: BiText
)

// ==================== GAON BAZAAR (BUY/SELL/RENT) ====================

enum class BazaarCategory(val label: BiText) {
    ALL(bi("सभी", "All")),
    LIVESTOCK(bi("पशु (गाय/भैंस)", "Livestock")),
    VEHICLES(bi("बाइक / साइकिल", "Bikes / Vehicles")),
    MOBILE_ELECTRONICS(bi("मोबाइल / इलेक्ट्रॉनिक्स", "Mobiles / Tech")),
    FARM_RENT(bi("खेती / अनाज", "Farm / Crops")),
    SHOPS(bi("किराना / सब्ज़ी", "Grocery / Shops")),
    PROPERTY(bi("कमरा / ज़मीन", "Room / Land")),
    OTHER(bi("अन्य सामान", "Other Items"))
}

@Immutable
data class BazaarItem(
    val id: String,
    val title: String,
    val priceLabel: String,
    val category: BazaarCategory,
    val description: String,
    val sellerName: String,
    val sellerPhone: String,
    val location: String,
    val postedTime: String,
    val sellerUid: String = "",
    val imageUrl: String? = null
)

// ==================== VILLAGE GALLERY (FUNCTION PHOTOS) ====================

enum class GalleryCategory(val label: BiText) {
    ALL(bi("सभी फ़ोटो", "All Photos")),
    FESTIVAL(bi("त्योहार / पूजा", "Festival")),
    SPORTS(bi("खेल / क्रिकेट", "Sports")),
    SCHOOL_EVENT(bi("स्कूल कार्यक्रम", "School Event")),
    WEDDING(bi("शादी / समारोह", "Wedding / Feast")),
    PANCHAYAT(bi("ग्राम सभा / विकास", "Panchayat"))
}

@Immutable
data class GalleryPhoto(
    val id: String,
    val title: BiText,
    val caption: BiText,
    val category: GalleryCategory,
    val uploaderName: String,
    val location: String,
    val dateLabel: String,
    val likes: Int,
    val isLiked: Boolean = false,
    val localImagePath: String? = null, // Saved photo file path for user uploads
    val accentHex: Long = 0xFF156B45
)

// ==================== FURNITURE STORE (RK FURNITURE & STEEL, CHUHARI) ====================

enum class FurnitureCategory(val label: BiText) {
    ALL(bi("सभी सामान", "All Items")),
    WOOD_BED(bi("सागवान पलंग", "Sagwan Beds")),
    STEEL_ALMIRAH(bi("स्टील अलमारी", "Steel Almirah")),
    SOFA_CHAIR(bi("सोफा व कुर्सी", "Sofa & Chairs")),
    DINING(bi("डाइनिंग व टेबल", "Dining & Tables")),
    STEEL_UTILITY(bi("स्टील बेड / रैक", "Steel Beds & Racks")),
    WEDDING_COMBO(bi("शादी पैकेज", "Wedding Package"))
}

@Immutable
data class FurnitureProduct(
    val id: String,
    val name: BiText,
    val category: FurnitureCategory,
    val materialTag: BiText,
    val priceLabel: BiText,
    val description: BiText,
    val dimensions: BiText,
    val isCustomAvailable: Boolean = true
)

// ==================== VILLAGE STORES (GAON KI DUKAAN) ====================

enum class StoreCategory(val label: BiText) {
    ALL(bi("सभी दुकान", "All Stores")),
    KIRANA(bi("किराना / राशन", "Kirana / Grocery")),
    MEDICAL(bi("मेडिकल स्टोर", "Medical Store")),
    HARDWARE(bi("हार्डवेयर / सीमेंट", "Hardware / Cement")),
    GARMENTS(bi("कपड़ा / जूता", "Clothes & Shoes")),
    ELECTRONICS(bi("मोबाइल / CSC", "Mobile / CSC")),
    SWEETS_DAIRY(bi("मिठाई / डेयरी", "Sweets & Dairy"))
}

@Immutable
data class VillageStore(
    val id: String,
    val storeName: BiText,
    val category: StoreCategory,
    val ownerName: BiText,
    val phone: String,
    val address: BiText,
    val timing: BiText,
    val itemsSummary: BiText,
    val hasHomeDelivery: Boolean = false,
    val ownerPhotoPath: String? = null,
    val accentHex: Long = 0xFF156B45,
    val managerUserId: String = ""
) {
    fun isManagedBy(session: UserSession?): Boolean = matchesManagerRef(managerUserId, session)
}

// ==================== VILLAGE COORDINATORS (MUKHIYA, PRAMUKH, SARPANCH) ====================

enum class CoordinatorRoleType(val label: BiText) {
    ALL(bi("सभी प्रतिनिधि", "All")),
    MUKHIYA_SARPANCH(bi("मुखिया / सरपंच", "Mukhiya / Sarpanch")),
    PRAMUKH_BLOCK(bi("प्रमुख / ब्लॉक", "Pramukh / Block")),
    WARD_MEMBER(bi("वार्ड सदस्य", "Ward Member")),
    PANCHAYAT_STAFF(bi("पंचायत कर्मी", "Panchayat Staff"))
}

@Immutable
data class VillageCoordinator(
    val id: String,
    val name: BiText,
    val position: BiText,
    val roleType: CoordinatorRoleType,
    val phone: String,
    val address: BiText,
    val officeTiming: BiText,
    val responsibilities: BiText,
    val photoPath: String? = null,
    val accentHex: Long = 0xFF1565C0,
    val managerUserId: String = ""
) {
    fun isManagedBy(session: UserSession?): Boolean = matchesManagerRef(managerUserId, session)
}

// ==================== COACHING CENTERS, TOPPERS & ADMISSION/CALLBACK ====================

enum class CoachingCategory(val label: BiText) {
    ALL(bi("सभी कोचिंग", "All Coaching")),
    BOARD_EXAM(bi("बोर्ड (8वीं–12वीं)", "Board (8th–12th)")),
    COMPETITIVE(bi("नवोदय / सैनिक / SSC", "Navodaya / Comp.")),
    COMPUTER(bi("कंप्यूटर ट्रेनिंग", "Computer")),
    SPOKEN_FOUNDATION(bi("फाउंडेशन / इंग्लिश", "Foundation / English"))
}

@Immutable
data class CoachingTopper(
    val id: String,
    val studentName: BiText,
    val marks: String,
    val examAndYear: BiText,
    val achievement: BiText,
    val photoPath: String? = null,
    val accentHex: Long = 0xFFE07314
)

@Immutable
data class CoachingCenter(
    val id: String,
    val name: BiText,
    val ownerName: BiText,
    val category: CoachingCategory,
    val subjects: BiText,
    val classes: BiText,
    val feeRange: BiText,
    val timing: BiText,
    val address: BiText,
    val phone: String,
    val highlights: List<BiText>,
    val toppers: List<CoachingTopper>,
    val galleryPhotos: List<InstitutePhoto> = emptyList(),
    val managerUserId: String = "",
    val notice: String = "",
    val admissionOpen: Boolean = true
) {
    fun isManagedBy(session: UserSession?): Boolean = matchesManagerRef(managerUserId, session)
}

enum class CoachingInquiryType(val label: BiText) {
    ADMISSION(bi("एडमिशन आवेदन", "Admission Request")),
    CALLBACK(bi("कॉल बैक रिक्वेस्ट", "Call Back Request"))
}

enum class CoachingInquiryStatus(val label: BiText) {
    NEW(bi("नया आवेदन", "New Request")),
    CONTACTED(bi("संपर्क किया गया", "Contacted")),
    ADMITTED(bi("एडमिशन कन्फर्म", "Admitted"))
}

@Immutable
data class CoachingInquiry(
    val id: String,
    val coachingId: String,
    val coachingName: String,
    val type: CoachingInquiryType,
    val studentName: String,
    val parentName: String,
    val studentClass: String,
    val phone: String,
    val preferredTimeOrBatch: String,
    val notes: String,
    val date: String,
    val status: CoachingInquiryStatus = CoachingInquiryStatus.NEW
)

// ==================== LOCAL VILLAGE ADS (IMAGE-ONLY BANNERS) ====================

@Immutable
data class VillageAd(
    val id: String,
    val drawableName: String? = null,   // Demo drawable resource name (e.g., "ad_banner_1")
    val localImagePath: String? = null, // Uploaded ad image path by Super Admin
    val phone: String = ""              // Optional tap-to-call number
)

// ==================== APP DEVELOPER & TEAM (MULTIPLE MEMBERS — SUPER ADMIN CRUD) ====================

enum class TeamMemberRole(val label: BiText, val accentHex: Long) {
    ALL(bi("सभी", "All"), 0xFF0F766E),
    DEVELOPER(bi("डेवलपर", "Developer"), 0xFF0369A1),
    SANCHALAK(bi("संचालक", "Sanchalak"), 0xFF7C3AED),
    TEAM_MEMBER(bi("टीम सदस्य", "Team Member"), 0xFF0F766E),
    ADVISOR(bi("सलाहकार / सहयोगी", "Advisor"), 0xFFD97706)
}

@Immutable
data class DeveloperTeamMember(
    val id: String,
    val name: String,
    val roleType: TeamMemberRole = TeamMemberRole.DEVELOPER,
    val roleTitle: String = "",
    val bio: String = "",
    val photoPath: String? = null,
    val phone: String = "",
    val email: String = "",
    val websiteOrSocial: String = ""
)

val DefaultDemoDeveloperTeam: List<DeveloperTeamMember> = listOf(
    DeveloperTeamMember(
        id = "demo_dev_1",
        name = "विवेक कुमार (Vivek Kumar)",
        roleType = TeamMemberRole.DEVELOPER,
        roleTitle = "ऐप डेवलपर व क्रिएटर",
        bio = "चुहड़ी गाँव को डिजिटल और स्मार्ट बनाने की पहल — गाँव के हर नागरिक तक शिक्षा, स्वास्थ्य, ट्रैवल और पंचायत की हर सुविधा एक टैप में।",
        phone = "+91 70000 00000",
        email = "vivekbettiah2005@gmail.com",
        websiteOrSocial = "चुहड़ी, पश्चिम चंपारण (बिहार)"
    ),
    DeveloperTeamMember(
        id = "demo_sanchalak_2",
        name = "चुहड़ी डिजिटल मंच",
        roleType = TeamMemberRole.SANCHALAK,
        roleTitle = "मुख्य संचालक (Sanchalak)",
        bio = "गाँव के सभी स्कूलों, कोचिंग, दुकानों, डॉक्टरों और पंचायत सूचनाओं का प्रबंधन व सत्यापन।",
        websiteOrSocial = "चुहड़ी बाज़ार, पश्चिम चंपारण"
    ),
    DeveloperTeamMember(
        id = "demo_team_3",
        name = "चुहड़ी युवा सहयोग टीम",
        roleType = TeamMemberRole.TEAM_MEMBER,
        roleTitle = "कोर टीम सदस्य",
        bio = "गाँव की ताज़ा खबरें, कार्यक्रमों की गैलरी और ग्रामीण मदद के लिए सक्रिय स्वयंसेवक टीम।",
        websiteOrSocial = "चुहड़ी गाँव, बिहार"
    )
)
