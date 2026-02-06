// app/src/main/java/com/example/projet/ui/components/OrderBottomSheet.kt
package com.example.projet.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.projet.data.model.CreateOrderRequest
import com.example.projet.data.model.ReelData
import com.example.projet.data.remote.RetrofitInstance
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderBottomSheet(
    reel: ReelData,
    onDismiss: () -> Unit,
    onOrderSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var quantity by remember { mutableStateOf(1) }
    var customerNotes by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("cash") }
    var isLoading by remember { mutableStateOf(false) }
    var estimatedPrice by remember { mutableStateOf(10.0) }

    // Calculer le prix total
    val totalPrice = estimatedPrice * quantity

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Commander ce plat",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Fermer", tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Nom du plat
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        reel.caption ?: "Plat délicieux",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    reel.user?.let { user ->
                        Text(
                            "Par ${user.fullName ?: user.username}",
                            fontSize = 14.sp,
                            color = Color(0xFF666666)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Quantité
            Text(
                "Quantité",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Bouton -
                    IconButton(
                        onClick = { if (quantity > 1) quantity-- },
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFFF5F5F5), RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Diminuer",
                            tint = if (quantity > 1) Color(0xFFFF6B35) else Color.Gray
                        )
                    }

                    // Quantité
                    Text(
                        quantity.toString(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF333333)
                    )

                    // Bouton +
                    IconButton(
                        onClick = { if (quantity < 10) quantity++ },
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFFFF6B35), RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Augmenter",
                            tint = Color.White
                        )
                    }
                }

                // Prix total
                Text(
                    "%.2f TND".format(totalPrice),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF6B35)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Méthode de paiement
            Text(
                "Méthode de paiement",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF333333)
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Option Cash
            PaymentMethodOption(
                icon = Icons.Default.Money,
                title = "Paiement à la livraison",
                subtitle = "Payez en espèces",
                badge = "Cash",
                isSelected = selectedPaymentMethod == "cash",
                onClick = { selectedPaymentMethod = "cash" }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Option Carte
            PaymentMethodOption(
                icon = Icons.Default.CreditCard,
                title = "Paiement sécurisé",
                subtitle = "Payez par carte bancaire",
                badge = "Carte",
                isSelected = selectedPaymentMethod == "card",
                onClick = { selectedPaymentMethod = "card" }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Option Wallet
            PaymentMethodOption(
                icon = Icons.Default.AccountBalanceWallet,
                title = "Paiement par portefeuille",
                subtitle = "Solde disponible: 0.00 TND",
                badge = "Wallet",
                isSelected = selectedPaymentMethod == "wallet",
                onClick = { selectedPaymentMethod = "wallet" }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Notes
            OutlinedTextField(
                value = customerNotes,
                onValueChange = { customerNotes = it },
                label = { Text("Instructions spéciales (optionnel)") },
                placeholder = { Text("Allergies, préférences...") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFF6B35),
                    focusedLabelColor = Color(0xFFFF6B35)
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Bouton Commander
            Button(
                onClick = {
                    scope.launch {
                        isLoading = true
                        try {
                            val request = CreateOrderRequest(
                                reelId = reel.reelId,
                                quantity = quantity,
                                customerNotes = customerNotes.ifBlank { null },
                                paymentMethod = selectedPaymentMethod
                            )

                            val response = RetrofitInstance.api.createOrder(request)

                            if (response.isSuccessful && response.body()?.statusCode == 201) {
                                val order = response.body()?.data

                                // Si paiement par carte, créer le Payment Intent
                                if (selectedPaymentMethod == "card" && order != null) {
                                    try {
                                        val paymentResponse = RetrofitInstance.api
                                            .createOrderPaymentIntent(order.orderId)

                                        if (paymentResponse.isSuccessful) {
                                            val paymentData = paymentResponse.body()?.data
                                            // TODO: Ouvrir Stripe Payment Sheet avec clientSecret
                                            Toast.makeText(
                                                context,
                                                "Paiement Stripe à implémenter",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Erreur paiement: ${e.message}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Commande créée avec succès!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onOrderSuccess()
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    "Erreur: ${response.body()?.message ?: "Erreur serveur"}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                "Erreur: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        } finally {
                            isLoading = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF6B35)
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ShoppingCart, "Commander")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Commander - %.2f TND".format(totalPrice),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun PaymentMethodOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFFFF3E0) else Color(0xFFF9F9F9)
        ),
        border = if (isSelected)
            androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFF6B35))
        else null,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Radio button
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = Color(0xFFFF6B35)
                )
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Icône
            Icon(
                icon,
                contentDescription = null,
                tint = if (isSelected) Color(0xFFFF6B35) else Color(0xFF666666),
                modifier = Modifier.size(28.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Textes
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF333333)
                )
                Text(
                    subtitle,
                    fontSize = 12.sp,
                    color = Color(0xFF666666)
                )
            }

            // Badge
            Surface(
                color = if (isSelected) Color(0xFFFF6B35) else Color(0xFFE0E0E0),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    badge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else Color(0xFF666666)
                )
            }
        }
    }
}