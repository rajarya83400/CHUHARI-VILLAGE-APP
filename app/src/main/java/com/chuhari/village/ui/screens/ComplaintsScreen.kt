package com.chuhari.village.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.AuroraScreenHeader
import com.chuhari.village.ui.components.GlassStatPill
import com.chuhari.village.ui.components.StatusPill
import com.chuhari.village.ui.components.SuperAdminDeleteConfirmDialog
import com.chuhari.village.ui.components.VoiceMicIconButton
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplaintsScreen(
    uiState: VillageUiState,
    onSubmitComplaint: (String, String, ComplaintCategory, String, String, String) -> Complaint,
    onToggleUpvote: (String) -> Unit,
    onMukhiyaAction: (String, ComplaintStatus, String) -> Boolean = { _, _, _ -> false },
    onDeleteComplaint: (String) -> Boolean = { false },
    onRequireLogin: (BiText) -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val lang = uiState.language
    val canManage = uiState.canManageComplaints
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN
    var selectedCategory by remember { mutableStateOf(ComplaintCategory.ALL) }
    var showNewComplaintSheet by remember { mutableStateOf(false) }
    var justCreated by remember { mutableStateOf<Complaint?>(null) }
    var actionComplaint by remember { mutableStateOf<Complaint?>(null) }
    var deletingComplaint by remember { mutableStateOf<Complaint?>(null) }

    val filtered = remember(uiState.complaints, selectedCategory) {
        if (selectedCategory == ComplaintCategory.ALL) uiState.complaints
        else uiState.complaints.filter { it.category == selectedCategory }
    }

    val resolvedCount = uiState.complaints.count { it.status == ComplaintStatus.RESOLVED }
    val inProgressCount = uiState.complaints.count { it.status == ComplaintStatus.IN_PROGRESS }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (uiState.isGuest) {
                        onRequireLogin(bi("नई शिकायत दर्ज करने", "filing a complaint"))
                    } else {
                        showNewComplaintSheet = true
                    }
                },
                containerColor = MarigoldSecondary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.AddComment, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = bi("नई शिकायत दर्ज करें", "File Complaint").get(lang),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            // Premium Curved Aurora Hero Header with Frosted Glass Complaint Counters
            AuroraScreenHeader(
                title = if (canManage) bi("मुखिया शिकायत एक्शन डेस्क", "Mukhiya Complaint Desk").get(lang)
                else bi("पंचायत शिकायत व समाधान", "Panchayat Complaint Box").get(lang),
                subtitle = bi("सड़क, पानी, बिजली या गाँव की कोई भी समस्या दर्ज करें", "Report & track village civic issues transparently").get(lang),
                onBack = onBack,
                badgeText = if (canManage) bi("एक्शन अधिकार ✓", "Action Access ✓").get(lang) else null,
                gradientColors = listOf(AuroraNavy, Color(0xFF2B1D3B), Color(0xFF7C2D12)),
                orbAccent = AuroraGold,
                bottomContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStatPill(
                            value = uiState.complaints.size.toString(),
                            label = bi("कुल शिकायत", "Total").get(lang),
                            accent = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = inProgressCount.toString(),
                            label = bi("प्रगति पर", "In Progress").get(lang),
                            accent = Color(0xFFFDE68A),
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = resolvedCount.toString(),
                            label = bi("समाधान हुआ", "Resolved").get(lang),
                            accent = Color(0xFF6EE7B7),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ComplaintCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label.get(lang)) },
                                shape = RoundedCornerShape(50)
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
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
                                Icon(Icons.Filled.Campaign, null, tint = TileComplaintFg, modifier = Modifier.size(40.dp))
                                Text(
                                    text = bi("अभी कोई शिकायत दर्ज नहीं है", "No complaints filed yet").get(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = bi("नीचे बटन दबाकर गाँव की कोई भी समस्या दर्ज करें — मुखिया जी सीधे एक्शन लेंगे।", "Tap the button below to file an issue — Mukhiya Ji can act directly.").get(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(filtered, key = { it.id }) { complaint ->
                    ComplaintCard(
                        complaint = complaint,
                        lang = lang,
                        canTakeAction = canManage,
                        canDelete = isSuperAdmin,
                        onUpvote = { onToggleUpvote(complaint.id) },
                        onTakeAction = { actionComplaint = complaint },
                        onDeleteClick = { deletingComplaint = complaint }
                    )
                }
            }
        }
    }

    deletingComplaint?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = target.title,
            lang = lang,
            onDismiss = { deletingComplaint = null },
            onConfirm = {
                onDeleteComplaint(target.id)
                deletingComplaint = null
            }
        )
    }

    actionComplaint?.let { target ->
        MukhiyaActionSheet(
            complaint = target,
            lang = lang,
            onDismiss = { actionComplaint = null },
            onSave = { newStatus, remark ->
                if (onMukhiyaAction(target.id, newStatus, remark)) {
                    actionComplaint = null
                }
            }
        )
    }

    if (showNewComplaintSheet) {
        NewComplaintSheet(
            lang = lang,
            onDismiss = { showNewComplaintSheet = false },
            onSubmit = { title, desc, cat, ward, name, phone ->
                val created = onSubmitComplaint(title, desc, cat, ward, name, phone)
                showNewComplaintSheet = false
                justCreated = created
            }
        )
    }

    justCreated?.let { c ->
        AlertDialog(
            onDismissRequest = { justCreated = null },
            icon = { Icon(Icons.Filled.CheckCircle, null, tint = VillageGreenPrimary, modifier = Modifier.size(42.dp)) },
            title = { Text(bi("शिकायत दर्ज हो गई!", "Complaint Registered!").get(lang), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${bi("ट्रैकिंग आईडी", "Tracking ID").get(lang)}: ${c.id}", fontWeight = FontWeight.Bold)
                    Text(c.title)
                    Text(
                        text = bi("आप इस स्क्रीन पर अपनी शिकायत का लाइव स्टेटस देख सकते हैं।", "You can track live progress right here on this screen.").get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { justCreated = null }) {
                    Text(bi("ठीक है", "OK").get(lang))
                }
            }
        )
    }
}

