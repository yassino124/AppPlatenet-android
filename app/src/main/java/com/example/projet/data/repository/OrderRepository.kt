// app/src/main/java/com/example/projet/data/repository/OrderRepository.kt
package com.example.projet.data.repository

import android.content.Context
import android.util.Log
import com.example.projet.data.model.*
import com.example.projet.data.remote.ApiService
import com.example.projet.data.remote.RetrofitInstance

class OrderRepository(private val context: Context) {

    private val apiService: ApiService = RetrofitInstance.api
    private val tag = "OrderRepository"

    // ==================== CRÉATION DE COMMANDE ====================

    suspend fun createOrder(
        reelId: String,
        quantity: Int,
        customerNotes: String? = null,
        paymentMethod: String = "cash"
    ): Result<OrderData> {
        return try {
            Log.d(tag, "🛒 Création de commande pour reel: $reelId, quantité: $quantity, paiement: $paymentMethod")

            val request = CreateOrderRequest(
                reelId = reelId,
                quantity = quantity,
                customerNotes = customerNotes,
                paymentMethod = paymentMethod
            )

            val response = apiService.createOrder(request)

            if (response.isSuccessful) {
                val orderResponse = response.body()
                if (orderResponse != null && orderResponse.statusCode == 201) {
                    val orderData = orderResponse.data
                    if (orderData != null) {
                        Log.d(tag, "✅ Commande créée: ${orderData.orderId}")
                        Result.success(orderData)
                    } else {
                        Result.failure(Exception("Données de commande manquantes"))
                    }
                } else {
                    Result.failure(Exception(orderResponse?.message ?: "Erreur création commande"))
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: "Erreur serveur"
                Log.e(tag, "❌ Erreur création commande: ${response.code()} - $errorBody")
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception création commande: ${e.message}")
            Result.failure(e)
        }
    }

    // ==================== RÉCUPÉRATION DES COMMANDES ====================

    suspend fun getUserOrders(): Result<List<OrderData>> {
        return try {
            Log.d(tag, "📦 Récupération des commandes utilisateur")

            val response = apiService.getUserOrders()

            if (response.isSuccessful) {
                val orderResponse = response.body()
                if (orderResponse != null && orderResponse.statusCode == 200) {
                    val orders = orderResponse.data ?: emptyList()
                    Log.d(tag, "✅ ${orders.size} commandes récupérées")
                    Result.success(orders)
                } else {
                    Result.failure(Exception(orderResponse?.message ?: "Erreur récupération commandes"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception récupération commandes: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getManagedOrders(): Result<List<OrderData>> {
        return try {
            Log.d(tag, "🏪 Récupération des commandes gérées")

            val response = apiService.getManagedOrders()

            if (response.isSuccessful) {
                val orderResponse = response.body()
                if (orderResponse != null && orderResponse.statusCode == 200) {
                    val orders = orderResponse.data ?: emptyList()
                    Log.d(tag, "✅ ${orders.size} commandes gérées récupérées")
                    Result.success(orders)
                } else {
                    Result.failure(Exception(orderResponse?.message ?: "Erreur récupération commandes gérées"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception récupération commandes gérées: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getOrderById(orderId: String): Result<OrderData> {
        return try {
            Log.d(tag, "🔍 Récupération commande: $orderId")

            val response = apiService.getOrderById(orderId)

            if (response.isSuccessful) {
                val orderResponse = response.body()
                if (orderResponse != null && orderResponse.statusCode == 200) {
                    val orderData = orderResponse.data
                    if (orderData != null) {
                        Log.d(tag, "✅ Commande récupérée: ${orderData.orderId}")
                        Result.success(orderData)
                    } else {
                        Result.failure(Exception("Données de commande manquantes"))
                    }
                } else {
                    Result.failure(Exception(orderResponse?.message ?: "Erreur récupération commande"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception récupération commande: ${e.message}")
            Result.failure(e)
        }
    }

    // ==================== TRACKING ====================

    suspend fun getOrderTracking(orderId: String): Result<OrderTrackingData> {
        return try {
            Log.d(tag, "📍 Récupération tracking: $orderId")

            val response = apiService.getOrderTracking(orderId)

            if (response.isSuccessful) {
                val trackingResponse = response.body()
                if (trackingResponse != null && trackingResponse.statusCode == 200) {
                    val trackingData = trackingResponse.data
                    if (trackingData != null) {
                        Log.d(tag, "✅ Tracking récupéré pour: $orderId")
                        Result.success(trackingData)
                    } else {
                        Result.failure(Exception("Données de tracking manquantes"))
                    }
                } else {
                    Result.failure(Exception(trackingResponse?.message ?: "Erreur récupération tracking"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception récupération tracking: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getOrderHistory(orderId: String): Result<List<OrderHistoryEvent>> {
        return try {
            Log.d(tag, "📜 Récupération historique: $orderId")

            val response = apiService.getOrderHistory(orderId)

            if (response.isSuccessful) {
                val historyResponse = response.body()
                if (historyResponse != null && historyResponse.statusCode == 200) {
                    val history = historyResponse.data?.history ?: emptyList()
                    Log.d(tag, "✅ ${history.size} événements récupérés")
                    Result.success(history)
                } else {
                    Result.failure(Exception(historyResponse?.message ?: "Erreur récupération historique"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception récupération historique: ${e.message}")
            Result.failure(e)
        }
    }

    // ==================== PAIEMENT ====================

    suspend fun createPaymentIntent(orderId: String): Result<PaymentIntentData> {
        return try {
            Log.d(tag, "💳 Création Payment Intent pour: $orderId")

            val response = apiService.createOrderPaymentIntent(orderId)

            if (response.isSuccessful) {
                val paymentResponse = response.body()
                if (paymentResponse != null && paymentResponse.statusCode == 201) {
                    val paymentData = paymentResponse.data
                    if (paymentData != null) {
                        Log.d(tag, "✅ Payment Intent créé: ${paymentData.paymentIntentId}")
                        Result.success(paymentData)
                    } else {
                        Result.failure(Exception("Données de paiement manquantes"))
                    }
                } else {
                    Result.failure(Exception(paymentResponse?.message ?: "Erreur création Payment Intent"))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(tag, "❌ Erreur Payment Intent: ${response.code()} - $errorBody")
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception création Payment Intent: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun confirmPayment(orderId: String, paymentIntentId: String): Result<OrderData> {
        return try {
            Log.d(tag, "✅ Confirmation paiement: $orderId")

            val request = ConfirmPaymentRequest(paymentIntentId = paymentIntentId)
            val response = apiService.confirmOrderPayment(orderId, request)

            if (response.isSuccessful) {
                val orderResponse = response.body()
                if (orderResponse != null && orderResponse.statusCode == 200) {
                    val orderData = orderResponse.data
                    if (orderData != null) {
                        Log.d(tag, "✅ Paiement confirmé pour: $orderId")
                        Result.success(orderData)
                    } else {
                        Result.failure(Exception("Données de commande manquantes"))
                    }
                } else {
                    Result.failure(Exception(orderResponse?.message ?: "Erreur confirmation paiement"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception confirmation paiement: ${e.message}")
            Result.failure(e)
        }
    }

    // ==================== GESTION DU STATUT ====================

    suspend fun updateOrderStatus(
        orderId: String,
        status: String,
        cancellationReason: String? = null,
        estimatedPreparationTime: Int? = null,
        pickupInstructions: String? = null
    ): Result<OrderData> {
        return try {
            Log.d(tag, "🔄 Mise à jour statut commande: $orderId -> $status")

            val request = UpdateOrderStatusRequest(
                status = status,
                cancellationReason = cancellationReason,
                estimatedPreparationTime = estimatedPreparationTime,
                pickupInstructions = pickupInstructions
            )

            val response = apiService.updateOrderStatus(orderId, request)

            if (response.isSuccessful) {
                val orderResponse = response.body()
                if (orderResponse != null && orderResponse.statusCode == 200) {
                    val orderData = orderResponse.data
                    if (orderData != null) {
                        Log.d(tag, "✅ Statut mis à jour")
                        Result.success(orderData)
                    } else {
                        Result.failure(Exception("Données de commande manquantes"))
                    }
                } else {
                    Result.failure(Exception(orderResponse?.message ?: "Erreur mise à jour statut"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception mise à jour statut: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderId: String, reason: String): Result<OrderData> {
        return try {
            Log.d(tag, "❌ Annulation commande: $orderId")

            val request = CancelOrderRequest(reason = reason)
            val response = apiService.cancelOrder(orderId, request)

            if (response.isSuccessful) {
                val orderResponse = response.body()
                if (orderResponse != null && orderResponse.statusCode == 200) {
                    val orderData = orderResponse.data
                    if (orderData != null) {
                        Log.d(tag, "✅ Commande annulée")
                        Result.success(orderData)
                    } else {
                        Result.failure(Exception("Données de commande manquantes"))
                    }
                } else {
                    Result.failure(Exception(orderResponse?.message ?: "Erreur annulation"))
                }
            } else {
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception annulation commande: ${e.message}")
            Result.failure(e)
        }
    }
}