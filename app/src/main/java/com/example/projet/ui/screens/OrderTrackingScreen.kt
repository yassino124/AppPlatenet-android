package com.example.projet.ui.screens.orders

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.projet.data.model.OrderData
import com.example.projet.ui.viewmodel.OrderTrackingViewModel
import com.example.projet.ui.viewmodel.OrderTrackingViewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    navController: NavController,
    orderId: String
) {
    val context = LocalContext.current
    val viewModel: OrderTrackingViewModel = viewModel(
        factory = OrderTrackingViewModelFactory(context)
    )

    val currentOrder by viewModel.currentOrder.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val orderStatus by viewModel.orderStatus.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    // Démarrer le tracking au chargement
    LaunchedEffect(orderId) {
        // Récupérer userId et token (à adapter selon votre auth)
        val userId = "user123" // À remplacer par le vrai user ID
        val token = "token123" // À remplacer par le vrai token

        viewModel.startTracking(orderId, userId, token)

        // Rafraîchissement périodique
        while (true) {
            delay(10000) // Toutes les 10 secondes
            viewModel.refreshOrderData(orderId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Commande #${orderId.take(8)}",
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            "Retour",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFF6B35)
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFFFAFAFA))
        ) {
            when {
                isLoading && currentOrder == null -> {
                    LoadingState()
                }
                error != null -> {
                    ErrorState(error = error, onRetry = {
                        viewModel.refreshOrderData(orderId)
                    })
                }
                currentOrder != null -> {
                    OrderTrackingContent(
                        order = currentOrder!!,
                        isConnected = isConnected,
                        orderStatus = orderStatus,
                        onCancelOrder = { reason ->
                            viewModel.cancelOrder(orderId, reason)
                        },
                        onMarkCompleted = {
                            viewModel.markAsCompleted(orderId)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun OrderTrackingContent(
    order: OrderData,
    isConnected: Boolean,
    orderStatus: String,
    onCancelOrder: (String) -> Unit,
    onMarkCompleted: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StatusHeaderCard(order, isConnected, orderStatus)
        }

        item {
            ProgressTimelineCard(order.status)
        }

        item {
            OrderDetailsCard(order)
        }

        item {
            RestaurantInfoCard(order)
        }

        item {
            ActionsCard(
                order = order,
                onCancelOrder = onCancelOrder,
                onMarkCompleted = onMarkCompleted
            )
        }
    }
}

@Composable
fun StatusHeaderCard(order: OrderData, isConnected: Boolean, currentStatus: String) {
    val status = currentStatus.ifEmpty { order.status }
    val statusColor = getStatusColor(status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Indicateur de connexion
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ConnectionIndicator(isConnected = isConnected)
            }

            // Icône animée
            AnimatedStatusIcon(status = status)

            Spacer(modifier = Modifier.height(16.dp))

            // Statut principal
            Text(
                text = getStatusText(status),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = statusColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Message de statut
            Text(
                text = getStatusMessage(status),
                fontSize = 16.sp,
                color = Color(0xFF666666),
                textAlign = TextAlign.Center
            )

            // Temps estimé si disponible
            order.estimatedPreparationTime?.let { time ->
                Spacer(modifier = Modifier.height(12.dp))
                EstimatedTimeBadge(time = time)
            }
        }
    }
}

@Composable
fun ConnectionIndicator(isConnected: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isConnected) Color.Green else Color.Red)
        )
        Text(
            text = if (isConnected) "En ligne" else "Hors ligne",
            fontSize = 12.sp,
            color = Color(0xFF666666)
        )
    }
}

@Composable
fun AnimatedStatusIcon(status: String) {
    val infiniteTransition = rememberInfiniteTransition()
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .background(getStatusColor(status).copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = getStatusIcon(status),
            contentDescription = "Statut",
            tint = getStatusColor(status),
            modifier = Modifier
                .size(40.dp)
                .graphicsLayer { scaleX = pulse; scaleY = pulse }
        )
    }
}

@Composable
fun EstimatedTimeBadge(time: Int) {
    Surface(
        color = Color(0xFFFFF3E0),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Schedule,
                contentDescription = "Temps estimé",
                tint = Color(0xFFFF6B35),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Prêt dans ~$time min",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFFF6B35)
            )
        }
    }
}

