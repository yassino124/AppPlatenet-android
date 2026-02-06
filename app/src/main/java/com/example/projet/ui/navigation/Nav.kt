package com.example.projet.ui.navigation

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.ui.screens.*
import com.example.projet.ui.splash.Splash
import com.example.projet.ui.viewmodel.ThemeViewModel
import com.example.projet.ui.screens.MapScreen
import com.example.projet.ui.screens.orders.OrderTrackingScreen
import com.example.projet.ui.screens.payment.StripePaymentScreen
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    themeViewModel: ThemeViewModel
) {
    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {
        composable("splash") { Splash(navController) }
        composable("onboarding") { OnboardingScreen(navController) }
        composable("login") { Login(navController) }
        composable("signup") { SignUp(navController) }
        composable("forgotPassword") { ForgotPassword(navController) }
        composable("validation") { Validation(navController) }
        composable("resetPassword") { ResetPassword(navController) }
        composable("changePassword") { ChangePassword(navController) }
        composable("home") { Home(navController, themeViewModel) }
        composable("editProfile") { EditProfileScreen(navController) }
        composable("orders") {
            OrdersScreen(navController = navController)
        }

        composable(
            route = "stripe_payment/{orderId}/{clientSecret}",
            arguments = listOf(
                navArgument("orderId") { type = NavType.StringType },
                navArgument("clientSecret") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId") ?: ""
            val clientSecret = backStackEntry.arguments?.getString("clientSecret") ?: ""
            StripePaymentScreen(
                navController = navController,
                orderId = orderId,
                clientSecret = clientSecret
            )
        }

        composable("reels") {
            ReelsScreen(navController = navController)
        }

        composable(
            route = "order_tracking/{orderId}",
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            OrderTrackingScreen(
                navController = navController,
                orderId = backStackEntry.arguments?.getString("orderId") ?: ""
            )
        }

        composable("settings") {
            SettingsScreen(
                navController = navController,
                darkModeEnabled = themeViewModel.isDarkMode.value,
                onDarkModeChange = { isDarkMode ->
                    themeViewModel.toggleDarkMode(isDarkMode)
                }
            )
        }

        // ✅ CreateRestaurantScreen with real image upload
        composable("createRestaurant") {
            CreateRestaurantScreen(
                submitRestaurant = { context, name, address, description, imageUri, imageUrl, dishes ->
                    createRestaurant(context, name, address, description, imageUri, imageUrl, dishes)
                }
            )
        }

        composable("comments/{reelId}") { backStackEntry ->
            val reelId = backStackEntry.arguments?.getString("reelId") ?: ""
            CommentsScreen(
                navController = navController,
                reelId = reelId
            )
        }

        composable("restaurant/{restaurantId}") { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getString("restaurantId") ?: ""
            RestaurantScreen(
                restaurantId = restaurantId,
                onBackClick = { navController.popBackStack() },
                onMapClick = { id ->
                    Log.d("Nav", "🗺️ onMapClick appelé avec restaurantId: $id")
                    try {
                        val route = "map/$id"
                        Log.d("Nav", "📍 Navigation vers route: $route")
                        navController.navigate(route)
                        Log.d("Nav", "✅ Navigation réussie vers MapScreen")
                    } catch (e: Exception) {
                        Log.e("Nav", "❌ Erreur lors de la navigation vers MapScreen: ${e.message}", e)
                    }
                }
            )
        }

        composable("map/{restaurantId}") { backStackEntry ->
            val restaurantId = backStackEntry.arguments?.getString("restaurantId") ?: ""
            MapScreen(
                restaurantId = restaurantId,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = "creatorProfile/{userId}?username={username}&fullName={fullName}&avatar={avatar}&role={role}",
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType },
                navArgument("username") { type = NavType.StringType; defaultValue = "" },
                navArgument("fullName") { type = NavType.StringType; defaultValue = "" },
                navArgument("avatar") { type = NavType.StringType; defaultValue = "" },
                navArgument("role") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            CreatorProfileScreen(
                navController = navController,
                userId = backStackEntry.arguments?.getString("userId") ?: "",
                initialUsername = backStackEntry.arguments?.getString("username"),
                initialFullName = backStackEntry.arguments?.getString("fullName"),
                initialAvatar = backStackEntry.arguments?.getString("avatar"),
                initialRole = backStackEntry.arguments?.getString("role")
            )
        }

        composable("reel/{reelId}") { backStackEntry ->
            val reelId = backStackEntry.arguments?.getString("reelId") ?: ""
            ReelDetailScreen(
                navController = navController,
                reelId = reelId
            )
        }
    }
}

// ✅ Helper function to convert Uri to File
suspend fun uriToFile(context: Context, uri: Uri, fileName: String = "upload.jpg"): File? =
    withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val file = File(context.cacheDir, fileName)

            FileOutputStream(file).use { output ->
                inputStream.use { input ->
                    input.copyTo(output)
                }
            }

            file
        } catch (e: Exception) {
            Log.e("uriToFile", "❌ Error converting Uri to File: ${e.message}", e)
            null
        }
    }

