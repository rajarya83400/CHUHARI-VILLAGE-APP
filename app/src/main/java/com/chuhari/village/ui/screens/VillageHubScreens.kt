package com.chuhari.village.ui.screens

import android.widget.Toast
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.*
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState

// ==================== 1. EMERGENCY HELPLINES SCREEN ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onAddVillageDoctor: (String, String, String, String, String, String, Boolean) -> Boolean = { _, _, _, _, _, _, _ -> false },
    onUpdateVillageDoctor: (String, String, String, String, String, String, String, Boolean) -> Boolean = { _, _, _, _, _, _, _, _ -> false },
    onDeleteVillageDoctor: (String) -> Boolean = { false },
    onAddEmergencyContact: (String, String, String, Boolean) -> Boolean = { _, _, _, _ -> false },
    onUpdateEmergencyContact: (String, String, String, String, Boolean) -> Boolean = { _, _, _, _, _ -> false },
    onDeleteEmergencyContact: (String) -> Boolean = { false }
) {
    val lang = uiState.language
    val context = LocalContext.current
    val canManage = uiState.isAdminRole || uiState.canAddStore
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN
    var showAddHelplineSheet by remember { mutableStateOf(false) }
    var showAddDoctorSheet by remember { mutableStateOf(false) }
    var editingDoctor by remember { mutableStateOf<VillageDoctor?>(null) }
    var editingContact by remember { mutableStateOf<EmergencyContact?>(null) }
    var deletingContact by remember { mutableStateOf<EmergencyContact?>(null) }
    var deletingDoctor by remember { mutableStateOf<VillageDoctor?>(null) }

    Scaffold(
        topBar = {
            AuroraScreenHeader(
                title = bi("डॉक्टर व आपातकालीन सेवा", "Doctors & Emergency SOS").get(lang),
                subtitle = bi("गाँव के डॉक्टर, मेडिकल स्टोर व 24×7 हेल्पलाइन", "Village doctors, clinics & 24×7 emergency helplines").get(lang),
                onBack = onBack,
                badgeText = "SOS 24×7",
                gradientColors = listOf(Color(0xFF1F0911), Color(0xFF7F1D1D), Color(0xFFB91C1C)),
                orbAccent = Color(0xFFFCA5A5),
                bottomContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStatPill(
                            value = uiState.villageDoctors.size.toString(),
                            label = bi("गाँव के डॉक्टर", "Village Doctors").get(lang),
                            accent = Color(0xFF6EE7B7),
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = uiState.emergencyContacts.size.toString(),
                            label = bi("हेल्पलाइन नंबर", "Helplines").get(lang),
                            accent = Color(0xFFFDE68A),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = { showAddDoctorSheet = true },
                    containerColor = Color(0xFF0F766E),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.MedicalServices, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("डॉक्टर जोड़ें", "Add Doctor").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ==================== SECTION 1: VILLAGE DOCTORS & CLINICS (ABOVE HELPLINES!) ====================
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bi("🩺 गाँव के डॉक्टर व क्लिनिक", "🩺 Village Doctors & Clinics").get(lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = bi("चुहड़ी के डॉक्टर, मेडिकल दुकान व सीधा 1-टैप कॉल", "Local doctors, clinics & medical stores in Chuhari").get(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canManage) {
                        FilledTonalButton(
                            onClick = { showAddDoctorSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFFCCFBF1),
                                contentColor = Color(0xFF0F766E)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(bi("जोड़ें", "Add").get(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (uiState.villageDoctors.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFF0FDFA),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF99F6E4))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFCCFBF1)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.MedicalServices, null, tint = Color(0xFF0F766E), modifier = Modifier.size(26.dp))
                            }
                            Text(
                                text = bi("अभी कोई डॉक्टर नहीं जोड़ा गया है", "No village doctors added yet").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF134E4A)
                            )
                            Text(
                                text = bi(
                                    "गाँव के डॉक्टर, क्लिनिक व मेडिकल स्टोर की जानकारी जल्द यहाँ दिखाई देगी।",
                                    "Village doctors, clinics & medical stores will appear here."
                                ).get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF0F766E)
                            )
                        }
                    }
                }
            } else {
                items(uiState.villageDoctors, key = { it.id }) { doc ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF0F766E).copy(alpha = 0.24f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(
                                            androidx.compose.ui.graphics.Brush.linearGradient(
                                                listOf(Color(0xFF0F766E), Color(0xFF14B8A6))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MedicalServices,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = doc.name.get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            text = doc.specialization.get(lang),
                                            backgroundColor = Color(0xFFCCFBF1),
                                            contentColor = Color(0xFF0F766E)
                                        )
                                        if (doc.isAvailable24x7) {
                                            StatusPill(
                                                text = "24×7",
                                                backgroundColor = Color(0xFFDCFCE7),
                                                contentColor = Color(0xFF15803D)
                                            )
                                        }
                                    }
                                }
                                // Both Admin & Super Admin can edit or remove a doctor!
                                if (canManage) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { editingDoctor = doc },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Edit,
                                                contentDescription = "Edit Doctor",
                                                tint = Color(0xFF0F766E),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { deletingDoctor = doc },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Remove Doctor",
                                                tint = EmergencyCrimson,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Highlighted Clinic / Medical Shop Details Box
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF0FDFA),
                                border = androidx.compose.foundation.BorderStroke(0.9.dp, Color(0xFF99F6E4))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "🏥 ${doc.clinicOrShopName.get(lang)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF134E4A)
                                    )
                                    Text(
                                        text = "📍 ${doc.address.get(lang)}  •  🕒 ${doc.timing.get(lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF0F766E)
                                    )
                                    Text(
                                        text = "📞 ${doc.phone}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }

                            QuickContactButtons(
                                callLabel = bi("डॉक्टर को कॉल करें", "Call Doctor").get(lang),
                                whatsappLabel = "WhatsApp",
                                onCall = { dialPhone(context, doc.phone) },
                                onWhatsApp = {
                                    openWhatsApp(
                                        context,
                                        doc.phone,
                                        "नमस्ते ${doc.name.hi}, मैंने चुहड़ी गाँव ऐप से आपका नंबर लिया है। मुझे इलाज / परामर्श के बारे में बात करनी है।"
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // ==================== SECTION 2: EMERGENCY HELPLINES (1-TAP CALL) ====================
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi("🚨 आपातकालीन हेल्पलाइन (1-टैप कॉल)", "🚨 Emergency Helplines (1-Tap Call)").get(lang),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmergencyCrimson,
                        modifier = Modifier.weight(1f)
                    )
                    if (canManage) {
                        FilledTonalButton(
                            onClick = { showAddHelplineSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = EmergencyContainer,
                                contentColor = EmergencyCrimson
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(bi("हेल्पलाइन", "Helpline").get(lang), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (uiState.emergencyContacts.isEmpty()) {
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
                            Icon(Icons.Filled.LocalHospital, null, tint = EmergencyCrimson, modifier = Modifier.size(40.dp))
                            Text(
                                text = bi("अभी कोई हेल्पलाइन नंबर जोड़ा नहीं गया है", "No helpline numbers added yet").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi("गाँव के ज़रूरी आपातकालीन नंबर यहाँ दिखाई देंगे।", "Village emergency helpline numbers will appear here.").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(uiState.emergencyContacts, key = { it.id }) { contact ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (contact.isUrgent) EmergencyContainer else MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (contact.isUrgent) EmergencyCrimson.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
                    )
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
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (contact.isUrgent) EmergencyCrimson else VillageGreenPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Call, null, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.title.get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (contact.isUrgent) EmergencyCrimson else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = contact.subtitle.get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { dialPhone(context, contact.phone) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (contact.isUrgent) EmergencyCrimson else VillageGreenPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(if (contact.phone.length <= 4) contact.phone else bi("कॉल", "Call").get(lang), fontWeight = FontWeight.Bold)
                        }
                        if (canManage) {
                            IconButton(
                                onClick = { editingContact = contact },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Helpline", tint = VillageGreenPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (isSuperAdmin) {
                            IconButton(
                                onClick = { deletingContact = contact },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Helpline", tint = EmergencyCrimson, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    editingDoctor?.let { doc ->
        var dName by remember(doc.id) { mutableStateOf(doc.name.get(lang)) }
        var dClinic by remember(doc.id) { mutableStateOf(doc.clinicOrShopName.get(lang)) }
        var dSpec by remember(doc.id) { mutableStateOf(doc.specialization.get(lang)) }
        var dPhone by remember(doc.id) { mutableStateOf(doc.phone) }
        var dAddr by remember(doc.id) { mutableStateOf(doc.address.get(lang)) }
        var dTiming by remember(doc.id) { mutableStateOf(doc.timing.get(lang)) }
        var d24x7 by remember(doc.id) { mutableStateOf(doc.isAvailable24x7) }

        ModalBottomSheet(onDismissRequest = { editingDoctor = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(bi("✏️ डॉक्टर की जानकारी एडिट करें", "✏️ Edit Village Doctor").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = dName, onValueChange = { dName = it }, label = { Text(bi("डॉक्टर का नाम", "Doctor Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = dClinic, onValueChange = { dClinic = it }, label = { Text(bi("दुकान / क्लिनिक का नाम", "Clinic / Medical Shop").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dSpec, onValueChange = { dSpec = it }, label = { Text(bi("विशेषज्ञता", "Specialization").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = dPhone, onValueChange = { dPhone = it }, label = { Text(bi("मोबाइल नं.", "Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dAddr, onValueChange = { dAddr = it }, label = { Text(bi("पता / चौक", "Address").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = dTiming, onValueChange = { dTiming = it }, label = { Text(bi("समय", "Timing").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(bi("24×7 आपातकालीन उपलब्ध?", "Available 24×7?").get(lang), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = d24x7, onCheckedChange = { d24x7 = it })
                }
                Button(
                    onClick = {
                        if (onUpdateVillageDoctor(doc.id, dName, dClinic, dSpec, dPhone, dAddr, dTiming, d24x7)) {
                            editingDoctor = null
                            Toast.makeText(context, bi("डॉक्टर जानकारी अपडेट हो गई ✓", "Doctor updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = dName.isNotBlank() && dPhone.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }

    editingContact?.let { c ->
        var cTitle by remember(c.id) { mutableStateOf(c.title.get(lang)) }
        var cSub by remember(c.id) { mutableStateOf(c.subtitle.get(lang)) }
        var cPhone by remember(c.id) { mutableStateOf(c.phone) }
        var cUrgent by remember(c.id) { mutableStateOf(c.isUrgent) }

        ModalBottomSheet(onDismissRequest = { editingContact = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(bi("✏️ हेल्पलाइन नंबर एडिट करें", "✏️ Edit Helpline").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = cTitle, onValueChange = { cTitle = it }, label = { Text(bi("सेवा का नाम", "Service Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = cSub, onValueChange = { cSub = it }, label = { Text(bi("विवरण", "Subtitle").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = cPhone, onValueChange = { cPhone = it }, label = { Text(bi("हेल्पलाइन नंबर", "Phone Number").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(bi("अति आवश्यक (लाल हाइलाइट)", "Mark Urgent").get(lang), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = cUrgent, onCheckedChange = { cUrgent = it })
                }
                Button(
                    onClick = {
                        if (onUpdateEmergencyContact(c.id, cTitle, cSub, cPhone, cUrgent)) {
                            editingContact = null
                            Toast.makeText(context, bi("हेल्पलाइन अपडेट हो गई ✓", "Helpline updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = cTitle.isNotBlank() && cPhone.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }

    // Delete Doctor Confirm Dialog (Admin & Super Admin)
    deletingDoctor?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = "${target.name.get(lang)} (${target.clinicOrShopName.get(lang)})",
            lang = lang,
            onDismiss = { deletingDoctor = null },
            onConfirm = {
                onDeleteVillageDoctor(target.id)
                deletingDoctor = null
                Toast.makeText(context, bi("डॉक्टर हटाया गया ✓", "Doctor removed ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Delete Helpline Confirm Dialog
    deletingContact?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = target.title.get(lang),
            lang = lang,
            onDismiss = { deletingContact = null },
            onConfirm = {
                onDeleteEmergencyContact(target.id)
                deletingContact = null
                Toast.makeText(context, bi("हेल्पलाइन हटाई गई ✓", "Helpline deleted ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Add Village Doctor BottomSheet (Admin & Super Admin — with 🎙️ Hindi Voice Input!)
    if (showAddDoctorSheet && canManage) {
        var doctorName by remember { mutableStateOf("") }
        var clinicName by remember { mutableStateOf("") }
        var specialization by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var timing by remember { mutableStateOf("") }
        var is24x7 by remember { mutableStateOf(false) }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(onDismissRequest = { showAddDoctorSheet = false }) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = bi("🩺 गाँव के डॉक्टर जोड़ें", "🩺 Add Village Doctor").get(lang),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = bi("डॉक्टर का नाम, क्लिनिक / मेडिकल दुकान, नंबर व पता भरें।", "Add doctor name, clinic/shop name, phone & timing.").get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    OutlinedTextField(
                        value = doctorName,
                        onValueChange = { doctorName = it; errorMsg = null },
                        label = { Text(bi("डॉक्टर का नाम (🎙️ बोलें)", "Doctor Name (🎙️ Speak)").get(lang)) },
                        placeholder = { Text(bi("जैसे: डॉ. राजेश कुमार", "e.g., Dr. Rajesh Kumar").get(lang)) },
                        trailingIcon = {
                            VoiceMicIconButton(
                                language = lang,
                                promptHi = "डॉक्टर का नाम बोलिए...",
                                promptEn = "Speak doctor name...",
                                onResult = { doctorName = it; errorMsg = null }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    OutlinedTextField(
                        value = clinicName,
                        onValueChange = { clinicName = it; errorMsg = null },
                        label = { Text(bi("दुकान / क्लिनिक / मेडिकल का नाम (🎙️ बोलें)", "Clinic / Medical Shop Name (🎙️ Speak)").get(lang)) },
                        placeholder = { Text(bi("जैसे: माँ दुर्गा मेडिकल हॉल / चुहड़ी क्लिनिक", "e.g., Maa Durga Medical Hall / Chuhari Clinic").get(lang)) },
                        trailingIcon = {
                            VoiceMicIconButton(
                                language = lang,
                                promptHi = "दुकान या क्लिनिक का नाम बोलिए...",
                                promptEn = "Speak clinic or shop name...",
                                onResult = { clinicName = it; errorMsg = null }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    OutlinedTextField(
                        value = specialization,
                        onValueChange = { specialization = it },
                        label = { Text(bi("विशेषज्ञता / योग्यता", "Specialization / Degree").get(lang)) },
                        placeholder = { Text(bi("जैसे: जनरल फिजिशियन / MBBS / दांत / मेडिकल", "e.g., General Physician / MBBS / Medical").get(lang)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it; errorMsg = null },
                            label = { Text(bi("मोबाइल नंबर", "Mobile Number").get(lang)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = timing,
                            onValueChange = { timing = it },
                            label = { Text(bi("समय (Timing)", "Timing").get(lang)) },
                            placeholder = { Text(bi("8 AM - 8 PM", "8 AM - 8 PM").get(lang)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(bi("दुकान / क्लिनिक का पता", "Clinic / Shop Address").get(lang)) },
                        placeholder = { Text(bi("जैसे: चुहड़ी चौक, मेन रोड", "e.g., Chuhari Chowk, Main Road").get(lang)) },
                        trailingIcon = {
                            VoiceMicIconButton(
                                language = lang,
                                promptHi = "क्लिनिक का पता बोलिए...",
                                promptEn = "Speak clinic address...",
                                onResult = { address = it }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(bi("24×7 आपातकालीन उपलब्धता", "Available 24×7 for Emergencies").get(lang), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Switch(checked = is24x7, onCheckedChange = { is24x7 = it })
                    }
                }
                if (errorMsg != null) {
                    item { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
                item {
                    Button(
                        onClick = {
                            if (doctorName.isBlank() || clinicName.isBlank() || phone.isBlank()) {
                                errorMsg = bi("कृपया डॉक्टर का नाम, दुकान/क्लिनिक का नाम और मोबाइल नंबर भरें।", "Please fill doctor name, clinic/shop name and phone.").get(lang)
                            } else {
                                val ok = onAddVillageDoctor(doctorName, clinicName, specialization, phone, address, timing, is24x7)
                                if (ok) {
                                    showAddDoctorSheet = false
                                    Toast.makeText(context, bi("डॉक्टर लाइव जोड़ दिया गया ✓", "Doctor added live ✓").get(lang), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Text(bi("डॉक्टर सेव करें", "Save Doctor").get(lang), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showAddHelplineSheet && canManage) {
        var title by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var isUrgent by remember { mutableStateOf(true) }

        ModalBottomSheet(onDismissRequest = { showAddHelplineSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(bi("आपातकालीन नंबर जोड़ें", "Add Emergency Helpline").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(bi("सेवा का नाम (जैसे: एम्बुलेंस / पुलिस)", "Service Title").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text(bi("विवरण (जैसे: 24x7 आपातकालीन सहायता)", "Subtitle / Note").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("फ़ोन नंबर (जैसे: 108 या मोबाइल नं.)", "Phone Number").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(bi("अत्यावश्यक (SOS लाल हाइलाइट)", "Mark as Urgent SOS").get(lang), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Switch(checked = isUrgent, onCheckedChange = { isUrgent = it })
                }
                Button(
                    onClick = {
                        if (title.isNotBlank() && phone.isNotBlank()) {
                            onAddEmergencyContact(title, subtitle, phone, isUrgent)
                            showAddHelplineSheet = false
                            Toast.makeText(context, bi("हेल्पलाइन नंबर जोड़ा गया ✓", "Helpline saved ✓").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("सेव करें", "Save Helpline").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// ==================== 2. LOCAL MISTRI & SERVICES SCREEN ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MistriScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onAddServiceProvider: (String, String, ServiceCategory, String, String, String, String) -> Boolean = { _, _, _, _, _, _, _ -> false },
    onUpdateServiceProvider: (String, String, String, ServiceCategory, String, String, String, String) -> Boolean = { _, _, _, _, _, _, _, _ -> false },
    onDeleteServiceProvider: (String) -> Boolean = { false }
) {
    val lang = uiState.language
    val context = LocalContext.current
    val canAdd = uiState.canAddStore
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN
    var selectedCategory by remember { mutableStateOf(ServiceCategory.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<ServiceProvider?>(null) }
    var deletingProvider by remember { mutableStateOf<ServiceProvider?>(null) }

    val filtered = remember(uiState.serviceProviders, selectedCategory) {
        if (selectedCategory == ServiceCategory.ALL) uiState.serviceProviders
        else uiState.serviceProviders.filter { it.category == selectedCategory }
    }

    Scaffold(
        topBar = {
            AuroraScreenHeader(
                title = bi("मिस्त्री व लोकल सेवाएं", "Local Mistri & Services").get(lang),
                subtitle = bi("बिजली, प्लंबर, बढ़ई व भरोसेमंद कारीगर", "Verified electricians, plumbers & technicians").get(lang),
                onBack = onBack,
                badgeText = "${uiState.serviceProviders.size} ${bi("कारीगर", "Pros").get(lang)}",
                gradientColors = listOf(AuroraNavy, Color(0xFF164E63), Color(0xFF0E7490)),
                orbAccent = AuroraCyan
            )
        },
        floatingActionButton = {
            if (canAdd) {
                ExtendedFloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = MarigoldSecondary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.PersonAdd, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("मिस्त्री जोड़ें", "Add Mistri").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ServiceCategory.entries) { cat ->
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
                            Icon(Icons.Filled.Build, null, tint = TileMistriFg, modifier = Modifier.size(40.dp))
                            Text(
                                text = bi("अभी कोई मिस्त्री या सेवा प्रदाता नहीं जोड़ा गया है", "No technicians or services added yet").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi("गाँव के इलेक्ट्रीशियन, प्लंबर, राजमिस्त्री व अन्य सेवाएं यहाँ दिखाई देंगी।", "Local electricians, plumbers, masons & services will appear here.").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { sp ->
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
                            IconCircleBadge(Icons.Filled.Handyman, TileMistriBg, TileMistriFg, 48)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = sp.name.get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StarRatingBadge(rating = sp.rating)
                                    if (canAdd) {
                                        IconButton(
                                            onClick = { editingProvider = sp },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Mistri", tint = VillageGreenPrimary, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    if (isSuperAdmin) {
                                        IconButton(
                                            onClick = { deletingProvider = sp },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Mistri", tint = EmergencyCrimson, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = sp.profession.get(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(sp.visitingCharge.get(lang), VillageGreenContainer, VillageGreenDark)
                                    StatusPill("${sp.area.get(lang)} • ${sp.experience.get(lang)}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        QuickContactButtons(
                            callLabel = bi("कॉल करें", "Call Now").get(lang),
                            whatsappLabel = "WhatsApp",
                            onCall = { dialPhone(context, sp.phone) },
                            onWhatsApp = {
                                openWhatsApp(context, sp.phone, "नमस्ते ${sp.name.hi}, मुझे चुहड़ी गाँव ऐप से काम के लिए बात करनी है।")
                            }
                        )
                    }
                }
            }
        }
    }

    editingProvider?.let { sp ->
        val cats = ServiceCategory.entries.filter { it != ServiceCategory.ALL }
        var category by remember(sp.id) { mutableStateOf(sp.category) }
        var name by remember(sp.id) { mutableStateOf(sp.name.get(lang)) }
        var profession by remember(sp.id) { mutableStateOf(sp.profession.get(lang)) }
        var phone by remember(sp.id) { mutableStateOf(sp.phone) }
        var experience by remember(sp.id) { mutableStateOf(sp.experience.get(lang)) }
        var area by remember(sp.id) { mutableStateOf(sp.area.get(lang)) }
        var charge by remember(sp.id) { mutableStateOf(sp.visitingCharge.get(lang)) }

        ModalBottomSheet(onDismissRequest = { editingProvider = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(bi("✏️ मिस्त्री / कारीगर एडिट करें", "✏️ Edit Service Provider").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(bi("नाम", "Full Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = profession, onValueChange = { profession = it }, label = { Text(bi("काम / विशेषज्ञता", "Work / Specialty").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("मोबाइल नं.", "Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = charge, onValueChange = { charge = it }, label = { Text(bi("चार्ज", "Visiting Charge").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text(bi("क्षेत्र / वार्ड", "Area / Ward").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = experience, onValueChange = { experience = it }, label = { Text(bi("अनुभव", "Experience").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Button(
                    onClick = {
                        if (onUpdateServiceProvider(sp.id, name, profession, category, phone, experience, area, charge)) {
                            editingProvider = null
                            Toast.makeText(context, bi("जानकारी अपडेट हो गई ✓", "Provider updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = name.isNotBlank() && phone.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }

    deletingProvider?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = target.name.get(lang),
            lang = lang,
            onDismiss = { deletingProvider = null },
            onConfirm = {
                onDeleteServiceProvider(target.id)
                deletingProvider = null
                Toast.makeText(context, bi("मिस्त्री हटाया गया ✓", "Provider deleted ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showAddSheet && canAdd) {
        val cats = ServiceCategory.entries.filter { it != ServiceCategory.ALL }
        var category by remember { mutableStateOf(ServiceCategory.ELECTRICIAN) }
        var name by remember { mutableStateOf("") }
        var profession by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var experience by remember { mutableStateOf("") }
        var area by remember { mutableStateOf("") }
        var charge by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(bi("नए मिस्त्री / सेवा प्रदाता जोड़ें", "Add Local Technician / Service").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(bi("नाम", "Full Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = profession, onValueChange = { profession = it }, label = { Text(bi("काम (जैसे: वायरिंग व मोटर रिपेयर)", "Work / Specialty").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("मोबाइल नं.", "Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = charge, onValueChange = { charge = it }, label = { Text(bi("चार्ज (जैसे ₹200)", "Visiting Charge").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text(bi("क्षेत्र / वार्ड", "Area / Ward").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = experience, onValueChange = { experience = it }, label = { Text(bi("अनुभव (जैसे 5 साल)", "Experience").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                Button(
                    onClick = {
                        if (name.isNotBlank() && phone.isNotBlank()) {
                            onAddServiceProvider(name, profession.ifBlank { category.label.hi }, category, phone, experience, area, charge)
                            showAddSheet = false
                            Toast.makeText(context, bi("मिस्त्री जोड़ा गया ✓", "Service provider added ✓").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("सेव करें", "Save Provider").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// ==================== 3. GAON BAZAAR (BUY / SELL / RENT) SCREEN ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BazaarScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onAddBazaarItem: (String, String, BazaarCategory, String, String, String, String, String?) -> Boolean,
    onUpdateBazaarItem: (String, String, String, BazaarCategory, String, String, String, String, String?) -> Boolean = { _, _, _, _, _, _, _, _, _ -> false },
    onDeleteBazaarItem: (String) -> Boolean = { false },
    onRequireLogin: (BiText) -> Unit = {}
) {
    val lang = uiState.language
    val context = LocalContext.current
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN
    val isAdmin = uiState.isAdminRole
    val currentUid = uiState.session?.uid.orEmpty()
    var selectedCategory by remember { mutableStateOf(BazaarCategory.ALL) }
    var showPostSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<BazaarItem?>(null) }
    var deletingItem by remember { mutableStateOf<BazaarItem?>(null) }

    val filtered = remember(uiState.bazaarItems, selectedCategory) {
        if (selectedCategory == BazaarCategory.ALL) uiState.bazaarItems
        else uiState.bazaarItems.filter { it.category == selectedCategory }
    }

    Scaffold(
        topBar = {
            AuroraScreenHeader(
                title = bi("चुहड़ी गाँव बाज़ार", "Chuhari Gaon Bazaar").get(lang),
                subtitle = bi("कोई भी अपना सामान खरीदें या बेचें — सीधा संपर्क", "Buy & sell items directly across Chuhari village").get(lang),
                onBack = onBack,
                badgeText = "${uiState.bazaarItems.size} ${bi("लिस्टिंग", "Items").get(lang)}",
                gradientColors = listOf(Color(0xFF1E0B2B), Color(0xFF831843), Color(0xFFBE185D)),
                orbAccent = Color(0xFFF472B6)
            )
        },
        floatingActionButton = {
            // ANY villager can post items to sell! Guests are prompted to sign in with Google.
            ExtendedFloatingActionButton(
                onClick = {
                    if (uiState.isGuest) {
                        onRequireLogin(bi("बाज़ार में सामान बेचने", "posting an item to sell in Bazaar"))
                    } else {
                        showPostSheet = true
                    }
                },
                containerColor = MarigoldSecondary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.AddShoppingCart, null)
                Spacer(Modifier.width(8.dp))
                Text(bi("सामान बेचें", "Sell Item").get(lang), fontWeight = FontWeight.Bold)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TileBazaarBg,
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, TileBazaarFg.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Sell, null, tint = TileBazaarFg, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bi("कोई भी ग्रामवासी अपना सामान बेच सकता है 🛒", "Any Villager Can Sell Items Here 🛒").get(lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = TileBazaarFg
                            )
                            Text(
                                text = bi("पशु, बाइक, मोबाइल, अनाज, ज़मीन या कोई भी सामान नीचे 'सामान बेचें' से पोस्ट करें", "Post livestock, bikes, mobiles, crops, land or any item via 'Sell Item'").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = TileBazaarFg.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BazaarCategory.entries) { cat ->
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Storefront, null, tint = TileBazaarFg, modifier = Modifier.size(40.dp))
                            Text(
                                text = bi("अभी इस श्रेणी में कोई सामान नहीं है", "No items in this category yet").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi("नीचे 'सामान बेचें' बटन दबाकर सबसे पहले अपना सामान पोस्ट करें!", "Tap 'Sell Item' below to be the first to post!").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { item ->
                val isOwner = currentUid.isNotBlank() && item.sellerUid == currentUid
                Surface(
                    shape = RoundedCornerShape(20.dp),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(item.category.label.get(lang), TileBazaarBg, TileBazaarFg)
                                if (isOwner) {
                                    StatusPill(bi("आपकी पोस्ट", "Your Post").get(lang), VillageGreenContainer, VillageGreenDark)
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(item.postedTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (isAdmin || isOwner) {
                                    IconButton(
                                        onClick = { editingItem = item },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit Bazaar Item", tint = VillageGreenPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (isSuperAdmin || isOwner) {
                                    IconButton(
                                        onClick = { deletingItem = item },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Bazaar Item", tint = EmergencyCrimson, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }

                        if (!item.imageUrl.isNullOrBlank()) {
                            VillageRemoteOrLocalImage(
                                imageSource = item.imageUrl,
                                contentDescription = item.title,
                                contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                fallback = {}
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.priceLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = VillageGreenPrimary
                            )
                        }
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "👤 ${item.sellerName}  •  📍 ${item.location}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        QuickContactButtons(
                            callLabel = bi("विक्रेता कॉल", "Call Seller").get(lang),
                            whatsappLabel = "WhatsApp",
                            onCall = { dialPhone(context, item.sellerPhone) },
                            onWhatsApp = {
                                openWhatsApp(context, item.sellerPhone, "नमस्ते ${item.sellerName}, मैंने चुहड़ी गाँव बाज़ार में '${item.title}' देखा। क्या यह उपलब्ध है?")
                            }
                        )
                    }
                }
            }
        }
    }

    editingItem?.let { item ->
        val cats = BazaarCategory.entries.filter { it != BazaarCategory.ALL }
        var category by remember(item.id) { mutableStateOf(item.category) }
        var title by remember(item.id) { mutableStateOf(item.title) }
        var price by remember(item.id) { mutableStateOf(item.priceLabel) }
        var desc by remember(item.id) { mutableStateOf(item.description) }
        var seller by remember(item.id) { mutableStateOf(item.sellerName) }
        var phone by remember(item.id) { mutableStateOf(item.sellerPhone) }
        var loc by remember(item.id) { mutableStateOf(item.location) }
        var imgUrl by remember(item.id) { mutableStateOf(item.imageUrl.orEmpty()) }

        ModalBottomSheet(onDismissRequest = { editingItem = null }) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Text(bi("✏️ बाज़ार लिस्टिंग एडिट करें", "✏️ Edit Bazaar Listing").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(cats) { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) })
                        }
                    }
                }
                item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(bi("सामान का नाम", "Item Title").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text(bi("कीमत", "Price").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("फ़ोन नं.", "Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                }
                item { OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(bi("विवरण", "Description").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = seller, onValueChange = { seller = it }, label = { Text(bi("विक्रेता का नाम", "Seller Name").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text(bi("पता / वार्ड", "Location").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                }
                item { OutlinedTextField(value = imgUrl, onValueChange = { imgUrl = it }, label = { Text(bi("फ़ोटो लिंक (Image URL — वैकल्पिक)", "Photo URL (Optional)").get(lang)) }, placeholder = { Text("https://...") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item {
                    Button(
                        onClick = {
                            if (onUpdateBazaarItem(item.id, title, price, category, desc, seller, phone, loc, imgUrl.takeIf { it.isNotBlank() })) {
                                editingItem = null
                                Toast.makeText(context, bi("लिस्टिंग अपडेट हो गई ✓", "Listing updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = title.isNotBlank() && price.isNotBlank() && phone.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) { Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    deletingItem?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = target.title,
            lang = lang,
            onDismiss = { deletingItem = null },
            onConfirm = {
                onDeleteBazaarItem(target.id)
                deletingItem = null
                Toast.makeText(context, bi("लिस्टिंग हटाई गई ✓", "Listing removed ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showPostSheet) {
        val categories = BazaarCategory.entries.filter { it != BazaarCategory.ALL }
        var category by remember { mutableStateOf(BazaarCategory.LIVESTOCK) }
        var title by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var sellerName by remember { mutableStateOf(uiState.session?.name.orEmpty()) }
        var phone by remember { mutableStateOf(uiState.session?.phone.orEmpty()) }
        var location by remember { mutableStateOf(uiState.session?.wardAddress.orEmpty()) }
        var photoUrl by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(onDismissRequest = { showPostSheet = false }) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = bi("अपना सामान बेचने के लिए पोस्ट करें 🛒", "Post Your Item to Sell 🛒").get(lang),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = bi("आपकी लिस्टिंग तुरंत पूरे चुहड़ी गाँव के सभी लोगों को लाइव दिखेगी।", "Your listing will immediately appear live to everyone in Chuhari village.").get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label.get(lang)) })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; errorMsg = null },
                        label = { Text(bi("क्या बेचना / किराए पर देना है? (🎙️ बोलें)", "What are you selling? (🎙️ Speak)").get(lang)) },
                        placeholder = { Text(bi("जैसे: HF गाय, स्प्लेंडर बाइक, नया मोबाइल, धान", "e.g., HF Cow, Splendor Bike, Mobile, Wheat").get(lang)) },
                        trailingIcon = {
                            VoiceMicIconButton(
                                language = lang,
                                promptHi = "जो सामान बेचना है उसका नाम बोलिए...",
                                promptEn = "Speak the item you want to sell...",
                                onResult = { title = it; errorMsg = null }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it; errorMsg = null },
                        label = { Text(bi("कीमत (जैसे ₹15,000)", "Price (e.g., ₹15,000)").get(lang)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(bi("सामान की पूरी जानकारी (🎙️ बोलें)", "Item Details (🎙️ Speak)").get(lang)) },
                        trailingIcon = {
                            VoiceMicIconButton(
                                language = lang,
                                promptHi = "सामान के बारे में जानकारी बोलिए...",
                                promptEn = "Describe your item...",
                                onResult = { spoken ->
                                    desc = if (desc.isBlank()) spoken else "$desc $spoken"
                                }
                            )
                        },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sellerName,
                            onValueChange = { sellerName = it; errorMsg = null },
                            label = { Text(bi("आपका नाम", "Your Name").get(lang)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it; errorMsg = null },
                            label = { Text(bi("मोबाइल नं.", "Mobile No.").get(lang)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text(bi("वार्ड / टोला / स्थान", "Ward / Tola / Location").get(lang)) },
                        placeholder = { Text(bi("जैसे: चुहड़ी चौक, वार्ड 4", "e.g., Chuhari Chowk, Ward 4").get(lang)) },
                        trailingIcon = {
                            VoiceMicIconButton(
                                language = lang,
                                promptHi = "अपना वार्ड या टोला बोलिए...",
                                promptEn = "Speak your ward or location...",
                                onResult = { location = it }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                item {
                    OutlinedTextField(
                        value = photoUrl,
                        onValueChange = { photoUrl = it },
                        label = { Text(bi("सामान की फ़ोटो लिंक (वैकल्पिक — https://...)", "Item Photo URL (Optional — https://...)").get(lang)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                if (errorMsg != null) {
                    item {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    Button(
                        onClick = {
                            if (title.isBlank() || price.isBlank() || sellerName.isBlank() || phone.isBlank()) {
                                errorMsg = bi("कृपया सामान का नाम, कीमत, आपका नाम और मोबाइल नंबर भरें।", "Please fill item title, price, your name & mobile number.").get(lang)
                            } else {
                                val ok = onAddBazaarItem(
                                    title,
                                    price,
                                    category,
                                    desc.ifBlank { title },
                                    sellerName,
                                    phone,
                                    location.ifBlank { "चुहड़ी" },
                                    photoUrl.trim().takeIf { it.isNotBlank() }
                                )
                                if (ok) {
                                    showPostSheet = false
                                    Toast.makeText(
                                        context,
                                        bi("आपका सामान बाज़ार में लाइव हो गया! ✓", "Your item is now live in Bazaar! ✓").get(lang),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Text(bi("सामान बाज़ार में पोस्ट करें", "Post Item in Bazaar").get(lang), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
