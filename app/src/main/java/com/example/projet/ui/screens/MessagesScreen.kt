package com.example.projet.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import androidx.compose.ui.layout.ContentScale
import com.example.projet.data.model.MessageResponse
import com.example.projet.data.model.ConversationListItem
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.utils.AuthManager
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    navController: NavController,
    restaurantId: String? = null // ID du restaurant pour créer/démarrer une conversation
) {
    var conversations by remember { mutableStateOf<List<ConversationListItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Charger les conversations
    fun loadConversations() {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                Log.d("MessagesScreen", "📡 Chargement des conversations")
                val response = RetrofitInstance.api.getAllConversations()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        conversations = body.data
                        Log.d("MessagesScreen", "✅ ${conversations.size} conversations chargées")
                    } else {
                        conversations = emptyList()
                        errorMessage = "Aucune conversation reçue"
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("MessagesScreen", "❌ Erreur HTTP ${response.code()}: $errorBody")
                    errorMessage = "Erreur lors du chargement (${response.code()})"
                    conversations = emptyList()
                }
            } catch (e: Exception) {
                Log.e("MessagesScreen", "💥 Exception: ${e.message}", e)
                errorMessage = "Erreur réseau: ${e.message}"
                conversations = emptyList()
            } finally {
                isLoading = false
            }
        }
    }

    // Fonction pour trouver ou créer une conversation avec un restaurant
    fun findOrCreateConversationWithRestaurant(restaurantId: String) {
        scope.launch {
            try {
                // Charger les conversations d'abord
                val response = RetrofitInstance.api.getAllConversations()
                if (response.isSuccessful) {
                    val allConversations = response.body()?.data ?: emptyList()

                    // Chercher une conversation existante avec ce restaurant
                    val existingConversation = allConversations
                        .firstOrNull {
                            it.participant_id == restaurantId && it.participant_type == "restaurant"
                        }

                    if (existingConversation != null) {
                        // Conversation existante trouvée, naviguer vers ChatScreen avec participant_id
                        // Utiliser le participant_id retourné par getAllConversations (déjà formaté correctement)
                        Log.d("MessagesScreen", "✅ Conversation existante trouvée: ${existingConversation.conversation_id}, participant_id: ${existingConversation.participant_id}")
                        navController.navigate("chat/${existingConversation.conversation_id}?participantId=${existingConversation.participant_id}&participantType=${existingConversation.participant_type}")
                    } else {
                        // Aucune conversation existante, naviguer vers ChatScreen avec restaurantId
                        // La conversation sera créée au premier message envoyé
                        Log.d("MessagesScreen", "📤 Nouvelle conversation avec le restaurant $restaurantId")
                        navController.navigate("chat/new?restaurantId=$restaurantId") {
                            // Pop MessagesScreen de la pile pour éviter de revenir ici
                            popUpTo("messages") { inclusive = false }
                        }
                    }
                } else {
                    Log.e("MessagesScreen", "❌ Erreur chargement conversations: ${response.code()}")
                }
            } catch (e: Exception) {
                Log.e("MessagesScreen", "💥 Exception création conversation: ${e.message}", e)
                Toast.makeText(context, "Erreur: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Charger au démarrage
    LaunchedEffect(Unit) {
        loadConversations()
    }

    // Si un restaurantId est fourni, chercher ou créer la conversation
    LaunchedEffect(restaurantId) {
        restaurantId?.takeIf { it.isNotBlank() }?.let { id ->
            // Attendre un peu que les conversations soient chargées
            kotlinx.coroutines.delay(500)
            findOrCreateConversationWithRestaurant(id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Messages",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Retour", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { loadConversations() }) {
                        Icon(Icons.Default.Refresh, "Actualiser", tint = Color.White)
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
                .background(Color(0xFFFAFAFA))
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color(0xFFFF6B35))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Chargement des messages...",
                                fontSize = 16.sp,
                                color = Color(0xFF636E72)
                            )
                        }
                    }
                }
                errorMessage != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Error,
                                contentDescription = null,
                                tint = Color(0xFFE17055),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                errorMessage ?: "Erreur",
                                fontSize = 16.sp,
                                color = Color(0xFF2D3436),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { loadConversations() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF6B35)
                                )
                            ) {
                                Text("Réessayer")
                            }
                        }
                    }
                }
                conversations.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Message,
                                contentDescription = null,
                                tint = Color(0xFFB0BEC5),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Aucun message",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF2D3436)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Vous n'avez pas encore reçu de messages",
                                fontSize = 14.sp,
                                color = Color(0xFFB0BEC5),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(conversations) { conversation ->
                            ConversationListItemUI(
                                conversation = conversation,
                                onClick = {
                                    navController.navigate("chat/${conversation.conversation_id}?participantId=${conversation.participant_id}&participantType=${conversation.participant_type}")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConversationListItemUI(
    conversation: ConversationListItem,
    onClick: () -> Unit
) {
    val baseImageUrl = "http://10.0.2.2:3000"
    val imageUrl = conversation.participant_image?.let { photo ->
        val finalUrl = when {
            // URL complète déjà (http:// ou https://)
            photo.startsWith("http://") || photo.startsWith("https://") -> photo
            // Chemin absolu commençant par /
            photo.startsWith("/") -> "$baseImageUrl$photo"
            // Image de profil utilisateur (profiles/p2.jpg, etc.)
            photo.startsWith("profiles/") -> {
                val imageName = photo.removePrefix("profiles/")
                if (imageName.removeSuffix(".jpg") in listOf("p2", "p3", "p4", "p5")) {
                    "$baseImageUrl/uploads/profiles/$imageName"
                } else {
                    "$baseImageUrl/uploads/$photo"
                }
            }
            // Image de restaurant - essayer plusieurs chemins possibles
            conversation.participant_type == "restaurant" -> {
                when {
                    photo.contains("restaurants-images") -> {
                        if (photo.startsWith("/")) {
                            "$baseImageUrl$photo"
                        } else {
                            "$baseImageUrl/$photo"
                        }
                    }
                    photo.startsWith("/uploads/") -> "$baseImageUrl$photo"
                    else -> "$baseImageUrl/uploads/restaurants-images/$photo"
                }
            }
            // Image de profil utilisateur - format standard
            else -> {
                when {
                    photo.startsWith("/uploads/") -> "$baseImageUrl$photo"
                    photo.contains("profiles") -> {
                        if (photo.startsWith("/")) {
                            "$baseImageUrl$photo"
                        } else {
                            "$baseImageUrl/uploads/$photo"
                        }
                    }
                    else -> "$baseImageUrl/uploads/profiles/$photo"
                }
            }
        }
        Log.d("MessagesScreen", "🖼️ Image pour ${conversation.participant_name} (${conversation.participant_type}): original='$photo' -> final='$finalUrl'")
        finalUrl
    }

    val lastMessageTime = conversation.last_message_at?.let { formatTimeAgo(it) } ?: ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar circulaire
        Box {
            // Composable pour afficher l'icône par défaut
            @Composable
            fun DefaultAvatar() {
                Surface(
                    shape = CircleShape,
                    color = if (conversation.participant_type == "restaurant")
                        Color(0xFFFF6B35).copy(alpha = 0.2f)
                    else
                        Color(0xFF6C5CE7).copy(alpha = 0.2f),
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            if (conversation.participant_type == "restaurant") Icons.Default.Restaurant else Icons.Default.Person,
                            contentDescription = null,
                            tint = if (conversation.participant_type == "restaurant")
                                Color(0xFFFF6B35)
                            else
                                Color(0xFF6C5CE7),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            if (imageUrl != null) {
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = conversation.participant_name,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    loading = {
                        // Placeholder pendant le chargement
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (conversation.participant_type == "restaurant")
                                        Color(0xFFFF6B35).copy(alpha = 0.1f)
                                    else
                                        Color(0xFF6C5CE7).copy(alpha = 0.1f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = if (conversation.participant_type == "restaurant")
                                    Color(0xFFFF6B35)
                                else
                                    Color(0xFF6C5CE7),
                                strokeWidth = 2.dp
                            )
                        }
                    },
                    error = {
                        // Afficher l'icône par défaut en cas d'erreur
                        DefaultAvatar()
                    },
                    success = { state ->
                        SubcomposeAsyncImageContent()
                    }
                )
            } else {
                // Afficher l'icône par défaut si pas d'image
                DefaultAvatar()
            }

            // Badge de non-lu
            if (conversation.unread_count > 0) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFF6B35),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (conversation.unread_count > 9) "9+" else conversation.unread_count.toString(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Contenu
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conversation.participant_name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF2D3436),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (lastMessageTime.isNotBlank()) {
                    Text(
                        text = lastMessageTime,
                        fontSize = 12.sp,
                        color = Color(0xFFB0BEC5),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conversation.last_message_content ?: "",
                    fontSize = 14.sp,
                    color = if (conversation.unread_count > 0) Color(0xFF2D3436) else Color(0xFF636E72),
                    fontWeight = if (conversation.unread_count > 0) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Indicateur de statut
                if (conversation.unread_count == 0) {
                    Icon(
                        Icons.Default.Done,
                        contentDescription = null,
                        tint = Color(0xFFB0BEC5),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    // Séparateur
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = Color(0xFFE0E0E0),
        thickness = 0.5.dp
    )
}

fun formatTimeAgo(dateString: String): String {
    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        inputFormat.timeZone = TimeZone.getTimeZone("UTC")
        val date = inputFormat.parse(dateString)

        if (date != null) {
            val now = Date()
            val diff = now.time - date.time
            val seconds = diff / 1000
            val minutes = seconds / 60
            val hours = minutes / 60
            val days = hours / 24

            when {
                seconds < 60 -> "now"
                minutes < 60 -> "${minutes.toInt()}m"
                hours < 24 -> "${hours.toInt()}h"
                days < 7 -> "${days.toInt()}d"
                else -> {
                    val outputFormat = SimpleDateFormat("MMM d", Locale.getDefault())
                    outputFormat.format(date)
                }
            }
        } else {
            dateString
        }
    } catch (e: Exception) {
        dateString
    }
}

fun formatDate(dateString: String): String {
    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        inputFormat.timeZone = TimeZone.getTimeZone("UTC")
        val outputFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val date = inputFormat.parse(dateString)
        date?.let { outputFormat.format(it) } ?: dateString
    } catch (e: Exception) {
        dateString
    }
}
