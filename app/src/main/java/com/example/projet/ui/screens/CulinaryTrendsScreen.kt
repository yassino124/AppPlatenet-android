package com.example.projet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.projet.data.model.CulinaryTrendsResponse
import com.example.projet.data.remote.RetrofitInstance
import kotlinx.coroutines.launch
import kotlin.collections.isNotEmpty
import kotlin.jvm.javaClass
import kotlin.text.isBlank
import kotlin.text.isNotBlank
import kotlin.text.isNullOrBlank
import kotlin.text.lowercase
import kotlin.text.trim

@Composable
fun CulinaryTrendsScreen(navController: NavController) {
    var cityInput by remember { mutableStateOf("") }
    var culinaryTrendsData by remember { mutableStateOf<CulinaryTrendsResponse?>(null) }
    var isLoadingTrends by remember { mutableStateOf(false) }
    var trendsError by remember { mutableStateOf<String?>(null) }
    
    val scope = rememberCoroutineScope()

    // Charger les tendances culinaires pour une ville
    fun loadCulinaryTrends(city: String) {
        if (city.isBlank()) {
            trendsError = "Veuillez entrer le nom d'une ville"
            return
        }
        
        scope.launch {
            isLoadingTrends = true
            trendsError = null

            try {
                Log.d("CulinaryTrends", "📡 Appel API getCulinaryTrendsByCity($city)")
                val response = RetrofitInstance.api.getCulinaryTrendsByCity(city.trim())
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        culinaryTrendsData = body
                        Log.d("CulinaryTrends", "✅ Tendances chargées pour ${body.city}")
                    } else {
                        trendsError = "Aucune donnée reçue"
                        culinaryTrendsData = null
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("CulinaryTrends", "❌ Erreur HTTP ${response.code()}: $errorBody")
                    trendsError = "Erreur lors du chargement (${response.code()})"
                    culinaryTrendsData = null
                }
            } catch (e: Exception) {
                Log.e("CulinaryTrends", "💥 Exception lors du chargement: ${e.javaClass.simpleName} - ${e.message}", e)
                trendsError = "Erreur réseau lors du chargement des tendances"
                culinaryTrendsData = null
            } finally {
                isLoadingTrends = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFAFA))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Header avec titre et bouton retour
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = { navController.popBackStack() },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Retour",
                            tint = Color(0xFF2D3436)
                        )
                    }
                    Text(
                        text = "🌍 Tendances Culinaires",
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Color(0xFF2D3436)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Zone de saisie pour la ville
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Entrez le nom d'une ville",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2D3436),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text("Nom de la ville (ex: Tunis, Paris)") },
                        placeholder = { Text("Ex: Tunis") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF6C5CE7),
                            unfocusedBorderColor = Color(0xFFB0BEC5)
                        ),
                        singleLine = true,
                        enabled = !isLoadingTrends
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { loadCulinaryTrends(cityInput) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF6C5CE7)
                        ),
                        enabled = !isLoadingTrends && cityInput.isNotBlank()
                    ) {
                        if (isLoadingTrends) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Chargement...", color = Color.White)
                        } else {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Rechercher les tendances", color = Color.White)
                        }
                    }

                    if (trendsError != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = trendsError ?: "",
                            color = Color(0xFFE17055),
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Affichage des résultats
// Affichage des résultats
            Box(modifier = Modifier.weight(1f)) {
                when {
                    isLoadingTrends -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color(0xFF6C5CE7))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Analyse des tendances culinaires...",
                                    fontSize = 16.sp,
                                    color = Color(0xFF636E72)
                                )
                            }
                        }
                    }

                    culinaryTrendsData != null -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val data = culinaryTrendsData!!

                            // Image de la ville
                            if (!data.cityImageUrl.isNullOrBlank()) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                            16.dp
                                        ),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                    ) {
                                        SubcomposeAsyncImage(
                                            model = data.cityImageUrl,
                                            contentDescription = "Image de ${data.city}",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(200.dp),
                                            contentScale = ContentScale.Crop,
                                            loading = {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    CircularProgressIndicator(
                                                        color = Color(
                                                            0xFF6C5CE7
                                                        )
                                                    )
                                                }
                                            },
                                            error = {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Color(0xFFE0E0E0)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Default.LocationCity,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(48.dp),
                                                        tint = Color(0xFFB0BEC5)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // Résumé général avec dégradé coloré
                            if (data.summary.isNotBlank()) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                            16.dp
                                        ),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    brush = Brush.linearGradient(
                                                        colors = listOf(
                                                            Color(0xFF6C5CE7),
                                                            Color(0xFFA29BFE),
                                                            Color(0xFF74B9FF)
                                                        )
                                                    )
                                                )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(20.dp)
                                            ) {
                                                Text(
                                                    text = "📋 Résumé",
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(bottom = 12.dp)
                                                )
                                                Text(
                                                    text = data.summary,
                                                    fontSize = 15.sp,
                                                    color = Color.White,
                                                    lineHeight = 22.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Tendances principales
                            if (data.trends.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "🔥 Tendances Principales",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2D3436),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                                itemsIndexed(data.trends) { index, trend ->
                                    // Couleurs alternées pour chaque carte de tendance
                                    val trendColors = listOf(
                                        Pair(Color(0xFFFF6B35), Color(0xFFFF8E53)), // Orange
                                        Pair(
                                            Color(0xFF00B894),
                                            Color(0xFF00D2D3)
                                        ), // Vert/Turquoise
                                        Pair(Color(0xFF0984E3), Color(0xFF74B9FF)), // Bleu
                                        Pair(Color(0xFFE84393), Color(0xFFFF6B9D)), // Rose
                                        Pair(Color(0xFFFDCB6E), Color(0xFFFFE66D)), // Jaune
                                        Pair(Color(0xFF6C5CE7), Color(0xFFA29BFE)), // Violet
                                        Pair(Color(0xFF00B894), Color(0xFF55EFC4))  // Vert clair
                                    )
                                    val (primaryColor, secondaryColor) = trendColors[index % trendColors.size]

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                            16.dp
                                        ),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    brush = Brush.verticalGradient(
                                                        colors = listOf(
                                                            primaryColor.copy(alpha = 0.15f),
                                                            secondaryColor.copy(alpha = 0.08f)
                                                        )
                                                    )
                                                )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Text(
                                                        text = trend.title,
                                                        fontSize = 17.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = primaryColor,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    // Badge de popularité
                                                    Surface(
                                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                                            8.dp
                                                        ),
                                                        color = when (trend.popularity.lowercase()) {
                                                            "high" -> Color(0xFF00B894).copy(alpha = 0.2f)
                                                            "medium" -> Color(0xFFFFC312).copy(alpha = 0.2f)
                                                            else -> Color(0xFF6C5CE7).copy(alpha = 0.2f)
                                                        }
                                                    ) {
                                                        Text(
                                                            text = when (trend.popularity.lowercase()) {
                                                                "high" -> "🔥 Très populaire"
                                                                "medium" -> "📈 En croissance"
                                                                else -> "✨ Émergent"
                                                            },
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = when (trend.popularity.lowercase()) {
                                                                "high" -> Color(0xFF00B894)
                                                                "medium" -> Color(0xFFF39C12)
                                                                else -> Color(0xFF6C5CE7)
                                                            },
                                                            modifier = Modifier.padding(
                                                                horizontal = 8.dp,
                                                                vertical = 4.dp
                                                            )
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = trend.description,
                                                    fontSize = 14.sp,
                                                    color = Color(0xFF2D3436),
                                                    lineHeight = 20.sp
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                // Catégorie avec couleur
                                                Surface(
                                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                                        6.dp
                                                    ),
                                                    color = primaryColor.copy(alpha = 0.2f)
                                                ) {
                                                    Text(
                                                        text = trend.category,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = primaryColor,
                                                        modifier = Modifier.padding(
                                                            horizontal = 8.dp,
                                                            vertical = 4.dp
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Plats populaires
                            if (data.popularDishes.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "🍽️ Plats Populaires",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2D3436),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                                itemsIndexed(data.popularDishes) { index, dish ->
                                    // Couleurs alternées pour les plats populaires
                                    val dishColors = listOf(
                                        Pair(Color(0xFFFF6B35), Color(0xFFFF8E53)), // Orange
                                        Pair(Color(0xFF00B894), Color(0xFF55EFC4)), // Vert
                                        Pair(Color(0xFFE84393), Color(0xFFFF6B9D)), // Rose
                                        Pair(Color(0xFF0984E3), Color(0xFF74B9FF))  // Bleu
                                    )
                                    val (primaryColor, secondaryColor) = dishColors[index % dishColors.size]

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                            16.dp
                                        ),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    brush = Brush.horizontalGradient(
                                                        colors = listOf(
                                                            primaryColor.copy(alpha = 0.2f),
                                                            secondaryColor.copy(alpha = 0.1f)
                                                        )
                                                    )
                                                )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(bottom = 8.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.RestaurantMenu,
                                                        contentDescription = null,
                                                        tint = primaryColor,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = dish.name,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = primaryColor
                                                    )
                                                }
                                                Text(
                                                    text = dish.description,
                                                    fontSize = 14.sp,
                                                    color = Color(0xFF2D3436),
                                                    lineHeight = 20.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Types de restaurants
                            if (data.restaurantTypes.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "🏪 Types de Restaurants",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2D3436),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                                itemsIndexed(data.restaurantTypes) { index, type ->
                                    // Couleurs alternées pour les types de restaurants
                                    val restaurantColors = listOf(
                                        Pair(Color(0xFF6C5CE7), Color(0xFFA29BFE)), // Violet
                                        Pair(Color(0xFF00B894), Color(0xFF00D2D3)), // Turquoise
                                        Pair(Color(0xFFFF6B35), Color(0xFFFF8E53)), // Orange
                                        Pair(Color(0xFFE84393), Color(0xFFFF6B9D)), // Rose
                                        Pair(Color(0xFF0984E3), Color(0xFF74B9FF))  // Bleu
                                    )
                                    val (primaryColor, secondaryColor) = restaurantColors[index % restaurantColors.size]

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                            16.dp
                                        ),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    brush = Brush.linearGradient(
                                                        colors = listOf(
                                                            primaryColor.copy(alpha = 0.15f),
                                                            secondaryColor.copy(alpha = 0.08f)
                                                        )
                                                    )
                                                )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = primaryColor.copy(alpha = 0.2f),
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.fillMaxSize()
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Restaurant,
                                                            contentDescription = null,
                                                            tint = primaryColor,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = type.description,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color(0xFF2D3436),
                                                    lineHeight = 20.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Espace en bas
                            item {
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocationCity,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = Color(0xFFB0BEC5)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Découvrez les tendances culinaires",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF2D3436),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Entrez le nom d'une ville ci-dessus pour voir les tendances culinaires actuelles",
                                    fontSize = 14.sp,
                                    color = Color(0xFFB0BEC5),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

