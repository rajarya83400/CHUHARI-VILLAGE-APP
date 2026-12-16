package com.chuhari.village.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.*
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState

private val MukhiyaQuickRemarks = listOf(
    "जांच हेतु पंचायत कर्मी को भेजा गया है।",
    "कार्य शुरू करवा दिया गया है, जल्द पूरा होगा।",
    "समस्या का समाधान कर दिया गया है ✓",
    "अगली ग्राम सभा में इस कार्य को प्राथमिकता दी जाएगी।"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MukhiyaDashboardScreen(
    uiState: VillageUiState,
    onBackToNormalView: () -> Unit,
    onMukhiyaAction: (complaintId: String, status: ComplaintStatus, remark: String) -> Boolean,
    onPostMukhiyaNotice: (title: String, details: String) -> NewsItem,
    onUpdateCoordinatorDetails: (
        coordinatorId: String,
        name: String,
        phone: String,
        address: String,
        officeTiming: String,
        responsibilities: String
    ) -> Boolean
) {
    val lang = uiState.language
    val context = LocalContext.current
    val myCoordinator = uiState.myManagedCoordinators.firstOrNull()
    val displayName = myCoordinator?.name?.get(lang)?.ifBlank { uiState.session?.name.orEmpty() }
        ?: uiState.session?.name.orEmpty().ifBlank { bi("मुखिया जी", "Mukhiya Ji").get(lang) }
    val positionLabel = myCoordinator?.position?.get(lang)?.ifBlank { bi("मुखिया — ग्राम पंचायत चुहड़ी", "Mukhiya — Gram Panchayat Chuhari").get(lang) }
        ?: bi("मुखिया — ग्राम पंचायत चुहड़ी", "Mukhiya — Gram Panchayat Chuhari").get(lang)

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Complaints, 1=Notices, 2=My Office
    var complaintFilter by remember { mutableStateOf<ComplaintStatus?>(null) }
    var actionTargetComplaint by remember { mutableStateOf<Complaint?>(null) }

    // Notice form state
    var noticeTitle by remember { mutableStateOf("") }
    var noticeDetails by remember { mutableStateOf("") }

    // Coordinator office editor state
    var cName by remember(myCoordinator?.id) { mutableStateOf(myCoordinator?.name?.get(lang).orEmpty()) }
    var cPhone by remember(myCoordinator?.id) { mutableStateOf(myCoordinator?.phone.orEmpty()) }
    var cAddress by remember(myCoordinator?.id) { mutableStateOf(myCoordinator?.address?.get(lang).orEmpty()) }
    var cTiming by remember(myCoordinator?.id) { mutableStateOf(myCoordinator?.officeTiming?.get(lang).orEmpty()) }
    var cResp by remember(myCoordinator?.id) { mutableStateOf(myCoordinator?.responsibilities?.get(lang).orEmpty()) }

    val submittedCount = uiState.complaints.count { it.status == ComplaintStatus.SUBMITTED }
    val inProgressCount = uiState.complaints.count { it.status == ComplaintStatus.IN_PROGRESS }
    val resolvedCount = uiState.complaints.count { it.status == ComplaintStatus.RESOLVED }
    val panchayatNotices = remember(uiState.news) {
        uiState.news.filter { it.category == NewsCategory.PANCHAYAT || it.isBreaking }
    }
    val filteredComplaints = remember(uiState.complaints, complaintFilter) {
        if (complaintFilter == null) uiState.complaints else uiState.complaints.filter { it.status == complaintFilter }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AuroraScreenHeader(
                title = displayName,
                subtitle = positionLabel,
                onBack = onBackToNormalView,
                gradientColors = listOf(Color(0xFF062C22), Color(0xFF0B4F3E), Color(0xFF0F766E)),
                orbAccent = AuroraGold,
                trailingAction = {
                    Surface(
                        onClick = onBackToNormalView,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.SwapHoriz, null, tint = Color(0xFFFDE68A), modifier = Modifier.size(16.dp))
                            Text(
                                bi("सामान्य व्यू", "Normal View").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                },
                bottomContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStatPill(
                            value = "$submittedCount",
                            label = bi("नई दर्ज", "Pending").get(lang),
                            accent = if (submittedCount > 0) AuroraGold else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "$inProgressCount",
                            label = bi("प्रगति पर", "Working").get(lang),
                            accent = AuroraCyan,
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "$resolvedCount",
                            label = bi("समाधान", "Resolved").get(lang),
                            accent = Color(0xFFA7F3D0),
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "${panchayatNotices.size}",
                            label = bi("नोटिस", "Notices").get(lang),
                            accent = Color(0xFFFDE68A),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val tabs = buildList {
                        add("${bi("शिकायतें", "Complaints").get(lang)} (${uiState.complaints.size})")
                        add("${bi("नोटिस जारी करें", "Post Notice").get(lang)} (${panchayatNotices.size})")
                        if (myCoordinator != null) add(bi("मेरा कार्यालय", "My Office").get(lang))
                    }
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(tabs.size) { index ->
                            val selected = selectedTab == index
                            Surface(
                                onClick = { selectedTab = index },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = if (selected) 1f else 0.22f))
                            ) {
                                Text(
                                    text = tabs[index],
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) Color(0xFF062C22) else Color.White,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { pad ->
        when (selectedTab) {
            // ================= TAB 0: COMPLAINTS & ACTION DESK =================
            0 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = complaintFilter == null,
                                onClick = { complaintFilter = null },
                                label = { Text("${bi("सभी", "All").get(lang)} (${uiState.complaints.size})") }
                            )
                        }
                        items(ComplaintStatus.entries) { status ->
                            val count = uiState.complaints.count { it.status == status }
                            FilterChip(
                                selected = complaintFilter == status,
                                onClick = { complaintFilter = status },
                                label = { Text("${status.label.get(lang)} ($count)") }
                            )
                        }
                    }
                }

                if (filteredComplaints.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconCircleBadge(Icons.Filled.TaskAlt, VillageGreenContainer, VillageGreenPrimary, 56)
                                Text(
                                    bi("इस श्रेणी में कोई शिकायत नहीं है", "No complaints in this status").get(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    items(filteredComplaints, key = { it.id }) { complaint ->
                        MukhiyaComplaintCard(
                            complaint = complaint,
                            lang = lang,
                            onCallReporter = {
                                if (complaint.reporterPhone.isNotBlank()) {
                                    dialPhone(context, complaint.reporterPhone)
                                } else {
                                    Toast.makeText(context, bi("फ़ोन नंबर उपलब्ध नहीं है", "Phone number not available").get(lang), Toast.LENGTH_SHORT).show()
                                }
                            },
                            onWhatsAppReporter = {
                                if (complaint.reporterPhone.isNotBlank()) {
                                    val msg = "नमस्ते ${complaint.reporterName}, ग्राम पंचायत चुहड़ी (मुखिया कार्यालय) से आपकी शिकायत '${complaint.title}' के संबंध में संपर्क किया जा रहा है।"
                                    openWhatsApp(context, complaint.reporterPhone, msg)
                                }
                            },
                            onTakeAction = { actionTargetComplaint = complaint }
                        )
                    }
                }
            }

            // ================= TAB 1: POST OFFICIAL MUKHIYA NOTICE =================
            1 -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, VillageGreenPrimary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconCircleBadge(Icons.Filled.Campaign, VillageGreenContainer, VillageGreenPrimary, 38)
                                Column {
                                    Text(
                                        bi("📢 नया मुखिया / ग्राम पंचायत नोटिस", "📢 Post Official Panchayat Notice").get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        bi("पब्लिश करते ही पूरे चुहड़ी गाँव के फ़ोन पर सूचना दिखेगी", "Shown live to all Chuhari villagers immediately").get(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = noticeTitle,
                                onValueChange = { noticeTitle = it },
                                label = { Text(bi("नोटिस का शीर्षक *", "Notice Title *").get(lang)) },
                                placeholder = { Text(bi("जैसे: कल सुबह 10 बजे पंचायत भवन में ग्राम सभा", "e.g. Gram Sabha tomorrow at 10 AM").get(lang)) },
                                trailingIcon = { VoiceMicIconButton(language = lang) { noticeTitle = it } },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = noticeDetails,
                                onValueChange = { noticeDetails = it },
                                label = { Text(bi("पूरी सूचना लिखें *", "Full Notice Details *").get(lang)) },
                                trailingIcon = {
                                    VoiceMicIconButton(language = lang) { spoken ->
                                        noticeDetails = if (noticeDetails.isBlank()) spoken else "$noticeDetails $spoken"
                                    }
                                },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = {
                                    onPostMukhiyaNotice(noticeTitle, noticeDetails)
                                    noticeTitle = ""
                                    noticeDetails = ""
                                    Toast.makeText(
                                        context,
                                        bi("मुखिया नोटिस जारी हो गया ✓", "Official Mukhiya notice published ✓").get(lang),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                enabled = noticeTitle.isNotBlank() && noticeDetails.isNotBlank(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VillageGreenPrimary),
                                contentPadding = PaddingValues(vertical = 14.dp)
                            ) {
                                Icon(Icons.Filled.Send, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(bi("नोटिस पब्लिश करें", "Publish Notice").get(lang), fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                if (panchayatNotices.isNotEmpty()) {
                    item {
                        SectionHeader(title = bi("हाल के ग्राम पंचायत नोटिस", "Recent Panchayat Notices").get(lang))
                    }
                    items(panchayatNotices, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(bi("📢 पंचायत नोटिस", "📢 Panchayat Notice").get(lang), MarigoldContainer, Color(0xFF7C2D12))
                                    Text(item.dateLabel.get(lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(item.title.get(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(item.fullBody.get(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // ================= TAB 2: MY COORDINATOR OFFICE PROFILE =================
            2 -> if (myCoordinator != null) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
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
                                Text(
                                    bi("🏛️ प्रतिनिधि कार्यालय विवरण अपडेट करें", "🏛️ Update Representative Office Details").get(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                OutlinedTextField(value = cName, onValueChange = { cName = it }, label = { Text(bi("पूरा नाम", "Full Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                                OutlinedTextField(value = cPhone, onValueChange = { cPhone = it }, label = { Text(bi("संपर्क नंबर", "Contact Phone").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                                OutlinedTextField(value = cTiming, onValueChange = { cTiming = it }, label = { Text(bi("मिलने का समय (Office Timing)", "Office Timing").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                                OutlinedTextField(value = cAddress, onValueChange = { cAddress = it }, label = { Text(bi("कार्यालय / पता", "Office / Address").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                                OutlinedTextField(value = cResp, onValueChange = { cResp = it }, label = { Text(bi("जिम्मेदारियाँ / कार्य", "Responsibilities").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                                Button(
                                    onClick = {
                                        onUpdateCoordinatorDetails(myCoordinator.id, cName, cPhone, cAddress, cTiming, cResp)
                                        Toast.makeText(context, bi("कार्यालय जानकारी अपडेट हो गई ✓", "Office details updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = VillageGreenPrimary),
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Mukhiya Action Sheet on Selected Complaint
    actionTargetComplaint?.let { target ->
        var chosenStatus by remember(target.id) { mutableStateOf(target.status) }
        var remark by remember(target.id) { mutableStateOf(target.officialRemark?.get(lang).orEmpty()) }

        ModalBottomSheet(onDismissRequest = { actionTargetComplaint = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    bi("🏛️ शिकायत पर कार्रवाई करें", "🏛️ Take Action on Complaint").get(lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "${target.title} (${target.wardLocation})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ComplaintStatus.entries.forEach { st ->
                        FilterChip(
                            selected = chosenStatus == st,
                            onClick = { chosenStatus = st },
                            label = { Text(st.label.get(lang), style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = remark,
                    onValueChange = { remark = it },
                    label = { Text(bi("मुखिया टिप्पणी / आदेश", "Official Mukhiya Remark").get(lang)) },
                    trailingIcon = {
                        VoiceMicIconButton(language = lang) { spoken ->
                            remark = if (remark.isBlank()) spoken else "$remark $spoken"
                        }
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MukhiyaQuickRemarks) { quick ->
                        AssistChip(
                            onClick = { remark = quick },
                            label = { Text(quick, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }

                Button(
                    onClick = {
                        onMukhiyaAction(target.id, chosenStatus, remark)
                        actionTargetComplaint = null
                        Toast.makeText(
                            context,
                            bi("शिकायत अपडेट हो गई ✓", "Complaint updated ✓").get(lang),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VillageGreenPrimary),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(bi("कार्रवाई सेव करें ✓", "Save Official Action ✓").get(lang), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun MukhiyaComplaintCard(
    complaint: Complaint,
    lang: AppLanguage,
    onCallReporter: () -> Unit,
    onWhatsAppReporter: () -> Unit,
    onTakeAction: () -> Unit
) {
    val (stBg, stFg) = when (complaint.status) {
        ComplaintStatus.SUBMITTED -> Color(0xFFFEF3C7) to Color(0xFFB45309)
        ComplaintStatus.IN_PROGRESS -> SkyContainer to SkyAccent
        ComplaintStatus.RESOLVED -> VillageGreenContainer to VillageGreenDark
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(complaint.category.label.get(lang), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                    StatusPill(complaint.status.label.get(lang), stBg, stFg)
                }
                Text("👍 ${complaint.upvotes}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }

            Text(complaint.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(complaint.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "📍 ${complaint.wardLocation}  •  👤 ${complaint.reporterName}  •  🗓 ${complaint.date}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            complaint.officialRemark?.get(lang)?.takeIf { it.isNotBlank() }?.let { rem ->
                Surface(shape = RoundedCornerShape(10.dp), color = VillageGreenContainer.copy(alpha = 0.6f)) {
                    Text(
                        "🏛️ $rem",
                        style = MaterialTheme.typography.labelMedium,
                        color = VillageGreenDark,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (complaint.reporterPhone.isNotBlank()) {
                    OutlinedIconButton(onClick = onCallReporter, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Filled.Call, contentDescription = "Call", modifier = Modifier.size(18.dp))
                    }
                    FilledTonalIconButton(
                        onClick = onWhatsAppReporter,
                        modifier = Modifier.size(42.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xFFE7F7EC),
                            contentColor = VillageGreenPrimary
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "WhatsApp", modifier = Modifier.size(18.dp))
                    }
                }
                Button(
                    onClick = onTakeAction,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VillageGreenPrimary),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Gavel, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(bi("कार्रवाई / स्टेटस बदलें", "Take Action / Update Status").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
