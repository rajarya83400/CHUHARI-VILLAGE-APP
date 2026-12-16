package com.chuhari.village.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.Login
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chuhari.village.model.AppLanguage
import com.chuhari.village.model.UserRole
import com.chuhari.village.model.VehicleApprovalStatus
import com.chuhari.village.model.VillageAd
import com.chuhari.village.model.bi
import com.chuhari.village.ui.components.*
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState
import kotlinx.coroutines.delay
import java.io.File
import java.util.Calendar

private val HomeHeroGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF0B132B), // Deep Midnight Navy
        Color(0xFF102A43), // Modern Slate Blue
        Color(0xFF0F4C5C)  // Luxury Ocean Teal
    )
)
private val HomeHeroShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
private val HomeTileShape = RoundedCornerShape(16.dp)
private val HomeTileIconShape = RoundedCornerShape(14.dp)

@Immutable
private data class QuickServiceTile(
    val titleHi: String,
    val titleEn: String,
    val icon: ImageVector,
    val gradStart: Color,
    val gradEnd: Color,
    val tintBg: Color,
    val route: String
) {
    val iconBrush: Brush = Brush.linearGradient(listOf(gradStart, gradEnd))
    val borderColor: Color = gradStart.copy(alpha = 0.24f)
}

// Hoisted top-level constant (zero per-recomposition allocation!)
private val homeQuickTiles = listOf(
    QuickServiceTile("गाड़ी बुकिंग", "Travel", Icons.Filled.DirectionsCar, Color(0xFF1E88E5), Color(0xFF0D47A1), Color(0xFFEBF5FF), "travel"),
    QuickServiceTile("स्कूल", "Schools", Icons.Filled.School, Color(0xFF8E24AA), Color(0xFF4A148C), Color(0xFFF9EEFC), "schools"),
    QuickServiceTile("कोचिंग", "Coaching", Icons.AutoMirrored.Filled.MenuBook, Color(0xFF039BE5), Color(0xFF01579B), Color(0xFFE8F7FE), "coaching"),
    QuickServiceTile("शिकायत", "Complaints", Icons.Filled.Campaign, Color(0xFFF4511E), Color(0xFFBF360C), Color(0xFFFFF1EC), "complaints"),
    QuickServiceTile("समाचार", "News", Icons.Filled.Newspaper, Color(0xFF2E7D32), Color(0xFF1B5E20), Color(0xFFEDF7EE), "news"),
    QuickServiceTile("गैलरी", "Gallery", Icons.Filled.PhotoLibrary, Color(0xFF5E35B1), Color(0xFF311B92), Color(0xFFF2EEFC), "gallery"),
    QuickServiceTile("स्टोर्स", "Stores", Icons.Filled.Store, Color(0xFF00897B), Color(0xFF004D40), Color(0xFFE6F7F5), "stores"),
    QuickServiceTile("प्रतिनिधि", "Leaders", Icons.Filled.Groups, Color(0xFF1976D2), Color(0xFF0A376E), Color(0xFFEBF3FC), "coordinators"),
    QuickServiceTile("फर्नीचर", "Furniture", Icons.Filled.Chair, Color(0xFF8D4E23), Color(0xFF4E2A14), Color(0xFFFFF4EB), "furniture"),
    QuickServiceTile("आपातकाल", "Emergency", Icons.Filled.LocalHospital, Color(0xFFE53935), Color(0xFFB71C1C), Color(0xFFFFEEEF), "emergency"),
    QuickServiceTile("मिस्त्री", "Mistri", Icons.Filled.Build, Color(0xFF00838F), Color(0xFF004D55), Color(0xFFE6F8FA), "mistri"),
    QuickServiceTile("बाज़ार", "Bazaar", Icons.Filled.Storefront, Color(0xFFD81B60), Color(0xFF880E4F), Color(0xFFFEEBF2), "bazaar")
)

private val homeQuickTileRows = homeQuickTiles.chunked(4)

private data class GlobalSearchHit(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryLabel: String,
    val route: String,
    val icon: ImageVector,
    val accent: Color,
    val phone: String? = null
)

