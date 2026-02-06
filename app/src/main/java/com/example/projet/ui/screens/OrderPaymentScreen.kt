// app/src/main/java/com/example/projet/ui/screens/OrderPaymentScreen.kt
package com.example.projet.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.projet.data.model.ReelData
import com.example.projet.ui.viewmodel.OrderViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderPaymentScreen(
    navController: NavController,
    orderViewModel: OrderViewModel,
    reel: ReelData,
    quantity: Int,
    customerNotes: String?,
    totalPrice: Double
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPaymentMethod by remember { mutableStateOf("cash") }
    var isProcessing by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Observer la création de commande
    val createOrderSuccess by orderViewModel.createOrderSuccess.collectAsState()
    val createOrderError by orderViewModel.createOrderError.collectAsState()
    val currentOrder by orderViewModel.currentOrder.collectAsState()

    // Quand la commande est créée avec succès
    LaunchedEffect(createOrderSuccess) {
        if (createOrderSuccess && currentOrder != null) {
            when (selectedPaymentMethod) {
                "card" -> {
                    // Paiement par carte - Rediriger vers l'écran Stripe avec des valeurs temporaires
                    isProcessing = false
                    val orderId = currentOrder!!.orderId
                    // Solution temporaire - vous devrez implémenter createPaymentIntent dans OrderViewModel
                    val clientSecret = "cs_test_temp_${orderId}_${System.currentTimeMillis()}"
                    navController.navigate("stripe_payment/$orderId/$clientSecret") {
                        popUpTo("reels") { inclusive = false }
                    }
                }
                "cash" -> {
                    // Paiement cash : succès immédiat
                    isProcessing = false
                    showSuccessDialog = true
                    scope.launch {
                        delay(2000)
                        navController.navigate("order_tracking/${currentOrder!!.orderId}") {
                            popUpTo("reels") { inclusive = false }
                        }
                    }
                }
            }
        }
    }

    // Observer les erreurs
    LaunchedEffect(createOrderError) {
        if (createOrderError != null) {
            isProcessing = false
            Toast.makeText(context, "Erreur création commande: $createOrderError", Toast.LENGTH_LONG).show()
            orderViewModel.clearCreateOrderState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Paiement") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Retour")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFF6B35),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Résumé de la commande
                OrderSummaryCard(
                    dishName = reel.caption ?: "Plat",
                    quantity = quantity,
                    totalPrice = totalPrice,
                    restaurantName = reel.user?.fullName ?: reel.user?.username ?: "Restaurant"
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Titre section paiement
                Text(
                    "Méthode de paiement",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Choix Cash
                PaymentMethodCard(
                    icon = Icons.Default.Money,
                    title = "Espèces",
                    subtitle = "Payer à la récupération",
                    isSelected = selectedPaymentMethod == "cash",
                    onClick = {
                        if (!isProcessing) selectedPaymentMethod = "cash"
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Choix Carte
                PaymentMethodCard(
                    icon = Icons.Default.CreditCard,
                    title = "Carte bancaire",
                    subtitle = "Paiement sécurisé par Stripe",
                    isSelected = selectedPaymentMethod == "card",
                    onClick = {
                        if (!isProcessing) selectedPaymentMethod = "card"
                    }
                )

                Spacer(modifier = Modifier.weight(1f))

                // Bouton de confirmation
                Button(
                    onClick = {
                        isProcessing = true
                        orderViewModel.createOrder(
                            reelId = reel.reelId ?: reel.id,
                            quantity = quantity,
                            customerNotes = customerNotes,
                            paymentMethod = selectedPaymentMethod
                        )
                    },
                    enabled = !isProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF6B35)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Traitement...", fontSize = 16.sp)
                    } else {
                        Icon(Icons.Default.Check, "Confirmer")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (selectedPaymentMethod == "cash")
                                "Confirmer la commande"
                            else
                                "Payer ${String.format("%.2f", totalPrice)} TND",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Dialog de succès
            if (showSuccessDialog) {
                SuccessDialog()
            }
        }
    }
}

@Composable
fun OrderSummaryCard(
    dishName: String,
    quantity: Int,
    totalPrice: Double,
    restaurantName: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Récapitulatif",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Plat", color = Color(0xFF666666))
                Text(dishName, fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Restaurant", color = Color(0xFF666666))
                Text(restaurantName, fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Quantité", color = Color(0xFF666666))
                Text("x$quantity", fontWeight = FontWeight.Medium)
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Total",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )
                Text(
                    "${String.format("%.2f", totalPrice)} TND",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF6B35)
                )
            }
        }
    }
}

@Composable
fun PaymentMethodCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) Color(0xFFFF6B35) else Color(0xFFE0E0E0)
    val backgroundColor = if (isSelected) Color(0xFFFFF5F0) else Color.White

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Color(0xFFFF6B35) else Color(0xFFF5F5F5)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = title,
                    tint = if (isSelected) Color.White else Color(0xFF666666),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )
                Text(
                    subtitle,
                    fontSize = 13.sp,
                    color = Color(0xFF666666)
                )
            }

            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = Color(0xFFFF6B35)
                )
            )
        }
    }
}

@Composable
fun SuccessDialog() {
    val infiniteTransition = rememberInfiniteTransition(label = "")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = ""
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .padding(32.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Succès",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(80.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    "Commande confirmée !",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Redirection vers le suivi...",
                    fontSize = 14.sp,
                    color = Color(0xFF666666),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                CircularProgressIndicator(
                    color = Color(0xFFFF6B35),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}