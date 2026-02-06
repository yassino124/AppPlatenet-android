package com.example.projet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import android.util.Log
import androidx.compose.material.icons.automirrored.filled.MenuBook
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.projet.data.model.Restaurant
import com.example.projet.data.model.AllDishesItem
import com.example.projet.data.model.DailyCulinaryNewsItem
import com.example.projet.data.model.RestaurantChatbotRequest
import com.example.projet.data.model.RestaurantChatbotResponse
import com.example.projet.data.model.RestaurantChatbotRecommendation
import com.example.projet.data.model.RestaurantDetailsResponse
import com.example.projet.data.remote.RetrofitInstance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.*
import androidx.compose.foundation.border
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlin.random.Random

// Simple modèle pour l'historique de conversation du chatbot
data class ChatMessage(
    val fromAi: Boolean,
    val text: String
)

@Composable
fun RecipeStepCard(stepNumber: Int, stepText: String) {
    val stepColors = listOf(
        Color(0xFFFF6B35) to Color(0xFFFF8C5A),
        Color(0xFF00B894) to Color(0xFF00D4AA),
        Color(0xFF6C5CE7) to Color(0xFFA29BFE),
        Color(0xFFE17055) to Color(0xFFF39C12),
        Color(0xFF00B894) to Color(0xFF00D4AA),
        Color(0xFFFF6B35) to Color(0xFFFF8C5A),
        Color(0xFF6C5CE7) to Color(0xFFA29BFE),
        Color(0xFFE17055) to Color(0xFFF39C12)
    )
    val (primaryColor, secondaryColor) = stepColors[(stepNumber - 1) % stepColors.size]

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Numéro d'étape avec gradient coloré
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(primaryColor, secondaryColor)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber.toString(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Texte de l'étape
            Text(
                text = stepText,
                fontSize = 15.sp,
                color = Color(0xFF2D3436),
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
fun SearchScreen(navController: NavController) {
    // Variables pour les restaurants - ACTIF
    var showRestaurants by remember { mutableStateOf(false) }
    var restaurantsList by remember { mutableStateOf<List<Restaurant>>(emptyList()) }
    var isLoadingRestaurants by remember { mutableStateOf(false) }

    // Variables pour les restaurants recommandés (Trending)
    var showRecommendedRestaurants by remember { mutableStateOf(false) }
    var recommendedRestaurantsList by remember { mutableStateOf<List<Restaurant>>(emptyList()) }
    var isLoadingRecommended by remember { mutableStateOf(false) }

    // Variables pour les recettes (dishes globaux)
    var showRecipes by remember { mutableStateOf(false) }
    var dishesList by remember { mutableStateOf<List<AllDishesItem>>(emptyList()) }
    var isLoadingDishes by remember { mutableStateOf(false) }

    // État pour la recette générée par Gemini
    var selectedDishForRecipe by remember { mutableStateOf<AllDishesItem?>(null) }
    var recipeSteps by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoadingRecipe by remember { mutableStateOf(false) }
    var recipeError by remember { mutableStateOf<String?>(null) }

    // État pour les Daily AI Recommendations
    var dailyNews by remember { mutableStateOf<List<DailyCulinaryNewsItem>>(emptyList()) }
    var isLoadingDailyNews by remember { mutableStateOf(false) }
    var dailyNewsError by remember { mutableStateOf<String?>(null) }
    var currentNewsIndex by remember { mutableStateOf(0) }

    // État pour le chatbot restaurant AI
    var showChatbotDialog by remember { mutableStateOf(false) }
    var chatbotResponse by remember { mutableStateOf<RestaurantChatbotResponse?>(null) }
    var isLoadingChatbot by remember { mutableStateOf(false) }
    var chatbotError by remember { mutableStateOf<String?>(null) }

    var chatbotPeopleCountText by remember { mutableStateOf("") }
    var chatbotProfile by remember { mutableStateOf("") }
    var chatbotBudget by remember { mutableStateOf("") }
    var chatbotAvailability by remember { mutableStateOf("") }
    var chatbotCuisine by remember { mutableStateOf("") }
    var chatbotDietaryRestrictions by remember { mutableStateOf("") }
    var chatbotUserInput by remember { mutableStateOf("") }
    var chatHistory by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }


    val scope = rememberCoroutineScope()

    fun callChatbot() {
        scope.launch {
            isLoadingChatbot = true
            chatbotError = null

            val peopleCountInt = chatbotPeopleCountText.toIntOrNull()
            val request = RestaurantChatbotRequest(
                peopleCount = peopleCountInt,
                profile = chatbotProfile.ifBlank { null },
                budget = chatbotBudget.ifBlank { null },
                availability = chatbotAvailability.ifBlank { null },
                cuisine = chatbotCuisine.ifBlank { null },
                dietaryRestrictions = chatbotDietaryRestrictions.ifBlank { null }
            )

            try {
                Log.d("Chatbot", "📡 Appel API restaurantChatbot() avec $request")
                val response = RetrofitInstance.api.restaurantChatbot(request)
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        chatbotResponse = body
                        body.context?.let { ctx ->
                            ctx.peopleCount?.let { chatbotPeopleCountText = it.toString() }
                            ctx.profile?.let { chatbotProfile = it }
                            ctx.budget?.let { chatbotBudget = it }
                            ctx.availability?.let { chatbotAvailability = it }
                            ctx.cuisine?.let { chatbotCuisine = it }
                            ctx.dietaryRestrictions?.let { chatbotDietaryRestrictions = it }
                        }

                        // Ajouter la question de l'AI dans l'historique si présente
                        if (!body.question.isNullOrBlank()) {
                            chatHistory = chatHistory + ChatMessage(
                                fromAi = true,
                                text = body.question!!
                            )
                        }

                        // Si on a des recommandations complètes, les afficher comme un message AI
                        val recos = body.recommendations
                        if (!recos.isNullOrEmpty()) {
                            val sb = StringBuilder()
                            sb.appendLine(body.message ?: "Voici les meilleurs restaurants pour toi :")
                            recos.forEachIndexed { index, reco ->
                                sb.appendLine("${index + 1}. ${reco.name} – ${reco.matchReason}")
                            }
                            chatHistory = chatHistory + ChatMessage(
                                fromAi = true,
                                text = sb.toString().trim()
                            )
                        }
                    } else {
                        chatbotError = "Empty chatbot response"
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("Chatbot", "❌ Erreur HTTP ${response.code()}: $errorBody")
                    chatbotError = "Failed to contact AI assistant (${response.code()})"
                }
            } catch (e: Exception) {
                Log.e("Chatbot", "💥 Exception chatbot: ${e.javaClass.simpleName} - ${e.message}", e)
                chatbotError = "Network error while contacting AI assistant"
            } finally {
                isLoadingChatbot = false
            }
        }
    }

    fun sendChatbotUserMessage() {
        val trimmed = chatbotUserInput.trim()
        if (trimmed.isEmpty() || isLoadingChatbot) return

        // Ajouter le message de l'utilisateur à l'historique
        chatHistory = chatHistory + ChatMessage(fromAi = false, text = trimmed)

        // Remplir le champ approprié en fonction de l'étape actuelle
        val step = chatbotResponse?.step
        when (step) {
            "peopleCount" -> chatbotPeopleCountText = trimmed
            "profile" -> chatbotProfile = trimmed
            "budget" -> chatbotBudget = trimmed
            "availability" -> chatbotAvailability = trimmed
            "cuisine" -> chatbotCuisine = trimmed
            "dietaryRestrictions" -> chatbotDietaryRestrictions = trimmed
            else -> {
                // Si aucune étape, remplir le premier champ vide dans l'ordre logique
                when {
                    chatbotPeopleCountText.isBlank() -> chatbotPeopleCountText = trimmed
                    chatbotProfile.isBlank() -> chatbotProfile = trimmed
                    chatbotBudget.isBlank() -> chatbotBudget = trimmed
                    chatbotAvailability.isBlank() -> chatbotAvailability = trimmed
                    chatbotCuisine.isBlank() -> chatbotCuisine = trimmed
                    chatbotDietaryRestrictions.isBlank() -> chatbotDietaryRestrictions = trimmed
                    else -> chatbotProfile = trimmed // fallback
                }
            }
        }

        chatbotUserInput = ""
        callChatbot()
    }

    // Charger les daily news au premier affichage de l'écran
    LaunchedEffect(Unit) {
        if (dailyNews.isEmpty()) {
            isLoadingDailyNews = true
            dailyNewsError = null
            try {
                Log.d("DailyNews", "📡 Appel API getDailyCulinaryNews()")
                val response = RetrofitInstance.api.getDailyCulinaryNews()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (!body.isNullOrEmpty()) {
                        dailyNews = body
                        currentNewsIndex = 0
                        Log.d("DailyNews", "✅ ${dailyNews.size} news chargées")
                    } else {
                        dailyNews = emptyList()
                        dailyNewsError = "No AI recommendations available."
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("DailyNews", "❌ Erreur HTTP ${response.code()}: $errorBody")
                    dailyNewsError = "Failed to load AI recommendations (${response.code()})"
                }
            } catch (e: Exception) {
                Log.e("DailyNews", "💥 Exception lors du chargement des daily news: ${e.javaClass.simpleName} - ${e.message}", e)
                dailyNewsError = "Network error while loading AI recommendations."
            } finally {
                isLoadingDailyNews = false
            }
        }
    }

    // Rotation automatique des news toutes les 20 secondes
    LaunchedEffect(dailyNews.size) {
        if (dailyNews.isNotEmpty()) {
            while (true) {
                delay(20_000L)
                currentNewsIndex = (currentNewsIndex + 1) % dailyNews.size
            }
        }
    }

    // Charger les restaurants quand on clique sur l'icône restaurant
    fun loadRestaurants() {
        scope.launch {
            isLoadingRestaurants = true
            showRestaurants = true
            showRecommendedRestaurants = false // Fermer la liste recommandée si ouverte
            showRecipes = false // Fermer la liste des recettes si ouverte
            try {
                val response = RetrofitInstance.api.getRestaurants()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        restaurantsList = body
                        Log.d("Restaurants", "Loaded ${restaurantsList.size} restaurants")
                    } else {
                        restaurantsList = emptyList()
                        Log.w("Restaurants", "Response body is null")
                    }
                } else {
                    restaurantsList = emptyList()
                    Log.e("Restaurants", "Failed to load restaurants: ${response.code()} - ${response.message()}")
                }
            } catch (e: Exception) {
                restaurantsList = emptyList()
                Log.e("Restaurants", "Exception loading restaurants: ${e.javaClass.simpleName} - ${e.message ?: "Unknown error"}")
            } finally {
                isLoadingRestaurants = false
            }
        }
    }

    // Charger les restaurants recommandés (Trending) - déjà organisés par le serveur
    fun loadRecommendedRestaurants() {
        scope.launch {
            isLoadingRecommended = true
            showRecommendedRestaurants = true
            showRestaurants = false // Fermer la liste normale si ouverte
            showRecipes = false // Fermer la liste des recettes si ouverte
            recommendedRestaurantsList = emptyList() // Réinitialiser la liste

            Log.d("RecommendedRestaurants", "🔄 Début du chargement des restaurants recommandés")

            try {
                // Appeler l'API qui retourne tous les restaurants déjà organisés
                Log.d("RecommendedRestaurants", "📡 Appel API getRestaurants() (déjà triés par rating)")
                val response = RetrofitInstance.api.getRestaurants()

                Log.d("RecommendedRestaurants", "📡 Réponse reçue: code=${response.code()}, isSuccessful=${response.isSuccessful}")

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        recommendedRestaurantsList = body
                        Log.d("RecommendedRestaurants", "✅ ${recommendedRestaurantsList.size} restaurants chargés et prêts à être affichés")

                        // Log des premiers restaurants pour vérification
                        recommendedRestaurantsList.take(3).forEachIndexed { index, restaurant ->
                            Log.d("RecommendedRestaurants", "   Restaurant $index: ${restaurant.name} (rating: ${restaurant.rating})")
                        }
                    } else {
                        recommendedRestaurantsList = emptyList()
                        Log.w("RecommendedRestaurants", "⚠️ Response body is null")
                    }
                } else {
                    recommendedRestaurantsList = emptyList()
                    val errorBody = response.errorBody()?.string()
                    Log.e("RecommendedRestaurants", "❌ Erreur HTTP ${response.code()}: $errorBody")
                }
            } catch (e: Exception) {
                recommendedRestaurantsList = emptyList()
                Log.e("RecommendedRestaurants", "💥 Exception lors du chargement: ${e.javaClass.simpleName} - ${e.message}", e)
                e.printStackTrace()
            } finally {
                isLoadingRecommended = false
                Log.d("RecommendedRestaurants", "🏁 Fin du chargement. showRecommendedRestaurants=$showRecommendedRestaurants, listSize=${recommendedRestaurantsList.size}")
            }
        }
    }

    // Charger tous les plats de tous les restaurants
    fun loadAllDishes() {
        scope.launch {
            isLoadingDishes = true
            showRecipes = true
            showRestaurants = false
            showRecommendedRestaurants = false
            dishesList = emptyList()
            recipeError = null

            try {
                Log.d("Recipes", "📡 Appel API getAllDishes()")
                val response = RetrofitInstance.api.getAllDishes()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        dishesList = body
                        Log.d("Recipes", "✅ ${dishesList.size} plats chargés")
                    } else {
                        dishesList = emptyList()
                        Log.w("Recipes", "⚠️ Response body is null")
                    }
                } else {
                    dishesList = emptyList()
                    val errorBody = response.errorBody()?.string()
                    Log.e("Recipes", "❌ Erreur HTTP ${response.code()}: $errorBody")
                    recipeError = "Failed to load recipes (${response.code()})"
                }
            } catch (e: Exception) {
                dishesList = emptyList()
                Log.e("Recipes", "💥 Exception lors du chargement des plats: ${e.javaClass.simpleName} - ${e.message}", e)
                recipeError = "Network error while loading recipes"
            } finally {
                isLoadingDishes = false
            }
        }
    }

    // Charger la recette pour un plat donné (via Gemini)
    fun loadRecipeForDish(dish: AllDishesItem) {
        scope.launch {
            selectedDishForRecipe = dish
            isLoadingRecipe = true
            recipeSteps = emptyList()
            recipeError = null

            try {
                Log.d("Recipes", "📡 Appel API getDishRecipe(${dish.dishId})")
                val response = RetrofitInstance.api.getDishRecipe(dish.dishId)
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        recipeSteps = body.steps
                        Log.d("Recipes", "✅ Recette reçue avec ${recipeSteps.size} étapes")
                    } else {
                        recipeError = "Empty recipe response"
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("Recipes", "❌ Erreur HTTP ${response.code()}: $errorBody")
                    recipeError = "Failed to load recipe (${response.code()})"
                }
            } catch (e: Exception) {
                Log.e("Recipes", "💥 Exception lors du chargement de la recette: ${e.javaClass.simpleName} - ${e.message}", e)
                recipeError = "Network error while loading recipe"
            } finally {
                isLoadingRecipe = false
            }
        }
    }


    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFAFAFA))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {

            Spacer(modifier = Modifier.height(20.dp))

            // --- Title ---
            Text(
                text = "Discover",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2D3436),
                modifier = Modifier.padding(top = 10.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // --- Quiz Culinaire Section (Style Kahoot) ---
            QuizPromoCard(
                onClick = {
                    navController.navigate("quiz")
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // --- Restaurants List / Recipes / Trending ---
            if (showRestaurants) {
                // Header fixe avec titre et bouton close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Restaurants",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Color(0xFF2D3436)
                    )

                    Row {
                        // Bouton Create Restaurant
                        FilledTonalButton(
                            onClick = {
                                navController.navigate("createRestaurant")
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFFFF6B35),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Create Restaurant",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Create", fontSize = 14.sp)
                        }

                        IconButton(onClick = {
                            showRestaurants = false
                            restaurantsList = emptyList()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF636E72))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Liste scrollable qui prend toute la hauteur disponible
                Box(modifier = Modifier.weight(1f)) {
                    if (isLoadingRestaurants) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color(0xFFFF6B35))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Loading restaurants...",
                                    fontSize = 16.sp,
                                    color = Color(0xFF636E72)
                                )
                            }
                        }
                    } else if (restaurantsList.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.Restaurant,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = Color(0xFFB0BEC5)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "No restaurants found",
                                    fontSize = 18.sp,
                                    color = Color(0xFF636E72),
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Be the first to create one!",
                                    fontSize = 14.sp,
                                    color = Color(0xFFB0BEC5)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        navController.navigate("createRestaurant")
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFF6B35)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Create Restaurant")
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(restaurantsList) { restaurant ->
                                RestaurantCard(
                                    restaurant = restaurant,
                                    onClick = {
                                        navController.navigate("restaurant/${restaurant.id}")
                                    }
                                )
                            }

                            // Ajouter un bouton Create Restaurant en bas de la liste
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "Don't see your restaurant?",
                                        fontSize = 16.sp,
                                        color = Color(0xFF636E72),
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            navController.navigate("createRestaurant")
                                        },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xFFFF6B35),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Create Restaurant",
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Create Restaurant", fontSize = 16.sp)
                                    }
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                            item {
                                // Chatbot entrée rapide
                                Button(
                                    onClick = {
                                        showChatbotDialog = true
                                        if (chatbotResponse == null && !isLoadingChatbot) {
                                            callChatbot()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF00B894)
                                    )
                                ) {
                                    Icon(
                                        Icons.Default.Chat,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Ask AI Restaurant Assistant",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (showRecommendedRestaurants) {
                // Header fixe avec titre et bouton close pour Trending
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🔥 Trending Restaurants",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Color(0xFF2D3436)
                    )

                    IconButton(onClick = {
                        showRecommendedRestaurants = false
                        recommendedRestaurantsList = emptyList()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF636E72))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Liste scrollable qui prend toute la hauteur disponible
                Box(modifier = Modifier.weight(1f)) {
                    if (isLoadingRecommended) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color(0xFFFF6B35))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Loading trending restaurants...",
                                    fontSize = 16.sp,
                                    color = Color(0xFF636E72)
                                )
                            }
                        }
                    } else if (recommendedRestaurantsList.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.Whatshot,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = Color(0xFFB0BEC5)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "No trending restaurants found",
                                    fontSize = 18.sp,
                                    color = Color(0xFF636E72),
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Check back later for recommendations!",
                                    fontSize = 14.sp,
                                    color = Color(0xFFB0BEC5)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(recommendedRestaurantsList, key = { it.id }) { restaurant ->
                                RestaurantCard(
                                    restaurant = restaurant,
                                    onClick = {
                                        navController.navigate("restaurant/${restaurant.id}")
                                    },
                                    isTrending = true // Activer les effets pour Trending
                                )
                            }

                            // Ajouter un bouton Create Restaurant en bas de la liste (comme dans Restaurants)
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "Don't see your restaurant?",
                                        fontSize = 16.sp,
                                        color = Color(0xFF636E72),
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )
                                    FilledTonalButton(
                                        onClick = {
                                            navController.navigate("createRestaurant")
                                        },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xFFFF6B35),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Create Restaurant",
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Create Restaurant", fontSize = 16.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (showRecipes) {
                // --- Recipes list (all dishes) ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🍽️ Recipes",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Color(0xFF2D3436)
                    )

                    IconButton(onClick = {
                        showRecipes = false
                        dishesList = emptyList()
                        selectedDishForRecipe = null
                        recipeSteps = emptyList()
                        recipeError = null
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF636E72))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(modifier = Modifier.weight(1f)) {
                    when {
                        isLoadingDishes -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = Color(0xFF00B894))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        "Loading recipes...",
                                        fontSize = 16.sp,
                                        color = Color(0xFF636E72)
                                    )
                                }
                            }
                        }
                        dishesList.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(64.dp),
                                        tint = Color(0xFFB0BEC5)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        "No dishes found",
                                        fontSize = 18.sp,
                                        color = Color(0xFF636E72),
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (recipeError != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            recipeError ?: "",
                                            fontSize = 14.sp,
                                            color = Color(0xFFE17055)
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(dishesList, key = { it.dishId }) { dish ->
                                    RecipeDishCard(
                                        dish = dish,
                                        onClick = { loadRecipeForDish(dish) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Contenu par défaut (Quick Actions, etc.)
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    // --- Quick Actions ---
                    Text(
                        text = "Quick Actions",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color(0xFF2D3436)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val quickActions = listOf(
                        Triple("Restaurants", Icons.Default.Restaurant, Color(0xFFFF6B35)),
                        Triple("Recipes", Icons.AutoMirrored.Filled.MenuBook, Color(0xFF00B894)),
                        Triple("AI Search", Icons.Default.Chat, Color(0xFF00B894)),
                        Triple("Trending", Icons.Default.Whatshot, Color(0xFFE17055)),
                        Triple("Trends", Icons.Default.Explore, Color(0xFF6C5CE7)),
                        Triple("Favorites", Icons.Default.Favorite, Color(0xFFE84393))
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(quickActions.size) { i ->
                            val (label, icon, color) = quickActions[i]
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(70.dp)
                                        .background(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(color, color.copy(alpha = 0.8f))
                                            ),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            when (label) {
                                                "Restaurants" -> loadRestaurants()
                                                "Recipes" -> loadAllDishes()
                                                "AI Search" -> {
                                                    showChatbotDialog = true
                                                    if (chatbotResponse == null && !isLoadingChatbot) {
                                                        callChatbot()
                                                    }
                                                }
                                                "Trending" -> loadRecommendedRestaurants()
                                                "Trends" -> {
                                                    navController.navigate("culinaryTrends")
                                                }
                                                // TODO: Navigate pour les autres
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = label,
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    label,
                                    fontSize = 14.sp,
                                    color = Color(0xFF2D3436),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // --- Create Restaurant Card ---
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🚀 Start Your Restaurant",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color(0xFF2D3436)
                                )
                                Icon(
                                    Icons.Default.Restaurant,
                                    contentDescription = null,
                                    tint = Color(0xFFFF6B35)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Share your culinary passion with the world! Create your restaurant profile and start attracting customers.",
                                fontSize = 15.sp,
                                color = Color(0xFF636E72),
                                lineHeight = 22.sp
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    navController.navigate("createRestaurant")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF6B35)
                                )
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Create Restaurant",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // --- AI Recommendations ---
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🌟 AI Recommendations",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color(0xFF2D3436)
                                )
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD700)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            when {
                                isLoadingDailyNews -> {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color(0xFFFF6B35)
                                        )
                                        Text(
                                            text = "Loading AI recommendations...",
                                            fontSize = 14.sp,
                                            color = Color(0xFF636E72)
                                        )
                                    }
                                }
                                dailyNewsError != null -> {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = dailyNewsError ?: "",
                                        fontSize = 14.sp,
                                        color = Color(0xFFE17055)
                                    )
                                }
                                dailyNews.isNotEmpty() -> {
                                    val item = dailyNews.getOrNull(currentNewsIndex)
                                    if (item != null) {
                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Image de la news (si disponible)
                                        if (item.imageUrl.isNotBlank()) {
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(140.dp),
                                                shape = RoundedCornerShape(16.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = Color(0xFFFFF8E1)
                                                ),
                                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                            ) {
                                                SubcomposeAsyncImage(
                                                    model = item.imageUrl,
                                                    contentDescription = item.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop,
                                                    loading = {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(Color(0xFFFFF3E0)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(24.dp),
                                                                color = Color(0xFFFF6B35)
                                                            )
                                                        }
                                                    },
                                                    error = {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(Color(0xFFFFF3E0)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                Icons.Default.RestaurantMenu,
                                                                contentDescription = null,
                                                                tint = Color(0xFFFF6B35),
                                                                modifier = Modifier.size(32.dp)
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Text(
                                            text = item.title,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF2D3436)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = item.description,
                                            fontSize = 14.sp,
                                            color = Color(0xFF636E72),
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                                else -> {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "No AI recommendations available right now.",
                                        fontSize = 14.sp,
                                        color = Color(0xFF636E72)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // --- Trending This Week ---
                    Text(
                        text = "🔥 Trending This Week",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color(0xFF2D3436)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val trendingItems = listOf(
                        "Mediterranean Bowls",
                        "Vegan Desserts",
                        "Fusion Tacos",
                        "Artisan Coffee"
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(trendingItems) { item ->
                            Card(
                                modifier = Modifier
                                    .width(140.dp)
                                    .height(80.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF74B9FF).copy(alpha = 0.1f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = item,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF2D3436),
                                        fontSize = 14.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        // --- Recipe Dialog (Gemini-generated steps) ---
        if (selectedDishForRecipe != null) {
            Dialog(onDismissRequest = {
                selectedDishForRecipe = null
                recipeSteps = emptyList()
                recipeError = null
            }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .fillMaxHeight(0.85f),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Header avec gradient coloré
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFFF6B35),
                                            Color(0xFFFF8C5A),
                                            Color(0xFFFFA07A)
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedDishForRecipe?.name ?: "Recipe",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    Text(
                                        text = "Recipe Instructions",
                                        fontSize = 14.sp,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        selectedDishForRecipe = null
                                        recipeSteps = emptyList()
                                        recipeError = null
                                    },
                                    modifier = Modifier
                                        .background(
                                            Color.White.copy(alpha = 0.2f),
                                            shape = CircleShape
                                        )
                                        .size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        // Contenu scrollable
                        when {
                            isLoadingRecipe -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        CircularProgressIndicator(
                                            color = Color(0xFFFF6B35),
                                            modifier = Modifier.size(48.dp),
                                            strokeWidth = 4.dp
                                        )
                                        Spacer(modifier = Modifier.height(20.dp))
                                        Text(
                                            "Generating recipe with AI...",
                                            fontSize = 16.sp,
                                            color = Color(0xFF636E72),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            recipeError != null -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.Error,
                                            contentDescription = "Error",
                                            tint = Color(0xFFE17055),
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = recipeError ?: "Error while loading recipe",
                                            color = Color(0xFFE17055),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            recipeSteps.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.Info,
                                            contentDescription = "Info",
                                            tint = Color(0xFF636E72),
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = "No recipe available for this dish.",
                                            fontSize = 16.sp,
                                            color = Color(0xFF636E72),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            else -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFFFAFAFA)),
                                    contentPadding = PaddingValues(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    itemsIndexed(recipeSteps) { index, step ->
                                        RecipeStepCard(
                                            stepNumber = index + 1,
                                            stepText = step
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Chatbot Dialog ---
        if (showChatbotDialog) {
            Dialog(onDismissRequest = { showChatbotDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.85f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Header avec gradient coloré
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF00B894),
                                            Color(0xFF00D4AA),
                                            Color(0xFF00E5C4)
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Chat,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "AI Restaurant Assistant",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Find your perfect restaurant",
                                            fontSize = 13.sp,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showChatbotDialog = false },
                                    modifier = Modifier
                                        .background(
                                            Color.White.copy(alpha = 0.2f),
                                            shape = CircleShape
                                        )
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        // Contenu scrollable
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            // Message de bienvenue
                            if (chatHistory.isEmpty() && !isLoadingChatbot) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF00B894).copy(alpha = 0.1f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Lightbulb,
                                                contentDescription = null,
                                                tint = Color(0xFF00B894),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "Chat with AI to find the best restaurant for you!",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF00B894)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                            }

                            if (isLoadingChatbot) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = Color(0xFF00B894),
                                        strokeWidth = 3.dp
                                    )
                                    Text(
                                        text = "AI is thinking...",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF00B894)
                                    )
                                }
                            }

                            if (chatbotError != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFE17055).copy(alpha = 0.1f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Error,
                                            contentDescription = null,
                                            tint = Color(0xFFE17055),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = chatbotError ?: "An error occurred",
                                            fontSize = 13.sp,
                                            color = Color(0xFFE17055)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            // Zone de messages type "messenger"
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(
                                        Color(0xFFF8F9FA),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                if (chatHistory.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Chat,
                                                contentDescription = null,
                                                tint = Color(0xFF00B894).copy(alpha = 0.3f),
                                                modifier = Modifier.size(64.dp)
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                text = "Start a conversation",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF636E72)
                                            )
                                            Text(
                                                text = "Ask me anything about restaurants!",
                                                fontSize = 13.sp,
                                                color = Color(0xFFB0BEC5),
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        items(chatHistory) { msg ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp),
                                                horizontalArrangement = if (msg.fromAi) Arrangement.Start else Arrangement.End
                                            ) {
                                                // Message de l'AI (gauche) - couleur plus colorée
                                                if (msg.fromAi) {
                                                    Card(
                                                        shape = RoundedCornerShape(
                                                            topStart = 4.dp,
                                                            topEnd = 20.dp,
                                                            bottomStart = 20.dp,
                                                            bottomEnd = 20.dp
                                                        ),
                                                        colors = CardDefaults.cardColors(
                                                            containerColor = Color(0xFFE8F5E9) // Vert clair pour l'AI
                                                        ),
                                                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                                        modifier = Modifier.widthIn(max = 280.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.SmartToy,
                                                                contentDescription = null,
                                                                tint = Color(0xFF00B894),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Text(
                                                                text = msg.text,
                                                                fontSize = 14.sp,
                                                                color = Color(0xFF2D3436),
                                                                lineHeight = 20.sp
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    // Message de l'utilisateur (droite) - gradient coloré
                                                    Card(
                                                        shape = RoundedCornerShape(
                                                            topStart = 20.dp,
                                                            topEnd = 4.dp,
                                                            bottomStart = 20.dp,
                                                            bottomEnd = 20.dp
                                                        ),
                                                        colors = CardDefaults.cardColors(
                                                            containerColor = Color(0xFF00B894)
                                                        ),
                                                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                                        modifier = Modifier.widthIn(max = 280.dp)
                                                    ) {
                                                        Text(
                                                            text = msg.text,
                                                            fontSize = 14.sp,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                            lineHeight = 20.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Zone de saisie améliorée
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = chatbotUserInput,
                                    onValueChange = { chatbotUserInput = it },
                                    placeholder = {
                                        Text(
                                            "Type your message...",
                                            color = Color(0xFFB0BEC5)
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF00B894),
                                        unfocusedBorderColor = Color(0xFFE0E0E0),
                                        focusedTextColor = Color(0xFF2D3436),
                                        unfocusedTextColor = Color(0xFF2D3436)
                                    )
                                )
                                val canSend = chatbotUserInput.isNotBlank() && !isLoadingChatbot
                                FloatingActionButton(
                                    onClick = {
                                        if (canSend) {
                                            sendChatbotUserMessage()
                                        }
                                    },
                                    modifier = Modifier.size(56.dp),
                                    containerColor = if (canSend)
                                        Color(0xFF00B894)
                                    else
                                        Color(0xFF00B894).copy(alpha = 0.5f)
                                ) {
                                    if (isLoadingChatbot) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Send,
                                            contentDescription = "Send",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }

                            val recos = chatbotResponse?.recommendations
                            if (!recos.isNullOrEmpty()) {
                                Spacer(modifier = Modifier.height(20.dp))
                                Divider(
                                    color = Color(0xFFE0E0E0),
                                    thickness = 1.dp
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Restaurant,
                                        contentDescription = null,
                                        tint = Color(0xFF00B894),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = chatbotResponse?.message ?: "Here are some suggestions:",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2D3436)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                recos.take(3).forEach { reco ->
                                    ChatbotRestaurantCard(
                                        recommendation = reco,
                                        onClick = {
                                            navController.navigate("restaurant/${reco.id}")
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecipeDishCard(
    dish: AllDishesItem,
    onClick: () -> Unit
) {
    val baseImageUrl = "http://10.0.2.2:3000"
    val imageUrl = when {
        !dish.image.isNullOrBlank() && (dish.image.startsWith("http://") || dish.image.startsWith("https://")) -> dish.image
        !dish.image.isNullOrBlank() && dish.image.startsWith("/") -> "$baseImageUrl${dish.image}"
        !dish.image.isNullOrBlank() -> "$baseImageUrl/uploads/restaurants-images/dishes/${dish.image}"
        else -> null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Dish Image
            if (imageUrl != null) {
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = dish.name,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop,
                    loading = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFF0F0F0)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color(0xFF00B894)
                            )
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFF0F0F0)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Restaurant,
                                contentDescription = null,
                                tint = Color(0xFFB0BEC5),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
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
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dish.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF2D3436),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!dish.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = dish.description ?: "",
                        fontSize = 13.sp,
                        color = Color(0xFF636E72),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = dish.restaurantName,
                    fontSize = 12.sp,
                    color = Color(0xFFB0BEC5)
                )
            }
        }
    }
}

// Composable pour l'animation de feu
@Composable
fun FireAnimation(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "fire")
    val particles = remember { List(12) { index ->
        Pair(
            Random.nextFloat(), // Position X initiale (0-1)
            Random.nextFloat() * 0.8f + 0.2f // Position Y initiale (0.2-1.0)
        )
    } }

    BoxWithConstraints(modifier = modifier) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        particles.forEachIndexed { index, (startXPercent, startYPercent) ->
            val startX = startXPercent * width
            val startY = startYPercent * height

            val offsetY by infiniteTransition.animateFloat(
                initialValue = startY,
                targetValue = startY - height * 0.3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 1000 + (index * 150),
                        delayMillis = index * 80,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ),
                label = "fire_particle_$index"
            )

            val offsetX by infiniteTransition.animateFloat(
                initialValue = startX,
                targetValue = startX + (Random.nextFloat() * 30f - 15f),
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 800 + (index * 100),
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "fire_x_$index"
            )

            val scale by infiniteTransition.animateFloat(
                initialValue = 0.6f,
                targetValue = 1.4f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 500 + (index * 60),
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "fire_scale_$index"
            )

            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.9f,
                targetValue = 0.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 1000 + (index * 150),
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ),
                label = "fire_alpha_$index"
            )

            Canvas(
                modifier = Modifier
                    .size(10.dp)
                    .offset(
                        x = (offsetX - 5).dp,
                        y = (offsetY - 5).dp
                    )
                    .alpha(alpha)
                    .scale(scale)
            ) {
                val colors = listOf(
                    Color(0xFFFFD700), // Or
                    Color(0xFFFF6B35), // Orange
                    Color(0xFFFF4500), // Orange rouge
                    Color(0xFFFF0000)  // Rouge
                )
                val color = colors[index % colors.size]

                // Dessiner une particule de feu avec un effet de flamme
                drawCircle(
                    color = color,
                    radius = 5.dp.toPx(),
                    center = Offset(size.width / 2, size.height / 2)
                )
                // Cœur plus clair
                drawCircle(
                    color = color.copy(alpha = 0.6f),
                    radius = 3.dp.toPx(),
                    center = Offset(size.width / 2, size.height / 2)
                )
            }
        }
    }
}

// Composable pour l'animation de neige
@Composable
fun SnowAnimation(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "snow")
    val flakes = remember { List(15) { index ->
        Pair(
            Random.nextFloat(), // Position X initiale (0-1)
            Random.nextFloat() * 0.3f - 0.3f // Position Y initiale (commence au-dessus)
        )
    } }

    BoxWithConstraints(modifier = modifier) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        flakes.forEachIndexed { index, (startXPercent, startYPercent) ->
            val startX = startXPercent * width
            val startY = startYPercent * height

            val offsetY by infiniteTransition.animateFloat(
                initialValue = startY,
                targetValue = startY + height * 1.3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 2500 + (index * 300),
                        delayMillis = index * 150,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ),
                label = "snow_y_$index"
            )

            val offsetX by infiniteTransition.animateFloat(
                initialValue = startX,
                targetValue = startX + (Random.nextFloat() * 20f - 10f),
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 2000 + (index * 200),
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "snow_x_$index"
            )

            val rotation by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 4000 + (index * 300),
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ),
                label = "snow_rotation_$index"
            )

            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.95f,
                targetValue = 0.3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 2500 + (index * 300),
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ),
                label = "snow_alpha_$index"
            )

            val scale by infiniteTransition.animateFloat(
                initialValue = 0.8f,
                targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 2000 + (index * 200),
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "snow_scale_$index"
            )

            Canvas(
                modifier = Modifier
                    .size(8.dp)
                    .offset(
                        x = (offsetX - 4).dp,
                        y = (offsetY - 4).dp
                    )
                    .alpha(alpha)
                    .rotate(rotation)
                    .scale(scale)
            ) {
                // Dessiner un flocon de neige (étoile à 6 branches)
                val center = Offset(size.width / 2, size.height / 2)
                val radius = 3.5.dp.toPx()

                for (i in 0 until 6) {
                    val angle = (i * 60f) * (Math.PI / 180f)
                    val x1 = center.x + radius * kotlin.math.cos(angle).toFloat()
                    val y1 = center.y + radius * kotlin.math.sin(angle).toFloat()
                    val x2 = center.x + radius * 0.5f * kotlin.math.cos(angle).toFloat()
                    val y2 = center.y + radius * 0.5f * kotlin.math.sin(angle).toFloat()

                    drawLine(
                        color = Color(0xFFB3E5FC),
                        start = center,
                        end = Offset(x1, y1),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = Color(0xFFE1F5FE),
                        start = center,
                        end = Offset(x2, y2),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Point central
                drawCircle(
                    color = Color(0xFFB3E5FC),
                    radius = 1.5.dp.toPx(),
                    center = center
                )
            }
        }
    }
}

@Composable
fun RestaurantCard(
    restaurant: Restaurant,
    onClick: () -> Unit,
    isTrending: Boolean = false // Paramètre pour activer les effets Trending
) {
    // Animation pour les effets (feu/glace)
    val infiniteTransition = rememberInfiniteTransition(label = "trending_effect")

    // Animation de pulsation pour l'effet feu
    val fireScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fire_scale"
    )

    // Animation d'opacité pour l'effet feu
    val fireAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fire_alpha"
    )

    // Animation de pulsation pour l'effet glace
    val iceScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ice_scale"
    )

    // Animation d'opacité pour l'effet glace
    val iceAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ice_alpha"
    )

    // Déterminer le type d'effet basé sur le rating
    val isHot = isTrending && restaurant.rating > 4.0
    val isCold = isTrending && restaurant.rating < 3.0
    val baseImageUrl = "http://10.0.2.2:3000"

    // Construire l'URL de l'image
    val imageUrl = when {
        // Si photos existe et n'est pas vide
        !restaurant.photos.isNullOrEmpty() -> {
            val photo = restaurant.photos.first().trim()
            when {
                // URL complète déjà (http:// ou https://)
                photo.startsWith("http://") || photo.startsWith("https://") -> photo
                // Chemin absolu commençant par /uploads/
                photo.startsWith("/uploads/") -> "$baseImageUrl$photo"
                // Chemin absolu commençant par /
                photo.startsWith("/") -> "$baseImageUrl$photo"
                // Contient déjà restaurants-images (formaté par le serveur)
                photo.contains("restaurants-images") -> {
                    if (photo.startsWith("/")) {
                        "$baseImageUrl$photo"
                    } else {
                        "$baseImageUrl/$photo"
                    }
                }
                // Nom de fichier simple - essayer plusieurs chemins possibles
                else -> {
                    // Essayer d'abord le chemin standard
                    "$baseImageUrl/uploads/restaurants-images/$photo"
                }
            }
        }
        // Pas de photos
        else -> null
    }

    Log.d("RestaurantCard", "Restaurant: ${restaurant.name}")
    Log.d("RestaurantCard", "Photos raw: ${restaurant.photos}")
    Log.d("RestaurantCard", "First photo: ${restaurant.photos?.firstOrNull()}")
    Log.d("RestaurantCard", "Final image URL: $imageUrl")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(
                if (isHot) {
                    Modifier.border(
                        width = 2.dp,
                        color = Color(0xFFFF6B35).copy(alpha = fireAlpha),
                        shape = RoundedCornerShape(20.dp)
                    )
                } else if (isCold) {
                    Modifier.border(
                        width = 2.dp,
                        color = Color(0xFF74B9FF).copy(alpha = iceAlpha),
                        shape = RoundedCornerShape(20.dp)
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isHot -> Color(0xFFFFF3E0).copy(alpha = 0.3f) // Fond orange léger pour hot
                isCold -> Color(0xFFE3F2FD).copy(alpha = 0.3f) // Fond bleu léger pour cold
                else -> Color.White
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = when {
                isHot -> 6.dp // Élévation plus élevée pour hot
                isCold -> 4.dp
                else -> 4.dp
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Image principale avec animations de feu/neige
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                if (imageUrl != null) {
                    SubcomposeAsyncImage(
                        model = imageUrl,
                        contentDescription = restaurant.name,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                        contentScale = ContentScale.Crop,
                        loading = {
                            // Placeholder pendant le chargement
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFFE0E0E0)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = Color(0xFFFF6B35)
                                )
                            }
                        },
                        error = {
                            // Placeholder en cas d'erreur de chargement
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color(0xFFFF6B35), Color(0xFFFF8C42))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Restaurant,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        },
                        success = { state ->
                            SubcomposeAsyncImageContent()
                        }
                    )
                } else {
                    // Pas de photo disponible
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFFFF6B35), Color(0xFFFF8C42))
                                ),
                                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Restaurant,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }

                // Animation de feu pour les restaurants hot (au-dessus de l'image)
                if (isHot) {
                    FireAnimation(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }

                // Animation de neige pour les restaurants cold (au-dessus de l'image)
                if (isCold) {
                    SnowAnimation(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }

                // Rating badge avec effets Trending
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                when {
                                    isHot -> Color(0xFFFF6B35).copy(alpha = 0.9f)
                                    isCold -> Color(0xFF74B9FF).copy(alpha = 0.9f)
                                    else -> Color(0xFF2D3436).copy(alpha = 0.8f)
                                },
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        // Effet feu pour hot (rating > 4)
                        if (isHot) {
                            Icon(
                                Icons.Default.Whatshot,
                                contentDescription = "Hot",
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(fireScale)
                                    .alpha(fireAlpha),
                                tint = Color(0xFFFFD700)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        // Effet glace pour cold (rating < 3)
                        if (isCold) {
                            Icon(
                                Icons.Default.AcUnit,
                                contentDescription = "Cold",
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(iceScale)
                                    .alpha(iceAlpha),
                                tint = Color(0xFFB3E5FC)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = when {
                                isHot -> Color(0xFFFFD700)
                                isCold -> Color(0xFFB3E5FC)
                                else -> Color(0xFFFFC107)
                            }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "%.1f".format(restaurant.rating),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // Content
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = restaurant.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2D3436),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Color(0xFFFF6B35)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = restaurant.address,
                        fontSize = 14.sp,
                        color = Color(0xFF636E72),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (!restaurant.description.isNullOrBlank()) {
                    Text(
                        text = restaurant.description,
                        fontSize = 14.sp,
                        color = Color(0xFF636E72),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Footer with reviews count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${restaurant.reviews?.size ?: 0} reviews",
                        fontSize = 13.sp,
                        color = Color(0xFFB0BEC5),
                        fontWeight = FontWeight.Medium
                    )

                    // Action button
                    Text(
                        text = "View Details →",
                        fontSize = 14.sp,
                        color = Color(0xFFFF6B35),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun QuizPromoCard(onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "quiz_promo")

    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable { onClick() }
    ) {
        // Glow effect
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF6B35).copy(alpha = glowAlpha),
                            Color(0xFFFF6B35).copy(alpha = 0.1f),
                            Color.Transparent
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
        )

        // Main card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFFF6B35),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFF6B35),
                                Color(0xFFFF8E53),
                                Color(0xFFFFAB40)
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        // Icon and title
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.School,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Quiz Culinaire",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Testez vos connaissances\navec 10 questions quotidiennes",
                            fontSize = 16.sp,
                            color = Color.White.copy(alpha = 0.9f),
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // CTA Button
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            modifier = Modifier.shadow(8.dp, RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Commencer",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF6B35)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFFFF6B35),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Decorative shapes
                    Column(
                        modifier = Modifier.padding(start = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(60.dp)
                        ) {}
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier.size(40.dp)
                        ) {}
                    }
                }
            }
        }
    }
}