private val searchTileKeywords: Map<String, String> = mapOf(
    "travel" to "गाड़ी बुकिंग auto car scorpio bolero tractor bus cab driver travel taxi gadi",
    "schools" to "स्कूल विद्यालय शिक्षा school primary high academy principal",
    "coaching" to "कोचिंग ट्यूशन coaching tuition class topper admission board exam",
    "complaints" to "शिकायत समस्या complaint issue road water electricity bijli nali sadak mukhiya",
    "news" to "समाचार न्यूज़ नोटिस वेकेंसी news notice vacancy job csc jankari",
    "gallery" to "गैलरी फ़ोटो photo gallery event function chhath festival",
    "stores" to "स्टोर्स दुकान किराना store shop kirana medical hardware",
    "coordinators" to "प्रतिनिधि मुखिया सरपंच प्रमुख leader coordinator mukhiya sarpanch ward",
    "furniture" to "फर्नीचर पलंग अलमारी सोफा rk furniture steel wood bed sofa almirah",
    "emergency" to "आपातकाल पुलिस एम्बुलेंस अस्पताल emergency sos police ambulance hospital fire 108 112",
    "mistri" to "मिस्त्री बिजली प्लंबर बढ़ई mistri electrician plumber carpenter mechanic technician",
    "bazaar" to "बाज़ार खरीद बिक्री bazaar buy sell market tractor cow bike"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: VillageUiState,
    onToggleLanguage: () -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit = {},
    onUploadAdBanner: (Uri, String) -> Boolean = { _, _ -> false },
    onUploadAdBannerUrl: (String, String) -> Boolean = { _, _ -> false },
    onDeleteAdBanner: (String) -> Boolean = { false },
    onPostMukhiyaNotice: (String, String) -> Unit = { _, _ -> },
    onRefreshWeather: () -> Unit = {},
    onEnsureSearchLoaded: () -> Unit = {},
    onBackToAdminPanel: (() -> Unit)? = null
) {
    val lang = uiState.language
    val context = LocalContext.current
    val role = uiState.currentRole
    var showUploadAdSheet by remember { mutableStateOf(false) }
    var showMukhiyaNoticeSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val trimmedQuery = searchQuery.trim()
    LaunchedEffect(trimmedQuery.isNotEmpty()) {
        if (trimmedQuery.isNotEmpty()) {
            onEnsureSearchLoaded()
        }
    }

    val searchHits = remember(
        trimmedQuery,
        lang,
        uiState.vehicles,
        uiState.schools,
        uiState.coachingCenters,
        uiState.villageStores,
        uiState.villageCoordinators,
        uiState.serviceProviders,
        uiState.furnitureProducts,
        uiState.news,
        uiState.complaints,
        uiState.bazaarItems,
        uiState.villageDoctors,
        uiState.emergencyContacts
    ) {
        if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            buildGlobalSearchResults(trimmedQuery, lang, uiState)
        }
    }

    val breakingNews = remember(uiState.news) {
        uiState.news.firstOrNull()
    }
    val previewNews = remember(uiState.news) { uiState.news.take(3) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. TRENDING MODERN AURORA HERO HEADER + GLASS WEATHER + INTEGRATED VOICE SEARCH BAR
        item(key = "home_hero", contentType = "hero") {
            val hourOfDay = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
            val timeGreeting = when (hourOfDay) {
                in 5..11 -> bi("सुप्रभात", "Good Morning")
                in 12..16 -> bi("शुभ दोपहर", "Good Afternoon")
                in 17..20 -> bi("शुभ संध्या", "Good Evening")
                else -> bi("शुभ रात्रि", "Good Night")
            }
            val displayName = if (uiState.isGuest) {
                bi("मेहमान", "Guest").get(lang)
            } else {
                uiState.session?.name?.takeIf { it.isNotBlank() } ?: bi("चुहड़ी ग्रामवासी", "Chuhari Resident").get(lang)
            }
            val avatarInitial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "च"

            val roleBadgeText = when {
                uiState.isGuest -> bi("मेहमान", "Guest").get(lang)
                role == UserRole.SUPER_ADMIN -> bi("👑 सुपर एडमिन", "👑 Super Admin").get(lang)
                role == UserRole.ADMIN -> bi("🛡️ एडमिन", "🛡️ Admin").get(lang)
                role == UserRole.MUKHIYA -> bi("🏛️ मुखिया", "🏛️ Mukhiya").get(lang)
                else -> bi("✓ ग्रामवासी", "✓ Resident").get(lang)
            }
            val roleBadgeBg = when {
                role == UserRole.SUPER_ADMIN -> Color(0xFFF59E0B).copy(alpha = 0.24f)
                role == UserRole.ADMIN -> Color(0xFF38BDF8).copy(alpha = 0.24f)
                role == UserRole.MUKHIYA -> Color(0xFFF97316).copy(alpha = 0.26f)
                else -> Color(0xFF34D399).copy(alpha = 0.22f)
            }
            val roleBadgeFg = when {
                role == UserRole.SUPER_ADMIN -> Color(0xFFFDE68A)
                role == UserRole.ADMIN -> Color(0xFFBAE6FD)
                role == UserRole.MUKHIYA -> Color(0xFFFED7AA)
                else -> Color(0xFFA7F3D0)
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HomeHeroShape)
                        .background(HomeHeroGradient)
                ) {
                    // Ultra-fast flat-alpha ambient accent circles (0 radial shader cost on GPU!)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 50.dp, y = (-30).dp)
                            .size(175.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF38BDF8).copy(alpha = 0.14f))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = (-40).dp, y = 40.dp)
                            .size(165.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B).copy(alpha = 0.12f))
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Row 1: Location & Greeting Micro-bar + Compact Action Pills (SOS, Language, Logout)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${bi("चुहड़ी, प. चंपारण", "Chuhari, W. Champaran").get(lang)} • ${timeGreeting.get(lang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.82f),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Sleek SOS Capsule Pill
                                Surface(
                                    onClick = { onNavigate("emergency") },
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFEF4444),
                                    border = BorderStroke(
                                        1.dp,
                                        Color(0xFFFCA5A5).copy(alpha = 0.6f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Emergency,
                                            contentDescription = "SOS",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "SOS",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                }

                                // Compact Glass Language Toggle
                                Surface(
                                    onClick = onToggleLanguage,
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        Color.White.copy(alpha = 0.24f)
                                    )
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.HINDI) "EN" else "हिंदी",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                // Compact Glass Logout/Login Circle Button
                                Surface(
                                    onClick = onLogout,
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        Color.White.copy(alpha = 0.24f)
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.size(28.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isGuest) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = if (uiState.isGuest) "Login" else "Logout",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Row 2: Modern Identity Profile Header + Glass Live Weather Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Glowing Gradient Avatar Ring (tap -> Profile)
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFF59E0B))
                                        )
                                    )
                                    .clickable { onNavigate("profile") }
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(Color(0xFF102A43)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = avatarInitial,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = roleBadgeBg,
                                    border = BorderStroke(
                                        0.8.dp,
                                        roleBadgeFg.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Text(
                                        text = roleBadgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = roleBadgeFg,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // Compact Frosted Glass Live Weather Pill
                            val liveWeather = uiState.weather
                            val weatherIcon = when {
                                liveWeather == null -> Icons.Filled.WbSunny
                                liveWeather.weatherCode in 95..99 -> Icons.Filled.Thunderstorm
                                liveWeather.weatherCode in 51..82 -> Icons.Filled.WaterDrop
                                liveWeather.weatherCode in 2..48 -> Icons.Filled.Cloud
                                !liveWeather.isDay -> Icons.Filled.NightsStay
                                else -> Icons.Filled.WbSunny
                            }
                            Surface(
                                onClick = onRefreshWeather,
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    0.9.dp,
                                    Color.White.copy(alpha = 0.22f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    if (uiState.isWeatherLoading && liveWeather == null) {
                                        CircularProgressIndicator(
                                            color = Color(0xFFFDE68A),
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = weatherIcon,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE68A),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (liveWeather != null) {
                                                "${kotlin.math.round(liveWeather.temperatureC).toInt()}°C"
                                            } else {
                                                "--°C"
                                            },
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (liveWeather != null) {
                                                "💧${liveWeather.rainChancePercent}% • ${liveWeather.condition.get(lang)}"
                                            } else {
                                                bi("लाइव मौसम", "Live").get(lang)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.80f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 92.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Row 3: Integrated Floating White Pill Search Bar + 🎙️ Voice Input
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(22.dp),
                            placeholder = {
                                Text(
                                    text = bi(
                                        "खोजें: गाड़ी, स्कूल, कोचिंग, दुकान, मिस्त्री...",
                                        "Search: Travel, Schools, Stores, Mistri..."
                                    ).get(lang),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF64748B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = Color(0xFF0F4C5C)
                                )
                            },
                            trailingIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Clear",
                                                tint = Color(0xFF64748B),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0F4C5C).copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        VoiceMicIconButton(
                                            language = lang,
                                            promptHi = "क्या खोजना है? बोलिए... (जैसे: स्कूल, ऑटो, मिस्त्री, दुकान)",
                                            promptEn = "Speak to search (e.g., School, Auto, Mistri, Store)...",
                                            tint = Color(0xFF0F4C5C),
                                            onResult = { spoken -> searchQuery = spoken }
                                        )
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedBorderColor = Color(0xFF38BDF8),
                                unfocusedBorderColor = Color.Transparent
                            )
                        )
                    }
                }

                // Instant Multi-Section Search Results Dropdown Card
                if (trimmedQuery.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, Color(0xFF0F4C5C).copy(alpha = 0.28f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bi(
                                        "खोज परिणाम (${searchHits.size})",
                                        "Search Results (${searchHits.size})"
                                    ).get(lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F4C5C)
                                )
                                Text(
                                    text = bi("बंद करें", "Clear").get(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { searchQuery = "" }
                                )
                            }

                            if (searchHits.isEmpty()) {
                                Text(
                                    text = bi(
                                        "\"$trimmedQuery\" से जुड़ा कोई परिणाम नहीं मिला। कृपया दूसरे शब्द से खोजें।",
                                        "No results found for \"$trimmedQuery\". Try another keyword."
                                    ).get(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            } else {
                                searchHits.forEachIndexed { idx, hit ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                searchQuery = ""
                                                onNavigate(hit.route)
                                            }
                                            .padding(horizontal = 6.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(hit.accent.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(hit.icon, null, tint = hit.accent, modifier = Modifier.size(20.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = hit.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${hit.categoryLabel} • ${hit.subtitle}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!hit.phone.isNullOrBlank()) {
                                            IconButton(
                                                onClick = { dialPhone(context, hit.phone) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Call,
                                                    contentDescription = "Call",
                                                    tint = VillageGreenPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            Icon(
                                                Icons.Filled.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (idx < searchHits.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1.5 Back to Admin Panel Strip (ONLY when active Admin / Super Admin clicked "Change to Normal User")
        if (onBackToAdminPanel != null && uiState.isAdminRole) {
            item {
                Surface(
                    onClick = onBackToAdminPanel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF283593)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, null, tint = Color(0xFFFFD54F))
                        Text(
                            text = bi("एडमिन पैनल पर वापस जाएं (Back to Admin Panel)", "Back to Admin Control Panel").get(lang),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ChevronRight, null, tint = Color.White)
                    }
                }
            }
        }

        // 1.6 MUKHIYA SPECIAL HOME DESK (Complaints Action + Post Official Notice + Open Full Mukhiya Dashboard!)
        if (uiState.isMukhiyaAccess) {
            val openCount = uiState.complaints.count { it.status != com.chuhari.village.model.ComplaintStatus.RESOLVED }
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.3.dp, MarigoldSecondary.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconCircleBadge(Icons.Filled.AccountBalance, MarigoldContainer, MarigoldSecondary, 40)
                                Column {
                                    Text(
                                        text = bi("मुखिया जी कार्य डेस्क 🏛️", "Mukhiya Quick Desk 🏛️").get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = bi("सीधे यहीं से शिकायत पर एक्शन लें या नोटिस डालें", "Manage complaints & publish official notices").get(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onNavigate("mukhiya_dashboard") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B4F3E)),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Icon(Icons.Filled.DashboardCustomize, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = bi("मुखिया डैशबोर्ड खोलें →", "Open Mukhiya Dashboard →").get(lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onNavigate("complaints") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VillageGreenDark),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Filled.Gavel, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "${bi("शिकायतें", "Complaints").get(lang)} ($openCount)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = { showMukhiyaNoticeSheet = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MarigoldSecondary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Filled.Campaign, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = bi("नोटिस पोस्ट करें", "Post Notice").get(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Breaking Village Notice Banner
        if (breakingNews != null) {
            item(key = "home_breaking", contentType = "breaking") {
                Surface(
                    onClick = { onNavigate("news") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MarigoldContainer,
                    border = BorderStroke(1.dp, MarigoldSecondary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MarigoldSecondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.NotificationsActive, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bi("ज़रूरी गाँव सूचना • अभी देखें", "URGENT VILLAGE NOTICE").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MarigoldSecondary
                            )
                            Text(
                                text = breakingNews.title.get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF3E1C00),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MarigoldSecondary)
                    }
                }
            }
        }

        // 3. Attractive 4x3 Village Services Matrix Card (lightweight non-nested tiles + pre-allocated brushes!)
        item(key = "home_services_grid", contentType = "services_grid") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = bi("गाँव की सभी सेवाएं ✨", "Village Services ✨").get(lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = bi("1 टैप में हर सुविधा का लाभ उठाएं", "Tap any service for instant access").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = bi("12 सेवाएं", "12 Services").get(lang),
                            backgroundColor = VillageGreenContainer,
                            contentColor = VillageGreenDark
                        )
                    }

                    homeQuickTileRows.forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(HomeTileShape)
                                        .background(tile.tintBg)
                                        .border(0.9.dp, tile.borderColor, HomeTileShape)
                                        .clickable { onNavigate(tile.route) }
                                        .padding(vertical = 11.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(HomeTileIconShape)
                                            .background(tile.iconBrush),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tile.icon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }
                                    Text(
                                        text = if (lang == AppLanguage.HINDI) tile.titleHi else tile.titleEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = tile.gradEnd
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Live Activity Strip
        item(key = "home_activity_strip", contentType = "activity_strip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = { onNavigate("travel") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = TileTravelBg
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.LocalTaxi, null, tint = TileTravelFg, modifier = Modifier.size(26.dp))
                        Column {
                            Text(
                                text = "${uiState.bookings.size} ${bi("बुकिंग", "Bookings").get(lang)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TileTravelFg
                            )
                            Text(
                                text = bi("गाड़ी बुक करें", "Book a ride").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = TileTravelFg.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Surface(
                    onClick = { onNavigate("complaints") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = TileComplaintBg
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.FactCheck, null, tint = TileComplaintFg, modifier = Modifier.size(26.dp))
                        Column {
                            Text(
                                text = "${uiState.complaints.size} ${bi("शिकायतें", "Issues").get(lang)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TileComplaintFg
                            )
                            Text(
                                text = if (uiState.canManageComplaints) bi("एक्शन लें", "Take Action").get(lang)
                                else bi("स्टेटस देखें", "Track status").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = TileComplaintFg.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // 5. IMAGE-ONLY ADS SECTION (Right above Latest Village News — Super Admin can upload/delete)
        if (uiState.villageAds.isNotEmpty() || uiState.canManageAds) {
            item(key = "home_ads_carousel", contentType = "ads") {
                ImageOnlyAdsCarousel(
                    ads = uiState.villageAds,
                    lang = lang,
                    canManageAds = uiState.canManageAds,
                    onAddAdClick = { showUploadAdSheet = true },
                    onDeleteAd = { adId ->
                        onDeleteAdBanner(adId)
                        Toast.makeText(context, bi("विज्ञापन हटाया गया", "Ad removed").get(lang), Toast.LENGTH_SHORT).show()
                    },
                    onAdTap = { ad ->
                        if (ad.phone.isNotBlank()) {
                            dialPhone(context, ad.phone)
                        }
                    }
                )
            }
        }

        // 6. Latest Village News Preview
        item(key = "home_news_header", contentType = "section_header") {
            SectionHeader(
                title = bi("ताज़ा गाँव समाचार", "Latest Village News").get(lang),
                actionLabel = bi("सभी देखें", "See All").get(lang),
                onActionClick = { onNavigate("news") },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (uiState.news.isEmpty()) {
            item {
                Surface(
                    onClick = { onNavigate("news") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconCircleBadge(Icons.Filled.Newspaper, TileNewsBg, TileNewsFg, 44)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bi("अभी कोई गाँव समाचार नहीं है", "No Village News Yet").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi("नौकरी, दुकान सेवा या गाँव की खबर पोस्ट करने के लिए टैप करें", "Tap to post the first village news, job or shop service").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        items(previewNews, key = { it.id }) { news ->
            Surface(
                onClick = { onNavigate("news") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = news.category.label.get(lang),
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = news.dateLabel.get(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = news.title.get(lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = news.summary.get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 7. Quick 1-Tap Emergency Strip
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = EmergencyContainer,
                border = BorderStroke(1.dp, EmergencyCrimson.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bi("आपातकालीन हेल्पलाइन (1-टैप कॉल)", "Emergency Helplines (1-Tap Call)").get(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmergencyCrimson
                        )
                        Text(
                            text = bi("सभी नंबर →", "All Numbers →").get(lang),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmergencyCrimson,
                            modifier = Modifier.clickable { onNavigate("emergency") }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EmergencyQuickPill("108", bi("एम्बुलेंस", "Ambulance").get(lang), Modifier.weight(1f)) { dialPhone(context, "108") }
                        EmergencyQuickPill("112", bi("पुलिस", "Police").get(lang), Modifier.weight(1f)) { dialPhone(context, "112") }
                        EmergencyQuickPill("101", bi("दमकल", "Fire").get(lang), Modifier.weight(1f)) { dialPhone(context, "101") }
                    }
                }
            }
        }
    }

    // Super Admin ONLY: Upload Photo-Only Ad Banner Sheet (URL or Gallery)
    if (showUploadAdSheet && uiState.canManageAds) {
        UploadAdImageSheet(
            lang = lang,
            onDismiss = { showUploadAdSheet = false },
            onUploadUri = { uri, phone ->
                val ok = onUploadAdBanner(uri, phone)
                if (ok) {
                    showUploadAdSheet = false
                    Toast.makeText(context, bi("नया विज्ञापन बैनर अपलोड हो गया!", "New Ad Banner Published!").get(lang), Toast.LENGTH_SHORT).show()
                }
            },
            onUploadUrl = { url, phone ->
                val ok = onUploadAdBannerUrl(url, phone)
                if (ok) {
                    showUploadAdSheet = false
                    Toast.makeText(context, bi("नया विज्ञापन बैनर लाइव हो गया!", "New Ad Banner Published!").get(lang), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Mukhiya Official Notice Post Sheet (right from HomeScreen!)
    if (showMukhiyaNoticeSheet) {
        var noticeTitle by remember { mutableStateOf("") }
        var noticeDetails by remember { mutableStateOf("") }
        var errMsg by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(onDismissRequest = { showMukhiyaNoticeSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = bi("आधिकारिक मुखिया नोटिस पोस्ट करें 🏛️", "Post Official Mukhiya Notice 🏛️").get(lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = bi("यह नोटिस तुरंत होम स्क्रीन के ज़रूरी सूचना बैनर और गाँव समाचार में सभी को दिखेगा।", "This notice will immediately appear on Home urgent banner & Village News.").get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = noticeTitle,
                    onValueChange = { noticeTitle = it; errMsg = null },
                    label = { Text(bi("नोटिस का शीर्षक (🎙️ बोल कर लिखें)", "Notice Title (🎙️ Speak)").get(lang)) },
                    placeholder = { Text(bi("जैसे: कल सुबह 11 बजे पंचायत भवन में ग्राम सभा", "e.g., Gram Sabha tomorrow at 11 AM").get(lang)) },
                    trailingIcon = {
                        VoiceMicIconButton(
                            language = lang,
                            promptHi = "नोटिस का शीर्षक बोलिए...",
                            promptEn = "Speak notice title...",
                            onResult = { spoken ->
                                noticeTitle = if (noticeTitle.isBlank()) spoken else "$noticeTitle $spoken"
                                errMsg = null
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = noticeDetails,
                    onValueChange = { noticeDetails = it; errMsg = null },
                    label = { Text(bi("नोटिस की पूरी जानकारी (🎙️ बोल कर लिखें)", "Full Notice Details (🎙️ Speak)").get(lang)) },
                    trailingIcon = {
                        VoiceMicIconButton(
                            language = lang,
                            promptHi = "नोटिस की पूरी जानकारी बोलिए...",
                            promptEn = "Speak full notice details...",
                            onResult = { spoken ->
                                noticeDetails = if (noticeDetails.isBlank()) spoken else "$noticeDetails $spoken"
                                errMsg = null
                            }
                        )
                    },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (errMsg != null) {
                    Text(errMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (noticeTitle.isBlank() || noticeDetails.isBlank()) {
                            errMsg = bi("कृपया नोटिस का शीर्षक और जानकारी लिखें।", "Please enter notice title and details.").get(lang)
                        } else {
                            onPostMukhiyaNotice(noticeTitle, noticeDetails)
                            showMukhiyaNoticeSheet = false
                            Toast.makeText(context, bi("आधिकारिक नोटिस पब्लिश हो गया ✓", "Official Notice published ✓").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(Icons.Filled.Publish, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("नोटिस पब्लिश करें", "Publish Official Notice").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ImageOnlyAdsCarousel(
    ads: List<VillageAd>,
    lang: AppLanguage,
    canManageAds: Boolean,
    onAddAdClick: () -> Unit,
    onDeleteAd: (String) -> Unit,
    onAdTap: (VillageAd) -> Unit
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { ads.size.coerceAtLeast(1) })

    LaunchedEffect(ads.size) {
        if (ads.size > 1) {
            while (true) {
                delay(4000)
                if (!pagerState.isScrollInProgress) {
                    pagerState.animateScrollToPage((pagerState.currentPage + 1) % ads.size)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (canManageAds) {
            SectionHeader(
                title = bi("विज्ञापन (Ads)", "Sponsored Ads").get(lang),
                actionLabel = bi("+ ऐड फ़ोटो जोड़ें", "+ Add Ad Photo").get(lang),
                onActionClick = onAddAdClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (ads.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { ads[it].id },
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val ad = ads[page]
                Surface(
                    onClick = { onAdTap(ad) },
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AdBannerImage(ad = ad, context = context, modifier = Modifier.fillMaxSize())

                        // Super Admin delete icon (no promotional text on the image!)
                        if (canManageAds) {
                            Surface(
                                onClick = { onDeleteAd(ad.id) },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Ad", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (ads.size > 1) {
                AdsPagerIndicatorRow(pagerState = pagerState, count = ads.size)
            }
        }
    }
}

@Composable
private fun AdsPagerIndicatorRow(
    pagerState: androidx.compose.foundation.pager.PagerState,
    count: Int
) {
    val activePage = pagerState.currentPage
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { idx ->
            val selected = activePage == idx
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(6.dp)
                    .width(if (selected) 18.dp else 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

@Composable
private fun AdBannerImage(
    ad: VillageAd,
    @Suppress("UNUSED_PARAMETER") context: android.content.Context,
    modifier: Modifier = Modifier
) {
    VillageRemoteOrLocalImage(
        imageSource = ad.localImagePath,
        contentDescription = "Village Ad Banner",
        contentScale = ContentScale.FillBounds,
        modifier = modifier
    ) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UploadAdImageSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onUploadUri: (Uri, String) -> Unit,
    onUploadUrl: (String, String) -> Unit
) {
    val context = LocalContext.current
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var imageUrl by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            imageUrl = ""
            errorMsg = null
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
            Text(
                text = bi("नया विज्ञापन बैनर अपलोड करें", "Upload Ad Photo Banner").get(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it; if (it.isNotBlank()) pickedUri = null; errorMsg = null },
                label = { Text(bi("इमेज URL पेस्ट करें (https://...)", "Paste Image URL (https://...)").get(lang)) },
                placeholder = { Text("https://example.com/banner.jpg") },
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
                    .clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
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
                        AsyncImage(
                            model = pickedUri,
                            contentDescription = "Selected Ad",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                            Text(
                                text = bi("या गैलरी से फ़ोटो चुनें (16:9)", "Or Tap to Pick from Gallery").get(lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(bi("टैप करने पर कॉल नंबर (वैकल्पिक)", "Optional Tap-to-Call Phone").get(lang)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val trimmedUrl = imageUrl.trim()
                    when {
                        trimmedUrl.startsWith("http://", ignoreCase = true) ||
                            trimmedUrl.startsWith("https://", ignoreCase = true) -> {
                            onUploadUrl(trimmedUrl, phone)
                        }
                        pickedUri != null -> {
                            onUploadUri(pickedUri!!, phone)
                        }
                        else -> {
                            errorMsg = bi("कृपया सही Image URL (https://...) डालें या गैलरी से फ़ोटो चुनें।", "Please enter a valid https:// image URL or pick a photo.").get(lang)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(bi("विज्ञापन लाइव करें", "Publish Ad Banner").get(lang), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EmergencyQuickPill(
    number: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(number, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = EmergencyCrimson)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun buildGlobalSearchResults(
    query: String,
    lang: AppLanguage,
    uiState: VillageUiState
): List<GlobalSearchHit> {
    val q = query.trim().lowercase()
    val results = mutableListOf<GlobalSearchHit>()

    fun matches(vararg fields: String): Boolean =
        fields.any { it.isNotBlank() && it.lowercase().contains(q) }

    // 1. Service Shortcuts
    homeQuickTiles.forEach { tile ->
        val keywords = searchTileKeywords[tile.route].orEmpty()
        if (matches(tile.titleHi, tile.titleEn, tile.route, keywords)) {
            results.add(
                GlobalSearchHit(
                    id = "tile_${tile.route}",
                    title = if (lang == AppLanguage.HINDI) tile.titleHi else tile.titleEn,
                    subtitle = bi("गाँव सेवा खोलें", "Open village service").get(lang),
                    categoryLabel = bi("सेवा", "Service").get(lang),
                    route = tile.route,
                    icon = tile.icon,
                    accent = tile.gradStart
                )
            )
        }
    }

    // 2. Approved Vehicles
    uiState.vehicles
        .filter { it.approvalStatus == VehicleApprovalStatus.APPROVED }
        .forEach { v ->
            if (matches(v.name.hi, v.name.en, v.driverName.hi, v.vehicleNumber, v.type.label.hi, v.type.label.en)) {
                results.add(
                    GlobalSearchHit(
                        id = "veh_${v.id}",
                        title = v.name.get(lang),
                        subtitle = "${v.driverName.get(lang)} • ${v.rateLabel.get(lang)}",
                        categoryLabel = bi("गाड़ी", "Travel").get(lang),
                        route = "travel",
                        icon = Icons.Filled.DirectionsCar,
                        accent = Color(0xFF1E88E5),
                        phone = v.phone
                    )
                )
            }
        }

    // 3. Schools
    uiState.schools.forEach { s ->
        if (matches(s.name.hi, s.name.en, s.address.hi, s.principalName.hi, s.classes.hi)) {
            results.add(
                GlobalSearchHit(
                    id = "sch_${s.id}",
                    title = s.name.get(lang),
                    subtitle = "${s.classes.get(lang)} • ${s.address.get(lang)}",
                    categoryLabel = bi("स्कूल", "School").get(lang),
                    route = "schools",
                    icon = Icons.Filled.School,
                    accent = Color(0xFF8E24AA),
                    phone = s.phone
                )
            )
        }
    }

    // 4. Coachings
    uiState.coachingCenters.forEach { c ->
        if (matches(c.name.hi, c.name.en, c.ownerName.hi, c.subjects.hi, c.address.hi)) {
            results.add(
                GlobalSearchHit(
                    id = "cch_${c.id}",
                    title = c.name.get(lang),
                    subtitle = "${c.ownerName.get(lang)} • ${c.subjects.get(lang)}",
                    categoryLabel = bi("कोचिंग", "Coaching").get(lang),
                    route = "coaching",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    accent = Color(0xFF039BE5),
                    phone = c.phone
                )
            )
        }
    }

    // 5. Village Stores
    uiState.villageStores.forEach { st ->
        if (matches(st.storeName.hi, st.storeName.en, st.ownerName.hi, st.itemsSummary.hi, st.address.hi)) {
            results.add(
                GlobalSearchHit(
                    id = "st_${st.id}",
                    title = st.storeName.get(lang),
                    subtitle = "${st.ownerName.get(lang)} • ${st.address.get(lang)}",
                    categoryLabel = bi("दुकान", "Store").get(lang),
                    route = "stores",
                    icon = Icons.Filled.Store,
                    accent = Color(0xFF00897B),
                    phone = st.phone
                )
            )
        }
    }

    // 6. Village Coordinators / Leaders
    uiState.villageCoordinators.forEach { co ->
        if (matches(co.name.hi, co.name.en, co.position.hi, co.address.hi, co.responsibilities.hi)) {
            results.add(
                GlobalSearchHit(
                    id = "co_${co.id}",
                    title = co.name.get(lang),
                    subtitle = co.position.get(lang),
                    categoryLabel = bi("प्रतिनिधि", "Leader").get(lang),
                    route = "coordinators",
                    icon = Icons.Filled.Groups,
                    accent = Color(0xFF1976D2),
                    phone = co.phone
                )
            )
        }
    }

    // 7. Mistri & Service Providers
    uiState.serviceProviders.forEach { sp ->
        if (matches(sp.name.hi, sp.name.en, sp.profession.hi, sp.area.hi, sp.category.label.hi, sp.category.label.en)) {
            results.add(
                GlobalSearchHit(
                    id = "sp_${sp.id}",
                    title = sp.name.get(lang),
                    subtitle = "${sp.profession.get(lang)} • ${sp.area.get(lang)}",
                    categoryLabel = bi("मिस्त्री", "Mistri").get(lang),
                    route = "mistri",
                    icon = Icons.Filled.Build,
                    accent = Color(0xFF00838F),
                    phone = sp.phone
                )
            )
        }
    }

    // 8. Furniture Products (RK Furniture & Steel)
    uiState.furnitureProducts.forEach { fp ->
        if (matches(fp.name.hi, fp.name.en, fp.materialTag.hi, fp.description.hi, "rk furniture steel")) {
            results.add(
                GlobalSearchHit(
                    id = "fp_${fp.id}",
                    title = fp.name.get(lang),
                    subtitle = "${fp.priceLabel.get(lang)} • ${fp.materialTag.get(lang)}",
                    categoryLabel = bi("फर्नीचर", "Furniture").get(lang),
                    route = "furniture",
                    icon = Icons.Filled.Chair,
                    accent = Color(0xFF8D4E23)
                )
            )
        }
    }

    // 9. Village News & Notices
    uiState.news.forEach { n ->
        if (matches(n.title.hi, n.title.en, n.summary.hi, n.shopOrOrgName, n.author.hi, n.location)) {
            results.add(
                GlobalSearchHit(
                    id = "nw_${n.id}",
                    title = n.title.get(lang),
                    subtitle = n.shopOrOrgName.ifBlank { n.author.get(lang) },
                    categoryLabel = bi("समाचार", "News").get(lang),
                    route = "news",
                    icon = Icons.Filled.Newspaper,
                    accent = Color(0xFF2E7D32),
                    phone = n.contactPhone.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    // 10. Complaints
    uiState.complaints.forEach { cp ->
        if (matches(cp.title, cp.description, cp.wardLocation, cp.reporterName)) {
            results.add(
                GlobalSearchHit(
                    id = "cp_${cp.id}",
                    title = cp.title,
                    subtitle = "${cp.wardLocation} • ${cp.status.label.get(lang)}",
                    categoryLabel = bi("शिकायत", "Issue").get(lang),
                    route = "complaints",
                    icon = Icons.Filled.Campaign,
                    accent = Color(0xFFF4511E)
                )
            )
        }
    }

    // 10.5 Village Doctors & Clinics
    uiState.villageDoctors.forEach { doc ->
        if (matches(doc.name.hi, doc.name.en, doc.clinicOrShopName.hi, doc.specialization.hi, doc.address.hi, doc.phone, "doctor clinic medical डॉक्टर दवा")) {
            results.add(
                GlobalSearchHit(
                    id = "doc_${doc.id}",
                    title = doc.name.get(lang),
                    subtitle = "${doc.clinicOrShopName.get(lang)} • ${doc.specialization.get(lang)}",
                    categoryLabel = bi("डॉक्टर", "Doctor").get(lang),
                    route = "emergency",
                    icon = Icons.Filled.MedicalServices,
                    accent = Color(0xFF0F766E),
                    phone = doc.phone
                )
            )
        }
    }

    // 11. Emergency Contacts
    uiState.emergencyContacts.forEach { em ->
        if (matches(em.title.hi, em.title.en, em.subtitle.hi, em.phone)) {
            results.add(
                GlobalSearchHit(
                    id = "em_${em.id}",
                    title = em.title.get(lang),
                    subtitle = "${em.phone} • ${em.subtitle.get(lang)}",
                    categoryLabel = bi("आपातकाल", "SOS").get(lang),
                    route = "emergency",
                    icon = Icons.Filled.LocalHospital,
                    accent = EmergencyCrimson,
                    phone = em.phone
                )
            )
        }
    }

    // 12. Bazaar Items
    uiState.bazaarItems.forEach { bz ->
        if (matches(bz.title, bz.description, bz.sellerName, bz.location)) {
            results.add(
                GlobalSearchHit(
                    id = "bz_${bz.id}",
                    title = bz.title,
                    subtitle = "${bz.priceLabel} • ${bz.sellerName}",
                    categoryLabel = bi("बाज़ार", "Bazaar").get(lang),
                    route = "bazaar",
                    icon = Icons.Filled.Storefront,
                    accent = Color(0xFFD81B60),
                    phone = bz.sellerPhone.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    return results.take(15)
}
