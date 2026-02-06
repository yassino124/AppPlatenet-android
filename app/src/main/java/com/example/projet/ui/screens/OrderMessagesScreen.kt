package com.example.projet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.projet.data.model.MessageData
import com.example.projet.ui.viewmodels.MessageViewModel
import com.example.projet.ui.viewmodels.MessageViewModelFactory

@Composable
fun OrderMessagesScreen(
    navController: NavController,
    restaurantId: String? = null
) {
    val context = LocalContext.current
    val messageViewModel: MessageViewModel = viewModel(factory = MessageViewModelFactory(context))

    // États pour le dialog de détails
    var showMessageDialog by remember { mutableStateOf(false) }
    var selectedMessage by remember { mutableStateOf<MessageData?>(null) }

    // États pour les messages
    val messages by messageViewModel.messages.collectAsState()
    val messagesLoading by messageViewModel.messagesLoading.collectAsState()
    val unreadCount by messageViewModel.unreadCount.collectAsState()

    // Charger les messages au démarrage
    LaunchedEffect(Unit) {
        messageViewModel.refreshMessages()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Commandes",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            // Badge pour les messages non lus
            if (unreadCount > 0) {
                Badge(
                    containerColor = Color(0xFFFF6B35)
                ) {
                    Text(
                        unreadCount.toString(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                IconButton(
                    onClick = { messageViewModel.refreshMessages() },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        tint = Color(0xFF333333)
                    )
                }
            }
        }

        Divider(color = Color.Gray.copy(alpha = 0.3f))

        // Liste des messages de commandes
        if (messagesLoading && messages.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = Color(0xFFFF6B35))
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Chargement des commandes...",
                    color = Color(0xFF666666)
                )
            }
        } else if (messages.isEmpty()) {
            EmptyOrderMessagesState()
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                items(messages, key = { it.messageId }) { message ->
                    OrderMessageCard(
                        message = message,
                        onClick = {
                            messageViewModel.markAsRead(message.messageId)
                            selectedMessage = message
                            showMessageDialog = true
                        }
                    )
                }
            }
        }
    }

    // Dialog de détails du message avec actions
    if (showMessageDialog && selectedMessage != null) {
        OrderMessageDetailDialog(
            message = selectedMessage!!,
            messageViewModel = messageViewModel,
            onDismiss = { showMessageDialog = false },
            onViewOrder = {
                showMessageDialog = false
                navController.navigate("orders")
            }
        )
    }
}

