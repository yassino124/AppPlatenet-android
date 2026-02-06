package com.example.projet.ui.screens

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.example.projet.data.model.MessageResponse
import com.example.projet.data.model.SendMessageRequest
import com.example.projet.utils.AuthManager
import java.text.SimpleDateFormat
import java.util.*

// Classe pour représenter les éléments de la liste (timestamp ou message)
sealed class ChatItem {
    data class TimestampItem(val date: String) : ChatItem()
    data class MessageItem(val message: MessageResponse) : ChatItem()
}

// Fonctions utilitaires pour le formatage des dates
fun shouldShowTimestamp(current: MessageResponse, previous: MessageResponse?): Boolean {
    if (previous == null) return true

    return try {
        // Vérifier si les dates sont null ou vides
        if (current.created_at.isNullOrBlank() || previous.created_at.isNullOrBlank()) {
            return true
        }

        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        inputFormat.timeZone = TimeZone.getTimeZone("UTC")
        val currentDate = inputFormat.parse(current.created_at)
        val previousDate = inputFormat.parse(previous.created_at)

        if (currentDate != null && previousDate != null) {
            val diff = currentDate.time - previousDate.time
            diff > 5 * 60 * 1000 // 5 minutes
        } else {
            true
        }
    } catch (e: Exception) {
        true
    }
}

fun formatChatDate(dateString: String?): String {
    // Vérifier si la date est null ou vide
    if (dateString.isNullOrBlank()) {
        return "Aujourd'hui"
    }

    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        inputFormat.timeZone = TimeZone.getTimeZone("UTC")
        val date = inputFormat.parse(dateString)

        if (date != null) {
            val now = Date()
            val calendar = Calendar.getInstance()
            calendar.time = date

            val today = Calendar.getInstance()
            today.time = now

            val yesterday = Calendar.getInstance()
            yesterday.add(Calendar.DAY_OF_YEAR, -1)

            when {
                calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                        calendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) -> "Aujourd'hui"
                calendar.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
                        calendar.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) -> "Hier"
                else -> {
                    val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    outputFormat.format(date)
                }
            }
        } else {
            "Date inconnue"
        }
    } catch (e: Exception) {
        "Date inconnue"
    }
}

