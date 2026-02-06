package com.example.projet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.projet.data.model.OrderData
import com.example.projet.ui.viewmodel.OrderViewModelFactory
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import com.example.projet.ui.viewmodel.OrderViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(navController: NavController) {
    val context = LocalContext.current
    val orderViewModel: OrderViewModel = viewModel(factory = OrderViewModelFactory(context))

    val userOrders by orderViewModel.userOrders.collectAsState()
    val userOrdersLoading by orderViewModel.userOrdersLoading.collectAsState()
    val managedOrders by orderViewModel.managedOrders.collectAsState()
    val managedOrdersLoading by orderViewModel.managedOrdersLoading.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }

    // Charger les commandes au démarrage
    LaunchedEffect(Unit) {
        orderViewModel.loadUserOrders()
        orderViewModel.loadManagedOrders()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Mes Commandes",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFFFF6B35)
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFFAFAFA))
        ) {
            // Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth(),
                containerColor = Color.White,
                contentColor = Color(0xFFFF6B35)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text("Mes Commandes")
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text("Commandes Reçues")
                    }
                )
            }

            // Contenu des tabs
            when (selectedTab) {
                0 -> UserOrdersTab(
                    orders = userOrders,
                    isLoading = userOrdersLoading,
                    onRefresh = { orderViewModel.loadUserOrders() },
                    navController = navController
                )
                1 -> ManagedOrdersTab(
                    orders = managedOrders,
                    isLoading = managedOrdersLoading,
                    onOrderUpdate = { orderId, status, estimatedTime, instructions ->
                        orderViewModel.updateOrderStatus(
                            orderId = orderId,
                            status = status,
                            estimatedPreparationTime = estimatedTime,
                            pickupInstructions = instructions
                        )
                    },
                    navController = navController
                )
            }
        }
    }
}

