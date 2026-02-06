package com.example.projet.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.projet.data.model.OrderData
import com.example.projet.data.repository.OrderRepository
import com.example.projet.websocket.OrderWebSocketManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class OrderTrackingViewModel(context: Context) : ViewModel() {
    private val tag = "OrderTrackingViewModel"

    private val orderRepository = OrderRepository(context)
    private val webSocketManager = OrderWebSocketManager()

    // État actuel de la commande
    private val _currentOrder = MutableStateFlow<OrderData?>(null)
    val currentOrder: StateFlow<OrderData?> = _currentOrder

    // Connexion WebSocket
    val isConnected = webSocketManager.isConnected
    val orderStatus = webSocketManager.orderStatus
    val lastMessage = webSocketManager.lastMessage

    // État de l'UI
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun startTracking(orderId: String, userId: String, token: String) {
        Log.d(tag, "🎯 Démarrage tracking commande: $orderId")

        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null

                // 1. Charger les détails de la commande
                loadOrderDetails(orderId)

                // 2. Connecter WebSocket
                webSocketManager.connect(userId, token)
                webSocketManager.joinUserRoom(userId)

                Log.d(tag, "✅ Tracking démarré pour: $orderId")
            } catch (e: Exception) {
                Log.e(tag, "❌ Erreur démarrage tracking: ${e.message}")
                _error.value = "Erreur démarrage tracking: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun loadOrderDetails(orderId: String) {
        try {
            val result = orderRepository.getOrderById(orderId)
            if (result.isSuccess) {
                _currentOrder.value = result.getOrNull()
                Log.d(tag, "✅ Détails commande chargés: ${_currentOrder.value?.orderId}")
            } else {
                throw Exception(result.exceptionOrNull()?.message ?: "Erreur chargement commande")
            }
        } catch (e: Exception) {
            Log.e(tag, "❌ Erreur chargement détails: ${e.message}")
            throw e
        }
    }

    fun refreshOrderData(orderId: String) {
        viewModelScope.launch {
            try {
                loadOrderDetails(orderId)
            } catch (e: Exception) {
                Log.e(tag, "❌ Erreur rafraîchissement: ${e.message}")
            }
        }
    }

    fun cancelOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                val result = orderRepository.cancelOrder(orderId, reason)
                if (result.isSuccess) {
                    Log.d(tag, "✅ Commande annulée: $orderId")
                    refreshOrderData(orderId)
                } else {
                    _error.value = result.exceptionOrNull()?.message
                }
            } catch (e: Exception) {
                Log.e(tag, "❌ Erreur annulation: ${e.message}")
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun markAsCompleted(orderId: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                // Implémenter la confirmation de récupération
                Log.d(tag, "✅ Commande marquée comme récupérée: $orderId")
                refreshOrderData(orderId)
            } catch (e: Exception) {
                Log.e(tag, "❌ Erreur marquage complété: ${e.message}")
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        webSocketManager.disconnect()
        Log.d(tag, "🧹 OrderTrackingViewModel nettoyé")
    }
}