fun formatChatTime(dateString: String?): String {
    if (dateString.isNullOrBlank()) {
        return "--:--"
    }

    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        inputFormat.timeZone = TimeZone.getTimeZone("UTC")
        val outputFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val date = inputFormat.parse(dateString)
        date?.let { outputFormat.format(it) } ?: "--:--"
    } catch (e: Exception) {
        "--:--"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversationId: String,
    navController: NavController,
    restaurantId: String? = null,
    participantId: String? = null,
    participantType: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var messages by remember { mutableStateOf<List<MessageResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var messageText by remember { mutableStateOf("") }
    var isSendingMessage by remember { mutableStateOf(false) }

    var participantName by remember { mutableStateOf("") }
    var participantPhoto by remember { mutableStateOf<String?>(null) }
    var localParticipantId by remember { mutableStateOf<String?>(null) }
    var localParticipantType by remember { mutableStateOf<String?>(null) }

    var localSentMessages by remember { mutableStateOf<List<MessageResponse>>(emptyList()) }

    val currentUserId = AuthManager.getUserId()
    var actualSenderId by remember { mutableStateOf<String?>(null) }

    val actualParticipantId = participantId ?: restaurantId
    val actualParticipantType = participantType ?: if (restaurantId != null) "restaurant" else "user"

    // Si restaurantId est fourni et conversationId est "new", charger les infos du restaurant
    LaunchedEffect(restaurantId, actualParticipantType, conversationId) {
        if (restaurantId != null && conversationId == "new") {
            scope.launch {
                try {
                    if (actualParticipantType == "restaurant") {
                        val response = com.example.projet.data.remote.RetrofitInstance.api.getRestaurantById(restaurantId)
                        if (response.isSuccessful) {
                            response.body()?.let { restaurant ->
                                localParticipantId = restaurantId
                                localParticipantType = "restaurant"
                                participantName = restaurant.name
                                participantPhoto = restaurant.photos?.firstOrNull()
                                isLoading = false
                            }
                        }
                    } else {
                        val response = com.example.projet.data.remote.RetrofitInstance.api.getUserNameById(restaurantId)
                        if (response.isSuccessful) {
                            response.body()?.data?.let { userData ->
                                localParticipantId = restaurantId
                                localParticipantType = "user"
                                participantName = userData.full_name?.takeIf { it.isNotBlank() }
                                    ?: userData.username?.takeIf { it.isNotBlank() }
                                            ?: "Utilisateur"
                                isLoading = false
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("ChatScreen", "Error loading participant: ${e.message}")
                }
            }
        }
    }

    // Charger les messages de la conversation
    fun loadConversationMessages() {
        if (conversationId == "new") {
            Log.d("ChatScreen", "🆕 Nouvelle conversation, pas de chargement de messages")
            isLoading = false
            return
        }

        if (actualParticipantId == null) {
            Log.e("ChatScreen", "❌ ID du participant manquant")
            errorMessage = "ID du participant manquant"
            isLoading = false
            return
        }

        Log.d("ChatScreen", "🔍 Démarrage du chargement - participantId: $actualParticipantId")

        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                Log.d("ChatScreen", "📡 Appel API getConversation avec participant_id: $actualParticipantId")
                val response = com.example.projet.data.remote.RetrofitInstance.api.getConversation(actualParticipantId)
                Log.d("ChatScreen", "📥 Réponse reçue - Code: ${response.code()}")
                if (response.isSuccessful) {
                    val body = response.body()
                    Log.d("ChatScreen", "📦 Body reçu: ${body != null}")
                    if (body != null && body.data != null) {
                        val conversationData = body.data

                        val actualConversationId = conversationData.conversation_id
                        Log.d("ChatScreen", "💬 Conversation ID: $actualConversationId, Messages: ${conversationData.messages.size}")

                        if (actualSenderId == null && currentUserId != null) {
                            val userMessage = conversationData.messages.firstOrNull {
                                it.sender_type == "user" &&
                                        (it.sender_id == currentUserId ||
                                                it.sender_id.contains(currentUserId, ignoreCase = true) ||
                                                currentUserId.contains(it.sender_id, ignoreCase = true))
                            }
                            if (userMessage != null) {
                                actualSenderId = userMessage.sender_id
                                Log.d("ChatScreen", "💾 Sender ID réel extrait: ${userMessage.sender_id}")
                            }
                        }

                        val allMessages = (conversationData.messages + localSentMessages)
                            .distinctBy { it.message_id }
                            .sortedBy { it.created_at }

                        messages = allMessages
                        Log.d("ChatScreen", "📨 Messages chargés: ${messages.size}")

                        localParticipantId = actualParticipantId
                        localParticipantType = actualParticipantType

                        if (actualParticipantType == "restaurant") {
                            try {
                                val restaurantResponse = com.example.projet.data.remote.RetrofitInstance.api.getRestaurantById(actualParticipantId)
                                if (restaurantResponse.isSuccessful) {
                                    restaurantResponse.body()?.let { restaurant ->
                                        participantName = restaurant.name
                                        participantPhoto = restaurant.photos?.firstOrNull()
                                    }
                                }
                            } catch (e: Exception) {
                                Log.w("ChatScreen", "Error loading restaurant: ${e.message}")
                                participantName = "Restaurant"
                            }
                        } else {
                            try {
                                val userResponse = com.example.projet.data.remote.RetrofitInstance.api.getUserNameById(actualParticipantId)
                                if (userResponse.isSuccessful) {
                                    userResponse.body()?.data?.let { userData ->
                                        participantName = userData.full_name?.takeIf { it.isNotBlank() }
                                            ?: userData.username?.takeIf { it.isNotBlank() }
                                                    ?: "Utilisateur"
                                    }
                                }
                            } catch (e: Exception) {
                                Log.w("ChatScreen", "Error loading user: ${e.message}")
                                participantName = "Utilisateur"
                            }
                        }

                        Log.d("ChatScreen", "✅ ${messages.size} messages chargés pour la conversation $actualConversationId")
                    } else {
                        messages = localSentMessages.sortedBy { it.created_at }
                        errorMessage = "Aucun message dans cette conversation"
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("ChatScreen", "❌ Erreur HTTP ${response.code()}: $errorBody")
                    errorMessage = "Erreur lors du chargement (${response.code()})"
                    messages = localSentMessages.sortedBy { it.created_at }
                }
            } catch (e: Exception) {
                Log.e("ChatScreen", "💥 Exception: ${e.message}", e)
                errorMessage = "Erreur réseau: ${e.message}"
                messages = localSentMessages.sortedBy { it.created_at }
            } finally {
                isLoading = false
            }
        }
    }

    // Envoyer un message
    fun sendMessage() {
        if (messageText.isBlank()) return

        val recipientId = actualParticipantId ?: localParticipantId
        if (recipientId == null) {
            Log.e("ChatScreen", "❌ Impossible d'envoyer le message: recipientId est null")
            Toast.makeText(context, "Erreur: participant introuvable", Toast.LENGTH_SHORT).show()
            return
        }

        val messageContent = messageText.trim()
        messageText = ""

        val tempConversationId = if (conversationId == "new") "temp_new" else conversationId

        // ✅ GARANTIR que created_at et updated_at ne sont jamais null
        val currentTime = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        val tempMessage = MessageResponse(
            message_id = "temp_${System.currentTimeMillis()}",
            conversation_id = tempConversationId,
            sender_id = currentUserId ?: "",
            sender_type = "user",
            content = messageContent,
            status = "sent",
            attachments = null,
            is_edited = false,
            is_deleted = false,
            reply_to_message_id = null,
            created_at = currentTime, // ✅ Garantir une date non-null
            updated_at = currentTime  // ✅ Garantir une date non-null
        )

        localSentMessages = localSentMessages + tempMessage
        messages = (messages + tempMessage).sortedBy { it.created_at }

        scope.launch {
            isSendingMessage = true
            try {
                val request = SendMessageRequest(
                    recipient_id = recipientId,
                    content = messageContent,
                    attachments = null,
                    reply_to_message_id = null
                )
                val response = com.example.projet.data.remote.RetrofitInstance.api.sendMessage(request)
                if (response.isSuccessful) {
                    val sentMessage = response.body()?.data
                    if (sentMessage != null) {
                        localSentMessages = localSentMessages.filter { it.message_id != tempMessage.message_id } + sentMessage
                        if (actualSenderId == null && sentMessage.sender_type == "user") {
                            actualSenderId = sentMessage.sender_id
                            Log.d("ChatScreen", "💾 Sender ID réel stocké: ${sentMessage.sender_id}")
                        }

                        if (conversationId == "new") {
                            val participantIdForNav = actualParticipantId ?: localParticipantId
                            val participantTypeForNav = actualParticipantType ?: localParticipantType
                            if (participantIdForNav != null) {
                                navController.navigate("chat/${sentMessage.conversation_id}?participantId=$participantIdForNav&participantType=$participantTypeForNav") {
                                    popUpTo("chat/new") { inclusive = true }
                                }
                            } else {
                                loadConversationMessages()
                            }
                        } else {
                            loadConversationMessages()
                        }
                    }
                } else {
                    localSentMessages = localSentMessages.filter { it.message_id != tempMessage.message_id }
                    messages = messages.filter { it.message_id != tempMessage.message_id }
                    Toast.makeText(context, "Erreur lors de l'envoi", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("ChatScreen", "Error sending message", e)
                localSentMessages = localSentMessages.filter { it.message_id != tempMessage.message_id }
                messages = messages.filter { it.message_id != tempMessage.message_id }
                Toast.makeText(context, "Erreur: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isSendingMessage = false
            }
        }
    }

    // Charger au démarrage
    LaunchedEffect(conversationId, actualParticipantId, actualParticipantType) {
        loadConversationMessages()
    }

    // Scroll automatique vers le bas
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            kotlinx.coroutines.delay(100)
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val baseImageUrl = "http://10.0.2.2:3000"
                        val imageUrl = participantPhoto?.let { photo ->
                            when {
                                photo.startsWith("http://") || photo.startsWith("https://") -> photo
                                photo.startsWith("/") -> "$baseImageUrl$photo"
                                else -> "$baseImageUrl/uploads/restaurants-images/$photo"
                            }
                        }

                        if (imageUrl != null) {
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = participantName,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = if (actualParticipantType == "restaurant")
                                    Color.White.copy(alpha = 0.3f)
                                else
                                    Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (actualParticipantType == "restaurant") Icons.Default.Restaurant else Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = participantName.ifBlank { "Chargement..." },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            if (actualParticipantType != null) {
                                Text(
                                    text = if (actualParticipantType == "restaurant") "Restaurant" else "Utilisateur",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Retour", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFF6B35),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFF5F5F5))
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFF6B35))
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
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { loadConversationMessages() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF6B35)
                                )
                            ) {
                                Text("Réessayer")
                            }
                        }
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val chatItems = remember(messages) {
                            Log.d("ChatScreen", "🔄 Création de chatItems avec ${messages.size} messages")
                            val items = mutableListOf<ChatItem>()
                            if (messages.isNotEmpty()) {
                                messages.forEachIndexed { index, message ->
                                    val previousMessage = if (index > 0) messages[index - 1] else null
                                    val showTimestamp = shouldShowTimestamp(message, previousMessage)

                                    if (showTimestamp) {
                                        items.add(ChatItem.TimestampItem(formatChatDate(message.created_at)))
                                    }
                                    items.add(ChatItem.MessageItem(message))
                                }
                            }
                            Log.d("ChatScreen", "✅ ${items.size} items créés pour l'affichage")
                            items
                        }

                        if (chatItems.isEmpty() && !isLoading) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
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
                                        fontSize = 16.sp,
                                        color = Color(0xFF636E72),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        "Commencez la conversation en envoyant un message",
                                        fontSize = 14.sp,
                                        color = Color(0xFFB0BEC5),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(chatItems.size) { index ->
                                    when (val item = chatItems[index]) {
                                        is ChatItem.TimestampItem -> {
                                            Text(
                                                text = item.date,
                                                fontSize = 12.sp,
                                                color = Color(0xFFB0BEC5),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 8.dp),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        is ChatItem.MessageItem -> {
                                            val isFromMe = when {
                                                localSentMessages.any {
                                                    it.message_id == item.message.message_id ||
                                                            (it.content == item.message.content &&
                                                                    it.created_at == item.message.created_at)
                                                } -> {
                                                    Log.d("ChatScreen", "✅ Message local détecté: ${item.message.message_id}")
                                                    true
                                                }
                                                item.message.sender_type == "user" -> {
                                                    val userIdToCompare = actualSenderId ?: currentUserId
                                                    if (userIdToCompare == null) {
                                                        Log.d("ChatScreen", "❌ Pas d'ID utilisateur disponible")
                                                        false
                                                    } else {
                                                        val directMatch = item.message.sender_id == userIdToCompare
                                                        val containsMatch = item.message.sender_id.contains(userIdToCompare, ignoreCase = true) ||
                                                                userIdToCompare.contains(item.message.sender_id, ignoreCase = true)
                                                        val matches = directMatch || containsMatch

                                                        if (matches) {
                                                            Log.d("ChatScreen", "✅ Message de l'utilisateur: ${item.message.sender_id}")
                                                        } else {
                                                            Log.d("ChatScreen", "❌ Message pas de l'utilisateur: ${item.message.sender_type}")
                                                        }
                                                        matches
                                                    }
                                                }
                                                else -> {
                                                    Log.d("ChatScreen", "❌ Message reçu: ${item.message.sender_type}")
                                                    false
                                                }
                                            }

                                            ChatBubble(
                                                message = item.message,
                                                isFromMe = isFromMe
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White,
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp)
                                    .padding(bottom = 32.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = messageText,
                                    onValueChange = { messageText = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Tapez un message...") },
                                    maxLines = 4,
                                    enabled = !isSendingMessage,
                                    shape = RoundedCornerShape(24.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFFFF6B35),
                                        unfocusedBorderColor = Color(0xFFE0E0E0)
                                    )
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                val canSend = messageText.isNotBlank() && !isSendingMessage
                                FloatingActionButton(
                                    onClick = { if (canSend) sendMessage() },
                                    modifier = Modifier.size(48.dp),
                                    containerColor = if (canSend)
                                        Color(0xFFFF6B35)
                                    else
                                        Color(0xFFFF6B35).copy(alpha = 0.5f)
                                ) {
                                    if (isSendingMessage) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Send,
                                            contentDescription = "Envoyer",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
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
fun ChatBubble(
    message: MessageResponse,
    isFromMe: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isFromMe) Arrangement.End else Arrangement.Start
    ) {
        if (!isFromMe) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFE0E0E0),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (message.sender_type == "restaurant") Icons.Default.Restaurant else Icons.Default.Person,
                        contentDescription = null,
                        tint = Color(0xFF636E72),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = 280.dp),
            horizontalAlignment = if (isFromMe) Alignment.End else Alignment.Start
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isFromMe) 16.dp else 4.dp,
                    bottomEnd = if (isFromMe) 4.dp else 16.dp
                ),
                color = if (isFromMe) Color(0xFFFF6B35) else Color.White,
                shadowElevation = 1.dp
            ) {
                Text(
                    text = message.content,
                    fontSize = 15.sp,
                    color = if (isFromMe) Color.White else Color(0xFF2D3436),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = formatChatTime(message.created_at),
                fontSize = 11.sp,
                color = Color(0xFFB0BEC5),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (isFromMe) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                when (message.status) {
                    "read" -> Icons.Default.DoneAll
                    "delivered" -> Icons.Default.DoneAll
                    else -> Icons.Default.Done
                },
                contentDescription = null,
                tint = when (message.status) {
                    "read" -> Color(0xFF4CAF50)
                    "delivered" -> Color(0xFFB0BEC5)
                    else -> Color(0xFFB0BEC5)
                },
                modifier = Modifier.size(16.dp)
            )
        }
    }
}