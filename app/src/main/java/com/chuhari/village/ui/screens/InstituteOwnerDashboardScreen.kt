package com.chuhari.village.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.*
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState
import java.io.File

private val CoachingHighlightPresets = listOf(
    "साप्ताहिक टेस्ट (Weekly Test)",
    "फ्री डेमो क्लास",
    "नोट्स उपलब्ध",
    "डाउट क्लास",
    "CCTV सुरक्षा",
    "स्मार्ट बोर्ड",
    "अलग गर्ल्स बैच",
    "कम फीस"
)

private val SchoolFacilityPresets = listOf(
    "स्मार्ट क्लास",
    "कंप्यूटर लैब",
    "लाइब्रेरी",
    "खेल का मैदान",
    "स्कूल वैन / बस",
    "CCTV कैमरा",
    "RO पानी",
    "विज्ञान लैब"
)

// =========================================================================
// 1. COACHING OWNER MANAGEMENT STUDIO (FULL-SCREEN)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CoachingOwnerStudioScreen(
    coachingId: String,
    uiState: VillageUiState,
    onBack: () -> Unit,
    onUpdateCoachingFull: (
        coachingId: String,
        name: String,
        ownerName: String,
        phone: String,
        timing: String,
        feeRange: String,
        subjects: String,
        address: String,
        category: CoachingCategory,
        classes: String,
        highlightsCsv: String,
        notice: String,
        admissionOpen: Boolean
    ) -> Boolean,
    onToggleAdmissionOpen: (String, Boolean) -> Boolean,
    onUpdateNotice: (String, String) -> Boolean,
    onAddTopper: (String, Uri?, String, String, String, String, String) -> Boolean,
    onDeleteTopper: (String, String) -> Boolean,
    onUploadPhoto: (String, Uri?, String, String) -> Boolean,
    onDeletePhoto: (String, String) -> Boolean,
    onUpdateInquiryStatus: (String, CoachingInquiryStatus) -> Boolean,
    onDeleteInquiry: (String) -> Boolean
) {
    val lang = uiState.language
    val context = LocalContext.current
    val coaching = remember(uiState.coachingCenters, coachingId) {
        uiState.coachingCenters.find { it.id == coachingId }
    }
    val leads = remember(uiState.coachingInquiries, coachingId) {
        uiState.coachingInquiries.filter { it.coachingId == coachingId }
    }

    if (coaching == null) {
        Scaffold(
            topBar = {
                AuroraScreenHeader(
                    title = bi("कोचिंग स्टूडियो", "Coaching Studio").get(lang),
                    onBack = onBack,
                    gradientColors = listOf(AuroraNavy, Color(0xFF0C4A6E), Color(0xFF0369A1))
                )
            }
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text(bi("कोचिंग की जानकारी लोड हो रही है...", "Loading coaching details...").get(lang))
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Overview/Edit, 1=Toppers, 2=Leads, 3=Gallery
    var leadFilter by remember { mutableStateOf<CoachingInquiryStatus?>(null) }

    // Form state synced with coaching ID
    var name by remember(coaching.id) { mutableStateOf(coaching.name.get(lang)) }
    var ownerName by remember(coaching.id) { mutableStateOf(coaching.ownerName.get(lang)) }
    var category by remember(coaching.id) { mutableStateOf(coaching.category) }
    var classes by remember(coaching.id) { mutableStateOf(coaching.classes.get(lang)) }
    var subjects by remember(coaching.id) { mutableStateOf(coaching.subjects.get(lang)) }
    var timing by remember(coaching.id) { mutableStateOf(coaching.timing.get(lang)) }
    var feeRange by remember(coaching.id) { mutableStateOf(coaching.feeRange.get(lang)) }
    var phone by remember(coaching.id) { mutableStateOf(coaching.phone) }
    var address by remember(coaching.id) { mutableStateOf(coaching.address.get(lang)) }
    var noticeText by remember(coaching.id, coaching.notice) { mutableStateOf(coaching.notice) }
    var highlights by remember(coaching.id) { mutableStateOf(coaching.highlights.map { it.get(lang) }.filter { it.isNotBlank() }) }
    var newHighlightInput by remember { mutableStateOf("") }

    var showAddTopperSheet by remember { mutableStateOf(false) }
    var showAddPhotoSheet by remember { mutableStateOf(false) }
    var deletingTopper by remember { mutableStateOf<CoachingTopper?>(null) }
    var deletingPhoto by remember { mutableStateOf<InstitutePhoto?>(null) }
    var deletingLead by remember { mutableStateOf<CoachingInquiry?>(null) }
    var viewerPhotoState by remember { mutableStateOf<Pair<List<InstitutePhoto>, Int>?>(null) }

    val newLeadsCount = leads.count { it.status == CoachingInquiryStatus.NEW }
    val filteredLeads = remember(leads, leadFilter) {
        if (leadFilter == null) leads else leads.filter { it.status == leadFilter }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AuroraScreenHeader(
                title = coaching.name.get(lang),
                subtitle = bi("कोचिंग मैनेजमेंट स्टूडियो", "Coaching Management Studio").get(lang),
                onBack = onBack,
                gradientColors = listOf(AuroraNavy, Color(0xFF0C4A6E), Color(0xFF0369A1)),
                orbAccent = AuroraCyan,
                trailingAction = {
                    AdmissionTogglePill(
                        isOpen = coaching.admissionOpen,
                        lang = lang,
                        onToggle = {
                            val next = !coaching.admissionOpen
                            onToggleAdmissionOpen(coaching.id, next)
                            Toast.makeText(
                                context,
                                if (next) bi("एडमिशन चालू कर दिया गया ✓", "Admissions marked OPEN ✓").get(lang)
                                else bi("एडमिशन बंद कर दिया गया", "Admissions marked CLOSED").get(lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                },
                bottomContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStatPill(
                            value = "$newLeadsCount",
                            label = bi("नए आवेदन", "New Leads").get(lang),
                            accent = if (newLeadsCount > 0) AuroraGold else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "${leads.size}",
                            label = bi("कुल आवेदन", "Total Leads").get(lang),
                            accent = AuroraCyan,
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "${coaching.toppers.size}",
                            label = bi("टॉपर्स", "Toppers").get(lang),
                            accent = Color(0xFFFDE68A),
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "${coaching.galleryPhotos.size}",
                            label = bi("गैलरी फ़ोटो", "Photos").get(lang),
                            accent = Color(0xFFA7F3D0),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    StudioTabBar(
                        selectedTab = selectedTab,
                        tabs = listOf(
                            bi("जानकारी", "Details").get(lang),
                            "${bi("टॉपर्स", "Toppers").get(lang)} (${coaching.toppers.size})",
                            "${bi("आवेदन", "Leads").get(lang)} (${leads.size})",
                            "${bi("गैलरी", "Gallery").get(lang)} (${coaching.galleryPhotos.size})"
                        ),
                        onSelect = { selectedTab = it }
                    )
                }
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                1 -> ExtendedFloatingActionButton(
                    onClick = { showAddTopperSheet = true },
                    icon = { Icon(Icons.Filled.EmojiEvents, null) },
                    text = { Text(bi("टॉपर जोड़ें", "Add Topper").get(lang), fontWeight = FontWeight.Bold) },
                    containerColor = MarigoldSecondary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                )
                3 -> ExtendedFloatingActionButton(
                    onClick = { showAddPhotoSheet = true },
                    icon = { Icon(Icons.Filled.AddAPhoto, null) },
                    text = { Text(bi("फ़ोटो जोड़ें", "Add Photo").get(lang), fontWeight = FontWeight.Bold) },
                    containerColor = Color(0xFF0369A1),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    ) { pad ->
        when (selectedTab) {
            // ================= TAB 0: OVERVIEW, LIVE NOTICE & COMPLETE PROFILE EDITOR =================
            0 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Announcement / Notice Board Card
                item {
                    LiveNoticeEditorCard(
                        title = bi("📢 लाइव नोटिस / नया बैच सूचना", "📢 Live Notice / New Batch Banner").get(lang),
                        hint = bi("उदा: 10वीं बोर्ड का नया बैच 1 अप्रैल से शुरू — 3 दिन डेमो फ्री!", "e.g. New 10th Board batch starts 1 April — 3 days free demo!").get(lang),
                        value = noticeText,
                        onValueChange = { noticeText = it },
                        lang = lang,
                        accentColor = Color(0xFF0369A1),
                        onPublish = {
                            onUpdateNotice(coaching.id, noticeText)
                            Toast.makeText(
                                context,
                                if (noticeText.isBlank()) bi("नोटिस हटाया गया", "Notice cleared").get(lang)
                                else bi("लाइव नोटिस पब्लिश हो गया ✓", "Live notice published ✓").get(lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onClear = {
                            noticeText = ""
                            onUpdateNotice(coaching.id, "")
                            Toast.makeText(context, bi("नोटिस हटा दिया गया", "Notice cleared").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                // Core Profile & Batch Editor Card
                item {
                    StudioSectionCard(
                        title = bi("🎓 कोचिंग की पूरी जानकारी बदलें", "🎓 Edit Complete Coaching Profile").get(lang),
                        icon = Icons.Filled.EditNote,
                        accent = Color(0xFF0369A1)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(bi("कोचिंग का नाम", "Coaching Name").get(lang)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ownerName,
                                onValueChange = { ownerName = it },
                                label = { Text(bi("संचालक / टीचर", "Director / Owner").get(lang)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text(bi("मोबाइल नंबर", "Phone Number").get(lang)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        Text(
                            bi("कोचिंग श्रेणी (Category)", "Coaching Category").get(lang),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CoachingCategory.entries.filter { it != CoachingCategory.ALL }) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat.label.get(lang), style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = classes,
                                onValueChange = { classes = it },
                                label = { Text(bi("कक्षाएं (Classes)", "Classes").get(lang)) },
                                placeholder = { Text("कक्षा 6–12") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = feeRange,
                                onValueChange = { feeRange = it },
                                label = { Text(bi("फीस (Fee)", "Fee Structure").get(lang)) },
                                placeholder = { Text("₹400/माह") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        OutlinedTextField(
                            value = subjects,
                            onValueChange = { subjects = it },
                            label = { Text(bi("पढ़ाए जाने वाले विषय (Subjects)", "Subjects Taught").get(lang)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = timing,
                            onValueChange = { timing = it },
                            label = { Text(bi("बैच का समय (Timing)", "Batch Timing").get(lang)) },
                            placeholder = { Text("सुबह 6:00–9:00, शाम 3:00–6:00") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text(bi("पूरा पता / लोकेशन", "Full Address / Location").get(lang)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                // Interactive Highlights / Facilities Chip Manager
                item {
                    StudioTagManagerCard(
                        title = bi("✨ मुख्य विशेषताएं (Highlights)", "✨ Coaching Highlights").get(lang),
                        subtitle = bi("जो सुविधाएं छात्रों को दिखानी हैं उन्हें जोड़ें या हटाएं", "Add or remove highlight badges shown to students").get(lang),
                        tags = highlights,
                        presets = CoachingHighlightPresets,
                        input = newHighlightInput,
                        onInputChange = { newHighlightInput = it },
                        onAddTag = { tag ->
                            val clean = tag.trim()
                            if (clean.isNotBlank() && highlights.none { it.equals(clean, true) }) {
                                highlights = highlights + clean
                            }
                            newHighlightInput = ""
                        },
                        onRemoveTag = { tag -> highlights = highlights.filterNot { it == tag } },
                        lang = lang,
                        accent = Color(0xFF0369A1)
                    )
                }

                // Master Save CTA
                item {
                    Button(
                        onClick = {
                            onUpdateCoachingFull(
                                coaching.id,
                                name,
                                ownerName,
                                phone,
                                timing,
                                feeRange,
                                subjects,
                                address,
                                category,
                                classes,
                                highlights.joinToString(", "),
                                noticeText,
                                coaching.admissionOpen
                            )
                            Toast.makeText(
                                context,
                                bi("कोचिंग की सभी जानकारी अपडेट हो गई ✓", "All coaching changes saved live ✓").get(lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0369A1)),
                        contentPadding = PaddingValues(vertical = 15.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            bi("सभी बदलाव सेव करें", "Save All Changes").get(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // ================= TAB 1: TOPPERS MANAGER (ADD + REMOVE) =================
            1 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (coaching.toppers.isEmpty()) {
                    item {
                        StudioEmptyStateCard(
                            icon = Icons.Filled.EmojiEvents,
                            title = bi("अभी कोई टॉपर नहीं जुड़ा है", "No Toppers Added Yet").get(lang),
                            subtitle = bi("अपने कोचिंग के मेधावी छात्रों का फ़ोटो, नंबर और रैंक जोड़ें ताकि पूरा गाँव देख सके।", "Add your top-scoring students with photo, marks & rank so villagers can see your results.").get(lang),
                            buttonLabel = bi("+ पहला टॉपर जोड़ें", "+ Add First Topper").get(lang),
                            accent = MarigoldSecondary,
                            onAction = { showAddTopperSheet = true }
                        )
                    }
                } else {
                    items(coaching.toppers, key = { it.id }) { topper ->
                        StudioTopperCard(
                            topper = topper,
                            lang = lang,
                            onDeleteClick = { deletingTopper = topper }
                        )
                    }
                }
            }

            // ================= TAB 2: ADMISSION & CALLBACK LEADS CRM =================
            2 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LeadFilterStrip(
                        leads = leads,
                        selected = leadFilter,
                        onSelect = { leadFilter = it },
                        lang = lang
                    )
                }
                if (filteredLeads.isEmpty()) {
                    item {
                        StudioEmptyStateCard(
                            icon = Icons.Filled.AssignmentInd,
                            title = bi("कोई आवेदन नहीं मिला", "No Leads Found").get(lang),
                            subtitle = bi("जब कोई छात्र एडमिशन या कॉल बैक रिक्वेस्ट करेगा, तो यहाँ तुरंत दिखेगा।", "Student admission & callback requests will appear here in real time.").get(lang),
                            buttonLabel = null,
                            accent = Color(0xFF0369A1),
                            onAction = {}
                        )
                    }
                } else {
                    items(filteredLeads, key = { it.id }) { q ->
                        StudioLeadCard(
                            inquiry = q,
                            instituteName = coaching.name.get(lang),
                            lang = lang,
                            onUpdateStatus = { status ->
                                onUpdateInquiryStatus(q.id, status)
                                Toast.makeText(context, status.label.get(lang), Toast.LENGTH_SHORT).show()
                            },
                            onDelete = { deletingLead = q }
                        )
                    }
                }
            }

            // ================= TAB 3: INSTITUTE PHOTO GALLERY MANAGER =================
            3 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (coaching.galleryPhotos.isEmpty()) {
                    item {
                        StudioEmptyStateCard(
                            icon = Icons.Filled.PhotoLibrary,
                            title = bi("गैलरी में अभी कोई फ़ोटो नहीं", "No Photos in Gallery Yet").get(lang),
                            subtitle = bi("क्लासरूम, बैच, पुरस्कार वितरण और रिजल्ट सेलिब्रेशन की फ़ोटो डालें।", "Upload classroom, batch, award ceremony & campus photos.").get(lang),
                            buttonLabel = bi("+ फ़ोटो जोड़ें", "+ Add Photo").get(lang),
                            accent = Color(0xFF0369A1),
                            onAction = { showAddPhotoSheet = true }
                        )
                    }
                } else {
                    val rows = coaching.galleryPhotos.chunked(2)
                    items(rows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { photo ->
                                val idx = coaching.galleryPhotos.indexOfFirst { it.id == photo.id }.coerceAtLeast(0)
                                StudioGalleryPhotoTile(
                                    photo = photo,
                                    lang = lang,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewerPhotoState = coaching.galleryPhotos to idx },
                                    onDelete = { deletingPhoto = photo }
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // Add Topper Sheet (URL or Gallery)
    if (showAddTopperSheet) {
        StudioAddTopperSheet(
            title = bi("🏆 नया टॉपर छात्र जोड़ें", "🏆 Add Topper Student").get(lang),
            lang = lang,
            onDismiss = { showAddTopperSheet = false },
            onSave = { uri, url, sName, marks, exam, ach ->
                if (onAddTopper(coaching.id, uri, sName, marks, exam, ach, url)) {
                    showAddTopperSheet = false
                    Toast.makeText(context, bi("टॉपर जुड़ गया ✓", "Topper added ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Add Gallery Photo Sheet (URL or Gallery)
    if (showAddPhotoSheet) {
        StudioAddPhotoSheet(
            title = bi("📸 कोचिंग की नई फ़ोटो जोड़ें", "📸 Add Coaching Photo").get(lang),
            lang = lang,
            onDismiss = { showAddPhotoSheet = false },
            onUpload = { uri, url, caption ->
                if (onUploadPhoto(coaching.id, uri, caption, url)) {
                    showAddPhotoSheet = false
                    Toast.makeText(context, bi("फ़ोटो जुड़ गई ✓", "Photo added ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    deletingTopper?.let { top ->
        SuperAdminDeleteConfirmDialog(
            itemName = top.studentName.get(lang),
            lang = lang,
            onDismiss = { deletingTopper = null },
            onConfirm = {
                onDeleteTopper(coaching.id, top.id)
                deletingTopper = null
                Toast.makeText(context, bi("टॉपर हटा दिया गया ✓", "Topper removed ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    deletingPhoto?.let { ph ->
        SuperAdminDeleteConfirmDialog(
            itemName = ph.caption.get(lang).ifBlank { bi("गैलरी फ़ोटो", "Gallery Photo").get(lang) },
            lang = lang,
            onDismiss = { deletingPhoto = null },
            onConfirm = {
                onDeletePhoto(coaching.id, ph.id)
                deletingPhoto = null
                Toast.makeText(context, bi("फ़ोटो हटा दी गई ✓", "Photo deleted ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    deletingLead?.let { lead ->
        SuperAdminDeleteConfirmDialog(
            itemName = "${lead.studentName} (${lead.phone})",
            lang = lang,
            onDismiss = { deletingLead = null },
            onConfirm = {
                onDeleteInquiry(lead.id)
                deletingLead = null
                Toast.makeText(context, bi("आवेदन हटा दिया गया ✓", "Lead removed ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    viewerPhotoState?.let { (photos, idx) ->
        InstituteSecurePhotoViewerDialog(
            photos = photos,
            initialIndex = idx,
            lang = lang,
            onDismiss = { viewerPhotoState = null }
        )
    }
}

// =========================================================================
// 2. SCHOOL OWNER MANAGEMENT STUDIO (FULL-SCREEN)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SchoolOwnerStudioScreen(
    schoolId: String,
    uiState: VillageUiState,
    onBack: () -> Unit,
    onUpdateSchoolFull: (
        schoolId: String,
        name: String,
        principalName: String,
        phone: String,
        feeRange: String,
        address: String,
        category: SchoolCategory,
        medium: String,
        classes: String,
        timing: String,
        facilitiesCsv: String,
        notice: String,
        admissionOpen: Boolean
    ) -> Boolean,
    onToggleAdmissionOpen: (String, Boolean) -> Boolean,
    onUpdateNotice: (String, String) -> Boolean,
    onAddTopper: (String, Uri?, String, String, String, String, String) -> Boolean,
    onDeleteTopper: (String, String) -> Boolean,
    onUploadPhoto: (String, Uri?, String, String) -> Boolean,
    onDeletePhoto: (String, String) -> Boolean,
    onUpdateInquiryStatus: (String, CoachingInquiryStatus) -> Boolean,
    onDeleteInquiry: (String) -> Boolean
) {
    val lang = uiState.language
    val context = LocalContext.current
    val school = remember(uiState.schools, schoolId) {
        uiState.schools.find { it.id == schoolId }
    }
    val leads = remember(uiState.schoolInquiries, schoolId) {
        uiState.schoolInquiries.filter { it.coachingId == schoolId }
    }

    if (school == null) {
        Scaffold(
            topBar = {
                AuroraScreenHeader(
                    title = bi("स्कूल स्टूडियो", "School Studio").get(lang),
                    onBack = onBack,
                    gradientColors = listOf(AuroraNavy, Color(0xFF2E1065), Color(0xFF4C1D95))
                )
            }
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text(bi("स्कूल की जानकारी लोड हो रही है...", "Loading school details...").get(lang))
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Overview/Edit, 1=Toppers, 2=Leads, 3=Gallery
    var leadFilter by remember { mutableStateOf<CoachingInquiryStatus?>(null) }

    var name by remember(school.id) { mutableStateOf(school.name.get(lang)) }
    var principalName by remember(school.id) { mutableStateOf(school.principalName.get(lang)) }
    var category by remember(school.id) { mutableStateOf(school.category) }
    var medium by remember(school.id) { mutableStateOf(school.medium.get(lang)) }
    var classes by remember(school.id) { mutableStateOf(school.classes.get(lang)) }
    var timing by remember(school.id) { mutableStateOf(school.timing.get(lang)) }
    var feeRange by remember(school.id) { mutableStateOf(school.feeRange.get(lang)) }
    var phone by remember(school.id) { mutableStateOf(school.phone) }
    var address by remember(school.id) { mutableStateOf(school.address.get(lang)) }
    var noticeText by remember(school.id, school.notice) { mutableStateOf(school.notice) }
    var facilities by remember(school.id) { mutableStateOf(school.facilities.map { it.get(lang) }.filter { it.isNotBlank() }) }
    var newFacilityInput by remember { mutableStateOf("") }

    var showAddTopperSheet by remember { mutableStateOf(false) }
    var showAddPhotoSheet by remember { mutableStateOf(false) }
    var deletingTopper by remember { mutableStateOf<CoachingTopper?>(null) }
    var deletingPhoto by remember { mutableStateOf<InstitutePhoto?>(null) }
    var deletingLead by remember { mutableStateOf<CoachingInquiry?>(null) }
    var viewerPhotoState by remember { mutableStateOf<Pair<List<InstitutePhoto>, Int>?>(null) }

    val newLeadsCount = leads.count { it.status == CoachingInquiryStatus.NEW }
    val filteredLeads = remember(leads, leadFilter) {
        if (leadFilter == null) leads else leads.filter { it.status == leadFilter }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AuroraScreenHeader(
                title = school.name.get(lang),
                subtitle = bi("स्कूल मैनेजमेंट स्टूडियो", "School Management Studio").get(lang),
                onBack = onBack,
                gradientColors = listOf(AuroraNavy, Color(0xFF2E1065), Color(0xFF4C1D95)),
                orbAccent = Color(0xFFC084FC),
                trailingAction = {
                    AdmissionTogglePill(
                        isOpen = school.admissionOpen,
                        lang = lang,
                        onToggle = {
                            val next = !school.admissionOpen
                            onToggleAdmissionOpen(school.id, next)
                            Toast.makeText(
                                context,
                                if (next) bi("एडमिशन चालू कर दिया गया ✓", "Admissions marked OPEN ✓").get(lang)
                                else bi("एडमिशन बंद कर दिया गया", "Admissions marked CLOSED").get(lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                },
                bottomContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStatPill(
                            value = "$newLeadsCount",
                            label = bi("नए आवेदन", "New Leads").get(lang),
                            accent = if (newLeadsCount > 0) AuroraGold else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "${leads.size}",
                            label = bi("कुल आवेदन", "Total Leads").get(lang),
                            accent = Color(0xFFE9D5FF),
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "${school.toppers.size}",
                            label = bi("टॉपर्स", "Toppers").get(lang),
                            accent = Color(0xFFFDE68A),
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "${school.galleryPhotos.size}",
                            label = bi("गैलरी फ़ोटो", "Photos").get(lang),
                            accent = Color(0xFFA7F3D0),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    StudioTabBar(
                        selectedTab = selectedTab,
                        tabs = listOf(
                            bi("जानकारी", "Details").get(lang),
                            "${bi("टॉपर्स", "Toppers").get(lang)} (${school.toppers.size})",
                            "${bi("आवेदन", "Leads").get(lang)} (${leads.size})",
                            "${bi("गैलरी", "Gallery").get(lang)} (${school.galleryPhotos.size})"
                        ),
                        onSelect = { selectedTab = it }
                    )
                }
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                1 -> ExtendedFloatingActionButton(
                    onClick = { showAddTopperSheet = true },
                    icon = { Icon(Icons.Filled.EmojiEvents, null) },
                    text = { Text(bi("टॉपर जोड़ें", "Add Topper").get(lang), fontWeight = FontWeight.Bold) },
                    containerColor = MarigoldSecondary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                )
                3 -> ExtendedFloatingActionButton(
                    onClick = { showAddPhotoSheet = true },
                    icon = { Icon(Icons.Filled.AddAPhoto, null) },
                    text = { Text(bi("फ़ोटो जोड़ें", "Add Photo").get(lang), fontWeight = FontWeight.Bold) },
                    containerColor = Color(0xFF4C1D95),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    ) { pad ->
        when (selectedTab) {
            // ================= TAB 0: OVERVIEW, LIVE NOTICE & COMPLETE SCHOOL EDITOR =================
            0 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    LiveNoticeEditorCard(
                        title = bi("📢 स्कूल लाइव नोटिस / सूचना", "📢 School Live Notice Board").get(lang),
                        hint = bi("उदा: नए सत्र 2026-27 का नामांकन शुरू, सुबह 8 से 1 बजे तक संपर्क करें!", "e.g. Admissions open for 2026-27 session, visit 8 AM – 1 PM!").get(lang),
                        value = noticeText,
                        onValueChange = { noticeText = it },
                        lang = lang,
                        accentColor = Color(0xFF4C1D95),
                        onPublish = {
                            onUpdateNotice(school.id, noticeText)
                            Toast.makeText(
                                context,
                                if (noticeText.isBlank()) bi("नोटिस हटाया गया", "Notice cleared").get(lang)
                                else bi("स्कूल नोटिस पब्लिश हो गया ✓", "School notice published ✓").get(lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onClear = {
                            noticeText = ""
                            onUpdateNotice(school.id, "")
                            Toast.makeText(context, bi("नोटिस हटा दिया गया", "Notice cleared").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                item {
                    StudioSectionCard(
                        title = bi("🏫 स्कूल की पूरी जानकारी बदलें", "🏫 Edit Complete School Profile").get(lang),
                        icon = Icons.Filled.EditNote,
                        accent = Color(0xFF4C1D95)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(bi("स्कूल का नाम", "School Name").get(lang)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = principalName,
                                onValueChange = { principalName = it },
                                label = { Text(bi("प्रिंसिपल / प्रधानाध्यापक", "Principal Name").get(lang)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text(bi("मोबाइल नंबर", "Phone Number").get(lang)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        Text(
                            bi("स्कूल प्रकार (Category)", "School Type").get(lang),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SchoolCategory.entries.filter { it != SchoolCategory.ALL }) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat.label.get(lang), style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = medium,
                                onValueChange = { medium = it },
                                label = { Text(bi("माध्यम (Medium)", "Medium").get(lang)) },
                                placeholder = { Text("हिंदी / English") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = classes,
                                onValueChange = { classes = it },
                                label = { Text(bi("कक्षाएं (Classes)", "Classes").get(lang)) },
                                placeholder = { Text("नर्सरी से 10वीं") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = timing,
                                onValueChange = { timing = it },
                                label = { Text(bi("स्कूल का समय", "School Timing").get(lang)) },
                                placeholder = { Text("सुबह 8:00 – दोपहर 2:00") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = feeRange,
                                onValueChange = { feeRange = it },
                                label = { Text(bi("फीस जानकारी", "Fee Range").get(lang)) },
                                placeholder = { Text("₹500/माह या निःशुल्क") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text(bi("पूरा पता / लोकेशन", "Full Address").get(lang)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                item {
                    StudioTagManagerCard(
                        title = bi("✨ स्कूल सुविधाएं (Facilities)", "✨ School Facilities").get(lang),
                        subtitle = bi("स्कूल में उपलब्ध सुविधाएं जोड़ें या हटाएं", "Add or remove school facility badges").get(lang),
                        tags = facilities,
                        presets = SchoolFacilityPresets,
                        input = newFacilityInput,
                        onInputChange = { newFacilityInput = it },
                        onAddTag = { tag ->
                            val clean = tag.trim()
                            if (clean.isNotBlank() && facilities.none { it.equals(clean, true) }) {
                                facilities = facilities + clean
                            }
                            newFacilityInput = ""
                        },
                        onRemoveTag = { tag -> facilities = facilities.filterNot { it == tag } },
                        lang = lang,
                        accent = Color(0xFF4C1D95)
                    )
                }

                // Parent Reviews Snapshot Card (if any)
                if (school.reviews.isNotEmpty()) {
                    item {
                        StudioSectionCard(
                            title = "⭐ ${bi("अभिभावकों के रिव्यू", "Parent & Student Reviews").get(lang)} (${String.format("%.1f", school.averageRating)} • ${school.reviews.size})",
                            icon = Icons.Filled.RateReview,
                            accent = Color(0xFFD97706)
                        ) {
                            school.reviews.take(3).forEach { rev ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${rev.reviewerName} (${rev.relation.get(lang)})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Text("⭐ ${rev.rating}/5", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                                        }
                                        Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            onUpdateSchoolFull(
                                school.id,
                                name,
                                principalName,
                                phone,
                                feeRange,
                                address,
                                category,
                                medium,
                                classes,
                                timing,
                                facilities.joinToString(", "),
                                noticeText,
                                school.admissionOpen
                            )
                            Toast.makeText(
                                context,
                                bi("स्कूल की सभी जानकारी अपडेट हो गई ✓", "All school changes saved live ✓").get(lang),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95)),
                        contentPadding = PaddingValues(vertical = 15.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            bi("सभी बदलाव सेव करें", "Save All Changes").get(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // ================= TAB 1: SCHOOL TOPPERS MANAGER =================
            1 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (school.toppers.isEmpty()) {
                    item {
                        StudioEmptyStateCard(
                            icon = Icons.Filled.EmojiEvents,
                            title = bi("अभी कोई टॉपर नहीं जुड़ा है", "No Toppers Added Yet").get(lang),
                            subtitle = bi("अपने स्कूल के टॉपर्स का फ़ोटो, नंबर और उपलब्धि जोड़ें।", "Showcase your school's top students with photo, marks & achievements.").get(lang),
                            buttonLabel = bi("+ पहला टॉपर जोड़ें", "+ Add First Topper").get(lang),
                            accent = MarigoldSecondary,
                            onAction = { showAddTopperSheet = true }
                        )
                    }
                } else {
                    items(school.toppers, key = { it.id }) { topper ->
                        StudioTopperCard(
                            topper = topper,
                            lang = lang,
                            onDeleteClick = { deletingTopper = topper }
                        )
                    }
                }
            }

            // ================= TAB 2: SCHOOL ADMISSION & CALLBACK LEADS CRM =================
            2 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LeadFilterStrip(
                        leads = leads,
                        selected = leadFilter,
                        onSelect = { leadFilter = it },
                        lang = lang
                    )
                }
                if (filteredLeads.isEmpty()) {
                    item {
                        StudioEmptyStateCard(
                            icon = Icons.Filled.AssignmentInd,
                            title = bi("कोई आवेदन नहीं मिला", "No Leads Found").get(lang),
                            subtitle = bi("अभिभावकों या छात्रों द्वारा किए गए एडमिशन व कॉल बैक आवेदन यहाँ दिखेंगे।", "Admission & callback requests from parents will appear here live.").get(lang),
                            buttonLabel = null,
                            accent = Color(0xFF4C1D95),
                            onAction = {}
                        )
                    }
                } else {
                    items(filteredLeads, key = { it.id }) { q ->
                        StudioLeadCard(
                            inquiry = q,
                            instituteName = school.name.get(lang),
                            lang = lang,
                            onUpdateStatus = { status ->
                                onUpdateInquiryStatus(q.id, status)
                                Toast.makeText(context, status.label.get(lang), Toast.LENGTH_SHORT).show()
                            },
                            onDelete = { deletingLead = q }
                        )
                    }
                }
            }

            // ================= TAB 3: SCHOOL PHOTO GALLERY MANAGER =================
            3 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (school.galleryPhotos.isEmpty()) {
                    item {
                        StudioEmptyStateCard(
                            icon = Icons.Filled.PhotoLibrary,
                            title = bi("गैलरी में अभी कोई फ़ोटो नहीं", "No Photos in Gallery Yet").get(lang),
                            subtitle = bi("स्कूल कैंपस, वार्षिक उत्सव, लैब और खेलकूद की फ़ोटो जोड़ें।", "Add school campus, annual day, lab & sports photos.").get(lang),
                            buttonLabel = bi("+ फ़ोटो जोड़ें", "+ Add Photo").get(lang),
                            accent = Color(0xFF4C1D95),
                            onAction = { showAddPhotoSheet = true }
                        )
                    }
                } else {
                    val rows = school.galleryPhotos.chunked(2)
                    items(rows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { photo ->
                                val idx = school.galleryPhotos.indexOfFirst { it.id == photo.id }.coerceAtLeast(0)
                                StudioGalleryPhotoTile(
                                    photo = photo,
                                    lang = lang,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewerPhotoState = school.galleryPhotos to idx },
                                    onDelete = { deletingPhoto = photo }
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showAddTopperSheet) {
        StudioAddTopperSheet(
            title = bi("🏆 नया स्कूल टॉपर जोड़ें", "🏆 Add School Topper").get(lang),
            lang = lang,
            onDismiss = { showAddTopperSheet = false },
            onSave = { uri, url, sName, marks, exam, ach ->
                if (onAddTopper(school.id, uri, sName, marks, exam, ach, url)) {
                    showAddTopperSheet = false
                    Toast.makeText(context, bi("टॉपर जुड़ गया ✓", "Topper added ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showAddPhotoSheet) {
        StudioAddPhotoSheet(
            title = bi("📸 स्कूल की नई फ़ोटो जोड़ें", "📸 Add School Photo").get(lang),
            lang = lang,
            onDismiss = { showAddPhotoSheet = false },
            onUpload = { uri, url, caption ->
                if (onUploadPhoto(school.id, uri, caption, url)) {
                    showAddPhotoSheet = false
                    Toast.makeText(context, bi("फ़ोटो जुड़ गई ✓", "Photo added ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    deletingTopper?.let { top ->
        SuperAdminDeleteConfirmDialog(
            itemName = top.studentName.get(lang),
            lang = lang,
            onDismiss = { deletingTopper = null },
            onConfirm = {
                onDeleteTopper(school.id, top.id)
                deletingTopper = null
                Toast.makeText(context, bi("टॉपर हटा दिया गया ✓", "Topper removed ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    deletingPhoto?.let { ph ->
        SuperAdminDeleteConfirmDialog(
            itemName = ph.caption.get(lang).ifBlank { bi("गैलरी फ़ोटो", "Gallery Photo").get(lang) },
            lang = lang,
            onDismiss = { deletingPhoto = null },
            onConfirm = {
                onDeletePhoto(school.id, ph.id)
                deletingPhoto = null
                Toast.makeText(context, bi("फ़ोटो हटा दी गई ✓", "Photo deleted ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    deletingLead?.let { lead ->
        SuperAdminDeleteConfirmDialog(
            itemName = "${lead.studentName} (${lead.phone})",
            lang = lang,
            onDismiss = { deletingLead = null },
            onConfirm = {
                onDeleteInquiry(lead.id)
                deletingLead = null
                Toast.makeText(context, bi("आवेदन हटा दिया गया ✓", "Lead removed ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    viewerPhotoState?.let { (photos, idx) ->
        InstituteSecurePhotoViewerDialog(
            photos = photos,
            initialIndex = idx,
            lang = lang,
            onDismiss = { viewerPhotoState = null }
        )
    }
}

// =========================================================================
// REUSABLE STUDIO UI COMPONENTS
// =========================================================================

@Composable
private fun AdmissionTogglePill(
    isOpen: Boolean,
    lang: AppLanguage,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = if (isOpen) Color(0xFF10B981) else Color(0xFFEF4444),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Text(
                text = if (isOpen) bi("एडमिशन चालू", "Open").get(lang) else bi("बंद", "Closed").get(lang),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun StudioTabBar(
    selectedTab: Int,
    tabs: List<String>,
    onSelect: (Int) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(tabs.size) { index ->
            val selected = selectedTab == index
            Surface(
                onClick = { onSelect(index) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = if (selected) 1f else 0.22f))
            ) {
                Text(
                    text = tabs[index],
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (selected) AuroraNavy else Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveNoticeEditorCard(
    title: String,
    hint: String,
    value: String,
    onValueChange: (String) -> Unit,
    lang: AppLanguage,
    accentColor: Color,
    onPublish: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFFFBEB),
        border = BorderStroke(1.2.dp, Color(0xFFF59E0B).copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF92400E))
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(hint, style = MaterialTheme.typography.bodySmall) },
                minLines = 2,
                maxLines = 3,
                trailingIcon = {
                    VoiceMicIconButton(
                        language = lang,
                        promptHi = "नोटिस बोलिए...",
                        promptEn = "Speak your notice...",
                        tint = Color(0xFFB45309)
                    ) { spoken ->
                        onValueChange(if (value.isBlank()) spoken else "$value $spoken")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPublish,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Campaign, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(bi("नोटिस पब्लिश करें", "Publish Notice").get(lang), fontWeight = FontWeight.Bold)
                }
                if (value.isNotBlank()) {
                    OutlinedButton(
                        onClick = onClear,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(bi("हटाएं", "Clear").get(lang))
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconCircleBadge(icon, accent.copy(alpha = 0.12f), accent, 36)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioTagManagerCard(
    title: String,
    subtitle: String,
    tags: List<String>,
    presets: List<String>,
    input: String,
    onInputChange: (String) -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    lang: AppLanguage,
    accent: Color
) {
    StudioSectionCard(title = title, icon = Icons.Filled.AutoAwesome, accent = accent) {
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    InputChip(
                        selected = true,
                        onClick = { onRemoveTag(tag) },
                        label = { Text(tag, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) },
                        trailingIcon = { Icon(Icons.Filled.Close, null, modifier = Modifier.size(15.dp)) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = { Text(bi("नई सुविधा लिखें...", "Add custom highlight...").get(lang)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            FilledTonalButton(
                onClick = { onAddTag(input) },
                enabled = input.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
            }
        }

        val remainingPresets = presets.filter { p -> tags.none { it.equals(p, true) } }
        if (remainingPresets.isNotEmpty()) {
            Text(
                bi("जल्दी जोड़ने के लिए टैप करें:", "Quick tap to add:").get(lang),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(remainingPresets) { preset ->
                    AssistChip(
                        onClick = { onAddTag(preset) },
                        label = { Text("+ $preset", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioTopperCard(
    topper: CoachingTopper,
    lang: AppLanguage,
    onDeleteClick: () -> Unit
) {
    val path = topper.photoPath
    val imageModel = remember(path) {
        when {
            path.isNullOrBlank() -> null
            path.startsWith("http://", true) || path.startsWith("https://", true) -> path
            else -> File(path).takeIf { it.exists() }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(topper.accentHex).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = topper.studentName.get(lang),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Filled.EmojiEvents, null, tint = Color(topper.accentHex), modifier = Modifier.size(30.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    topper.studentName.get(lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill("🏆 ${topper.marks}", Color(0xFFFEF3C7), Color(0xFF92400E))
                    if (topper.examAndYear.get(lang).isNotBlank()) {
                        Text(
                            topper.examAndYear.get(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (topper.achievement.get(lang).isNotBlank()) {
                    Text(
                        topper.achievement.get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = VillageGreenDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = EmergencyCrimson)
            }
        }
    }
}

@Composable
private fun LeadFilterStrip(
    leads: List<CoachingInquiry>,
    selected: CoachingInquiryStatus?,
    onSelect: (CoachingInquiryStatus?) -> Unit,
    lang: AppLanguage
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text("${bi("सभी", "All").get(lang)} (${leads.size})") }
            )
        }
        items(CoachingInquiryStatus.entries) { status ->
            val count = leads.count { it.status == status }
            FilterChip(
                selected = selected == status,
                onClick = { onSelect(status) },
                label = { Text("${status.label.get(lang)} ($count)") }
            )
        }
    }
}

@Composable
private fun StudioLeadCard(
    inquiry: CoachingInquiry,
    instituteName: String,
    lang: AppLanguage,
    onUpdateStatus: (CoachingInquiryStatus) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val (statusBg, statusFg) = when (inquiry.status) {
        CoachingInquiryStatus.NEW -> Color(0xFFFEF3C7) to Color(0xFFB45309)
        CoachingInquiryStatus.CONTACTED -> SkyContainer to SkyAccent
        CoachingInquiryStatus.ADMITTED -> VillageGreenContainer to VillageGreenDark
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = if (inquiry.type == CoachingInquiryType.ADMISSION) bi("एडमिशन", "Admission").get(lang) else bi("कॉल बैक", "Callback").get(lang),
                        backgroundColor = if (inquiry.type == CoachingInquiryType.ADMISSION) SkyContainer else TileTravelBg,
                        contentColor = if (inquiry.type == CoachingInquiryType.ADMISSION) SkyAccent else TileTravelFg
                    )
                    StatusPill(inquiry.status.label.get(lang), statusBg, statusFg)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = EmergencyCrimson, modifier = Modifier.size(18.dp))
                }
            }

            Text(
                text = "${inquiry.studentName} • ${inquiry.studentClass}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            if (inquiry.parentName.isNotBlank()) {
                Text(
                    "${bi("अभिभावक", "Parent").get(lang)}: ${inquiry.parentName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "📞 ${inquiry.phone}  •  🗓 ${inquiry.date}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (inquiry.preferredTimeOrBatch.isNotBlank()) {
                Text(
                    "⏰ ${inquiry.preferredTimeOrBatch}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF0369A1)
                )
            }
            if (inquiry.notes.isNotBlank()) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                    Text(
                        inquiry.notes,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }
            }

            // Quick Contact Row: Call + WhatsApp
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { dialPhone(context, inquiry.phone) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Call, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(bi("कॉल करें", "Call").get(lang), fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = {
                        val msg = "नमस्ते ${inquiry.studentName}, $instituteName (चुहड़ी) से संपर्क कर रहे हैं। आपके एडमिशन/कॉल बैक आवेदन के संबंध में बात करनी है।"
                        openWhatsApp(context, inquiry.phone, msg)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFFE7F7EC),
                        contentColor = VillageGreenPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("WhatsApp", fontWeight = FontWeight.Bold)
                }
            }

            // Status Stepper Row
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (inquiry.status != CoachingInquiryStatus.CONTACTED) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(CoachingInquiryStatus.CONTACTED) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 7.dp)
                    ) {
                        Text(bi("संपर्क किया", "Mark Contacted").get(lang), style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (inquiry.status != CoachingInquiryStatus.ADMITTED) {
                    Button(
                        onClick = { onUpdateStatus(CoachingInquiryStatus.ADMITTED) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VillageGreenPrimary),
                        contentPadding = PaddingValues(vertical = 7.dp)
                    ) {
                        Text(bi("एडमिशन कन्फर्म ✓", "Mark Admitted ✓").get(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioGalleryPhotoTile(
    photo: InstitutePhoto,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val path = photo.localImagePath
    val imageModel = remember(path) {
        when {
            path.isNullOrBlank() -> null
            path.startsWith("http://", true) || path.startsWith("https://", true) -> path
            else -> File(path).takeIf { it.exists() }
        }
    }

    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(135.dp)
                    .background(Color(photo.accentHex).copy(alpha = 0.14f))
            ) {
                if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = photo.caption.get(lang),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Filled.Photo,
                        null,
                        tint = Color(photo.accentHex),
                        modifier = Modifier.align(Alignment.Center).size(36.dp)
                    )
                }
                Surface(
                    onClick = onDelete,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete",
                        tint = Color.White,
                        modifier = Modifier.padding(6.dp).size(16.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    photo.caption.get(lang).ifBlank { bi("फ़ोटो", "Photo").get(lang) },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (photo.dateLabel.isNotBlank()) {
                    Text(
                        photo.dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioEmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    buttonLabel: String?,
    accent: Color,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconCircleBadge(icon, accent.copy(alpha = 0.14f), accent, 58)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (buttonLabel != null) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Text(buttonLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioAddTopperSheet(
    title: String,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (photoUri: Uri?, imageUrl: String, studentName: String, marks: String, examAndYear: String, achievement: String) -> Unit
) {
    var studentName by remember { mutableStateOf("") }
    var marks by remember { mutableStateOf("") }
    var examAndYear by remember { mutableStateOf("") }
    var achievement by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedUri = uri
            imageUrl = ""
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MarigoldContainer)
                            .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        contentAlignment = Alignment.Center
                    ) {
                        val previewModel: Any? = when {
                            imageUrl.trim().startsWith("http", true) -> imageUrl.trim()
                            pickedUri != null -> pickedUri
                            else -> null
                        }
                        if (previewModel != null) {
                            AsyncImage(model = previewModel, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Filled.AddAPhoto, null, tint = MarigoldSecondary)
                        }
                    }
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(bi("गैलरी से फ़ोटो चुनें", "Pick Photo from Phone").get(lang))
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it; if (it.isNotBlank()) pickedUri = null },
                    label = { Text(bi("या फ़ोटो लिंक (Image URL — वैकल्पिक)", "Or Photo URL (Optional)").get(lang)) },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text(bi("छात्र / छात्रा का नाम *", "Student Name *").get(lang)) },
                    trailingIcon = {
                        VoiceMicIconButton(language = lang) { studentName = it }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = marks,
                        onValueChange = { marks = it },
                        label = { Text(bi("अंक / % *", "Marks / % *").get(lang)) },
                        placeholder = { Text("476/500 (95.2%)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = examAndYear,
                        onValueChange = { examAndYear = it },
                        label = { Text(bi("परीक्षा व वर्ष *", "Exam & Year *").get(lang)) },
                        placeholder = { Text("10वीं बोर्ड 2026") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = achievement,
                    onValueChange = { achievement = it },
                    label = { Text(bi("रैंक / विशेष उपलब्धि", "Rank / Achievement").get(lang)) },
                    placeholder = { Text("प्रखंड टॉपर / 1st Rank") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                Button(
                    onClick = { onSave(pickedUri, imageUrl, studentName, marks, examAndYear, achievement) },
                    enabled = studentName.isNotBlank() && marks.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MarigoldSecondary),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(bi("टॉपर सेव करें ✓", "Save Topper ✓").get(lang), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioAddPhotoSheet(
    title: String,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onUpload: (photoUri: Uri?, imageUrl: String, caption: String) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedUri = uri
            imageUrl = ""
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)

            val previewModel: Any? = when {
                imageUrl.trim().startsWith("http", true) -> imageUrl.trim()
                pickedUri != null -> pickedUri
                else -> null
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center
            ) {
                if (previewModel != null) {
                    AsyncImage(
                        model = previewModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                        Text(bi("फ़ोन गैलरी से फ़ोटो चुनें", "Tap to pick photo from gallery").get(lang), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it; if (it.isNotBlank()) pickedUri = null },
                label = { Text(bi("या सीधे फ़ोटो लिंक पेस्ट करें (Image URL)", "Or Paste Image URL").get(lang)) },
                placeholder = { Text("https://...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text(bi("फ़ोटो कैप्शन", "Photo Caption").get(lang)) },
                placeholder = { Text(bi("जैसे: स्मार्ट क्लास / वार्षिक उत्सव 2026", "e.g. Smart Class / Annual Day 2026").get(lang)) },
                trailingIcon = { VoiceMicIconButton(language = lang) { caption = it } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Button(
                onClick = { onUpload(pickedUri, imageUrl, caption) },
                enabled = pickedUri != null || imageUrl.trim().startsWith("http", true),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(bi("फ़ोटो अपलोड करें ✓", "Upload Photo ✓").get(lang), fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
