package com.example.projet.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import com.example.projet.data.remote.RetrofitInstance
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import android.util.Log
import okhttp3.RequestBody
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

// 🎨 Modern Color Palette for Food Apps
private val PrimaryOrange = Color(0xFFFF9800)
private val SecondaryOrange = Color(0xFFFF8C42)
private val BackgroundLight = Color(0xFFFFFFFF)
private val CardBackground = Color(0xFFFFFFFF)
private val TextPrimary = Color(0xFF2D3436)
private val TextSecondary = Color(0xFF636E72)
private val SuccessGreen = Color(0xFF00B894)
private val ErrorRed = Color(0xFFD63031)

// 📸 Predefined Images from Backend
private const val BASE_IMAGE_URL = "http://10.0.2.2:3000/uploads/"

private val RESTAURANT_IMAGES = listOf(
    "restaurants-images/res1.jpg",
    "restaurants-images/res2.jpg",
    "restaurants-images/res3.jpg",
    "restaurants-images/res4.jpg",
    "restaurants-images/res5.jpg",
    "restaurants-images/res6.jpg"
)
private val DISH_IMAGES = listOf(
    "restaurants-images/dishes/dish1.jpg",
    "restaurants-images/dishes/dish2.jpg",
    "restaurants-images/dishes/dish3.jpg",
    "restaurants-images/dishes/dish4.jpg",
    "restaurants-images/dishes/dish5.jpg"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRestaurantScreen(
    submitRestaurant: suspend (
        context: Context,
        name: String,
        address: String,
        description: String,
        imageUri: Uri?,
        imageUrl: String?,
        dishes: List<DishUI>
    ) -> Pair<Boolean, String>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // -------------------- STATES --------------------
    var restaurantName by remember { mutableStateOf("") }
    var restaurantAddress by remember { mutableStateOf("") }
    var restaurantDescription by remember { mutableStateOf("") }
    var restaurantPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var restaurantPhotoUrl by remember { mutableStateOf<String?>(null) } // URL from backend
    var dishes by remember { mutableStateOf(listOf<DishUI>()) } // Changed to immutable list
    var isLoading by remember { mutableStateOf(false) }
    var showDishDialog by remember { mutableStateOf(false) }
    var showRestaurantImagePicker by remember { mutableStateOf(false) }

    // Validation states
    var nameError by remember { mutableStateOf(false) }
    var addressError by remember { mutableStateOf(false) }

    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        restaurantPhotoUri = uri
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Create Your Restaurant",
                        fontWeight = FontWeight.Bold,
                        color = CardBackground
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryOrange
                )
            )
        },
        containerColor = BackgroundLight
    ) { paddingValues ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {

            // Spacer top
            item { Spacer(modifier = Modifier.height(8.dp)) }

            /** ------------------ HEADER SECTION ------------------- **/
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Restaurant,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = PrimaryOrange
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Share your culinary passion",
                        fontSize = 16.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            /** ------------------ PHOTO RESTAURANT ------------------- **/
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Restaurant Photo",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { showRestaurantImagePicker = true },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = PrimaryOrange.copy(alpha = 0.1f),
                                        contentColor = PrimaryOrange
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(
                                        horizontal = 12.dp,
                                        vertical = 8.dp
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Collections,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Gallery", fontSize = 12.sp)
                                }

                                FilledTonalButton(
                                    onClick = { imagePickerLauncher.launch("image/*") },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = SecondaryOrange.copy(alpha = 0.1f),
                                        contentColor = SecondaryOrange
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(
                                        horizontal = 12.dp,
                                        vertical = 8.dp
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Upload,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Upload", fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (restaurantPhotoUri == null && restaurantPhotoUrl == null) {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                PrimaryOrange.copy(alpha = 0.1f),
                                                SecondaryOrange.copy(alpha = 0.05f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.Transparent
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (restaurantPhotoUri == null && restaurantPhotoUrl == null)
                                        PrimaryOrange.copy(alpha = 0.3f) else Color.Transparent,
                                    shape = RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                restaurantPhotoUri != null -> {
                                    AsyncImage(
                                        model = restaurantPhotoUri,
                                        contentDescription = "Restaurant Photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                restaurantPhotoUrl != null -> {
                                    AsyncImage(
                                        model = BASE_IMAGE_URL + restaurantPhotoUrl,
                                        contentDescription = "Restaurant Photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                else -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddPhotoAlternate,
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp),
                                            tint = PrimaryOrange.copy(alpha = 0.6f)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "No photo selected",
                                            color = TextSecondary,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Choose from gallery or upload",
                                            color = TextSecondary.copy(alpha = 0.7f),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }

                            // Delete button overlay
                            if (restaurantPhotoUri != null || restaurantPhotoUrl != null) {
                                IconButton(
                                    onClick = {
                                        restaurantPhotoUri = null
                                        restaurantPhotoUrl = null
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .background(ErrorRed, CircleShape)
                                        .size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            /** ------------------ RESTAURANT INFO CARD ------------------- **/
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Restaurant Details",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        // Restaurant Name
                        OutlinedTextField(
                            value = restaurantName,
                            onValueChange = {
                                restaurantName = it
                                nameError = it.isBlank()
                            },
                            label = { Text("Restaurant Name *") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Restaurant,
                                    contentDescription = null,
                                    tint = PrimaryOrange
                                )
                            },
                            isError = nameError,
                            supportingText = if (nameError) {
                                { Text("Name is required", color = ErrorRed) }
                            } else null,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryOrange,
                                unfocusedBorderColor = TextSecondary.copy(alpha = 0.3f)
                            )
                        )

                        // Address Field with Google Maps integration
                        AddressAutocompleteField(
                            value = restaurantAddress,
                            onValueChange = {
                                restaurantAddress = it
                                addressError = it.isBlank()
                            },
                            label = "Address *",
                            supportingText = if (addressError) {
                                "Address is required"
                            } else {
                                "Tap map icon to select from Google Maps"
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Description
                        OutlinedTextField(
                            value = restaurantDescription,
                            onValueChange = { restaurantDescription = it },
                            label = { Text("Description (Optional)") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = PrimaryOrange
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4,
                            maxLines = 6,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryOrange,
                                unfocusedBorderColor = TextSecondary.copy(alpha = 0.3f)
                            ),
                            placeholder = {
                                Text(
                                    "Tell us about your restaurant...",
                                    color = TextSecondary.copy(alpha = 0.5f)
                                )
                            }
                        )
                    }
                }
            }

            /** ------------------ MENU SECTION ------------------- **/
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Menu",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${dishes.size} dish${if (dishes.size != 1) "es" else ""}",
                                    fontSize = 14.sp,
                                    color = TextSecondary
                                )
                            }

                            FilledTonalButton(
                                onClick = { showDishDialog = true },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = PrimaryOrange.copy(alpha = 0.1f),
                                    contentColor = PrimaryOrange
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Dish")
                            }
                        }
                    }
                }
            }

            /** ------------------ DISHES LIST ------------------- **/
            items(dishes) { dish ->
                ModernDishItem(
                    dish = dish,
                    onDelete = {
                        dishes = dishes - dish
                    },
                    onEdit = {
                        // TODO: Edit dish functionality
                    }
                )
            }

            /** ------------------ SUBMIT BUTTON ------------------- **/
            item {
                Button(
                    onClick = {
                        // Validation
                        nameError = restaurantName.isBlank()
                        addressError = restaurantAddress.isBlank()

                        if (!nameError && !addressError) {
                            scope.launch {
                                isLoading = true
                                val (success, message) = submitRestaurant(
                                    context,
                                    restaurantName,
                                    restaurantAddress,
                                    restaurantDescription,
                                    restaurantPhotoUri,
                                    restaurantPhotoUrl,
                                    dishes
                                )
                                isLoading = false

                                if (success) {
                                    Toast.makeText(
                                        context,
                                        "✅ Restaurant created successfully!",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    // Reset form
                                    restaurantName = ""
                                    restaurantAddress = ""
                                    restaurantDescription = ""
                                    restaurantPhotoUri = null
                                    restaurantPhotoUrl = null
                                    dishes = listOf()
                                } else {
                                    Toast.makeText(context, "❌ $message", Toast.LENGTH_LONG).show()
                                }
                            }
                        } else {
                            Toast.makeText(
                                context,
                                "Please fill in all required fields",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryOrange,
                        contentColor = Color.White
                    ),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Create Restaurant",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Bottom spacer
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        // Restaurant Image Picker Dialog
        if (showRestaurantImagePicker) {
            RestaurantImagePickerDialog(  // ← Changer ici
                title = "Choose Restaurant Photo",
                images = RESTAURANT_IMAGES,
                selectedImage = restaurantPhotoUrl,
                onImageSelected = { imageName: String ->
                    restaurantPhotoUrl = imageName
                    restaurantPhotoUri = null
                },
                onDismiss = { showRestaurantImagePicker = false }
            )
        }

        // Add Dish Dialog
        if (showDishDialog) {
            AddDishDialog(
                onDismiss = { showDishDialog = false },
                onAdd = { dish ->
                    dishes = dishes + dish
                    showDishDialog = false
                }
            )
        }
    }
}

/** ------------------ DISH UI MODEL ------------------ **/
data class DishUI(
    var name: String,
    var description: String,
    var price: String,
    var imageUri: Uri? = null,
    var imageUrl: String? = null
)

/** ------------------ MODERN DISH ITEM ------------------ **/
@Composable
fun ModernDishItem(
    dish: DishUI,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Dish Image
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                PrimaryOrange.copy(alpha = 0.2f),
                                SecondaryOrange.copy(alpha = 0.1f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    dish.imageUri != null -> {
                        AsyncImage(
                            model = dish.imageUri,
                            contentDescription = dish.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    dish.imageUrl != null -> {
                        AsyncImage(
                            model = BASE_IMAGE_URL + dish.imageUrl,
                            contentDescription = dish.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    else -> {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = PrimaryOrange.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // Dish Info
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dish.name.ifBlank { "Unnamed Dish" },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1
                )

                if (dish.description.isNotBlank()) {
                    Text(
                        text = dish.description,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }

                if (dish.price.isNotBlank()) {
                    Text(
                        text = "${dish.price} TND",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryOrange
                    )
                }
            }

            // Delete Button
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .background(ErrorRed.copy(alpha = 0.1f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = ErrorRed,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** ------------------ ADD DISH DIALOG ------------------ **/
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDishDialog(
    onDismiss: () -> Unit,
    onAdd: (DishUI) -> Unit
) {
    var dishName by remember { mutableStateOf("") }
    var dishDescription by remember { mutableStateOf("") }
    var dishPrice by remember { mutableStateOf("") }
    var dishImageUri by remember { mutableStateOf<Uri?>(null) }
    var dishImageUrl by remember { mutableStateOf<String?>(null) }
    var showDishImagePicker by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf(false) }

    // States for AI suggestions
    var dishNameSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var isSuggesting by remember { mutableStateOf(false) }
    var showSuggestions by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        dishImageUri = uri
        dishImageUrl = null
        // Reset suggestions when image changes
        dishNameSuggestions = emptyList()
        showSuggestions = false
    }

    // Function to convert Uri to File
    suspend fun uriToFile(uri: Uri): File? = withContext(Dispatchers.IO) {
        try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val file = File.createTempFile("dish_image_", ".jpg", context.cacheDir)

            inputStream?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }

            file
        } catch (e: Exception) {
            Log.e("AddDishDialog", "Error converting Uri to File: ${e.message}", e)
            null
        }
    }

    // Function to get suggestions from API
    fun fetchSuggestions() {
        // Only fetch if image is selected
        if (dishImageUri == null && dishImageUrl == null) {
            dishNameSuggestions = emptyList()
            showSuggestions = false
            return
        }

        scope.launch {
            try {
                isSuggesting = true
                dishNameSuggestions = emptyList()

                val imagePart: MultipartBody.Part? = if (dishImageUri != null) {
                    val file = uriToFile(dishImageUri!!)
                    if (file != null && file.exists()) {
                        val requestFile = file.asRequestBody("image/*".toMediaType())
                        MultipartBody.Part.createFormData("image", file.name, requestFile)
                    } else {
                        null
                    }
                } else {
                    null
                }

                val imageUrlBody: RequestBody? = if (dishImageUrl != null) {
                    val fullUrl = if (dishImageUrl!!.startsWith("http://") || dishImageUrl!!.startsWith("https://")) {
                        dishImageUrl!!
                    } else {
                        BASE_IMAGE_URL + dishImageUrl!!
                    }
                    fullUrl.toRequestBody("text/plain".toMediaType())
                } else {
                    null
                }

                if (imagePart == null && imageUrlBody == null) {
                    isSuggesting = false
                    return@launch
                }

                val response = RetrofitInstance.api.suggestDishName(
                    image = imagePart,
                    imageUrl = imageUrlBody
                )

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.suggestions.isNotEmpty()) {
                        dishNameSuggestions = body.suggestions
                        showSuggestions = true
                        Log.d("AddDishDialog", "✅ Suggestions reçues: ${body.suggestions.size}")
                    } else {
                        dishNameSuggestions = emptyList()
                        showSuggestions = false
                    }
                } else {
                    Log.e("AddDishDialog", "❌ Erreur API: ${response.code()}")
                    dishNameSuggestions = emptyList()
                    showSuggestions = false
                }
            } catch (e: Exception) {
                Log.e("AddDishDialog", "💥 Exception lors de la récupération des suggestions: ${e.message}", e)
                dishNameSuggestions = emptyList()
                showSuggestions = false
            } finally {
                isSuggesting = false
            }
        }
    }

    // Fetch suggestions when user starts typing AFTER image is selected
    LaunchedEffect(dishName, dishImageUri, dishImageUrl) {
        // Only fetch if image is selected FIRST, then user types
        val hasImage = dishImageUri != null || dishImageUrl != null
        if (hasImage && dishName.isNotEmpty()) {
            // Debounce: wait 500ms after user stops typing
            delay(500)
            if (dishName.isNotEmpty() && (dishImageUri != null || dishImageUrl != null)) {
                fetchSuggestions()
            }
        } else {
            dishNameSuggestions = emptyList()
            showSuggestions = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = CardBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add New Dish",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                Divider(color = TextSecondary.copy(alpha = 0.1f))

                // Image Picker with buttons
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showDishImagePicker = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = PrimaryOrange.copy(alpha = 0.1f),
                                contentColor = PrimaryOrange
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Collections,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gallery", fontSize = 13.sp)
                        }

                        FilledTonalButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SecondaryOrange.copy(alpha = 0.1f),
                                contentColor = SecondaryOrange
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Upload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload", fontSize = 13.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (dishImageUri == null && dishImageUrl == null) {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            PrimaryOrange.copy(alpha = 0.1f),
                                            SecondaryOrange.copy(alpha = 0.05f)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Transparent
                                        )
                                    )
                                }
                            )
                            .border(
                                width = 2.dp,
                                color = if (dishImageUri == null && dishImageUrl == null)
                                    PrimaryOrange.copy(alpha = 0.3f) else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            dishImageUri != null -> {
                                AsyncImage(
                                    model = dishImageUri,
                                    contentDescription = "Dish Photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            dishImageUrl != null -> {
                                AsyncImage(
                                    model = BASE_IMAGE_URL + dishImageUrl,
                                    contentDescription = "Dish Photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            else -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = PrimaryOrange.copy(alpha = 0.6f)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "No photo selected",
                                        color = TextSecondary,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        // Delete button
                        if (dishImageUri != null || dishImageUrl != null) {
                            IconButton(
                                onClick = {
                                    dishImageUri = null
                                    dishImageUrl = null
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .background(ErrorRed, CircleShape)
                                    .size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Dish Name with suggestions
                Column {
                    OutlinedTextField(
                        value = dishName,
                        onValueChange = {
                            dishName = it
                            nameError = it.isBlank()
                            showSuggestions = false // Hide suggestions when user types
                        },
                        label = { Text("Dish Name *") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Restaurant,
                                contentDescription = null,
                                tint = PrimaryOrange
                            )
                        },
                        trailingIcon = {
                            if (isSuggesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = PrimaryOrange
                                )
                            }
                        },
                        isError = nameError,
                        supportingText = when {
                            nameError -> {
                                { Text("Name is required", color = ErrorRed, fontSize = 12.sp) }
                            }
                            dishImageUri == null && dishImageUrl == null && dishName.isNotEmpty() -> {
                                { Text("💡 Select a photo first to get AI suggestions", color = TextSecondary, fontSize = 11.sp) }
                            }
                            isSuggesting -> {
                                { Text("🤖 AI is analyzing the image...", color = PrimaryOrange, fontSize = 11.sp) }
                            }
                            else -> null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryOrange,
                            unfocusedBorderColor = TextSecondary.copy(alpha = 0.3f)
                        )
                    )

                    // Suggestions dropdown
                    if (showSuggestions && dishNameSuggestions.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = CardBackground
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Text(
                                    text = "AI Suggestions:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                dishNameSuggestions.forEach { suggestion ->
                                    Text(
                                        text = suggestion,
                                        fontSize = 14.sp,
                                        color = TextPrimary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                dishName = suggestion
                                                showSuggestions = false
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .background(
                                                if (dishName == suggestion)
                                                    PrimaryOrange.copy(alpha = 0.1f)
                                                else
                                                    Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                    if (suggestion != dishNameSuggestions.last()) {
                                        Divider(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            color = TextSecondary.copy(alpha = 0.1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Description
                OutlinedTextField(
                    value = dishDescription,
                    onValueChange = { dishDescription = it },
                    label = { Text("Description (Optional)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = PrimaryOrange
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryOrange,
                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.3f)
                    )
                )

                // Price
                OutlinedTextField(
                    value = dishPrice,
                    onValueChange = {
                        if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                            dishPrice = it
                        }
                    },
                    label = { Text("Price (TND)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AttachMoney,
                            contentDescription = null,
                            tint = PrimaryOrange
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryOrange,
                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.3f)
                    ),
                    placeholder = { Text("0.00", color = TextSecondary.copy(alpha = 0.5f)) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Add Button
                Button(
                    onClick = {
                        nameError = dishName.isBlank()
                        if (!nameError) {
                            onAdd(
                                DishUI(
                                    name = dishName,
                                    description = dishDescription,
                                    price = dishPrice,
                                    imageUri = dishImageUri,
                                    imageUrl = dishImageUrl
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryOrange,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add Dish",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Dish Image Picker Dialog
    if (showDishImagePicker) {
        ImagePickerDialog(
            title = "Choose Dish Photo",
            images = DISH_IMAGES,
            selectedImage = dishImageUrl,
            onImageSelected = { imageName: String ->
                dishImageUrl = imageName
                dishImageUri = null
            },
            onDismiss = { showDishImagePicker = false }
        )
    }
}

@Composable
fun AddressAutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    supportingText: String? = null,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = PrimaryOrange
            )
        },
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PrimaryOrange,
            unfocusedBorderColor = TextSecondary.copy(alpha = 0.3f)
        ),
        supportingText = supportingText?.let {
            { Text(it, color = TextSecondary, fontSize = 12.sp) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantImagePickerDialog(
    title: String,
    images: List<String>,
    selectedImage: String?,
    onImageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = CardBackground
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(images) { imageUrl ->
                        ImagePickerItem(
                            imageUrl = imageUrl,
                            isSelected = selectedImage == imageUrl,
                            onSelected = { onImageSelected(imageUrl) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun ImagePickerItem(
    imageUrl: String,
    isSelected: Boolean,
    onSelected: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelected)
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) PrimaryOrange else TextSecondary.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = BASE_IMAGE_URL + imageUrl,
                contentDescription = "Image option",
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = imageUrl.substringAfterLast("/"),
                fontSize = 14.sp,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = SuccessGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}