// file: app/src/main/java/com/example/projet/data/model/ReelModels.kt
package com.example.projet.data.model

import com.google.gson.annotations.SerializedName

// ===== CRÉATION DE REEL =====
data class CreateReelRequest(
    @SerializedName("video_url") val videoUrl: String,
    @SerializedName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerializedName("video_duration") val videoDuration: Int = 15,
    @SerializedName("caption") val caption: String,
    @SerializedName("hashtags") val hashtags: List<String>? = null,
    @SerializedName("categories") val categories: List<String>? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("visibility") val visibility: String = "public",
    @SerializedName("ai_enhanced") val aiEnhanced: Boolean = false
)

// ✅ RÉPONSE BACKEND EXACTE
data class CreateReelResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: ReelData?
)

// ===== RÉPONSES DU FEED =====
data class ReelsResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: List<ReelData>?,
    @SerializedName("pagination") val pagination: PaginationData?
)

data class UserReelsResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: UserReelsData?
)

data class UserReelsData(
    @SerializedName("user") val user: UserReelsUser?,
    @SerializedName("total") val total: Int,
    @SerializedName("reels") val reels: List<ReelData>?
)

data class UserReelsUser(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("full_name") val fullName: String?
)

data class PaginationData(
    @SerializedName("page") val page: Int,
    @SerializedName("limit") val limit: Int,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("pages") val pages: Int? = null,
    @SerializedName("has_more") val hasMore: Boolean
)

// ===== STRUCTURE REEL =====
data class ReelData(
    @SerializedName("_id") val id: String,
    @SerializedName("reel_id") val reelId: String,
    @SerializedName("video_url") val videoUrl: String,
    @SerializedName("thumbnail_url") val thumbnailUrl: String?,
    @SerializedName("video_duration") val videoDuration: Int?,
    @SerializedName("caption") val caption: String?,
    @SerializedName("hashtags") val hashtags: List<String>?,
    @SerializedName("categories") val categories: List<String>?,
    @SerializedName("location") val location: String?,
    @SerializedName("likes_count") val likesCount: Int = 0,
    @SerializedName("comments_count") val commentsCount: Int = 0,
    @SerializedName("shares_count") val sharesCount: Int = 0,
    @SerializedName("views_count") val viewsCount: Int = 0,
    @SerializedName("ai_enhanced") val aiEnhanced: Boolean? = false,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("user") val user: ReelUserData? = null,
    // ✅ État local pour l'UI
    var isLiked: Boolean = false

)

data class ReelUserData(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("full_name") val fullName: String?,
    @SerializedName("profile_picture") val profilePicture: String?,
    @SerializedName("role") val role: String?
)

// ===== LIKES =====
data class LikeResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: LikeData?
)

data class LikeData(
    @SerializedName("likes_count") val likesCount: Int,
    @SerializedName("has_liked") val hasLiked: Boolean
)

// ===== RÉPONSE UPLOAD =====
data class UploadResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: UploadData?
)

data class UploadData(
    @SerializedName("video_url") val videoUrl: String,
    @SerializedName("thumbnail_url") val thumbnailUrl: String?,
    @SerializedName("file_size") val fileSize: Long?,
    @SerializedName("mime_type") val mimeType: String?,
    @SerializedName("original_name") val originalName: String?,
    @SerializedName("video_id") val videoId: String?
)

// ===== COMMENTAIRES =====
data class AddCommentRequest(
    @SerializedName("text") val text: String,
    @SerializedName("parent_comment_id") val parentCommentId: String? = null
)

data class ShareReelRequest(
    @SerializedName("platform") val platform: String = "copy_link"
)

data class CommentResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: CommentResponseData? // Changé ici
)
// AJOUTEZ CE NOUVEAU MODÈLE :
data class CommentResponseData(
    @SerializedName("comment") val comment: CommentData?,
    @SerializedName("comments_count") val commentsCount: Int
)
data class CommentsResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: List<CommentData>?,
    @SerializedName("pagination") val pagination: PaginationData?
)

data class CommentData(
    @SerializedName("_id") val id: String,
    @SerializedName("user_id") val userId: String,
    @SerializedName("text") val text: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("user") val user: CommentUserData?
)

data class CommentUserData(
    @SerializedName("_id") val id: String,
    @SerializedName("username") val username: String,
    @SerializedName("full_name") val fullName: String?,
    @SerializedName("profile_picture") val profilePicture: String?
)



// ===== SUPPRESSION =====
data class DeleteReelResponse(
    @SerializedName("statusCode") val statusCode: Int,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: DeleteReelData?
)

data class DeleteReelData(
    @SerializedName("deletion_reason") val deletionReason: String?
)

data class AICaptionResponse(
    val statusCode: Int,
    val message: String,
    val data: AICaptionData
)

data class AICaptionData(
    val caption: String,
    val hashtags: List<String>,
    val categories: List<String>,
    val confidence: Double,
    val suggestions: List<String>
)

data class VideoAnalysisResponse(
    val statusCode: Int,
    val message: String,
    val data: VideoAnalysisData
)

data class VideoAnalysisData(
    val detectedObjects: List<String>,
    val foodItems: List<String>,
    val cookingTechniques: List<String>,
    val estimatedCuisine: String,
    val mood: String,
    val recommendedHashtags: List<String>
)
