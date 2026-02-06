// app/src/main/java/com/example/projet/data/model/OrderModels.kt
package com.example.projet.data.model

import com.google.gson.annotations.SerializedName

// ===== COMMANDES =====
data class CreateOrderRequest(
    @SerializedName("reel_id") val reelId: String,
    @SerializedName("quantity") val quantity: Int,
    @SerializedName("customer_notes") val customerNotes: String? = null,
    @SerializedName("payment_method") val paymentMethod: String? = "cash" // ← AJOUTER
)

data class CreateOrderResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: OrderData?
)

data class OrderResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: List<OrderData>?
)

data class OrderData(
    @SerializedName("_id") val id: String,
    @SerializedName("order_id") val orderId: String,
    @SerializedName("user_id") val userId: Any?,  // ✅ Temporaire pour debug
    @SerializedName("reel_id") val reelId: Any?,
    @SerializedName("restaurant_id") val restaurantId: Any?,  // ✅ Temporaire
    @SerializedName("dish_name") val dishName: String,
    @SerializedName("quantity") val quantity: Int,
    @SerializedName("total_price") val totalPrice: Double,
    @SerializedName("status") val status: String,
    @SerializedName("customer_notes") val customerNotes: String?,
    @SerializedName("estimated_preparation_time") val estimatedPreparationTime: Int?,
    @SerializedName("pickup_instructions") val pickupInstructions: String?,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("user") val user: OrderUserData?,
    @SerializedName("reel") val reel: OrderReelData?,
    @SerializedName("restaurant") val restaurant: OrderRestaurantData?
)

data class OrderUserData(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("full_name") val fullName: String?,
    @SerializedName("profile_picture") val profilePicture: String?,
    @SerializedName("phone_number") val phoneNumber: String?
)

data class OrderReelData(
    @SerializedName("reel_id") val reelId: String,
    @SerializedName("video_url") val videoUrl: String,
    @SerializedName("thumbnail_url") val thumbnailUrl: String?,
    @SerializedName("caption") val caption: String
)

data class OrderRestaurantData(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("full_name") val fullName: String?,
    @SerializedName("profile_picture") val profilePicture: String?,
    @SerializedName("phone_number") val phoneNumber: String?
)

data class UpdateOrderStatusRequest(
    @SerializedName("status") val status: String,
    @SerializedName("cancellation_reason") val cancellationReason: String? = null,
    @SerializedName("estimated_preparation_time") val estimatedPreparationTime: Int? = null,
    @SerializedName("pickup_instructions") val pickupInstructions: String? = null
)

data class CancelOrderRequest(
    @SerializedName("reason") val reason: String
)

// ===== MESSAGES =====
data class MessagesResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: MessagesData?
)

data class MessagesData(
    @SerializedName("messages") val messages: List<MessageData>,
    @SerializedName("pagination") val pagination: PaginationData
)

data class MessageData(
    @SerializedName("_id") val id: String,
    @SerializedName("message_id") val messageId: String,
    @SerializedName("recipient_id") val recipientId: Any?,
    @SerializedName("sender_id") val senderId: Any?,
    @SerializedName("order_id") val orderId: Any?,
    @SerializedName("message_type") val messageType: String,
    @SerializedName("title") val title: String,
    @SerializedName("content") val content: String,
    @SerializedName("is_read") val isRead: Boolean,
    @SerializedName("read_at") val readAt: String?,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("sender") val sender: MessageSenderData?,
    @SerializedName("order") val order: MessageOrderData?
)

data class MessageSenderData(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("full_name") val fullName: String?,
    @SerializedName("profile_picture") val profilePicture: String?
)

data class MessageOrderData(
    @SerializedName("order_id") val orderId: String,
    @SerializedName("dish_name") val dishName: String,
    @SerializedName("quantity") val quantity: Int,
    @SerializedName("status") val status: String
)

data class UnreadCountResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: UnreadCountData
)

data class UnreadCountData(
    @SerializedName("unread_count") val unreadCount: Int
)
// Paiement
data class PaymentIntentResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: PaymentIntentData?
)

data class PaymentIntentData(
    @SerializedName("client_secret") val clientSecret: String,
    @SerializedName("payment_intent_id") val paymentIntentId: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("currency") val currency: String,
    @SerializedName("order_id") val orderId: String,
    @SerializedName("status") val status: String
)

data class ConfirmPaymentRequest(
    @SerializedName("payment_intent_id") val paymentIntentId: String
)

// Acceptation commande
data class AcceptOrderRequest(
    @SerializedName("estimated_preparation_time") val estimatedPreparationTime: Int? = null,
    @SerializedName("acceptance_notes") val acceptanceNotes: String? = null
)

// Tracking
data class OrderTrackingResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: OrderTrackingData?
)

data class OrderTrackingData(
    @SerializedName("order_id") val orderId: String,
    @SerializedName("current_status") val currentStatus: String,
    @SerializedName("websocket_config") val websocketConfig: WebSocketConfig,
    @SerializedName("estimated_timeline") val estimatedTimeline: EstimatedTimeline,
    @SerializedName("last_updated") val lastUpdated: String
)

data class WebSocketConfig(
    @SerializedName("room") val room: String,
    @SerializedName("events") val events: List<String>,
    @SerializedName("endpoint") val endpoint: String
)

data class EstimatedTimeline(
    @SerializedName("next") val next: String,
    @SerializedName("estimated") val estimated: String
)

// Historique
data class OrderHistoryResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: OrderHistoryData?
)

data class OrderHistoryData(
    @SerializedName("order_id") val orderId: String,
    @SerializedName("history") val history: List<OrderHistoryEvent>,
    @SerializedName("total_status_changes") val totalStatusChanges: Int
)

data class OrderHistoryEvent(
    @SerializedName("status") val status: String,
    @SerializedName("timestamp") val timestamp: String,
    @SerializedName("description") val description: String
)