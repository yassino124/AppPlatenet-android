package com.example.projet.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import android.util.Log
import com.example.projet.data.local.AppDatabase
import com.example.projet.data.local.UserProfile
import com.example.projet.data.model.ProfileData
import com.example.projet.data.model.Restaurant
import com.example.projet.data.model.ReelData
import com.example.projet.data.model.SetProfilePictureRequest
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.data.repository.ReelRepository
import com.example.projet.utils.AvatarUtils
import com.google.gson.Gson
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val reelRepository = remember(context) { ReelRepository(context) }
    var profileData by remember { mutableStateOf<ProfileData?>(null) }
    var fullName by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf<String?>(null) }
    var selectedAvatarDrawableId by remember { mutableStateOf<Int?>(null) }
    var selectedDefaultImage by remember { mutableStateOf<String?>(null) } // p2, p3, p4, p5
    var externalUrl by remember { mutableStateOf("") }
    var profilePictureTabIndex by remember { mutableIntStateOf(0) } // 0 = default images, 1 = external URL
    var isSaving by remember { mutableStateOf(false) }
    var isSavingAvatar by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var ownedReels by remember { mutableStateOf<List<ReelData>>(emptyList()) }
    var isReelsLoading by remember { mutableStateOf(false) }
    var reelsError by remember { mutableStateOf<String?>(null) }
    var reelsReloadKey by remember { mutableIntStateOf(0) }
    var ownedRestaurants by remember { mutableStateOf<List<Restaurant>>(emptyList()) }
    var isRestaurantsLoading by remember { mutableStateOf(false) }
    var restaurantsError by remember { mutableStateOf<String?>(null) }
    var restaurantsReloadKey by remember { mutableIntStateOf(0) }

    val scope = rememberCoroutineScope()
    val avatarDrawables = remember { AvatarUtils.avatarDrawables }
    val db = remember { AppDatabase.getInstance(context) }
    val gson = remember { Gson() }

    // Fonction helper pour convertir ProfileData en UserProfile
    fun ProfileData.toUserProfile(): UserProfile {
        return UserProfile(
            user_id = this.user_id,
            username = this.username,
            email = this.email,
            full_name = this.full_name,
            profile_picture = this.profile_picture,
            role = this.role,
            account_status = this.account_status,
            bio = this.bio,
            preferred_categories = this.preferred_categories?.joinToString(",") ?: ""
        )
    }

    // Charger le profil
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                Log.d("EditProfile", "🔄 Chargement du profil...")

                // Essayer de charger depuis DAO d'abord
                val cachedProfile = db.userProfileDao().getCurrentProfile()
                if (cachedProfile != null) {
                    Log.d("EditProfile", "📂 Profil trouvé en cache")
                    profileData = ProfileData(
                        user_id = cachedProfile.user_id,
                        username = cachedProfile.username,
                        email = cachedProfile.email,
                        full_name = cachedProfile.full_name,
                        profile_picture = cachedProfile.profile_picture,
                        role = cachedProfile.role,
                        account_status = cachedProfile.account_status,
                        bio = cachedProfile.bio,
                        preferred_categories = cachedProfile.preferred_categories?.split(",") ?: emptyList()
                    )
                    fullName = profileData?.full_name ?: ""
                    selectedAvatar = profileData?.profile_picture
                    // Vérifier si c'est une image par défaut (profiles/p2.jpg, etc.)
                    profileData?.profile_picture?.let { pic ->
                        if (pic.startsWith("profiles/")) {
                            val imageName = pic.removePrefix("profiles/").removeSuffix(".jpg")
                            if (imageName in listOf("p2", "p3", "p4", "p5")) {
                                selectedDefaultImage = imageName
                            }
                        }
                    }
                    Log.d("EditProfile", "✅ Profil chargé depuis cache: $fullName")
                }

                // Charger depuis API et mettre à jour DAO
                Log.d("EditProfile", "🌐 Chargement depuis API...")
                val profileResponse = RetrofitInstance.api.getProfile()
                if (profileResponse.isSuccessful) {
                    val apiProfile = profileResponse.body()?.data
                    if (apiProfile != null) {
                        Log.d("EditProfile", "✅ Profil chargé depuis API")
                        profileData = apiProfile
                        fullName = apiProfile.full_name
                        selectedAvatar = apiProfile.profile_picture
                        // Vérifier si c'est une image par défaut (profiles/p2.jpg, etc.)
                        apiProfile.profile_picture?.let { pic ->
                            if (pic.startsWith("profiles/")) {
                                val imageName = pic.removePrefix("profiles/").removeSuffix(".jpg")
                                if (imageName in listOf("p2", "p3", "p4", "p5")) {
                                    selectedDefaultImage = imageName
                                }
                            }
                        }
                        // Sauvegarder dans DAO
                        db.userProfileDao().insertOrUpdateProfile(apiProfile.toUserProfile())
                        Log.d("EditProfile", "💾 Profil sauvegardé en cache")
                    }
                } else {
                    Log.e("EditProfile", "❌ Erreur API: ${profileResponse.code()}")
                    errorMessage = "Erreur chargement profil: ${profileResponse.code()}"
                }
            } catch (e: Exception) {
                Log.e("EditProfile", "💥 Erreur chargement profil: ${e.javaClass.simpleName} - ${e.message}")
                errorMessage = "Erreur: ${e.message}"
            }
        }
    }

    LaunchedEffect(profileData?.user_id, reelsReloadKey) {
        val userId = profileData?.user_id ?: return@LaunchedEffect
        try {
            isReelsLoading = true
            reelsError = null
            val result = reelRepository.getReelsByUser(userId)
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

    LaunchedEffect(profileData?.user_id, restaurantsReloadKey) {
        val userId = profileData?.user_id ?: return@LaunchedEffect
        try {
            isRestaurantsLoading = true
            restaurantsError = null
            val response = RetrofitInstance.api.getRestaurantsByUser(userId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.statusCode == 200) {
                    ownedRestaurants = body.data?.restaurants ?: emptyList()
                } else {
                    restaurantsError = body?.message ?: "Impossible de charger vos restaurants"
                    ownedRestaurants = emptyList()
                }
            } else {
                restaurantsError = "Erreur serveur (${response.code()})"
                ownedRestaurants = emptyList()
            }
        } catch (e: Exception) {
            restaurantsError = e.message ?: "Erreur inconnue"
            ownedRestaurants = emptyList()
        } finally {
            isRestaurantsLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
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
                .padding(paddingValues)
                .background(Color(0xFFFDFDFD))
        ) {
            // Message d'erreur
            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color.Red,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Avatar sélectionné (grand)
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .border(4.dp, Color(0xFF833AB4), CircleShape)
                    .background(Color(0xFFE0E0E0)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    selectedAvatarDrawableId != null -> {
                        Image(
                            painter = painterResource(id = selectedAvatarDrawableId!!),
                            contentDescription = "Selected Avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    selectedAvatar != null && selectedAvatar!!.isNotBlank() -> {
                        // Vérifier si c'est une URL externe ou une image locale
                        val imageUrl = if (selectedAvatar!!.startsWith("http://") || selectedAvatar!!.startsWith("https://")) {
                            selectedAvatar!!
                        } else if (selectedAvatar!!.startsWith("profiles/")) {
                            // Image par défaut (profiles/p2.jpg, etc.)
                            "http://10.0.2.2:3000/uploads/${selectedAvatar}"
                        } else {
                            // Image uploadée
                            "http://10.0.2.2:3000${if (selectedAvatar!!.startsWith("/")) selectedAvatar else "/$selectedAvatar"}"
                        }
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = "Selected Avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            error = painterResource(id = android.R.drawable.ic_menu_report_image)
                        )
                    }
                    else -> {
                        Text("No Avatar", color = Color.Gray)
                    }
                }

                // Indicateur de chargement pour avatar
                if (isSavingAvatar) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = Color.White,
                        strokeWidth = 3.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Champ Full Name
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF833AB4),
                    unfocusedBorderColor = Color.Gray
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Titre pour la sélection d'avatar
            Text(
                text = "Choose Profile Picture",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Onglets pour choisir entre images par défaut et URL externe
            TabRow(
                selectedTabIndex = profilePictureTabIndex,
                containerColor = Color.White,
                contentColor = Color(0xFF833AB4),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Tab(
                    selected = profilePictureTabIndex == 0,
                    onClick = { profilePictureTabIndex = 0 },
                    text = { Text("Default Images") }
                )
                Tab(
                    selected = profilePictureTabIndex == 1,
                    onClick = { profilePictureTabIndex = 1 },
                    text = { Text("External URL") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Contenu selon l'onglet sélectionné
            when (profilePictureTabIndex) {
                0 -> {
                    // Images par défaut (p2, p3, p4, p5)
                    val defaultImages = listOf("p2", "p3", "p4", "p5")
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                            .height(200.dp)
                    .padding(horizontal = 16.dp)
            ) {
                        items(defaultImages) { imageName ->
                            DefaultImageItem(
                                imageName = imageName,
                                imageUrl = "http://10.0.2.2:3000/uploads/profiles/${imageName}.jpg",
                                isSelected = selectedDefaultImage == imageName,
                                isLoading = isSavingAvatar && selectedDefaultImage == imageName,
                        onClick = {
                            if (!isSavingAvatar) {
                                        selectedDefaultImage = imageName
                                scope.launch {
                                    isSavingAvatar = true
                                    errorMessage = null
                                    try {
                                                Log.d("EditProfile", "🔄 Sauvegarde image par défaut: $imageName")
                                                val request = SetProfilePictureRequest(default_image = imageName)
                                                val response = RetrofitInstance.api.setProfilePicture(request)

                                            if (response.isSuccessful) {
                                                    Log.d("EditProfile", "✅ Photo de profil mise à jour avec succès")
                                                response.body()?.data?.let { updatedProfile ->
                                                    profileData = updatedProfile
                                                    selectedAvatar = updatedProfile.profile_picture
                                                        selectedAvatarDrawableId = null
                                                        externalUrl = ""
                                                    db.userProfileDao().insertOrUpdateProfile(updatedProfile.toUserProfile())
                                                        Log.d("EditProfile", "💾 Photo sauvegardée en cache")
                                                }
                                            } else {
                                                val errorBody = response.errorBody()?.string() ?: "Unknown error"
                                                    Log.e("EditProfile", "❌ Échec mise à jour: ${response.code()} - $errorBody")
                                                    errorMessage = "Erreur mise à jour: ${response.code()}"
                                                    selectedDefaultImage = null
                                                }
                                            } catch (e: Exception) {
                                                Log.e("EditProfile", "💥 Erreur: ${e.message}")
                                                errorMessage = "Erreur réseau: ${e.message}"
                                                selectedDefaultImage = null
                                            } finally {
                                                isSavingAvatar = false
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
                1 -> {
                    // URL externe
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        OutlinedTextField(
                            value = externalUrl,
                            onValueChange = { externalUrl = it },
                            label = { Text("Image URL") },
                            placeholder = { Text("https://example.com/image.jpg") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF833AB4),
                                unfocusedBorderColor = Color.Gray
                            ),
                            enabled = !isSavingAvatar
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                if (externalUrl.isNotBlank() && !isSavingAvatar) {
                                    scope.launch {
                                        isSavingAvatar = true
                                        errorMessage = null
                                        try {
                                            Log.d("EditProfile", "🔄 Sauvegarde URL externe: $externalUrl")
                                            val request = SetProfilePictureRequest(external_url = externalUrl)
                                            val response = RetrofitInstance.api.setProfilePicture(request)

                                            if (response.isSuccessful) {
                                                Log.d("EditProfile", "✅ Photo de profil mise à jour avec succès")
                                                response.body()?.data?.let { updatedProfile ->
                                                    profileData = updatedProfile
                                                    selectedAvatar = updatedProfile.profile_picture
                                            selectedAvatarDrawableId = null
                                                    selectedDefaultImage = null
                                                    db.userProfileDao().insertOrUpdateProfile(updatedProfile.toUserProfile())
                                                    Log.d("EditProfile", "💾 Photo sauvegardée en cache")
                                                }
                                                externalUrl = "" // Réinitialiser après succès
                                            } else {
                                                val errorBody = response.errorBody()?.string() ?: "Unknown error"
                                                Log.e("EditProfile", "❌ Échec mise à jour: ${response.code()} - $errorBody")
                                                errorMessage = "Erreur mise à jour: ${response.code()}"
                                        }
                                    } catch (e: Exception) {
                                            Log.e("EditProfile", "💥 Erreur: ${e.message}")
                                        errorMessage = "Erreur réseau: ${e.message}"
                                    } finally {
                                        isSavingAvatar = false
                                    }
                                }
                            }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF833AB4)),
                            enabled = !isSavingAvatar && externalUrl.isNotBlank()
                        ) {
                            if (isSavingAvatar) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Apply URL", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            profileData?.let {
                OwnedReelsSection(
                    reels = ownedReels,
                    isLoading = isReelsLoading,
                    error = reelsError,
                    onRetry = { reelsReloadKey++ }
                )

                Spacer(modifier = Modifier.height(16.dp))

                OwnedRestaurantsSection(
                    restaurants = ownedRestaurants,
                    isLoading = isRestaurantsLoading,
                    error = restaurantsError,
                    onRetry = { restaurantsReloadKey++ }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Bouton Save (pour full_name uniquement, l'avatar est sauvegardé automatiquement)
            Button(
                onClick = {
                    scope.launch {
                        isSaving = true
                        errorMessage = null
                        try {
                            Log.d("EditProfile", "🔄 Sauvegarde modifications...")

                            val textPlain = "text/plain".toMediaType()
                            val fullNameBody = fullName.toRequestBody(textPlain)
                            val bioBody = profileData?.bio?.toRequestBody(textPlain)

                            val response = RetrofitInstance.api.updateProfile(
                                fullName = fullNameBody,
                                bio = bioBody
                            )

                            if (response.isSuccessful) {
                                Log.d("EditProfile", "✅ Profil mis à jour avec succès")
                                // Mettre à jour DAO avec le nouveau profil
                                response.body()?.data?.let { updatedProfile ->
                                    db.userProfileDao().insertOrUpdateProfile(updatedProfile.toUserProfile())
                                    Log.d("EditProfile", "💾 Profil sauvegardé en cache")
                                }
                                navController.popBackStack()
                            } else {
                                val errorBody = response.errorBody()?.string() ?: "Unknown error"
                                Log.e("EditProfile", "❌ Échec mise à jour profil: ${response.code()} - $errorBody")
                                errorMessage = "Erreur mise à jour profil: ${response.code()}"
                            }
                        } catch (e: Exception) {
                            Log.e("EditProfile", "💥 Erreur mise à jour profil: ${e.message}")
                            errorMessage = "Erreur réseau: ${e.message}"
                        } finally {
                            isSaving = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp)
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF833AB4)),
                enabled = !isSaving && !isSavingAvatar && fullName.isNotBlank() && fullName != profileData?.full_name
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Save Changes",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun DefaultImageItem(
    imageName: String,
    imageUrl: String,
    isSelected: Boolean,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .border(
                width = if (isSelected) 4.dp else 2.dp,
                color = if (isSelected) Color(0xFF833AB4) else Color.Gray,
                shape = CircleShape
            )
            .clickable(
                enabled = !isLoading,
                onClick = onClick
            )
            .background(Color(0xFFE0E0E0)),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = "Default Avatar $imageName",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            error = painterResource(id = android.R.drawable.ic_menu_report_image)
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF833AB4).copy(alpha = 0.3f))
            )
        }

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        }
    }
}

@Composable
fun AvatarDrawableItem(
    drawableId: Int,
    isSelected: Boolean,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .border(
                width = if (isSelected) 4.dp else 2.dp,
                color = if (isSelected) Color(0xFF833AB4) else Color.Gray,
                shape = CircleShape
            )
            .clickable(
                enabled = !isLoading,
                onClick = onClick
            )
            .background(Color(0xFFE0E0E0)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableId),
            contentDescription = "Avatar",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF833AB4).copy(alpha = 0.3f))
            )
        }

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        }
    }
}

// Extension function pour créer RequestBody depuis File
private fun File.asRequestBody(contentType: okhttp3.MediaType): okhttp3.RequestBody {
    return this.readBytes().toRequestBody(contentType)
}

@Composable
private fun OwnedReelsSection(
    reels: List<ReelData>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit
) {
    SectionCard(title = "My reels") {
        when {
            isLoading -> SectionLoading()
            error != null -> SectionError(error, onRetry)
            reels.isEmpty() -> SectionEmpty("Vous n'avez pas encore créé de reel.")
            else -> {
                LazyRow {
                    items(reels, key = { it.reelId }) { reel ->
                        OwnedReelCard(reel)
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnedRestaurantsSection(
    restaurants: List<Restaurant>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit
) {
    SectionCard(title = "My restaurants") {
        when {
            isLoading -> SectionLoading()
            error != null -> SectionError(error, onRetry)
            restaurants.isEmpty() -> SectionEmpty("Aucun restaurant enregistré pour le moment.")
            else -> {
                LazyRow {
                    items(restaurants, key = { it.id }) { restaurant ->
                        OwnedRestaurantCard(restaurant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = Color(0xFF833AB4))
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SectionLoading() {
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
private fun SectionError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(message, color = Color.Red)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onRetry) {
            Text("Réessayer")
        }
    }
}

@Composable
private fun SectionEmpty(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(message, color = Color.Gray)
    }
}

@Composable
private fun OwnedReelCard(reel: ReelData) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .width(150.dp)
            .padding(end = 12.dp)
    ) {
        Card(
            modifier = Modifier
                .height(210.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.LightGray.copy(alpha = 0.2f))
        ) {
            val mediaPath = resolveMediaUrl(reel.thumbnailUrl ?: reel.videoUrl)
            val imageRequest = remember(mediaPath) {
                mediaPath?.let {
                    ImageRequest.Builder(context)
                        .data(it)
                        .decoderFactory(VideoFrameDecoder.Factory())
                        .crossfade(true)
                        .build()
                }
            }
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = reel.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFE1BEE7)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🎬", fontSize = 36.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = reel.caption?.ifBlank { "Sans légende" } ?: "Sans légende",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 2,
            color = Color.Black
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${formatCount(reel.viewsCount)} vues • ${formatCount(reel.likesCount)} likes",
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}

@Composable
private fun OwnedRestaurantCard(restaurant: Restaurant) {
    Column(
        modifier = Modifier
            .width(200.dp)
            .padding(end = 12.dp)
    ) {
        Card(
            modifier = Modifier
                .height(160.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.LightGray.copy(alpha = 0.2f))
        ) {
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
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = restaurant.name,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            color = Color.Black
        )
        Text(
            text = restaurant.address,
            fontSize = 12.sp,
            color = Color.Gray,
            maxLines = 2
        )
        restaurant.description?.takeIf { it.isNotBlank() }?.let {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = it,
                fontSize = 12.sp,
                color = Color(0xFF616161),
                maxLines = 2
            )
        }
    }
}

private fun resolveMediaUrl(path: String?): String? {
    if (path.isNullOrBlank()) return null
    return if (path.startsWith("http")) {
        path
    } else {
        val sanitized = if (path.startsWith("/")) path else "/$path"
        "http://10.0.2.2:3000$sanitized"
    }
}

private fun formatCount(count: Int): String {
    return when {
        count >= 1_000_000 -> "${count / 1_000_000}M"
        count >= 1_000 -> "${count / 1_000}K"
        else -> count.toString()
    }
}