@Composable
fun ProgressTimelineCard(currentStatus: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                "Progression de la commande",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(16.dp))

            val statusSteps = listOf(
                "pending" to "En attente",
                "accepted" to "Acceptée",
                "preparing" to "En préparation",
                "ready" to "Prête",
                "completed" to "Terminée"
            )

            statusSteps.forEachIndexed { index, (status, label) ->
                val isCompleted = isStepCompleted(status, currentStatus)
                val isCurrent = status == currentStatus

                TimelineStep(
                    label = label,
                    isCompleted = isCompleted,
                    isCurrent = isCurrent,
                    isLast = index == statusSteps.size - 1
                )

                if (index < statusSteps.size - 1) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun TimelineStep(
    label: String,
    isCompleted: Boolean,
    isCurrent: Boolean,
    isLast: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Cercle indicateur
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isCompleted -> Color(0xFF4CAF50)
                        isCurrent -> Color(0xFFFF6B35)
                        else -> Color(0xFFE0E0E0)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            } else if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Label
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isCompleted -> Color(0xFF4CAF50)
                isCurrent -> Color(0xFFFF6B35)
                else -> Color(0xFF666666)
            }
        )

        Spacer(modifier = Modifier.weight(1f))

        // Indicateur actuel
        if (isCurrent) {
            Text(
                text = "En cours",
                fontSize = 12.sp,
                color = Color(0xFFFF6B35),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun OrderDetailsCard(order: OrderData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                "Détails de la commande",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Plat commandé
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Image du plat
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF5F5F5)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Restaurant,
                        contentDescription = "Plat",
                        tint = Color(0xFFFF6B35)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        order.dishName ?: "Plat délicieux",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        "Quantité: ${order.quantity}",
                        fontSize = 14.sp,
                        color = Color(0xFF666666)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        "Prix total: ${String.format("%.2f", order.totalPrice)} TND",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF6B35)
                    )
                }
            }

            // Notes du client
            order.customerNotes?.takeIf { it.isNotBlank() }?.let { notes ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Color(0xFFF9F9F9),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Instructions spéciales:",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF666666)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            notes,
                            fontSize = 14.sp,
                            color = Color(0xFF333333)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RestaurantInfoCard(order: OrderData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                "Informations du restaurant",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(12.dp))

            order.restaurant?.let { restaurant ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Photo du restaurant
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF5F5F5)),
                        contentAlignment = Alignment.Center
                    ) {
                        restaurant.profilePicture?.let { imageUrl ->
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = "Restaurant",
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                            )
                        } ?: run {
                            Icon(
                                Icons.Default.Restaurant,
                                contentDescription = "Restaurant",
                                tint = Color(0xFFFF6B35)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            restaurant.fullName ?: restaurant.username ?: "Restaurant",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF333333)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        restaurant.phoneNumber?.let { phone ->
                            Text(
                                "📞 $phone",
                                fontSize = 14.sp,
                                color = Color(0xFF666666)
                            )
                        }
                    }

                    // Bouton contact
                    IconButton(
                        onClick = { /* Ouvrir numéro de téléphone */ }
                    ) {
                        Icon(
                            Icons.Default.Phone,
                            contentDescription = "Contacter",
                            tint = Color(0xFF4CAF50)
                        )
                    }
                }
            }

            // Instructions de récupération
            order.pickupInstructions?.takeIf { it.isNotBlank() }?.let { instructions ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Color(0xFFFFF3E0),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "📋 Instructions de récupération:",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFFF6B35)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            instructions,
                            fontSize = 14.sp,
                            color = Color(0xFF333333)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActionsCard(
    order: OrderData,
    onCancelOrder: (String) -> Unit,
    onMarkCompleted: () -> Unit
) {
    var showCancelDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                "Actions",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (order.status.lowercase()) {
                "ready" -> {
                    Button(
                        onClick = onMarkCompleted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4CAF50)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("J'ai récupéré ma commande")
                    }
                }
                "pending", "accepted" -> {
                    Button(
                        onClick = { showCancelDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF44336)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Annuler la commande")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bouton aide
            OutlinedButton(
                onClick = { /* Ouvrir aide */ },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Help, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Besoin d'aide ?")
            }
        }
    }

    // Dialog d'annulation
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Annuler la commande") },
            text = { Text("Êtes-vous sûr de vouloir annuler cette commande ? Cette action est irréversible.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancelOrder("Annulé par le client")
                        showCancelDialog = false
                    }
                ) {
                    Text("Oui, annuler", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCancelDialog = false }
                ) {
                    Text("Non")
                }
            }
        )
    }
}

@Composable
fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color(0xFFFF6B35))
            Spacer(modifier = Modifier.height(16.dp))
            Text("Chargement du suivi...")
        }
    }
}

@Composable
fun ErrorState(error: String?, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Error,
                contentDescription = "Erreur",
                tint = Color.Red,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                error ?: "Une erreur est survenue",
                color = Color.Red,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF6B35)
                )
            ) {
                Text("Réessayer")
            }
        }
    }
}

// Fonctions utilitaires
private fun getStatusColor(status: String): Color {
    return when (status.lowercase()) {
        "pending" -> Color(0xFFFF9800)
        "accepted" -> Color(0xFF2196F3)
        "preparing" -> Color(0xFFFF6B35)
        "ready" -> Color(0xFF4CAF50)
        "completed" -> Color(0xFF4CAF50)
        "cancelled" -> Color(0xFFF44336)
        else -> Color(0xFF666666)
    }
}

private fun getStatusIcon(status: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when (status.lowercase()) {
        "pending" -> Icons.Default.Schedule
        "accepted" -> Icons.Default.CheckCircle
        "preparing" -> Icons.Default.Restaurant
        "ready" -> Icons.Default.Notifications
        "completed" -> Icons.Default.DoneAll
        "cancelled" -> Icons.Default.Cancel
        else -> Icons.Default.Help
    }
}

private fun getStatusText(status: String): String {
    return when (status.lowercase()) {
        "pending" -> "En attente"
        "accepted" -> "Acceptée"
        "preparing" -> "En préparation"
        "ready" -> "Prête !"
        "completed" -> "Terminée"
        "cancelled" -> "Annulée"
        else -> status
    }
}

private fun getStatusMessage(status: String): String {
    return when (status.lowercase()) {
        "pending" -> "Nous attendons la confirmation du restaurant"
        "accepted" -> "Le restaurant prépare votre commande"
        "preparing" -> "Votre plat est en cours de préparation"
        "ready" -> "Votre commande est prête à être récupérée"
        "completed" -> "Merci pour votre commande !"
        "cancelled" -> "Cette commande a été annulée"
        else -> "Statut inconnu"
    }
}

private fun isStepCompleted(stepStatus: String, currentStatus: String): Boolean {
    val statusOrder = listOf("pending", "accepted", "preparing", "ready", "completed")
    val currentIndex = statusOrder.indexOf(currentStatus.lowercase())
    val stepIndex = statusOrder.indexOf(stepStatus.lowercase())
    return stepIndex <= currentIndex && currentIndex != -1
}