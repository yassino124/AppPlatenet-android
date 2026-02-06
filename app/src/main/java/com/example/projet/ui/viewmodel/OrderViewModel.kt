// app/src/main/java/com/example/projet/ui/viewmodel/OrderViewModel.kt
package com.example.projet.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.projet.data.model.*
import com.example.projet.data.repository.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OrderViewModel(private val context: Context) : ViewModel() {

    private val orderRepository = OrderRepository(context)
    private val tag = "OrderViewModel"

    // ==================== COMMANDES UTILISATEUR ====================

    private val _userOrders = MutableStateFlow<List<OrderData>>(emptyList())
    val userOrders: StateFlow<List<OrderData>> = _userOrders.asStateFlow()

    private val _userOrdersLoading = MutableStateFlow(false)
    val userOrdersLoading: StateFlow<Boolean> = _userOrdersLoading.asStateFlow()

    private val _userOrdersError = MutableStateFlow<String?>(null)
    val userOrdersError: StateFlow<String?> = _userOrdersError.asStateFlow()

    // ==================== COMMANDES GÉRÉES ====================

    private val _managedOrders = MutableStateFlow<List<OrderData>>(emptyList())
    val managedOrders: StateFlow<List<OrderData>> = _managedOrders.asStateFlow()

    private val _managedOrdersLoading = MutableStateFlow(false)
    val managedOrdersLoading: StateFlow<Boolean> = _managedOrdersLoading.asStateFlow()

    private val _managedOrdersError = MutableStateFlow<String?>(null)
    val managedOrdersError: StateFlow<String?> = _managedOrdersError.asStateFlow()

    // ==================== COMMANDE DÉTAILS ====================

    private val _currentOrder = MutableStateFlow<OrderData?>(null)
    val currentOrder: StateFlow<OrderData?> = _currentOrder.asStateFlow()

    private val _currentOrderLoading = MutableStateFlow(false)
    val currentOrderLoading: StateFlow<Boolean> = _currentOrderLoading.asStateFlow()

    private val _currentOrderError = MutableStateFlow<String?>(null)
    val currentOrderError: StateFlow<String?> = _currentOrderError.asStateFlow()

    // ==================== TRACKING ====================

    private val _trackingData = MutableStateFlow<OrderTrackingData?>(null)
    val trackingData: StateFlow<OrderTrackingData?> = _trackingData.asStateFlow()

    private val _trackingLoading = MutableStateFlow(false)
    val trackingLoading: StateFlow<Boolean> = _trackingLoading.asStateFlow()

    // ==================== HISTORIQUE ====================

    private val _orderHistory = MutableStateFlow<List<OrderHistoryEvent>>(emptyList())
    val orderHistory: StateFlow<List<OrderHistoryEvent>> = _orderHistory.asStateFlow()

    private val _historyLoading = MutableStateFlow(false)
    val historyLoading: StateFlow<Boolean> = _historyLoading.asStateFlow()

    // ==================== PAIEMENT ====================

    private val _paymentIntentData = MutableStateFlow<PaymentIntentData?>(null)
    val paymentIntentData: StateFlow<PaymentIntentData?> = _paymentIntentData.asStateFlow()

    private val _paymentLoading = MutableStateFlow(false)
    val paymentLoading: StateFlow<Boolean> = _paymentLoading.asStateFlow()

    private val _paymentError = MutableStateFlow<String?>(null)
    val paymentError: StateFlow<String?> = _paymentError.asStateFlow()

    // ==================== CRÉATION ====================

    private val _createOrderLoading = MutableStateFlow(false)
    val createOrderLoading: StateFlow<Boolean> = _createOrderLoading.asStateFlow()

    private val _createOrderError = MutableStateFlow<String?>(null)
    val createOrderError: StateFlow<String?> = _createOrderError.asStateFlow()

    private val _createOrderSuccess = MutableStateFlow(false)
    val createOrderSuccess: StateFlow<Boolean> = _createOrderSuccess.asStateFlow()

    init {
        Log.d(tag, "🛒 OrderViewModel initialisé")
        loadUserOrders()
        loadManagedOrders()
    }

    // ==================== CHARGER LES COMMANDES ====================

    fun loadUserOrders() {
        viewModelScope.launch {
            try {
                Log.d(tag, "📦 Chargement des commandes utilisateur")
                _userOrdersLoading.value = true
                _userOrdersError.value = null

                val result = orderRepository.getUserOrders()

                if (result.isSuccess) {
                    _userOrders.value = result.getOrDefault(emptyList())
                    Log.d(tag, "✅ ${_userOrders.value.size} commandes utilisateur chargées")
                } else {
                    _userOrdersError.value = result.exceptionOrNull()?.message
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception chargement commandes utilisateur: ${e.message}")
                _userOrdersError.value = e.message
            } finally {
                _userOrdersLoading.value = false
            }
        }
    }

    fun loadManagedOrders() {
        viewModelScope.launch {
            try {
                Log.d(tag, "🏪 Chargement des commandes gérées")
                _managedOrdersLoading.value = true
                _managedOrdersError.value = null

                val result = orderRepository.getManagedOrders()

                if (result.isSuccess) {
                    _managedOrders.value = result.getOrDefault(emptyList())
                    Log.d(tag, "✅ ${_managedOrders.value.size} commandes gérées chargées")
                } else {
                    _managedOrdersError.value = result.exceptionOrNull()?.message
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception chargement commandes gérées: ${e.message}")
                _managedOrdersError.value = e.message
            } finally {
                _managedOrdersLoading.value = false
            }
        }
    }

    fun loadOrderDetails(orderId: String) {
        viewModelScope.launch {
            try {
                Log.d(tag, "🔍 Chargement détails commande: $orderId")
                _currentOrderLoading.value = true
                _currentOrderError.value = null

                val result = orderRepository.getOrderById(orderId)

                if (result.isSuccess) {
                    _currentOrder.value = result.getOrNull()
                    Log.d(tag, "✅ Détails commande chargés")
                } else {
                    _currentOrderError.value = result.exceptionOrNull()?.message
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception chargement détails: ${e.message}")
                _currentOrderError.value = e.message
            } finally {
                _currentOrderLoading.value = false
            }
        }
    }

    // ==================== TRACKING ====================

    fun loadOrderTracking(orderId: String) {
        viewModelScope.launch {
            try {
                _trackingLoading.value = true

                val result = orderRepository.getOrderTracking(orderId)

                if (result.isSuccess) {
                    _trackingData.value = result.getOrNull()
                    Log.d(tag, "✅ Tracking chargé")
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception tracking: ${e.message}")
            } finally {
                _trackingLoading.value = false
            }
        }
    }

    fun loadOrderHistory(orderId: String) {
        viewModelScope.launch {
            try {
                _historyLoading.value = true

                val result = orderRepository.getOrderHistory(orderId)

                if (result.isSuccess) {
                    _orderHistory.value = result.getOrDefault(emptyList())
                    Log.d(tag, "✅ Historique chargé: ${_orderHistory.value.size} événements")
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception historique: ${e.message}")
            } finally {
                _historyLoading.value = false
            }
        }
    }

    // ==================== CRÉATION ====================

    fun createOrder(
        reelId: String,
        quantity: Int,
        customerNotes: String? = null,
        paymentMethod: String = "cash"
    ) {
        viewModelScope.launch {
            try {
                Log.d(tag, "🎯 Création de commande pour reel: $reelId")
                _createOrderLoading.value = true
                _createOrderError.value = null
                _createOrderSuccess.value = false

                val result = orderRepository.createOrder(reelId, quantity, customerNotes, paymentMethod)

                if (result.isSuccess) {
                    val newOrder = result.getOrNull()
                    if (newOrder != null) {
                        Log.d(tag, "✅ Commande créée: ${newOrder.orderId}")
                        _currentOrder.value = newOrder
                        loadUserOrders()
                        _createOrderSuccess.value = true
                    } else {
                        _createOrderError.value = "Commande créée mais données manquantes"
                    }
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Erreur inconnue"
                    Log.e(tag, "❌ Erreur création commande: $error")
                    _createOrderError.value = error
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception création commande: ${e.message}")
                _createOrderError.value = e.message ?: "Erreur inconnue"
            } finally {
                _createOrderLoading.value = false
            }
        }
    }

    // ==================== PAIEMENT ====================

    fun createPaymentIntent(orderId: String) {
        viewModelScope.launch {
            try {
                Log.d(tag, "💳 Création Payment Intent")
                _paymentLoading.value = true
                _paymentError.value = null

                val result = orderRepository.createPaymentIntent(orderId)

                if (result.isSuccess) {
                    _paymentIntentData.value = result.getOrNull()
                    Log.d(tag, "✅ Payment Intent créé")
                } else {
                    _paymentError.value = result.exceptionOrNull()?.message
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception Payment Intent: ${e.message}")
                _paymentError.value = e.message
            } finally {
                _paymentLoading.value = false
            }
        }
    }

    fun confirmPayment(orderId: String, paymentIntentId: String) {
        viewModelScope.launch {
            try {
                _paymentLoading.value = true
                _paymentError.value = null

                val result = orderRepository.confirmPayment(orderId, paymentIntentId)

                if (result.isSuccess) {
                    _currentOrder.value = result.getOrNull()
                    loadUserOrders()
                    Log.d(tag, "✅ Paiement confirmé")
                } else {
                    _paymentError.value = result.exceptionOrNull()?.message
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception confirmation paiement: ${e.message}")
                _paymentError.value = e.message
            } finally {
                _paymentLoading.value = false
            }
        }
    }

    // ==================== GESTION STATUT ====================

    fun updateOrderStatus(
        orderId: String,
        status: String,
        cancellationReason: String? = null,
        estimatedPreparationTime: Int? = null,
        pickupInstructions: String? = null
    ) {
        viewModelScope.launch {
            try {
                Log.d(tag, "🔄 Mise à jour statut commande: $orderId -> $status")

                val result = orderRepository.updateOrderStatus(
                    orderId,
                    status,
                    cancellationReason,
                    estimatedPreparationTime,
                    pickupInstructions
                )

                if (result.isSuccess) {
                    Log.d(tag, "✅ Statut commande mis à jour")
                    loadManagedOrders()
                    loadUserOrders()
                } else {
                    Log.e(tag, "❌ Erreur mise à jour statut: ${result.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception mise à jour statut: ${e.message}")
            }
        }
    }

    fun cancelOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            try {
                Log.d(tag, "❌ Annulation commande: $orderId")

                val result = orderRepository.cancelOrder(orderId, reason)

                if (result.isSuccess) {
                    Log.d(tag, "✅ Commande annulée")
                    loadUserOrders()
                } else {
                    Log.e(tag, "❌ Erreur annulation: ${result.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception annulation: ${e.message}")
            }
        }
    }

    // ==================== HELPERS ====================

    fun clearCreateOrderState() {
        _createOrderSuccess.value = false
        _createOrderError.value = null
    }

    fun clearMessages() {
        _createOrderError.value = null
        _paymentError.value = null
    }

    fun refreshOrderData(orderId: String) {
        loadOrderDetails(orderId)
        loadOrderTracking(orderId)
        loadOrderHistory(orderId)
    }
}