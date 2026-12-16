package com.chuhari.village.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.*
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState

// Exact editorial luxury tokens matching rkfurnitureandsteel.vercel.app
private val RkBgWhite = Color(0xFFFFFFFF)
private val RkSand = Color(0xFFF5EBDD)
private val RkInputSand = Color(0xFFF4F3F0)
private val RkBorderBeige = Color(0xFFE8DCCB)
private val RkEspresso = Color(0xFF261A15)
private val RkUmber = Color(0xFF38271F)
private val RkGold = Color(0xFFC8A77D)
private val RkBody = Color(0xFF292522)
private val RkMuted = Color(0xFF7A6F67)
private val RkEmeraldBg = Color(0xFF064E3B)
private val RkEmeraldBorder = Color(0xFF34D399)

private const val RK_PHONE = "+919931591205"
private const val RK_PHONE_DISPLAY = "+91 99315 91205"
private const val RK_EMAIL = "rkfurniturechuhari@gmail.com"

private val shadiSetItems = listOf(
    "01" to bi("किंग साइज़ पलंग", "King Size Bed"),
    "02" to bi("ड्रेसिंग टेबल", "Dressing Table"),
    "03" to bi("डाइनिंग टेबल", "Dining Table"),
    "04" to bi("4 कुर्सियाँ", "4 Chairs"),
    "05" to bi("कपड़ा हैंगर", "Clothes Hanger"),
    "06" to bi("नहाने वाला चौकी", "Nahane Wala Chauki"),
    "07" to bi("स्टूल", "Stool"),
    "08" to bi("मिटकेश", "Mitkesh")
)

private data class RkTrustCard(
    val icon: ImageVector,
    val title: BiText,
    val subtitle: BiText
)

