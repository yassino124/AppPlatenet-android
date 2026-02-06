package com.example.projet.ui.screens

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.projet.data.model.AddReviewRequest
import com.example.projet.data.model.RestaurantDetailsResponse
import com.example.projet.data.model.RestaurantTagsResponse
import com.example.projet.data.model.ReviewData
import com.example.projet.data.model.SendMessageRequest
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.utils.BadWordsFilter
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CornerSize
import androidx.navigation.NavController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantScreen(
    restaurantId: String,
    onBackClick: () -> Unit = {},
    onMapClick: (String) -> Unit = { }, // restaurantId
    navController: NavController? = null // NavController pour naviguer vers MessagesScreen
) {
    val scrollState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // States
    var restaurantDetails by remember { mutableStateOf<RestaurantDetailsResponse?>(null) }
    var parsedReviews by remember { mutableStateOf<List<ReviewData>>(emptyList()) }
    val reviewerNames = remember { mutableStateMapOf<String, String>() }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var tags by remember { mutableStateOf<List<String>>(emptyList()) }
    var isTagsLoading by remember { mutableStateOf(false) }
    var newReviewText by remember { mutableStateOf("") } // Texte original pour l'envoi
    var newReviewRating by remember { mutableStateOf(5.0) }
    var isSubmittingReview by remember { mutableStateOf(false) }

    // States pour la messagerie
    var showMessageDialog by remember { mutableStateOf(false) }
    var messageText by remember { mutableStateOf("") }
    var isSendingMessage by remember { mutableStateOf(false) }

    // Fonction pour parser les reviews (format: "reviewId|userId|rating|comment")
    fun parseReviews(reviewStrings: List<String>): List<ReviewData> {
        return reviewStrings.mapNotNull { reviewString ->
            try {
                val parts = reviewString.split("|")
                if (parts.size >= 4) {
                    ReviewData(
                        _id = parts[0],
                        userId = parts[1],
                        username = "User ${parts[1].take(8)}", // Fallback si pas de username
                        userPhoto = null,
                        rating = parts[2].toDoubleOrNull() ?: 0.0,
                        comment = parts[3],
                        createdAt = ""
                    )
                } else {
                    null
                }
            } catch (e: Exception) {
                Log.e("RestaurantScreen", "Error parsing review: $reviewString", e)
                null
            }
        }
    }

    // Fetch restaurant data - Se déclenche à chaque changement de restaurantId
    LaunchedEffect(restaurantId) {
        if (restaurantId.isBlank()) {
            errorMessage = "Restaurant ID is missing"
            isLoading = false
            return@LaunchedEffect
        }

        isLoading = true
        isTagsLoading = true
        errorMessage = null
        restaurantDetails = null // Réinitialiser pour éviter d'afficher les anciennes données
        parsedReviews = emptyList()
        reviewerNames.clear()
        tags = emptyList()

        Log.d("RestaurantScreen", "Loading restaurant details with ID: $restaurantId")

        try {
            val response = RetrofitInstance.api.getRestaurantDetails(restaurantId)
            if (response.isSuccessful && response.body() != null) {
                restaurantDetails = response.body()
                // Parser les reviews
                parsedReviews = parseReviews(restaurantDetails?.reviews ?: emptyList())
                // Utiliser les tags depuis la réponse si disponibles (fallback)
                val tagsFromDetails = restaurantDetails?.tags
                if (!tagsFromDetails.isNullOrEmpty()) {
                    tags = tagsFromDetails
                    Log.d("RestaurantScreen", "Tags loaded from restaurant details: ${tags.size}")
                }
                Log.d(
                    "RestaurantScreen",
                    "Restaurant loaded successfully: ${restaurantDetails?.name}"
                )
                Log.d(
                    "RestaurantScreen",
                    "Photos: ${restaurantDetails?.photos?.size}, Menu: ${restaurantDetails?.menu?.size}, Reviews: ${parsedReviews.size}, Tags from details: ${tagsFromDetails?.size ?: 0}"
                )
            } else {
                val errorBody = response.errorBody()?.string()
                errorMessage =
                    "Failed to load restaurant: ${response.code()} - ${errorBody ?: response.message()}"
                Log.e(
                    "RestaurantScreen",
                    "Error: ${response.code()} - ${errorBody ?: response.message()}"
                )
            }

            // Charger les tags séparément
            try {
                Log.d("RestaurantScreen", "Fetching tags for restaurant: $restaurantId")
                val tagsResponse = RetrofitInstance.api.generateRestaurantTags(restaurantId)
                if (tagsResponse.isSuccessful) {
                    val tagsBody = tagsResponse.body()
                    Log.d("RestaurantScreen", "Tags response body: $tagsBody")
                    tags = tagsBody?.tags ?: emptyList()
                    Log.d("RestaurantScreen", "Tags loaded successfully: ${tags.size} tags")
                    tags.forEachIndexed { index, tag ->
                        Log.d("RestaurantScreen", "Tag $index: $tag")
                    }
                } else {
                    val errorBody = tagsResponse.errorBody()?.string()
                    Log.w(
                        "RestaurantScreen",
                        "Failed to load tags for $restaurantId: ${tagsResponse.code()} - ${errorBody ?: tagsResponse.message()}"
                    )
                    // Ne pas bloquer l'affichage si les tags échouent
                    tags = emptyList()
                }
            } catch (tagsException: Exception) {
                Log.e("RestaurantScreen", "Exception loading tags", tagsException)
                tagsException.printStackTrace()
                // Ne pas bloquer l'affichage si les tags échouent
                tags = emptyList()
            }
        } catch (e: Exception) {
            errorMessage = "Error: ${e.message}"
            Log.e("RestaurantScreen", "Exception loading restaurant", e)
            e.printStackTrace()
        } finally {
            isLoading = false
            isTagsLoading = false
        }
    }

    // Submit review function
    fun submitReview() {
        val trimmedText = newReviewText.trim()
        if (trimmedText.isBlank()) {
            Toast.makeText(context, "Please write a review before submitting", Toast.LENGTH_SHORT).show()
            return
        }

        // Valider le rating (doit être entre 1 et 5, converti en entier)
        val validRating = newReviewRating.coerceIn(1.0, 5.0).toInt().toDouble()

        scope.launch {
            isSubmittingReview = true
            try {
                val request = AddReviewRequest(
                    rating = validRating,
                    comment = trimmedText
                )

                Log.d("RestaurantScreen", "📤 Submitting review:")
                Log.d("RestaurantScreen", "   Restaurant ID: $restaurantId")
                Log.d("RestaurantScreen", "   Rating: $validRating")
                Log.d("RestaurantScreen", "   Comment: $trimmedText")

                val response = RetrofitInstance.api.addReview(restaurantId, request)

                if (response.isSuccessful) {
                    Log.d("RestaurantScreen", "✅ Review submitted successfully")
                    // Refresh restaurant data
                    val refreshResponse = RetrofitInstance.api.getRestaurantDetails(restaurantId)
                    if (refreshResponse.isSuccessful && refreshResponse.body() != null) {
                        restaurantDetails = refreshResponse.body()
                        parsedReviews = parseReviews(restaurantDetails?.reviews ?: emptyList())
                        Toast.makeText(context, "Review submitted!", Toast.LENGTH_SHORT).show()
                    }
                    newReviewText = ""
                    newReviewRating = 5.0
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("RestaurantScreen", "❌ Failed to submit review")
                    Log.e("RestaurantScreen", "   Status code: ${response.code()}")
                    Log.e("RestaurantScreen", "   Error body: $errorBody")
                    Log.e("RestaurantScreen", "   Request sent: rating=$validRating, comment='$trimmedText'")

                    val errorMessage = when (response.code()) {
                        400 -> "Invalid review data. Please check your rating (1-5) and comment."
                        401 -> "You must be logged in to submit a review."
                        404 -> "Restaurant not found."
                        else -> "Failed to submit review (${response.code()})"
                    }
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("RestaurantScreen", "💥 Exception submitting review", e)
                Log.e("RestaurantScreen", "   Exception: ${e.message}")
                e.printStackTrace()
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isSubmittingReview = false
            }
        }
    }

    // Fetch user names for reviews
    LaunchedEffect(parsedReviews) {
        parsedReviews.forEach { review ->
            val userId = review.userId
            if (userId.isNotBlank() && !reviewerNames.containsKey(userId)) {
                try {
                    val response = RetrofitInstance.api.getUserNameById(userId)
                    if (response.isSuccessful) {
                        val body = response.body()
                        val name = body?.data?.username?.takeIf { it.isNotBlank() }
                            ?: body?.data?.full_name?.takeIf { it.isNotBlank() }
                        if (name != null) {
                            reviewerNames[userId] = name
                        }
                    } else {
                        Log.w("RestaurantScreen", "Failed to fetch username for $userId: ${response.code()}")
                    }
                } catch (e: Exception) {
                    Log.w("RestaurantScreen", "Error fetching username for $userId", e)
                }
            }
        }
    }

    // Fonction pour envoyer un message
    fun sendMessage() {
        if (messageText.isBlank() || restaurantId.isBlank()) return

        scope.launch {
            isSendingMessage = true
            try {
                val request = com.example.projet.data.model.SendMessageRequest(
                    recipient_id = restaurantId,
                    content = messageText.trim(),
                    attachments = null,
                    reply_to_message_id = null
                )
                val response = RetrofitInstance.api.sendMessage(request)
                if (response.isSuccessful) {
                    Toast.makeText(context, "Message envoyé avec succès", Toast.LENGTH_SHORT).show()
                    messageText = ""
                    showMessageDialog = false
                } else {
                    Toast.makeText(context, "Erreur lors de l'envoi du message", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("RestaurantScreen", "Error sending message", e)
                Toast.makeText(context, "Erreur: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isSendingMessage = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Restaurant Details") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (navController != null) {
                                // Naviguer directement vers ChatScreen pour commencer une conversation
                                navController.navigate("chat/new?restaurantId=$restaurantId&participantType=restaurant")
                            } else {
                                // Fallback: ouvrir le dialog si pas de NavController
                                showMessageDialog = true
                            }
                        },
                        enabled = restaurantDetails != null
                    ) {
                        Icon(
                            Icons.Default.Message,
                            contentDescription = "Envoyer un message",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFF6B35),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFFFF6B35)
                    )
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            tint = Color.Red,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            errorMessage ?: "Unknown error",
                            color = Color.Red,
                            fontSize = 16.sp
                        )
                    }
                }

                restaurantDetails != null -> {
                    RestaurantContent(
                        restaurant = restaurantDetails!!,
                        restaurantId = restaurantId, // Passer restaurantId explicitement
                        reviews = parsedReviews,
                        reviewerNames = reviewerNames,
                        tags = tags,
                        isTagsLoading = isTagsLoading,
                        newReviewText = newReviewText, // Texte original (non filtré dans le champ)
                        onReviewTextChange = { text ->
                            newReviewText = text // Garder le texte original
                        },
                        newReviewRating = newReviewRating,
                        onRatingChange = { newReviewRating = it },
                        onSubmitReview = { submitReview() },
                        isSubmittingReview = isSubmittingReview,
                        onMapClick = { id ->
                            Log.d("RestaurantScreen", "🗺️ Clic sur l'icône de carte avec restaurantId: $id")
                            try {
                                onMapClick(id)
                                Log.d("RestaurantScreen", "✅ Navigation vers MapScreen déclenchée")
                            } catch (e: Exception) {
                                Log.e("RestaurantScreen", "❌ Erreur lors de la navigation vers MapScreen: ${e.message}", e)
                            }
                        }
                    )
                }
            }
        }

        // Dialog pour envoyer un message
        if (showMessageDialog) {
            AlertDialog(
                onDismissRequest = {
                    if (!isSendingMessage) {
                        showMessageDialog = false
                    }
                },
                title = {
                    Text(
                        text = "Envoyer un message",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "À: ${restaurantDetails?.name ?: "Restaurant"}",
                            fontSize = 14.sp,
                            color = Color(0xFF636E72),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            label = { Text("Votre message") },
                            placeholder = { Text("Ex: Bonjour, avez-vous des plats végétariens ?") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 5,
                            enabled = !isSendingMessage,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFF6B35),
                                unfocusedBorderColor = Color(0xFFB0BEC5)
                            )
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { sendMessage() },
                        enabled = messageText.isNotBlank() && !isSendingMessage,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF6B35)
                        )
                    ) {
                        if (isSendingMessage) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Envoi...")
                        } else {
                            Text("Envoyer")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            if (!isSendingMessage) {
                                showMessageDialog = false
                                messageText = ""
                            }
                        },
                        enabled = !isSendingMessage
                    ) {
                        Text("Annuler")
                    }
                }
            )
        }
    }
}

