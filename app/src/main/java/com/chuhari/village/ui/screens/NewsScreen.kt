package com.chuhari.village.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.*
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(
    uiState: VillageUiState,
    onPostNews: (String, String, NewsCategory, String, String, String, String) -> NewsItem = { t, b, c, a, s, p, l ->
        NewsItem("tmp", bi(t, t), bi(b, b), bi(b, b), c, bi("", ""), bi(a, a), false, s, p, l)
    },
    onUpdateNews: (String, String, String, NewsCategory, String, String, String) -> Boolean = { _, _, _, _, _, _, _ -> false },
    onDeleteNews: (String) -> Boolean = { false },
    onRequireLogin: (BiText) -> Unit = {}
) {
    val lang = uiState.language
    val context = LocalContext.current
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN
    val isPrivilegedEditor = uiState.isAdminRole || uiState.isMukhiyaAccess

    var selectedCategory by remember { mutableStateOf(NewsCategory.ALL) }
    var readingItem by remember { mutableStateOf<NewsItem?>(null) }
    var editingNews by remember { mutableStateOf<NewsItem?>(null) }
    var deletingNews by remember { mutableStateOf<NewsItem?>(null) }
    var showPostSheet by remember { mutableStateOf(false) }

    val filtered = remember(uiState.news, selectedCategory) {
        if (selectedCategory == NewsCategory.ALL) uiState.news
        else uiState.news.filter { it.category == selectedCategory }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (uiState.isGuest) {
                        onRequireLogin(bi("समाचार या सूचना पोस्ट करने", "posting village news"))
                    } else {
                        showPostSheet = true
                    }
                },
                containerColor = MarigoldSecondary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.EditNote, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = bi("न्यूज़ / पोस्ट डालें", "Post News / Notice").get(lang),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { scaffoldPad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(bottom = scaffoldPad.calculateBottomPadding())
        ) {
            val breakingCount = remember(uiState.news) { uiState.news.count { it.isBreaking } }
            val vacancyCount = remember(uiState.news) { uiState.news.count { it.category == NewsCategory.VACANCY } }
            AuroraScreenHeader(
                title = bi("चुहड़ी समाचार व सूचना", "Chuhari News & Board").get(lang),
                subtitle = bi("गाँव की खबर, वेकेंसी व दुकान सेवा — कोई भी पोस्ट करें!", "Local news, jobs & shop updates — open for everyone!").get(lang),
                badgeText = "${uiState.news.size} ${bi("पोस्ट", "Posts").get(lang)}",
                gradientColors = listOf(AuroraNavy, Color(0xFF11324D), AuroraTeal),
                orbAccent = AuroraMint,
                bottomContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStatPill(
                            value = "${uiState.news.size}",
                            label = bi("कुल समाचार", "Total").get(lang),
                            accent = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "$breakingCount",
                            label = bi("ज़रूरी नोटिस", "Notices").get(lang),
                            accent = Color(0xFFFDE68A),
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatPill(
                            value = "$vacancyCount",
                            label = bi("वेकेंसी / जॉब", "Vacancies").get(lang),
                            accent = Color(0xFF6EE7B7),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Friendly Open-Posting Invite Strip
                item {
                    Surface(
                        onClick = {
                            if (uiState.isGuest) {
                                onRequireLogin(bi("समाचार या सूचना पोस्ट करने", "posting village news"))
                            } else {
                                showPostSheet = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = VillageGreenContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, VillageGreenPrimary.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconCircleBadge(Icons.Filled.Campaign, VillageGreenPrimary, Color.White, 42)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bi("वेकेंसी, दुकान सेवा या कोई खबर डालनी है?", "Have a vacancy, shop service or local news?").get(lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = VillageGreenDark
                                )
                                Text(
                                    text = bi("जैसे: जन्म प्रमाण पत्र, ऑनलाइन फॉर्म, नौकरी — यहाँ टैप करके पोस्ट करें", "e.g., Birth certificate, job hiring, shop offer — tap to post").get(lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VillageGreenDark.copy(alpha = 0.85f)
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, null, tint = VillageGreenDark)
                        }
                    }
                }

                // Category Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(NewsCategory.entries) { cat ->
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
                                Icon(Icons.Filled.Newspaper, null, tint = TileNewsFg, modifier = Modifier.size(40.dp))
                                Text(
                                    text = bi("अभी कोई समाचार या सूचना पोस्ट नहीं हुई है", "No news or notices posted yet").get(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = bi("कोई भी ग्रामवासी नौकरी, वैकेंसी, दुकान सेवा या गाँव की खबर यहाँ पोस्ट कर सकता है।", "Anyone can post jobs, shop services, certificates, or village news here.").get(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(filtered, key = { it.id }) { item ->
                    val (pillBg, pillFg) = when (item.category) {
                        NewsCategory.ALERT -> EmergencyContainer to EmergencyCrimson
                        NewsCategory.VACANCY -> SkyContainer to SkyAccent
                        NewsCategory.SHOP_SERVICE -> TileSchoolBg to TileSchoolFg
                        else -> VillageGreenContainer to VillageGreenDark
                    }

                    Surface(
                        onClick = { readingItem = item },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            if (item.isBreaking) 1.2.dp else 0.8.dp,
                            if (item.isBreaking) MarigoldSecondary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                        )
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
                                    StatusPill(item.category.label.get(lang), pillBg, pillFg)
                                    if (item.isBreaking) {
                                        StatusPill(bi("मुख्य खबर", "BREAKING").get(lang), MarigoldSecondary, Color.White)
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = item.dateLabel.get(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val isPoster = uiState.session != null && (
                                        item.author.hi.equals(uiState.session.name.trim(), ignoreCase = true) ||
                                            (uiState.session.phone.isNotBlank() && item.contactPhone.trim() == uiState.session.phone.trim())
                                        )
                                    if (isPrivilegedEditor || isPoster) {
                                        IconButton(
                                            onClick = { editingNews = item },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit News", tint = VillageGreenPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (isSuperAdmin) {
                                        IconButton(
                                            onClick = { deletingNews = item },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete News", tint = EmergencyCrimson, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                            }

                            Text(
                                text = item.title.get(lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.summary.get(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Shop Name, Location & Contact strip if provided
                            if (item.shopOrOrgName.isNotBlank() || item.location.isNotBlank()) {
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
                                        if (item.shopOrOrgName.isNotBlank()) {
                                            Text(
                                                text = "🏪 ${item.shopOrOrgName}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (item.location.isNotBlank()) {
                                            Text(
                                                text = "📍 ${item.location}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            if (item.contactPhone.isNotBlank()) {
                                QuickContactButtons(
                                    callLabel = bi("कॉल करें", "Call").get(lang),
                                    whatsappLabel = "WhatsApp",
                                    onCall = { dialPhone(context, item.contactPhone) },
                                    onWhatsApp = {
                                        openWhatsApp(
                                            context,
                                            item.contactPhone,
                                            "नमस्ते ${item.author.hi}, मैंने चुहड़ी गाँव ऐप न्यूज़ में '${item.title.hi}' देखा। कृपया जानकारी दें।"
                                        )
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = item.author.get(lang),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val extra = buildString {
                                            if (item.shopOrOrgName.isNotBlank()) append("\n🏪 ${item.shopOrOrgName}")
                                            if (item.location.isNotBlank()) append("\n📍 ${item.location}")
                                            if (item.contactPhone.isNotBlank()) append("\n📞 ${item.contactPhone}")
                                        }
                                        shareText(
                                            context,
                                            item.title.get(lang),
                                            "${item.title.get(lang)}\n\n${item.fullBody.get(lang)}$extra\n\n— Chuhari Village App"
                                        )
                                    }
                                ) {
                                    Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(bi("शेयर करें", "Share").get(lang))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingNews?.let { target ->
        val selectableCats = NewsCategory.entries.filter { it != NewsCategory.ALL }
        var category by remember(target.id) { mutableStateOf(target.category) }
        var title by remember(target.id) { mutableStateOf(target.title.get(lang)) }
        var details by remember(target.id) { mutableStateOf(target.fullBody.get(lang)) }
        var shopOrOrgName by remember(target.id) { mutableStateOf(target.shopOrOrgName) }
        var contactPhone by remember(target.id) { mutableStateOf(target.contactPhone) }
        var location by remember(target.id) { mutableStateOf(target.location) }

        ModalBottomSheet(onDismissRequest = { editingNews = null }) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Text(bi("✏️ समाचार / सूचना एडिट करें", "✏️ Edit News / Notice").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectableCats) { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) })
                        }
                    }
                }
                item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(bi("शीर्षक", "Title").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(bi("पूरी जानकारी", "Full Details").get(lang)) }, minLines = 3, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item { OutlinedTextField(value = shopOrOrgName, onValueChange = { shopOrOrgName = it }, label = { Text(bi("दुकान / संस्था का नाम", "Shop / Organization").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text(bi("फ़ोन नं.", "Phone").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(bi("स्थान", "Location").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                }
                item {
                    Button(
                        onClick = {
                            if (onUpdateNews(target.id, title, details, category, shopOrOrgName, contactPhone, location)) {
                                editingNews = null
                                Toast.makeText(context, bi("समाचार अपडेट हो गया ✓", "News updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = title.isNotBlank() && details.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) { Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    deletingNews?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = target.title.get(lang),
            lang = lang,
            onDismiss = { deletingNews = null },
            onConfirm = {
                onDeleteNews(target.id)
                deletingNews = null
                Toast.makeText(context, bi("समाचार हटाया गया ✓", "News deleted ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Post Community News / Vacancy / Shop Notice Sheet (OPEN TO ALL USERS)
    if (showPostSheet) {
        PostVillageNewsSheet(
            lang = lang,
            defaultName = uiState.session?.name.orEmpty(),
            defaultPhone = uiState.session?.phone.orEmpty(),
            onDismiss = { showPostSheet = false },
            onPublish = { title, body, cat, posterName, shopName, phone, loc ->
                onPostNews(title, body, cat, posterName, shopName, phone, loc)
                showPostSheet = false
                Toast.makeText(
                    context,
                    bi("आपकी न्यूज़ / सूचना पब्लिश हो गई! ✓", "Your news / notice has been published! ✓").get(lang),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    // Full Article Reader Sheet
    readingItem?.let { news ->
        ModalBottomSheet(onDismissRequest = { readingItem = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(news.category.label.get(lang), VillageGreenContainer, VillageGreenDark)
                    Text(news.dateLabel.get(lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(news.title.get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${bi("पोस्टकर्ता", "Posted by").get(lang)}: ${news.author.get(lang)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

                if (news.shopOrOrgName.isNotBlank() || news.location.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (news.shopOrOrgName.isNotBlank()) {
                                Text("🏪 ${news.shopOrOrgName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            if (news.location.isNotBlank()) {
                                Text("📍 ${news.location}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (news.contactPhone.isNotBlank()) {
                                Text("📞 ${news.contactPhone}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = VillageGreenPrimary)
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text(news.fullBody.get(lang), style = MaterialTheme.typography.bodyLarge)

                if (news.contactPhone.isNotBlank()) {
                    QuickContactButtons(
                        callLabel = bi("सीधा कॉल करें", "Call Now").get(lang),
                        whatsappLabel = "WhatsApp",
                        onCall = { dialPhone(context, news.contactPhone) },
                        onWhatsApp = {
                            openWhatsApp(context, news.contactPhone, "नमस्ते ${news.author.hi}, मैंने चुहड़ी गाँव ऐप पर '${news.title.hi}' देखा।")
                        }
                    )
                }

                Button(
                    onClick = {
                        shareText(
                            context,
                            news.title.get(lang),
                            "${news.title.get(lang)}\n\n${news.fullBody.get(lang)}\n\n— Chuhari Village App"
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Share, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("गाँव के लोगों के साथ शेयर करें", "Share with Villagers").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostVillageNewsSheet(
    lang: AppLanguage,
    defaultName: String,
    defaultPhone: String,
    onDismiss: () -> Unit,
    onPublish: (String, String, NewsCategory, String, String, String, String) -> Unit
) {
    val selectableCats = NewsCategory.entries.filter { it != NewsCategory.ALL }
    var category by remember { mutableStateOf(NewsCategory.SHOP_SERVICE) }
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var shopOrOrgName by remember { mutableStateOf("") }
    var posterName by remember { mutableStateOf(defaultName) }
    var contactPhone by remember { mutableStateOf(defaultPhone) }
    var location by remember { mutableStateOf("") }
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
                    text = bi("गाँव न्यूज़ / वेकेंसी / दुकान सूचना डालें", "Post News, Vacancy or Shop Service").get(lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = bi("कोई भी ग्रामवासी या दुकानदार नौकरी, प्रमाण-पत्र सेवा या ज़रूरी सूचना पोस्ट कर सकता है।", "Any villager or shopkeeper can share jobs, document services or local updates.").get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectableCats) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label.get(lang)) }
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text(bi("शीर्षक / मुख्य खबर (🎙️ बोल कर लिखें)", "Headline / Title (🎙️ Speak)").get(lang)) },
                    placeholder = { Text(bi("जैसे: जन्म प्रमाण पत्र बनवाएं / दुकान में हेल्पर वेकेंसी", "e.g., Birth Certificate Service / Shop Helper Vacancy").get(lang)) },
                    trailingIcon = {
                        VoiceMicIconButton(
                            language = lang,
                            promptHi = "खबर या सूचना का शीर्षक बोलिए...",
                            promptEn = "Speak news headline...",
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
            }
            item {
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it; errorMsg = null },
                    label = { Text(bi("पूरी जानकारी (🎙️ बोल कर लिखें)", "Full Details (🎙️ Speak)").get(lang)) },
                    trailingIcon = {
                        VoiceMicIconButton(
                            language = lang,
                            promptHi = "पूरी जानकारी बोल कर लिखिए...",
                            promptEn = "Speak full details...",
                            onResult = { spoken ->
                                details = if (details.isBlank()) spoken else "$details $spoken"
                                errorMsg = null
                            }
                        )
                    },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = shopOrOrgName,
                    onValueChange = { shopOrOrgName = it },
                    label = { Text(bi("दुकान / संस्था का नाम (वैकल्पिक)", "Shop / CSC / Organization Name (Optional)").get(lang)) },
                    placeholder = { Text(bi("जैसे: डिजिटल चुहड़ी CSC / गुप्ता किराना स्टोर", "e.g., Digital Chuhari CSC / Gupta Store").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = posterName,
                        onValueChange = { posterName = it; errorMsg = null },
                        label = { Text(bi("आपका नाम", "Your Name").get(lang)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text(bi("संपर्क नंबर", "Contact Phone").get(lang)) },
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
                    label = { Text(bi("स्थान / दुकान का पता", "Location / Shop Address").get(lang)) },
                    placeholder = { Text(bi("जैसे: चुहड़ी चौक, पंचायत भवन के सामने", "e.g., Chuhari Chowk, Opp. Panchayat Bhawan").get(lang)) },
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
                        if (title.isBlank() || details.isBlank() || posterName.isBlank()) {
                            errorMsg = bi("कृपया शीर्षक, पूरी जानकारी और अपना नाम लिखें।", "Please fill headline, full details & your name.").get(lang)
                        } else {
                            onPublish(title, details, category, posterName, shopOrOrgName, contactPhone, location)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(Icons.Filled.Publish, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("न्यूज़ पब्लिश करें", "Publish News").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
