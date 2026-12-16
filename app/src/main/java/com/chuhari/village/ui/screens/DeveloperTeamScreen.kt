package com.chuhari.village.ui.screens

import android.content.Intent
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperTeamScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onAddMember: (
        photoUri: Uri?,
        photoUrl: String?,
        name: String,
        roleType: TeamMemberRole,
        roleTitle: String,
        bio: String,
        phone: String,
        email: String,
        websiteOrSocial: String
    ) -> Boolean,
    onUpdateMember: (
        memberId: String,
        photoUri: Uri?,
        photoUrl: String?,
        name: String,
        roleType: TeamMemberRole,
        roleTitle: String,
        bio: String,
        phone: String,
        email: String,
        websiteOrSocial: String
    ) -> Boolean,
    onDeleteMember: (String) -> Boolean
) {
    val lang = uiState.language
    val context = LocalContext.current
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN
    val isShowingDemo = uiState.developerTeam.isEmpty()
    val allMembers = remember(uiState.developerTeam) {
        uiState.developerTeam.ifEmpty { DefaultDemoDeveloperTeam }
    }

    var selectedRole by remember { mutableStateOf(TeamMemberRole.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<DeveloperTeamMember?>(null) }
    var deletingMember by remember { mutableStateOf<DeveloperTeamMember?>(null) }

    val filteredMembers = remember(allMembers, selectedRole) {
        if (selectedRole == TeamMemberRole.ALL) allMembers
        else allMembers.filter { it.roleType == selectedRole }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isSuperAdmin) {
                ExtendedFloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = AuroraTeal,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    icon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                    text = {
                        Text(
                            text = bi("सदस्य जोड़ें", "Add Member").get(lang),
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(bottom = if (isSuperAdmin) 92.dp else 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "dev_header") {
                AuroraScreenHeader(
                    title = bi("डेवलपर व टीम", "Developer & Team").get(lang),
                    subtitle = bi(
                        "चुहड़ी गाँव ऐप के निर्माता, संचालक और टीम सदस्य",
                        "Creators, Sanchalak & Team behind Chuhari Village App"
                    ).get(lang),
                    onBack = onBack,
                    badgeText = "${allMembers.size} ${bi("सदस्य", "Members").get(lang)}",
                    gradientColors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF0F4C5C)),
                    orbAccent = AuroraCyan
                )
            }

            item(key = "role_filters") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TeamMemberRole.entries, key = { it.name }) { role ->
                        val selected = selectedRole == role
                        val count = if (role == TeamMemberRole.ALL) allMembers.size
                        else allMembers.count { it.roleType == role }
                        val chipAccent = Color(role.accentHex)
                        FilterChip(
                            selected = selected,
                            onClick = { selectedRole = role },
                            label = {
                                Text(
                                    text = "${role.label.get(lang)} ($count)",
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipAccent,
                                selectedLabelColor = Color.White
                            ),
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            if (filteredMembers.isEmpty()) {
                item(key = "empty_team") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconCircleBadge(Icons.Filled.Groups, SkyContainer, SkyAccent, 54)
                            Text(
                                text = bi("इस श्रेणी में अभी कोई सदस्य नहीं है", "No members in this category yet").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi("ऊपर 'सभी' चुनें या अन्य श्रेणियां देखें।", "Select 'All' above to view everyone.").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredMembers,
                    key = { it.id },
                    contentType = { "developer_member_card" }
                ) { member ->
                    DeveloperTeamMemberCard(
                        member = member,
                        lang = lang,
                        canEdit = isSuperAdmin,
                        canDelete = isSuperAdmin && !isShowingDemo,
                        onEdit = { editingMember = member },
                        onDelete = { deletingMember = member },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    if (showAddSheet && isSuperAdmin) {
        AddOrEditDeveloperMemberSheet(
            existing = null,
            lang = lang,
            onDismiss = { showAddSheet = false },
            onSave = { uri, url, name, roleType, roleTitle, bio, phone, email, link ->
                if (onAddMember(uri, url, name, roleType, roleTitle, bio, phone, email, link)) {
                    showAddSheet = false
                    Toast.makeText(
                        context,
                        bi("नया सदस्य जोड़ा गया ✓", "Team member added ✓").get(lang),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    editingMember?.let { member ->
        if (isSuperAdmin) {
            AddOrEditDeveloperMemberSheet(
                existing = member,
                lang = lang,
                onDismiss = { editingMember = null },
                onSave = { uri, url, name, roleType, roleTitle, bio, phone, email, link ->
                    if (onUpdateMember(member.id, uri, url, name, roleType, roleTitle, bio, phone, email, link)) {
                        editingMember = null
                        Toast.makeText(
                            context,
                            bi("सदस्य की जानकारी अपडेट हो गई ✓", "Member details updated ✓").get(lang),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }
    }

    deletingMember?.let { member ->
        SuperAdminDeleteConfirmDialog(
            itemName = member.name,
            lang = lang,
            onDismiss = { deletingMember = null },
            onConfirm = {
                onDeleteMember(member.id)
                deletingMember = null
                Toast.makeText(
                    context,
                    bi("सदस्य हटाया गया", "Member removed").get(lang),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

@Composable
private fun DeveloperTeamMemberCard(
    member: DeveloperTeamMember,
    lang: AppLanguage,
    canEdit: Boolean,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = Color(member.roleType.accentHex)
    val initials = remember(member.name) {
        member.name.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "C" }
    }
    val roleEmoji = when (member.roleType) {
        TeamMemberRole.DEVELOPER -> "👨‍💻"
        TeamMemberRole.SANCHALAK -> "🏛️"
        TeamMemberRole.TEAM_MEMBER -> "🤝"
        TeamMemberRole.ADVISOR -> "⭐"
        TeamMemberRole.ALL -> "✦"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top accent header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.copy(alpha = 0.10f))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = "$roleEmoji ${member.roleType.label.get(lang)}",
                    backgroundColor = accent,
                    contentColor = Color.White
                )
                if (canEdit || canDelete) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canEdit) {
                            Surface(
                                onClick = onEdit,
                                shape = CircleShape,
                                color = SkyContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit",
                                    tint = SkyAccent,
                                    modifier = Modifier
                                        .padding(7.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                        if (canDelete) {
                            Surface(
                                onClick = onDelete,
                                shape = CircleShape,
                                color = EmergencyContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete",
                                    tint = EmergencyCrimson,
                                    modifier = Modifier
                                        .padding(7.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(accent, AuroraCyan, AuroraGold)))
                            .padding(2.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            VillageRemoteOrLocalImage(
                                imageSource = member.photoPath,
                                contentDescription = member.name,
                                contentScale = ContentScale.Crop,
                                maxSizePx = 240,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (member.roleTitle.isNotBlank()) {
                            Text(
                                text = member.roleTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        }
                        if (member.websiteOrSocial.isNotBlank()) {
                            Text(
                                text = "📍 ${member.websiteOrSocial}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (member.bio.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = member.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }

                if (member.phone.isNotBlank() || member.email.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (member.phone.isNotBlank()) {
                            FilledTonalButton(
                                onClick = { dialPhone(context, member.phone) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 9.dp)
                            ) {
                                Icon(Icons.Filled.Call, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(bi("कॉल करें", "Call").get(lang), fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    openWhatsApp(
                                        context,
                                        member.phone,
                                        "नमस्ते ${member.name}, चुहड़ी गाँव ऐप के बारे में बात करनी है।"
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF15803D),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(vertical = 9.dp)
                            ) {
                                Icon(Icons.Filled.ChatBubbleOutline, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("WhatsApp", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (member.email.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${member.email}"))
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = if (member.phone.isBlank()) Modifier.weight(1f) else Modifier.wrapContentWidth(),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Icon(Icons.Filled.Email, null, modifier = Modifier.size(16.dp))
                                if (member.phone.isBlank()) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(member.email, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (member.phone.isNotBlank() && member.email.isNotBlank()) {
                        Text(
                            text = "✉️ ${member.email}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddOrEditDeveloperMemberSheet(
    existing: DeveloperTeamMember?,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (
        photoUri: Uri?,
        photoUrl: String?,
        name: String,
        roleType: TeamMemberRole,
        roleTitle: String,
        bio: String,
        phone: String,
        email: String,
        websiteOrSocial: String
    ) -> Unit
) {
    val isEdit = existing != null
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var photoUrl by remember(existing?.id) {
        mutableStateOf(existing?.photoPath?.takeIf { it.startsWith("http", true) }.orEmpty())
    }
    var roleType by remember(existing?.id) {
        mutableStateOf(
            existing?.roleType?.takeIf { it != TeamMemberRole.ALL } ?: TeamMemberRole.DEVELOPER
        )
    }
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var roleTitle by remember(existing?.id) { mutableStateOf(existing?.roleTitle.orEmpty()) }
    var bio by remember(existing?.id) { mutableStateOf(existing?.bio.orEmpty()) }
    var phone by remember(existing?.id) { mutableStateOf(existing?.phone.orEmpty()) }
    var email by remember(existing?.id) { mutableStateOf(existing?.email.orEmpty()) }
    var link by remember(existing?.id) { mutableStateOf(existing?.websiteOrSocial.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedUri = uri
            photoUrl = ""
        }
    }

    val selectableRoles = remember {
        TeamMemberRole.entries.filter { it != TeamMemberRole.ALL }
    }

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
                    text = if (isEdit) bi("✏️ सदस्य की जानकारी बदलें", "✏️ Edit Team Member").get(lang)
                    else bi("➕ नया डेवलपर / टीम सदस्य जोड़ें", "➕ Add Developer / Team Member").get(lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = bi("भूमिका चुनें (Role Category)", "Select Role Category").get(lang),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectableRoles, key = { it.name }) { r ->
                            val selected = roleType == r
                            val accent = Color(r.accentHex)
                            FilterChip(
                                selected = selected,
                                onClick = { roleType = r },
                                label = {
                                    Text(
                                        text = r.label.get(lang),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .clickable {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(SkyContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        val preview: Any? = when {
                            photoUrl.trim().startsWith("http", true) -> photoUrl.trim()
                            pickedUri != null -> pickedUri
                            !existing?.photoPath.isNullOrBlank() -> {
                                val p = existing!!.photoPath!!
                                if (p.startsWith("http", true)) p else File(p).takeIf { it.exists() }
                            }
                            else -> null
                        }
                        if (preview != null) {
                            AsyncImage(
                                model = preview,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Filled.AddAPhoto, null, tint = SkyAccent)
                        }
                    }
                    Column {
                        Text(
                            text = bi("फ़ोटो अपलोड करें (गैलरी से चुनें)", "Upload Photo (Pick from Gallery)").get(lang),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SkyAccent
                        )
                        Text(
                            text = bi("या नीचे Image URL पेस्ट करें", "Or paste an Image URL below").get(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { photoUrl = it; if (it.isNotBlank()) pickedUri = null },
                    label = { Text(bi("या फ़ोटो लिंक (Image URL — सभी फ़ोन में दिखेगा)", "Or Photo Image URL (Visible on all phones)").get(lang)) },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(bi("पूरा नाम *", "Full Name *").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it },
                    label = { Text(bi("पद / शीर्षक (जैसे: ऐप डेवलपर, मुख्य संचालक)", "Title (e.g., App Developer, Sanchalak)").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text(bi("परिचय / विवरण (About)", "Bio / Details").get(lang)) },
                    trailingIcon = {
                        VoiceMicIconButton(language = lang) { spoken ->
                            bio = if (bio.isBlank()) spoken else "$bio $spoken"
                        }
                    },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(bi("मोबाइल नं.", "Phone").get(lang)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(bi("ईमेल", "Email").get(lang)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text(bi("पता / वेबसाइट / सोशल लिंक", "Location / Website / Social").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Button(
                    onClick = {
                        onSave(
                            pickedUri,
                            photoUrl.takeIf { it.isNotBlank() },
                            name,
                            roleType,
                            roleTitle,
                            bio,
                            phone,
                            email,
                            link
                        )
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(
                        text = if (isEdit) bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang)
                        else bi("सदस्य जोड़ें ✓", "Add Member ✓").get(lang),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