@Composable
fun ChatbotRestaurantCard(
    recommendation: RestaurantChatbotRecommendation,
    onClick: () -> Unit
) {
    var restaurantDetails by remember { mutableStateOf<RestaurantDetailsResponse?>(null) }
    var isLoadingPhoto by remember { mutableStateOf(true) }
    val baseImageUrl = "http://10.0.2.2:3000"

    // Charger les détails du restaurant pour obtenir la photo
    LaunchedEffect(recommendation.id) {
        try {
            val response = RetrofitInstance.api.getRestaurantDetails(recommendation.id)
            if (response.isSuccessful && response.body() != null) {
                restaurantDetails = response.body()
            }
        } catch (e: Exception) {
            Log.e("ChatbotRestaurantCard", "Error loading restaurant details: ${e.message}")
        } finally {
            isLoadingPhoto = false
        }
    }

    // Construire l'URL de l'image
    val imageUrl = restaurantDetails?.let { details ->
        val photos = details.photos ?: (if (details.photo != null) listOf(details.photo) else emptyList())
        val mainPhoto = photos.firstOrNull() ?: details.photo
        mainPhoto?.let { photo ->
            when {
                photo.startsWith("http://") || photo.startsWith("https://") -> photo
                photo.startsWith("/") -> "$baseImageUrl$photo"
                else -> "$baseImageUrl/uploads/restaurants-images/$photo"
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Photo du restaurant
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF0F0F0))
            ) {
                if (isLoadingPhoto) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color(0xFF00B894)
                        )
                    }
                } else if (imageUrl != null) {
                    SubcomposeAsyncImage(
                        model = imageUrl,
                        contentDescription = recommendation.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        loading = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color(0xFF00B894)
                                )
                            }
                        },
                        error = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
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
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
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
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Informations du restaurant
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = recommendation.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2D3436)
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (recommendation.matchReason.isNotBlank()) {
                    Text(
                        text = recommendation.matchReason,
                        fontSize = 13.sp,
                        color = Color(0xFF636E72),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (recommendation.menuSuggestions.isNotEmpty()) {
                    val menuPreview = recommendation.menuSuggestions.take(2).joinToString(", ") { it.name }
                    Text(
                        text = "Menu: $menuPreview",
                        fontSize = 12.sp,
                        color = Color(0xFFB0BEC5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!recommendation.estimatedCostPerPerson.isNullOrBlank()) {
                    Text(
                        text = "💰 ${recommendation.estimatedCostPerPerson}",
                        fontSize = 12.sp,
                        color = Color(0xFF00B894),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}