@Composable
private fun StatMiniCard(count: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.16f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f))
        }
    }
}

@Composable
private fun ComplaintCard(
    complaint: Complaint,
    lang: AppLanguage,
    canTakeAction: Boolean,
    canDelete: Boolean = false,
    onUpvote: () -> Unit,
    onTakeAction: () -> Unit,
    onDeleteClick: () -> Unit = {}
) {
    val (statusBg, statusFg) = when (complaint.status) {
        ComplaintStatus.SUBMITTED -> MarigoldContainer to Color(0xFF6B3200)
        ComplaintStatus.IN_PROGRESS -> SkyContainer to Color(0xFF0A376E)
        ComplaintStatus.RESOLVED -> VillageGreenContainer to VillageGreenDark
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = complaint.id,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatusPill(
                        text = complaint.category.label.get(lang),
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(complaint.status.label.get(lang), statusBg, statusFg)
                    if (canDelete) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Complaint", tint = EmergencyCrimson, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }

            Text(
                text = complaint.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = complaint.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 3-Step Visual Progress Tracker
            ComplaintProgressBar(currentStep = complaint.status.stepIndex, lang = lang)

            if (complaint.officialRemark != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${bi("पंचायत अपडेट", "Panchayat Update").get(lang)}: ${complaint.officialRemark.get(lang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📍 ${complaint.wardLocation}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "👤 ${complaint.reporterName} • ${complaint.date}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = onUpvote,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (complaint.isUpvoted) VillageGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (complaint.isUpvoted) VillageGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (complaint.isUpvoted) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${bi("समर्थन", "Support").get(lang)} (${complaint.upvotes})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (canTakeAction) {
                Button(
                    onClick = onTakeAction,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VillageGreenDark)
                ) {
                    Icon(Icons.Filled.Gavel, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = bi("मुखिया एक्शन लें / स्टेटस बदलें", "Mukhiya Action / Update Status").get(lang),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MukhiyaActionSheet(
    complaint: Complaint,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (ComplaintStatus, String) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(complaint.status) }
    var remark by remember { mutableStateOf(complaint.officialRemark?.get(lang) ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = bi("मुखिया एक्शन पैनल (${complaint.id})", "Mukhiya Action Panel (${complaint.id})").get(lang),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = complaint.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "📍 ${complaint.wardLocation}  •  👤 ${complaint.reporterName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = bi("शिकायत की स्थिति चुनें:", "Update Complaint Status:").get(lang),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ComplaintStatus.entries.forEach { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = st },
                        label = {
                            Text(
                                text = st.label.get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = remark,
                onValueChange = { remark = it },
                label = { Text(bi("मुखिया जी का आधिकारिक आदेश / जवाब", "Official Mukhiya Remark / Order").get(lang)) },
                placeholder = { Text(bi("जैसे: मिस्त्री भेज दिया गया है, कल तक काम पूरा होगा।", "e.g., Team assigned, work will complete by tomorrow.").get(lang)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Button(
                onClick = { onSave(selectedStatus, remark) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, null)
                Spacer(Modifier.width(8.dp))
                Text(bi("एक्शन अपडेट करें", "Save Action Update").get(lang), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ComplaintProgressBar(currentStep: Int, lang: AppLanguage) {
    val labels = listOf(
        ComplaintStatus.SUBMITTED.label.get(lang),
        ComplaintStatus.IN_PROGRESS.label.get(lang),
        ComplaintStatus.RESOLVED.label.get(lang)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            val reached = index <= currentStep
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (reached) VillageGreenPrimary else MaterialTheme.colorScheme.outlineVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (reached) {
                        Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) VillageGreenPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal
                )
            }
            if (index < labels.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(0.6f)
                        .height(2.5.dp)
                        .offset(y = (-8).dp)
                        .background(if (index < currentStep) VillageGreenPrimary else MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewComplaintSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSubmit: (String, String, ComplaintCategory, String, String, String) -> Unit
) {
    val selectableCategories = ComplaintCategory.entries.filter { it != ComplaintCategory.ALL }
    var category by remember { mutableStateOf(ComplaintCategory.ROAD) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var ward by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = bi("नई शिकायत दर्ज करें", "File a New Complaint").get(lang),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selectableCategories) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label.get(lang)) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorMsg = null },
                label = { Text(bi("समस्या का शीर्षक (🎙️ बोल कर लिखें)", "Issue Title (🎙️ Speak)").get(lang)) },
                placeholder = { Text(bi("जैसे: हैंडपंप खराब है / नाली जाम है", "e.g., Handpump broken / Road damaged").get(lang)) },
                trailingIcon = {
                    VoiceMicIconButton(
                        language = lang,
                        promptHi = "समस्या का शीर्षक बोलिए...",
                        promptEn = "Speak issue title...",
                        onResult = { spoken ->
                            title = if (title.isBlank()) spoken else "$title $spoken"
                            errorMsg = null
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorMsg = null },
                label = { Text(bi("पूरी जानकारी लिखें (🎙️ बोल कर लिखें)", "Describe Problem (🎙️ Speak)").get(lang)) },
                trailingIcon = {
                    VoiceMicIconButton(
                        language = lang,
                        promptHi = "अपनी शिकायत पूरी तरह बोलिए...",
                        promptEn = "Describe your complaint...",
                        onResult = { spoken ->
                            description = if (description.isBlank()) spoken else "$description $spoken"
                            errorMsg = null
                        }
                    )
                },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = ward,
                onValueChange = { ward = it; errorMsg = null },
                label = { Text(bi("वार्ड / टोला / स्थान", "Ward / Tola / Location").get(lang)) },
                placeholder = { Text(bi("जैसे: वार्ड नं. 3, मंदिर के पास", "e.g., Ward 3, Near Mandir").get(lang)) },
                trailingIcon = {
                    VoiceMicIconButton(
                        language = lang,
                        promptHi = "वार्ड या टोला का नाम बोलिए...",
                        promptEn = "Speak ward or location...",
                        onResult = { spoken ->
                            ward = spoken
                            errorMsg = null
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(bi("आपका नाम", "Your Name").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(bi("मोबाइल नं.", "Mobile").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (title.isBlank() || description.isBlank() || ward.isBlank() || name.isBlank()) {
                        errorMsg = bi("कृपया शीर्षक, विवरण, स्थान और अपना नाम भरें।", "Please fill title, description, location and your name.").get(lang)
                    } else {
                        onSubmit(title, description, category, ward, name, phone)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(bi("शिकायत सबमिट करें", "Submit Complaint").get(lang), fontWeight = FontWeight.Bold)
            }
        }
    }
}
