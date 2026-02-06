// kotlin
package com.example.projet.data.model

data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
    val full_name: String, // required per Swagger
    val profile_picture: String? = null,
    val preferred_categories: List<String> = emptyList(),
    val role: String // required per Swagger
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val statusCode: Int,
    val message: String,
    val data: LoginData
)

data class LoginData(
    val access_token: String,
    val token_type: String,
    val expires_in: String,
    val user: UserData
)

data class UserData(
    val user_id: String,
    val username: String,
    val email: String,
    val full_name: String,
    val profile_picture: String?,
    val role: String,
    val account_status: String,
    val preferred_categories: List<String>
)

// Forgot Password
data class ForgotPasswordRequest(
    val email: String
)

data class ForgotPasswordResponse(
    val statusCode: Int,
    val message: String
)

// Verify Code
data class VerifyCodeRequest(
    val email: String,
    val code: String
)

data class VerifyCodeResponse(
    val statusCode: Int,
    val message: String,
    val isValid: Boolean
)

// Reset Password
data class ResetPasswordRequest(
    val email: String,
    val code: String,
    val newPassword: String
)

data class ResetPasswordResponse(
    val statusCode: Int,
    val message: String
)

// Google Sign Up
data class GoogleSignUpRequest(
    val googleToken: String,
    val full_name: String,
    val username: String
)

// Google Sign In
data class GoogleSignInRequest(
    val googleToken: String
)

// Google Auth (unifié)
data class GoogleAuthRequest(
    val googleToken: String,
    val full_name: String? = null,
    val username: String? = null
)

// Profile
data class ProfileResponse(
    val statusCode: Int,
    val message: String,
    val data: ProfileData
)

data class ProfileData(
    val user_id: String,
    val username: String,
    val email: String,
    val full_name: String,
    val profile_picture: String?,
    val role: String,
    val account_status: String,
    val preferred_categories: List<String>?,
    val bio: String? = null
)

// Search Users
data class SearchUsersResponse(
    val statusCode: Int,
    val message: String,
    val data: List<SearchUserData>
)

data class SearchUserData(
    val user_id: String,
    val username: String,
    val full_name: String,
    val profile_picture: String?,
    val role: String? = null,
    val account_status: String? = null,
    val bio: String? = null
)

// Chefs Response
data class ChefsResponse(
    val statusCode: Int,
    val message: String,
    val data: List<SearchUserData>,
    val total: Int
)

// Avatars Response
data class AvatarsResponse(
    val statusCode: Int,
    val message: String,
    val data: AvatarsData
)

data class AvatarsData(
    val total: Int,
    val avatars: List<AvatarItem>
)

data class AvatarItem(
    val filename: String,
    val path: String
)

// Select Avatar Request
data class SelectAvatarRequest(
    val filename: String
)

// Set Profile Picture Request
data class SetProfilePictureRequest(
    val default_image: String? = null, // p2, p3, p4, p5
    val external_url: String? = null
)
// Restaurant List Item - Matches backend Restaurant schema from GET /restaurants
data class Restaurant(
    val _id: String? = null,
    val id: String,
    val name: String,
    val address: String,
    val description: String?,
    val photos: List<String>?,
    val ownerId: String,
    val ownerUsername: String?,
    val rating: Double,
    val reviews: List<String>?,
    val menu: List<DishData>?,
    val reels: List<String>?
)

// Restaurant Creation - Matches backend CreateRestaurantDto
data class CreateRestaurantRequest(
    val name: String,
    val address: String, // From Google Maps selection
    val description: String?,
    val photo: String, // Filename like "res1.jpg"
    val menu: List<CreateRestaurantDish>? // Nested dishes (CreateDishDto in backend)
) {
    // Nested class matching backend CreateDishDto
    data class CreateRestaurantDish(
        val name: String,
        val description: String?,
        val price: Double?,
        val image: String? // Filename like "dish1.jpg"
    )
}

