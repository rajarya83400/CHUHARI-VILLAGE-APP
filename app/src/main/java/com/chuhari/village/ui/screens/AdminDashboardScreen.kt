package com.chuhari.village.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    uiState: VillageUiState,
    onToggleLanguage: () -> Unit,
    onSwitchToNormalUser: () -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    onPromoteUserRole: (String, UserRole, AdminPermissions, (Boolean, BiText) -> Unit) -> Unit,
    onUpdateAdminPermissions: (String, AdminPermissions, (Boolean, BiText) -> Unit) -> Unit = { _, _, _ -> },
    onChangeAdminRole: (String, UserRole, (Boolean, BiText) -> Unit) -> Unit = { _, _, _ -> },
    onAssignCoachingManager: (String, String) -> Boolean,
    onAssignSchoolManager: (String, String) -> Boolean = { _, _ -> false },
    onAssignStoreManager: (String, String) -> Boolean = { _, _ -> false },
    onAssignCoordinatorManager: (String, String) -> Boolean = { _, _ -> false },
    onAssignVehicleManager: (String, String) -> Boolean,
    onUploadAdBanner: (Uri, String) -> Boolean,
    onUploadAdBannerUrl: (String, String) -> Boolean = { _, _ -> false }
) {
    val lang = uiState.language
    val context = LocalContext.current
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN

    var showPromoteRoleSheet by remember { mutableStateOf(false) }
    var showManageAdminsSheet by remember { mutableStateOf(false) }
    var showAssignCoachingSheet by remember { mutableStateOf(false) }
    var showAssignSchoolSheet by remember { mutableStateOf(false) }
    var showAssignStoreSheet by remember { mutableStateOf(false) }
    var showAssignCoordinatorSheet by remember { mutableStateOf(false) }
    var showAssignVehicleSheet by remember { mutableStateOf(false) }
    var showUploadAdSheet by remember { mutableStateOf(false) }

    val pendingVehiclesCount = uiState.vehicles.count { it.approvalStatus == VehicleApprovalStatus.PENDING }
    val totalLeadsCount = uiState.coachingInquiries.size + uiState.schoolInquiries.size
    val pendingComplaints = uiState.complaints.count { it.status != ComplaintStatus.RESOLVED }

    val headerGradient = if (isSuperAdmin) {
        listOf(Color(0xFF311B92), Color(0xFF512DA8), Color(0xFF6A1B9A))
    } else {
        listOf(Color(0xFF0D47A1), Color(0xFF1565C0), Color(0xFF00695C))
    }
    val profileTileBg = MaterialTheme.colorScheme.surfaceVariant

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Dedicated Admin / Super Admin Command Center Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brush.linearGradient(headerGradient))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSuperAdmin) bi("👑 सुपर एडमिन पैनल", "👑 Super Admin Panel").get(lang)
                                else bi("🛠️ एडमिन कंट्रोल पैनल", "🛠️ Admin Control Panel").get(lang),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${uiState.session?.name.orEmpty()} • ${uiState.session?.userId.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            LanguageToggleChip(language = lang, onToggle = onToggleLanguage)
                            IconButton(onClick = onLogout) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", tint = Color.White)
                            }
                        }
                    }

                    // Prominent "Change to Normal User" Button
                    Button(
                        onClick = onSwitchToNormalUser,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD54F),
                            contentColor = Color(0xFF2B1600)
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(Icons.Filled.Visibility, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = bi("सामान्य यूज़र व्यू में बदलें (Change to Normal User)", "Change to Normal User View").get(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    // Live Admin Stats Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminStatTile(
                            value = "$pendingVehiclesCount",
                            label = bi("गाड़ी अप्रूवल", "Veh. Pending").get(lang),
                            highlight = pendingVehiclesCount > 0,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatTile(
                            value = "$totalLeadsCount",
                            label = bi("एडमिशन/कॉल", "Leads").get(lang),
                            highlight = totalLeadsCount > 0,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatTile(
                            value = "$pendingComplaints",
                            label = bi("बाकी शिकायत", "Open Issues").get(lang),
                            highlight = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. UNIQUE USER ID ACCESS DELEGATION SECTION (Assign Coaching / Travel Owner Access!)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "🔑 ${bi("यूज़र ID से मालिक एक्सेस दें (Access Delegation)", "Grant Owner Access via User ID").get(lang)}"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { showAssignCoachingSheet = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = SkyContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, SkyAccent.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconCircleBadge(Icons.AutoMirrored.Filled.MenuBook, SkyAccent, Color.White, 40)
                            Text(
                                text = bi("कोचिंग मालिक एक्सेस", "Coaching Access").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A376E)
                            )
                            Text(
                                text = bi("User ID पेस्ट करके कोचिंग का अधिकार दें", "Assign User ID to manage a coaching").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF1E4E8C)
                            )
                        }
                    }

                    Surface(
                        onClick = { showAssignVehicleSheet = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = MarigoldContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MarigoldSecondary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconCircleBadge(Icons.Filled.DirectionsCar, MarigoldSecondary, Color.White, 40)
                            Text(
                                text = bi("ट्रैवल / गाड़ी एक्सेस", "Travel Access").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF5D2900)
                            )
                            Text(
                                text = bi("User ID / Email से गाड़ी का अधिकार दें", "Assign User ID / Email to a vehicle").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF7B3900)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Row 2: School Owner + Store Owner + Mukhiya/Coordinator Owner Access
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showAssignSchoolSheet = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = TileSchoolBg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, TileSchoolFg.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            IconCircleBadge(Icons.Filled.School, TileSchoolFg, Color.White, 36)
                            Text(
                                text = bi("स्कूल एक्सेस", "School Owner").get(lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = TileSchoolFg
                            )
                        }
                    }
                    Surface(
                        onClick = { showAssignStoreSheet = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = VillageGreenContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, VillageGreenPrimary.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            IconCircleBadge(Icons.Filled.Store, VillageGreenPrimary, Color.White, 36)
                            Text(
                                text = bi("दुकान एक्सेस", "Store Owner").get(lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = VillageGreenDark
                            )
                        }
                    }
                    Surface(
                        onClick = { showAssignCoordinatorSheet = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFE3F2FD),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1565C0).copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            IconCircleBadge(Icons.Filled.Groups, Color(0xFF1565C0), Color.White, 36)
                            Text(
                                text = bi("मुखिया / नेता", "Mukhiya / Rep").get(lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0D47A1)
                            )
                        }
                    }
                }
            }
        }

        // 3. SUPER ADMIN EXCLUSIVE SECTION (Role Promotion + Ads + Complaints Control)
        if (isSuperAdmin) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(title = "👑 ${bi("सुपर एडमिन विशेष नियंत्रण", "Super Admin Exclusive Controls").get(lang)}")
                    AdminActionCard(
                        icon = Icons.Filled.AdminPanelSettings,
                        bg = Color(0xFFE8EAF6),
                        fg = Color(0xFF283593),
                        title = bi("एडमिन रिकॉर्ड व एक्सेस कंट्रोल (Manage Admins)", "Manage Admins & Access Control").get(lang),
                        subtitle = bi("सभी एडमिन देखें, किसी का भी एक्सेस बदलें या हटाएं (${uiState.adminRecords.size} सक्रिय)", "View all admins, toggle permissions or revoke access (${uiState.adminRecords.size} active)").get(lang),
                        badgeText = "${uiState.adminRecords.size}",
                        onClick = { showManageAdminsSheet = true }
                    )
                    AdminActionCard(
                        icon = Icons.Filled.ManageAccounts,
                        bg = Color(0xFFFFF8E1),
                        fg = Color(0xFFE65100),
                        title = bi("नया Admin / Mukhiya बनाएं (Role Promotion)", "Promote User to Admin / Mukhiya").get(lang),
                        subtitle = bi("किसी भी User ID को Admin या Mukhiya में प्रमोट करें (${uiState.knownUsers.size} यूज़र्स)", "Enter User ID to promote to Admin or Mukhiya (${uiState.knownUsers.size} users)").get(lang),
                        badgeText = bi("रोल दें", "Promote").get(lang),
                        onClick = { showPromoteRoleSheet = true }
                    )
                    AdminActionCard(
                        icon = Icons.Filled.AddPhotoAlternate,
                        bg = Color(0xFFF3E5F5),
                        fg = Color(0xFF6A1B9A),
                        title = bi("विज्ञापन बैनर अपलोड करें (Image Ads)", "Upload Image Ad Banner").get(lang),
                        subtitle = bi("होम स्क्रीन पर नए फ़ोटो विज्ञापन जोड़ें (${uiState.villageAds.size} लाइव)", "Publish image-only home ads (${uiState.villageAds.size} live)").get(lang),
                        onClick = { showUploadAdSheet = true }
                    )
                    AdminActionCard(
                        icon = Icons.Filled.Code,
                        bg = Color(0xFFE0F2FE),
                        fg = Color(0xFF0369A1),
                        title = bi("डेवलपर व टीम मैनेज करें (Developer & Team)", "Manage Developer & Team").get(lang),
                        subtitle = bi("डेवलपर, संचालक और टीम सदस्य जोड़ें, एडिट करें या हटाएं", "Add, edit or remove developers, sanchalak & team members").get(lang),
                        badgeText = "${uiState.developerTeam.ifEmpty { DefaultDemoDeveloperTeam }.size}",
                        onClick = { onNavigate("developer_team") }
                    )
                    AdminActionCard(
                        icon = Icons.Filled.Gavel,
                        bg = TileComplaintBg,
                        fg = TileComplaintFg,
                        title = bi("शिकायत समाधान व एक्शन डेस्क", "Complaints Action Desk").get(lang),
                        subtitle = bi("सभी शिकायतों का स्टेटस बदलें, जवाब लिखें या हटाएं", "Update status, remarks or delete complaints").get(lang),
                        badgeText = if (pendingComplaints > 0) "$pendingComplaints" else null,
                        onClick = { onNavigate("complaints") }
                    )
                    AdminActionCard(
                        icon = Icons.Filled.Newspaper,
                        bg = TileNewsBg,
                        fg = TileNewsFg,
                        title = bi("गाँव समाचार व नोटिस प्रबंधन", "Village News & Notices").get(lang),
                        subtitle = bi("सभी समाचार देखें, पोस्ट करें या अनावश्यक न्यूज़ डिलीट करें (${uiState.news.size})", "View, post or delete village news & notices (${uiState.news.size})").get(lang),
                        onClick = { onNavigate("news") }
                    )
                }
            }
        }

        // 4. ADMIN & SUPER ADMIN MANAGEMENT MODULES
        item {
            SectionHeader(
                title = "⚙️ ${bi("गाँव प्रबंधन मॉड्यूल (Management)", "Village Management Modules").get(lang)}",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        val modules = buildList {
            if (uiState.canAddDriver) {
                add(
                    AdminModule(
                        Icons.Filled.DirectionsCar, TileTravelBg, TileTravelFg,
                        bi("गाड़ी अप्रूवल व ड्राइवर", "Vehicle Approvals & Drivers"),
                        bi("नई गाड़ियों को मंज़ूरी दें या ड्राइवर जोड़ें", "Approve pending vehicles or register drivers"),
                        "travel",
                        if (pendingVehiclesCount > 0) "$pendingVehiclesCount ${bi("पेंडिंग", "Pending").get(lang)}" else null
                    )
                )
            }
            if (uiState.canAddSchool) {
                add(
                    AdminModule(
                        Icons.AutoMirrored.Filled.MenuBook, SkyContainer, SkyAccent,
                        bi("कोचिंग, टॉपर्स, गैलरी व आवेदन", "Coachings, Toppers, Gallery & Leads"),
                        bi("कोचिंग जोड़ें, टॉपर्स/फ़ोटो डालें व एडमिशन आवेदन देखें", "Manage coachings, photos, toppers & admission leads"),
                        "coaching",
                        if (uiState.coachingInquiries.isNotEmpty()) "${uiState.coachingInquiries.size} ${bi("लीड्स", "Leads").get(lang)}" else null
                    )
                )
                add(
                    AdminModule(
                        Icons.Filled.School, TileSchoolBg, TileSchoolFg,
                        bi("स्कूल, टॉपर्स, गैलरी व आवेदन", "Schools, Toppers, Gallery & Leads"),
                        bi("स्कूल जोड़ें, टॉपर्स/फ़ोटो डालें व स्कूल आवेदन देखें", "Manage schools, photos, toppers & school leads"),
                        "schools",
                        if (uiState.schoolInquiries.isNotEmpty()) "${uiState.schoolInquiries.size} ${bi("लीड्स", "Leads").get(lang)}" else null
                    )
                )
            }
            if (uiState.canUploadGallery) {
                add(
                    AdminModule(
                        Icons.Filled.PhotoLibrary, TileGalleryBg, TileGalleryFg,
                        bi("गाँव फ़ोटो गैलरी अपलोड", "Village Photo Gallery"),
                        bi("गाँव के कार्यक्रमों की सुरक्षित फ़ोटो अपलोड करें", "Upload protected village function photos"),
                        "gallery"
                    )
                )
            }
            if (uiState.canAddStore) {
                add(
                    AdminModule(
                        Icons.Filled.Store, Color(0xFFE8F5E9), Color(0xFF1B5E20),
                        bi("गाँव के स्टोर (दुकानें)", "Village Stores"),
                        bi("दुकान मालिक की फ़ोटो व डिटेल्स जोड़ें / हटाएं", "Add or remove village stores with owner photo"),
                        "stores"
                    )
                )
            }
            if (uiState.canManageCoordinators) {
                add(
                    AdminModule(
                        Icons.Filled.Groups, Color(0xFFE3F2FD), Color(0xFF0D47A1),
                        bi("ग्राम प्रतिनिधि (Coordinators)", "Village Coordinators"),
                        bi("मुखिया, सरपंच, प्रमुख, वार्ड सदस्य जोड़ें / हटाएं", "Add or remove Mukhiya, Sarpanch, Pramukh & Ward members"),
                        "coordinators"
                    )
                )
            }
            if (isSuperAdmin) {
                add(
                    AdminModule(
                        Icons.Filled.Chair, Color(0xFFFFF3E8), Color(0xFF6D3816),
                        bi("RK फर्नीचर एंड स्टील", "RK Furniture & Steel"),
                        bi("नए फर्नीचर प्रोडक्ट्स जोड़ें, एडिट व हटाएं", "Add, edit & remove showroom furniture products"),
                        "furniture"
                    )
                )
            }
            if (uiState.canAddStore) {
                add(
                    AdminModule(
                        Icons.Filled.Build, TileMistriBg, TileMistriFg,
                        bi("मिस्त्री व लोकल सेवाएं", "Local Mistri & Services"),
                        bi("गाँव के मिस्त्री, इलेक्ट्रीशियन, प्लंबर जोड़ें", "Add local technicians, plumbers & mistri"),
                        "mistri"
                    )
                )
                add(
                    AdminModule(
                        Icons.Filled.LocalHospital, TileEmergencyBg, TileEmergencyFg,
                        bi("आपातकालीन हेल्पलाइन (SOS)", "Emergency Helplines"),
                        bi("एम्बुलेंस, पुलिस व गाँव के ज़रूरी नंबर जोड़ें", "Add emergency & village helpline numbers"),
                        "emergency"
                    )
                )
                add(
                    AdminModule(
                        Icons.Filled.Storefront, TileBazaarBg, TileBazaarFg,
                        bi("गाँव बाज़ार (Buy / Sell)", "Gaon Bazaar Listings"),
                        bi("बाज़ार की नई लिस्टिंग जोड़ें", "Add village bazaar listings"),
                        "bazaar"
                    )
                )
            }
            if (!isSuperAdmin && uiState.canManageComplaints) {
                add(
                    AdminModule(
                        Icons.Filled.Gavel, TileComplaintBg, TileComplaintFg,
                        bi("शिकायत समाधान व एक्शन डेस्क", "Complaints Action Desk"),
                        bi("सभी शिकायतों का स्टेटस बदलें और जवाब लिखें", "Update status & remarks on complaints"),
                        "complaints",
                        if (pendingComplaints > 0) "$pendingComplaints" else null
                    )
                )
            }
            add(
                AdminModule(
                    Icons.Filled.Person, profileTileBg, TextPrimary,
                    bi("मेरी प्रोफ़ाइल व Unique ID", "My Profile & Unique ID"),
                    bi("अपनी User ID कॉपी करें और प्रोफ़ाइल अपडेट करें", "Copy your User ID & update profile details"),
                    "profile"
                )
            )
        }

        items(modules) { mod ->
            AdminActionCard(
                icon = mod.icon,
                bg = mod.bg,
                fg = mod.fg,
                title = mod.title.get(lang),
                subtitle = mod.subtitle.get(lang),
                badgeText = mod.badge,
                onClick = { onNavigate(mod.route) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }

    // Assign Coaching Owner Access Sheet
    if (showAssignCoachingSheet) {
        AssignAccessSheet(
            title = bi("कोचिंग मालिक को User ID से एक्सेस दें", "Assign Coaching Owner Access").get(lang),
            lang = lang,
            knownUsers = uiState.knownUsers,
            items = uiState.coachingCenters.map { Triple(it.id, it.name.get(lang), it.managerUserId) },
            onDismiss = { showAssignCoachingSheet = false },
            onAssign = { coachingId, userId ->
                if (onAssignCoachingManager(coachingId, userId)) {
                    Toast.makeText(
                        context,
                        if (userId.isBlank()) bi("एक्सेस हटाया गया", "Access removed").get(lang)
                        else bi("एक्सेस दिया गया: $userId ✓", "Access granted to $userId ✓").get(lang),
                        Toast.LENGTH_SHORT
                    ).show()
                    showAssignCoachingSheet = false
                }
            }
        )
    }

    // Assign Vehicle Owner Access Sheet
    if (showAssignVehicleSheet) {
        AssignAccessSheet(
            title = bi("गाड़ी / ट्रैवल मालिक को एक्सेस दें", "Assign Vehicle Owner Access").get(lang),
            lang = lang,
            knownUsers = uiState.knownUsers,
            items = uiState.vehicles.map { Triple(it.id, "${it.name.get(lang)} (${it.driverName.get(lang)})", it.managerUserId) },
            onDismiss = { showAssignVehicleSheet = false },
            onAssign = { vehicleId, userId ->
                if (onAssignVehicleManager(vehicleId, userId)) {
                    Toast.makeText(
                        context,
                        if (userId.isBlank()) bi("एक्सेस हटाया गया", "Access removed").get(lang)
                        else bi("गाड़ी एक्सेस दिया गया: $userId ✓", "Vehicle access granted to $userId ✓").get(lang),
                        Toast.LENGTH_SHORT
                    ).show()
                    showAssignVehicleSheet = false
                }
            }
        )
    }

    // Assign School Owner Access Sheet
    if (showAssignSchoolSheet) {
        AssignAccessSheet(
            title = bi("स्कूल मालिक को एक्सेस दें", "Assign School Owner Access").get(lang),
            lang = lang,
            knownUsers = uiState.knownUsers,
            items = uiState.schools.map { Triple(it.id, it.name.get(lang), it.managerUserId) },
            onDismiss = { showAssignSchoolSheet = false },
            onAssign = { schoolId, userId ->
                if (onAssignSchoolManager(schoolId, userId)) {
                    Toast.makeText(
                        context,
                        if (userId.isBlank()) bi("एक्सेस हटाया गया", "Access removed").get(lang)
                        else bi("स्कूल एक्सेस दिया गया: $userId ✓", "School access granted to $userId ✓").get(lang),
                        Toast.LENGTH_SHORT
                    ).show()
                    showAssignSchoolSheet = false
                }
            }
        )
    }

    // Assign Store Owner Access Sheet
    if (showAssignStoreSheet) {
        AssignAccessSheet(
            title = bi("दुकान मालिक को एक्सेस दें", "Assign Store Owner Access").get(lang),
            lang = lang,
            knownUsers = uiState.knownUsers,
            items = uiState.villageStores.map { Triple(it.id, it.storeName.get(lang), it.managerUserId) },
            onDismiss = { showAssignStoreSheet = false },
            onAssign = { storeId, userId ->
                if (onAssignStoreManager(storeId, userId)) {
                    Toast.makeText(
                        context,
                        if (userId.isBlank()) bi("एक्सेस हटाया गया", "Access removed").get(lang)
                        else bi("दुकान एक्सेस दिया गया: $userId ✓", "Store access granted to $userId ✓").get(lang),
                        Toast.LENGTH_SHORT
                    ).show()
                    showAssignStoreSheet = false
                }
            }
        )
    }

    // Assign Coordinator / Mukhiya Access Sheet (Auto-promotes Mukhiya!)
    if (showAssignCoordinatorSheet) {
        AssignAccessSheet(
            title = bi("मुखिया / प्रतिनिधि को User ID या Email जोड़ें", "Assign Coordinator / Mukhiya User ID").get(lang),
            lang = lang,
            knownUsers = uiState.knownUsers,
            items = uiState.villageCoordinators.map { Triple(it.id, "${it.name.get(lang)} (${it.position.get(lang)})", it.managerUserId) },
            onDismiss = { showAssignCoordinatorSheet = false },
            onAssign = { coordId, userId ->
                if (onAssignCoordinatorManager(coordId, userId)) {
                    Toast.makeText(
                        context,
                        if (userId.isBlank()) bi("एक्सेस हटाया गया", "Access removed").get(lang)
                        else bi("अपडेट हो गया: $userId ✓", "Assigned & promoted: $userId ✓").get(lang),
                        Toast.LENGTH_SHORT
                    ).show()
                    showAssignCoordinatorSheet = false
                }
            }
        )
    }

    // Super Admin ONLY: Manage Admins & Live Access Control Sheet
    if (showManageAdminsSheet && isSuperAdmin) {
        ManageAdminsSheet(
            lang = lang,
            admins = uiState.adminRecords,
            onDismiss = { showManageAdminsSheet = false },
            onSavePermissions = { uid, perms ->
                onUpdateAdminPermissions(uid, perms) { _, msg ->
                    Toast.makeText(context, msg.get(lang), Toast.LENGTH_SHORT).show()
                }
            },
            onChangeRole = { uid, newRole ->
                onChangeAdminRole(uid, newRole) { _, msg ->
                    Toast.makeText(context, msg.get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Super Admin ONLY: Promote User Role by Unique User ID Sheet
    if (showPromoteRoleSheet && isSuperAdmin) {
        PromoteUserRoleSheet(
            lang = lang,
            knownUsers = uiState.knownUsers,
            onDismiss = { showPromoteRoleSheet = false },
            onPromote = { targetUserId, targetRole, perms, onResult ->
                onPromoteUserRole(targetUserId, targetRole, perms) { ok, msg ->
                    Toast.makeText(context, msg.get(lang), Toast.LENGTH_LONG).show()
                    onResult(ok)
                    if (ok) showPromoteRoleSheet = false
                }
            }
        )
    }

    // Super Admin Upload Image Ad Banner Sheet (URL or Gallery)
    if (showUploadAdSheet && isSuperAdmin) {
        AdminUploadAdSheet(
            lang = lang,
            onDismiss = { showUploadAdSheet = false },
            onUploadUri = { uri, phone ->
                if (onUploadAdBanner(uri, phone)) {
                    showUploadAdSheet = false
                    Toast.makeText(context, bi("नया विज्ञापन बैनर लाइव हो गया ✓", "New ad banner published ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            },
            onUploadUrl = { url, phone ->
                if (onUploadAdBannerUrl(url, phone)) {
                    showUploadAdSheet = false
                    Toast.makeText(context, bi("नया विज्ञापन बैनर लाइव हो गया ✓", "New ad banner published ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

private data class AdminModule(
    val icon: ImageVector,
    val bg: Color,
    val fg: Color,
    val title: BiText,
    val subtitle: BiText,
    val route: String,
    val badge: String? = null
)

@Composable
private fun AdminStatTile(value: String, label: String, highlight: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) Color(0xFFFFD54F).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AdminActionCard(
    icon: ImageVector,
    bg: Color,
    fg: Color,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconCircleBadge(icon, bg, fg, 48)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (badgeText != null) {
                StatusPill(badgeText, MarigoldContainer, Color(0xFF6B3200))
            }
            Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignAccessSheet(
    title: String,
    lang: AppLanguage,
    knownUsers: List<KnownUserRecord>,
    items: List<Triple<String, String, String>>, // id, label, currentAssignedUserId
    onDismiss: () -> Unit,
    onAssign: (String, String) -> Unit
) {
    var selectedItemId by remember { mutableStateOf(items.firstOrNull()?.first.orEmpty()) }
    var userIdInput by remember(selectedItemId) {
        mutableStateOf(items.find { it.first == selectedItemId }?.third.orEmpty())
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = bi("नीचे आइटम चुनें और उस यूज़र की Unique ID (जैसे CHU-USR-1234) पेस्ट करें।", "Select an item below and paste the user's Unique User ID (e.g., CHU-USR-1234).").get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (items.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = bi("अभी कोई आइटम जोड़ा नहीं गया है। पहले संबंधित सेक्शन से जोड़ें।", "No items added yet. Please add one first from its section.").get(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(14.dp)
                        )
                    }
                }
            }

            items(items) { (id, label, currentManager) ->
                val selected = selectedItemId == id
                Surface(
                    onClick = { selectedItemId = id },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        if (selected) 1.5.dp else 0.8.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (currentManager.isNotBlank()) {
                                Text(
                                    text = "🔑 ${bi("वर्तमान मालिक ID", "Assigned ID").get(lang)}: $currentManager",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = VillageGreenPrimary
                                )
                            }
                        }
                        RadioButton(selected = selected, onClick = { selectedItemId = id })
                    }
                }
            }

            if (knownUsers.isNotEmpty()) {
                item {
                    Text(bi("हाल ही में लॉगिन किए यूज़र्स (टैप करके चुनें):", "Recent Users (tap to fill ID):").get(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(knownUsers) { u ->
                            AssistChip(
                                onClick = { userIdInput = u.userId },
                                label = { Text("${u.name} (${u.userId})", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = userIdInput,
                    onValueChange = { userIdInput = it },
                    label = { Text(bi("User ID या Email डालें (खाली = हटाएं)", "Enter User ID or Email (blank = revoke)").get(lang)) },
                    placeholder = { Text("CHU-USR-1234 / email@gmail.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Button(
                    onClick = {
                        if (selectedItemId.isNotBlank()) {
                            onAssign(selectedItemId, userIdInput)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(Icons.Filled.Key, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("एक्सेस सेव करें", "Save Access Assignment").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminUploadAdSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onUploadUri: (Uri, String) -> Unit,
    onUploadUrl: (String, String) -> Unit
) {
    val context = LocalContext.current
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var imageUrl by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { pickedUri = uri; imageUrl = ""; err = null }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(bi("नया विज्ञापन बैनर अपलोड करें", "Upload Image Ad Banner").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it; if (it.isNotBlank()) pickedUri = null; err = null },
                label = { Text(bi("इमेज URL पेस्ट करें (https://...)", "Paste Image URL (https://...)").get(lang)) },
                placeholder = { Text("https://example.com/ad-banner.jpg") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center
            ) {
                when {
                    imageUrl.trim().startsWith("http", ignoreCase = true) -> {
                        VillageRemoteOrLocalImage(
                            imageSource = imageUrl.trim(),
                            contentDescription = "Ad URL Preview",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(bi("इमेज लोड नहीं हो सकी", "Could not load image URL").get(lang), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    pickedUri != null -> {
                        AsyncImage(model = pickedUri, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                    }
                    else -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                            Text(bi("या गैलरी से फ़ोटो चुनें (16:9)", "Or Pick Ad Banner Photo").get(lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("टैप-टू-कॉल नंबर (वैकल्पिक)", "Optional Call Number").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            if (err != null) Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    val trimmedUrl = imageUrl.trim()
                    when {
                        trimmedUrl.startsWith("http://", ignoreCase = true) ||
                            trimmedUrl.startsWith("https://", ignoreCase = true) -> onUploadUrl(trimmedUrl, phone)
                        pickedUri != null -> onUploadUri(pickedUri!!, phone)
                        else -> err = bi("कृपया सही Image URL (https://...) डालें या फ़ोटो चुनें।", "Please enter an https:// URL or pick an image.").get(lang)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) { Text(bi("विज्ञापन लाइव करें", "Publish Ad Banner").get(lang), fontWeight = FontWeight.Bold) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PromoteUserRoleSheet(
    lang: AppLanguage,
    knownUsers: List<KnownUserRecord>,
    onDismiss: () -> Unit,
    onPromote: (String, UserRole, AdminPermissions, (Boolean) -> Unit) -> Unit
) {
    var userIdInput by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.ADMIN) }
    var perms by remember { mutableStateOf(AdminPermissions()) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    val promotableRoles = listOf(
        UserRole.ADMIN,
        UserRole.MUKHIYA,
        UserRole.CUSTOMER
    )

    ModalBottomSheet(onDismissRequest = { if (!isSubmitting) onDismiss() }) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "👑 ${bi("यूज़र को Admin / Mukhiya प्रमोट करें", "Promote User Role").get(lang)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = bi(
                        "किसी भी यूज़र की User ID डालें या नीचे लिस्ट से चुनें।",
                        "Enter a User ID or select from registered users below."
                    ).get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                OutlinedTextField(
                    value = userIdInput,
                    onValueChange = { userIdInput = it; errMsg = null },
                    label = { Text(bi("Email या User ID डालें", "Enter Email or User ID").get(lang)) },
                    placeholder = { Text("amitkumar4384@gmail.com / CHU-USR-1234") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Text(
                    text = bi("नया रोल चुनें (Select New Role):", "Select New Role:").get(lang),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    promotableRoles.forEach { role ->
                        val isSelected = selectedRole == role
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedRole = role; errMsg = null },
                            label = {
                                Text(
                                    text = when (role) {
                                        UserRole.ADMIN -> bi("एडमिन", "Admin").get(lang)
                                        UserRole.MUKHIYA -> bi("मुखिया", "Mukhiya").get(lang)
                                        else -> bi("सामान्य यूज़र", "Customer").get(lang)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (selectedRole == UserRole.ADMIN) {
                item {
                    AdminPermissionsEditorCard(
                        lang = lang,
                        permissions = perms,
                        onChange = { perms = it }
                    )
                }
            }

            if (errMsg != null) {
                item {
                    Text(errMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                Button(
                    onClick = {
                        if (userIdInput.isBlank()) {
                            errMsg = bi("कृपया यूज़र की Unique ID डालें।", "Please enter a Unique User ID.").get(lang)
                        } else {
                            isSubmitting = true
                            onPromote(userIdInput.trim(), selectedRole, perms) {
                                isSubmitting = false
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF512DA8)),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                    } else {
                        Icon(Icons.Filled.VerifiedUser, null)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = bi("रोल अपडेट करें", "Update User Role").get(lang),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (knownUsers.isNotEmpty()) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = bi("रजिस्टर्ड यूज़र्स (टैप करके ID चुनें):", "Registered Users (tap to select ID):").get(lang),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(knownUsers, key = { it.uid.ifBlank { it.userId } }) { user ->
                    val isSelectedUser = userIdInput.equals(user.userId, ignoreCase = true)
                    Surface(
                        onClick = { userIdInput = user.userId; errMsg = null },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelectedUser) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            if (isSelectedUser) 1.5.dp else 0.8.dp,
                            if (isSelectedUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(user.name.ifBlank { "User" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (user.email.isNotBlank()) {
                                    Text(user.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = user.userId,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            StatusPill(
                                text = user.role.label.get(lang),
                                backgroundColor = when (user.role) {
                                    UserRole.SUPER_ADMIN -> Color(0xFFF3E5F5)
                                    UserRole.ADMIN -> Color(0xFFE3F2FD)
                                    UserRole.MUKHIYA -> MarigoldContainer
                                    UserRole.CUSTOMER -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = when (user.role) {
                                    UserRole.SUPER_ADMIN -> Color(0xFF4A148C)
                                    UserRole.ADMIN -> Color(0xFF0D47A1)
                                    UserRole.MUKHIYA -> Color(0xFF6B3200)
                                    UserRole.CUSTOMER -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageAdminsSheet(
    lang: AppLanguage,
    admins: List<AdminRecord>,
    onDismiss: () -> Unit,
    onSavePermissions: (String, AdminPermissions) -> Unit,
    onChangeRole: (String, UserRole) -> Unit
) {
    var expandedUid by remember { mutableStateOf<String?>(admins.firstOrNull()?.uid) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "👑 ${bi("एडमिन रिकॉर्ड व एक्सेस कंट्रोल", "Manage Admins & Live Access").get(lang)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = bi(
                        "रोल और एक्सेस कंट्रोल।",
                        "Manage roles and live access permissions."
                    ).get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (admins.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                            Text(
                                text = bi("अभी कोई Admin या Mukhiya असाइन नहीं है", "No Admins or Mukhiya assigned yet").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi("'नया Admin / Mukhiya बनाएं' से किसी भी यूज़र ID को प्रमोट करें।", "Use 'Promote User to Admin / Mukhiya' to assign your first admin.").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(admins, key = { it.uid }) { record ->
                    val isExpanded = expandedUid == record.uid
                    var editingPerms by remember(record.uid, record.permissions) { mutableStateOf(record.permissions) }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            if (isExpanded) 1.5.dp else 0.8.dp,
                            if (isExpanded) Color(0xFF512DA8) else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedUid = if (isExpanded) null else record.uid },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(record.name.ifBlank { "Admin" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (record.email.isNotBlank()) {
                                        Text(record.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "${record.userId}${if (record.assignedAt.isNotBlank()) " • ${record.assignedAt}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                StatusPill(
                                    text = record.role.label.get(lang),
                                    backgroundColor = if (record.role == UserRole.ADMIN) Color(0xFFE3F2FD) else MarigoldContainer,
                                    contentColor = if (record.role == UserRole.ADMIN) Color(0xFF0D47A1) else Color(0xFF6B3200)
                                )
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isExpanded) {
                                HorizontalDivider()

                                if (record.role == UserRole.ADMIN) {
                                    AdminPermissionsEditorCard(
                                        lang = lang,
                                        permissions = editingPerms,
                                        onChange = { editingPerms = it }
                                    )
                                    Button(
                                        onClick = { onSavePermissions(record.uid, editingPerms) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = VillageGreenPrimary)
                                    ) {
                                        Icon(Icons.Filled.Check, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(bi("एक्सेस सेव करें", "Save Access Permissions").get(lang), fontWeight = FontWeight.Bold)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val altRole = if (record.role == UserRole.ADMIN) UserRole.MUKHIYA else UserRole.ADMIN
                                    OutlinedButton(
                                        onClick = { onChangeRole(record.uid, altRole) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = if (altRole == UserRole.MUKHIYA) bi("मुखिया बनाएं", "Set Mukhiya").get(lang)
                                            else bi("एडमिन बनाएं", "Set Admin").get(lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onChangeRole(record.uid, UserRole.CUSTOMER) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyCrimson)
                                    ) {
                                        Icon(Icons.Filled.PersonRemove, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = bi("एक्सेस हटाएं", "Revoke").get(lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPermissionsEditorCard(
    lang: AppLanguage,
    permissions: AdminPermissions,
    onChange: (AdminPermissions) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "🔐 ${bi("एडमिन के अधिकार चुनें (Permissions)", "Admin Access Permissions").get(lang)}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            PermissionToggleRow(
                label = bi("📸 गैलरी फ़ोटो अपलोड", "📸 Upload Gallery Photos").get(lang),
                checked = permissions.canUploadGallery,
                onCheckedChange = { onChange(permissions.copy(canUploadGallery = it)) }
            )
            PermissionToggleRow(
                label = bi("🏪 दुकानें, फर्नीचर, मिस्त्री व बाज़ार", "🏪 Stores, Furniture, Mistri & Bazaar").get(lang),
                checked = permissions.canAddStore,
                onCheckedChange = { onChange(permissions.copy(canAddStore = it)) }
            )
            PermissionToggleRow(
                label = bi("🚗 गाड़ी अप्रूवल व ड्राइवर", "🚗 Vehicle Approvals & Drivers").get(lang),
                checked = permissions.canAddDriver,
                onCheckedChange = { onChange(permissions.copy(canAddDriver = it)) }
            )
            PermissionToggleRow(
                label = bi("🎓 स्कूल व कोचिंग प्रबंधन", "🎓 Schools & Coachings").get(lang),
                checked = permissions.canAddSchool,
                onCheckedChange = { onChange(permissions.copy(canAddSchool = it)) }
            )
            PermissionToggleRow(
                label = bi("🏛️ ग्राम प्रतिनिधि (Coordinators)", "🏛️ Village Coordinators").get(lang),
                checked = permissions.canManageCoordinators,
                onCheckedChange = { onChange(permissions.copy(canManageCoordinators = it)) }
            )
            PermissionToggleRow(
                label = bi("⚖️ शिकायतों पर एक्शन", "⚖️ Complaints Action Desk").get(lang),
                checked = permissions.canManageComplaints,
                onCheckedChange = { onChange(permissions.copy(canManageComplaints = it)) }
            )
        }
    }
}

@Composable
private fun PermissionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
