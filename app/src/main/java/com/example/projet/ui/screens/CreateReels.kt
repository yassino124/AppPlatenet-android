// file: app/src/main/java/com/example/projet/ui/screens/CreateReels.kt
package com.example.projet.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.projet.ui.viewmodels.ReelViewModel
import com.example.projet.ui.viewmodels.ReelViewModelFactory
import kotlinx.coroutines.launch

data class CategoryGroup(
    val name: String,
    val categories: List<String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReels(navController: NavController) {
    val context = LocalContext.current
    val viewModel: ReelViewModel = viewModel(factory = ReelViewModelFactory(context))
    val coroutineScope = rememberCoroutineScope()

    // États du formulaire
    var caption by remember { mutableStateOf("") }
    var hashtag by remember { mutableStateOf("") }
    var hashtagsList by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedCategories by remember { mutableStateOf<Set<String>>(emptySet()) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var videoFileName by remember { mutableStateOf<String?>(null) }

    // États UI
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var showSuccessSnackbar by remember { mutableStateOf(false) }

    // États pour l'IA
    val isGeneratingCaption by viewModel.isGeneratingCaption.collectAsState()
    val aiCaption by viewModel.aiCaption.collectAsState()
    val aiHashtags by viewModel.aiHashtags.collectAsState()
    val aiCategories by viewModel.aiCategories.collectAsState()
    val captionError by viewModel.captionError.collectAsState()

    var showAISuggestions by remember { mutableStateOf(false) }
    var autoGenerateEnabled by remember { mutableStateOf(true) }

    // Observer les états du ViewModel
    val createReelLoading by viewModel.createReelLoading.collectAsState()
    val createReelError by viewModel.createReelError.collectAsState()
    val createReelSuccess by viewModel.createReelSuccess.collectAsState()

    // Catégories disponibles
    val categoryGroups = listOf(
        CategoryGroup("Tunisienne", listOf("tunisian")),
        CategoryGroup("Internationale", listOf("italian", "asian", "mexican", "french")),
        CategoryGroup("Repas", listOf("dinner", "lunch", "brunch", "breakfast")),
        CategoryGroup("Desserts", listOf("desserts", "pastries", "bakery")),
        CategoryGroup("Healthy", listOf("healthy", "vegetarian", "vegan", "organic")),
        CategoryGroup("Types", listOf("home_cooking", "street_food", "fast_food")),
        CategoryGroup("Plats", listOf("pizza", "pasta", "burgers", "salads", "soups"))
    )

    // Couleurs modernes
    val primaryColor = Color(0xFFFF6B35)
    val secondaryColor = Color(0xFF4ECDC4)
    val backgroundColor = Color(0xFFF8F9FA)
    val cardColor = Color.White
    val textPrimary = Color(0xFF2D3436)
    val textSecondary = Color(0xFF636E72)
    val successColor = Color(0xFF00B894)
    val errorColor = Color(0xFFD63031)
    val warningColor = Color(0xFFFDCB6E)
    val gradientStart = Color(0xFFFF9068)
    val gradientEnd = Color(0xFFFF6B35)

    // Fonction pour obtenir le nom du fichier
    fun getVideoFileName(uri: Uri): String {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.MediaStore.Video.Media.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex != -1) {
                    cursor.getString(nameIndex) ?: "Video"
                } else "Video"
            } ?: "Video"
        } catch (e: Exception) {
            "Video"
        }
    }

    // Video Picker
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            videoUri = uri
            videoFileName = getVideoFileName(uri)

            // Générer automatiquement la caption si activé
            if (autoGenerateEnabled) {
                viewModel.generateAICaption(uri)
                showAISuggestions = true
            }
        }
    }

    // Observer les suggestions IA pour les appliquer automatiquement
    LaunchedEffect(aiCaption) {
        if (aiCaption.isNotBlank() && caption.isEmpty()) {
            caption = aiCaption
        }
    }

    LaunchedEffect(aiHashtags) {
        if (aiHashtags.isNotEmpty() && hashtagsList.isEmpty()) {
            hashtagsList = aiHashtags.take(6) // Limiter à 6 hashtags
        }
    }

    LaunchedEffect(aiCategories) {
        if (aiCategories.isNotEmpty() && selectedCategories.isEmpty()) {
            selectedCategories = aiCategories.toSet()
        }
    }

    // Observer les erreurs de caption IA
    LaunchedEffect(captionError) {
        captionError?.let { error ->
            println("❌ Erreur IA: $error")
        }
    }

    // Fonction pour appliquer manuellement les suggestions IA
    fun applyAISuggestions() {
        if (aiCaption.isNotBlank()) {
            caption = aiCaption
        }
        if (aiHashtags.isNotEmpty()) {
            hashtagsList = aiHashtags.take(6)
        }
        if (aiCategories.isNotEmpty()) {
            selectedCategories = aiCategories.toSet()
        }
        showAISuggestions = false
    }

    // Fonction de publication
    fun publishReel() {
        // Validation
        when {
            videoUri == null -> {
                errorMessage = "❌ Veuillez sélectionner une vidéo"
                showError = true
                return
            }
            caption.isBlank() -> {
                errorMessage = "❌ Veuillez ajouter une description"
                showError = true
                return
            }
            caption.length > 500 -> {
                errorMessage = "❌ La description ne peut pas dépasser 500 caractères"
                showError = true
                return
            }
            selectedCategories.isEmpty() -> {
                errorMessage = "❌ Veuillez sélectionner au moins une catégorie"
                showError = true
                return
            }
        }

        // Créer le reel
        coroutineScope.launch {
            viewModel.createReel(
                videoUri = videoUri!!,
                caption = caption,
                hashtags = hashtagsList,
                categories = selectedCategories.toList()
            )
        }
    }

    // Gestion des erreurs
    LaunchedEffect(createReelError) {
        createReelError?.let { error ->
            println("❌ ERREUR: $error")
            errorMessage = "❌ $error"
            showError = true
        }
    }

    // Gestion du succès
    LaunchedEffect(createReelSuccess) {
        if (createReelSuccess) {
            println("✅ SUCCÈS - Reel créé avec succès!")

            // Afficher le snackbar de succès
            showSuccessSnackbar = true

            // Attendre juste le temps de voir le message
            kotlinx.coroutines.delay(1500)

            // Réinitialiser le formulaire
            caption = ""
            hashtag = ""
            hashtagsList = emptyList()
            selectedCategories = emptySet()
            videoUri = null
            videoFileName = null
            viewModel.clearAISuggestions()
            showAISuggestions = false

            // Retour IMMÉDIAT à l'écran précédent
            viewModel.clearCreateReelState()
            navController.popBackStack()
        }
    }

    // Alert Dialog pour les erreurs
    if (showError) {
        AlertDialog(
            onDismissRequest = {
                showError = false
                viewModel.clearCreateReelState()
            },
            title = {
                Text(
                    "Erreur",
                    fontWeight = FontWeight.Bold,
                    color = errorColor
                )
            },
            text = {
                Text(
                    errorMessage,
                    color = textPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showError = false
                        viewModel.clearCreateReelState()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("OK", color = Color.White)
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = cardColor
        )
    }

    // Interface
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Créer un Reel",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { navController.popBackStack() },
                        modifier = Modifier
                            .background(
                                color = backgroundColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(4.dp)
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            "Back",
                            tint = textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = textPrimary
                ),
                modifier = Modifier
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                    )
            )
        },
        snackbarHost = {
            if (showSuccessSnackbar) {
                Snackbar(
                    modifier = Modifier
                        .padding(16.dp)
                        .shadow(8.dp, RoundedCornerShape(12.dp)),
                    containerColor = successColor,
                    shape = RoundedCornerShape(12.dp),
                    action = {
                        IconButton(
                            onClick = { showSuccessSnackbar = false }
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Fermer",
                                tint = Color.White
                            )
                        }
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Succès",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Reel publié avec succès !",
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        containerColor = backgroundColor
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .background(backgroundColor)
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Section Vidéo
            Card(
                shape = RoundedCornerShape(25.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (videoUri != null) Color(0xFFE8F5E9) else cardColor
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (videoUri != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(gradientStart, gradientEnd)
                                        ),
                                        shape = RoundedCornerShape(20.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                videoFileName ?: "Video",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = textPrimary
                            )
                            Text(
                                "Cliquez pour changer",
                                color = textSecondary,
                                fontSize = 14.sp
                            )

                            // Indicateur de génération IA
                            if (isGeneratingCaption) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color(0xFFE3F2FD)
                                    ),
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = secondaryColor
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Génération IA en cours...",
                                            fontSize = 12.sp,
                                            color = secondaryColor,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(100.dp)
                                    .background(
                                        color = backgroundColor,
                                        shape = RoundedCornerShape(25.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Ajouter votre vidéo",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Cliquez pour sélectionner depuis la galerie",
                                color = textSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // Section IA - Suggestions automatiques
            if (showAISuggestions) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            captionError != null -> Color(0xFFFFF2F2)
                            aiCaption.isNotBlank() || aiHashtags.isNotEmpty() -> Color(0xFFF0F9FF)
                            else -> Color(0xFFF8F9FA)
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),

                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            color = when {
                                                captionError != null -> errorColor.copy(alpha = 0.1f)
                                                else -> secondaryColor.copy(alpha = 0.1f)
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        when {
                                            isGeneratingCaption -> Icons.Default.AutoAwesome
                                            captionError != null -> Icons.Default.Error
                                            else -> Icons.Default.AutoAwesome
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            captionError != null -> errorColor
                                            else -> secondaryColor
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    when {
                                        isGeneratingCaption -> "Analyse IA en cours..."
                                        captionError != null -> "Analyse IA échouée"
                                        else -> "Suggestions IA"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = when {
                                        captionError != null -> errorColor
                                        else -> textPrimary
                                    }
                                )
                            }

                            Row {
                                if (!isGeneratingCaption) {
                                    // Bouton régénérer
                                    IconButton(
                                        onClick = {
                                            if (videoUri != null) {
                                                viewModel.generateAICaption(videoUri)
                                            }
                                        },
                                        enabled = !isGeneratingCaption && videoUri != null
                                    ) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = "Régénérer",
                                            tint = secondaryColor
                                        )
                                    }

                                    // Bouton appliquer
                                    if (aiCaption.isNotBlank() || aiHashtags.isNotEmpty()) {
                                        Button(
                                            onClick = { applyAISuggestions() },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = secondaryColor
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Text(
                                                "Appliquer",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }

                                    // Bouton ignorer
                                    IconButton(
                                        onClick = {
                                            showAISuggestions = false
                                            viewModel.clearAISuggestions()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Ignorer",
                                            tint = textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        if (isGeneratingCaption) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    strokeWidth = 3.dp,
                                    color = secondaryColor
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "Analyse de votre vidéo...",
                                    fontSize = 14.sp,
                                    color = textSecondary
                                )
                                Text(
                                    "Nous générons des suggestions intelligentes",
                                    fontSize = 12.sp,
                                    color = textSecondary.copy(alpha = 0.7f)
                                )
                            }
                        } else if (captionError != null) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Text(
                                    "Nous avons rencontré un problème lors de l'analyse",
                                    color = errorColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Vous pouvez toujours ajouter manuellement votre contenu",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }
                        } else if (aiCaption.isNotBlank() || aiHashtags.isNotEmpty()) {
                            // Afficher les suggestions IA
                            if (aiCaption.isNotBlank()) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Description,
                                            contentDescription = null,
                                            tint = secondaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Description suggérée :",
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = textPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = backgroundColor
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            aiCaption,
                                            fontSize = 14.sp,
                                            color = textSecondary,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }

                            if (aiHashtags.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Tag,
                                            contentDescription = null,
                                            tint = secondaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Hashtags suggérés :",
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = textPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        aiHashtags.take(6).forEach { tag ->
                                            Card(
                                                shape = RoundedCornerShape(10.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = secondaryColor.copy(alpha = 0.1f)
                                                ),
                                                modifier = Modifier.clickable {
                                                    if (!hashtagsList.contains(tag)) {
                                                        hashtagsList = hashtagsList + tag
                                                    }
                                                }
                                            ) {
                                                Text(
                                                    "#$tag",
                                                    fontSize = 13.sp,
                                                    color = secondaryColor,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(
                                                        horizontal = 12.dp,
                                                        vertical = 6.dp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (aiCategories.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Category,
                                            contentDescription = null,
                                            tint = secondaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Catégories suggérées :",
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = textPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        aiCategories.joinToString(", ").replaceFirstChar { it.uppercaseChar() },
                                        fontSize = 14.sp,
                                        color = textSecondary,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Option génération automatique IA
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    color = if (autoGenerateEnabled) secondaryColor.copy(alpha = 0.1f)
                                    else Color(0xFFF5F5F5),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (autoGenerateEnabled) secondaryColor else textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                "Génération automatique IA",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = textPrimary
                            )
                            Text(
                                "Suggestions intelligentes de contenu",
                                fontSize = 13.sp,
                                color = textSecondary
                            )
                        }
                    }

                    Switch(
                        checked = autoGenerateEnabled,
                        onCheckedChange = { autoGenerateEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = secondaryColor,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFFE0E0E0)
                        )
                    )
                }
            }

            // Section Description
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Description *",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { if (it.length <= 500) caption = it },
                        placeholder = {
                            Text(
                                "Décrivez votre reel...",
                                color = textSecondary.copy(alpha = 0.7f)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        maxLines = 5,
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            unfocusedBorderColor = Color(0xFFE0E0E0),
                            focusedLabelColor = primaryColor,
                            cursorColor = primaryColor
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Caractères",
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                        Text(
                            "${caption.length}/500",
                            fontSize = 12.sp,
                            color = if (caption.length > 500) errorColor else textSecondary,
                            fontWeight = if (caption.length > 450) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Section Hashtags
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Tag,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Hashtags",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = hashtag,
                            onValueChange = { hashtag = it },
                            placeholder = {
                                Text(
                                    "Ajouter un hashtag...",
                                    color = textSecondary.copy(alpha = 0.7f)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Tag,
                                    contentDescription = null,
                                    tint = textSecondary
                                )
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(15.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryColor,
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            )
                        )

                        Button(
                            onClick = {
                                val clean = hashtag.removePrefix("#").trim()
                                if (clean.isNotBlank() && !hashtagsList.contains(clean)) {
                                    hashtagsList = hashtagsList + clean
                                    hashtag = ""
                                }
                            },
                            enabled = hashtag.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = secondaryColor
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Text(
                                "Ajouter",
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Affichage hashtags
                    if (hashtagsList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            hashtagsList.forEach { tag ->
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = primaryColor.copy(alpha = 0.1f)
                                    ),
                                    modifier = Modifier.clickable {
                                        hashtagsList = hashtagsList - tag
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "#$tag",
                                            fontSize = 13.sp,
                                            color = primaryColor,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(
                                                start = 12.dp,
                                                top = 8.dp,
                                                bottom = 8.dp
                                            )
                                        )
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Retirer",
                                            tint = primaryColor,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .padding(start = 8.dp, end = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section Catégories
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Category,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Catégories *",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    categoryGroups.forEachIndexed { index, group ->
                        if (index > 0) {
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        Text(
                            group.name,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            color = primaryColor,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            group.categories.forEach { category ->
                                Card(
                                    modifier = Modifier
                                        .clickable {
                                            selectedCategories = if (selectedCategories.contains(category)) {
                                                selectedCategories - category
                                            } else {
                                                selectedCategories + category
                                            }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selectedCategories.contains(category))
                                            primaryColor
                                        else
                                            backgroundColor
                                    ),

                                    elevation = CardDefaults.cardElevation(
                                        defaultElevation = if (selectedCategories.contains(category)) 2.dp else 0.dp
                                    )
                                ) {
                                    Text(
                                        category.replace("_", " ").replaceFirstChar { it.uppercaseChar() },
                                        fontSize = 13.sp,
                                        color = if (selectedCategories.contains(category))
                                            Color.White
                                        else
                                            textSecondary,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = 10.dp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bouton Publier
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp)
            ) {
                Button(
                    onClick = { publishReel() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        disabledContainerColor = primaryColor.copy(alpha = 0.5f)
                    ),
                    enabled = !createReelLoading && videoUri != null && caption.isNotBlank() && selectedCategories.isNotEmpty(),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 8.dp,
                        pressedElevation = 4.dp,
                        disabledElevation = 0.dp
                    )
                ) {
                    if (createReelLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 3.dp
                            )
                            Text(
                                "Publication en cours...",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Publish,
                                contentDescription = "Publier",
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                "Publier le Reel",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}