data class CreateRestaurantResponse(
    val id: String,
    val name: String,
    val address: String,
    val description: String,
    val photos: List<String>,
    val ownerId: String,
    val ownerUsername: String,
    val rating: Double,
    val reviews: List<String>,
    val menu: List<DishData>,
    val reels: List<String>
)

data class DishData(
    val id: String,
    val name: String,
    val description: String?,
    val price: Double?,
    val image: String?
)

// Restaurant Detail Response (from GET /restaurants/{id})
data class RestaurantDetailResponse(
    val _id: String,
    val id: String,
    val name: String,
    val address: String,
    val description: String?,
    val photos: List<String>,
    val ownerId: String,
    val ownerUsername: String,
    val rating: Double,
    val reviews: List<ReviewData>,
    val menu: List<DishData>,
    val reels: List<String>
)

// Restaurant Details Response (from GET /restaurants/{id}/details)
// Reviews are strings in format: "reviewId|userId|rating|comment"
data class RestaurantDetailsResponse(
    val id: String,
    val name: String,
    val address: String,
    val description: String?,
    val photo: String?,
    val photos: List<String>?,
    val predefinedPhoto: String?,
    val ownerId: String,
    val ownerUsername: String,
    val rating: Double,
    val reviews: List<String>, // Format: "reviewId|userId|rating|comment"
    val menu: List<DishData>,
    val reels: List<String>,
    val tags: List<String>? = null // Tags du restaurant
)

// ------- Global dishes list (from GET /restaurants/dishes/all) -------
data class AllDishesItem(
    val restaurantId: String,
    val restaurantName: String,
    val dishId: String,
    val name: String,
    val description: String?,
    val price: Double?,
    val image: String?
)

// ------- Dish recipe (from GET /restaurants/dishes/{dishId}/recipe) -------
data class DishRecipeResponse(
    val dishId: String,
    val dishName: String,
    val steps: List<String>
)

data class ReviewData(
    val _id: String,
    val userId: String,
    val username: String,
    val userPhoto: String?,
    val rating: Double,
    val comment: String,
    val createdAt: String
)

data class UserRestaurantsResponse(
    val statusCode: Int,
    val message: String,
    val data: UserRestaurantsData?
)

data class UserRestaurantsData(
    val user: UserReelsUser?,
    val total: Int,
    val restaurants: List<Restaurant>?
)

data class UserNameResponse(
    val statusCode: Int,
    val message: String,
    val data: UserNameData
)

data class UserNameData(
    val user_id: String,
    val username: String?,
    val full_name: String?
)

// Add Review Request
data class AddReviewRequest(
    val rating: Double,
    val comment: String
)

// Add Review Response (from POST /restaurants/{id}/reviews)
data class AddReviewResponse(
    val message: String,
    val reviewId: String,
    val userId: String,
    val newRating: Double
)

// Restaurant Address Response (from GET /restaurants/{id}/adresse)
data class RestaurantAddressResponse(
    val address: String
)

data class RestaurantTagsResponse(
    val restaurantId: String? = null,
    val restaurantName: String? = null,
    val tags: List<String>? = null,
    val count: Int? = null
)

// Recommended Restaurant Item (from GET /restaurants/recommended)
data class RecommendedRestaurantItem(
    val id: String,
    val tag: String // "hot", "average", or "cold"
)

// Suggest Dish Name Response (from POST /restaurants/suggest-dish-name)
data class SuggestDishNameResponse(
    val suggestions: List<String>,
    val count: Int
)

// Daily culinary news item (from GET /restaurants/daily-news)
data class DailyCulinaryNewsItem(
    val title: String,
    val imageUrl: String,
    val description: String
)

// --------- Restaurant AI Chatbot DTOs (POST /restaurants/chatbot) ---------

