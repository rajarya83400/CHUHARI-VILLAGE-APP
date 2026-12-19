package com.chuhari.village.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.*
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    uiState: VillageUiState,
    onToggleLanguage: () -> Unit,
    onUpdateProfile: (String, String, String) -> Boolean,
    onLogout: () -> Unit,
    onContinueWithGoogle: (Activity) -> Unit = {},
    onBackToAdminPanel: (() -> Unit)? = null,
    // Mukhiya Dashboard callback
    onOpenMukhiyaDashboard: () -> Unit = {},
    // Coaching Owner Studio callback
    onOpenCoachingStudio: (String) -> Unit = {},
    // School Owner Studio callback
    onOpenSchoolStudio: (String) -> Unit = {},
    // Coaching Owner Dashboard callbacks
    onUpdateCoachingDetails: (String, String, String, String, String, String, String, String) -> Boolean,
    onUploadCoachingPhoto: (String, Uri, String) -> Boolean,
    onUpdateCoachingInquiryStatus: (String, CoachingInquiryStatus) -> Boolean,
    // School Owner Dashboard callbacks
    onUpdateSchoolDetails: (String, String, String, String, String, String) -> Boolean = { _, _, _, _, _, _ -> false },
    onUploadSchoolPhoto: (String, Uri, String) -> Boolean = { _, _, _ -> false },
    onUpdateSchoolInquiryStatus: (String, CoachingInquiryStatus) -> Boolean = { _, _ -> false },
    // Store Owner Dashboard callbacks
    onUpdateStoreDetails: (String, String, String, String, String, Boolean) -> Boolean = { _, _, _, _, _, _ -> false },
    // Travel Owner Dashboard callbacks
    onToggleVehicleAvailability: (String) -> Boolean,
    onUpdateMyVehicle: (String, String, VehicleType, String, String, String, String, String, String) -> Boolean,
    onDeleteMyVehicle: (String) -> Boolean,
    // Open Developer & Team Screen
    onOpenDeveloperTeam: () -> Unit = {},
    // Play Store mandatory in-app Account Deletion
    onDeleteAccount: ((Boolean, BiText) -> Unit) -> Unit = {}
) {
    val lang = uiState.language
    val context = LocalContext.current
    val session = uiState.session

    // Guest Profile Screen (shows clean Continue with Google card + Developer & Team button!)
    if (session == null) {
        GuestProfileView(
            lang = lang,
            isLoading = uiState.isAuthLoading,
            onToggleLanguage = onToggleLanguage,
            onContinueWithGoogle = {
                context.findLoginActivity()?.let(onContinueWithGoogle)
            },
            onOpenDeveloperTeam = onOpenDeveloperTeam
        )
        return
    }

    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showSwitchDashboardSheet by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var managingCoachingId by remember { mutableStateOf<String?>(null) }
    var uploadCoachingPhotoId by remember { mutableStateOf<String?>(null) }
    var managingSchoolId by remember { mutableStateOf<String?>(null) }
    var uploadSchoolPhotoId by remember { mutableStateOf<String?>(null) }
    var managingStoreId by remember { mutableStateOf<String?>(null) }
    var managingVehicleId by remember { mutableStateOf<String?>(null) }

    val myCoachings = uiState.myManagedCoachings
    val mySchools = uiState.myManagedSchools
    val myStores = uiState.myManagedStores
    val myVehicles = uiState.myManagedVehicles
    val managingCoaching = remember(uiState.coachingCenters, managingCoachingId) {
        uiState.coachingCenters.find { it.id == managingCoachingId }
    }
    val managingSchool = remember(uiState.schools, managingSchoolId) {
        uiState.schools.find { it.id == managingSchoolId }
    }
    val managingStore = remember(uiState.villageStores, managingStoreId) {
        uiState.villageStores.find { it.id == managingStoreId }
    }
    val managingVehicle = remember(uiState.vehicles, managingVehicleId) {
        uiState.vehicles.find { it.id == managingVehicleId }
    }

    val initials = remember(session.name) {
        session.name.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "U" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Premium Aurora Profile Hero Card (matching Home Screen!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                    .background(
                        Brush.linearGradient(listOf(AuroraNavy, AuroraSlate, AuroraTeal))
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 45.dp, y = (-25).dp)
                        .size(150.dp)
                        .clip(CircleShape)
                        .background(AuroraCyan.copy(alpha = 0.14f))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bi("मेरी प्रोफ़ाइल", "My Profile").get(lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        LanguageToggleChip(language = lang, onToggle = onToggleLanguage)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(AuroraMint, AuroraCyan, AuroraGold)))
                                .padding(2.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(AuroraSlate),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = session.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            StatusPill(uiState.currentRole.label.get(lang), Color(0xFFFDE68A), Color(0xFF3E1C00))
                            if (session.email.isNotBlank()) {
                                Text(
                                    text = "✉️ ${session.email}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Text(
                                text = "📞 ${session.phone.ifBlank { bi("नंबर जोड़ें", "Add mobile").get(lang) }} • 📍 ${session.wardAddress}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                    }
                }
            }
        }

        // Back to Admin Panel banner (ONLY if active Admin/Super Admin is browsing Normal User View)
        if (onBackToAdminPanel != null && uiState.isAdminRole) {
            item {
                Surface(
                    onClick = onBackToAdminPanel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF283593)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, null, tint = Color(0xFFFFD54F))
                        Text(
                            text = bi("एडमिन कंट्रोल पैनल पर वापस जाएं", "Switch Back to Admin Control Panel").get(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ChevronRight, null, tint = Color.White)
                    }
                }
            }
        }

        // 2. LUXURY MIDNIGHT-GOLD DIGITAL VILLAGE ID CARD
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF111827), Color(0xFF1E293B), Color(0xFF0F3D4C)))
                    )
                    .border(1.dp, AuroraGold.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = bi("✦ चुहड़ी डिजिटल यूज़र आईडी", "✦ CHUHARI DIGITAL USER ID").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = AuroraGold,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = session.userId,
                                style = MaterialTheme.typography.headlineSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Surface(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Chuhari User ID", session.userId))
                                Toast.makeText(
                                    context,
                                    bi("User ID कॉपी हो गई: ${session.userId}", "User ID copied: ${session.userId}").get(lang),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = AuroraGold
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, null, tint = Color(0xFF1E1B00), modifier = Modifier.size(15.dp))
                                Text(bi("कॉपी", "Copy").get(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1E1B00))
                            }
                        }
                    }
                }
            }
        }

        // 2.5 SWITCH DASHBOARD BUTTON (Appears in real time whenever user has Mukhiya / Admin / Coaching / School / Store / Travel access!)
        if (uiState.hasAnySwitchableDashboard) {
            item {
                Surface(
                    onClick = { showSwitchDashboardSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.3.dp, VillageGreenPrimary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconCircleBadge(Icons.Filled.SwapHoriz, VillageGreenContainer, VillageGreenPrimary, 44)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = bi("डैशबोर्ड बदलें", "Switch Dashboard").get(lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = VillageGreenDark
                            )
                            Text(
                                text = bi("अपने सभी उपलब्ध डैशबोर्ड के बीच तुरंत स्विच करें", "Switch instantly between your available dashboards").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VillageGreenPrimary
                        ) {
                            Text(
                                text = bi("बदलें", "Switch").get(lang),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2.8 MUKHIYA PANCHAYAT DASHBOARD LAUNCHER CARD (Updates 100% in real time!)
        if (uiState.isMukhiyaAccess) {
            item {
                val pendingComplaints = uiState.complaints.count { it.status != ComplaintStatus.RESOLVED }
                val totalComplaints = uiState.complaints.size
                SectionHeader(
                    title = "🏛️ ${bi("मुखिया ग्राम पंचायत डैशबोर्ड", "Mukhiya Panchayat Dashboard").get(lang)}",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    onClick = onOpenMukhiyaDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF062C22), Color(0xFF0B4F3E), Color(0xFF0F766E))))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconCircleBadge(Icons.Filled.AccountBalance, Color.White.copy(alpha = 0.18f), Color.White, 48)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        uiState.myManagedCoordinators.firstOrNull()?.name?.get(lang)?.ifBlank { session.name } ?: session.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        bi("गाँव की शिकायतों पर कार्रवाई करें, नोटिस जारी करें और कार्यालय अपडेट करें", "Take action on complaints, post notices & manage office").get(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = "📋 $totalComplaints ${bi("कुल शिकायत", "Total").get(lang)}",
                                    backgroundColor = Color.White.copy(alpha = 0.16f),
                                    contentColor = Color.White
                                )
                                StatusPill(
                                    text = if (pendingComplaints > 0) "🔔 $pendingComplaints ${bi("लंबित", "Open").get(lang)}" else "✓ ${bi("सब हल", "All Solved").get(lang)}",
                                    backgroundColor = if (pendingComplaints > 0) AuroraGold else Color(0xFF10B981),
                                    contentColor = if (pendingComplaints > 0) Color(0xFF1E1B00) else Color.White
                                )
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        bi("मुखिया डैशबोर्ड खोलें", "Open Mukhiya Dashboard").get(lang),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF062C22)
                                    )
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFF062C22), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. ASSIGNED COACHING OWNER STUDIO SECTION
        if (myCoachings.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "🎓 ${bi("मेरा कोचिंग मैनेजमेंट स्टूडियो", "My Coaching Management Studio").get(lang)}",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(myCoachings, key = { "my_coach_${it.id}" }) { coaching ->
                val leadCount = uiState.coachingInquiries.count { it.coachingId == coaching.id }
                val newLeads = uiState.coachingInquiries.count { it.coachingId == coaching.id && it.status == CoachingInquiryStatus.NEW }
                Surface(
                    onClick = { onOpenCoachingStudio(coaching.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(AuroraNavy, Color(0xFF0C4A6E), Color(0xFF0369A1))))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconCircleBadge(Icons.Filled.School, Color.White.copy(alpha = 0.18f), Color.White, 48)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        coaching.name.get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bi("टॉपर्स, बैच टाइमिंग, नोटिस, गैलरी व आवेदन मैनेज करें", "Manage toppers, timings, notice, gallery & leads").get(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                                StatusPill(
                                    text = if (coaching.admissionOpen) bi("● चालू", "● Open").get(lang) else bi("बंद", "Closed").get(lang),
                                    backgroundColor = if (coaching.admissionOpen) Color(0xFF10B981) else Color(0xFFEF4444),
                                    contentColor = Color.White
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill("🏆 ${coaching.toppers.size} ${bi("टॉपर्स", "Toppers").get(lang)}", Color.White.copy(alpha = 0.16f), Color(0xFFFDE68A))
                                StatusPill("📸 ${coaching.galleryPhotos.size} ${bi("फ़ोटो", "Photos").get(lang)}", Color.White.copy(alpha = 0.16f), Color(0xFFA7F3D0))
                                StatusPill(
                                    text = if (newLeads > 0) "🔔 $newLeads ${bi("नए आवेदन", "New Leads").get(lang)}" else "📋 $leadCount ${bi("आवेदन", "Leads").get(lang)}",
                                    backgroundColor = if (newLeads > 0) AuroraGold else Color.White.copy(alpha = 0.16f),
                                    contentColor = if (newLeads > 0) Color(0xFF1E1B00) else Color.White
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        bi("कोचिंग स्टूडियो खोलें", "Open Coaching Studio").get(lang),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0C4A6E)
                                    )
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFF0C4A6E), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3.5 ASSIGNED SCHOOL OWNER STUDIO SECTION
        if (mySchools.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "🏫 ${bi("मेरा स्कूल मैनेजमेंट स्टूडियो", "My School Management Studio").get(lang)}",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(mySchools, key = { "my_sch_${it.id}" }) { school ->
                val leadCount = uiState.schoolInquiries.count { it.coachingId == school.id }
                val newLeads = uiState.schoolInquiries.count { it.coachingId == school.id && it.status == CoachingInquiryStatus.NEW }
                Surface(
                    onClick = { onOpenSchoolStudio(school.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(AuroraNavy, Color(0xFF2E1065), Color(0xFF4C1D95))))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconCircleBadge(Icons.Filled.School, Color.White.copy(alpha = 0.18f), Color.White, 48)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        school.name.get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bi("टॉपर्स, समय, सुविधाएं, नोटिस, गैलरी व आवेदन मैनेज करें", "Manage toppers, timing, facilities, notice & leads").get(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                                StatusPill(
                                    text = if (school.admissionOpen) bi("● चालू", "● Open").get(lang) else bi("बंद", "Closed").get(lang),
                                    backgroundColor = if (school.admissionOpen) Color(0xFF10B981) else Color(0xFFEF4444),
                                    contentColor = Color.White
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill("🏆 ${school.toppers.size} ${bi("टॉपर्स", "Toppers").get(lang)}", Color.White.copy(alpha = 0.16f), Color(0xFFFDE68A))
                                StatusPill("📸 ${school.galleryPhotos.size} ${bi("फ़ोटो", "Photos").get(lang)}", Color.White.copy(alpha = 0.16f), Color(0xFFA7F3D0))
                                StatusPill(
                                    text = if (newLeads > 0) "🔔 $newLeads ${bi("नए आवेदन", "New Leads").get(lang)}" else "📋 $leadCount ${bi("आवेदन", "Leads").get(lang)}",
                                    backgroundColor = if (newLeads > 0) AuroraGold else Color.White.copy(alpha = 0.16f),
                                    contentColor = if (newLeads > 0) Color(0xFF1E1B00) else Color.White
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        bi("स्कूल स्टूडियो खोलें", "Open School Studio").get(lang),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF4C1D95)
                                    )
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFF4C1D95), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3.6 ASSIGNED STORE OWNER DASHBOARD SECTION
        if (myStores.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "🏪 ${bi("मेरी दुकान डैशबोर्ड", "My Store Dashboard").get(lang)}",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(myStores, key = { "my_store_${it.id}" }) { store ->
                Surface(
                    onClick = { managingStoreId = store.id },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = VillageGreenContainer,
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, VillageGreenPrimary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconCircleBadge(Icons.Filled.Store, VillageGreenPrimary, Color.White, 50)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(store.storeName.get(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VillageGreenDark)
                            Text(
                                text = "${store.timing.get(lang)} • 📞 ${store.phone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VillageGreenDark.copy(alpha = 0.85f)
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = VillageGreenPrimary)
                    }
                }
            }
        }

        // 4. ASSIGNED / OWNED TRAVEL VEHICLE DASHBOARD SECTION
        if (myVehicles.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "🚗 ${bi("मेरा ट्रैवल / गाड़ी डैशबोर्ड", "My Travel / Vehicle Dashboard").get(lang)}",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(myVehicles, key = { "my_veh_${it.id}" }) { vehicle ->
                val bookingCount = uiState.bookings.count { it.vehicleId == vehicle.id }
                Surface(
                    onClick = { managingVehicleId = vehicle.id },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MarigoldContainer,
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, MarigoldSecondary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconCircleBadge(Icons.Filled.DirectionsCar, MarigoldSecondary, Color.White, 50)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(vehicle.name.get(lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF5D2900))
                            Text(
                                text = "${vehicle.rateLabel.get(lang)} • ${vehicle.vehicleNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF7B3900)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    if (vehicle.isAvailable) bi("उपलब्ध", "Available").get(lang) else bi("व्यस्त", "Busy").get(lang),
                                    Color.White,
                                    if (vehicle.isAvailable) VillageGreenDark else EmergencyCrimson
                                )
                                StatusPill(bi("$bookingCount बुकिंग", "$bookingCount Bookings").get(lang), Color.White, MarigoldSecondary)
                            }
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = MarigoldSecondary)
                    }
                }
            }
        }

        // 5. ACCOUNT & SECURITY SETTINGS
        item {
            SectionHeader(
                title = bi("खाता और सुरक्षा सेटिंग्स", "Account & Security").get(lang),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    ProfileActionRow(
                        icon = Icons.Filled.Edit,
                        iconBg = TileTravelBg,
                        iconFg = TileTravelFg,
                        title = bi("प्रोफ़ाइल जानकारी बदलें", "Edit Profile Details").get(lang),
                        subtitle = bi("नाम, मोबाइल नंबर और वार्ड/पता अपडेट करें", "Update your name, mobile & village address").get(lang),
                        onClick = { showEditProfileSheet = true }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    ProfileActionRow(
                        icon = Icons.Filled.VerifiedUser,
                        iconBg = TileSchoolBg,
                        iconFg = TileSchoolFg,
                        title = bi("Google अकाउंट से सुरक्षित", "Secured with Google Sign-In").get(lang),
                        subtitle = session.email.ifBlank { bi("Google अकाउंट सक्रिय", "Google Account Active").get(lang) },
                        onClick = {
                            Toast.makeText(
                                context,
                                bi("आपका खाता Google अकाउंट से सुरक्षित है ✓", "Signed in securely with Google ✓").get(lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    ProfileActionRow(
                        icon = Icons.Filled.Translate,
                        iconBg = TileNewsBg,
                        iconFg = TileNewsFg,
                        title = bi("ऐप की भाषा बदलें", "App Language").get(lang),
                        subtitle = if (lang == AppLanguage.HINDI) "वर्तमान: हिंदी (English में बदलें)" else "Current: English (Switch to Hindi)",
                        onClick = onToggleLanguage
                    )
                }
            }
        }

        // 6. DEVELOPER & TEAM BUTTON (Right above Logout button! Opens full DeveloperTeamScreen)
        item(key = "developer_button_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, SkyAccent.copy(alpha = 0.32f))
            ) {
                ProfileActionRow(
                    icon = Icons.Filled.Code,
                    iconBg = SkyContainer,
                    iconFg = SkyAccent,
                    title = bi("डेवलपर व टीम (Developer & Team)", "Developer & Team").get(lang),
                    subtitle = bi("ऐप डेवलपर, संचालक और टीम सदस्यों की जानकारी देखें", "View app developer, sanchalak & team members").get(lang),
                    onClick = onOpenDeveloperTeam
                )
            }
        }

        // 7. LOGOUT BUTTON CARD
        item(key = "logout_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(0.9.dp, EmergencyCrimson.copy(alpha = 0.28f))
            ) {
                ProfileActionRow(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    iconBg = EmergencyContainer,
                    iconFg = EmergencyCrimson,
                    title = bi("Google अकाउंट लॉगआउट करें", "Sign Out of Google Account").get(lang),
                    subtitle = bi("दूसरे Google अकाउंट से लॉगिन करने के लिए लॉगआउट करें", "Sign out to switch to another Google account").get(lang),
                    onClick = onLogout
                )
            }
        }

        // 8. DELETE ACCOUNT BUTTON (Play Store Account Deletion Policy)
        item(key = "delete_account_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                ProfileActionRow(
                    icon = Icons.Filled.DeleteForever,
                    iconBg = Color(0xFFFEE2E2),
                    iconFg = Color(0xFFB91C1C),
                    title = bi("खाता हमेशा के लिए हटाएं (Delete Account)", "Delete Account Permanently").get(lang),
                    subtitle = bi("अपना प्रोफ़ाइल डेटा और लॉगिन खाता स्थायी रूप से डिलीट करें", "Permanently remove your profile data & sign-in account").get(lang),
                    onClick = { showDeleteAccountDialog = true }
                )
            }
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
            icon = {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = Color(0xFFB91C1C), modifier = Modifier.size(36.dp))
            },
            title = {
                Text(
                    text = bi("खाता हमेशा के लिए हटाएं?", "Delete Account Permanently?").get(lang),
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = bi(
                        "इससे आपका नाम, फ़ोन नंबर, वार्ड/पता, Unique User ID और Google लॉगिन लिंक हमेशा के लिए हटा दिया जाएगा। इसे वापस नहीं किया जा सकता।",
                        "This permanently deletes your profile details (name, phone, ward/address, Unique User ID) and removes your sign-in account. This action cannot be undone."
                    ).get(lang),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeletingAccount = true
                        onDeleteAccount { ok, msg ->
                            isDeletingAccount = false
                            showDeleteAccountDialog = false
                            Toast.makeText(context, msg.get(lang), Toast.LENGTH_LONG).show()
                        }
                    },
                    enabled = !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C), contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isDeletingAccount) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(bi("हाँ, खाता हटाएं", "Delete Account").get(lang), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountDialog = false },
                    enabled = !isDeletingAccount
                ) {
                    Text(bi("रद्द करें", "Cancel").get(lang))
                }
            }
        )
    }

    // Switch Dashboard Sheet
    if (showSwitchDashboardSheet) {
        ModalBottomSheet(onDismissRequest = { showSwitchDashboardSheet = false }) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = bi("🔄 डैशबोर्ड चुनें", "🔄 Choose Dashboard").get(lang),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = bi("नीचे दिए गए किसी भी डैशबोर्ड पर एक टैप में स्विच करें", "Tap any dashboard below to switch immediately").get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onBackToAdminPanel != null && uiState.isAdminRole) {
                    item {
                        DashboardSwitchOptionRow(
                            icon = Icons.Filled.AdminPanelSettings,
                            bg = Color(0xFFEDE9FE),
                            fg = Color(0xFF5B21B6),
                            title = bi("कंट्रोल पैनल डैशबोर्ड", "Control Panel Dashboard").get(lang),
                            subtitle = bi("गाँव के सभी सेक्शन और यूज़र रोल मैनेज करें", "Manage all village sections & access").get(lang),
                            onClick = {
                                showSwitchDashboardSheet = false
                                onBackToAdminPanel()
                            }
                        )
                    }
                }
                if (uiState.isMukhiyaAccess) {
                    item {
                        DashboardSwitchOptionRow(
                            icon = Icons.Filled.AccountBalance,
                            bg = VillageGreenContainer,
                            fg = VillageGreenDark,
                            title = bi("मुखिया ग्राम पंचायत डैशबोर्ड", "Mukhiya Panchayat Dashboard").get(lang),
                            subtitle = bi("शिकायतों पर एक्शन लें व आधिकारिक नोटिस जारी करें", "Resolve complaints & publish official notices").get(lang),
                            onClick = {
                                showSwitchDashboardSheet = false
                                onOpenMukhiyaDashboard()
                            }
                        )
                    }
                }
                items(myCoachings, key = { "sw_c_${it.id}" }) { c ->
                    DashboardSwitchOptionRow(
                        icon = Icons.Filled.School,
                        bg = SkyContainer,
                        fg = SkyAccent,
                        title = "${bi("कोचिंग स्टूडियो", "Coaching Studio").get(lang)} • ${c.name.get(lang)}",
                        subtitle = bi("टॉपर्स, बैच, नोटिस, गैलरी और आवेदन मैनेज करें", "Manage toppers, batches, notice, gallery & leads").get(lang),
                        onClick = {
                            showSwitchDashboardSheet = false
                            onOpenCoachingStudio(c.id)
                        }
                    )
                }
                items(mySchools, key = { "sw_s_${it.id}" }) { s ->
                    DashboardSwitchOptionRow(
                        icon = Icons.Filled.School,
                        bg = TileSchoolBg,
                        fg = TileSchoolFg,
                        title = "${bi("स्कूल स्टूडियो", "School Studio").get(lang)} • ${s.name.get(lang)}",
                        subtitle = bi("स्कूल जानकारी, टॉपर्स, सुविधाएं व आवेदन मैनेज करें", "Manage school profile, toppers, facilities & leads").get(lang),
                        onClick = {
                            showSwitchDashboardSheet = false
                            onOpenSchoolStudio(s.id)
                        }
                    )
                }
                items(myStores, key = { "sw_st_${it.id}" }) { st ->
                    DashboardSwitchOptionRow(
                        icon = Icons.Filled.Store,
                        bg = VillageGreenContainer,
                        fg = VillageGreenPrimary,
                        title = "${bi("दुकान डैशबोर्ड", "Store Dashboard").get(lang)} • ${st.storeName.get(lang)}",
                        subtitle = bi("दुकान का समय, नंबर व सामान अपडेट करें", "Update store timing, phone & items").get(lang),
                        onClick = {
                            showSwitchDashboardSheet = false
                            managingStoreId = st.id
                        }
                    )
                }
                items(myVehicles, key = { "sw_v_${it.id}" }) { v ->
                    DashboardSwitchOptionRow(
                        icon = Icons.Filled.DirectionsCar,
                        bg = MarigoldContainer,
                        fg = MarigoldSecondary,
                        title = "${bi("गाड़ी डैशबोर्ड", "Vehicle Dashboard").get(lang)} • ${v.name.get(lang)}",
                        subtitle = bi("बुकिंग देखें और उपलब्धता बदलें", "Manage bookings & availability").get(lang),
                        onClick = {
                            showSwitchDashboardSheet = false
                            managingVehicleId = v.id
                        }
                    )
                }
            }
        }
    }

    // Edit Profile Sheet
    if (showEditProfileSheet) {
        var name by remember { mutableStateOf(session.name) }
        var phone by remember { mutableStateOf(session.phone) }
        var ward by remember { mutableStateOf(session.wardAddress) }

        ModalBottomSheet(onDismissRequest = { showEditProfileSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(bi("प्रोफ़ाइल अपडेट करें", "Update Profile Details").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(bi("पूरा नाम", "Full Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("मोबाइल नंबर", "Mobile Number").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = ward, onValueChange = { ward = it }, label = { Text(bi("वार्ड / पता", "Ward / Address").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Button(
                    onClick = {
                        onUpdateProfile(name, phone, ward)
                        showEditProfileSheet = false
                        Toast.makeText(context, bi("प्रोफ़ाइल सेव हो गई ✓", "Profile updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("सेव करें", "Save Changes").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }

    // Coaching Owner Management Dashboard Sheet
    managingCoaching?.let { coaching ->
        val myLeads = uiState.coachingInquiries.filter { it.coachingId == coaching.id }
        CoachingOwnerDashboardSheet(
            coaching = coaching,
            inquiries = myLeads,
            lang = lang,
            onDismiss = { managingCoachingId = null },
            onSaveDetails = { name, owner, phone, timing, fee, subjects, addr ->
                onUpdateCoachingDetails(coaching.id, name, owner, phone, timing, fee, subjects, addr)
                Toast.makeText(context, bi("कोचिंग जानकारी अपडेट हो गई ✓", "Coaching details updated ✓").get(lang), Toast.LENGTH_SHORT).show()
            },
            onUploadPhotoClick = { uploadCoachingPhotoId = coaching.id },
            onUpdateLeadStatus = { id, status ->
                onUpdateCoachingInquiryStatus(id, status)
                Toast.makeText(context, status.label.get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    uploadCoachingPhotoId?.let { cId ->
        UploadInstitutePhotoSheet(
            title = bi("अपनी कोचिंग की फ़ोटो अपलोड करें", "Upload Your Coaching Photo").get(lang),
            lang = lang,
            onDismiss = { uploadCoachingPhotoId = null },
            onUpload = { uri, caption ->
                if (onUploadCoachingPhoto(cId, uri, caption)) {
                    uploadCoachingPhotoId = null
                    Toast.makeText(context, bi("फ़ोटो अपलोड हो गई ✓", "Photo uploaded ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // School Owner Management Dashboard Sheet
    managingSchool?.let { school ->
        val myLeads = uiState.schoolInquiries.filter { it.coachingId == school.id }
        var sName by remember(school.id) { mutableStateOf(school.name.get(lang)) }
        var sPrincipal by remember(school.id) { mutableStateOf(school.principalName.get(lang)) }
        var sPhone by remember(school.id) { mutableStateOf(school.phone) }
        var sFee by remember(school.id) { mutableStateOf(school.feeRange.get(lang)) }
        var sAddr by remember(school.id) { mutableStateOf(school.address.get(lang)) }

        ModalBottomSheet(onDismissRequest = { managingSchoolId = null }) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(bi("🏫 स्कूल प्रबंधन", "🏫 Manage Your School").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                item { OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text(bi("स्कूल का नाम", "School Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sPrincipal, onValueChange = { sPrincipal = it }, label = { Text(bi("प्रिंसिपल", "Principal").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = sPhone, onValueChange = { sPhone = it }, label = { Text(bi("फ़ोन", "Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sFee, onValueChange = { sFee = it }, label = { Text(bi("फीस", "Fee").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = sAddr, onValueChange = { sAddr = it }, label = { Text(bi("पता", "Address").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onUpdateSchoolDetails(school.id, sName, sPrincipal, sPhone, sFee, sAddr)
                                Toast.makeText(context, bi("स्कूल जानकारी अपडेट हो गई ✓", "School details updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(bi("बदलाव सेव करें", "Save Changes").get(lang), fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = { uploadSchoolPhotoId = school.id },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.AddAPhoto, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(bi("फ़ोटो", "Photo").get(lang))
                        }
                    }
                }
                if (myLeads.isNotEmpty()) {
                    item { Text("${bi("एडमिशन / कॉल बैक आवेदन", "Admission & Callback Leads").get(lang)} (${myLeads.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                    items(myLeads, key = { it.id }) { q ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${q.studentName} (${q.studentClass})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(q.status.label.get(lang), VillageGreenContainer, VillageGreenDark)
                                }
                                Text("📞 ${q.phone} • ${q.date}", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { dialPhone(context, q.phone) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp)) { Text(bi("कॉल", "Call").get(lang)) }
                                    FilledTonalButton(onClick = { onUpdateSchoolInquiryStatus(q.id, CoachingInquiryStatus.ADMITTED) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp)) { Text(bi("एडमिट ✓", "Admitted ✓").get(lang)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    uploadSchoolPhotoId?.let { sId ->
        UploadInstitutePhotoSheet(
            title = bi("अपने स्कूल की फ़ोटो अपलोड करें", "Upload School Photo").get(lang),
            lang = lang,
            onDismiss = { uploadSchoolPhotoId = null },
            onUpload = { uri, caption ->
                if (onUploadSchoolPhoto(sId, uri, caption)) {
                    uploadSchoolPhotoId = null
                    Toast.makeText(context, bi("फ़ोटो अपलोड हो गई ✓", "Photo uploaded ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Store Owner Management Sheet
    managingStore?.let { store ->
        var stName by remember(store.id) { mutableStateOf(store.storeName.get(lang)) }
        var stPhone by remember(store.id) { mutableStateOf(store.phone) }
        var stTiming by remember(store.id) { mutableStateOf(store.timing.get(lang)) }
        var stItems by remember(store.id) { mutableStateOf(store.itemsSummary.get(lang)) }
        var stDelivery by remember(store.id) { mutableStateOf(store.hasHomeDelivery) }

        ModalBottomSheet(onDismissRequest = { managingStoreId = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(bi("🏪 अपनी दुकान अपडेट करें", "🏪 Manage Your Store").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = stName, onValueChange = { stName = it }, label = { Text(bi("दुकान का नाम", "Store Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stPhone, onValueChange = { stPhone = it }, label = { Text(bi("फ़ोन", "Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = stTiming, onValueChange = { stTiming = it }, label = { Text(bi("समय", "Timing").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                OutlinedTextField(value = stItems, onValueChange = { stItems = it }, label = { Text(bi("सामान / सेवाएं", "Items & Services").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(bi("होम डिलीवरी उपलब्ध", "Home Delivery Available").get(lang), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = stDelivery, onCheckedChange = { stDelivery = it })
                }
                Button(
                    onClick = {
                        onUpdateStoreDetails(store.id, stName, stPhone, stTiming, stItems, stDelivery)
                        managingStoreId = null
                        Toast.makeText(context, bi("दुकान जानकारी अपडेट हो गई ✓", "Store updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("बदलाव सेव करें", "Save Store Changes").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }

    // Travel Owner Management Dashboard Sheet
    managingVehicle?.let { vehicle ->
        val myBookings = uiState.bookings.filter { it.vehicleId == vehicle.id }
        TravelOwnerDashboardSheet(
            vehicle = vehicle,
            bookings = myBookings,
            lang = lang,
            onDismiss = { managingVehicleId = null },
            onToggleAvailable = { onToggleVehicleAvailability(vehicle.id) },
            onSaveDetails = { vName, type, dName, phone, rate, cap, num, note ->
                onUpdateMyVehicle(vehicle.id, vName, type, dName, phone, rate, cap, num, note)
                Toast.makeText(context, bi("गाड़ी की जानकारी अपडेट हो गई ✓", "Vehicle details updated ✓").get(lang), Toast.LENGTH_SHORT).show()
            },
            onDelete = {
                onDeleteMyVehicle(vehicle.id)
                managingVehicleId = null
                Toast.makeText(context, bi("गाड़ी हटा दी गई", "Vehicle removed").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun DashboardSwitchOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    fg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconCircleBadge(icon, bg, fg, 44)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = fg)
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconFg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconCircleBadge(icon, iconBg, iconFg, 42)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoachingOwnerDashboardSheet(
    coaching: CoachingCenter,
    inquiries: List<CoachingInquiry>,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSaveDetails: (String, String, String, String, String, String, String) -> Unit,
    onUploadPhotoClick: () -> Unit,
    onUpdateLeadStatus: (String, CoachingInquiryStatus) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0 = Requests/Leads, 1 = Edit Info & Photos
    var name by remember(coaching.id) { mutableStateOf(coaching.name.get(lang)) }
    var owner by remember(coaching.id) { mutableStateOf(coaching.ownerName.get(lang)) }
    var phone by remember(coaching.id) { mutableStateOf(coaching.phone) }
    var timing by remember(coaching.id) { mutableStateOf(coaching.timing.get(lang)) }
    var fee by remember(coaching.id) { mutableStateOf(coaching.feeRange.get(lang)) }
    var subjects by remember(coaching.id) { mutableStateOf(coaching.subjects.get(lang)) }
    var address by remember(coaching.id) { mutableStateOf(coaching.address.get(lang)) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("🎓 ${coaching.name.get(lang)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(bi("कोचिंग मालिक डैशबोर्ड — टाइमिंग, नंबर, फ़ोटो और आवेदन मैनेज करें", "Coaching Owner Dashboard — Edit info, photos & manage leads").get(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("${bi("आवेदन / कॉल बैक", "Requests").get(lang)} (${inquiries.size})", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text(bi("डिटेल्स व फ़ोटो बदलें", "Edit & Photos").get(lang), fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (tab == 0) {
                if (inquiries.isEmpty()) {
                    item {
                        Text(
                            text = bi("आपकी कोचिंग के लिए अभी कोई एडमिशन या कॉल बैक रिक्वेस्ट नहीं आई है।", "No admission or callback requests for your coaching yet.").get(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                } else {
                    items(inquiries, key = { it.id }) { q ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatusPill(q.type.label.get(lang), VillageGreenContainer, VillageGreenDark)
                                    StatusPill(q.status.label.get(lang), MarigoldContainer, Color(0xFF6B3200))
                                }
                                Text("👤 ${q.studentName} (${q.studentClass})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("📞 ${q.phone} • 🕒 ${q.preferredTimeOrBatch.ifBlank { q.date }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (q.notes.isNotBlank()) Text("📝 ${q.notes}", style = MaterialTheme.typography.bodySmall)
                                QuickContactButtons(
                                    callLabel = bi("कॉल", "Call").get(lang),
                                    whatsappLabel = "WhatsApp",
                                    onCall = { dialPhone(context, q.phone) },
                                    onWhatsApp = { openWhatsApp(context, q.phone, "नमस्ते ${q.studentName}, '${coaching.name.hi}' से बात कर रहे हैं।") }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onUpdateLeadStatus(q.id, CoachingInquiryStatus.CONTACTED) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                        Text(bi("संपर्क हुआ", "Contacted").get(lang), style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(onClick = { onUpdateLeadStatus(q.id, CoachingInquiryStatus.ADMITTED) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                        Text(bi("एडमिशन डन", "Admitted").get(lang), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    FilledTonalButton(
                        onClick = onUploadPhotoClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.AddAPhoto, null)
                        Spacer(Modifier.width(8.dp))
                        Text(bi("कोचिंग की नई फ़ोटो अपलोड करें", "Upload New Coaching Photo").get(lang), fontWeight = FontWeight.Bold)
                    }
                }
                item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(bi("कोचिंग का नाम", "Coaching Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text(bi("संचालक / मालिक", "Owner / Director").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("संपर्क नंबर", "Contact Phone").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = timing, onValueChange = { timing = it }, label = { Text(bi("बैच टाइमिंग", "Batch Timing").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = fee, onValueChange = { fee = it }, label = { Text(bi("फीस", "Fee Range").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = subjects, onValueChange = { subjects = it }, label = { Text(bi("विषय", "Subjects").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(bi("पता", "Address").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item {
                    Button(
                        onClick = { onSaveDetails(name, owner, phone, timing, fee, subjects, address) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) { Text(bi("बदलाव सेव करें", "Save Coaching Changes").get(lang), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TravelOwnerDashboardSheet(
    vehicle: Vehicle,
    bookings: List<VehicleBooking>,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onToggleAvailable: () -> Unit,
    onSaveDetails: (String, VehicleType, String, String, String, String, String, String) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0 = Bookings & Availability, 1 = Edit Details
    var vName by remember(vehicle.id) { mutableStateOf(vehicle.name.get(lang)) }
    var dName by remember(vehicle.id) { mutableStateOf(vehicle.driverName.get(lang)) }
    var phone by remember(vehicle.id) { mutableStateOf(vehicle.phone) }
    var rate by remember(vehicle.id) { mutableStateOf(vehicle.rateLabel.get(lang)) }
    var cap by remember(vehicle.id) { mutableStateOf(vehicle.capacity.get(lang)) }
    var num by remember(vehicle.id) { mutableStateOf(vehicle.vehicleNumber) }
    var note by remember(vehicle.id) { mutableStateOf(vehicle.specialNote.get(lang)) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("🚗 ${vehicle.name.get(lang)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(bi("ट्रैवल मालिक डैशबोर्ड — बुकिंग देखें, किराया व नंबर बदलें", "Travel Owner Dashboard — Manage bookings, rate & availability").get(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("${bi("बुकिंग व स्टेटस", "Bookings").get(lang)} (${bookings.size})", fontWeight = FontWeight.Bold) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text(bi("गाड़ी एडिट / हटाएं", "Edit / Remove").get(lang), fontWeight = FontWeight.Bold) }, modifier = Modifier.weight(1f))
                }
            }
            if (tab == 0) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (vehicle.isAvailable) bi("गाड़ी अभी उपलब्ध है (Available)", "Vehicle is Available").get(lang)
                                else bi("गाड़ी अभी व्यस्त है (Busy)", "Vehicle is Busy").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Switch(checked = vehicle.isAvailable, onCheckedChange = { onToggleAvailable() })
                        }
                    }
                }
                if (bookings.isEmpty()) {
                    item {
                        Text(bi("इस गाड़ी के लिए अभी कोई बुकिंग नहीं आई है।", "No bookings received for this vehicle yet.").get(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(bookings, key = { it.id }) { b ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${b.id} • 👤 ${b.passengerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("📍 ${b.pickup} → ${b.drop}", style = MaterialTheme.typography.bodySmall)
                                Text("🕒 ${b.dateTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (b.notes.isNotBlank()) Text("📝 ${b.notes}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            } else {
                item { OutlinedTextField(value = vName, onValueChange = { vName = it }, label = { Text(bi("गाड़ी का नाम", "Vehicle Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = dName, onValueChange = { dName = it }, label = { Text(bi("ड्राइवर नाम", "Driver Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("मोबाइल नं.", "Mobile").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text(bi("किराया", "Rate").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = cap, onValueChange = { cap = it }, label = { Text(bi("क्षमता", "Capacity").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = num, onValueChange = { num = it }, label = { Text(bi("गाड़ी नंबर", "Vehicle Number").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(bi("टाइमिंग / विशेष नोट", "Timing / Note").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyCrimson)
                        ) { Text(bi("गाड़ी हटाएं", "Remove").get(lang), fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = { onSaveDetails(vName, vehicle.type, dName, phone, rate, cap, num, note) },
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(bi("सेव करें", "Save").get(lang), fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestProfileView(
    lang: AppLanguage,
    isLoading: Boolean,
    onToggleLanguage: () -> Unit,
    onContinueWithGoogle: () -> Unit,
    onOpenDeveloperTeam: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                    .background(
                        Brush.linearGradient(listOf(AuroraNavy, AuroraSlate, AuroraTeal))
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bi("मेरी प्रोफ़ाइल", "My Profile").get(lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        LanguageToggleChip(language = lang, onToggle = onToggleLanguage)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.PersonOutline, null, tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = bi("मेहमान यूज़र (Guest)", "Guest User").get(lang),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                text = bi("लॉगिन नहीं है", "Not Signed In").get(lang),
                                backgroundColor = Color(0xFFFFD54F),
                                contentColor = Color(0xFF3E1C00)
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconCircleBadge(Icons.Filled.VerifiedUser, VillageGreenContainer, VillageGreenDark, 56)
                    Text(
                        text = bi("पूरा एक्सेस पाने के लिए लॉगिन करें", "Sign in for Full Access").get(lang),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = bi(
                            "शिकायत दर्ज करने, गाड़ी बुक करने, समाचार पोस्ट करने, एडमिशन आवेदन और अपनी यूनिक User ID पाने के लिए Google अकाउंट से लॉगिन करें।",
                            "Sign in with Google to file complaints, book vehicles, post news, submit admission requests & get your Unique User ID."
                        ).get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Button(
                        onClick = onContinueWithGoogle,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1A73E8),
                            contentColor = Color.White
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            text = bi("Google से जारी रखें (Continue with Google)", "Continue with Google").get(lang),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                ProfileActionRow(
                    icon = Icons.Filled.Translate,
                    iconBg = TileNewsBg,
                    iconFg = TileNewsFg,
                    title = bi("ऐप की भाषा बदलें", "App Language").get(lang),
                    subtitle = if (lang == AppLanguage.HINDI) "वर्तमान: हिंदी (English में बदलें)" else "Current: English (Switch to Hindi)",
                    onClick = onToggleLanguage
                )
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, SkyAccent.copy(alpha = 0.32f))
            ) {
                ProfileActionRow(
                    icon = Icons.Filled.Code,
                    iconBg = SkyContainer,
                    iconFg = SkyAccent,
                    title = bi("डेवलपर व टीम (Developer & Team)", "Developer & Team").get(lang),
                    subtitle = bi("ऐप डेवलपर, संचालक और टीम सदस्यों की जानकारी देखें", "View app developer, sanchalak & team members").get(lang),
                    onClick = onOpenDeveloperTeam
                )
            }
        }
    }
}