@Composable
fun UserOrdersTab(
    orders: List<OrderData>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    navController: NavController
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFFF6B35))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Chargement des commandes...")
                }
            }

            orders.isEmpty() -> {
                EmptyOrdersState(
                    title = "Aucune commande",
                    message = "Vous n'avez pas encore passé de commande. Découvrez des plats délicieux dans les reels !"
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(orders, key = { it.orderId }) { order ->
                        UserOrderCard(
                            order = order,
                            navController = navController
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ManagedOrdersTab(
    orders: List<OrderData>,
    isLoading: Boolean,
    onOrderUpdate: (String, String, Int?, String?) -> Unit,
    navController: NavController
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFFF6B35))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Chargement des commandes...")
                }
            }

            orders.isEmpty() -> {
                EmptyOrdersState(
                    title = "Aucune commande reçue",
                    message = "Les commandes de vos plats apparaîtront ici lorsque les clients commanderont via vos reels."
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(orders, key = { it.orderId }) { order ->
                        ManagedOrderCard(
                            order = order,
                            onStatusUpdate = onOrderUpdate,
                            navController = navController
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserOrderCard(order: OrderData, navController: NavController) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                // Navigation vers l'écran de suivi de commande
                navController.navigate("order_tracking/${order.orderId}")
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    order.dishName ?: "Plat",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFF333333),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    "x${order.quantity}",
                    fontSize = 16.sp,
                    color = Color(0xFFFF6B35),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Statut et prix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(getOrderStatusColor(order.status))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        getOrderStatusText(order.status),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    "${String.format("%.2f", order.totalPrice)} TND",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Restaurant
            order.restaurant?.let { restaurant ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Restaurant,
                        contentDescription = "Restaurant",
                        tint = Color(0xFF666666),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        restaurant.fullName ?: restaurant.username ?: "Restaurant",
                        fontSize = 14.sp,
                        color = Color(0xFF666666),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Notes du client
            order.customerNotes?.let { notes ->
                if (notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Notes: $notes",
                        fontSize = 12.sp,
                        color = Color(0xFF666666),
                        fontStyle = FontStyle.Italic,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Date
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Commandé le ${formatOrderDate(order.createdAt)}",
                    fontSize = 12.sp,
                    color = Color(0xFF999999)
                )

                // Indicateur de clic
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = "Voir détails",
                    tint = Color(0xFFFF6B35),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun ManagedOrderCard(
    order: OrderData,
    onStatusUpdate: (String, String, Int?, String?) -> Unit,
    navController: NavController
) {
    var showStatusDialog by remember { mutableStateOf(false) }
    var selectedStatus by remember { mutableStateOf("") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                // Navigation vers les détails de la commande
                navController.navigate("order_tracking/${order.orderId}")
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header avec client
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        order.dishName ?: "Plat",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF333333),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    order.user?.let { user ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = "Client",
                                tint = Color(0xFF666666),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Par ${user.fullName ?: user.username ?: "Client"}",
                                fontSize = 14.sp,
                                color = Color(0xFF666666),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    "x${order.quantity}",
                    fontSize = 16.sp,
                    color = Color(0xFFFF6B35),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Statut actuel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(getOrderStatusColor(order.status))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        getOrderStatusText(order.status),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    "${String.format("%.2f", order.totalPrice)} TND",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )
            }

            // Notes du client
            order.customerNotes?.let { notes ->
                if (notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Notes du client:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF666666)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                notes,
                                fontSize = 12.sp,
                                color = Color(0xFF666666),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Actions
            if (order.status != "completed" && order.status != "cancelled") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Bouton suivant statut
                    val nextStatus = getNextStatus(order.status)
                    if (nextStatus != null) {
                        Button(
                            onClick = {
                                selectedStatus = nextStatus
                                showStatusDialog = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4CAF50)
                            )
                        ) {
                            Text(
                                getNextStatusText(order.status),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Bouton annuler
                    OutlinedButton(
                        onClick = {
                            selectedStatus = "cancelled"
                            showStatusDialog = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFF44336)
                        )
                    ) {
                        Text("Annuler", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Date
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Reçue le ${formatOrderDate(order.createdAt)}",
                    fontSize = 12.sp,
                    color = Color(0xFF999999)
                )

                // Indicateur de clic
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = "Voir détails",
                    tint = Color(0xFFFF6B35),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }

    // Dialog pour confirmer le changement de statut
    if (showStatusDialog) {
        StatusUpdateDialog(
            currentStatus = order.status,
            newStatus = selectedStatus,
            onConfirm = { estimatedTime, instructions ->
                onStatusUpdate(order.orderId, selectedStatus, estimatedTime, instructions)
                showStatusDialog = false
            },
            onDismiss = { showStatusDialog = false }
        )
    }
}

@Composable
fun StatusUpdateDialog(
    currentStatus: String,
    newStatus: String,
    onConfirm: (Int?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var estimatedTime by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Mettre à jour le statut",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text("Changer de '${getOrderStatusText(currentStatus)}' à '${getOrderStatusText(newStatus)}'")

                Spacer(modifier = Modifier.height(16.dp))

                if (newStatus == "preparing") {
                    OutlinedTextField(
                        value = estimatedTime,
                        onValueChange = { estimatedTime = it },
                        label = { Text("Temps de préparation (minutes)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (newStatus == "ready") {
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Instructions de récupération") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val time = estimatedTime.toIntOrNull()
                    val instr = instructions.takeIf { it.isNotBlank() }
                    onConfirm(time, instr)
                }
            ) {
                Text("Confirmer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun EmptyOrdersState(title: String, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.ShoppingCart,
            contentDescription = "Panier vide",
            tint = Color(0xFFCCCCCC),
            modifier = Modifier.size(80.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF666666)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            message,
            fontSize = 14.sp,
            color = Color(0xFF999999),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}

// Fonctions utilitaires pour les statuts
private fun getNextStatus(currentStatus: String): String? {
    return when (currentStatus.lowercase()) {
        "pending" -> "accepted"
        "accepted" -> "preparing"
        "preparing" -> "ready"
        "ready" -> "completed"
        else -> null
    }
}

private fun getNextStatusText(currentStatus: String): String {
    return when (currentStatus.lowercase()) {
        "pending" -> "Accepter"
        "accepted" -> "Commencer préparation"
        "preparing" -> "Prêt"
        "ready" -> "Terminer"
        else -> "Suivant"
    }
}

private fun getOrderStatusText(status: String): String {
    return when (status.lowercase()) {
        "pending" -> "En attente"
        "pending_payment" -> "En attente de paiement"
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
        "pending", "pending_payment" -> Color(0xFFFF9800) // Orange
        "accepted" -> Color(0xFF2196F3) // Bleu
        "preparing" -> Color(0xFFFF6B35) // Orange principal
        "ready" -> Color(0xFF4CAF50) // Vert
        "completed" -> Color(0xFF4CAF50) // Vert
        "cancelled" -> Color(0xFFF44336) // Rouge
        else -> Color(0xFF666666) // Gris
    }
}

// Fonction pour formater la date
private fun formatOrderDate(dateString: String): String {
    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        val outputFormat = SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.getDefault())
        val date = inputFormat.parse(dateString)
        outputFormat.format(date ?: Date())
    } catch (e: Exception) {
        try {
            // Fallback: essayer un autre format
            val fallbackFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = fallbackFormat.parse(dateString)
            fallbackFormat.format(date ?: Date())
        } catch (e2: Exception) {
            "Date inconnue"
        }
    }
}