@Composable
fun RestaurantContent(
    restaurant: RestaurantDetailsResponse,
    restaurantId: String, // Ajouter restaurantId comme paramètre
    reviews: List<ReviewData>,
    reviewerNames: Map<String, String>,
    tags: List<String>,
    isTagsLoading: Boolean,
    newReviewText: String,
    onReviewTextChange: (String) -> Unit,
    newReviewRating: Double,
    onRatingChange: (Double) -> Unit,
    onSubmitReview: () -> Unit,
    isSubmittingReview: Boolean,
    onMapClick: (String) -> Unit = { } // restaurantId
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Header Image - Grande image principale en haut
        item {
            val photos = restaurant.photos
                ?: (if (restaurant.photo != null) listOf(restaurant.photo) else emptyList())
            val mainPhoto = photos.firstOrNull() ?: restaurant.photo

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (mainPhoto != null) {
                    val baseImageUrl = "http://10.0.2.2:3000"
                    val fullImageUrl = when {
                        mainPhoto.startsWith("http://") || mainPhoto.startsWith("https://") -> mainPhoto
                        mainPhoto.startsWith("/") -> "$baseImageUrl$mainPhoto"
                        else -> "$baseImageUrl/uploads/$mainPhoto"
                    }
                    AsyncImage(
                        model = fullImageUrl,
                        contentDescription = "Restaurant photo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFFFF6B35), Color(0xFFFF8C61))
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Restaurant,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(80.dp)
                        )
                    }
                }
            }

            // Galerie d'images supplémentaires si disponibles
            if (photos.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(photos.drop(1)) { photoUrl ->
                        val baseImageUrl = "http://10.0.2.2:3000"
                        val fullImageUrl = when {
                            photoUrl.startsWith("http://") || photoUrl.startsWith("https://") -> photoUrl
                            photoUrl.startsWith("/") -> "$baseImageUrl$photoUrl"
                            else -> "$baseImageUrl/uploads/$photoUrl"
                        }
                        AsyncImage(
                            model = fullImageUrl,
                            contentDescription = "Restaurant photo",
                            modifier = Modifier
                                .width(100.dp)
                                .height(100.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }

        // Restaurant Info Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = restaurant.name,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2D3436)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color(0xFFFF6B35),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = restaurant.address,
                            fontSize = 15.sp,
                            color = Color(0xFF636E72),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Icône de carte cliquable
                        IconButton(
                            onClick = {
                                // Utiliser restaurantId passé en paramètre plutôt que restaurant.id
                                val idToUse = restaurantId.takeIf { it.isNotBlank() }
                                    ?: restaurant.id.takeIf { it.isNotBlank() }
                                    ?: ""
                                Log.d("RestaurantContent", "🗺️ Clic sur l'icône de carte")
                                Log.d("RestaurantContent", "   restaurantId (paramètre): '$restaurantId'")
                                Log.d("RestaurantContent", "   restaurant.id: '${restaurant.id}'")
                                Log.d("RestaurantContent", "   idToUse: '$idToUse'")
                                if (idToUse.isNotBlank()) {
                                    onMapClick(idToUse)
                                    Log.d("RestaurantContent", "✅ onMapClick appelé avec id: $idToUse")
                                } else {
                                    Log.e("RestaurantContent", "❌ Aucun ID valide trouvé, impossible de naviguer vers MapScreen")
                                }
                            },
                            modifier = Modifier
                                .size(48.dp) // Augmenter la taille pour une meilleure zone cliquable
                        ) {
                            Icon(
                                Icons.Default.Map,
                                contentDescription = "View on map",
                                tint = Color(0xFFFF6B35),
                                modifier = Modifier.size(28.dp) // Augmenter la taille de l'icône
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "%.1f".format(restaurant.rating),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2D3436)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "(${reviews.size} reviews)",
                            fontSize = 14.sp,
                            color = Color(0xFF636E72)
                        )
                    }

                    if (!restaurant.description.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = restaurant.description,
                            fontSize = 15.sp,
                            color = Color(0xFF636E72),
                            lineHeight = 22.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFF636E72),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Owner: ${restaurant.ownerUsername}",
                            fontSize = 14.sp,
                            color = Color(0xFF636E72)
                        )
                    }
                }
            }
        }

        // Tags Section - Above Menu
        if (tags.isNotEmpty() || isTagsLoading) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    if (isTagsLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color(0xFFFF6B35),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Loading tags...",
                                fontSize = 14.sp,
                                color = Color(0xFF636E72)
                            )
                        }
                    } else if (tags.isNotEmpty()) {
                        // FlowRow pour un affichage flexible qui s'adapte à la largeur (comme dans l'image)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tags.forEachIndexed { index, tag ->
                                // Couleurs variées : orange, vert, bleu (couleurs du thème de l'app)
                                val tagColor = when (index % 3) {
                                    0 -> Color(0xFFFF6B35) // Orange (couleur principale)
                                    1 -> Color(0xFF00B894) // Vert (couleur secondaire)
                                    else -> Color(0xFF74B9FF) // Bleu
                                }

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = tagColor
                                ) {
                                    Text(
                                        text = tag.uppercase(),
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Menu Section
        if (restaurant.menu.isNotEmpty()) {
            item {
                Text(
                    text = "Menu",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2D3436),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            items(restaurant.menu) { dish ->
                DishCard(dish)
            }
        }

        // Reviews Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reviews (${reviews.size})",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2D3436)
                )
            }
        }

        // Add Review Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Write a Review",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2D3436)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Rating selector
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Rating:", fontSize = 15.sp, color = Color(0xFF636E72))
                        repeat(5) { index ->
                            Icon(
                                imageVector = if (index < newReviewRating.toInt()) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = if (index < newReviewRating.toInt()) Color(0xFFFFC107) else Color(
                                    0xFFB0BEC5
                                ),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { onRatingChange((index + 1).toDouble()) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = newReviewText,
                        onValueChange = onReviewTextChange,
                        label = { Text("Your review") },
                        placeholder = { Text("Share your experience...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF6B35),
                            focusedLabelColor = Color(0xFFFF6B35)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onSubmitReview,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF6B35)
                        ),
                        enabled = !isSubmittingReview && newReviewText.isNotBlank()
                    ) {
                        if (isSubmittingReview) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Submit Review", fontSize = 16.sp)
                        }
                    }
                }
            }
        }

        // Reviews List
        items(reviews) { review ->
            val displayReview = review.copy(
                username = reviewerNames[review.userId] ?: review.username,
                // Masquer les bad words uniquement à l'affichage (UI)
                comment = BadWordsFilter.filterBadWords(review.comment, context)
            )
            ReviewCard(displayReview)
        }
    }
}

