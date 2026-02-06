// file: app/src/main/java/com/example/projet/data/remote/ApiService.kt
package com.example.projet.data.remote

import com.example.projet.data.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // ✅ CORRECTION 1: Register avec un seul champ preferred_categories
    @Multipart
    @POST("auth/register")
    suspend fun register(
        @Part("username") username: RequestBody,
        @Part("email") email: RequestBody,
        @Part("password") password: RequestBody,
        @Part("full_name") fullName: RequestBody,
        @Part("role") role: RequestBody,
        @Part profile_picture: MultipartBody.Part? = null,
        @Part("preferred_categories") preferred_categories: RequestBody? = null
    ): Response<LoginResponse>

    @POST("auth/register")
    suspend fun registerJson(@Body request: RegisterRequest): Response<LoginResponse>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ForgotPasswordResponse>

    @POST("auth/verify-code")
    suspend fun verifyCode(@Body request: VerifyCodeRequest): Response<VerifyCodeResponse>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<ResetPasswordResponse>

    @POST("auth/google-signup")
    suspend fun googleSignUp(@Body request: GoogleSignUpRequest): Response<LoginResponse>

    @POST("auth/google-signin")
    suspend fun googleSignIn(@Body request: GoogleSignInRequest): Response<LoginResponse>

    @POST("auth/google/mobile")
    suspend fun googleAuth(@Body request: GoogleAuthRequest): Response<LoginResponse>

    // User Profile
    @GET("users/profile")
    suspend fun getProfile(): Response<ProfileResponse>

    @GET("users/search")
    suspend fun searchUsers(@Query("q") query: String): Response<SearchUsersResponse>

    @GET("users/chefs")
    suspend fun getChefs(
        @Query("limit") limit: Int? = null,
        @Query("skip") skip: Int = 0
    ): Response<ChefsResponse>

    @GET("users/avatars")
    suspend fun getAvatars(): Response<AvatarsResponse>

    @Multipart
    @PUT("users/profile")
    suspend fun updateProfile(
        @Part("full_name") fullName: RequestBody?,
        @Part("bio") bio: RequestBody?
    ): Response<ProfileResponse>

    @Multipart
    @PATCH("users/profile/avatar")
    suspend fun updateAvatar(@Part avatar: MultipartBody.Part): Response<ProfileResponse>

    // Set Profile Picture (default image or external URL)
    @PATCH("users/profile/picture")
    suspend fun setProfilePicture(@Body request: SetProfilePictureRequest): Response<ProfileResponse>

    // ==================== UPLOAD ENDPOINTS ====================

    // ✅ Upload de vidéo
    @Multipart
    @POST("api/upload/video")
    suspend fun uploadVideo(
        @Part video: MultipartBody.Part
    ): Response<UploadResponse>

    // ✅ Upload de thumbnail
    @Multipart
    @POST("api/upload/thumbnail")
    suspend fun uploadThumbnail(
        @Part thumbnail: MultipartBody.Part
    ): Response<UploadResponse>

    // ==================== REELS ENDPOINTS ====================

    // ✅ Créer un reel (JSON body, pas multipart)
    @POST("api/reels")
    suspend fun createReel(
        @Body request: CreateReelRequest
    ): Response<CreateReelResponse>

    // ✅ Feed "For You"
    @GET("api/reels/for-you")
    suspend fun getForYouFeed(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10
    ): Response<ReelsResponse>

    // ✅ Reels tendance
    @GET("api/reels/trending")
    suspend fun getTrendingReels(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10,
        @Query("location") location: String? = null
    ): Response<ReelsResponse>

    // ✅ Reels par catégorie
    @GET("api/reels/category/{category}")
    suspend fun getReelsByCategory(
        @Path("category") category: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10
    ): Response<ReelsResponse>

    // ✅ Mes reels
    @GET("api/reels/user/my-reels")
    suspend fun getMyReels(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10,
        @Query("include_archived") includeArchived: Boolean = false
    ): Response<ReelsResponse>

    @GET("users/{userId}/reels")
    suspend fun getReelsByUser(
        @Path("userId") userId: String
    ): Response<UserReelsResponse>

    @GET("users/{userId}/restaurants")
    suspend fun getRestaurantsByUser(
        @Path("userId") userId: String
    ): Response<UserRestaurantsResponse>

    // ✅ Reel par ID
    @GET("api/reels/{reelId}")
    suspend fun getReelById(@Path("reelId") reelId: String): Response<CreateReelResponse>

    // ==================== LIKES ====================

    // ✅ Liker un reel
    @POST("api/reels/{reelId}/like")
    suspend fun likeReel(@Path("reelId") reelId: String): Response<LikeResponse>

    // ✅ Enlever le like
    @POST("api/reels/{reelId}/unlike")
    suspend fun unlikeReel(@Path("reelId") reelId: String): Response<LikeResponse>

    // ✅ Statut du like
    @GET("api/reels/{reelId}/like-status")
    suspend fun getLikeStatus(@Path("reelId") reelId: String): Response<LikeResponse>

    // ✅ Liste des utilisateurs qui ont liké
    @GET("api/reels/{reelId}/likes")
    suspend fun getReelLikes(
        @Path("reelId") reelId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10
    ): Response<ReelsResponse>

    // ==================== COMMENTAIRES ====================

    @POST("api/reels/{reelId}/comments")
    suspend fun addComment(
        @Path("reelId") reelId: String,
        @Body request: AddCommentRequest
    ): Response<CommentResponse>

    @GET("api/reels/{reelId}/comments")
    suspend fun getReelComments(
        @Path("reelId") reelId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10
    ): Response<CommentsResponse>
    @DELETE("api/reels/{reelId}/comments/{commentId}")
    suspend fun deleteComment(
        @Path("reelId") reelId: String,
        @Path("commentId") commentId: String
    ): Response<CommentResponse>

    // ==================== ACTIONS ====================

    // ✅ Mettre à jour un reel
    @PUT("api/reels/{reelId}")
    suspend fun updateReel(
        @Path("reelId") reelId: String,
        @Body request: CreateReelRequest
    ): Response<CreateReelResponse>

    // ✅ Supprimer un reel
    @DELETE("api/reels/{reelId}")
    suspend fun deleteReel(@Path("reelId") reelId: String): Response<DeleteReelResponse>

    // ✅ Archiver un reel
    @POST("api/reels/{reelId}/archive")
    suspend fun archiveReel(@Path("reelId") reelId: String): Response<DeleteReelResponse>

    // ✅ Restaurer un reel
    @POST("api/reels/{reelId}/restore")
    suspend fun restoreReel(@Path("reelId") reelId: String): Response<DeleteReelResponse>

    /* -------------------- RESTAURANTS -------------------- */

    @GET("restaurants")
    suspend fun getRestaurants(): Response<List<Restaurant>>

    @GET("restaurants/{id}")
    suspend fun getRestaurantById(@Path("id") id: String): Response<RestaurantDetailResponse>

    @GET("restaurants/{id}/details")
    suspend fun getRestaurantDetails(@Path("id") id: String): Response<RestaurantDetailsResponse>

    @GET("restaurants/{id}/adresse")
    suspend fun getRestaurantAddress(@Path("id") id: String): Response<RestaurantAddressResponse>

    @POST("restaurants/{id}/generate-tags")
    suspend fun generateRestaurantTags(@Path("id") id: String): Response<RestaurantTagsResponse>

    @GET("restaurants/recommended")
    suspend fun getRecommendedRestaurants(): Response<List<RecommendedRestaurantItem>>

    // Daily culinary news (10 items, Gemini)
    @GET("restaurants/daily-news")
    suspend fun getDailyCulinaryNews(): Response<List<DailyCulinaryNewsItem>>

    // Daily culinary quiz (10 questions, Gemini)
    @GET("restaurants/quiz/daily")
    suspend fun getDailyCulinaryQuiz(): Response<DailyQuizResponse>

    // Culinary trends by city (Gemini AI)
    @GET("restaurants/trends/{city}")
    suspend fun getCulinaryTrendsByCity(
        @Path("city") city: String
    ): Response<CulinaryTrendsResponse>

    // Restaurant recommendations chatbot (Gemini)
    @POST("restaurants/chatbot")
    suspend fun restaurantChatbot(
        @Body request: RestaurantChatbotRequest
    ): Response<RestaurantChatbotResponse>

    @Multipart
    @POST("restaurants")
    suspend fun createRestaurantMultipart(
        @Part photo: MultipartBody.Part?,
        @Part("name") name: RequestBody,
        @Part("address") address: RequestBody,
        @Part("description") description: RequestBody? = null,
        @Part("menu") menu: RequestBody? = null
    ): Response<CreateRestaurantResponse>

    @POST("restaurants/{id}/reviews")
    suspend fun addReview(
        @Path("id") restaurantId: String,
        @Body request: AddReviewRequest
    ): Response<AddReviewResponse>

    // ------- Dishes (global) -------
    @GET("restaurants/dishes/all")
    suspend fun getAllDishes(): Response<List<AllDishesItem>>
    @Multipart
    @POST("restaurants/{id}/menu")
    suspend fun addDishWithImage(
        @Path("id") restaurantId: String,
        @Part image: MultipartBody.Part?,
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody? = null,
        @Part("price") price: RequestBody? = null
    ): Response<AddDishResponse>

    data class AddDishResponse(
        val message: String,
        val dish: DishDetail
    )
    data class DishDetail(
        val id: String,
        val name: String,
        val description: String?,
        val price: Double?,
        val image: String?
    )

    data class DishNameSuggestionResponse(
        val suggestions: List<String>
    )
    @GET("restaurants/dishes/{dishId}/recipe")
    suspend fun getDishRecipe(
        @Path("dishId") dishId: String
    ): Response<DishRecipeResponse>

    // Suggest dish name with Gemini AI
    @Multipart
    @POST("restaurants/suggest-dish-name")
    suspend fun suggestDishName(
        @Part image: MultipartBody.Part? = null,
        @Part("imageUrl") imageUrl: RequestBody? = null
    ): Response<SuggestDishNameResponse>


    @GET("users/{id}/name")
    suspend fun getUserNameById(
        @Path("id") userId: String
    ): Response<UserNameResponse>

    @Multipart
    @POST("ai/generate-caption")
    suspend fun generateCaption(
        @Part video: MultipartBody.Part,
        @Part("options") options: RequestBody? = null
    ): Response<AICaptionResponse>

    @Multipart
    @POST("ai/analyze-video")
    suspend fun analyzeVideoContent(
        @Part video: MultipartBody.Part
    ): Response<VideoAnalysisResponse>

    // ==================== COMMANDES ====================
    @POST("api/orders")
    suspend fun createOrder(@Body request: CreateOrderRequest): Response<CreateOrderResponse>

    @GET("api/orders/my-orders")
    suspend fun getUserOrders(): Response<OrderResponse>

    @GET("api/orders/managed-orders")
    suspend fun getManagedOrders(): Response<OrderResponse>

    @GET("api/orders/stats")
    suspend fun getOrderStats(): Response<Any> // Adaptez selon votre réponse

    @GET("api/orders/{orderId}")
    suspend fun getOrderById(@Path("orderId") orderId: String): Response<CreateOrderResponse>

    @PUT("api/orders/{orderId}/status")
    suspend fun updateOrderStatus(
        @Path("orderId") orderId: String,
        @Body request: UpdateOrderStatusRequest
    ): Response<CreateOrderResponse>

    @PUT("api/orders/{orderId}/complete")
    suspend fun markOrderAsCompleted(@Path("orderId") orderId: String): Response<CreateOrderResponse>

    @DELETE("api/orders/{orderId}/cancel")
    suspend fun cancelOrder(
        @Path("orderId") orderId: String,
        @Body request: CancelOrderRequest
    ): Response<CreateOrderResponse>

    @PUT("api/orders/{orderId}/cancel-by-restaurant")
    suspend fun cancelOrderByRestaurant(
        @Path("orderId") orderId: String,
        @Body request: CancelOrderRequest
    ): Response<CreateOrderResponse>

    // ==================== MESSAGES ====================
    @GET("api/messages/inbox")
    suspend fun getMessages(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<MessagesResponse>

    @GET("api/messages/unread-count")
    suspend fun getUnreadCount(): Response<UnreadCountResponse>

    @PUT("api/messages/{messageId}/read")
    suspend fun markAsRead(@Path("messageId") messageId: String): Response<Any>

    @PUT("api/messages/read-all")
    suspend fun markAllAsRead(): Response<Any>

    @DELETE("api/messages/{messageId}")
    suspend fun deleteMessage(@Path("messageId") messageId: String): Response<Any>

    // ==================== PAIEMENT COMMANDES ====================
    @POST("api/orders/{orderId}/create-payment-intent")
    suspend fun createOrderPaymentIntent(
        @Path("orderId") orderId: String
    ): Response<PaymentIntentResponse>

    @POST("api/orders/{orderId}/confirm-payment")
    suspend fun confirmOrderPayment(
        @Path("orderId") orderId: String,
        @Body request: ConfirmPaymentRequest
    ): Response<CreateOrderResponse>

    // ==================== ACCEPTATION COMMANDES ====================
    @PUT("api/orders/{orderId}/accept")
    suspend fun acceptOrder(
        @Path("orderId") orderId: String,
        @Body request: AcceptOrderRequest
    ): Response<CreateOrderResponse>

    @PUT("api/orders/{orderId}/reject")
    suspend fun rejectOrder(
        @Path("orderId") orderId: String,
        @Body request: CancelOrderRequest
    ): Response<CreateOrderResponse>

    // ==================== TRACKING COMMANDES ====================
    @GET("api/orders/{orderId}/tracking")
    suspend fun getOrderTracking(
        @Path("orderId") orderId: String
    ): Response<OrderTrackingResponse>

    @GET("api/orders/{orderId}/history")
    suspend fun getOrderHistory(
        @Path("orderId") orderId: String
    ): Response<OrderHistoryResponse>

    // ==================== MESSAGES ====================


    // ==================== MESSAGERIE (Nouveau système) ====================
    @POST("api/messagerie/send")
    suspend fun sendMessage(@Body request: SendMessageRequest): Response<SendMessageResponse>

    @GET("api/messagerie/conversations")
    suspend fun getAllConversations(): Response<GetAllConversationsResponse>

    @GET("api/messagerie/conversation")
    suspend fun getConversation(@Query("participant_id") participantId: String): Response<GetConversationResponse>
    // ==================== SHARE ====================


}