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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
fun SchoolsScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onAddReview: (schoolId: String, reviewerName: String, relation: BiText, rating: Int, comment: String) -> Unit,
    onAddSchool: (String, SchoolCategory, String, String, String, String, String, String, String, String) -> Boolean = { _, _, _, _, _, _, _, _, _, _ -> false },
    onAddSchoolTopper: (String, Uri?, String, String, String, String) -> Boolean = { _, _, _, _, _, _ -> false },
    onSubmitSchoolInquiry: (School, CoachingInquiryType, String, String, String, String, String, String) -> CoachingInquiry = { s, t, sn, pn, sc, ph, bt, nt ->
        CoachingInquiry("tmp", s.id, s.name.hi, t, sn, pn, sc, ph, bt, nt, "")
    },
    onUpdateSchoolInquiryStatus: (String, CoachingInquiryStatus) -> Boolean = { _, _ -> false },
    onUploadSchoolPhoto: (String, Uri, String) -> Boolean = { _, _, _ -> false },
    onDeleteSchool: (String) -> Boolean = { false },
    onOpenSchoolStudio: (String) -> Unit = {},
    onRequireLogin: (BiText) -> Unit = {}
) {
    val lang = uiState.language
    val context = LocalContext.current
    val isAdminOrSuper = uiState.canAddSchool
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN
    var deletingSchool by remember { mutableStateOf<School?>(null) }

    // 0 = Schools List, 1 = Admin/SuperAdmin Admission & Callback Leads
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SchoolCategory.ALL) }

    var selectedSchoolId by remember { mutableStateOf<String?>(null) }
    var showAddSchoolSheet by remember { mutableStateOf(false) }
    var addTopperSchoolId by remember { mutableStateOf<String?>(null) }
    var uploadPhotoSchoolId by remember { mutableStateOf<String?>(null) }
    var viewerPhotoState by remember { mutableStateOf<Pair<List<InstitutePhoto>, Int>?>(null) }
    var inquiryFormTarget by remember { mutableStateOf<Pair<School, CoachingInquiryType>?>(null) }
    var submittedInquiryDialog by remember { mutableStateOf<CoachingInquiry?>(null) }

    val selectedSchool = remember(uiState.schools, selectedSchoolId) {
        uiState.schools.find { it.id == selectedSchoolId }
    }

    val filteredSchools = remember(uiState.schools, selectedCategory, searchQuery) {
        uiState.schools.filter { school ->
            val catOk = selectedCategory == SchoolCategory.ALL || school.category == selectedCategory
            val qOk = searchQuery.isBlank() ||
                school.name.hi.contains(searchQuery, ignoreCase = true) ||
                school.name.en.contains(searchQuery, ignoreCase = true) ||
                school.classes.hi.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }

    val newLeadsCount = uiState.schoolInquiries.count { it.status == CoachingInquiryStatus.NEW }

    Scaffold(
        topBar = {
            AuroraScreenHeader(
                title = bi("चुहड़ी के स्कूल व टॉपर्स", "Village Schools & Toppers").get(lang),
                subtitle = bi("स्कूल, टॉपर्स, गैलरी देखें और एडमिशन / कॉल बैक पाएं", "Explore schools, toppers, gallery & apply").get(lang),
                onBack = onBack,
                badgeText = "${uiState.schools.size} ${bi("स्कूल", "Schools").get(lang)}",
                gradientColors = listOf(AuroraNavy, Color(0xFF2E1065), Color(0xFF4C1D95)),
                orbAccent = Color(0xFFC084FC),
                bottomContent = if (isAdminOrSuper) {
                    {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SchoolHeaderPill(
                                text = bi("सभी स्कूल", "All Schools").get(lang),
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                modifier = Modifier.weight(1f)
                            )
                            SchoolHeaderPill(
                                text = "${bi("आवेदन / कॉल बैक", "Leads").get(lang)} (${uiState.schoolInquiries.size})",
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }
                } else null
            )
        },
        floatingActionButton = {
            if (isAdminOrSuper && selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showAddSchoolSheet = true },
                    containerColor = MarigoldSecondary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.AddBusiness, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("स्कूल जोड़ें", "Add School").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        if (selectedTab == 0 || !isAdminOrSuper) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isAdminOrSuper && newLeadsCount > 0) {
                    item {
                        Surface(
                            onClick = { selectedTab = 1 },
                            shape = RoundedCornerShape(16.dp),
                            color = MarigoldContainer,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MarigoldSecondary.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.NotificationsActive, null, tint = MarigoldSecondary)
                                Text(
                                    text = bi(
                                        "$newLeadsCount नए स्कूल एडमिशन / कॉल बैक आवेदन आए हैं — देखें",
                                        "$newLeadsCount new school admission / callback lead(s) — Review"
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

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(bi("स्कूल खोजें...", "Search village schools...").get(lang)) },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SchoolCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label.get(lang)) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }

                if (filteredSchools.isEmpty()) {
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
                                Icon(Icons.Filled.School, null, tint = TileSchoolFg, modifier = Modifier.size(40.dp))
                                Text(
                                    text = bi("अभी कोई स्कूल जोड़ा नहीं गया है", "No schools added yet").get(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = bi("गाँव के स्कूल व टॉपर्स की जानकारी यहाँ लाइव दिखेगी।", "Village schools & toppers will appear live here.").get(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(filteredSchools, key = { it.id }) { school ->
                    Surface(
                        onClick = { selectedSchoolId = school.id },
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
                                IconCircleBadge(Icons.Filled.School, TileSchoolBg, TileSchoolFg, 48)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = school.name.get(lang),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val canEditThis = isAdminOrSuper || school.isManagedBy(uiState.session)
                                        if (canEditThis) {
                                            IconButton(
                                                onClick = { onOpenSchoolStudio(school.id) },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit School", tint = Color(0xFF4C1D95), modifier = Modifier.size(19.dp))
                                            }
                                        }
                                        if (isSuperAdmin) {
                                            IconButton(
                                                onClick = { deletingSchool = school },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete School", tint = EmergencyCrimson, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${school.medium.get(lang)} • ${school.classes.get(lang)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (school.admissionOpen) {
                                            StatusPill(bi("● चालू", "● Open").get(lang), Color(0xFFDCFCE7), Color(0xFF15803D))
                                        }
                                        StarRatingBadge(rating = school.averageRating, count = school.reviews.size)
                                        StatusPill("🏆 ${school.toppers.size}", Color(0xFFFFF8E1), Color(0xFF78350F))
                                        StatusPill("📸 ${school.galleryPhotos.size}", TileGalleryBg, TileGalleryFg)
                                    }
                                }
                            }

                            if (school.notice.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFFFFBEB),
                                    border = androidx.compose.foundation.BorderStroke(0.9.dp, Color(0xFFF59E0B).copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "📢 ${school.notice}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF92400E),
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    StatusPill(school.feeRange.get(lang), VillageGreenContainer, VillageGreenDark)
                                }
                                items(school.facilities) { fac ->
                                    StatusPill(
                                        text = "✓ ${fac.get(lang)}",
                                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = buildString {
                                    append("📍 ${school.address.get(lang)}")
                                    if (school.timing.get(lang).isNotBlank()) append("  •  🕒 ${school.timing.get(lang)}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (uiState.isGuest) onRequireLogin(bi("स्कूल कॉल बैक रिक्वेस्ट भेजने", "requesting a school callback"))
                                        else inquiryFormTarget = school to CoachingInquiryType.CALLBACK
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.PhoneCallback, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(bi("कॉल बैक", "Call Back").get(lang), maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        if (uiState.isGuest) onRequireLogin(bi("स्कूल एडमिशन आवेदन करने", "applying for school admission"))
                                        else inquiryFormTarget = school to CoachingInquiryType.ADMISSION
                                    },
                                    modifier = Modifier.weight(1.15f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Filled.HowToReg, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(bi("एडमिशन लें", "Admission").get(lang), fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }

                            Surface(
                                onClick = { selectedSchoolId = school.id },
                                shape = RoundedCornerShape(10.dp),
                                color = TileSchoolBg
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bi("🏆 टॉपर्स, 📸 फ़ोटो गैलरी व ⭐ रिव्यू देखें", "🏆 View Toppers, 📸 Gallery & ⭐ Reviews").get(lang),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TileSchoolFg
                                    )
                                    Icon(Icons.Filled.ChevronRight, null, tint = TileSchoolFg, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Admin & Super Admin ONLY: School Admission & Callback Leads
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.schoolInquiries.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.School, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                                Text(
                                    text = bi("अभी कोई स्कूल एडमिशन या कॉल बैक रिक्वेस्ट नहीं है", "No school admission or callback requests yet").get(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(uiState.schoolInquiries, key = { it.id }) { inquiry ->
                        SchoolAdminLeadCard(
                            inquiry = inquiry,
                            lang = lang,
                            onCall = { dialPhone(context, inquiry.phone) },
                            onWhatsApp = {
                                openWhatsApp(
                                    context,
                                    inquiry.phone,
                                    "नमस्ते ${inquiry.studentName}, '${inquiry.coachingName}' के लिए आपका स्कूल आवेदन (${inquiry.id}) प्राप्त हुआ है।"
                                )
                            },
                            onMarkStatus = { newStatus ->
                                onUpdateSchoolInquiryStatus(inquiry.id, newStatus)
                                Toast.makeText(context, newStatus.label.get(lang), Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    // School Detail Sheet (Toppers | Gallery | Reviews)
    deletingSchool?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = target.name.get(lang),
            lang = lang,
            onDismiss = { deletingSchool = null },
            onConfirm = {
                onDeleteSchool(target.id)
                deletingSchool = null
                Toast.makeText(context, bi("स्कूल हटाया गया ✓", "School deleted ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    selectedSchool?.let { school ->
        val canManageThis = isAdminOrSuper || school.isManagedBy(uiState.session)
        SchoolDetailFullSheet(
            school = school,
            lang = lang,
            canManage = canManageThis,
            isGuest = uiState.isGuest,
            onDismiss = { selectedSchoolId = null },
            onOpenStudio = {
                selectedSchoolId = null
                onOpenSchoolStudio(school.id)
            },
            onCall = { dialPhone(context, school.phone) },
            onTakeAdmission = {
                selectedSchoolId = null
                if (uiState.isGuest) onRequireLogin(bi("स्कूल एडमिशन आवेदन करने", "applying for school admission"))
                else inquiryFormTarget = school to CoachingInquiryType.ADMISSION
            },
            onGetCallBack = {
                selectedSchoolId = null
                if (uiState.isGuest) onRequireLogin(bi("स्कूल कॉल बैक रिक्वेस्ट भेजने", "requesting a school callback"))
                else inquiryFormTarget = school to CoachingInquiryType.CALLBACK
            },
            onRequireReviewLogin = {
                selectedSchoolId = null
                onRequireLogin(bi("स्कूल का रिव्यू लिखने", "writing a school review"))
            },
            onAddTopperClick = { addTopperSchoolId = school.id },
            onUploadPhotoClick = { uploadPhotoSchoolId = school.id },
            onPhotoTap = { idx -> viewerPhotoState = school.galleryPhotos to idx },
            onSubmitReview = { name, rel, rating, comment ->
                onAddReview(school.id, name, rel, rating, comment)
            }
        )
    }

    // School Take Admission / Get Call Back Form Sheet
    inquiryFormTarget?.let { (school, type) ->
        SchoolInquiryFormSheet(
            school = school,
            type = type,
            lang = lang,
            defaultName = uiState.session?.name.orEmpty(),
            defaultPhone = uiState.session?.phone.orEmpty(),
            onDismiss = { inquiryFormTarget = null },
            onSubmit = { studentName, parentName, studentClass, phone, batchOrTime, notes ->
                val created = onSubmitSchoolInquiry(school, type, studentName, parentName, studentClass, phone, batchOrTime, notes)
                inquiryFormTarget = null
                submittedInquiryDialog = created
            }
        )
    }

    submittedInquiryDialog?.let { q ->
        AlertDialog(
            onDismissRequest = { submittedInquiryDialog = null },
            icon = { Icon(Icons.Filled.CheckCircle, null, tint = VillageGreenPrimary, modifier = Modifier.size(44.dp)) },
            title = {
                Text(
                    text = if (q.type == CoachingInquiryType.ADMISSION) {
                        bi("स्कूल एडमिशन आवेदन दर्ज हो गया! 🎓", "School Admission Sent! 🎓").get(lang)
                    } else {
                        bi("कॉल बैक रिक्वेस्ट भेजी गई! 📞", "Call Back Requested! 📞").get(lang)
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${bi("रेफरेंस आईडी", "Reference ID").get(lang)}: ${q.id}", fontWeight = FontWeight.Bold)
                    Text("${bi("स्कूल", "School").get(lang)}: ${q.coachingName}")
                    Text("${bi("छात्र", "Student").get(lang)}: ${q.studentName} (${q.studentClass})")
                    Text(
                        text = bi(
                            "आपका अनुरोध सफलतापूर्वक दर्ज हो गया है। स्कूल की तरफ से जल्द कॉल आएगा।",
                            "Your request has been submitted successfully. You will receive a call soon."
                        ).get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { submittedInquiryDialog = null }) {
                    Text(bi("ठीक है", "OK").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Admin/SuperAdmin: Add School Topper
    addTopperSchoolId?.let { sId ->
        AddSchoolTopperSheet(
            lang = lang,
            onDismiss = { addTopperSchoolId = null },
            onAdd = { uri, name, marks, exam, ach ->
                if (onAddSchoolTopper(sId, uri, name, marks, exam, ach)) {
                    addTopperSchoolId = null
                    Toast.makeText(context, bi("स्कूल टॉपर जोड़ा गया 🏆", "School topper added 🏆").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Admin/SuperAdmin: Upload Photo inside School Gallery
    uploadPhotoSchoolId?.let { sId ->
        UploadInstitutePhotoSheet(
            title = bi("स्कूल गैलरी में फ़ोटो अपलोड करें", "Upload School Photo").get(lang),
            lang = lang,
            onDismiss = { uploadPhotoSchoolId = null },
            onUpload = { uri, caption ->
                if (onUploadSchoolPhoto(sId, uri, caption)) {
                    uploadPhotoSchoolId = null
                    Toast.makeText(context, bi("स्कूल फ़ोटो अपलोड हो गई ✓", "School photo uploaded ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Full-Screen Swipeable Secure Viewer for School Photos
    viewerPhotoState?.let { (photos, startIdx) ->
        if (photos.isNotEmpty()) {
            InstituteSecurePhotoViewerDialog(
                photos = photos,
                initialIndex = startIdx,
                lang = lang,
                onDismiss = { viewerPhotoState = null }
            )
        }
    }

    // Admin / Super Admin: Add New School Sheet
    if (showAddSchoolSheet && isAdminOrSuper) {
        AddSchoolSheet(
            lang = lang,
            onDismiss = { showAddSchoolSheet = false },
            onAdd = { name, cat, medium, classes, fee, addr, principal, phone, facs, mgrId ->
                if (onAddSchool(name, cat, medium, classes, fee, addr, principal, phone, facs, mgrId)) {
                    showAddSchoolSheet = false
                }
            }
        )
    }
}

@Composable
private fun SchoolHeaderPill(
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
        Box(modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchoolDetailFullSheet(
    school: School,
    lang: AppLanguage,
    canManage: Boolean,
    isGuest: Boolean,
    onDismiss: () -> Unit,
    onOpenStudio: () -> Unit = {},
    onCall: () -> Unit,
    onTakeAdmission: () -> Unit,
    onGetCallBack: () -> Unit,
    onRequireReviewLogin: () -> Unit,
    onAddTopperClick: () -> Unit,
    onUploadPhotoClick: () -> Unit,
    onPhotoTap: (Int) -> Unit,
    onSubmitReview: (String, BiText, Int, String) -> Unit
) {
    var innerTab by remember { mutableIntStateOf(0) } // 0 = Toppers, 1 = Gallery, 2 = Reviews
    var showAddReviewForm by remember { mutableStateOf(false) }
    var reviewerName by remember { mutableStateOf("") }
    var selectedRating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var isParent by remember { mutableStateOf(true) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(school.category.label.get(lang), TileSchoolBg, TileSchoolFg)
                        if (school.admissionOpen) {
                            StatusPill(bi("● एडमिशन चालू", "● Open").get(lang), Color(0xFFDCFCE7), Color(0xFF15803D))
                        }
                        StarRatingBadge(rating = school.averageRating, count = school.reviews.size)
                    }
                    Text(school.name.get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${school.principalName.get(lang)} • ${school.feeRange.get(lang)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        buildString {
                            append("📍 ${school.address.get(lang)}")
                            if (school.timing.get(lang).isNotBlank()) append("  •  🕒 ${school.timing.get(lang)}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (school.notice.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFBEB),
                            border = androidx.compose.foundation.BorderStroke(0.9.dp, Color(0xFFF59E0B).copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "📢 ${school.notice}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF92400E),
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }
                    if (canManage) {
                        Button(
                            onClick = onOpenStudio,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95))
                        ) {
                            Icon(Icons.Filled.DashboardCustomize, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi("स्कूल मैनेजमेंट स्टूडियो खोलें", "Open School Management Studio").get(lang), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Admission + Callback + Call Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTakeAdmission,
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(Icons.Filled.HowToReg, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(bi("एडमिशन लें", "Take Admission").get(lang), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onGetCallBack,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MarigoldSecondary),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.PhoneCallback, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(bi("कॉल बैक", "Call Back").get(lang), fontWeight = FontWeight.Bold)
                    }
                    OutlinedIconButton(onClick = onCall, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Call, contentDescription = "Call School")
                    }
                }
            }

            // 3 Clean Tabs: Toppers | Gallery | Reviews
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = innerTab == 0,
                        onClick = { innerTab = 0 },
                        label = { Text("🏆 ${bi("टॉपर्स", "Toppers").get(lang)} (${school.toppers.size})", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = innerTab == 1,
                        onClick = { innerTab = 1 },
                        label = { Text("📸 ${bi("गैलरी", "Gallery").get(lang)} (${school.galleryPhotos.size})", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = innerTab == 2,
                        onClick = { innerTab = 2 },
                        label = { Text("⭐ ${bi("रिव्यू", "Reviews").get(lang)} (${school.reviews.size})", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (innerTab) {
                // TAB 0: TOPPERS
                0 -> {
                    item {
                        SectionHeader(
                            title = "🏆 ${bi("स्कूल के टॉपर्स छात्र", "School Toppers").get(lang)}",
                            actionLabel = if (canManage) bi("+ टॉपर जोड़ें", "+ Add Topper").get(lang) else null,
                            onActionClick = if (canManage) onAddTopperClick else null
                        )
                    }
                    if (school.toppers.isEmpty()) {
                        item {
                            Text(bi("टॉपर्स की सूची जल्द अपडेट की जाएगी।", "Toppers list will be updated soon.").get(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(school.toppers, key = { it.id }) { topper ->
                            SchoolTopperCard(topper = topper, lang = lang)
                        }
                    }
                }

                // TAB 1: GALLERY
                1 -> {
                    item {
                        InstitutePhotoMatrixBlock(
                            photos = school.galleryPhotos,
                            lang = lang,
                            canUpload = canManage,
                            onUploadClick = onUploadPhotoClick,
                            onPhotoTap = onPhotoTap
                        )
                    }
                }

                // TAB 2: REVIEWS
                else -> {
                    item {
                        Button(
                            onClick = {
                                if (isGuest) onRequireReviewLogin()
                                else showAddReviewForm = !showAddReviewForm
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MarigoldSecondary)
                        ) {
                            Icon(Icons.Filled.Edit, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (showAddReviewForm) bi("फॉर्म बंद करें", "Hide Review Form").get(lang)
                                else bi("अपना रिव्यू और स्टार दें", "Write a Review & Rate").get(lang),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (showAddReviewForm) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(bi("आपकी रेटिंग चुनें", "Tap Stars to Rate").get(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    InteractiveStarPicker(rating = selectedRating, onRatingSelected = { selectedRating = it })
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = isParent, onClick = { isParent = true }, label = { Text(bi("अभिभावक", "Parent").get(lang)) })
                                        FilterChip(selected = !isParent, onClick = { isParent = false }, label = { Text(bi("छात्र / ग्रामवासी", "Student").get(lang)) })
                                    }
                                    OutlinedTextField(value = reviewerName, onValueChange = { reviewerName = it }, label = { Text(bi("आपका नाम", "Your Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                                    OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text(bi("पढ़ाई, टीचर और सुविधा के बारे में लिखें", "Share your feedback").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                                    Button(
                                        onClick = {
                                            if (reviewerName.isNotBlank() && comment.isNotBlank()) {
                                                onSubmitReview(
                                                    reviewerName,
                                                    if (isParent) bi("अभिभावक", "Parent") else bi("छात्र / ग्रामवासी", "Student / Villager"),
                                                    selectedRating,
                                                    comment
                                                )
                                                reviewerName = ""
                                                comment = ""
                                                selectedRating = 5
                                                showAddReviewForm = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text(bi("रिव्यू सबमिट करें", "Submit Review").get(lang), fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }

                    items(school.reviews, key = { it.id }) { rev ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(rev.reviewerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${rev.relation.get(lang)} • ${rev.date}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StarRatingBadge(rating = rev.rating.toFloat())
                                }
                                Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolTopperCard(topper: CoachingTopper, lang: AppLanguage) {
    val accent = Color(topper.accentHex)
    val initials = remember(topper.studentName.get(lang)) {
        topper.studentName.get(lang).trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "T" }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(2.5.dp, Color(0xFFF59E0B), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                VillageRemoteOrLocalImage(
                    imageSource = topper.photoPath,
                    contentDescription = topper.studentName.get(lang),
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(initials, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accent)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(topper.studentName.get(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    StatusPill(topper.marks, Color(0xFFFFF8E1), Color(0xFF78350F))
                }
                Text(topper.examAndYear.get(lang), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("⭐ ${topper.achievement.get(lang)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SchoolAdminLeadCard(
    inquiry: CoachingInquiry,
    lang: AppLanguage,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onMarkStatus: (CoachingInquiryStatus) -> Unit
) {
    val (typeBg, typeFg) = if (inquiry.type == CoachingInquiryType.ADMISSION) {
        VillageGreenContainer to VillageGreenDark
    } else {
        MarigoldContainer to Color(0xFF6B3200)
    }
    val (stBg, stFg) = when (inquiry.status) {
        CoachingInquiryStatus.NEW -> EmergencyContainer to EmergencyCrimson
        CoachingInquiryStatus.CONTACTED -> SkyContainer to SkyAccent
        CoachingInquiryStatus.ADMITTED -> VillageGreenContainer to VillageGreenDark
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(inquiry.type.label.get(lang), typeBg, typeFg)
                    StatusPill(inquiry.status.label.get(lang), stBg, stFg)
                }
                Text(inquiry.id, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Text(inquiry.coachingName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("👤 ${bi("छात्र", "Student").get(lang)}: ${inquiry.studentName} • 📚 ${inquiry.studentClass}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            if (inquiry.parentName.isNotBlank()) {
                Text("👨‍👩‍👦 ${bi("अभिभावक", "Parent").get(lang)}: ${inquiry.parentName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("📞 ${inquiry.phone} • 🕒 ${inquiry.preferredTimeOrBatch.ifBlank { inquiry.date }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (inquiry.notes.isNotBlank()) {
                Text("📝 ${inquiry.notes}", style = MaterialTheme.typography.bodySmall)
            }
            QuickContactButtons(callLabel = bi("कॉल करें", "Call Now").get(lang), whatsappLabel = "WhatsApp", onCall = onCall, onWhatsApp = onWhatsApp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onMarkStatus(CoachingInquiryStatus.CONTACTED) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) { Text(bi("संपर्क हुआ", "Mark Contacted").get(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { onMarkStatus(CoachingInquiryStatus.ADMITTED) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) { Text(bi("एडमिशन कन्फर्म", "Mark Admitted").get(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchoolInquiryFormSheet(
    school: School,
    type: CoachingInquiryType,
    lang: AppLanguage,
    defaultName: String,
    defaultPhone: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String) -> Unit
) {
    val isAdmission = type == CoachingInquiryType.ADMISSION
    var studentName by remember { mutableStateOf(defaultName) }
    var parentName by remember { mutableStateOf("") }
    var studentClass by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(defaultPhone) }
    var preferredTime by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = if (isAdmission) bi("स्कूल एडमिशन आवेदन 🎓", "School Admission Form 🎓").get(lang)
                    else bi("स्कूल कॉल बैक रिक्वेस्ट 📞", "School Call Back Request 📞").get(lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text("${school.name.get(lang)} • ${school.feeRange.get(lang)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            item { OutlinedTextField(value = studentName, onValueChange = { studentName = it; errorMsg = null }, label = { Text(bi("छात्र का पूरा नाम", "Student Full Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            if (isAdmission) {
                item { OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text(bi("पिता / अभिभावक का नाम", "Father / Parent Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentClass, onValueChange = { studentClass = it; errorMsg = null }, label = { Text(bi("कक्षा (जैसे: 5वीं / LKG)", "Class (e.g., Class 5)").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it; errorMsg = null }, label = { Text(bi("मोबाइल नं.", "Mobile").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                OutlinedTextField(
                    value = preferredTime,
                    onValueChange = { preferredTime = it },
                    label = { Text(if (isAdmission) bi("सत्र / माध्यम (हिंदी / अंग्रेज़ी)", "Session / Medium").get(lang) else bi("कॉल करने का सही समय", "Preferred Call Time").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item { OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(bi("कोई सवाल या जानकारी (वैकल्पिक)", "Notes / Query (Optional)").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            if (errorMsg != null) {
                item { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            item {
                Button(
                    onClick = {
                        if (studentName.isBlank() || phone.isBlank() || studentClass.isBlank()) {
                            errorMsg = bi("कृपया छात्र का नाम, कक्षा और मोबाइल नंबर भरें।", "Please fill student name, class & phone.").get(lang)
                        } else {
                            onSubmit(studentName, parentName, studentClass, phone, preferredTime, notes)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(
                        text = if (isAdmission) bi("एडमिशन आवेदन सबमिट करें", "Submit Admission Request").get(lang)
                        else bi("कॉल बैक रिक्वेस्ट भेजें", "Request Call Back").get(lang),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSchoolTopperSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onAdd: (Uri?, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var marks by remember { mutableStateOf("") }
    var exam by remember { mutableStateOf("") }
    var achievement by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(bi("नया स्कूल टॉपर जोड़ें 🏆", "Add School Topper 🏆").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFFFF8E1)), contentAlignment = Alignment.Center) {
                    if (photoUri != null) {
                        AsyncImage(model = photoUri, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Filled.AddAPhoto, null, tint = Color(0xFF78350F))
                    }
                }
                Text(
                    text = if (photoUri != null) bi("टॉपर फ़ोटो चुनी गई ✓", "Topper Photo Selected ✓").get(lang)
                    else bi("टॉपर छात्र की फ़ोटो चुनें", "Pick Topper Student Photo").get(lang),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78350F)
                )
            }
            OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text(bi("छात्र का नाम", "Student Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = marks, onValueChange = { marks = it; errorMsg = null }, label = { Text(bi("अंक / प्रतिशत", "Marks / %").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = exam, onValueChange = { exam = it; errorMsg = null }, label = { Text(bi("कक्षा व वर्ष", "Class & Year").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
            }
            OutlinedTextField(value = achievement, onValueChange = { achievement = it }, label = { Text(bi("विशेष उपलब्धि", "Achievement").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            if (errorMsg != null) { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    if (name.isBlank() || marks.isBlank() || exam.isBlank()) {
                        errorMsg = bi("कृपया नाम, अंक और कक्षा/वर्ष भरें।", "Please enter student name, marks & class.").get(lang)
                    } else {
                        onAdd(photoUri, name, marks, exam, achievement)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) { Text(bi("टॉपर सेव करें", "Save Topper").get(lang), fontWeight = FontWeight.Bold) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSchoolSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onAdd: (String, SchoolCategory, String, String, String, String, String, String, String, String) -> Unit
) {
    val cats = SchoolCategory.entries.filter { it != SchoolCategory.ALL }
    var category by remember { mutableStateOf(SchoolCategory.PRIMARY) }
    var name by remember { mutableStateOf("") }
    var medium by remember { mutableStateOf("") }
    var classes by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var principal by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var facilities by remember { mutableStateOf("") }
    var managerUserId by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text(bi("नया स्कूल जोड़ें", "Add New School").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) }) }
                }
            }
            item { OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text(bi("स्कूल का नाम", "School Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = medium, onValueChange = { medium = it }, label = { Text(bi("माध्यम (हिंदी/अंग्रेज़ी)", "Medium").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = classes, onValueChange = { classes = it }, label = { Text(bi("कक्षाएं (1 से 8)", "Classes").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fee, onValueChange = { fee = it }, label = { Text(bi("फीस (₹500/माह)", "Fee Range").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it; errorMsg = null }, label = { Text(bi("संपर्क नंबर", "Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item { OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text(bi("प्रिंसिपल / डायरेक्टर", "Principal / Director").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(bi("पता / वार्ड", "Address / Ward").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item { OutlinedTextField(value = facilities, onValueChange = { facilities = it }, label = { Text(bi("सुविधाएं (कॉमा से लिखें)", "Facilities (comma-separated)").get(lang)) }, placeholder = { Text("Smart Class, Van, Playground") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item { OutlinedTextField(value = managerUserId, onValueChange = { managerUserId = it }, label = { Text(bi("मालिक / प्रिंसिपल की User ID / Email (वैकल्पिक)", "Owner User ID / Email (Optional)").get(lang)) }, placeholder = { Text("CHU-USR-1234 / email@gmail.com") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            if (errorMsg != null) { item { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) } }
            item {
                Button(
                    onClick = {
                        if (name.isBlank() || phone.isBlank()) {
                            errorMsg = bi("कृपया स्कूल का नाम और फोन नंबर भरें।", "Please enter school name and phone.").get(lang)
                        } else {
                            onAdd(
                                name, category,
                                medium.ifBlank { "हिंदी व अंग्रेज़ी" },
                                classes.ifBlank { "नर्सरी से 10वीं" },
                                fee.ifBlank { "संपर्क करें" },
                                address.ifBlank { "चुहड़ी गाँव" },
                                principal.ifBlank { "प्रबंधन समिति" },
                                phone, facilities, managerUserId
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("स्कूल सेव करें", "Save School").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }
}