// ✅ NOUVELLE FONCTION createRestaurant avec support complet d'upload
suspend fun createRestaurant(
    context: Context,
    name: String,
    address: String,
    description: String,
    imageUri: Uri?,
    imageUrl: String?,
    dishes: List<DishUI>
): Pair<Boolean, String> {
    return try {
        Log.d("CreateRestaurant", "🚀 Début de la création du restaurant")

        // ========== VALIDATION ==========
        if (name.isBlank()) {
            return Pair(false, "Restaurant name is required")
        }
        if (address.isBlank()) {
            return Pair(false, "Address is required")
        }
        if (imageUri == null && imageUrl.isNullOrBlank()) {
            return Pair(false, "Restaurant photo is required")
        }

        // ========== PRÉPARATION DES DONNÉES ==========
        val namePart = name.trim().toRequestBody("text/plain".toMediaType())
        val addressPart = address.trim().toRequestBody("text/plain".toMediaType())
        val descriptionPart = if (description.isNotBlank()) {
            description.trim().toRequestBody("text/plain".toMediaType())
        } else null

        // ========== PHOTO DU RESTAURANT ==========
        var photoPart: MultipartBody.Part? = null

        if (imageUri != null) {
            // 📤 Upload depuis le téléphone
            Log.d("CreateRestaurant", "📸 Upload d'image depuis Uri: $imageUri")
            val file = uriToFile(context, imageUri, "restaurant_photo_${System.currentTimeMillis()}.jpg")

            if (file != null && file.exists()) {
                val requestFile = file.asRequestBody("image/*".toMediaType())
                photoPart = MultipartBody.Part.createFormData("photo", file.name, requestFile)
                Log.d("CreateRestaurant", "✅ Photo prête pour upload: ${file.name} (${file.length()} bytes)")
            } else {
                Log.e("CreateRestaurant", "❌ Impossible de convertir Uri en fichier")
                return Pair(false, "Failed to process image file")
            }
        } else if (!imageUrl.isNullOrBlank()) {
            // 🖼️ Image prédéfinie du backend
            Log.d("CreateRestaurant", "🖼️ Utilisation d'image prédéfinie: $imageUrl")
            // On envoie juste le nom du fichier comme RequestBody
            // Le backend comprendra que c'est une image prédéfinie
            val photoName = if (imageUrl.contains("/")) {
                imageUrl.substringAfterLast("/")
            } else {
                imageUrl
            }
            // On crée un RequestBody au lieu d'un MultipartBody.Part
            val photoNamePart = photoName.toRequestBody("text/plain".toMediaType())
            photoPart = MultipartBody.Part.createFormData("photo", photoName, photoNamePart)
        }

        // ========== PRÉPARATION DU MENU ==========
        val menuJson = if (dishes.isNotEmpty()) {
            val menuList = dishes.mapNotNull { dish ->
                if (dish.name.isBlank()) return@mapNotNull null

                val dishImageValue = when {
                    !dish.imageUrl.isNullOrBlank() -> {
                        val url = dish.imageUrl!!.trim()
                        if (url.contains("/")) {
                            url.substringAfterLast("/")
                        } else {
                            url
                        }
                    }
                    dish.imageUri != null -> {
                        // TODO: Pour l'instant on ne supporte pas l'upload de plats
                        // Vous pouvez ajouter cette fonctionnalité plus tard
                        null
                    }
                    else -> null
                }

                mapOf(
                    "name" to dish.name.trim(),
                    "description" to (dish.description.trim().ifBlank { null }),
                    "price" to (dish.price.toDoubleOrNull()?.takeIf { it >= 0 }),
                    "image" to dishImageValue
                )
            }

            if (menuList.isNotEmpty()) {
                Gson().toJson(menuList).toRequestBody("application/json".toMediaType())
            } else {
                null
            }
        } else {
            null
        }

        Log.d("CreateRestaurant", "📦 Envoi de la requête au serveur...")

        // ========== APPEL API ==========
        val response = RetrofitInstance.api.createRestaurantMultipart(
            photo = photoPart,
            name = namePart,
            address = addressPart,
            description = descriptionPart,
            menu = menuJson
        )

        // ========== TRAITEMENT DE LA RÉPONSE ==========
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                Log.d("CreateRestaurant", "✅ Restaurant créé avec succès: ${body.id}")
                val dishCount = body.menu?.size ?: 0
                Pair(true, "Restaurant created successfully with $dishCount dish${if (dishCount != 1) "es" else ""}!")
            } else {
                Log.e("CreateRestaurant", "❌ Réponse vide du serveur")
                Pair(false, "Failed to create restaurant: Empty response")
            }
        } else {
            val errorBody = response.errorBody()?.string()
            Log.e("CreateRestaurant", "❌ Erreur ${response.code()}: $errorBody")

            val errorMessage = when (response.code()) {
                400 -> "Validation Error: ${errorBody ?: "Please check all fields"}"
                401 -> "You must be logged in to create a restaurant"
                413 -> "Image file is too large. Please choose a smaller image"
                500 -> "Server error. Please try again later"
                else -> "Error: ${response.code()} - ${errorBody ?: response.message()}"
            }
            Pair(false, errorMessage)
        }
    } catch (e: Exception) {
        Log.e("CreateRestaurant", "💥 Exception", e)
        Pair(false, "Network error: ${e.message}")
    }
}