package com.chuhari.village.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.*
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelScreen(
    uiState: VillageUiState,
    onBookVehicle: (Vehicle, String, String, String, String, String) -> VehicleBooking,
    onRegisterMyVehicle: (String, VehicleType, String, String, String, String, String, String) -> Vehicle,
    onApproveVehicle: (String) -> Boolean = { false },
    onRejectVehicle: (String) -> Boolean = { false },
    onToggleVehicleAvailability: (String) -> Boolean = { false },
    onUpdateMyVehicle: (String, String, VehicleType, String, String, String, String, String, String) -> Boolean = { _, _, _, _, _, _, _, _, _ -> false },
    onDeleteMyVehicle: (String) -> Boolean = { false },
    onRequireLogin: (BiText) -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val lang = uiState.language
    val context = LocalContext.current
    val isApprover = uiState.canAddDriver // Admin & Super Admin
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN

    // 0 = Book Vehicle, 1 = My Vehicles / Approvals, 2 = My Bookings
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedType by remember { mutableStateOf(VehicleType.ALL) }
    var bookingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var confirmedBooking by remember { mutableStateOf<VehicleBooking?>(null) }
    var showRegisterSheet by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var deletingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var submittedVehicleDialog by remember { mutableStateOf<Vehicle?>(null) }

    // Public list: ONLY approved vehicles!
    val approvedVehicles = remember(uiState.vehicles, selectedType) {
        uiState.vehicles.filter { v ->
            v.approvalStatus == VehicleApprovalStatus.APPROVED &&
                (selectedType == VehicleType.ALL || v.type == selectedType)
        }
    }

    val pendingVehicles = remember(uiState.vehicles) {
        uiState.vehicles.filter { it.approvalStatus == VehicleApprovalStatus.PENDING }
    }

    val myVehicles = remember(uiState.vehicles, uiState.session) {
        uiState.vehicles.filter { it.isOwnedBy(uiState.session) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Premium Curved Aurora Hero Header with Frosted 3-Tab Strip
        AuroraScreenHeader(
            title = bi("गाड़ी बुकिंग व यात्रा", "Vehicle Booking & Travel").get(lang),
            subtitle = bi("चुहड़ी से बेतिया, स्टेशन व हर जगह सुरक्षित सफर", "Trusted village rides & driver booking").get(lang),
            onBack = onBack,
            badgeText = "${approvedVehicles.size} ${bi("उपलब्ध", "Live").get(lang)}",
            gradientColors = listOf(AuroraNavy, AuroraSlate, Color(0xFF0C4A6E)),
            orbAccent = AuroraCyan,
            bottomContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TabPillButton(
                        text = bi("गाड़ी बुक", "Book").get(lang),
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    TabPillButton(
                        text = if (isApprover) {
                            "${bi("अप्रूवल", "Approvals").get(lang)} (${pendingVehicles.size})"
                        } else {
                            "${bi("मेरी गाड़ी", "My Vehicle").get(lang)} (${myVehicles.size})"
                        },
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1.25f)
                    )
                    TabPillButton(
                        text = "${bi("बुकिंग", "Bookings").get(lang)} (${uiState.bookings.size})",
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        )

        when (selectedTab) {
            // ==================== TAB 0: PUBLIC BOOK VEHICLE ====================
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Add My Vehicle Card (replaces Local Bus Timings!)
                    item {
                        Surface(
                            onClick = {
                                if (uiState.isGuest) {
                                    onRequireLogin(bi("अपनी गाड़ी रजिस्टर करने", "registering your vehicle"))
                                } else {
                                    showRegisterSheet = true
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = VillageGreenContainer,
                            border = androidx.compose.foundation.BorderStroke(1.dp, VillageGreenPrimary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconCircleBadge(Icons.Filled.AddCircle, VillageGreenPrimary, Color.White, 46)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bi("अपनी गाड़ी रजिस्टर करें (Add My Vehicle)", "Add My Vehicle").get(lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = VillageGreenDark
                                    )
                                    Text(
                                        text = if (isApprover) {
                                            bi("ऑटो, बोलेरो, ट्रैक्टर या बस जोड़ें (तुरंत लाइव होगा)", "Register Auto, Car, Tractor or Bus (instant live)").get(lang)
                                        } else {
                                            bi("ऑटो, कार, ट्रैक्टर जोड़ें • एडमिन अप्रूवल के बाद सबको दिखेगी", "Register your vehicle • Live after Admin approval").get(lang)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VillageGreenDark.copy(alpha = 0.85f)
                                    )
                                }
                                Icon(Icons.Filled.ChevronRight, null, tint = VillageGreenDark)
                            }
                        }
                    }

                    // Admin/SuperAdmin Pending Approvals Quick Alert
                    if (isApprover && pendingVehicles.isNotEmpty()) {
                        item {
                            Surface(
                                onClick = { selectedTab = 1 },
                                shape = RoundedCornerShape(16.dp),
                                color = MarigoldContainer,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MarigoldSecondary.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.PendingActions, null, tint = MarigoldSecondary)
                                    Text(
                                        text = bi(
                                            "${pendingVehicles.size} नई गाड़ी अप्रूवल के लिए इंतज़ार में हैं — अभी देखें",
                                            "${pendingVehicles.size} vehicle(s) waiting for your approval — Review"
                                        ).get(lang),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF6B3200),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Filled.ChevronRight, null, tint = MarigoldSecondary)
                                }
                            }
                        }
                    }

                    // Vehicle Type Filter Chips
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(VehicleType.entries) { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type },
                                    label = {
                                        Text(
                                            text = type.label.get(lang),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }

                    // Approved Vehicle Cards
                    if (approvedVehicles.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.DirectionsCar, null, tint = TileTravelFg, modifier = Modifier.size(40.dp))
                                    Text(
                                        text = bi("अभी कोई अप्रूव्ड गाड़ी उपलब्ध नहीं है", "No approved vehicles yet").get(lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = bi("ऊपर 'अपनी गाड़ी जोड़ें' से अपनी गाड़ी रजिस्टर करें — Admin अप्रूवल के बाद यहाँ लाइव दिखेगी।", "Register your vehicle above — it will appear live once approved by Admin.").get(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(approvedVehicles, key = { it.id }) { vehicle ->
                        val isOwner = vehicle.isOwnedBy(uiState.session)
                        val canEditVeh = isOwner || isApprover
                        VehicleCard(
                            vehicle = vehicle,
                            lang = lang,
                            isOwner = isOwner,
                            canEdit = canEditVeh,
                            canDelete = isSuperAdmin,
                            onEditClick = { editingVehicle = vehicle },
                            onCall = { dialPhone(context, vehicle.phone) },
                            onWhatsApp = {
                                openWhatsApp(
                                    context,
                                    vehicle.phone,
                                    "नमस्ते ${vehicle.driverName.hi}, मुझे चुहड़ी गाँव ऐप से ${vehicle.name.hi} बुक करनी है।"
                                )
                            },
                            onBook = {
                                if (uiState.isGuest) {
                                    onRequireLogin(bi("गाड़ी बुक करने", "booking a vehicle"))
                                } else {
                                    bookingVehicle = vehicle
                                }
                            },
                            onManageOwner = { selectedTab = 1 },
                            onDeleteClick = { deletingVehicle = vehicle }
                        )
                    }
                }
            }

            // ==================== TAB 1: MY VEHICLES & ADMIN APPROVALS ====================
            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Add New Vehicle Button
                    item {
                        Button(
                            onClick = {
                                if (uiState.isGuest) {
                                    onRequireLogin(bi("अपनी गाड़ी रजिस्टर करने", "registering your vehicle"))
                                } else {
                                    showRegisterSheet = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MarigoldSecondary),
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Icon(Icons.Filled.AddCircle, null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = bi("+ अपनी नई गाड़ी रजिस्टर करें", "+ Register New Vehicle").get(lang),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Admin / Super Admin Approval Queue
                    if (isApprover) {
                        item {
                            SectionHeader(
                                title = "${bi("अप्रूवल रिक्वेस्ट", "Pending Vehicle Approvals").get(lang)} (${pendingVehicles.size})"
                            )
                        }

                        if (pendingVehicles.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        text = bi("कोई भी गाड़ी अप्रूवल के लिए पेंडिंग नहीं है।", "No vehicles pending approval right now.").get(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(pendingVehicles, key = { "pending_${it.id}" }) { vehicle ->
                                PendingApprovalVehicleCard(
                                    vehicle = vehicle,
                                    lang = lang,
                                    onApprove = {
                                        onApproveVehicle(vehicle.id)
                                        Toast.makeText(
                                            context,
                                            bi("गाड़ी मंजूर हुई — अब सभी यूज़र को दिखेगी ✓", "Vehicle Approved — Now live for all users ✓").get(lang),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onReject = {
                                        onRejectVehicle(vehicle.id)
                                        Toast.makeText(
                                            context,
                                            bi("गाड़ी अस्वीकार की गई", "Vehicle Rejected").get(lang),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                            }
                        }
                    }

                    // Owner's Own Vehicles Section (Edit / Toggle Availability / Delete)
                    item {
                        Spacer(Modifier.height(4.dp))
                        SectionHeader(
                            title = if (isApprover) {
                                "${bi("मेरी / मैनेज गाड़ियाँ", "My Registered Vehicles").get(lang)} (${myVehicles.size})"
                            } else {
                                "${bi("मेरी रजिस्टर की गई गाड़ियाँ", "My Registered Vehicles").get(lang)} (${myVehicles.size})"
                            }
                        )
                    }

                    if (myVehicles.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.DirectionsCar, null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.outline)
                                    Text(
                                        text = bi("आपने अभी कोई गाड़ी रजिस्टर नहीं की है", "You haven't registered any vehicle yet").get(lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = bi(
                                            "ऊपर दिए गए बटन से अपनी गाड़ी जोड़ें। अप्रूवल के बाद आप यहीं से किराया बदल सकते हैं, उपलब्ध/व्यस्त कर सकते हैं या गाड़ी हटा सकते हैं।",
                                            "Register your vehicle above. Manage availability, edit rate/details, or remove your vehicle anytime here."
                                        ).get(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(myVehicles, key = { "mine_${it.id}" }) { vehicle ->
                            OwnerManageVehicleCard(
                                vehicle = vehicle,
                                lang = lang,
                                onToggleAvailable = {
                                    onToggleVehicleAvailability(vehicle.id)
                                },
                                onEdit = { editingVehicle = vehicle },
                                onDelete = { deletingVehicle = vehicle }
                            )
                        }
                    }
                }
            }

            // ==================== TAB 2: MY BOOKINGS ====================
            else -> {
                if (uiState.bookings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.DirectionsCar, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                            Text(bi("अभी कोई बुकिंग नहीं है", "No Bookings Yet").get(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = bi("ऑटो, बोलेरो, ट्रैक्टर या बस बुक करने के लिए 'गाड़ी बुक' टैब पर जाएं।", "Go to the 'Book' tab to book an Auto, Bolero, Tractor or Bus.").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { selectedTab = 0 }, shape = RoundedCornerShape(12.dp)) {
                                Text(bi("गाड़ी चुनें", "Browse Vehicles").get(lang))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.bookings, key = { it.id }) { booking ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(booking.id, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        StatusPill(booking.status.get(lang), VillageGreenContainer, VillageGreenDark)
                                    }
                                    Text(booking.vehicleName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("📍 ${booking.pickup}  →  ${booking.drop}", style = MaterialTheme.typography.bodyMedium)
                                    Text("🕒 ${booking.dateTime}  •  👤 ${booking.driverName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    QuickContactButtons(
                                        callLabel = bi("ड्राइवर कॉल", "Call Driver").get(lang),
                                        whatsappLabel = "WhatsApp",
                                        onCall = { dialPhone(context, booking.driverPhone) },
                                        onWhatsApp = {
                                            openWhatsApp(context, booking.driverPhone, "Booking ID ${booking.id}: ${booking.pickup} से ${booking.drop} (${booking.dateTime})")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Register My Vehicle Bottom Sheet (Any Logged-in User!)
    if (showRegisterSheet) {
        VehicleFormSheet(
            lang = lang,
            initialVehicle = null,
            defaultOwnerName = uiState.session?.name.orEmpty(),
            defaultOwnerPhone = uiState.session?.phone.orEmpty(),
            isApprover = isApprover,
            onDismiss = { showRegisterSheet = false },
            onSave = { vName, type, dName, phone, rate, cap, num, note ->
                val created = onRegisterMyVehicle(vName, type, dName, phone, rate, cap, num, note)
                showRegisterSheet = false
                submittedVehicleDialog = created
            }
        )
    }

    // Edit Own Vehicle Bottom Sheet
    editingVehicle?.let { v ->
        VehicleFormSheet(
            lang = lang,
            initialVehicle = v,
            defaultOwnerName = v.driverName.get(lang),
            defaultOwnerPhone = v.phone,
            isApprover = isApprover,
            onDismiss = { editingVehicle = null },
            onSave = { vName, type, dName, phone, rate, cap, num, note ->
                onUpdateMyVehicle(v.id, vName, type, dName, phone, rate, cap, num, note)
                editingVehicle = null
                Toast.makeText(context, bi("गाड़ी की जानकारी अपडेट हो गई ✓", "Vehicle details updated ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Delete Vehicle Confirmation Dialog
    deletingVehicle?.let { v ->
        AlertDialog(
            onDismissRequest = { deletingVehicle = null },
            icon = { Icon(Icons.Filled.DeleteForever, null, tint = EmergencyCrimson, modifier = Modifier.size(38.dp)) },
            title = { Text(bi("गाड़ी हटाएं?", "Remove Vehicle?").get(lang), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    bi(
                        "क्या आप '${v.name.get(lang)}' को चुहड़ी गाँव ऐप से हटाना चाहते हैं?",
                        "Are you sure you want to remove '${v.name.get(lang)}' from Chuhari Village app?"
                    ).get(lang)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMyVehicle(v.id)
                        deletingVehicle = null
                        Toast.makeText(context, bi("गाड़ी हटा दी गई", "Vehicle removed").get(lang), Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyCrimson)
                ) {
                    Text(bi("हाँ, हटाएं", "Yes, Remove").get(lang), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingVehicle = null }) {
                    Text(bi("रद्द करें", "Cancel").get(lang))
                }
            }
        )
    }

    // Vehicle Submitted Feedback Dialog
    submittedVehicleDialog?.let { v ->
        val isApproved = v.approvalStatus == VehicleApprovalStatus.APPROVED
        AlertDialog(
            onDismissRequest = { submittedVehicleDialog = null },
            icon = {
                Icon(
                    imageVector = if (isApproved) Icons.Filled.CheckCircle else Icons.Filled.HourglassTop,
                    contentDescription = null,
                    tint = if (isApproved) VillageGreenPrimary else MarigoldSecondary,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = if (isApproved) bi("गाड़ी लाइव हो गई! ✓", "Vehicle is Live! ✓").get(lang)
                    else bi("अप्रूवल के लिए भेजी गई!", "Sent for Approval!").get(lang),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isApproved) {
                        bi(
                            "'${v.name.get(lang)}' तुरंत सभी यूज़र के लिए लाइव हो गई है।",
                            "'${v.name.get(lang)}' is now live for all villagers to book."
                        ).get(lang)
                    } else {
                        bi(
                            "'${v.name.get(lang)}' का अनुरोध वेरिफिकेशन के लिए भेज दिया गया है। मंजूरी मिलते ही यह सभी को दिखने लगेगी। आप 'मेरी गाड़ी' टैब से इसे मैनेज या हटा सकते हैं।",
                            "'${v.name.get(lang)}' has been submitted for verification. Once approved, everyone can see & book it. You can edit, toggle availability, or delete it anytime from 'My Vehicle'."
                        ).get(lang)
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        submittedVehicleDialog = null
                        selectedTab = 1
                    }
                ) {
                    Text(bi("मेरी गाड़ी देखें", "View My Vehicle").get(lang))
                }
            }
        )
    }

    // Booking Bottom Sheet
    bookingVehicle?.let { vehicle ->
        VehicleBookingSheet(
            vehicle = vehicle,
            lang = lang,
            onDismiss = { bookingVehicle = null },
            onConfirm = { pickup, drop, dateTime, passengerName, notes ->
                val created = onBookVehicle(vehicle, pickup, drop, dateTime, passengerName, notes)
                bookingVehicle = null
                confirmedBooking = created
            }
        )
    }

    // Booking Confirmation Dialog
    confirmedBooking?.let { booking ->
        AlertDialog(
            onDismissRequest = { confirmedBooking = null },
            icon = { Icon(Icons.Filled.CheckCircle, null, tint = VillageGreenPrimary, modifier = Modifier.size(44.dp)) },
            title = { Text(bi("बुकिंग कन्फर्म हो गई!", "Booking Confirmed!").get(lang), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${bi("बुकिंग आईडी", "Booking ID").get(lang)}: ${booking.id}", fontWeight = FontWeight.Bold)
                    Text("${bi("गाड़ी", "Vehicle").get(lang)}: ${booking.vehicleName}")
                    Text("${bi("रास्ता", "Route").get(lang)}: ${booking.pickup} → ${booking.drop}")
                    Text("${bi("समय", "Time").get(lang)}: ${booking.dateTime}")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        openWhatsApp(
                            context,
                            booking.driverPhone,
                            "नमस्ते ${booking.driverName}, मेरी बुकिंग ${booking.id} कन्फर्म हुई है। पिकअप: ${booking.pickup}, जाना: ${booking.drop}, समय: ${booking.dateTime}."
                        )
                        confirmedBooking = null
                        selectedTab = 2
                    }
                ) {
                    Text(bi("ड्राइवर को WhatsApp करें", "WhatsApp Driver").get(lang))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmedBooking = null; selectedTab = 2 }) {
                    Text(bi("मेरी बुकिंग देखें", "View Bookings").get(lang))
                }
            }
        )
    }
}

@Composable
private fun TabPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color.White else Color.White.copy(alpha = 0.16f)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) VillageGreenDark else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PendingApprovalVehicleCard(
    vehicle: Vehicle,
    lang: AppLanguage,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.2.dp, MarigoldSecondary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(vehicle.type.label.get(lang), TileTravelBg, TileTravelFg)
                StatusPill(VehicleApprovalStatus.PENDING.label.get(lang), MarigoldContainer, Color(0xFF6B3200))
            }
            Text(vehicle.name.get(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "👤 ${vehicle.driverName.get(lang)}  •  📞 ${vehicle.phone}\n🔢 ${vehicle.vehicleNumber}  •  💰 ${vehicle.rateLabel.get(lang)}  •  ${vehicle.capacity.get(lang)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (vehicle.specialNote.get(lang).isNotBlank()) {
                Text(vehicle.specialNote.get(lang), style = MaterialTheme.typography.bodySmall)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyCrimson)
                ) {
                    Icon(Icons.Filled.Close, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(bi("अस्वीकार", "Reject").get(lang), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onApprove,
                    modifier = Modifier.weight(1.3f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VillageGreenPrimary)
                ) {
                    Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(bi("मंजूर करें (Approve)", "Approve").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OwnerManageVehicleCard(
    vehicle: Vehicle,
    lang: AppLanguage,
    onToggleAvailable: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (statusBg, statusFg) = when (vehicle.approvalStatus) {
        VehicleApprovalStatus.APPROVED -> VillageGreenContainer to VillageGreenDark
        VehicleApprovalStatus.PENDING -> MarigoldContainer to Color(0xFF6B3200)
        VehicleApprovalStatus.REJECTED -> EmergencyContainer to EmergencyCrimson
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(vehicle.type.label.get(lang), TileTravelBg, TileTravelFg)
                StatusPill(vehicle.approvalStatus.label.get(lang), statusBg, statusFg)
            }

            Text(vehicle.name.get(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "👤 ${vehicle.driverName.get(lang)} • ${vehicle.vehicleNumber} • 💰 ${vehicle.rateLabel.get(lang)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Owner Availability Toggle Switch
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (vehicle.isAvailable) bi("अभी उपलब्ध (Available)", "Currently Available").get(lang)
                            else bi("व्यस्त / बुकिंग बंद (Busy)", "Busy / Unavailable").get(lang),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (vehicle.isAvailable) VillageGreenPrimary else TextSecondary
                        )
                        Text(
                            text = bi("उपलब्धता स्टेटस तुरंत बदलें", "Switch availability status anytime").get(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = vehicle.isAvailable, onCheckedChange = { onToggleAvailable() })
                }
            }

            // Owner Actions: Edit & Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Edit, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(bi("बदलें (Edit)", "Edit Details").get(lang), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyCrimson)
                ) {
                    Icon(Icons.Filled.Delete, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(bi("गाड़ी हटाएं", "Remove").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VehicleCard(
    vehicle: Vehicle,
    lang: AppLanguage,
    isOwner: Boolean,
    canEdit: Boolean = false,
    canDelete: Boolean = false,
    onEditClick: () -> Unit = {},
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onBook: () -> Unit,
    onManageOwner: () -> Unit,
    onDeleteClick: () -> Unit = {}
) {
    val icon: ImageVector = when (vehicle.type) {
        VehicleType.AUTO -> Icons.Filled.ElectricRickshaw
        VehicleType.CAR -> Icons.Filled.DirectionsCar
        VehicleType.TRACTOR -> Icons.Filled.Agriculture
        VehicleType.TEMPO -> Icons.Filled.LocalShipping
        VehicleType.BUS -> Icons.Filled.DirectionsBus
        VehicleType.ALL -> Icons.Filled.DirectionsCar
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                IconCircleBadge(icon = icon, backgroundColor = TileTravelBg, iconTint = TileTravelFg, sizeDp = 52)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = vehicle.name.get(lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        StarRatingBadge(rating = vehicle.rating)
                        if (canEdit) {
                            IconButton(
                                onClick = onEditClick,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Vehicle", tint = VillageGreenPrimary, modifier = Modifier.size(19.dp))
                            }
                        }
                        if (canDelete) {
                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Vehicle", tint = EmergencyCrimson, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Text(
                        text = "👤 ${vehicle.driverName.get(lang)}  •  ${vehicle.vehicleNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = if (vehicle.isAvailable) bi("अभी उपलब्ध", "Available Now").get(lang)
                            else bi("व्यस्त / एडवांस", "Busy / Advance").get(lang),
                            backgroundColor = if (vehicle.isAvailable) VillageGreenContainer else MarigoldContainer,
                            contentColor = if (vehicle.isAvailable) VillageGreenDark else Color(0xFF6B3200)
                        )
                        StatusPill(
                            text = vehicle.capacity.get(lang),
                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("💰 ${vehicle.rateLabel.get(lang)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(vehicle.specialNote.get(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCall,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Call, null, modifier = Modifier.size(18.dp))
                }
                FilledTonalButton(
                    onClick = onWhatsApp,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFFE7F7EC),
                        contentColor = VillageGreenPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Forum, null, modifier = Modifier.size(18.dp))
                }
                if (isOwner) {
                    Button(
                        onClick = onManageOwner,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MarigoldSecondary),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Icon(Icons.Filled.Settings, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(bi("मेरी गाड़ी मैनेज करें", "Manage My Vehicle").get(lang), fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onBook,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Text(bi("गाड़ी बुक करें", "Book Now").get(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleBookingSheet(
    vehicle: Vehicle,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String) -> Unit
) {
    var pickup by remember { mutableStateOf(if (lang == AppLanguage.HINDI) "चुहड़ी चौक" else "Chuhari Chowk") }
    var drop by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf(if (lang == AppLanguage.HINDI) "आज, शाम 5:00 बजे" else "Today, 5:00 PM") }
    var passengerName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(bi("गाड़ी बुक करें", "Book Vehicle").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("${vehicle.name.get(lang)} • ${vehicle.driverName.get(lang)} (${vehicle.rateLabel.get(lang)})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

            OutlinedTextField(
                value = pickup,
                onValueChange = { pickup = it },
                label = { Text(bi("कहाँ से चलना है (पिकअप)", "Pickup Location").get(lang)) },
                trailingIcon = {
                    VoiceMicIconButton(
                        language = lang,
                        promptHi = "पिकअप स्थान बोलिए...",
                        promptEn = "Speak pickup location...",
                        onResult = { pickup = it }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = drop,
                onValueChange = { drop = it; errorMsg = null },
                label = { Text(bi("कहाँ जाना है (🎙️ बोल कर लिखें)", "Destination / Drop (🎙️ Speak)").get(lang)) },
                placeholder = { Text(bi("जैसे: बेतिया, रेलवे स्टेशन, अस्पताल", "e.g., Bettiah, Railway Station").get(lang)) },
                trailingIcon = {
                    VoiceMicIconButton(
                        language = lang,
                        promptHi = "जाने की जगह बोलिए...",
                        promptEn = "Speak destination...",
                        onResult = { drop = it; errorMsg = null }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(value = dateTime, onValueChange = { dateTime = it }, label = { Text(bi("तारीख और समय", "Date & Time").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            OutlinedTextField(value = passengerName, onValueChange = { passengerName = it; errorMsg = null }, label = { Text(bi("आपका नाम", "Your Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(bi("अतिरिक्त जानकारी (वैकल्पिक)", "Extra Notes (Optional)").get(lang)) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (drop.isBlank() || passengerName.isBlank()) {
                        errorMsg = bi("कृपया जाने की जगह और अपना नाम भरें।", "Please enter destination and your name.").get(lang)
                    } else {
                        onConfirm(pickup, drop, dateTime, passengerName, notes)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(bi("बुकिंग कन्फर्म करें", "Confirm Booking").get(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleFormSheet(
    lang: AppLanguage,
    initialVehicle: Vehicle?,
    defaultOwnerName: String,
    defaultOwnerPhone: String,
    isApprover: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, VehicleType, String, String, String, String, String, String) -> Unit
) {
    val isEditing = initialVehicle != null
    val types = VehicleType.entries.filter { it != VehicleType.ALL }
    var selectedType by remember { mutableStateOf(initialVehicle?.type ?: VehicleType.AUTO) }
    var vehicleName by remember { mutableStateOf(initialVehicle?.name?.get(lang) ?: "") }
    var driverName by remember { mutableStateOf(initialVehicle?.driverName?.get(lang) ?: defaultOwnerName) }
    var phone by remember { mutableStateOf(initialVehicle?.phone ?: defaultOwnerPhone) }
    var rate by remember { mutableStateOf(initialVehicle?.rateLabel?.get(lang) ?: "") }
    var capacity by remember { mutableStateOf(initialVehicle?.capacity?.get(lang) ?: "") }
    var vehicleNumber by remember { mutableStateOf(initialVehicle?.vehicleNumber ?: "") }
    var note by remember { mutableStateOf(initialVehicle?.specialNote?.get(lang) ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = if (isEditing) bi("गाड़ी की जानकारी बदलें", "Edit Vehicle Details").get(lang)
                    else bi("अपनी गाड़ी रजिस्टर करें", "Register My Vehicle").get(lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (!isEditing && !isApprover) {
                    Text(
                        text = bi("रजिस्ट्रेशन के बाद वेरिफिकेशन पूरा होते ही आपकी गाड़ी सबको दिखने लगेगी।", "After submission, your vehicle will be visible to everyone once verified.").get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(types) { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.label.get(lang)) })
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = vehicleName,
                    onValueChange = { vehicleName = it; errorMsg = null },
                    label = { Text(bi("गाड़ी का नाम (जैसे: बजाज ऑटो, बोलेरो AC)", "Vehicle Name (e.g., Bajaj Auto, Bolero)").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = driverName, onValueChange = { driverName = it; errorMsg = null }, label = { Text(bi("ड्राइवर / मालिक नाम", "Driver / Owner").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it; errorMsg = null }, label = { Text(bi("मोबाइल नं.", "Mobile").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rate, onValueChange = { rate = it; errorMsg = null }, label = { Text(bi("किराया (₹15/किमी)", "Rate (₹15/km)").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text(bi("सवारी / क्षमता", "Capacity").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                OutlinedTextField(value = vehicleNumber, onValueChange = { vehicleNumber = it }, label = { Text(bi("गाड़ी नंबर (BR-22-...)", "Vehicle Number").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            item {
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(bi("विशेष जानकारी (समय / रूट / शादी बुकिंग)", "Special Note (Timing / Routes)").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            if (errorMsg != null) {
                item { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            item {
                Button(
                    onClick = {
                        if (vehicleName.isBlank() || driverName.isBlank() || phone.isBlank() || rate.isBlank()) {
                            errorMsg = bi("कृपया गाड़ी, नाम, मोबाइल नंबर और किराया भरें।", "Please fill vehicle name, driver, mobile & rate.").get(lang)
                        } else {
                            onSave(vehicleName, selectedType, driverName, phone, rate, capacity, vehicleNumber, note)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(
                        text = when {
                            isEditing -> bi("बदलाव सेव करें", "Save Changes").get(lang)
                            isApprover -> bi("गाड़ी लाइव करें", "Publish Vehicle").get(lang)
                            else -> bi("अप्रूवल के लिए भेजें", "Submit for Approval").get(lang)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
