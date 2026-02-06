package com.example.projet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import android.util.Log
import androidx.compose.ui.draw.shadow
import com.example.projet.data.model.ReelData
import com.example.projet.data.model.Restaurant
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.data.repository.ReelRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorProfileScreen(
    navController: NavController,
    userId: String,
    initialUsername: String?,
    initialFullName: String?,
    initialAvatar: String?,
    initialRole: String?
) {
    val context = LocalContext.current
    val reelRepository = remember(context) { ReelRepository(context) }

    var username by remember { mutableStateOf(initialUsername ?: "") }
    var fullName by remember { mutableStateOf(initialFullName?.takeIf { it.isNotBlank() } ?: initialUsername.orEmpty()) }
    var avatarPath by remember { mutableStateOf(initialAvatar?.takeIf { it.isNotBlank() }) }
    
    // Log pour déboguer
    LaunchedEffect(initialAvatar) {
        Log.d("CreatorProfile", "📸 initialAvatar reçu: $initialAvatar")
    }
    LaunchedEffect(avatarPath) {
        Log.d("CreatorProfile", "📸 avatarPath mis à jour: $avatarPath")
    }
    var role by remember { mutableStateOf(initialRole ?: "") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var creatorReels by remember { mutableStateOf<List<ReelData>>(emptyList()) }
    var isReelsLoading by remember { mutableStateOf(false) }
    var reelsError by remember { mutableStateOf<String?>(null) }
    var reelsReloadKey by remember { mutableIntStateOf(0) }
    var creatorRestaurants by remember { mutableStateOf<List<Restaurant>>(emptyList()) }
    var isRestaurantsLoading by remember { mutableStateOf(false) }
    var restaurantsError by remember { mutableStateOf<String?>(null) }
    var restaurantsReloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(userId) {
        if (userId.isBlank()) return@LaunchedEffect
        try {
            isLoading = true
            errorMessage = null
            
            // Charger les informations de base depuis l'API
            Log.d("CreatorProfile", "🔄 Chargement des informations utilisateur pour userId: $userId")
            val response = RetrofitInstance.api.getUserNameById(userId)
            if (response.isSuccessful) {
                response.body()?.data?.let { data ->
                    username = data.username ?: initialUsername ?: ""
                    fullName = data.full_name?.takeIf { it.isNotBlank() } 
                        ?: data.username?.takeIf { it.isNotBlank() }
                        ?: initialFullName?.takeIf { it.isNotBlank() }
                        ?: initialUsername.orEmpty()
                    Log.d("CreatorProfile", "✅ Informations utilisateur chargées: $fullName (@$username)")
                }
            } else {
                Log.e("CreatorProfile", "❌ Erreur chargement utilisateur: ${response.code()}")
                errorMessage = "Failed to load user (${response.code()})"
            }
        } catch (e: Exception) {
            Log.e("CreatorProfile", "💥 Exception chargement utilisateur: ${e.message}", e)
            errorMessage = e.message
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(userId, reelsReloadKey) {
        if (userId.isBlank()) return@LaunchedEffect
        try {
            isReelsLoading = true
            reelsError = null
            Log.d("CreatorProfile", "🔄 Chargement des reels pour userId: $userId")
            
            // Utiliser l'API directement pour obtenir aussi les infos utilisateur
            val response = RetrofitInstance.api.getReelsByUser(userId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.statusCode == 200) {
                    val reels = body.data?.reels ?: emptyList()
                    creatorReels = reels
                    
                    // Extraire les informations utilisateur depuis la réponse si disponibles
                    body.data?.user?.let { userInfo ->
                        if (username.isBlank() || username == initialUsername) {
                            username = userInfo.username ?: username
                        }
                        if (fullName.isBlank() || fullName == initialFullName) {
                            fullName = userInfo.fullName?.takeIf { it.isNotBlank() } 
                                ?: userInfo.username?.takeIf { it.isNotBlank() }
                                ?: fullName
                        }
                    }
                    
                    // Extraire la photo de profil et le rôle depuis le premier reel si disponible
                    if (reels.isNotEmpty()) {
                        reels.firstOrNull()?.user?.let { userInfo ->
                            if (avatarPath.isNullOrBlank() || avatarPath == initialAvatar) {
                                userInfo.profilePicture?.let { pic ->
                                    if (pic.isNotBlank()) {
                                    avatarPath = pic
                                        Log.d("CreatorProfile", "📸 Photo de profil chargée depuis reel: $pic")
                                    }
                                }
                            }
                            if (role.isBlank() || role == initialRole) {
                                userInfo.role?.let { userRole ->
                                    role = userRole
                                }
                            }
                            // Mettre à jour aussi username et fullName si pas encore chargés
                            if (username.isBlank() || username == initialUsername) {
                                username = userInfo.username ?: username
                            }
                            if (fullName.isBlank() || fullName == initialFullName) {
                                fullName = userInfo.fullName?.takeIf { it.isNotBlank() } 
                                    ?: userInfo.username?.takeIf { it.isNotBlank() }
                                    ?: fullName
                            }
                        }
                    }
                    
                    Log.d("CreatorProfile", "✅ ${reels.size} reels chargés")
                } else {
                    reelsError = body?.message ?: "Unable to load reels"
                    creatorReels = emptyList()
                }
            } else {
                // Fallback sur le repository
                val result = reelRepository.getReelsByUser(userId)
                if (result.isSuccess) {
                    creatorReels = result.getOrDefault(emptyList())
                } else {
                    reelsError = result.exceptionOrNull()?.message ?: "Unable to load reels"
                    creatorReels = emptyList()
                }
            }
        } catch (e: Exception) {
            Log.e("CreatorProfile", "💥 Exception chargement reels: ${e.message}", e)
            reelsError = e.message
            creatorReels = emptyList()
        } finally {
            isReelsLoading = false
        }
    }

    LaunchedEffect(userId, restaurantsReloadKey) {
        if (userId.isBlank()) {
            Log.w("CreatorProfile", "⚠️ userId est vide, impossible de charger les restaurants")
            return@LaunchedEffect
        }
        try {
            isRestaurantsLoading = true
            restaurantsError = null
            Log.d("CreatorProfile", "🔄 Chargement des restaurants pour userId: $userId")
            
            val response = RetrofitInstance.api.getRestaurantsByUser(userId)
            Log.d("CreatorProfile", "📡 Réponse HTTP: code=${response.code()}, isSuccessful=${response.isSuccessful}")
            
            if (response.isSuccessful) {
                val body = response.body()
                Log.d("CreatorProfile", "📦 Body reçu: ${body != null}")
                
                if (body != null) {
                    Log.d("CreatorProfile", "   - statusCode: ${body.statusCode}")
                    Log.d("CreatorProfile", "   - message: ${body.message}")
                    Log.d("CreatorProfile", "   - data: ${body.data != null}")
                    
                    if (body.data != null) {
                        Log.d("CreatorProfile", "   - total: ${body.data.total}")
                        Log.d("CreatorProfile", "   - restaurants: ${body.data.restaurants?.size ?: 0}")
                        
                        val restaurants = body.data.restaurants ?: emptyList()
                        if (restaurants.isNotEmpty()) {
                    creatorRestaurants = restaurants
                    
                    // Extraire les informations utilisateur depuis la réponse si disponibles
                            body.data.user?.let { userInfo ->
                        if (username.isBlank() || username == initialUsername) {
                            username = userInfo.username ?: username
                        }
                        if (fullName.isBlank() || fullName == initialFullName) {
                            fullName = userInfo.fullName?.takeIf { it.isNotBlank() } 
                                ?: userInfo.username?.takeIf { it.isNotBlank() }
                                ?: fullName
                        }
                    }
                    
                            Log.d("CreatorProfile", "✅ ${restaurants.size} restaurants chargés et assignés")
                            restaurants.forEachIndexed { index, restaurant ->
                                Log.d("CreatorProfile", "   Restaurant $index: ${restaurant.name} (ID: ${restaurant.id})")
                            }
                } else {
                    creatorRestaurants = emptyList()
                            Log.d("CreatorProfile", "ℹ️ Aucun restaurant trouvé (liste vide)")
                }
            } else {
                        Log.w("CreatorProfile", "⚠️ Body.data est null")
                        creatorRestaurants = emptyList()
                        restaurantsError = "Données invalides reçues du serveur"
                    }
                } else {
                    Log.e("CreatorProfile", "❌ Body est null")
                    restaurantsError = "Réponse vide du serveur"
                    creatorRestaurants = emptyList()
                }
            } else {
                val errorBody = response.errorBody()?.string()
                restaurantsError = "Erreur serveur (${response.code()})"
                creatorRestaurants = emptyList()
                Log.e("CreatorProfile", "❌ Erreur HTTP: ${response.code()}")
                Log.e("CreatorProfile", "   Error body: $errorBody")
            }
        } catch (e: Exception) {
            restaurantsError = e.message ?: "Erreur inconnue"
            creatorRestaurants = emptyList()
            Log.e("CreatorProfile", "💥 Exception lors du chargement des restaurants", e)
            e.printStackTrace()
        } finally {
            isRestaurantsLoading = false
            Log.d("CreatorProfile", "🏁 Fin du chargement des restaurants. creatorRestaurants.size = ${creatorRestaurants.size}")
        }
    }

    val avatarUrl = remember(avatarPath) { resolveAvatarUrl(avatarPath) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val gradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF833AB4),
            Color(0xFFC13584),
            Color(0xFFF77737)
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Creator profile", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF833AB4),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFDFDFD))
                .verticalScroll(rememberScrollState())
                .padding(paddingValues)
        ) {
            if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    color = Color.Red,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(gradient)
                    .padding(vertical = 32.dp, horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(128.dp)
                            .clip(CircleShape)
                            .background(
                                if (avatarUrl != null) Color.Transparent else Color.White.copy(alpha = 0.2f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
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
                            val initials = (fullName.ifBlank { username }.take(2).uppercase()).takeIf { it.isNotBlank() } ?: "@"
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF833AB4), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    fontSize = 48.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = fullName.ifBlank { username },
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    if (username.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "@$username",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    role.takeIf { it.isNotBlank() }?.let {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.shadow(2.dp, RoundedCornerShape(20.dp)),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "✨ ${it.replaceFirstChar { c -> c.uppercase() }}",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            InsightCard()

            Spacer(modifier = Modifier.height(16.dp))

            // Stats dans une card (Style Instagram)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 8.dp)
            ) {
                CreatorStatCard("127", "Reels", "🎬")
                CreatorStatCard("45.2k", "Followers", "👥")
                CreatorStatCard("892", "Following", "➕")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ReadOnlyTextRow("Full name", fullName.ifBlank { "Not provided" })
            ReadOnlyTextRow("Username", if (username.isBlank()) "Not provided" else "@$username")
            ReadOnlyTextRow("Role", role.ifBlank { "User" })

            Spacer(modifier = Modifier.height(24.dp))

            // Tabs style Instagram
            Column {
                // Ligne de séparation
                Divider(
                    color = Color(0xFFDBDBDB),
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

            TabRow(
                selectedTabIndex = selectedTab,
                    containerColor = Color.White,
                    contentColor = Color(0xFF262626),
                    indicator = { tabPositions ->
                        if (tabPositions.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentSize(Alignment.BottomStart)
                                    .offset(x = tabPositions[selectedTab].left)
                                    .width(tabPositions[selectedTab].width)
                                    .height(2.dp)
                                    .background(
                                        Color(0xFF262626),
                                        RoundedCornerShape(topStart = 1.dp, topEnd = 1.dp)
                                    )
                            )
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                        text = {
                            Icon(
                                Icons.Default.VideoLibrary,
                                contentDescription = "Reels",
                                modifier = Modifier.size(24.dp),
                                tint = if (selectedTab == 0) Color(0xFF262626) else Color(0xFF8E8E8E)
                            )
                        }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                        text = {
                            Icon(
                                Icons.Default.Restaurant,
                                contentDescription = "Restaurants",
                                modifier = Modifier.size(24.dp),
                                tint = if (selectedTab == 1) Color(0xFF262626) else Color(0xFF8E8E8E)
                            )
                        }
                )
                }
            }

            if (selectedTab == 0) {
                CreatorReelsSection(
                    reels = creatorReels,
                    isLoading = isReelsLoading,
                    error = reelsError,
                    onRetry = { reelsReloadKey++ },
                    navController = navController
                )
            } else {
                CreatorRestaurantsSection(
                    restaurants = creatorRestaurants,
                    isLoading = isRestaurantsLoading,
                    error = restaurantsError,
                    onRetry = { restaurantsReloadKey++ },
                    navController = navController
                )
            }

            if (isLoading) {
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun InsightCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🤖", fontSize = 32.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("AI Insight", fontWeight = FontWeight.Bold, color = Color(0xFF833AB4))
                Text(
                    "Add more cooking videos to boost engagement by 40%",
                    color = Color.DarkGray,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun CreatorStatCard(value: String, label: String, emoji: String) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(IntrinsicSize.Min)
    ) {
        Text(
            value,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Color(0xFF262626),
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            label,
            fontSize = 13.sp,
            color = Color(0xFF8E8E8E),
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun ReadOnlyTextRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 13.sp, color = Color(0xFF9E9E9E))
        Text(
            text = value,
            modifier = Modifier.padding(top = 6.dp),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF212121)
        )
    }
}

@Composable
private fun CreatorReelsSection(
    reels: List<ReelData>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    navController: NavController
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Creator reels", fontWeight = FontWeight.Bold, color = Color(0xFF833AB4))
            Spacer(modifier = Modifier.height(12.dp))
            when {
                isLoading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator()
                    }
                }

                error != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(error, color = Color.Red, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onRetry) {
                            Text("Réessayer")
                        }
                    }
                }

                reels.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Ce créateur n'a pas encore publié de reel.", color = Color.Gray)
                    }
                }

                else -> {
                    // Style Instagram - grille avec LazyRow
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(reels, key = { it.reelId }) { reel ->
                            CreatorReelPreview(
                                reel = reel,
                                navController = navController
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorReelPreview(
    reel: ReelData,
    navController: NavController
) {
    val context = LocalContext.current
    var imageLoading by remember { mutableStateOf(true) }
    var imageError by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .width(150.dp)
            .height(150.dp)
            .padding(1.dp) // Style Instagram - grille avec espacement minimal
                .clickable {
                    // Naviguer vers ReelsScreen avec le reel spécifique
                    val reelId = reel.reelId ?: reel.id
                    if (reelId.isNotBlank()) {
                        try {
                            navController.navigate("reels/$reelId")
                        } catch (e: Exception) {
                            Log.e("CreatorProfile", "❌ Erreur navigation vers reel: ${e.message}", e)
                        }
                    }
            }
    ) {
        // Essayer d'abord thumbnailUrl, puis videoUrl
        val thumbnailPath = reel.thumbnailUrl?.takeIf { it.isNotBlank() }
        val videoPath = reel.videoUrl?.takeIf { it.isNotBlank() }
        val mediaPath = thumbnailPath?.let { resolveMediaUrl(it) } 
            ?: videoPath?.let { resolveMediaUrl(it) }
        
        val imageRequest = remember(mediaPath, videoPath, thumbnailPath) {
            mediaPath?.let { path ->
                try {
                    val builder = ImageRequest.Builder(context)
                        .data(path)
                        .crossfade(true)
                    
                    // Utiliser VideoFrameDecoder uniquement si on a une vidéo et pas de thumbnail
                    if (videoPath != null && thumbnailPath == null) {
                        builder.decoderFactory(VideoFrameDecoder.Factory())
                    }
                    
                    builder.listener(
                        onStart = { imageLoading = true; imageError = false },
                        onSuccess = { _, _ -> imageLoading = false; imageError = false },
                        onError = { _, _ -> 
                            imageLoading = false
                            imageError = true
                            Log.w("CreatorProfile", "❌ Erreur chargement thumbnail: $path")
                }
                    )
                    
                    builder.build()
                } catch (e: Exception) {
                    Log.e("CreatorProfile", "❌ Erreur création ImageRequest: ${e.message}", e)
                    imageError = true
                    null
                }
            }
        }
        
        if (imageRequest != null && !imageError) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = reel.caption,
                    contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onLoading = { imageLoading = true },
                onSuccess = { imageLoading = false },
                onError = { 
                    imageLoading = false
                    imageError = true
                }
            )
            
            // Afficher un indicateur de chargement pendant le chargement
            if (imageLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF5F5F5)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF833AB4)
                    )
                }
            }
        } else {
            // Fallback si pas d'image ou erreur
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF833AB4).copy(alpha = 0.1f),
                                Color(0xFFC13584).copy(alpha = 0.1f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🎬", fontSize = 32.sp)
                    if (imageError) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
                            "Erreur",
                            fontSize = 10.sp,
            color = Color.Gray
        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorRestaurantsSection(
    restaurants: List<Restaurant>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    navController: NavController
) {
    CreatorSectionCard(title = "Restaurants") {
        when {
            isLoading -> CreatorSectionLoading()
            error != null -> CreatorSectionError(error, onRetry)
            restaurants.isEmpty() -> CreatorSectionEmpty("Ce créateur n'a pas encore enregistré de restaurant.")
            else -> {
                Log.d("CreatorRestaurantsSection", "📋 Affichage de ${restaurants.size} restaurants")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(restaurants, key = { it.id }) { restaurant ->
                        Log.d("CreatorRestaurantsSection", "   - Restaurant: ${restaurant.name} (ID: ${restaurant.id})")
                        CreatorRestaurantCard(restaurant, navController)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = Color(0xFF833AB4))
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun CreatorSectionLoading() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun CreatorSectionError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(message, color = Color.Red, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onRetry) {
            Text("Réessayer")
        }
    }
}

@Composable
private fun CreatorSectionEmpty(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(message, color = Color.Gray, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CreatorRestaurantCard(restaurant: Restaurant, navController: NavController) {
    Column(
        modifier = Modifier
            .width(200.dp)
            .padding(end = 12.dp)
    ) {
        Card(
            modifier = Modifier
                .height(160.dp)
                .fillMaxWidth()
                .clickable {
                    try {
                        val restaurantId = restaurant.id
                        Log.d("CreatorProfile", "🍽 Clic sur restaurant: ${restaurant.name}, ID: $restaurantId")
                        if (restaurantId.isNotBlank()) {
                            val route = "restaurant/$restaurantId"
                            Log.d("CreatorProfile", "📍 Navigation vers: $route")
                            navController.navigate(route)
                            Log.d("CreatorProfile", "✅ Navigation réussie")
                        } else {
                            Log.e("CreatorProfile", "❌ Restaurant ID is blank")
                        }
                    } catch (e: Exception) {
                        Log.e("CreatorProfile", "❌ Erreur navigation vers restaurant: ${e.message}", e)
                    }
                },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.LightGray.copy(alpha = 0.2f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box {
            val cover = resolveMediaUrl(restaurant.photos?.firstOrNull())
            if (cover != null) {
                AsyncImage(
                    model = cover,
                    contentDescription = restaurant.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFE0F2F1)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🍽", fontSize = 36.sp)
                    }
                }
                
                // Rating overlay en haut à droite
                if (restaurant.rating > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFD700),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "%.1f".format(restaurant.rating),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = restaurant.name,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = Color.Black
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = Color(0xFF636E72),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = restaurant.address,
            fontSize = 12.sp,
            color = Color.Gray,
            maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
        )
        }
        restaurant.description?.takeIf { it.isNotBlank() }?.let {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = it,
                fontSize = 11.sp,
                color = Color(0xFF616161),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Afficher le nombre de reviews si disponible
        restaurant.reviews?.takeIf { it.isNotEmpty() }?.let { reviews ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${reviews.size} ${if (reviews.size == 1) "review" else "reviews"}",
                fontSize = 11.sp,
                color = Color(0xFF833AB4),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun resolveAvatarUrl(path: String?) = resolveMediaUrl(path)

private fun resolveMediaUrl(path: String?): String? {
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
            return "http://10.0.2.2:3000/uploads/profiles/$imageName"
        }
        // Sinon, c'est une image uploadée
        return "http://10.0.2.2:3000/uploads/$path"
    }
    
    // Pour les autres chemins, construire l'URL complète
    val sanitized = if (path.startsWith("/")) path else "/$path"
    return "http://10.0.2.2:3000$sanitized"
}

private fun formatCount(count: Int): String {
    return when {
        count >= 1_000_000 -> "${count / 1_000_000}M"
        count >= 1_000 -> "${count / 1_000}K"
        else -> count.toString()
    }
}

