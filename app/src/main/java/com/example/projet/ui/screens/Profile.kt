package com.example.projet.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.example.projet.R
import com.example.projet.data.local.AppDatabase
import com.example.projet.data.local.UserProfile
import com.example.projet.data.model.Restaurant
import com.example.projet.data.model.ReelData
import com.example.projet.data.model.SetProfilePictureRequest
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.data.repository.ReelRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Log
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.example.projet.utils.AuthManager
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reelRepository = remember(context) { ReelRepository(context) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    // 🔥 ÉTATS POUR LES DONNÉES UTILISATEUR
    var userName by remember { mutableStateOf("Loading...") }
    var userUsername by remember { mutableStateOf("user") }
    var userRole by remember { mutableStateOf("User") }
    var userEmail by remember { mutableStateOf("") }
    var userId by remember { mutableStateOf<String?>(null) }
    var profilePictureUrl by remember { mutableStateOf<String?>(null) }

    // 🔥 ÉTATS POUR LA PHOTO DE PROFIL
    var profilePhotoUri by remember { mutableStateOf<Uri?>(null) }
    var profilePhotoUrl by remember { mutableStateOf<String?>(null) } // URL externe ou image par défaut
    var showProfileImagePicker by remember { mutableStateOf(false) }
    var isSavingProfilePicture by remember { mutableStateOf(false) }

    var ownedReels by remember { mutableStateOf<List<ReelData>>(emptyList()) }
    var isReelsLoading by remember { mutableStateOf(false) }
    var reelsError by remember { mutableStateOf<String?>(null) }
    var reelsReloadKey by remember { mutableIntStateOf(0) }
    var ownedRestaurants by remember { mutableStateOf<List<Restaurant>>(emptyList()) }
    var isRestaurantsLoading by remember { mutableStateOf(false) }
    var restaurantsError by remember { mutableStateOf<String?>(null) }
    var restaurantsReloadKey by remember { mutableIntStateOf(0) }

    // Image picker launcher pour la galerie
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            profilePhotoUri = uri
            profilePhotoUrl = null
            // Sauvegarder immédiatement
            scope.launch {
                saveProfilePictureFromUri(context, uri)
            }
        }
    }

    // 🔥 CHARGER LES DONNÉES UTILISATEUR
    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            try {
                val db = AppDatabase.getInstance(context)

                // 1. Charger depuis le cache local d'abord (pour affichage rapide)
                val cachedProfile = db.userProfileDao().getCurrentProfile()
                if (cachedProfile != null) {
                    Log.d("ProfileScreen", "📂 Profil trouvé en cache: ${cachedProfile.username}")
                    withContext(Dispatchers.Main) {
                        userName = cachedProfile.full_name ?: cachedProfile.username
                        userUsername = cachedProfile.username
                        userEmail = cachedProfile.email
                        userRole = if (cachedProfile.role.lowercase() == "chef") "Chef" else "User"
                        userId = cachedProfile.user_id
                        profilePictureUrl = cachedProfile.profile_picture
                        // Vérifier si c'est une image par défaut
                        cachedProfile.profile_picture?.let { pic ->
                            if (pic.startsWith("profiles/")) {
                                val imageName = pic.removePrefix("profiles/").removeSuffix(".jpg")
                                if (imageName in listOf("p2", "p3", "p4", "p5")) {
                                    profilePhotoUrl = imageName
                                }
                            } else if (pic.startsWith("http://") || pic.startsWith("https://")) {
                                profilePhotoUrl = pic
                            }
                        }
                    }
                }

                // 2. Charger depuis l'API pour obtenir les données à jour
                Log.d("ProfileScreen", "🌐 Chargement depuis API...")
                try {
                    val profileResponse = RetrofitInstance.api.getProfile()
                    if (profileResponse.isSuccessful) {
                        val apiProfile = profileResponse.body()?.data
                        if (apiProfile != null) {
                            Log.d("ProfileScreen", "✅ Profil chargé depuis API: ${apiProfile.username}")
                            withContext(Dispatchers.Main) {
                                userName = apiProfile.full_name ?: apiProfile.username
                                userUsername = apiProfile.username
                                userEmail = apiProfile.email
                                userRole = if (apiProfile.role.lowercase() == "chef") "Chef" else "User"
                                userId = apiProfile.user_id
                                profilePictureUrl = apiProfile.profile_picture
                                // Vérifier si c'est une image par défaut
                                apiProfile.profile_picture?.let { pic ->
                                    if (pic.startsWith("profiles/")) {
                                        val imageName = pic.removePrefix("profiles/").removeSuffix(".jpg")
                                        if (imageName in listOf("p2", "p3", "p4", "p5")) {
                                            profilePhotoUrl = imageName
                                        }
                                    } else if (pic.startsWith("http://") || pic.startsWith("https://")) {
                                        profilePhotoUrl = pic
                                    }
                                }
                            }

                            // Sauvegarder dans le cache
                            val userProfile = com.example.projet.data.local.UserProfile(
                                user_id = apiProfile.user_id,
                                username = apiProfile.username,
                                email = apiProfile.email,
                                full_name = apiProfile.full_name,
                                profile_picture = apiProfile.profile_picture,
                                role = apiProfile.role,
                                account_status = apiProfile.account_status,
                                bio = apiProfile.bio,
                                preferred_categories = apiProfile.preferred_categories?.joinToString(",") ?: ""
                            )
                            db.userProfileDao().insertOrUpdateProfile(userProfile)
                            Log.d("ProfileScreen", "💾 Profil sauvegardé en cache")
                        }
                    } else {
                        Log.e("ProfileScreen", "❌ Erreur API: ${profileResponse.code()}")
                        // Si l'API échoue, on garde les données du cache si disponibles
                    }
                } catch (apiException: Exception) {
                    Log.e("ProfileScreen", "❌ Erreur appel API: ${apiException.message}")
                    // Si l'API échoue, on garde les données du cache si disponibles
                }

                // 3. Si pas de données du tout, essayer Session ou SharedPreferences
                if (userId == null) {
                    val session = db.sessionDao().getSession()
                    if (session != null) {
                        Log.d("ProfileScreen", "✅ Session found: ${session.email}")
                        withContext(Dispatchers.Main) {
                            userName = session.email.substringBefore("@")
                            userUsername = session.email.substringBefore("@")
                            userEmail = session.email
                            userRole = "User"
                        }
                    } else {
                        val sharedPref = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
                        val savedUsername = sharedPref.getString("saved_username", null)
                        val savedEmail = sharedPref.getString("saved_email", null)

                        withContext(Dispatchers.Main) {
                            if (!savedUsername.isNullOrBlank()) {
                                userName = savedUsername
                                userUsername = savedUsername
                            } else if (!savedEmail.isNullOrBlank()) {
                                userName = savedEmail.substringBefore("@")
                                userUsername = savedEmail.substringBefore("@")
                                userEmail = savedEmail
                            } else {
                                userName = "Guest User"
                                userUsername = "guest"
                            }
                            userRole = "User"
                        }
                    }
                }

                Log.d("ProfileScreen", "✅ User loaded: $userName (@$userUsername)")

            } catch (e: Exception) {
                Log.e("ProfileScreen", "❌ Error loading user: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    userName = "Guest User"
                    userUsername = "guest"
                }
            }
        }
    }

    LaunchedEffect(userId, reelsReloadKey) {
        val id = userId ?: return@LaunchedEffect
        try {
            isReelsLoading = true
            reelsError = null
            val result = reelRepository.getReelsByUser(id)
            if (result.isSuccess) {
                ownedReels = result.getOrDefault(emptyList())
            } else {
                reelsError = result.exceptionOrNull()?.message ?: "Impossible de charger vos reels"
                ownedReels = emptyList()
            }
        } catch (e: Exception) {
            reelsError = e.message ?: "Erreur inconnue"
            ownedReels = emptyList()
        } finally {
            isReelsLoading = false
        }
    }

    LaunchedEffect(userId, restaurantsReloadKey) {
        val id = userId ?: return@LaunchedEffect
        try {
            isRestaurantsLoading = true
            restaurantsError = null
            Log.d("ProfileScreen", "🔄 Chargement des restaurants pour userId: $id")

            val response = RetrofitInstance.api.getRestaurantsByUser(id)
            Log.d("ProfileScreen", "📡 Réponse HTTP: code=${response.code()}, isSuccessful=${response.isSuccessful}")

            if (response.isSuccessful) {
                val body = response.body()
                Log.d("ProfileScreen", "📦 Body reçu: ${body != null}")

                if (body != null) {
                    Log.d("ProfileScreen", "   - statusCode: ${body.statusCode}")
                    Log.d("ProfileScreen", "   - message: ${body.message}")
                    Log.d("ProfileScreen", "   - data: ${body.data != null}")

                    if (body.data != null) {
                        Log.d("ProfileScreen", "   - total: ${body.data.total}")
                        Log.d("ProfileScreen", "   - restaurants: ${body.data.restaurants?.size ?: 0}")

                        val restaurants = body.data.restaurants ?: emptyList()
                        if (restaurants.isNotEmpty()) {
                            ownedRestaurants = restaurants
                            Log.d("ProfileScreen", "✅ ${restaurants.size} restaurants chargés et assignés")
                            restaurants.forEachIndexed { index, restaurant ->
                                Log.d("ProfileScreen", "   Restaurant $index: ${restaurant.name} (ID: ${restaurant.id})")
                            }
                        } else {
                            ownedRestaurants = emptyList()
                            Log.d("ProfileScreen", "ℹ️ Aucun restaurant trouvé (liste vide)")
                        }
                    } else {
                        Log.w("ProfileScreen", "⚠️ Body.data est null")
                        ownedRestaurants = emptyList()
                        restaurantsError = "Données invalides reçues du serveur"
                    }
                } else {
                    Log.e("ProfileScreen", "❌ Body est null")
                    restaurantsError = "Réponse vide du serveur"
                    ownedRestaurants = emptyList()
                }
            } else {
                val errorBody = response.errorBody()?.string()
                restaurantsError = "Erreur serveur (${response.code()})"
                ownedRestaurants = emptyList()
                Log.e("ProfileScreen", "❌ Erreur HTTP: ${response.code()}")
                Log.e("ProfileScreen", "   Error body: $errorBody")
            }
        } catch (e: Exception) {
            restaurantsError = e.message ?: "Erreur inconnue"
            ownedRestaurants = emptyList()
            Log.e("ProfileScreen", "💥 Exception lors du chargement des restaurants", e)
            e.printStackTrace()
        } finally {
            isRestaurantsLoading = false
            Log.d("ProfileScreen", "🏁 Fin du chargement des restaurants. ownedRestaurants.size = ${ownedRestaurants.size}")
        }
    }

    // 🔥 FONCTION LOGOUT SIMPLIFIÉE
    fun performLogout() {
        isLoading = true
        scope.launch {
            try {
                Log.d("ProfileScreen", "🚀 Starting logout process...")

                // 1. Nettoyage des données avec AuthManager
                withContext(Dispatchers.IO) {
                    // Utiliser AuthManager pour le logout
                    AuthManager.logout()

                    // Nettoyage supplémentaire de la base de données
                    val db = AppDatabase.getInstance(context)
                    db.sessionDao().clearSession()
                    db.userProfileDao().clearProfile()

                    // Nettoyage des SharedPreferences supplémentaires
                    val sharedPref = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
                    sharedPref.edit().clear().apply()

                    Log.d("ProfileScreen", "✅ All data cleared with AuthManager")
                }

                // 2. Vérification que tout est bien nettoyé
                RetrofitInstance.setToken(null)

                // 3. Petit délai pour assurer la synchronisation
                delay(300)

                // 4. Vérification finale du statut
                val isStillLoggedIn = AuthManager.isLoggedIn.value
                Log.d("ProfileScreen", "🔍 Final auth status: $isStillLoggedIn")

                if (isStillLoggedIn) {
                    Log.e("ProfileScreen", "❌ AuthManager still shows user as logged in!")
                    // Forcer un nettoyage supplémentaire
                    AuthManager.logout()
                    delay(200)
                }

                Log.d("ProfileScreen", "✅ Redirecting to login")

                // 5. 🔥 CORRECTION : Navigation garantie vers login
                withContext(Dispatchers.Main) {
                    // Utiliser une navigation simple et robuste
                    navController.navigate("login") {
                        // Nettoyer toute la pile de navigation
                        popUpTo("login") { inclusive = true }
                        // Éviter les duplications
                        launchSingleTop = true
                    }
                }

            } catch (e: Exception) {
                Log.e("ProfileScreen", "❌ Logout error: ${e.message}")

                // 🔥 NAVIGATION DE SECOURS même en cas d'erreur
                withContext(Dispatchers.Main) {
                    try {
                        navController.navigate("login") {
                            popUpTo("login") { inclusive = true }
                            launchSingleTop = true
                        }
                    } catch (navException: Exception) {
                        Log.e("ProfileScreen", "💥 Navigation error: ${navException.message}")
                        // Dernière tentative
                        navController.navigate("login")
                    }
                }
            } finally {
                isLoading = false
                Log.d("ProfileScreen", "🏁 Logout process completed")
            }
        }
    }

    // Dialog de confirmation
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("🚪", fontSize = 28.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Logout",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF833AB4),
                        fontSize = 20.sp
                    )
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Are you sure you want to logout?",
                        textAlign = TextAlign.Center,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "You'll need to login again next time",
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        performLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF6A00)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Yes, Logout", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showLogoutDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.Gray
                    )
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    val gradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF833AB4),
            Color(0xFFC13584),
            Color(0xFFFD1D1D),
            Color(0xFFF77737),
            Color(0xFFFCAF45)
        )
    )

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFAFAFA),
            Color(0xFFF5F5F5)
        )
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundGradient)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 100.dp)
        ) {
            // --- EN-TÊTE AMÉLIORÉE ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = gradient,
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                    )
                    .padding(vertical = 48.dp, horizontal = 24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Photo de profil avec effet de profondeur
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .shadow(
                                elevation = 24.dp,
                                shape = CircleShape,
                                ambientColor = Color(0xFF833AB4).copy(alpha = 0.3f),
                                spotColor = Color(0xFFC13584).copy(alpha = 0.2f)
                            )
                            .border(
                                width = 4.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(Color.White, Color(0xFFE0E0E0))
                                ),
                                shape = CircleShape
                            )
                            .clip(CircleShape)
                            .background(Color(0xFFF0F0F0))
                            .clickable { showProfileImagePicker = true },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            profilePhotoUri != null -> {
                                AsyncImage(
                                    model = profilePhotoUri,
                                    contentDescription = "Profile picture",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            profilePhotoUrl != null -> {
                                val imageUrl = if (profilePhotoUrl!!.startsWith("http://") || profilePhotoUrl!!.startsWith("https://")) {
                                    profilePhotoUrl!!
                                } else {
                                    // Image par défaut (p2, p3, p4, p5)
                                    "http://10.0.2.2:3000/uploads/profiles/${profilePhotoUrl}.jpg"
                                }
                                AsyncImage(
                                    model = imageUrl,
                                    contentDescription = "Profile picture",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            profilePictureUrl != null -> {
                                val imageUrl = if (profilePictureUrl!!.startsWith("http://") || profilePictureUrl!!.startsWith("https://")) {
                                    profilePictureUrl!!
                                } else {
                                    "http://10.0.2.2:3000${if (profilePictureUrl!!.startsWith("/")) profilePictureUrl else "/$profilePictureUrl"}"
                                }
                                AsyncImage(
                                    model = imageUrl,
                                    contentDescription = "Profile picture",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                Image(
                                    painter = painterResource(id = R.drawable.group),
                                    contentDescription = "Profile picture",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // Indicateur de chargement
                        if (isSavingProfilePicture) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(34.dp),
                                color = Color.White,
                                strokeWidth = 3.dp
                            )
                        }

                        // Icône d'édition en overlay
                        if (!isSavingProfilePicture) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(40.dp)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF833AB4),
                                                Color(0xFFC13584)
                                            )
                                        ),
                                        CircleShape
                                    )
                                    .shadow(6.dp, CircleShape)
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit profile picture",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // NOM D'UTILISATEUR AVEC EFFET DE BRILLANCE
                    Text(
                        userName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        letterSpacing = 0.3.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "@$userUsername",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // BADGE DE RÔLE MODERNE
                    Surface(
                        color = Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.shadow(8.dp, RoundedCornerShape(24.dp)),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        ) {
                            Text("✨", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                userRole,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (userEmail.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            userEmail,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            // --- CARTE IA SUGGESTION AMÉLIORÉE ---
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 20.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(20.dp),
                        spotColor = Color(0xFF833AB4).copy(alpha = 0.1f)
                    ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF833AB4).copy(alpha = 0.1f),
                                        Color(0xFFC13584).copy(alpha = 0.05f)
                                    )
                                ),
                                CircleShape
                            )
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🤖", fontSize = 24.sp)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            "AI Insight",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Color(0xFF262626)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Add more cooking videos to boost engagement by 40%",
                            fontSize = 14.sp,
                            color = Color(0xFF636E72),
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // --- STATISTIQUES ÉLÉGANTES ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = BorderStroke(1.dp, Color(0xFFF0F0F0))
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = 10.dp)
                ) {
                    StatCard("127", "Reels", "🎬", Color(0xFF833AB4))
                    StatCard("45.2k", "Followers", "👥", Color(0xFFC13584))
                    StatCard("892", "Following", "➕", Color(0xFFF77737))
                }
            }

            // --- BOUTONS D'ACTION STYLÉS ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Edit Profile Button
                Button(
                    onClick = { navController.navigate("editProfile") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF262626)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 2.dp
                    )
                ) {
                    Text(
                        "Edit Profile",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                // Settings Button
                Surface(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { navController.navigate("settings") }
                        .shadow(3.dp, RoundedCornerShape(14.dp)),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, Color(0xFFEDEDED))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Color(0xFF262626),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // --- BOUTON LOGOUT ÉLÉGANT ---
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        Log.d("ProfileScreen", "🎯 Logout button clicked")
                        showLogoutDialog = true
                    },
                color = Color(0xFFFFF5F5),
                border = BorderStroke(1.5.dp, Color(0xFFFFE0E0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Logout,
                        contentDescription = "Logout",
                        tint = Color(0xFFED4956),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Log Out",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color(0xFFED4956)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- TABS MODERNES ---
            var selectedTab by remember { mutableStateOf(0) }
            Column {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        listOf("My Reels", "My Restaurants").forEachIndexed { index, title ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedTab = index }
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    if (index == 0) Icons.Default.VideoLibrary else Icons.Default.Restaurant,
                                    contentDescription = title,
                                    tint = if (selectedTab == index) Color(0xFF262626) else Color(0xFFB0B0B0),
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    title,
                                    fontSize = 13.sp,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedTab == index) Color(0xFF262626) else Color(0xFFB0B0B0)
                                )

                                // Indicateur actif
                                if (selectedTab == index) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(32.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color(0xFF833AB4),
                                                        Color(0xFFF77737)
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }
                }

                Divider(
                    color = Color(0xFFF0F0F0),
                    thickness = 1.5.dp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- CONTENU DES TABS ---
            if (selectedTab == 0) {
                ProfileReelsSection(
                    reels = ownedReels,
                    isLoading = isReelsLoading,
                    error = reelsError,
                    onRetry = { reelsReloadKey++ },
                    navController = navController
                )
            } else {
                ProfileRestaurantsSection(
                    restaurants = ownedRestaurants,
                    isLoading = isRestaurantsLoading,
                    error = restaurantsError,
                    onRetry = { restaurantsReloadKey++ },
                    navController = navController
                )
            }
        }

        // Loading overlay amélioré
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    modifier = Modifier
                        .width(200.dp)
                        .shadow(28.dp, RoundedCornerShape(24.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFFFF6A00),
                            modifier = Modifier.size(52.dp),
                            strokeWidth = 4.dp
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            "Logging out...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF262626)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Please wait",
                            fontSize = 15.sp,
                            color = Color(0xFF8E8E8E)
                        )
                    }
                }
            }
        }
    }

    // Dialog pour choisir la photo de profil
    if (showProfileImagePicker) {
        ProfileImagePickerDialog(
            onDismiss = { showProfileImagePicker = false },
            onGalleryClick = {
                showProfileImagePicker = false
                imagePickerLauncher.launch("image/*")
            },
            onDefaultImageSelected = { imageName ->
                showProfileImagePicker = false
                profilePhotoUrl = imageName
                profilePhotoUri = null
                scope.launch {
                    saveDefaultProfilePicture(context, imageName)
                }
            }
        )
    }
}