data class RestaurantChatbotRequest(
    val peopleCount: Int? = null,
    val profile: String? = null,
    val budget: String? = null,
    val availability: String? = null,
    val cuisine: String? = null,
    val dietaryRestrictions: String? = null
)

data class RestaurantChatbotContext(
    val peopleCount: Int? = null,
    val profile: String? = null,
    val budget: String? = null,
    val availability: String? = null,
    val cuisine: String? = null,
    val dietaryRestrictions: String? = null
)

data class RestaurantChatbotMenuSuggestion(
    val name: String,
    val price: Double?
)

data class RestaurantChatbotRecommendation(
    val id: String,
    val name: String,
    val matchReason: String,
    val menuSuggestions: List<RestaurantChatbotMenuSuggestion>,
    val estimatedCostPerPerson: String?,
    val availabilityNote: String?,
    val friendlyMessage: String?
)

data class RestaurantChatbotResponse(
    val status: String,
    val step: String?,
    val question: String?,
    val context: RestaurantChatbotContext?,
    val recommendations: List<RestaurantChatbotRecommendation>?,
    val message: String?
)

// --------- Daily Culinary Quiz (GET /restaurants/quiz/daily) ---------

data class QuizQuestion(
    val id: String,
    val question: String,
    val imageUrl: String,
    val options: List<String>,
    val correctAnswer: Int, // Index de la bonne réponse (0-3)
    val explanation: String,
    val difficulty: String, // "easy", "medium", "hard"
    val category: String
)

data class DailyQuizResponse(
    val quiz: List<QuizQuestion>,
    val count: Int,
    val date: String
)

// --------- Culinary Trends by City (GET /restaurants/trends/{city}) ---------

data class CulinaryTrendItem(
    val title: String,
    val description: String,
    val category: String,
    val popularity: String // "high", "medium", "emerging"
)

data class PopularDishItem(
    val name: String,
    val description: String
)

data class RestaurantTypeItem(
    val description: String
)

data class CulinaryTrendsResponse(
    val city: String,
    val cityImageUrl: String?,
    val trends: List<CulinaryTrendItem>,
    val popularDishes: List<PopularDishItem>,
    val restaurantTypes: List<RestaurantTypeItem>,
    val summary: String
)
// --------- Messagerie (POST /api/messagerie/send, GET /api/messagerie/read) ---------

data class SendMessageRequest(
    val recipient_id: String,
    val content: String,
    val attachments: List<String>? = null,
    val reply_to_message_id: String? = null
)

data class MessageResponse(
    val message_id: String,
    val conversation_id: String,
    val sender_id: String,
    val sender_type: String, // "user" or "restaurant"
    val content: String,
    val status: String, // "sent", "delivered", "read"
    val attachments: List<String>? = null,
    val is_edited: Boolean = false,
    val is_deleted: Boolean = false,
    val reply_to_message_id: String? = null,
    val created_at: String,
    val updated_at: String
)

data class SendMessageResponse(
    val statusCode: Int,
    val message: String,
    val data: MessageResponse
)

data class ReadMessagesResponse(
    val statusCode: Int,
    val message: String,
    val data: List<MessageResponse>,
    val count: Int
)

// Nouveau modèle pour la liste des conversations
data class ConversationListItem(
    val conversation_id: String,
    val participant_id: String,
    val participant_type: String, // "user" or "restaurant"
    val participant_name: String,
    val participant_username: String? = null,
    val participant_image: String? = null,
    val last_message_content: String? = null,
    val last_message_at: String? = null,
    val unread_count: Int
)

data class GetAllConversationsResponse(
    val statusCode: Int,
    val message: String,
    val data: List<ConversationListItem>,
    val count: Int
)

// Nouveau modèle pour une conversation avec ses messages
data class GetConversationResponse(
    val statusCode: Int,
    val message: String,
    val data: ConversationData,
    val message_count: Int
)

data class ConversationData(
    val conversation_id: String,
    val messages: List<MessageResponse>
)