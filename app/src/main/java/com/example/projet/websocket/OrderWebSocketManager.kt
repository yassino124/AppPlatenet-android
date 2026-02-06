package com.example.projet.websocket

import android.util.Log
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.*
import okio.ByteString
import java.util.concurrent.TimeUnit

class OrderWebSocketManager {
    private val tag = "OrderWebSocketManager"

    private var webSocket: WebSocket? = null
    private val client = OkHttpClient.Builder()
        .readTimeout(3, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    // États observables
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected

    private val _orderStatus = MutableStateFlow("")
    val orderStatus: StateFlow<String> = _orderStatus

    private val _lastMessage = MutableStateFlow("")
    val lastMessage: StateFlow<String> = _lastMessage

    fun connect(userId: String, token: String) {
        try {
            Log.d(tag, "🔌 Connexion WebSocket pour user: $userId")

            val request = Request.Builder()
                .url("ws://10.0.2.2:3000/orders") // ✅ Localhost Android
                .addHeader("Authorization", "Bearer $token")
                .addHeader("X-User-ID", userId)
                .addHeader("Upgrade", "websocket")
                .addHeader("Connection", "Upgrade")
                .build()

            webSocket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    Log.d(tag, "✅ WebSocket connecté")
                    _isConnected.value = true

                    // Envoyer handshake d'authentification
                    val handshake = mapOf(
                        "type" to "auth",
                        "token" to token,
                        "userId" to userId
                    )
                    sendMessage(Gson().toJson(handshake))
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    Log.d(tag, "📨 Message reçu: $text")
                    _lastMessage.value = text
                    handleWebSocketMessage(text)
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    onMessage(webSocket, bytes.utf8())
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    Log.d(tag, "🔌 Fermeture WebSocket: $reason")
                    _isConnected.value = false
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    Log.d(tag, "❌ WebSocket fermé: $reason")
                    _isConnected.value = false
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    Log.e(tag, "💥 Erreur WebSocket: ${t.message}")
                    _isConnected.value = false

                    // Tentative de reconnexion
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        connect(userId, token)
                    }, 3000)
                }
            })
        } catch (e: Exception) {
            Log.e(tag, "❌ Erreur connexion WebSocket: ${e.message}")
        }
    }

    fun joinUserRoom(userId: String) {
        val joinMessage = mapOf(
            "type" to "join_user_room",
            "userId" to userId
        )
        sendMessage(Gson().toJson(joinMessage))
        Log.d(tag, "👤 Rejoindre room user: $userId")
    }

    fun joinRestaurantRoom(restaurantId: String) {
        val joinMessage = mapOf(
            "type" to "join_restaurant_room",
            "restaurantId" to restaurantId
        )
        sendMessage(Gson().toJson(joinMessage))
        Log.d(tag, "🏪 Rejoindre room restaurant: $restaurantId")
    }

    private fun sendMessage(message: String) {
        try {
            webSocket?.send(message)
            Log.d(tag, "📤 Message envoyé: $message")
        } catch (e: Exception) {
            Log.e(tag, "❌ Erreur envoi message: ${e.message}")
        }
    }

    private fun handleWebSocketMessage(message: String) {
        try {
            val json = Gson().fromJson(message, Map::class.java)

            when (json["event"] as? String) {
                "order_status_updated" -> handleOrderStatusUpdate(json)
                "order_accepted" -> handleOrderAccepted(json)
                "order_preparing" -> handleOrderPreparing(json)
                "order_ready" -> handleOrderReady(json)
                "order_cancelled_by_restaurant" -> handleOrderCancelled(json)
                "connection_established" -> {
                    Log.d(tag, "✅ Connexion WebSocket établie")
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "❌ Erreur traitement message: ${e.message}")
        }
    }

    private fun handleOrderStatusUpdate(data: Map<*, *>) {
        val status = data["status"] as? String
        status?.let {
            _orderStatus.value = it
            Log.d(tag, "📦 Statut mis à jour: $it")
        }
    }

    private fun handleOrderAccepted(data: Map<*, *>) {
        Log.d(tag, "✅ Commande acceptée: $data")
        // Émettre un événement pour l'UI
    }

    private fun handleOrderPreparing(data: Map<*, *>) {
        Log.d(tag, "👨‍🍳 Commande en préparation: $data")
    }

    private fun handleOrderReady(data: Map<*, *>) {
        Log.d(tag, "🎉 Commande prête: $data")
    }

    private fun handleOrderCancelled(data: Map<*, *>) {
        Log.d(tag, "❌ Commande annulée: $data")
    }

    fun disconnect() {
        webSocket?.close(1000, "Déconnexion utilisateur")
        webSocket = null
        _isConnected.value = false
        Log.d(tag, "🔌 WebSocket déconnecté")
    }
}