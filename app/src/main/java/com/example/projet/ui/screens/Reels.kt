// file: app/src/main/java/com/example/projet/ui/screens/ReelsScreen.kt
package com.example.projet.ui.screens

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.projet.data.model.ReelData
import com.example.projet.data.model.ReelUserData
import com.example.projet.ui.components.VideoPlayer
import com.example.projet.ui.viewmodels.ReelViewModel
import com.example.projet.ui.viewmodels.ReelViewModelFactory
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import com.example.projet.ui.components.OrderBottomSheet
import com.example.projet.data.remote.RetrofitInstance
import kotlinx.coroutines.launch
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReelsScreen(
    navController: NavController,
    rootNavController: NavController = navController,
    initialReelId: String? = null,
    shouldRefresh: Boolean = false
) {
    val context = LocalContext.current
    val viewModel: ReelViewModel = viewModel(factory = ReelViewModelFactory(context))
    val scope = rememberCoroutineScope()

    // États
    val reels by viewModel.reels.collectAsState()
    val reelsLoading by viewModel.reelsLoading.collectAsState()
    val reelsError by viewModel.reelsError.collectAsState()
    val createReelSuccess by viewModel.createReelSuccess.collectAsState()

    // Charger les reels au démarrage
    // 🔥 CORRECTION: Un seul LaunchedEffect pour charger les reels
    LaunchedEffect(Unit, shouldRefresh) {
        println("🎬 ReelsScreen: Chargement du feed")
        viewModel.loadForYouFeed()
    }

    // 🔥 CORRECTION: Écouter les succès de création
    LaunchedEffect(createReelSuccess) {
        if (createReelSuccess) {
            println("🎬 ReelsScreen: Reel créé avec succès, rafraîchissement...")
            viewModel.loadForYouFeed() // Rafraîchir après création
            viewModel.clearCreateReelState() // Réinitialiser l'état
        }
    }

    val pagerState = rememberPagerState(pageCount = { reels.size })
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    // Se positionner sur le reel spécifique si initialReelId est fourni
    LaunchedEffect(initialReelId, reels.size) {
        if (initialReelId != null && reels.isNotEmpty()) {
            val targetIndex = reels.indexOfFirst { it.reelId == initialReelId || it.id == initialReelId }
            if (targetIndex >= 0) {
                println("🎬 ReelsScreen: Positionnement sur reel à l'index $targetIndex")
                scope.launch {
                    pagerState.animateScrollToPage(targetIndex)
                }
            } else {
                println("🎬 ReelsScreen: Reel $initialReelId non trouvé dans la liste")
            }
        }
    }

    Scaffold(
        /*floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate("create_reels") },
                containerColor = Color(0xFFFF9800)
            ) {
                Icon(Icons.Filled.Add, "Create Reel", tint = Color.White)
            }
        }*/
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            when {
                reelsLoading && reels.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color.White)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Loading reels...", color = Color.White)
                        }
                    }
                }

                reelsError != null && reels.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Text(
                                "❌ Error",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                reelsError ?: "Unknown error",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.loadForYouFeed() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF9800)
                                )
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }

                reels.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Outlined.VideoLibrary,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "No reels yet",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Be the first to create one!",
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { navController.navigate("create_reels") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF9800)
                                )
                            ) {
                                Text("Create Reel")
                            }
                        }
                    }
                }

                else -> {
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) { page ->
                        if (page < reels.size) {
                            val isCurrentPage = pagerState.currentPage == page

                            ReelFullScreen(
                                navController = navController,
                                rootNavController = rootNavController,
                                reel = reels[page],
                                isPlaying = isCurrentPage,
                                onLikeToggle = { viewModel.toggleLike(reels[page].id) },
                                modifier = Modifier.height(screenHeight)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelFullScreen(
    navController: NavController,
    rootNavController: NavController,
    reel: ReelData,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onLikeToggle: () -> Unit
) {
    var showBottomSheet by remember { mutableStateOf(false) }
    var showOrderSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {

        // ✅ LECTEUR VIDÉO RÉEL
        VideoPlayer(
            videoUrl = reel.videoUrl,
            isPlaying = isPlaying,
            modifier = Modifier.fillMaxSize()
        )

        // Overlay semi-transparent pour meilleure visibilité du texte
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.2f))
        )

        // Boutons d'action (droite) - AVEC BOUTON COMMANDE AJOUTÉ
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(25.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Like
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onLikeToggle, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (reel.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (reel.isLiked) Color.Red else Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    formatCount(reel.likesCount),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Comments
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        navController.navigate("comments/${reel.reelId}")
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Filled.Comment,
                        contentDescription = "Comment",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    formatCount(reel.commentsCount),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Share
            IconButton(onClick = { }, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Filled.Share,
                    contentDescription = "Share",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            // BOUTON COMMANDE - Icône shopping cart
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { showOrderSheet = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Filled.ShoppingCart,
                        contentDescription = "Commander",
                        tint = Color(0xFFFF9800), // Orange pour le distinguer
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    "Commander",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Save
            IconButton(onClick = { }, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        // Menu (haut droite)
        IconButton(
            onClick = { showBottomSheet = true },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
        ) {
            Icon(
                Icons.Outlined.MoreVert,
                contentDescription = "More",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        // Infos reel (bas gauche)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 80.dp, end = 80.dp)
        ) {
            // User
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = reel.user != null) {
                        reel.user?.let { user ->
                            rootNavController.navigate(buildCreatorProfileRoute(user))
                        }
                    }
            ) {
                val avatarUrl = resolveAvatarUrl(reel.user?.profilePicture)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (avatarUrl != null) Color.Transparent else Color.DarkGray,
                            CircleShape
                        )
                ) {
                    if (avatarUrl != null) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Creator avatar",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        // Afficher les initiales de l'utilisateur si pas de photo
                        val initials = reel.user?.username?.take(2)?.uppercase() ?: "?"
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF833AB4), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        reel.user?.username ?: "Unknown",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    reel.user?.fullName?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it,
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Caption
            if (!reel.caption.isNullOrBlank()) {
                Text(
                    reel.caption,
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Hashtags
            if (!reel.hashtags.isNullOrEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    reel.hashtags.take(3).forEach { tag ->
                        Text(
                            "#$tag",
                            color = Color(0xFFFFD700),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Categories
            if (!reel.categories.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    reel.categories.take(2).forEach { category ->
                        Text(
                            category,
                            color = Color(0xFF00BCD4),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Bottom sheet du menu
        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                containerColor = Color(0xFF1E1E1E)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BottomSheetItem("Not Interested", Color.White) {
                        showBottomSheet = false
                    }
                    Divider(color = Color.Gray.copy(alpha = 0.3f))
                    BottomSheetItem("Report", Color.Red) {
                        showBottomSheet = false
                    }
                    Divider(color = Color.Gray.copy(alpha = 0.3f))
                    BottomSheetItem("Copy Link", Color.White) {
                        showBottomSheet = false
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Bottom sheet de commande
        if (showOrderSheet) {
            OrderBottomSheet(
                reel = reel,
                onDismiss = { showOrderSheet = false },
                onOrderSuccess = {
                    showOrderSheet = false
                }
            )
        }
    }
}

@Composable
fun BottomSheetItem(text: String, textColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp, horizontal = 24.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = textColor)
    }
}

private const val BASE_MEDIA_URL = "http://10.0.2.2:3000"

private fun resolveAvatarUrl(path: String?): String? {
    if (path.isNullOrBlank()) return null

    // Si c'est une URL externe (http:// ou https://), on la retourne telle quelle
    if (path.startsWith("http://") || path.startsWith("https://")) {
        return path
    }

    // Si c'est un chemin d'image par défaut (profiles/p2.jpg, profiles/p3.jpg, etc.)
    if (path.startsWith("profiles/")) {
        val imageName = path.removePrefix("profiles/")
        // Vérifier si c'est une image par défaut (p2, p3, p4, p5)
        if (imageName.removeSuffix(".jpg") in listOf("p2", "p3", "p4", "p5")) {
            return "$BASE_MEDIA_URL/uploads/profiles/$imageName"
        }
        // Sinon, c'est une image uploadée
        return "$BASE_MEDIA_URL/uploads/$path"
    }

    // Pour les autres chemins, construire l'URL complète
    val sanitized = if (path.startsWith("/")) path else "/$path"
    return BASE_MEDIA_URL + sanitized
}

private fun buildCreatorProfileRoute(user: ReelUserData): String {
    val baseRoute = "creatorProfile/${user.userId}"
    val params = listOf(
        "username" to user.username,
        "fullName" to (user.fullName ?: ""),
        "avatar" to (user.profilePicture ?: ""),
        "role" to (user.role ?: "")
    )
        .joinToString("&") { (key, value) -> "$key=${Uri.encode(value)}" }
    return "$baseRoute?$params"
}

private fun formatCount(count: Int): String {
    return when {
        count >= 1_000_000 -> "${count / 1_000_000}M"
        count >= 1_000 -> "${count / 1_000}K"
        else -> count.toString()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderBottomSheet(
    reel: ReelData,
    onDismiss: () -> Unit,
    onOrderSuccess: () -> Unit
) {
    // Votre implémentation OrderBottomSheet ici
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelDetailScreen(
    navController: NavController,
    reelId: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var reel by remember { mutableStateOf<ReelData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var isLiked by remember { mutableStateOf(false) }

    // Charger le reel
    LaunchedEffect(reelId) {
        isLoading = true
        error = null
        try {
            val response = RetrofitInstance.api.getReelById(reelId)
            if (response.isSuccessful && response.body()?.statusCode == 200) {
                reel = response.body()?.data
                reel?.let {
                    // Charger le statut du like
                    try {
                        val likeResponse = RetrofitInstance.api.getLikeStatus(reelId)
                        if (likeResponse.isSuccessful && likeResponse.body()?.statusCode == 200) {
                            isLiked = likeResponse.body()?.data?.hasLiked ?: false
                        }
                    } catch (e: Exception) {
                        // Ignorer l'erreur du like status
                    }
                }
            } else {
                error = "Impossible de charger le reel"
            }
        } catch (e: Exception) {
            error = "Erreur: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    // Fonction pour toggle le like
    val onLikeToggle: () -> Unit = {
        scope.launch {
            try {
                if (isLiked) {
                    RetrofitInstance.api.unlikeReel(reelId)
                } else {
                    RetrofitInstance.api.likeReel(reelId)
                }
                isLiked = !isLiked
                reel?.let { r ->
                    reel = r.copy(
                        likesCount = if (isLiked) r.likesCount + 1 else r.likesCount - 1,
                        isLiked = isLiked
                    )
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Erreur lors du like", Toast.LENGTH_SHORT).show()
            }
        }
        Unit
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reel") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Retour")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFFF9800))
                }
            }
            error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(error ?: "Erreur", color = Color.White)
                        Button(onClick = { navController.popBackStack() }) {
                            Text("Retour")
                        }
                    }
                }
            }
            reel != null -> {
                val screenHeight = LocalConfiguration.current.screenHeightDp.dp
                ReelFullScreen(
                    navController = navController,
                    rootNavController = navController,
                    reel = reel!!,
                    isPlaying = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .height(screenHeight),
                    onLikeToggle = onLikeToggle
                )
            }
        }
    }
}