package com.example.projet.ui.screens.payment

import android.app.Activity
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.projet.payment.StripeService
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StripePaymentScreen(
    navController: NavController,
    orderId: String,
    clientSecret: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stripeService = remember { StripeService(context as Activity as ComponentActivity) }

    val paymentResult by stripeService.paymentResult.collectAsState()
    val isLoading by stripeService.isLoading.collectAsState()

    // Préparer le paiement au chargement
    LaunchedEffect(clientSecret) {
        Log.d("StripePayment", "💳 Préparation paiement pour commande: $orderId")
        stripeService.preparePayment(clientSecret)

        // Présenter automatiquement le Payment Sheet
        stripeService.presentPaymentSheet()
    }

    // Gérer le résultat du paiement
    LaunchedEffect(paymentResult) {
        when (paymentResult) {
            is StripeService.PaymentResult.Success -> {
                Log.d("StripePayment", "✅ Paiement réussi, navigation vers tracking")
                // Navigation automatique vers OrderTracking
                navController.navigate("order_tracking/$orderId") {
                    popUpTo("home") { inclusive = false }
                }
            }
            is StripeService.PaymentResult.Error -> {
                Log.e("StripePayment", "❌ Erreur paiement: ${(paymentResult as StripeService.PaymentResult.Error).message}")
                // Revenir en arrière en cas d'erreur
                navController.popBackStack()
            }
            is StripeService.PaymentResult.Canceled -> {
                Log.d("StripePayment", "❌ Paiement annulé")
                navController.popBackStack()
            }
            null -> {
                // En attente
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Paiement sécurisé",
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
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = Color(0xFFFF6B35))
                    Text(
                        "Préparation du paiement sécurisé...",
                        fontSize = 16.sp,
                        color = Color(0xFF666666)
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Text(
                        "Paiement Stripe",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )

                    Text(
                        "La fenêtre de paiement sécurisé va s'ouvrir automatiquement",
                        fontSize = 16.sp,
                        color = Color(0xFF666666),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Button(
                        onClick = {
                            stripeService.presentPaymentSheet()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF6B35)
                        )
                    ) {
                        Text("Ouvrir le paiement")
                    }
                }
            }
        }
    }
}