@Composable
fun DishCard(dish: com.example.projet.data.model.DishData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Dish Image
            if (!dish.image.isNullOrBlank()) {
                val baseImageUrl = "http://10.0.2.2:3000"
                val fullImageUrl = when {
                    dish.image.startsWith("http://") || dish.image.startsWith("https://") -> dish.image
                    dish.image.startsWith("/") -> "$baseImageUrl${dish.image}"
                    else -> "$baseImageUrl/uploads/${dish.image}"
                }
                AsyncImage(
                    model = fullImageUrl,
                    contentDescription = dish.name,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(
                            Color(0xFFF0F0F0),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Restaurant,
                        contentDescription = null,
                        tint = Color(0xFFB0BEC5),
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dish.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF2D3436)
                )

                if (!dish.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = dish.description,
                        fontSize = 14.sp,
                        color = Color(0xFF636E72),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (dish.price != null && dish.price > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$${"%.2f".format(dish.price)}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF6B35)
                    )
                }
            }
        }
    }
}

@Composable
fun ReviewCard(review: com.example.projet.data.model.ReviewData) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // User Avatar
                if (!review.userPhoto.isNullOrBlank()) {
                    AsyncImage(
                        model = review.userPhoto,
                        contentDescription = review.username,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFFFF6B35), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = review.username.firstOrNull()?.uppercase() ?: "?",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = review.username,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2D3436)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(5) { index ->
                            Icon(
                                imageVector = if (index < review.rating.toInt()) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = if (index < review.rating.toInt()) Color(0xFFFFC107) else Color(
                                    0xFFB0BEC5
                                ),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = review.comment,
                fontSize = 15.sp,
                color = Color(0xFF636E72),
                lineHeight = 20.sp
            )
        }
    }
}