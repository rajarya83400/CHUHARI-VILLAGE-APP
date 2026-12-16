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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.*
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState
import java.io.File

// ==================== SHARED PERSON PORTRAIT AVATAR ====================

@Composable
private fun PersonPortraitAvatar(
    photoPath: String?,
    displayName: String,
    accentColor: Color,
    sizeDp: Int = 64
) {
    val initials = remember(displayName) {
        displayName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "C" }
    }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.16f))
            .border(2.dp, accentColor.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        VillageRemoteOrLocalImage(
            imageSource = photoPath,
            contentDescription = displayName,
            contentScale = ContentScale.FillBounds,
            maxSizePx = 220,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
        }
    }
}

// ==================== 1. VILLAGE STORES SCREEN (GAON KI DUKAAN) ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VillageStoresScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onAddStore: (Uri?, String, StoreCategory, String, String, String, String, String, Boolean, String) -> Boolean,
    onUpdateStore: (String, String, String, String, String, Boolean, StoreCategory?, String?, String?, Uri?, String?, String?) -> Boolean = { _, _, _, _, _, _, _, _, _, _, _, _ -> false },
    onDeleteStore: (String) -> Boolean
) {
    val lang = uiState.language
    val context = LocalContext.current
    val canManage = uiState.canAddStore

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(StoreCategory.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingStore by remember { mutableStateOf<VillageStore?>(null) }
    var deletingStore by remember { mutableStateOf<VillageStore?>(null) }

    val filtered = remember(uiState.villageStores, selectedCategory, searchQuery) {
        uiState.villageStores.filter { st ->
            val catOk = selectedCategory == StoreCategory.ALL || st.category == selectedCategory
            val qOk = searchQuery.isBlank() ||
                st.storeName.hi.contains(searchQuery, true) ||
                st.storeName.en.contains(searchQuery, true) ||
                st.ownerName.hi.contains(searchQuery, true) ||
                st.ownerName.en.contains(searchQuery, true) ||
                st.itemsSummary.hi.contains(searchQuery, true)
            catOk && qOk
        }
    }

    Scaffold(
        topBar = {
            AuroraScreenHeader(
                title = bi("चुहड़ी गाँव के स्टोर", "Chuhari Village Stores").get(lang),
                subtitle = bi("मालिक की फोटो, पता, समय व सीधा संपर्क", "Owner photo, details, timing & direct call").get(lang),
                onBack = onBack,
                badgeText = "${uiState.villageStores.size} ${bi("दुकानें", "Stores").get(lang)}",
                gradientColors = listOf(AuroraNavy, Color(0xFF134E4A), Color(0xFF0F766E)),
                orbAccent = AuroraMint,
                bottomContent = {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(bi("दुकान, मालिक या सामान खोजें...", "Search store, owner or item...").get(lang), color = Color(0xFF64748B)) },
                        leadingIcon = { Icon(Icons.Filled.Search, null, tint = AuroraTeal) },
                        trailingIcon = {
                            VoiceMicIconButton(
                                language = lang,
                                promptHi = "दुकान या सामान का नाम बोलिए...",
                                promptEn = "Speak store or item name...",
                                tint = AuroraTeal,
                                onResult = { searchQuery = it }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            focusedBorderColor = AuroraMint,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        },
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = MarigoldSecondary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.AddBusiness, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("दुकान जोड़ें", "Add Store").get(lang), fontWeight = FontWeight.Bold)
                }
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StoreCategory.entries) { cat ->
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
                            Icon(Icons.Filled.Store, null, tint = Color(0xFF1B5E20), modifier = Modifier.size(40.dp))
                            Text(
                                text = bi("अभी कोई दुकान जोड़ी नहीं गई है", "No village stores added yet").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi("गाँव की दुकानों की जानकारी यहाँ लाइव दिखाई देगी।", "Village stores with owner details will appear here.").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { store ->
                val accent = Color(store.accentHex)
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
                            PersonPortraitAvatar(
                                photoPath = store.ownerPhotoPath,
                                displayName = store.ownerName.get(lang),
                                accentColor = accent,
                                sizeDp = 62
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = store.storeName.get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val canEditThis = canManage || store.isManagedBy(uiState.session)
                                    if (canEditThis) {
                                        IconButton(
                                            onClick = { editingStore = store },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Store", tint = VillageGreenPrimary, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    if (canManage) {
                                        IconButton(
                                            onClick = { deletingStore = store },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove Store", tint = EmergencyCrimson, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = "👤 ${bi("मालिक", "Owner").get(lang)}: ${store.ownerName.get(lang)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(store.category.label.get(lang), accent.copy(alpha = 0.12f), accent)
                                    if (store.hasHomeDelivery) {
                                        StatusPill(bi("होम डिलीवरी ✓", "Home Delivery ✓").get(lang), VillageGreenContainer, VillageGreenDark)
                                    }
                                }
                            }
                        }

                        Text(
                            text = store.itemsSummary.get(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("📍 ${store.address.get(lang)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("🕒 ${store.timing.get(lang)}  •  📞 ${store.phone}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        QuickContactButtons(
                            callLabel = bi("दुकान कॉल", "Call Store").get(lang),
                            whatsappLabel = "WhatsApp",
                            onCall = { dialPhone(context, store.phone) },
                            onWhatsApp = {
                                openWhatsApp(context, store.phone, "नमस्ते ${store.ownerName.hi}, मैंने चुहड़ी गाँव ऐप पर '${store.storeName.hi}' देखा।")
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet && canManage) {
        AddVillageStoreSheet(
            lang = lang,
            onDismiss = { showAddSheet = false },
            onAdd = { uri, name, cat, owner, phone, addr, timing, items, delivery, mgrId ->
                if (onAddStore(uri, name, cat, owner, phone, addr, timing, items, delivery, mgrId)) {
                    showAddSheet = false
                    Toast.makeText(context, bi("नई दुकान जोड़ दी गई ✓", "New store added ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    editingStore?.let { st ->
        EditVillageStoreSheet(
            store = st,
            lang = lang,
            canAssignManager = canManage,
            onDismiss = { editingStore = null },
            onSave = { name, cat, owner, phone, addr, timing, items, delivery, photoUri, photoUrl, mgrId ->
                if (onUpdateStore(st.id, name, phone, timing, items, delivery, cat, owner, addr, photoUri, photoUrl, mgrId)) {
                    editingStore = null
                    Toast.makeText(context, bi("दुकान की जानकारी अपडेट हो गई ✓", "Store details updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    deletingStore?.let { st ->
        AlertDialog(
            onDismissRequest = { deletingStore = null },
            icon = { Icon(Icons.Filled.DeleteForever, null, tint = EmergencyCrimson, modifier = Modifier.size(38.dp)) },
            title = { Text(bi("दुकान हटाएं?", "Remove Store?").get(lang), fontWeight = FontWeight.Bold) },
            text = { Text(bi("क्या आप '${st.storeName.get(lang)}' को स्टोर लिस्ट से हटाना चाहते हैं?", "Remove '${st.storeName.get(lang)}' from village stores?").get(lang)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStore(st.id)
                        deletingStore = null
                        Toast.makeText(context, bi("दुकान हटा दी गई", "Store removed").get(lang), Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyCrimson)
                ) { Text(bi("हाँ, हटाएं", "Remove").get(lang), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deletingStore = null }) { Text(bi("रद्द करें", "Cancel").get(lang)) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddVillageStoreSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onAdd: (Uri?, String, StoreCategory, String, String, String, String, String, Boolean, String) -> Unit
) {
    val context = LocalContext.current
    val cats = StoreCategory.entries.filter { it != StoreCategory.ALL }
    var ownerPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var category by remember { mutableStateOf(StoreCategory.KIRANA) }
    var storeName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var timing by remember { mutableStateOf("") }
    var itemsSummary by remember { mutableStateOf("") }
    var hasDelivery by remember { mutableStateOf(false) }
    var managerUserId by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) ownerPhotoUri = uri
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
                Text(bi("नई दुकान जोड़ें", "Add Village Store").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            item {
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
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(VillageGreenContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ownerPhotoUri != null) {
                            AsyncImage(model = ownerPhotoUri, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Filled.AddAPhoto, null, tint = VillageGreenPrimary)
                        }
                    }
                    Column {
                        Text(
                            text = if (ownerPhotoUri != null) bi("मालिक की फ़ोटो चुनी गई ✓ (बदलें)", "Owner Photo Selected ✓ (Change)").get(lang)
                            else bi("दुकान मालिक की फ़ोटो चुनें", "Pick Store Owner Photo").get(lang),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = VillageGreenPrimary
                        )
                        Text(bi("गैलरी से साफ़ फ़ोटो चुनें", "Tap to select from phone gallery").get(lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) })
                    }
                }
            }
            item {
                OutlinedTextField(value = storeName, onValueChange = { storeName = it; errorMsg = null }, label = { Text(bi("दुकान का नाम", "Store Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ownerName, onValueChange = { ownerName = it; errorMsg = null }, label = { Text(bi("मालिक का नाम", "Owner Name").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it; errorMsg = null }, label = { Text(bi("मोबाइल नं.", "Mobile").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                OutlinedTextField(value = address, onValueChange = { address = it; errorMsg = null }, label = { Text(bi("दुकान का पता / चौक", "Store Address / Chowk").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            item {
                OutlinedTextField(value = timing, onValueChange = { timing = it }, label = { Text(bi("खुलने का समय (सुबह 7 – रात 9)", "Opening Hours").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            item {
                OutlinedTextField(value = itemsSummary, onValueChange = { itemsSummary = it }, label = { Text(bi("यहाँ क्या-क्या मिलता है?", "Items & Services Available").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(bi("होम डिलीवरी उपलब्ध है?", "Home Delivery Available?").get(lang), style = MaterialTheme.typography.labelLarge)
                    Switch(checked = hasDelivery, onCheckedChange = { hasDelivery = it })
                }
            }
            item {
                OutlinedTextField(
                    value = managerUserId,
                    onValueChange = { managerUserId = it },
                    label = { Text(bi("दुकान मालिक की User ID / Email (वैकल्पिक)", "Owner User ID / Email (Optional)").get(lang)) },
                    placeholder = { Text("CHU-USR-1234 / owner@gmail.com") },
                    singleLine = true,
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
                        if (storeName.isBlank() || ownerName.isBlank() || phone.isBlank()) {
                            errorMsg = bi("कृपया दुकान का नाम, मालिक का नाम और मोबाइल नंबर भरें।", "Please enter store name, owner name & mobile.").get(lang)
                        } else {
                            onAdd(ownerPhotoUri, storeName, category, ownerName, phone, address, timing, itemsSummary, hasDelivery, managerUserId)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(bi("दुकान सेव करें", "Save Store").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==================== 2. VILLAGE COORDINATORS SCREEN (MUKHIYA, PRAMUKH, SARPANCH) ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VillageCoordinatorsScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onAddCoordinator: (Uri?, String, String, CoordinatorRoleType, String, String, String, String, String) -> Boolean,
    onUpdateCoordinator: (String, String, String, String, String, String, String?, CoordinatorRoleType?, Uri?, String?, String?) -> Boolean = { _, _, _, _, _, _, _, _, _, _, _ -> false },
    onDeleteCoordinator: (String) -> Boolean
) {
    val lang = uiState.language
    val context = LocalContext.current
    val canManage = uiState.canManageCoordinators

    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(CoordinatorRoleType.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<VillageCoordinator?>(null) }
    var deletingItem by remember { mutableStateOf<VillageCoordinator?>(null) }

    val filtered = remember(uiState.villageCoordinators, selectedType, searchQuery) {
        uiState.villageCoordinators.filter { c ->
            val typeOk = selectedType == CoordinatorRoleType.ALL || c.roleType == selectedType
            val qOk = searchQuery.isBlank() ||
                c.name.hi.contains(searchQuery, true) ||
                c.name.en.contains(searchQuery, true) ||
                c.position.hi.contains(searchQuery, true) ||
                c.position.en.contains(searchQuery, true)
            typeOk && qOk
        }
    }

    Scaffold(
        topBar = {
            AuroraScreenHeader(
                title = bi("ग्राम प्रतिनिधि (Leaders)", "Village Coordinators").get(lang),
                subtitle = bi("मुखिया, सरपंच, प्रमुख, वार्ड सदस्य व पंचायत कर्मी", "Mukhiya, Sarpanch, Pramukh, Ward Members & Staff").get(lang),
                onBack = onBack,
                badgeText = "${uiState.villageCoordinators.size} ${bi("प्रतिनिधि", "Leaders").get(lang)}",
                gradientColors = listOf(AuroraNavy, Color(0xFF1E3A8A), Color(0xFF1D4ED8)),
                orbAccent = AuroraCyan,
                bottomContent = {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(bi("नाम या पद खोजें (मुखिया, सरपंच, प्रमुख)...", "Search by name or position...").get(lang), color = Color(0xFF64748B)) },
                        leadingIcon = { Icon(Icons.Filled.Search, null, tint = Color(0xFF1E3A8A)) },
                        trailingIcon = {
                            VoiceMicIconButton(
                                language = lang,
                                promptHi = "प्रतिनिधि का नाम या पद बोलिए...",
                                promptEn = "Speak leader name or position...",
                                tint = Color(0xFF1E3A8A),
                                onResult = { searchQuery = it }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            focusedBorderColor = AuroraCyan,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        },
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = MarigoldSecondary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.PersonAdd, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("प्रतिनिधि जोड़ें", "Add Coordinator").get(lang), fontWeight = FontWeight.Bold)
                }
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CoordinatorRoleType.entries) { rt ->
                        FilterChip(
                            selected = selectedType == rt,
                            onClick = { selectedType = rt },
                            label = { Text(rt.label.get(lang)) },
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
                            Icon(Icons.Filled.Groups, null, tint = Color(0xFF0D47A1), modifier = Modifier.size(40.dp))
                            Text(
                                text = bi("अभी कोई ग्राम प्रतिनिधि नहीं जोड़ा गया है", "No village coordinators added yet").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi("मुखिया, सरपंच, प्रमुख व वार्ड सदस्यों की जानकारी यहाँ दिखाई देगी।", "Mukhiya, Sarpanch, Pramukh & Ward Members will appear here.").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { coord ->
                val accent = Color(coord.accentHex)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, accent.copy(alpha = 0.25f))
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
                            PersonPortraitAvatar(
                                photoPath = coord.photoPath,
                                displayName = coord.name.get(lang),
                                accentColor = accent,
                                sizeDp = 66
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = coord.name.get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val canEditThis = canManage || coord.isManagedBy(uiState.session)
                                    if (canEditThis) {
                                        IconButton(
                                            onClick = { editingItem = coord },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Coordinator", tint = Color(0xFF1D4ED8), modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    if (canManage) {
                                        IconButton(
                                            onClick = { deletingItem = coord },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove", tint = EmergencyCrimson, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                StatusPill(coord.position.get(lang), accent.copy(alpha = 0.14f), accent)
                                Text(
                                    text = "📞 ${coord.phone}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = coord.responsibilities.get(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("📍 ${coord.address.get(lang)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("🕒 ${bi("मिलने का समय", "Office Hours").get(lang)}: ${coord.officeTiming.get(lang)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        QuickContactButtons(
                            callLabel = bi("सीधा कॉल करें", "Direct Call").get(lang),
                            whatsappLabel = "WhatsApp",
                            onCall = { dialPhone(context, coord.phone) },
                            onWhatsApp = {
                                openWhatsApp(context, coord.phone, "नमस्ते ${coord.name.hi} (${coord.position.hi}), मुझे चुहड़ी गाँव के संबंध में आपसे बात करनी है।")
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet && canManage) {
        AddVillageCoordinatorSheet(
            lang = lang,
            onDismiss = { showAddSheet = false },
            onAdd = { uri, name, pos, type, phone, addr, timing, resp, mgrId ->
                if (onAddCoordinator(uri, name, pos, type, phone, addr, timing, resp, mgrId)) {
                    showAddSheet = false
                    Toast.makeText(context, bi("प्रतिनिधि जोड़ा गया ✓", "Coordinator added ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    editingItem?.let { coord ->
        EditVillageCoordinatorSheet(
            coordinator = coord,
            lang = lang,
            canAssignManager = canManage,
            onDismiss = { editingItem = null },
            onSave = { name, pos, roleType, phone, addr, timing, resp, photoUri, photoUrl, mgrId ->
                if (onUpdateCoordinator(coord.id, name, phone, addr, timing, resp, pos, roleType, photoUri, photoUrl, mgrId)) {
                    editingItem = null
                    Toast.makeText(context, bi("प्रतिनिधि की जानकारी अपडेट हो गई ✓", "Coordinator updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            icon = { Icon(Icons.Filled.DeleteForever, null, tint = EmergencyCrimson, modifier = Modifier.size(38.dp)) },
            title = { Text(bi("प्रतिनिधि हटाएं?", "Remove Coordinator?").get(lang), fontWeight = FontWeight.Bold) },
            text = { Text(bi("क्या आप '${item.name.get(lang)}' (${item.position.get(lang)}) को लिस्ट से हटाना चाहते हैं?", "Remove '${item.name.get(lang)}' from Village Coordinators?").get(lang)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCoordinator(item.id)
                        deletingItem = null
                        Toast.makeText(context, bi("प्रतिनिधि हटा दिया गया", "Coordinator removed").get(lang), Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyCrimson)
                ) { Text(bi("हाँ, हटाएं", "Remove").get(lang), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deletingItem = null }) { Text(bi("रद्द करें", "Cancel").get(lang)) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddVillageCoordinatorSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onAdd: (Uri?, String, String, CoordinatorRoleType, String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val roleTypes = CoordinatorRoleType.entries.filter { it != CoordinatorRoleType.ALL }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var roleType by remember { mutableStateOf(CoordinatorRoleType.MUKHIYA_SARPANCH) }
    var name by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var officeTiming by remember { mutableStateOf("") }
    var responsibilities by remember { mutableStateOf("") }
    var managerUserId by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri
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
                Text(bi("नया ग्राम प्रतिनिधि जोड़ें", "Add Village Coordinator").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            item {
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
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(SkyContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri != null) {
                            AsyncImage(model = photoUri, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Filled.AddAPhoto, null, tint = SkyAccent)
                        }
                    }
                    Column {
                        Text(
                            text = if (photoUri != null) bi("फ़ोटो चुनी गई ✓ (बदलें)", "Photo Selected ✓ (Change)").get(lang)
                            else bi("प्रतिनिधि की फ़ोटो अपलोड करें", "Pick Coordinator Photo").get(lang),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SkyAccent
                        )
                        Text(bi("मुखिया, सरपंच, प्रमुख या वार्ड सदस्य की फ़ोटो", "Portrait photo from phone gallery").get(lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(roleTypes) { rt ->
                        FilterChip(selected = roleType == rt, onClick = { roleType = rt }, label = { Text(rt.label.get(lang)) })
                    }
                }
            }
            item {
                OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text(bi("पूरा नाम", "Full Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            item {
                OutlinedTextField(
                    value = position,
                    onValueChange = { position = it; errorMsg = null },
                    label = { Text(bi("पद (जैसे: मुखिया, प्रमुख, सरपंच, वार्ड सदस्य 5)", "Position (e.g., Mukhiya, Pramukh, Sarpanch)").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it; errorMsg = null }, label = { Text(bi("मोबाइल नं.", "Contact Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = officeTiming, onValueChange = { officeTiming = it }, label = { Text(bi("मिलने का समय", "Office Hours").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item {
                OutlinedTextField(value = address, onValueChange = { address = it; errorMsg = null }, label = { Text(bi("पूरा पता / वार्ड / कार्यालय", "Full Address / Ward / Office").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            item {
                OutlinedTextField(value = responsibilities, onValueChange = { responsibilities = it }, label = { Text(bi("मुख्य ज़िम्मेदारी व कार्य", "Key Responsibilities").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            }
            item {
                OutlinedTextField(
                    value = managerUserId,
                    onValueChange = { managerUserId = it },
                    label = { Text(bi("यूज़र ID / Email (ऑटो रोल एक्सेस के लिए)", "User ID / Email (Auto Role Access)").get(lang)) },
                    placeholder = { Text("CHU-USR-1234 / email@gmail.com") },
                    singleLine = true,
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
                        if (name.isBlank() || position.isBlank() || phone.isBlank()) {
                            errorMsg = bi("कृपया नाम, पद और संपर्क नंबर भरें।", "Please fill name, position & contact number.").get(lang)
                        } else {
                            onAdd(photoUri, name, position, roleType, phone, address, officeTiming, responsibilities, managerUserId)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(bi("प्रतिनिधि सेव करें", "Save Coordinator").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditVillageStoreSheet(
    store: VillageStore,
    lang: AppLanguage,
    canAssignManager: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, StoreCategory, String, String, String, String, String, Boolean, Uri?, String?, String?) -> Unit
) {
    val cats = StoreCategory.entries.filter { it != StoreCategory.ALL }
    var ownerPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var photoUrl by remember(store.id) {
        mutableStateOf(
            store.ownerPhotoPath?.takeIf { it.startsWith("http", true) }.orEmpty()
        )
    }
    var category by remember(store.id) { mutableStateOf(store.category) }
    var storeName by remember(store.id) { mutableStateOf(store.storeName.get(lang)) }
    var ownerName by remember(store.id) { mutableStateOf(store.ownerName.get(lang)) }
    var phone by remember(store.id) { mutableStateOf(store.phone) }
    var address by remember(store.id) { mutableStateOf(store.address.get(lang)) }
    var timing by remember(store.id) { mutableStateOf(store.timing.get(lang)) }
    var itemsSummary by remember(store.id) { mutableStateOf(store.itemsSummary.get(lang)) }
    var hasDelivery by remember(store.id) { mutableStateOf(store.hasHomeDelivery) }
    var managerUserId by remember(store.id) { mutableStateOf(store.managerUserId) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ownerPhotoUri = uri
            photoUrl = ""
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(bi("✏️ दुकान जानकारी एडिट करें", "✏️ Edit Village Store").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(54.dp).clip(CircleShape).background(VillageGreenContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        val preview: Any? = when {
                            photoUrl.trim().startsWith("http", true) -> photoUrl.trim()
                            ownerPhotoUri != null -> ownerPhotoUri
                            !store.ownerPhotoPath.isNullOrBlank() -> if (store.ownerPhotoPath.startsWith("http", true)) store.ownerPhotoPath else File(store.ownerPhotoPath).takeIf { it.exists() }
                            else -> null
                        }
                        if (preview != null) {
                            AsyncImage(model = preview, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Filled.AddAPhoto, null, tint = VillageGreenPrimary)
                        }
                    }
                    Text(bi("मालिक की फ़ोटो बदलें (गैलरी)", "Change Owner Photo (Gallery)").get(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VillageGreenPrimary)
                }
            }
            item {
                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { photoUrl = it; if (it.isNotBlank()) ownerPhotoUri = null },
                    label = { Text(bi("या फ़ोटो लिंक (Image URL)", "Or Photo URL").get(lang)) },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) })
                    }
                }
            }
            item { OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text(bi("दुकान का नाम", "Store Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text(bi("मालिक का नाम", "Owner Name").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("मोबाइल नं.", "Mobile").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(bi("पता / चौक", "Address").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item { OutlinedTextField(value = timing, onValueChange = { timing = it }, label = { Text(bi("खुलने का समय", "Timing").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item { OutlinedTextField(value = itemsSummary, onValueChange = { itemsSummary = it }, label = { Text(bi("सामान / सेवाएं", "Items & Services").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(bi("होम डिलीवरी उपलब्ध", "Home Delivery Available").get(lang), style = MaterialTheme.typography.labelLarge)
                    Switch(checked = hasDelivery, onCheckedChange = { hasDelivery = it })
                }
            }
            if (canAssignManager) {
                item {
                    OutlinedTextField(
                        value = managerUserId,
                        onValueChange = { managerUserId = it },
                        label = { Text(bi("मालिक User ID / Email", "Owner User ID / Email").get(lang)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
            item {
                Button(
                    onClick = {
                        onSave(
                            storeName,
                            category,
                            ownerName,
                            phone,
                            address,
                            timing,
                            itemsSummary,
                            hasDelivery,
                            ownerPhotoUri,
                            photoUrl.takeIf { it.isNotBlank() },
                            if (canAssignManager) managerUserId else null
                        )
                    },
                    enabled = storeName.isNotBlank() && phone.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditVillageCoordinatorSheet(
    coordinator: VillageCoordinator,
    lang: AppLanguage,
    canAssignManager: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, CoordinatorRoleType, String, String, String, String, Uri?, String?, String?) -> Unit
) {
    val types = CoordinatorRoleType.entries.filter { it != CoordinatorRoleType.ALL }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var photoUrl by remember(coordinator.id) {
        mutableStateOf(
            coordinator.photoPath?.takeIf { it.startsWith("http", true) }.orEmpty()
        )
    }
    var name by remember(coordinator.id) { mutableStateOf(coordinator.name.get(lang)) }
    var position by remember(coordinator.id) { mutableStateOf(coordinator.position.get(lang)) }
    var roleType by remember(coordinator.id) { mutableStateOf(coordinator.roleType) }
    var phone by remember(coordinator.id) { mutableStateOf(coordinator.phone) }
    var address by remember(coordinator.id) { mutableStateOf(coordinator.address.get(lang)) }
    var officeTiming by remember(coordinator.id) { mutableStateOf(coordinator.officeTiming.get(lang)) }
    var responsibilities by remember(coordinator.id) { mutableStateOf(coordinator.responsibilities.get(lang)) }
    var managerUserId by remember(coordinator.id) { mutableStateOf(coordinator.managerUserId) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photoUri = uri
            photoUrl = ""
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(bi("✏️ प्रतिनिधि जानकारी एडिट करें", "✏️ Edit Village Coordinator").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(54.dp).clip(CircleShape).background(SkyContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        val preview: Any? = when {
                            photoUrl.trim().startsWith("http", true) -> photoUrl.trim()
                            photoUri != null -> photoUri
                            !coordinator.photoPath.isNullOrBlank() -> if (coordinator.photoPath.startsWith("http", true)) coordinator.photoPath else File(coordinator.photoPath).takeIf { it.exists() }
                            else -> null
                        }
                        if (preview != null) {
                            AsyncImage(model = preview, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Filled.AddAPhoto, null, tint = SkyAccent)
                        }
                    }
                    Text(bi("फ़ोटो बदलें (गैलरी)", "Change Photo (Gallery)").get(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SkyAccent)
                }
            }
            item {
                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { photoUrl = it; if (it.isNotBlank()) photoUri = null },
                    label = { Text(bi("या फ़ोटो लिंक (Image URL)", "Or Photo URL").get(lang)) },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(types) { t ->
                        FilterChip(selected = roleType == t, onClick = { roleType = t }, label = { Text(t.label.get(lang)) })
                    }
                }
            }
            item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(bi("पूरा नाम", "Full Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = position, onValueChange = { position = it }, label = { Text(bi("पद (मुखिया / सरपंच)", "Position").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(bi("मोबाइल नं.", "Mobile").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(bi("पता / कार्यालय", "Address / Office").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item { OutlinedTextField(value = officeTiming, onValueChange = { officeTiming = it }, label = { Text(bi("मिलने का समय", "Office Timing").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            item { OutlinedTextField(value = responsibilities, onValueChange = { responsibilities = it }, label = { Text(bi("जिम्मेदारियाँ", "Responsibilities").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
            if (canAssignManager) {
                item {
                    OutlinedTextField(
                        value = managerUserId,
                        onValueChange = { managerUserId = it },
                        label = { Text(bi("प्रतिनिधि User ID / Email", "Representative User ID / Email").get(lang)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
            item {
                Button(
                    onClick = {
                        onSave(
                            name,
                            position,
                            roleType,
                            phone,
                            address,
                            officeTiming,
                            responsibilities,
                            photoUri,
                            photoUrl.takeIf { it.isNotBlank() },
                            if (canAssignManager) managerUserId else null
                        )
                    },
                    enabled = name.isNotBlank() && phone.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