@Composable
fun StatCard(value: String, label: String, emoji: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(IntrinsicSize.Min)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                emoji,
                fontSize = 22.sp,
                modifier = Modifier.offset(y = (-2).dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                value,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = color,
                letterSpacing = 0.5.sp
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            label,
            fontSize = 14.sp,
            color = Color(0xFF8E8E8E),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ProfileReelsSection(
    reels: List<ReelData>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    navController: NavController
) {
    ProfileSectionCard(title = "My Reels") {
        when {
            isLoading -> ProfileSectionLoading()
            error != null -> ProfileSectionError(error, onRetry)
            reels.isEmpty() -> ProfileSectionEmpty("You haven't created any reels yet.")
            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(reels, key = { it.reelId }) { reel ->
                        ProfileReelCard(reel, navController)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileRestaurantsSection(
    restaurants: List<Restaurant>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    navController: NavController
) {
    ProfileSectionCard(title = "My Restaurants") {
        when {
            isLoading -> ProfileSectionLoading()
            error != null -> ProfileSectionError(error, onRetry)
            restaurants.isEmpty() -> ProfileSectionEmpty("No restaurants registered yet.")
            else -> {
                Log.d("ProfileRestaurantsSection", "📋 Affichage de ${restaurants.size} restaurants")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(restaurants, key = { it.id }) { restaurant ->
                        ProfileRestaurantCard(restaurant, navController)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        content()
    }
}

@Composable
private fun ProfileSectionLoading() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            color = Color(0xFF833AB4),
            strokeWidth = 3.dp
        )
    }
}

@Composable
private fun ProfileSectionError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Error,
            contentDescription = null,
            tint = Color(0xFFED4956),
            modifier = Modifier.size(42.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            message,
            color = Color(0xFF636E72),
            textAlign = TextAlign.Center,
            fontSize = 15.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF833AB4)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Try Again", fontSize = 15.sp)
        }
    }
}

@Composable
private fun ProfileSectionEmpty(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Collections,
            contentDescription = null,
            tint = Color(0xFFB0B0B0),
            modifier = Modifier.size(50.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            message,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            fontSize = 15.sp,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun ProfileReelCard(reel: ReelData, navController: NavController) {
    val context = LocalContext.current
    var imageLoading by remember { mutableStateOf(true) }
    var imageError by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .width(144.dp)
            .height(180.dp)
            .padding(4.dp)
            .clickable {
                val reelId = reel.reelId ?: reel.id
                if (reelId.isNotBlank()) {
                    try {
                        navController.navigate("reels/$reelId")
                    } catch (e: Exception) {
                        Log.e("Profile", "❌ Erreur navigation vers reel: ${e.message}", e)
                    }
                }
            },
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box {
            val thumbnailPath = reel.thumbnailUrl?.takeIf { it.isNotBlank() }
            val videoPath = reel.videoUrl?.takeIf { it.isNotBlank() }
            val mediaPath = thumbnailPath?.let { profileResolveMediaUrl(it) }
                ?: videoPath?.let { profileResolveMediaUrl(it) }

            val imageRequest = remember(mediaPath, videoPath, thumbnailPath) {
                mediaPath?.let { path ->
                    try {
                        val builder = ImageRequest.Builder(context)
                            .data(path)
                            .crossfade(true)

                        if (videoPath != null && thumbnailPath == null) {
                            builder.decoderFactory(VideoFrameDecoder.Factory())
                        }

                        builder.listener(
                            onStart = { imageLoading = true; imageError = false },
                            onSuccess = { _, _ -> imageLoading = false; imageError = false },
                            onError = { _, _ ->
                                imageLoading = false
                                imageError = true
                                Log.w("Profile", "❌ Erreur chargement thumbnail: $path")
                            }
                        )

                        builder.build()
                    } catch (e: Exception) {
                        Log.e("Profile", "❌ Erreur création ImageRequest: ${e.message}", e)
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

                if (imageLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF8F9FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF833AB4)
                        )
                    }
                }

                // Overlay avec informations
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.35f)
                                ),
                                startY = 0.7f
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    ) {
                        reel.caption?.takeIf { it.isNotBlank() }?.let { caption ->
                            Text(
                                caption,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF833AB4).copy(alpha = 0.1f),
                                    Color(0xFFC13584).copy(alpha = 0.05f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🎬", fontSize = 38.sp)
                        if (imageError) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Error",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileRestaurantCard(restaurant: Restaurant, navController: NavController) {
    Card(
        modifier = Modifier
            .width(220.dp)
            .padding(end = 4.dp)
            .clickable {
                try {
                    val restaurantId = restaurant.id
                    if (restaurantId.isNotBlank()) {
                        navController.navigate("restaurant/$restaurantId")
                    }
                } catch (e: Exception) {
                    Log.e("Profile", "❌ Erreur navigation vers restaurant: ${e.message}", e)
                }
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .height(140.dp)
                    .fillMaxWidth()
            ) {
                val cover = profileResolveMediaUrl(restaurant.photos?.firstOrNull())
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
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFE0F7FA),
                                        Color(0xFFB2EBF2)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🍽", fontSize = 44.sp)
                    }
                }

                // Rating overlay
                if (restaurant.rating > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFD700),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "%.1f".format(restaurant.rating),
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = restaurant.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    color = Color.Black
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFF636E72),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = restaurant.address,
                        fontSize = 14.sp,
                        color = Color(0xFF636E72),
                        maxLines = 2,
                        lineHeight = 17.sp
                    )
                }

                restaurant.description?.takeIf { it.isNotBlank() }?.let {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = it,
                        fontSize = 13.sp,
                        color = Color(0xFF8E8E8E),
                        maxLines = 2,
                        lineHeight = 17.sp
                    )
                }

                restaurant.reviews?.takeIf { it.isNotEmpty() }?.let { reviews ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${reviews.size} ${if (reviews.size == 1) "review" else "reviews"}",
                        fontSize = 13.sp,
                        color = Color(0xFF833AB4),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

private fun profileResolveMediaUrl(path: String?): String? {
    if (path.isNullOrBlank()) return null
    return if (path.startsWith("http")) {
        path
    } else {
        val sanitized = if (path.startsWith("/")) path else "/$path"
        "http://10.0.2.2:3000$sanitized"
    }
}

private fun profileFormatCount(count: Int): String {
    return when {
        count >= 1_000_000 -> "${count / 1_000_000}M"
        count >= 1_000 -> "${count / 1_000}K"
        else -> count.toString()
    }
}

// Fonction pour sauvegarder la photo depuis URI (upload)
private suspend fun saveProfilePictureFromUri(context: Context, uri: Uri) {
    try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val file = File(context.cacheDir, "profile_${System.currentTimeMillis()}.jpg")
        val outputStream = FileOutputStream(file)

        inputStream?.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }

        val requestFile = file.readBytes().toRequestBody("image/jpeg".toMediaType())
        val profilePicturePart = MultipartBody.Part.createFormData(
            "avatar",
            file.name,
            requestFile
        )

        // Pour l'upload, on utilise updateAvatar
        val avatarResponse = RetrofitInstance.api.updateAvatar(profilePicturePart)

        if (avatarResponse.isSuccessful) {
            Log.d("Profile", "✅ Photo de profil uploadée avec succès")
            // Mettre à jour le cache local
            avatarResponse.body()?.data?.let { updatedProfile ->
                val db = AppDatabase.getInstance(context)
                val userProfile = db.userProfileDao().getCurrentProfile()
                if (userProfile != null) {
                    val updated = userProfile.copy(profile_picture = updatedProfile.profile_picture)
                    db.userProfileDao().insertOrUpdateProfile(updated)
                }
            }
        } else {
            Log.e("Profile", "❌ Erreur upload photo: ${avatarResponse.code()}")
        }

        file.delete()
    } catch (e: Exception) {
        Log.e("Profile", "💥 Erreur sauvegarde photo: ${e.message}", e)
    }
}

// Fonction pour sauvegarder une image par défaut
private suspend fun saveDefaultProfilePicture(context: Context, imageName: String) {
    try {
        val request = SetProfilePictureRequest(default_image = imageName)
        val response = RetrofitInstance.api.setProfilePicture(request)

        if (response.isSuccessful) {
            Log.d("Profile", "✅ Photo de profil mise à jour avec succès")
            // Mettre à jour le cache local
            response.body()?.data?.let { updatedProfile ->
                val db = AppDatabase.getInstance(context)
                val userProfile = db.userProfileDao().getCurrentProfile()
                if (userProfile != null) {
                    val updated = userProfile.copy(profile_picture = updatedProfile.profile_picture)
                    db.userProfileDao().insertOrUpdateProfile(updated)
                }
            }
        } else {
            Log.e("Profile", "❌ Erreur mise à jour photo: ${response.code()}")
        }
    } catch (e: Exception) {
        Log.e("Profile", "💥 Erreur sauvegarde photo: ${e.message}", e)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileImagePickerDialog(
    onDismiss: () -> Unit,
    onGalleryClick: () -> Unit,
    onDefaultImageSelected: (String) -> Unit
) {
    val defaultImages = listOf("p2", "p3", "p4", "p5")

    AlertDialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Choose Profile Picture",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF262626)
                )
                Spacer(modifier = Modifier.height(20.dp))

                // Bouton Galerie
                Button(
                    onClick = onGalleryClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF262626)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Choose from Gallery", fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Or choose a default image:",
                    fontSize = 16.sp,
                    color = Color(0xFF636E72),
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Grille d'images par défaut
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    defaultImages.forEach { imageName ->
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onDefaultImageSelected(imageName) }
                                .shadow(6.dp, RoundedCornerShape(14.dp)),
                            color = Color.White,
                            border = BorderStroke(2.dp, Color(0xFFF0F0F0))
                        ) {
                            AsyncImage(
                                model = "http://10.0.2.2:3000/uploads/profiles/${imageName}.jpg",
                                contentDescription = "Default image $imageName",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel", fontSize = 16.sp)
                }
            }
        }
    }
}