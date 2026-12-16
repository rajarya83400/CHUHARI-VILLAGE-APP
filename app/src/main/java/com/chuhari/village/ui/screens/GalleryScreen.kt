package com.chuhari.village.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.view.WindowManager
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.chuhari.village.model.*
import com.chuhari.village.ui.components.AuroraScreenHeader
import com.chuhari.village.ui.components.StatusPill
import com.chuhari.village.ui.components.SuperAdminDeleteConfirmDialog
import com.chuhari.village.ui.components.VillageRemoteOrLocalImage
import com.chuhari.village.ui.theme.*
import com.chuhari.village.viewmodel.VillageUiState
import java.io.File

private val GalleryBottomScrim = Brush.verticalGradient(
    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    uiState: VillageUiState,
    onBack: () -> Unit,
    onUploadPhoto: (Uri, String, String, GalleryCategory, String, String) -> Boolean,
    onToggleLike: (String) -> Unit,
    onUpdatePhoto: (String, String, String, GalleryCategory, String, String?) -> Boolean = { _, _, _, _, _, _ -> false },
    onDeletePhoto: (String) -> Boolean = { false }
) {
    val lang = uiState.language
    val context = LocalContext.current
    val canUpload = uiState.canUploadGallery
    val isSuperAdmin = uiState.currentRole == UserRole.SUPER_ADMIN

    // Block screenshots & screen recording on the Activity window while in Gallery
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    var selectedCategory by remember { mutableStateOf(GalleryCategory.ALL) }
    var showUploadSheet by remember { mutableStateOf(false) }
    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }
    var editingPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }
    var deletingPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }

    val filteredPhotos = remember(uiState.galleryPhotos, selectedCategory) {
        if (selectedCategory == GalleryCategory.ALL) uiState.galleryPhotos
        else uiState.galleryPhotos.filter { it.category == selectedCategory }
    }

    Scaffold(
        topBar = {
            AuroraScreenHeader(
                title = bi("चुहड़ी गाँव गैलरी", "Chuhari Village Gallery").get(lang),
                subtitle = bi("🔒 स्क्रीनशॉट व रिकॉर्डिंग सुरक्षित (इन-ऐप व्यू)", "🔒 Screenshot & Recording Blocked • In-App Only").get(lang),
                onBack = onBack,
                badgeText = "${uiState.galleryPhotos.size} ${bi("फ़ोटो", "Photos").get(lang)}",
                gradientColors = listOf(AuroraNavy, Color(0xFF311068), Color(0xFF5B21B6)),
                orbAccent = Color(0xFFC084FC)
            )
        },
        floatingActionButton = {
            if (canUpload) {
                ExtendedFloatingActionButton(
                    onClick = { showUploadSheet = true },
                    containerColor = MarigoldSecondary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = bi("फ़ोटो अपलोड करें", "Upload Photo").get(lang),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            // Category Filter Bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(GalleryCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label.get(lang), style = MaterialTheme.typography.labelMedium) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }

            if (filteredPhotos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.PhotoCamera, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                        Text(
                            text = bi("इस श्रेणी में अभी कोई फ़ोटो नहीं है", "No photos in this category yet").get(lang),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Natural-Aspect Photo Matrix Grid (landscape stays landscape, portrait stays portrait!)
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalItemSpacing = 6.dp
                ) {
                    itemsIndexed(
                        filteredPhotos,
                        key = { _, photo -> photo.id },
                        contentType = { _, _ -> "gallery_tile" }
                    ) { index, photo ->
                        MatrixPhotoTile(
                            photo = photo,
                            lang = lang,
                            canEdit = canUpload,
                            canDelete = isSuperAdmin,
                            onClick = { viewerStartIndex = index },
                            onEditClick = { editingPhoto = photo },
                            onDeleteClick = { deletingPhoto = photo }
                        )
                    }
                }
            }
        }
    }

    // Upload Photo Sheet (Admin & Super Admin only)
    if (showUploadSheet && canUpload) {
        UploadGalleryPhotoSheet(
            lang = lang,
            onDismiss = { showUploadSheet = false },
            onUpload = { uri, title, caption, cat, uploader, loc ->
                val ok = onUploadPhoto(uri, title, caption, cat, uploader, loc)
                if (ok) {
                    showUploadSheet = false
                    Toast.makeText(
                        context,
                        bi("फ़ोटो गैलरी में अपलोड हो गई! 🎉", "Photo uploaded to Village Gallery! 🎉").get(lang),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        bi("फ़ोटो सेव नहीं हो सकी, कृपया दोबारा चुनें।", "Could not save photo, please try again.").get(lang),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    editingPhoto?.let { target ->
        val cats = GalleryCategory.entries.filter { it != GalleryCategory.ALL }
        var title by remember(target.id) { mutableStateOf(target.title.get(lang)) }
        var caption by remember(target.id) { mutableStateOf(target.caption.get(lang)) }
        var category by remember(target.id) { mutableStateOf(target.category) }
        var location by remember(target.id) { mutableStateOf(target.location) }
        var imageUrl by remember(target.id) {
            mutableStateOf(target.localImagePath?.takeIf { it.startsWith("http", true) }.orEmpty())
        }

        ModalBottomSheet(onDismissRequest = { editingPhoto = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(bi("✏️ गैलरी फ़ोटो एडिट करें", "✏️ Edit Gallery Photo").get(lang), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label.get(lang)) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(bi("शीर्षक", "Title").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text(bi("विवरण / कैप्शन", "Caption").get(lang)) }, minLines = 2, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(bi("स्थान", "Location").get(lang)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text(bi("फ़ोटो लिंक (Image URL — वैकल्पिक)", "Photo URL (Optional)").get(lang)) }, placeholder = { Text("https://...") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Button(
                    onClick = {
                        if (onUpdatePhoto(target.id, title, caption, category, location, imageUrl.takeIf { it.isNotBlank() })) {
                            editingPhoto = null
                            Toast.makeText(context, bi("फ़ोटो अपडेट हो गई ✓", "Photo updated ✓").get(lang), Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) { Text(bi("बदलाव सेव करें ✓", "Save Changes ✓").get(lang), fontWeight = FontWeight.Bold) }
            }
        }
    }

    deletingPhoto?.let { target ->
        SuperAdminDeleteConfirmDialog(
            itemName = target.title.get(lang),
            lang = lang,
            onDismiss = { deletingPhoto = null },
            onConfirm = {
                onDeletePhoto(target.id)
                deletingPhoto = null
                Toast.makeText(context, bi("फ़ोटो हटाई गई ✓", "Photo deleted ✓").get(lang), Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Full-Screen Swipeable Photo Viewer (with FLAG_SECURE on Dialog Window too!)
    viewerStartIndex?.let { startIdx ->
        if (filteredPhotos.isNotEmpty()) {
            SwipeableSecurePhotoViewerDialog(
                photos = filteredPhotos,
                initialIndex = startIdx.coerceIn(0, filteredPhotos.lastIndex),
                lang = lang,
                onDismiss = { viewerStartIndex = null },
                onLike = onToggleLike
            )
        }
    }
}

@Composable
private fun MatrixPhotoTile(
    photo: GalleryPhoto,
    lang: AppLanguage,
    canEdit: Boolean = false,
    canDelete: Boolean = false,
    onClick: () -> Unit,
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF141816))
            .clickable(onClick = onClick)
    ) {
        GalleryPhotoArtwork(
            photo = photo,
            lang = lang,
            isCompactGrid = true,
            contentScale = ContentScale.FillWidth,
            preserveOriginalAspect = true,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        )

        // Subtle bottom gradient with short label so matrix tiles stay super visual & clean
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(GalleryBottomScrim)
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            Text(
                text = photo.title.get(lang),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium
            )
        }

        // Edit / Delete badges top-left
        if (canEdit || canDelete) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (canEdit) {
                    Surface(
                        onClick = onEditClick,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit Photo",
                                tint = Color(0xFF93C5FD),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
                if (canDelete) {
                    Surface(
                        onClick = onDeleteClick,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete Photo",
                                tint = Color(0xFFFF6E6E),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Tiny heart counter pill top-right
        if (photo.likes > 0) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.48f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = if (photo.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = if (photo.isLiked) Color(0xFFFF5252) else Color.White,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = "${photo.likes}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun GalleryPhotoArtwork(
    photo: GalleryPhoto,
    lang: AppLanguage,
    isCompactGrid: Boolean,
    contentScale: ContentScale,
    preserveOriginalAspect: Boolean = true,
    modifier: Modifier = Modifier
) {
    VillageRemoteOrLocalImage(
        imageSource = photo.localImagePath,
        contentDescription = photo.title.get(lang),
        contentScale = contentScale,
        preserveOriginalAspect = preserveOriginalAspect,
        maxSizePx = if (isCompactGrid) 480 else 1280,
        modifier = modifier
    ) {
        val base = Color(photo.accentHex)
        val icon: ImageVector = when (photo.category) {
            GalleryCategory.FESTIVAL -> Icons.Filled.Celebration
            GalleryCategory.SPORTS -> Icons.Filled.EmojiEvents
            GalleryCategory.SCHOOL_EVENT -> Icons.Filled.School
            GalleryCategory.WEDDING -> Icons.Filled.Favorite
            GalleryCategory.PANCHAYAT, GalleryCategory.ALL -> Icons.Filled.Lightbulb
        }

        Box(
            modifier = (if (isCompactGrid) Modifier.fillMaxWidth().height(150.dp) else modifier).background(
                Brush.linearGradient(
                    colors = listOf(base.copy(alpha = 0.94f), base.copy(alpha = 0.68f), Color(0xFF17221C))
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactGrid) 4.dp else 10.dp),
                modifier = Modifier.padding(if (isCompactGrid) 8.dp else 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompactGrid) 40.dp else 72.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(if (isCompactGrid) 22.dp else 38.dp)
                    )
                }
                if (!isCompactGrid) {
                    Text(
                        text = photo.location,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.95f),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeableSecurePhotoViewerDialog(
    photos: List<GalleryPhoto>,
    initialIndex: Int,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onLike: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        // CRITICAL: Also set FLAG_SECURE directly on the Dialog's own Window so screenshots
        // AND screen recordings are blocked in full-screen viewer too!
        val dialogView = LocalView.current
        SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        val pagerState = rememberPagerState(
            initialPage = initialIndex,
            pageCount = { photos.size }
        )
        val currentPhoto = photos[pagerState.currentPage.coerceIn(0, photos.lastIndex)]

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Swipeable Full-Screen Horizontal Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val photo = photos[page]
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    GalleryPhotoArtwork(
                        photo = photo,
                        lang = lang,
                        isCompactGrid = false,
                        contentScale = ContentScale.Fit,
                        preserveOriginalAspect = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Top Bar: Counter + Protected Badge + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = "${pagerState.currentPage + 1} / ${photos.size}",
                        backgroundColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Shield, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(13.dp))
                        Text(
                            text = bi("प्रोटेक्टेड व्यू", "Protected").get(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            // Bottom Overlay: Title, Caption, Location, Swipe Hint & Like (NO Share / Export)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = currentPhoto.category.label.get(lang),
                        backgroundColor = Color.White.copy(alpha = 0.2f),
                        contentColor = Color.White
                    )
                    if (photos.size > 1) {
                        Text(
                            text = bi("← स्लाइड करें →", "← Swipe to browse →").get(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }

                Text(
                    text = currentPhoto.title.get(lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = currentPhoto.caption.get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "👤 ${currentPhoto.uploaderName} • 📍 ${currentPhoto.location} • ${currentPhoto.dateLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { onLike(currentPhoto.id) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (currentPhoto.isLiked) EmergencyCrimson else Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (currentPhoto.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("${currentPhoto.likes}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UploadGalleryPhotoSheet(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onUpload: (Uri, String, String, GalleryCategory, String, String) -> Unit
) {
    val context = LocalContext.current
    val selectableCats = GalleryCategory.entries.filter { it != GalleryCategory.ALL }

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var category by remember { mutableStateOf(GalleryCategory.FESTIVAL) }
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var uploaderName by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            errorMsg = null
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = bi("गाँव गैलरी में फ़ोटो अपलोड करें 📸", "Upload Photo to Gallery 📸").get(lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .border(
                            width = 1.5.dp,
                            color = if (pickedUri != null) VillageGreenPrimary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (pickedUri != null) {
                        AsyncImage(
                            model = pickedUri,
                            contentDescription = "Selected photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = bi("फ़ोटो बदलें", "Change Photo").get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, null, tint = VillageGreenPrimary, modifier = Modifier.size(44.dp))
                            Text(
                                text = bi("फ़ोन की गैलरी से फ़ोटो चुनें", "Tap to Choose Photo from Phone").get(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = VillageGreenPrimary
                            )
                        }
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectableCats) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label.get(lang)) })
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text(bi("कार्यक्रम का नाम / शीर्षक", "Function / Event Title").get(lang)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text(bi("फ़ोटो के बारे में कुछ लिखें (वैकल्पिक)", "Caption / Details (Optional)").get(lang)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = uploaderName, onValueChange = { uploaderName = it; errorMsg = null }, label = { Text(bi("आपका नाम", "Your Name").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(bi("स्थान / वार्ड", "Location / Ward").get(lang)) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
            }
            if (errorMsg != null) {
                item { Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            item {
                Button(
                    onClick = {
                        when {
                            pickedUri == null -> errorMsg = bi("कृपया पहले फ़ोन से एक फ़ोटो चुनें।", "Please pick a photo from your phone first.").get(lang)
                            title.isBlank() || uploaderName.isBlank() -> errorMsg = bi("कृपया कार्यक्रम का नाम और अपना नाम लिखें।", "Please enter event title and your name.").get(lang)
                            else -> onUpload(pickedUri!!, title, caption, category, uploaderName, location)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(Icons.Filled.CloudUpload, null)
                    Spacer(Modifier.width(8.dp))
                    Text(bi("गैलरी में पब्लिश करें", "Publish to Village Gallery").get(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
