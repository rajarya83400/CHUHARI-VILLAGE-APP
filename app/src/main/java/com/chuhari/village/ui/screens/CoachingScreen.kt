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
import androidx.compose.material.icons.automirrored.filled.MenuBook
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
fun CoachingScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onAddCoaching: (String, String, CoachingCategory, String, String, String, String, String, String, String, String) -> Boolean,
    onAddTopper: (String, Uri?, String, String, String, String) -> Boolean,
    onSubmitInquiry: (CoachingCenter, CoachingInquiryType, String, String, String, String, String, String) -> CoachingInquiry,
    onUpdateInquiryStatus: (String, CoachingInquiryStatus) -> Boolean,
    onUploadCoachingPhoto: (String, Uri, String) -> Boolean = { _, _, _ -> false },
    onDeleteCoaching: (String) -> Boolean = { false },
    onOpenCoachingStudio: (String) -> Unit = {},
    onRequireLogin: (BiText) -> Unit = {}
) {
    val lang = uiState.language
    val context = LocalContext.current
    val isAdminOrSuper = uiState.canAddSchool // Admin & Super Admin
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN
    var deletingCoaching by remember { mutableStateOf<CoachingCenter?>(null) }

    // 0 = Coaching List, 1 = Admin/SuperAdmin Inquiries (Admission & Call Back Leads)
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CoachingCategory.ALL) }

    var selectedCoachingId by remember { mutableStateOf<String?>(null) }
    var showAddCoachingSheet by remember { mutableStateOf(false) }
    var addTopperTargetId by remember { mutableStateOf<String?>(null) }
    var uploadPhotoCoachingId by remember { mutableStateOf<String?>(null) }
    var viewerPhotoState by remember { mutableStateOf<Pair<List<InstitutePhoto>, Int>?>(null) }
    var inquiryFormTarget by remember { mutableStateOf<Pair<CoachingCenter, CoachingInquiryType>?>(null) }
    var submittedInquiryDialog by remember { mutableStateOf<CoachingInquiry?>(null) }

    val selectedCoaching = remember(uiState.coachingCenters, selectedCoachingId) {
        uiState.coachingCenters.find { it.id == selectedCoachingId }
    }

    val filteredCoachings = remember(uiState.coachingCenters, selectedCategory, searchQuery) {
        uiState.coachingCenters.filter { c ->
            val catOk = selectedCategory == CoachingCategory.ALL || c.category == selectedCategory
            val qOk = searchQuery.isBlank() ||
                c.name.hi.contains(searchQuery, true) ||
                c.name.en.contains(searchQuery, true) ||
                c.ownerName.hi.contains(searchQuery, true) ||
                c.subjects.hi.contains(searchQuery, true)
            catOk && qOk
        }
    }

    val newLeadsCount = uiState.coachingInquiries.count { it.status == CoachingInquiryStatus.NEW }

    Scaffold(
        topBar = {
            AuroraScreenHeader(
                title = bi("चुहड़ी कोचिंग व टॉपर्स", "Chuhari Coaching & Toppers").get(lang),
                subtitle = bi("कोचिंग चुनें, टॉपर्स देखें और एडमिशन / कॉल बैक पाएं", "Explore coachings, view toppers & apply").get(lang),
                onBack = onBack,
                badgeText = "${uiState.coachingCenters.size} ${bi("कोचिंग", "Centers").get(lang)}",
                gradientColors = listOf(AuroraNavy, Color(0xFF0C4A6E), Color(0xFF0369A1)),
                orbAccent = AuroraCyan,
                bottomContent = if (isAdminOrSuper) {
                    {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CoachingTabPill(
                                text = bi("सभी कोचिंग", "All Coachings").get(lang),
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                modifier = Modifier.weight(1f)
                            )
                            CoachingTabPill(
                                text = "${bi("आवेदन / कॉल बैक", "Leads").get(lang)} (${uiState.coachingInquiries.size})",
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
                    onClick = { showAddCoachingSheet = true },
                    containerColor = MarigoldSecondary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text(bi("कोचिंग जोड़ें", "Add Coaching").get(lang), fontWeight = FontWeight.Bold)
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
                                        "$newLeadsCount नए एडमिशन / कॉल बैक आवेदन आए हैं — अभी देखें",
                                        "$newLeadsCount new admission / callback lead(s) — Review"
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
                        placeholder = { Text(bi("कोचिंग, संचालक या विषय खोजें...", "Search coaching, owner or subject...").get(lang)) },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CoachingCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label.get(lang)) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }

                if (filteredCoachings.isEmpty()) {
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
                                Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = SkyAccent, modifier = Modifier.size(40.dp))
                                Text(
                                    text = bi("अभी कोई कोचिंग सेंटर जोड़ा नहीं गया है", "No coaching centers added yet").get(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = bi("गाँव के कोचिंग सेंटर और टॉपर्स यहाँ लाइव दिखेंगे।", "Coaching centers & toppers will appear live here.").get(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(filteredCoachings, key = { it.id }) { coaching ->
                    val canEditThis = isAdminOrSuper || coaching.isManagedBy(uiState.session)
                    CoachingListCard(
                        coaching = coaching,
                        lang = lang,
                        canEdit = canEditThis,
                        canDelete = isSuperAdmin,
                        onClick = { selectedCoachingId = coaching.id },
                        onEditClick = { onOpenCoachingStudio(coaching.id) },
                        onTakeAdmission = {
                            if (uiState.isGuest) onRequireLogin(bi("कोचिंग एडमिशन आवेदन करने", "applying for coaching admission"))
                            else inquiryFormTarget = coaching to CoachingInquiryType.ADMISSION
                        },
                        onGetCallBack = {
                            if (uiState.isGuest) onRequireLogin(bi("कोचिंग कॉल बैक रिक्वेस्ट भेजने", "requesting a coaching callback"))
                            else inquiryFormTarget = coaching to CoachingInquiryType.CALLBACK
                        },
                        onDeleteClick = { deletingCoaching = coaching }
                    )
                }
            }
        } else {
            // Admin & Super Admin ONLY: Student Admission & Callback Requests
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.coachingInquiries.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.School, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                                Text(
                                    text = bi("अभी कोई एडमिशन या कॉल बैक रिक्वेस्ट नहीं है", "No admission or callback requests yet").get(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(uiState.coachingInquiries, key = { it.id }) { inquiry ->
                        AdminInquiryCard(
                            inquiry = inquiry,
                            lang = lang,
                            onCall = { dialPhone(context, inquiry.phone) },
                            onWhatsApp = {
                                openWhatsApp(
                                    context,
                                    inquiry.phone,
                                    "नमस्ते ${inquiry.studentName}, '${inquiry.coachingName}' के लिए आपका आवेदन (${inquiry.id}) प्राप्त हुआ है।"
                                )
                            },
                            onMarkStatus = { newStatus ->
                                onUpdateInquiryStatus(inquiry.id, newStatus)
                                Toast.makeText(context, newStatus.label.get(lang), Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    // Coaching Detail, Toppers & Gallery Showcase Sheet
    selectedCoaching?.let { coaching ->
        val canManageThis = isAdminOrSuper || coaching.isManagedBy(uiState.session)
        CoachingDetailToppersSheet(
            coaching = coaching,
            lang = lang,
            canManage = canManageThis,
            onDismiss = { selectedCoachingId = null },
            onOpenStudio = {
                selectedCoachingId = null
                onOpenCoachingStudio(coaching.id)
            },
            onCallCoaching = { dialPhone(context, coaching.phone) },
            onTakeAdmission = {
                selectedCoachingId = null
                if (uiState.isGuest) onRequireLogin(bi("कोचिंग एडमिशन आवेदन करने", "applying for coaching admission"))
                else inquiryFormTarget = coaching to CoachingInquiryType.ADMISSION
            },
            onGetCallBack = {
                selectedCoachingId = null
                if (uiState.isGuest) onRequireLogin(bi("कोचिंग कॉल बैक रिक्वेस्ट भेजने", "requesting a coaching callback"))
                else inquiryFormTarget = coaching to CoachingInquiryType.CALLBACK
            },
            onAddTopperClick = { addTopperTargetId = coaching.id },
            onUploadPhotoClick = { uploadPhotoCoachingId = coaching.id },
            onPhotoTap = { idx -> viewerPhotoState = coaching.galleryPhotos to idx }
        )
    }

    // Upload Photo inside Coaching Gallery (Admin & Super Admin)
    uploadPhotoCoachingId?.let { cId ->
        UploadInstitutePhotoSheet(
            title = bi("कोचिंग गैलरी में फ़ोटो अपलोड करें", "Upload Coaching Photo").get(lang),
            lang = lang,
            onDismiss = { uploadPhotoCoachingId = null },
            onUpload = { uri, caption ->
                if (onUploadCoachingPhoto(cId, uri, caption)) {
                    uploadPhotoCoachingId = null
                    Toast.makeText(context, bi("कोचिंग फ़ोटो अपलोड हो गई ✓", "Coaching photo uploaded ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Full-Screen Swipeable Secure Viewer for Coaching Photos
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

    // Take Admission / Get Call Back Form Sheet
    inquiryFormTarget?.let { (coaching, type) ->
        CoachingInquiryFormSheet(
            coaching = coaching,
            type = type,
            lang = lang,
            defaultName = uiState.session?.name.orEmpty(),
            defaultPhone = uiState.session?.phone.orEmpty(),
            onDismiss = { inquiryFormTarget = null },
            onSubmit = { studentName, parentName, studentClass, phone, batchOrTime, notes ->
                val created = onSubmitInquiry(coaching, type, studentName, parentName, studentClass, phone, batchOrTime, notes)
                inquiryFormTarget = null
                submittedInquiryDialog = created
            }
        )
    }

    // Confirmation Dialog for Student
    submittedInquiryDialog?.let { q ->
        AlertDialog(
            onDismissRequest = { submittedInquiryDialog = null },
            icon = { Icon(Icons.Filled.CheckCircle, null, tint = VillageGreenPrimary, modifier = Modifier.size(44.dp)) },
            title = {
                Text(
                    text = if (q.type == CoachingInquiryType.ADMISSION) {
                        bi("एडमिशन आवेदन दर्ज हो गया! 🎓", "Admission Request Sent! 🎓").get(lang)
                    } else {
                        bi("कॉल बैक रिक्वेस्ट भेजी गई! 📞", "Call Back Requested! 📞").get(lang)
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${bi("रेफरेंस आईडी", "Reference ID").get(lang)}: ${q.id}", fontWeight = FontWeight.Bold)
                    Text("${bi("कोचिंग", "Coaching").get(lang)}: ${q.coachingName}")
                    Text("${bi("छात्र", "Student").get(lang)}: ${q.studentName} (${q.studentClass})")
                    Text(
                        text = bi(
                            "आपका अनुरोध सफलतापूर्वक दर्ज हो गया है। जल्द ही आपसे संपर्क किया जाएगा।",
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

    // Admin/SuperAdmin: Add Topper Sheet
    addTopperTargetId?.let { coachingId ->
        AddTopperSheet(
            lang = lang,
            onDismiss = { addTopperTargetId = null },
            onAdd = { uri, name, marks, exam, ach ->
                if (onAddTopper(coachingId, uri, name, marks, exam, ach)) {
                    addTopperTargetId = null
                    Toast.makeText(context, bi("टॉपर छात्र जोड़ा गया 🏆", "Topper student added 🏆").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Admin/SuperAdmin: Add Coaching Sheet
    deletingCoaching?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = target.name.get(lang),
            lang = lang,
            onDismiss = { deletingCoaching = null },
            onConfirm = {
                onDeleteCoaching(target.id)
                deletingCoaching = null
                Toast.makeText(context, bi("कोचिंग हटाई गई ✓", "Coaching deleted ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showAddCoachingSheet && isAdminOrSuper) {
        AddCoachingSheet(
            lang = lang,
            onDismiss = { showAddCoachingSheet = false },
            onAdd = { name, owner, cat, subj, cls, fee, time, addr, phone, highs, mgrId ->
                if (onAddCoaching(name, owner, cat, subj, cls, fee, time, addr, phone, highs, mgrId)) {
                    showAddCoachingSheet = false
                    Toast.makeText(context, bi("नई कोचिंग जोड़ दी गई ✓", "New coaching added ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@Composable
private fun CoachingTabPill(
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

@Composable
private fun CoachingListCard(
    coaching: CoachingCenter,
    lang: AppLanguage,
    canEdit: Boolean = false,
    canDelete: Boolean = false,
    onClick: () -> Unit,
    onEditClick: () -> Unit = {},
    onTakeAdmission: () -> Unit,
    onGetCallBack: () -> Unit,
    onDeleteClick: () -> Unit = {}
) {
    Surface(
        onClick = onClick,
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
                IconCircleBadge(Icons.AutoMirrored.Filled.MenuBook, SkyContainer, SkyAccent, 50)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = coaching.name.get(lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (canEdit) {
                            IconButton(
                                onClick = onEditClick,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Coaching", tint = Color(0xFF0369A1), modifier = Modifier.size(19.dp))
                            }
                        }
                        if (canDelete) {
                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Coaching", tint = EmergencyCrimson, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Text(
                        text = "👨‍🏫 ${bi("संचालक / मालिक", "Owner").get(lang)}: ${coaching.ownerName.get(lang)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (coaching.admissionOpen) {
                            StatusPill(bi("● एडमिशन चालू", "● Open").get(lang), Color(0xFFDCFCE7), Color(0xFF15803D))
                        }
                        StatusPill("🏆 ${coaching.toppers.size} ${bi("टॉपर्स", "Toppers").get(lang)}", Color(0xFFFFF8E1), Color(0xFF78350F))
                        StatusPill("📸 ${coaching.galleryPhotos.size}", TileGalleryBg, TileGalleryFg)
                        StatusPill(coaching.feeRange.get(lang), VillageGreenContainer, VillageGreenDark)
                    }
                }
            }

            if (coaching.notice.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFFBEB),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, Color(0xFFF59E0B).copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "📢 ${coaching.notice}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF92400E),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Text(
                text = "📚 ${coaching.subjects.get(lang)}  •  ${coaching.classes.get(lang)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "📍 ${coaching.address.get(lang)}  •  🕒 ${coaching.timing.get(lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Tap prompt + Quick Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onGetCallBack,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.PhoneCallback, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(bi("कॉल बैक", "Call Back").get(lang), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                Button(
                    onClick = onTakeAdmission,
                    modifier = Modifier.weight(1.1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.HowToReg, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(bi("एडमिशन लें", "Admission").get(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFF8E1)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi("🏆 इस कोचिंग के टॉपर्स के फोटो व मार्क्स देखें", "🏆 Tap to view Coaching Toppers, Photos & Marks").get(lang),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF78350F)
                    )
                    Icon(Icons.Filled.ChevronRight, null, tint = Color(0xFF78350F), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoachingDetailToppersSheet(
    coaching: CoachingCenter,
    lang: AppLanguage,
    canManage: Boolean,
    onDismiss: () -> Unit,
    onOpenStudio: () -> Unit = {},
    onCallCoaching: () -> Unit,
    onTakeAdmission: () -> Unit,
    onGetCallBack: () -> Unit,
    onAddTopperClick: () -> Unit,
    onUploadPhotoClick: () -> Unit,
    onPhotoTap: (Int) -> Unit
) {
    var innerTab by remember { mutableIntStateOf(0) } // 0 = Toppers, 1 = Gallery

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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(coaching.category.label.get(lang), SkyContainer, SkyAccent)
                        if (coaching.admissionOpen) {
                            StatusPill(bi("● एडमिशन चालू", "● Admissions Open").get(lang), Color(0xFFDCFCE7), Color(0xFF15803D))
                        }
                    }
                    Text(coaching.name.get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "👨‍🏫 ${bi("मालिक / संचालक", "Owner / Director").get(lang)}: ${coaching.ownerName.get(lang)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("📚 ${coaching.subjects.get(lang)} (${coaching.classes.get(lang)})", style = MaterialTheme.typography.bodySmall)
                    Text("💰 ${coaching.feeRange.get(lang)}  •  🕒 ${coaching.timing.get(lang)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("📍 ${coaching.address.get(lang)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (coaching.notice.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFBEB),
                            border = androidx.compose.foundation.BorderStroke(0.9.dp, Color(0xFFF59E0B).copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "📢 ${coaching.notice}",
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0C4A6E))
                        ) {
                            Icon(Icons.Filled.DashboardCustomize, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi("कोचिंग मैनेजमेंट स्टूडियो खोलें", "Open Coaching Management Studio").get(lang), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Highlights
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(coaching.highlights) { h ->
                        StatusPill("✓ ${h.get(lang)}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Prominent Take Admission + Get Call Back Buttons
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
                    OutlinedIconButton(
                        onClick = onCallCoaching,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = "Call")
                    }
                }
            }

            // Segmented Tabs: Toppers | Photo Gallery
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = innerTab == 0,
                        onClick = { innerTab = 0 },
                        label = { Text("🏆 ${bi("टॉपर्स", "Toppers").get(lang)} (${coaching.toppers.size})", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = innerTab == 1,
                        onClick = { innerTab = 1 },
                        label = { Text("📸 ${bi("गैलरी", "Gallery").get(lang)} (${coaching.galleryPhotos.size})", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (innerTab == 0) {
                item {
                    SectionHeader(
                        title = "🏆 ${bi("हमारे टॉपर्स छात्र", "Coaching Toppers").get(lang)}",
                        actionLabel = if (canManage) bi("+ टॉपर जोड़ें", "+ Add Topper").get(lang) else null,
                        onActionClick = if (canManage) onAddTopperClick else null
                    )
                }

                if (coaching.toppers.isEmpty()) {
                    item {
                        Text(
                            text = bi("इस कोचिंग के टॉपर्स की सूची जल्द अपडेट की जाएगी।", "Toppers list will be updated soon.").get(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(coaching.toppers, key = { it.id }) { topper ->
                        TopperStudentCard(topper = topper, lang = lang)
                    }
                }
            } else {
                item {
                    InstitutePhotoMatrixBlock(
                        photos = coaching.galleryPhotos,
                        lang = lang,
                        canUpload = canManage,
                        onUploadClick = onUploadPhotoClick,
                        onPhotoTap = onPhotoTap
                    )
                }
            }
        }
    }
}

@Composable
private fun TopperStudentCard(topper: CoachingTopper, lang: AppLanguage) {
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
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
                    Text(
                        text = topper.studentName.get(lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(topper.marks, Color(0xFFFFF8E1), Color(0xFF78350F))
                }
                Text(
                    text = topper.examAndYear.get(lang),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "⭐ ${topper.achievement.get(lang)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AdminInquiryCard(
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(inquiry.type.label.get(lang), typeBg, typeFg)
                    StatusPill(inquiry.status.label.get(lang), stBg, stFg)
                }
                Text(inquiry.id, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }

            Text(inquiry.coachingName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "👤 ${bi("छात्र", "Student").get(lang)}: ${inquiry.studentName}  •  📚 ${inquiry.studentClass}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (inquiry.parentName.isNotBlank()) {
                Text("👨‍👩‍👦 ${bi("अभिभावक", "Parent").get(lang)}: ${inquiry.parentName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("📞 ${inquiry.phone}  •  🕒 ${inquiry.preferredTimeOrBatch.ifBlank { inquiry.date }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (inquiry.notes.isNotBlank()) {
                Text("📝 ${inquiry.notes}", style = MaterialTheme.typography.bodySmall)
            }

            QuickContactButtons(
                callLabel = bi("छात्र/अभिभावक कॉल", "Call Now").get(lang),
                whatsappLabel = "WhatsApp",
                onCall = onCall,
                onWhatsApp = onWhatsApp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onMarkStatus(CoachingInquiryStatus.CONTACTED) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(bi("संपर्क हुआ", "Mark Contacted").get(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onMarkStatus(CoachingInquiryStatus.ADMITTED) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Text(bi("एडमिशन कन्फर्म", "Mark Admitted").get(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoachingInquiryFormSheet(
    coaching: CoachingCenter,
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
    var batchOrTime by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = if (isAdmission) bi("एडमिशन आवेदन फॉर्म 🎓", "Take Admission Form 🎓").get(lang)
                    else bi("कॉल बैक रिक्वेस्ट 📞", "Get a Call Back 📞").get(lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${coaching.name.get(lang)} • ${coaching.ownerName.get(lang)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item {
                OutlinedTextField(value = studentName, onValueChange = { studentName = it; errorMsg = null }, label = { Text(bi("छात्र का पूरा नाम", "Student Full Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            if (isAdmission) {
                item {
                    OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text(bi("पिता / अभिभावक का नाम", "Father / Parent Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentClass, onValueChange = { studentClass = it; errorMsg = null }, label = { Text(bi("कक्षा / कोर्स", "Class / Course").get(lang)) }, placeholder = { Text("10th / Navodaya") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it; errorMsg = null }, label = { Text(bi("मोबाइल नं.", "Mobile").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                OutlinedTextField(
                    value = batchOrTime,
                    onValueChange = { batchOrTime = it },
                    label = {
                        Text(
                            if (isAdmission) bi("पसंदीदा बैच (सुबह / शाम)", "Preferred Batch (Morning / Evening)").get(lang)
                            else bi("कॉल करने का सही समय", "Preferred Call Time").get(lang)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(bi("कोई सवाल या जानकारी (वैकल्पिक)", "Any Question / Notes (Optional)").get(lang)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            if (errorMsg != null) {
                item { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            item {
                Button(
                    onClick = {
                        if (studentName.isBlank() || phone.isBlank() || studentClass.isBlank()) {
                            errorMsg = bi("कृपया छात्र का नाम, कक्षा और मोबाइल नंबर भरें।", "Please fill student name, class and phone.").get(lang)
                        } else {
                            onSubmit(studentName, parentName, studentClass, phone, batchOrTime, notes)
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
private fun AddTopperSheet(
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(bi("नया टॉपर छात्र जोड़ें 🏆", "Add Topper Student 🏆").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFFFF8E1)),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoUri != null) {
                        AsyncImage(model = photoUri, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Filled.AddAPhoto, null, tint = Color(0xFF78350F))
                    }
                }
                Text(
                    text = if (photoUri != null) bi("टॉपर की फ़ोटो चुनी गई ✓", "Topper Photo Selected ✓").get(lang)
                    else bi("टॉपर छात्र की फ़ोटो चुनें", "Pick Topper Student Photo").get(lang),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78350F)
                )
            }
            OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text(bi("छात्र का नाम", "Student Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = marks, onValueChange = { marks = it; errorMsg = null }, label = { Text(bi("अंक (जैसे 470/500)", "Marks (e.g., 94%)").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = exam, onValueChange = { exam = it; errorMsg = null }, label = { Text(bi("परीक्षा व वर्ष", "Exam & Year").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
            }
            OutlinedTextField(value = achievement, onValueChange = { achievement = it }, label = { Text(bi("विशेष उपलब्धि / रैंक", "Achievement / Rank").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    if (name.isBlank() || marks.isBlank() || exam.isBlank()) {
                        errorMsg = bi("कृपया नाम, अंक और परीक्षा भरें।", "Please fill student name, marks & exam.").get(lang)
                    } else {
                        onAdd(photoUri, name, marks, exam, achievement)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(bi("टॉपर सेव करें", "Save Topper").get(lang), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCoachingSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onAdd: (String, String, CoachingCategory, String, String, String, String, String, String, String, String) -> Unit
) {
    val cats = CoachingCategory.entries.filter { it != CoachingCategory.ALL }
    var category by remember { mutableStateOf(CoachingCategory.BOARD_EXAM) }
    var name by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var subjects by remember { mutableStateOf("") }
    var classes by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("") }
    var timing by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var highlights by remember { mutableStateOf("") }
    var managerUserId by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text(bi("नया कोचिंग सेंटर जोड़ें", "Add New Coaching Center").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) }) }
                }
            }
            item { OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text(bi("कोचिंग का नाम", "Coaching Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = owner, onValueChange = { owner = it; errorMsg = null }, label = { Text(bi("मालिक / संचालक", "Owner / Director").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it; errorMsg = null }, label = { Text(bi("मोबाइल नं.", "Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subjects, onValueChange = { subjects = it }, label = { Text(bi("विषय (गणित/विज्ञान)", "Subjects").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = classes, onValueChange = { classes = it }, label = { Text(bi("कक्षाएं (8–12)", "Classes").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fee, onValueChange = { fee = it }, label = { Text(bi("फीस (₹350/माह)", "Fee").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = timing, onValueChange = { timing = it }, label = { Text(bi("बैच समय", "Batch Timing").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(bi("पता / चौक", "Address").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item { OutlinedTextField(value = highlights, onValueChange = { highlights = it }, label = { Text(bi("खासियत (कॉमा से लिखें)", "Highlights (comma-separated)").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item { OutlinedTextField(value = managerUserId, onValueChange = { managerUserId = it }, label = { Text(bi("मालिक की User ID / Email (वैकल्पिक)", "Owner User ID / Email (Optional)").get(lang)) }, placeholder = { Text("CHU-USR-1234 / email@gmail.com") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            if (errorMsg != null) {
                item { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            item {
                Button(
                    onClick = {
                        if (name.isBlank() || owner.isBlank() || phone.isBlank()) {
                            errorMsg = bi("कृपया कोचिंग का नाम, मालिक का नाम और नंबर भरें।", "Please enter coaching name, owner name & phone.").get(lang)
                        } else {
                            onAdd(name, owner, category, subjects, classes, fee, timing, address, phone, highlights, managerUserId)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("कोचिंग सेव करें", "Save Coaching").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }
}