@Composable
fun OrderMessageCard(
    message: MessageData,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar de l'expéditeur
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF6B35), Color(0xFFFF8C42))
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ShoppingCart,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Contenu du message
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = message.sender?.username ?: "Système",
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF333333),
                    fontSize = 16.sp
                )
                Text(
                    text = message.content,
                    color = Color(0xFF666666),
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                // Info commande si disponible
                message.order?.let { order ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Commande: ${order.dishName} • ${getOrderStatusText(order.status)}",
                        fontSize = 12.sp,
                        color = getOrderStatusColor(order.status),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Time and unread indicator
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = formatMessageTime(message.createdAt),
                    color = Color(0xFF999999),
                    fontSize = 12.sp
                )

                if (!message.isRead) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFFFF6B35), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyOrderMessagesState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Outlined.ShoppingCart,
            contentDescription = null,
            tint = Color(0xFFCCCCCC),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Aucune commande",
            color = Color(0xFF333333),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Vos notifications de commandes apparaîtront ici",
            color = Color(0xFF666666),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun OrderMessageDetailDialog(
    message: MessageData,
    messageViewModel: MessageViewModel,
    onDismiss: () -> Unit,
    onViewOrder: () -> Unit
) {
    var showConfirmDialog by remember { mutableStateOf(false) }
    var confirmAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var confirmMessage by remember { mutableStateOf("") }
    var showPickupInstructions by remember { mutableStateOf(false) }
    var pickupInstructions by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFF6B35), Color(0xFFFF8C42))
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = message.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF333333)
                    )
                    Text(
                        text = message.sender?.username ?: "Système",
                        fontSize = 14.sp,
                        color = Color(0xFF666666)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = message.content,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = Color(0xFF666666)
                )

                message.order?.let { order ->
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color.Gray.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(16.dp))

                    // Info commande
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFF5F5F5)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Commande",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF333333)
                                )
                                Box(
                                    modifier = Modifier
                                        .background(
                                            getOrderStatusColor(order.status),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = getOrderStatusText(order.status),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = order.dishName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF333333)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Quantité: ${order.quantity}",
                                fontSize = 14.sp,
                                color = Color(0xFF666666)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // ✅ SECTION BOUTONS D'ACTION DYNAMIQUES
                    val orderStatus = order.status.lowercase()

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFFF8F0)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.TouchApp,
                                    contentDescription = null,
                                    tint = Color(0xFFFF6B35),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Actions requises",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF333333)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            when (orderStatus) {
                                "pending", "pending_payment" -> {
                                    // 📦 Commande en attente → Approuver/Rejeter
                                    ActionButton(
                                        label = "✅ Approuver la commande",
                                        icon = Icons.Default.CheckCircle,
                                        color = Color(0xFF4CAF50),
                                        onClick = {
                                            confirmMessage = "Approuver cette commande ?\n\nLe client sera notifié immédiatement."
                                            confirmAction = {
                                                // TODO: Appeler l'API pour approuver
                                                onDismiss()
                                            }
                                            showConfirmDialog = true
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    ActionButton(
                                        label = "❌ Rejeter la commande",
                                        icon = Icons.Default.Cancel,
                                        color = Color(0xFFF44336),
                                        onClick = {
                                            confirmMessage = "Rejeter cette commande ?\n\nLe client sera remboursé automatiquement."
                                            confirmAction = {
                                                // TODO: Appeler l'API pour rejeter
                                                onDismiss()
                                            }
                                            showConfirmDialog = true
                                        }
                                    )
                                }

                                "accepted", "preparing" -> {
                                    // 👨‍🍳 Commande en préparation → Marquer comme Prêt
                                    ActionButton(
                                        label = "🎉 Marquer comme Prêt",
                                        icon = Icons.Default.Done,
                                        color = Color(0xFF2196F3),
                                        onClick = {
                                            confirmMessage = "Marquer cette commande comme prête ?\n\nLe client sera notifié immédiatement."
                                            confirmAction = {
                                                // TODO: Appeler l'API pour marquer prêt
                                                onDismiss()
                                            }
                                            showConfirmDialog = true
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Bouton pour afficher/masquer instructions
                                    TextButton(
                                        onClick = { showPickupInstructions = !showPickupInstructions }
                                    ) {
                                        Icon(
                                            if (showPickupInstructions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            if (showPickupInstructions) "Masquer instructions" else "Ajouter instructions",
                                            fontSize = 12.sp
                                        )
                                    }

                                    if (showPickupInstructions) {
                                        OutlinedTextField(
                                            value = pickupInstructions,
                                            onValueChange = { pickupInstructions = it },
                                            label = { Text("Instructions (optionnel)", fontSize = 12.sp) },
                                            placeholder = { Text("Ex: Récupérer au comptoir", fontSize = 12.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = false,
                                            maxLines = 2
                                        )
                                    }
                                }

                                "ready" -> {
                                    // 🎒 Commande prête → Marquer comme Récupérée
                                    ActionButton(
                                        label = "✅ Confirmer Récupération",
                                        icon = Icons.Default.CheckCircle,
                                        color = Color(0xFF9C27B0),
                                        onClick = {
                                            confirmMessage = "Confirmer que le client a récupéré sa commande ?\n\nCette action terminera définitivement la commande."
                                            confirmAction = {
                                                // TODO: Appeler l'API pour marquer complété
                                                onDismiss()
                                            }
                                            showConfirmDialog = true
                                        }
                                    )
                                }

                                "completed" -> {
                                    // ✅ Commande terminée
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Color(0xFF4CAF50).copy(alpha = 0.1f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF4CAF50),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Commande terminée ✓",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF4CAF50)
                                        )
                                    }
                                }

                                "cancelled" -> {
                                    // ❌ Commande annulée
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Color(0xFFF44336).copy(alpha = 0.1f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Cancel,
                                            contentDescription = null,
                                            tint = Color(0xFFF44336),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Commande annulée",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFFF44336)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = formatMessageTime(message.createdAt),
                    fontSize = 12.sp,
                    color = Color(0xFF999999)
                )
            }
        },
        confirmButton = {
            if (message.order != null) {
                Button(
                    onClick = onViewOrder,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF6B35)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Voir détails")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = Color(0xFF666666)
                )
            ) {
                Text("Fermer")
            }
        }
    )

    // Dialog de confirmation
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirmation", fontWeight = FontWeight.Bold) },
            text = { Text(confirmMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmAction?.invoke()
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF6B35)
                    )
                ) {
                    Text("Confirmer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

// ✅ Composant ActionButton
@Composable
fun ActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = color
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// Fonctions utilitaires
private fun formatMessageTime(createdAt: String): String {
    return try {
        val dateFormatter = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.getDefault())
        val date = dateFormatter.parse(createdAt)
        val now = java.util.Date()
        val diff = now.time - (date?.time ?: 0)

        when {
            diff < 60000 -> "À l'instant"
            diff < 3600000 -> "${diff / 60000}min"
            diff < 86400000 -> "${diff / 3600000}h"
            diff < 604800000 -> "${diff / 86400000}j"
            else -> {
                val outputFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                outputFormatter.format(date)
            }
        }
    } catch (e: Exception) {
        createdAt
    }
}

private fun getOrderStatusText(status: String): String {
    return when (status.lowercase()) {
        "pending", "pending_payment" -> "En attente"
        "accepted" -> "Acceptée"
        "preparing" -> "En préparation"
        "ready" -> "Prête"
        "completed" -> "Terminée"
        "cancelled" -> "Annulée"
        else -> status
    }
}

private fun getOrderStatusColor(status: String): Color {
    return when (status.lowercase()) {
        "pending", "pending_payment" -> Color(0xFFFF9800)
        "accepted" -> Color(0xFF2196F3)
        "preparing" -> Color(0xFFFF6B35)
        "ready" -> Color(0xFF4CAF50)
        "completed" -> Color(0xFF4CAF50)
        "cancelled" -> Color(0xFFF44336)
        else -> Color(0xFF666666)
    }
}