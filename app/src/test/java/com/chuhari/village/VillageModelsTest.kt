package com.chuhari.village

import com.chuhari.village.data.VillageSampleData
import com.chuhari.village.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VillageModelsTest {

    @Test
    fun biTextReturnsCorrectLanguage() {
        val text = bi("चुहड़ी गाँव", "Chuhari Village")
        assertEquals("चुहड़ी गाँव", text.get(AppLanguage.HINDI))
        assertEquals("Chuhari Village", text.get(AppLanguage.ENGLISH))
    }

    @Test
    fun rtdbAndShowroomConstantsAreConfigured() {
        assertEquals("https://chuhari-village-default-rtdb.firebaseio.com", VillageSampleData.RTDB_URL)
        assertEquals("+919931591205", VillageSampleData.rkFurniturePhone)
    }

    @Test
    fun schoolAverageRatingComputesCorrectly() {
        val emptySchool = School(
            id = "s1",
            name = bi("स्कूल", "School"),
            category = SchoolCategory.HIGH_SCHOOL,
            medium = bi("हिंदी", "Hindi"),
            classes = bi("1-12", "1-12"),
            feeRange = bi("निःशुल्क", "Free"),
            address = bi("चुहड़ी", "Chuhari"),
            principalName = bi("प्रधानाध्यापक", "Principal"),
            phone = "+919999999999",
            facilities = emptyList(),
            reviews = emptyList()
        )
        assertEquals(0f, emptySchool.averageRating, 0.01f)

        val ratedSchool = emptySchool.copy(
            reviews = listOf(
                SchoolReview("r1", "A", bi("अभिभावक", "Parent"), 5, "Great", "Today"),
                SchoolReview("r2", "B", bi("अभिभावक", "Parent"), 3, "Good", "Today")
            )
        )
        assertEquals(4.0f, ratedSchool.averageRating, 0.01f)
    }

    @Test
    fun fourTierRolePermissionsEnforcedStrictly() {
        // Super Admin can do everything including Ads, Complaints, Gallery, Stores, Coordinators, Coachings, Drivers, Schools
        assertTrue(UserRole.SUPER_ADMIN.canManageAds)
        assertTrue(UserRole.SUPER_ADMIN.canUploadGallery)
        assertTrue(UserRole.SUPER_ADMIN.canAddStore)
        assertTrue(UserRole.SUPER_ADMIN.canAddDriver)
        assertTrue(UserRole.SUPER_ADMIN.canAddSchool)
        assertTrue(UserRole.SUPER_ADMIN.canManageComplaints)
        assertTrue(UserRole.SUPER_ADMIN.canManageCoordinators)

        // Admin can upload gallery, add stores, coordinators, drivers, schools, coachings — NOT ads, NOT complaints
        assertFalse(UserRole.ADMIN.canManageAds)
        assertTrue(UserRole.ADMIN.canUploadGallery)
        assertTrue(UserRole.ADMIN.canAddStore)
        assertTrue(UserRole.ADMIN.canAddDriver)
        assertTrue(UserRole.ADMIN.canAddSchool)
        assertTrue(UserRole.ADMIN.canManageCoordinators)
        assertFalse(UserRole.ADMIN.canManageComplaints)

        // Mukhiya can manage complaints — NOT ads/gallery/stores/drivers/schools
        assertTrue(UserRole.MUKHIYA.canManageComplaints)
        assertFalse(UserRole.MUKHIYA.canManageAds)
        assertFalse(UserRole.MUKHIYA.canUploadGallery)
        assertFalse(UserRole.MUKHIYA.canAddStore)
        assertFalse(UserRole.MUKHIYA.canAddDriver)
        assertFalse(UserRole.MUKHIYA.canAddSchool)

        // Customer has read/request permissions only (plus open news posting & own vehicle registration)
        assertFalse(UserRole.CUSTOMER.canManageAds)
        assertFalse(UserRole.CUSTOMER.canUploadGallery)
        assertFalse(UserRole.CUSTOMER.canAddStore)
        assertFalse(UserRole.CUSTOMER.canAddDriver)
        assertFalse(UserRole.CUSTOMER.canAddSchool)
        assertFalse(UserRole.CUSTOMER.canManageComplaints)
        assertFalse(UserRole.CUSTOMER.canManageCoordinators)
    }

    @Test
    fun vehicleApprovalAndOwnershipChecksWork() {
        val owner = UserSession(
            uid = "uid_1",
            email = "ramesh@gmail.com",
            role = UserRole.CUSTOMER,
            name = "रमेश कुमार",
            phone = "+919876500001",
            userId = "CHU-USR-1001"
        )
        val delegatedManager = UserSession(
            uid = "uid_2",
            email = "manager@gmail.com",
            role = UserRole.CUSTOMER,
            name = "विजय यादव",
            phone = "+919876500099",
            userId = "CHU-USR-2002"
        )
        val stranger = UserSession(
            uid = "uid_3",
            email = "other@gmail.com",
            role = UserRole.CUSTOMER,
            name = "सुरेश",
            phone = "+919876500002",
            userId = "CHU-USR-3003"
        )

        val vehicle = Vehicle(
            id = "v_test",
            name = bi("बोलेरो", "Bolero"),
            type = VehicleType.CAR,
            driverName = bi("रमेश कुमार", "Ramesh"),
            phone = "+919876500001",
            rateLabel = bi("₹14/किमी", "₹14/km"),
            capacity = bi("7 सीटर", "7 Seater"),
            rating = 5.0f,
            tripsCount = 0,
            isAvailable = true,
            vehicleNumber = "BR-22-AB-1111",
            specialNote = bi("AC", "AC"),
            approvalStatus = VehicleApprovalStatus.PENDING,
            ownerName = "रमेश कुमार",
            ownerPhone = "+919876500001",
            managerUserId = "CHU-USR-2002"
        )

        assertTrue(vehicle.isOwnedBy(owner))
        assertTrue(vehicle.isOwnedBy(delegatedManager))
        assertFalse(vehicle.isOwnedBy(stranger))
    }

    @Test
    fun coachingDelegationMatchesUniqueUserId() {
        val coaching = CoachingCenter(
            id = "c1",
            name = bi("चुहड़ी साइंस क्लासेस", "Chuhari Science Classes"),
            ownerName = bi("अमित सर", "Amit Sir"),
            category = CoachingCategory.BOARD_EXAM,
            subjects = bi("गणित, विज्ञान", "Maths, Science"),
            classes = bi("9-12", "9-12"),
            feeRange = bi("₹500/माह", "₹500/mo"),
            timing = bi("सुबह 6-9", "6-9 AM"),
            address = bi("चुहड़ी चौक", "Chuhari Chowk"),
            phone = "+919999999999",
            highlights = emptyList(),
            toppers = emptyList(),
            managerUserId = "CHU-USR-4829"
        )

        val assignedOwner = UserSession(
            uid = "uid_c1",
            email = "amit@gmail.com",
            role = UserRole.CUSTOMER,
            name = "अमित सर",
            phone = "9999999999",
            userId = "CHU-USR-4829"
        )
        val otherUser = UserSession(
            uid = "uid_c2",
            email = "other@gmail.com",
            role = UserRole.CUSTOMER,
            name = "अन्य",
            phone = "8888888888",
            userId = "CHU-USR-1111"
        )

        assertTrue(coaching.isManagedBy(assignedOwner))
        assertFalse(coaching.isManagedBy(otherUser))
    }

    @Test
    fun perAdminGranularPermissionsOverrideRoleDefaults() {
        val restrictedAdmin = UserSession(
            uid = "uid_adm",
            userId = "CHU-USR-5555",
            role = UserRole.ADMIN,
            name = "Admin 1",
            email = "admin1@gmail.com",
            adminPermissions = AdminPermissions(
                canUploadGallery = true,
                canAddStore = false,
                canManageCoordinators = false,
                canAddDriver = false,
                canAddSchool = true,
                canManageComplaints = true
            )
        )
        assertTrue(restrictedAdmin.canUploadGallery)
        assertTrue(restrictedAdmin.canAddSchool)
        assertTrue(restrictedAdmin.canManageComplaints)
        assertFalse(restrictedAdmin.canAddStore)
        assertFalse(restrictedAdmin.canAddDriver)
        assertFalse(restrictedAdmin.canManageCoordinators)
        assertFalse(restrictedAdmin.canManageAds)
    }
}