private val rkTrustCards = listOf(
    RkTrustCard(
        Icons.Filled.Verified,
        bi("सॉलिड लकड़ी व हैवी स्टील", "Solid Wood & Heavy-Gauge Steel"),
        bi("शीशम, सागवान व पाउडर-कोटेड स्टील", "Sheesham, Sagwan & powder-coated steel")
    ),
    RkTrustCard(
        Icons.Filled.DesignServices,
        bi("कस्टम साइज़ व डिज़ाइन", "Made-to-Order Flexibility"),
        bi("कमरे के अनुसार कस्टम माप व रंग", "Tailored dimensions & finishes")
    ),
    RkTrustCard(
        Icons.Filled.LocalShipping,
        bi("15 किमी तक मुफ़्त डिलीवरी", "Free Delivery within 15 km"),
        bi("15 किमी के बाद मात्र ₹25 / 10 किमी", "Only ₹25 per 10 km beyond Chuhari")
    ),
    RkTrustCard(
        Icons.Filled.Shield,
        bi("6 माह गारंटी • 3 वर्ष वारंटी", "6M Guarantee & 3Y Warranty"),
        bi("0% अतिरिक्त GST • डायरेक्ट शोरूम सपोर्ट", "0% extra GST • Direct store support")
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FurnitureStoreScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onAddProduct: (String, FurnitureCategory, String, String, String, String) -> Boolean = { _, _, _, _, _, _ -> false },
    onUpdateProduct: (String, String, FurnitureCategory, String, String, String, String) -> Boolean = { _, _, _, _, _, _, _ -> false },
    onDeleteProduct: (String) -> Boolean = { false },
    onRequireLogin: (BiText) -> Unit = {}
) {
    val lang = uiState.language
    val context = LocalContext.current
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN
    val canAddProduct = isSuperAdmin

    var selectedCategory by remember { mutableStateOf(FurnitureCategory.ALL) }
    var showCustomOrderSheet by remember { mutableStateOf(false) }
    var showAddProductSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<FurnitureProduct?>(null) }
    var deletingProduct by remember { mutableStateOf<FurnitureProduct?>(null) }

    val filteredProducts = remember(uiState.furnitureProducts, selectedCategory) {
        if (selectedCategory == FurnitureCategory.ALL) uiState.furnitureProducts
        else uiState.furnitureProducts.filter { it.category == selectedCategory }
    }

    Scaffold(
        containerColor = RkBgWhite,
        floatingActionButton = {
            if (canAddProduct) {
                FloatingActionButton(
                    onClick = { showAddProductSheet = true },
                    containerColor = RkEspresso,
                    contentColor = RkGold,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Furniture")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(RkBgWhite)
                .padding(bottom = padding.calculateBottomPadding()),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            // 1. Top Espresso Utility Announcement Strip
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RkEspresso)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = bi(
                            "चुहड़ी, पश्चिम चंपारण  •  15 किमी फ्री डिलीवरी  •  0% GST  •  3 वर्ष वारंटी",
                            "CHUHARI, BIHAR  •  FREE DELIVERY ≤15KM  •  0% GST  •  3Y WARRANTY"
                        ).get(lang),
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Medium,
                        color = RkSand,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2. Crisp White Architectural Showroom Navbar
            item {
                Surface(
                    color = RkBgWhite,
                    border = BorderStroke(1.dp, RkBorderBeige)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RkEspresso)
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(RkEspresso),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "RK",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = RkGold,
                                fontSize = 15.sp,
                                letterSpacing = 1.sp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bi("आर. के. फर्नीचर एंड स्टील", "RK FURNITURE & STEEL").get(lang),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                letterSpacing = 0.8.sp,
                                color = RkEspresso,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = bi("चुहड़ी शोरूम • सुबह 9:30 – शाम 7:30", "Chuhari Showroom • 9:30 AM – 7:30 PM").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = RkMuted
                            )
                        }
                        Surface(
                            onClick = { dialPhone(context, RK_PHONE) },
                            color = RkUmber,
                            shape = RoundedCornerShape(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Call, null, tint = RkGold, modifier = Modifier.size(14.dp))
                                Text(
                                    text = bi("कॉल", "CALL").get(lang),
                                    fontSize = 11.sp,
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RkSand
                                )
                            }
                        }
                    }
                }
            }

            // 3. Editorial Deep Espresso Hero Panel ("Make Your Home Beautiful.")
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RkEspresso)
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = bi("✦ चुहड़ी का विश्वसनीय फर्नीचर शोरूम", "✦ CHUHARI'S TRUSTED SHOWROOM").get(lang),
                            fontSize = 11.sp,
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RkGold
                        )
                        Text(
                            text = bi("अपने घर को\nखूबसूरत बनाएं।", "Make Your Home\nBeautiful.").get(lang),
                            fontFamily = FontFamily.Serif,
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = RkBgWhite
                        )
                        Text(
                            text = bi(
                                "सागवान व शीशम के प्रीमियम पलंग, सोफा, डाइनिंग टेबल और हैवी-गेज स्टील अलमारी — सीधे चुहड़ी कारखाने से वाजिब दाम पर।",
                                "Handcrafted Sagwan & Sheesham beds, sofas, dining sets, and heavy-gauge steel almirahs — crafted in Chuhari with direct showroom pricing."
                            ).get(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = RkSand.copy(alpha = 0.88f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (uiState.isGuest) {
                                        onRequireLogin(bi("कस्टम फर्नीचर ऑर्डर करने", "placing a custom furniture order"))
                                    } else {
                                        showCustomOrderSheet = true
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                color = RkGold,
                                shape = RoundedCornerShape(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bi("कस्टम ऑर्डर →", "CUSTOM ORDER →").get(lang),
                                        fontSize = 11.sp,
                                        letterSpacing = 1.2.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RkEspresso
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    openWhatsApp(
                                        context,
                                        RK_PHONE,
                                        "नमस्ते RK Furniture & Steel, मुझे चुहड़ी गाँव ऐप से फर्नीचर के बारे में जानकारी चाहिए।"
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, RkGold.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, null, tint = RkGold, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = bi("WHATSAPP", "WHATSAPP").get(lang),
                                        fontSize = 11.sp,
                                        letterSpacing = 1.2.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RkSand
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp),
                            color = RkGold.copy(alpha = 0.28f)
                        )
                        Text(
                            text = bi("गुणवत्ता  •  आराम  •  भरोसा", "QUALITY, COMFORT & TRUST.").get(lang),
                            fontSize = 10.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RkGold.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // 4. Special Dark Showcase: SHADI SET ONLY ₹65,000
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    Surface(
                        color = RkEspresso,
                        border = BorderStroke(1.dp, RkGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bi("✦ 8 ज़रूरी सामान शामिल", "✦ 8 LIMITED ITEMS INCLUDED").get(lang),
                                    fontSize = 10.sp,
                                    letterSpacing = 1.6.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RkGold
                                )
                                Surface(color = RkGold.copy(alpha = 0.18f), shape = RoundedCornerShape(2.dp)) {
                                    Text(
                                        text = "0% GST",
                                        fontSize = 10.sp,
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RkGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = bi("शादी सेट — मात्र ₹65,000", "Shadi Set — Only ₹65,000").get(lang),
                                fontFamily = FontFamily.Serif,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = RkBgWhite
                            )
                            Text(
                                text = bi(
                                    "6 माह गारंटी • 3 वर्ष वारंटी • 15 किमी तक मुफ़्त होम डिलीवरी",
                                    "6M Guarantee • 3Y Warranty • Free Delivery within 15 km"
                                ).get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = RkSand.copy(alpha = 0.85f)
                            )

                            // Numbered 01–08 Grid (2 columns x 4 rows)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                shadiSetItems.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { (num, label) ->
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .border(0.8.dp, RkGold.copy(alpha = 0.3f))
                                                    .background(RkUmber.copy(alpha = 0.6f))
                                                    .padding(horizontal = 9.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Text(
                                                    text = num,
                                                    fontFamily = FontFamily.Serif,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RkGold
                                                )
                                                Text(
                                                    text = label.get(lang),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = RkSand,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { dialPhone(context, RK_PHONE) },
                                    modifier = Modifier.weight(1f),
                                    color = RkGold,
                                    shape = RoundedCornerShape(2.dp)
                                ) {
                                    Text(
                                        text = bi("बुक करें / कॉल", "BOOK / CALL").get(lang),
                                        fontSize = 11.sp,
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RkEspresso,
                                        modifier = Modifier
                                            .padding(vertical = 11.dp)
                                            .wrapContentWidth(Alignment.CenterHorizontally)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        openWhatsApp(
                                            context,
                                            RK_PHONE,
                                            "नमस्ते RK Furniture & Steel, मुझे ₹65,000 वाले 8-आइटम शादी सेट की बुकिंग की जानकारी चाहिए।"
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    color = RkEmeraldBg,
                                    border = BorderStroke(1.dp, RkEmeraldBorder.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(2.dp)
                                ) {
                                    Text(
                                        text = bi("WHATSAPP पूछताछ", "WHATSAPP").get(lang),
                                        fontSize = 11.sp,
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFA7F3D0),
                                        modifier = Modifier
                                            .padding(vertical = 11.dp)
                                            .wrapContentWidth(Alignment.CenterHorizontally)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Category Section Header + Architectural Chips
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = bi("✦ श्रेणी के अनुसार चुनें", "✦ SHOP BY CATEGORY").get(lang),
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold,
                        color = RkGold
                    )
                    Text(
                        text = bi("लकड़ी व स्टील फर्नीचर कैटलॉग", "Wooden & Steel Collection").get(lang),
                        fontFamily = FontFamily.Serif,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = RkEspresso
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FurnitureCategory.entries) { cat ->
                            val selected = selectedCategory == cat
                            Surface(
                                onClick = { selectedCategory = cat },
                                color = if (selected) RkEspresso else RkInputSand,
                                border = BorderStroke(1.dp, if (selected) RkEspresso else RkBorderBeige),
                                shape = RoundedCornerShape(2.dp)
                            ) {
                                Text(
                                    text = cat.label.get(lang).uppercase(),
                                    fontSize = 11.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) RkGold else RkBody,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 6. Live Firebase RTDB Product Cards (Sharp Editorial Showroom Cards)
            if (filteredProducts.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        color = RkSand.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, RkBorderBeige),
                        shape = RoundedCornerShape(2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Chair, null, tint = RkUmber, modifier = Modifier.size(34.dp))
                            Text(
                                text = bi("इस श्रेणी में अभी प्रोडक्ट उपलब्ध नहीं है", "No products in this category yet").get(lang),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                color = RkEspresso
                            )
                            Text(
                                text = bi("नए प्रोडक्ट जुड़ते ही यहीं लाइव दिखेंगे। आप सीधे कॉल या कस्टम ऑर्डर कर सकते हैं।", "New catalogue items appear here live, or book a custom order directly.").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = RkMuted
                            )
                        }
                    }
                }
            } else {
                items(filteredProducts, key = { it.id }) { product ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        color = RkBgWhite,
                        border = BorderStroke(1.dp, RkBorderBeige),
                        shape = RoundedCornerShape(2.dp)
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
                                Text(
                                    text = "${product.category.label.get(lang).uppercase()}  ·  ${product.materialTag.get(lang)}",
                                    fontSize = 10.sp,
                                    letterSpacing = 1.1.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (canAddProduct) {
                                    IconButton(
                                        onClick = { editingProduct = product },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit Product",
                                            tint = RkUmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (isSuperAdmin) {
                                    IconButton(
                                        onClick = { deletingProduct = product },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete Product",
                                            tint = EmergencyCrimson,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = product.name.get(lang),
                                fontFamily = FontFamily.Serif,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = RkEspresso
                            )

                            Text(
                                text = product.description.get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = RkBody
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = product.priceLabel.get(lang),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RkEspresso
                                )
                                Surface(color = RkSand.copy(alpha = 0.6f), shape = RoundedCornerShape(2.dp)) {
                                    Text(
                                        text = "📐 ${product.dimensions.get(lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RkUmber,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = RkBorderBeige)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        openWhatsApp(
                                            context,
                                            RK_PHONE,
                                            "नमस्ते RK Furniture & Steel, मुझे '${product.name.hi}' (${product.priceLabel.hi}) के बारे में जानकारी और ऑर्डर करना है।"
                                        )
                                    },
                                    modifier = Modifier.weight(1.25f),
                                    color = RkUmber,
                                    shape = RoundedCornerShape(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 11.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, null, tint = RkGold, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = bi("WHATSAPP ऑर्डर", "ENQUIRE / ORDER").get(lang),
                                            fontSize = 11.sp,
                                            letterSpacing = 1.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RkSand
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { dialPhone(context, RK_PHONE) },
                                    modifier = Modifier.weight(0.75f),
                                    color = RkBgWhite,
                                    border = BorderStroke(1.dp, RkUmber),
                                    shape = RoundedCornerShape(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 11.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Call, null, tint = RkUmber, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = bi("कॉल", "CALL").get(lang),
                                            fontSize = 11.sp,
                                            letterSpacing = 1.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = RkUmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. "Why Choose RK Furniture & Steel?" 2x2 Architectural Trust Grid
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = bi("✦ हमारा वादा", "✦ WHY CHOOSE US").get(lang),
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold,
                        color = RkGold
                    )
                    Text(
                        text = bi("आर. के. फर्नीचर ही क्यों चुनें?", "Why RK Furniture & Steel?").get(lang),
                        fontFamily = FontFamily.Serif,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = RkEspresso
                    )
                    rkTrustCards.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { card ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = RkSand.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, RkBorderBeige),
                                    shape = RoundedCornerShape(2.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(card.icon, null, tint = RkUmber, modifier = Modifier.size(22.dp))
                                        Text(
                                            text = card.title.get(lang),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = RkEspresso
                                        )
                                        Text(
                                            text = card.subtitle.get(lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. Dark Umber Custom Furniture Banner + Showroom Footer
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RkUmber)
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = bi("✦ कस्टम मेकिंग", "✦ BESPOKE CRAFT").get(lang),
                                fontSize = 10.sp,
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.Bold,
                                color = RkGold
                            )
                            Text(
                                text = bi("अपने कमरे के हिसाब से कस्टम फर्नीचर बनवाएं", "Custom Furniture Tailored to Your Room").get(lang),
                                fontFamily = FontFamily.Serif,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = RkBgWhite
                            )
                            Text(
                                text = bi(
                                    "शादी का सेट, अलमारी, पलंग या ऑफिस फर्नीचर — अपनी पसंद के रंग, लकड़ी और माप में ऑर्डर करें।",
                                    "Wedding sets, almirahs, beds, or office furniture — crafted to your exact dimensions and wood/steel finish."
                                ).get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = RkSand.copy(alpha = 0.85f)
                            )
                            Surface(
                                onClick = {
                                    if (uiState.isGuest) {
                                        onRequireLogin(bi("कस्टम फर्नीचर ऑर्डर करने", "placing a custom furniture order"))
                                    } else {
                                        showCustomOrderSheet = true
                                    }
                                },
                                color = RkGold,
                                shape = RoundedCornerShape(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = bi("कस्टम ऑर्डर रिक्वेस्ट भेजें", "REQUEST CUSTOM ORDER").get(lang),
                                        fontSize = 11.sp,
                                        letterSpacing = 1.2.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RkEspresso
                                    )
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = RkEspresso, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    // Espresso Showroom Contact Footer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RkEspresso)
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "RK FURNITURE & STEEL",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                color = RkGold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = bi("📍 चुहड़ी, पश्चिम चंपारण, बिहार (सोम–रवि: सुबह 9:30 – शाम 7:30)", "📍 Chuhari, West Champaran, Bihar (Mon–Sun: 9:30 AM – 7:30 PM)").get(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = RkSand.copy(alpha = 0.88f)
                            )
                            Text(
                                text = "📞 $RK_PHONE_DISPLAY  •  ✉️ $RK_EMAIL",
                                style = MaterialTheme.typography.labelSmall,
                                color = RkGold
                            )
                        }
                    }
                }
            }
        }
    }

    // Super Admin Delete Confirm Dialog
    editingProduct?.let { target ->
        val cats = FurnitureCategory.entries.filter { it != FurnitureCategory.ALL }
        var category by remember(target.id) { mutableStateOf(target.category) }
        var pName by remember(target.id) { mutableStateOf(target.name.get(lang)) }
        var pMaterial by remember(target.id) { mutableStateOf(target.materialTag.get(lang)) }
        var pPrice by remember(target.id) { mutableStateOf(target.priceLabel.get(lang)) }
        var pDesc by remember(target.id) { mutableStateOf(target.description.get(lang)) }
        var pDim by remember(target.id) { mutableStateOf(target.dimensions.get(lang)) }

        ModalBottomSheet(onDismissRequest = { editingProduct = null }, containerColor = RkBgWhite) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(bi("✏️ फर्नीचर प्रोडक्ट एडिट करें", "✏️ Edit Furniture Product").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = RkEspresso)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) })
                    }
                }
                OutlinedTextField(value = pName, onValueChange = { pName = it }, label = { Text(bi("प्रोडक्ट का नाम", "Product Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pMaterial, onValueChange = { pMaterial = it }, label = { Text(bi("मटेरियल", "Material").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = pPrice, onValueChange = { pPrice = it }, label = { Text(bi("कीमत", "Price").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp))
                }
                OutlinedTextField(value = pDim, onValueChange = { pDim = it }, label = { Text(bi("साइज़", "Dimensions").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                OutlinedTextField(value = pDesc, onValueChange = { pDesc = it }, label = { Text(bi("विवरण", "Description").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))
                Button(
                    onClick = {
                        if (onUpdateProduct(target.id, pName, category, pMaterial, pPrice, pDesc, pDim)) {
                            editingProduct = null
                            Toast.makeText(context, bi("प्रोडक्ट अपडेट हो गया ✓", "Product updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = pName.isNotBlank() && pPrice.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RkEspresso),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.Bold, color = RkGold) }
            }
        }
    }

    deletingProduct?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = target.name.get(lang),
            lang = lang,
            onDismiss = { deletingProduct = null },
            onConfirm = {
                onDeleteProduct(target.id)
                deletingProduct = null
                Toast.makeText(context, bi("प्रोडक्ट हटाया गया ✓", "Product deleted ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Custom Order Inquiry Sheet (with Hindi Voice Mic)
    if (showCustomOrderSheet) {
        var customerName by remember { mutableStateOf(uiState.session?.name.orEmpty()) }
        var phone by remember { mutableStateOf(uiState.session?.phone.orEmpty()) }
        var itemDetails by remember { mutableStateOf("") }
        var budget by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(onDismissRequest = { showCustomOrderSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = bi("कस्टम फर्नीचर ऑर्डर / कोटेशन", "Custom Furniture Order / Quote").get(lang),
                    fontFamily = FontFamily.Serif,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = RkEspresso
                )
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; errorMsg = null },
                    label = { Text(bi("आपका नाम", "Your Name").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text(bi("मोबाइल नंबर", "Mobile Number").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = itemDetails,
                    onValueChange = { itemDetails = it; errorMsg = null },
                    label = { Text(bi("क्या बनवाना है? (🎙️ बोल कर लिखें)", "What do you need? (🎙️ Speak)").get(lang)) },
                    placeholder = { Text(bi("जैसे: 6×6 सागवान पलंग, 3 डोर स्टील अलमारी, शादी सेट", "e.g., 6×6 Sagwan Bed, 3-Door Almirah, Shadi Set").get(lang)) },
                    trailingIcon = {
                        VoiceMicIconButton(
                            language = lang,
                            promptHi = "जो फर्नीचर बनवाना है वो बोलिए...",
                            promptEn = "Speak your custom furniture requirement...",
                            onResult = { spoken -> itemDetails = if (itemDetails.isBlank()) spoken else "$itemDetails $spoken" }
                        )
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it },
                    label = { Text(bi("अनुमानित बजट (वैकल्पिक)", "Estimated Budget (Optional)").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (customerName.isBlank() || phone.isBlank() || itemDetails.isBlank()) {
                            errorMsg = bi("कृपया नाम, मोबाइल और फर्नीचर की जानकारी भरें।", "Please fill name, phone & furniture details.").get(lang)
                        } else {
                            showCustomOrderSheet = false
                            openWhatsApp(
                                context,
                                RK_PHONE,
                                "नमस्ते RK Furniture & Steel, मेरा नाम $customerName ($phone) है। मुझे कस्टम ऑर्डर करवाना है:\n$itemDetails\nबजट: ${budget.ifBlank { "चर्चा करनी है" }}"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RkEspresso, contentColor = RkGold),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Text(bi("WhatsApp पर ऑर्डर भेजें", "Send Order on WhatsApp").get(lang), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Admin / Super Admin: Add Furniture Product Sheet
    if (showAddProductSheet && canAddProduct) {
        val cats = FurnitureCategory.entries.filter { it != FurnitureCategory.ALL }
        var cat by remember { mutableStateOf(FurnitureCategory.WOOD_BED) }
        var name by remember { mutableStateOf("") }
        var material by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var dims by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(onDismissRequest = { showAddProductSheet = false }) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = bi("नया फर्नीचर प्रोडक्ट जोड़ें", "Add Furniture Product").get(lang),
                        fontFamily = FontFamily.Serif,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(cats) { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label.get(lang)) })
                        }
                    }
                }
                item { OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text(bi("प्रोडक्ट का नाम", "Product Name").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = material, onValueChange = { material = it }, label = { Text(bi("मटीरियल (सागवान / स्टील)", "Material (Sagwan / Heavy Steel)").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = price, onValueChange = { price = it; errorMsg = null }, label = { Text(bi("कीमत (जैसे ₹24,500)", "Price").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = dims, onValueChange = { dims = it }, label = { Text(bi("साइज़ (जैसे 6×6 ft)", "Dimensions").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item { OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(bi("विवरण", "Description").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                if (errorMsg != null) {
                    item { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
                item {
                    Button(
                        onClick = {
                            if (name.isBlank() || price.isBlank()) {
                                errorMsg = bi("कृपया प्रोडक्ट का नाम और कीमत भरें।", "Please fill product name and price.").get(lang)
                            } else {
                                onAddProduct(name, cat, material.ifBlank { "Solid Wood / Steel" }, price, desc.ifBlank { name }, dims.ifBlank { "Standard" })
                                showAddProductSheet = false
                                Toast.makeText(context, bi("फर्नीचर प्रोडक्ट लाइव हो गया ✓", "Furniture product added ✓").get(lang), Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RkEspresso, contentColor = RkGold),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Text(bi("कैटलॉग में जोड़ें", "Publish to Catalogue").get(lang), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
