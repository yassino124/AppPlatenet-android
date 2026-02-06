// file: app/src/main/java/com/example/projet/data/repository/ReelRepository.kt
package com.example.projet.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.projet.data.model.*
import com.example.projet.data.remote.ApiService
import com.example.projet.data.remote.RetrofitInstance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import okhttp3.MediaType
import okhttp3.RequestBody
import com.example.projet.data.model.AICaptionData

class ReelRepository(private val context: Context) {

    private val apiService: ApiService = RetrofitInstance.api
    private val tag = "ReelRepository"

    /**
     * ✅ ÉTAPE 1: Upload de la vidéo
     */
    private suspend fun uploadVideo(videoUri: Uri): Result<UploadData> {
        return try {
            Log.d(tag, "📤 Upload vidéo...")

            // Convertir Uri en File
            val videoFile = uriToFile(videoUri)
            if (!videoFile.exists()) {
                return Result.failure(Exception("Fichier vidéo introuvable"))
            }

            Log.d(tag, "📦 Taille du fichier: ${videoFile.length() / 1024 / 1024}MB")

            // Créer le MultipartBody.Part
            val videoRequestBody = videoFile.asRequestBody("video/*".toMediaType())
            val videoPart = MultipartBody.Part.createFormData(
                "file", // ✅ Nom attendu par le backend
                videoFile.name,
                videoRequestBody
            )

            // Appel API d'upload
            val response = apiService.uploadVideo(videoPart)

            if (response.isSuccessful) {
                val uploadResponse = response.body()
                if (uploadResponse != null && uploadResponse.statusCode == 200) {
                    val uploadData = uploadResponse.data
                    if (uploadData != null) {
                        Log.d(tag, "✅ Vidéo uploadée: ${uploadData.videoUrl}")
                        Result.success(uploadData)
                    } else {
                        Result.failure(Exception("Données d'upload vides"))
                    }
                } else {
                    Result.failure(Exception(uploadResponse?.message ?: "Erreur upload"))
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: "Erreur serveur"
                Log.e(tag, "❌ Erreur upload: ${response.code()} - $errorBody")
                Result.failure(Exception("Erreur serveur: $errorBody"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception upload vidéo: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * ✅ ÉTAPE 2: Créer le reel avec l'URL de la vidéo uploadée
     */
    suspend fun createReel(
        videoUri: Uri,
        caption: String,
        hashtags: List<String>? = null,
        categories: List<String>? = null,
        location: String? = null,
        aiEnhanced: Boolean = false
    ): Result<ReelData> {
        return try {
            Log.d(tag, "🎬 === CRÉATION DE REEL ===")
            Log.d(tag, "📝 Caption: $caption")
            Log.d(tag, "🏷️ Hashtags: ${hashtags?.joinToString(", ")}")
            Log.d(tag, "📂 Categories: ${categories?.joinToString(", ")}")

            // ÉTAPE 1: Upload de la vidéo
            val uploadResult = uploadVideo(videoUri)
            if (uploadResult.isFailure) {
                return Result.failure(uploadResult.exceptionOrNull() ?: Exception("Upload échoué"))
            }

            val uploadData = uploadResult.getOrNull()
                ?: return Result.failure(Exception("Données d'upload manquantes"))

            Log.d(tag, "✅ Vidéo uploadée: ${uploadData.videoUrl}")

            // ÉTAPE 2: Créer le reel avec l'URL
            val createReelRequest = CreateReelRequest(
                videoUrl = uploadData.videoUrl,
                thumbnailUrl = uploadData.thumbnailUrl,
                videoDuration = 15, // Valeur par défaut
                caption = caption,
                hashtags = hashtags,
                categories = categories,
                location = location,
                visibility = "public",
                aiEnhanced = aiEnhanced
            )

            Log.d(tag, "📤 Envoi createReel request...")
            val response = apiService.createReel(createReelRequest)

            if (response.isSuccessful) {
                val createReelResponse = response.body()
                Log.d(tag, "📥 Response reçue: ${response.code()}")
                Log.d(tag, "📦 Body: $createReelResponse")

                if (createReelResponse != null && createReelResponse.statusCode == 201) {
                    val reelData = createReelResponse.data
                    if (reelData != null) {
                        Log.d(tag, "🎉 Reel créé avec succès!")
                        Log.d(tag, "🆔 Reel ID: ${reelData.reelId}")
                        Log.d(tag, "👤 User: ${reelData.user?.username}")
                        Result.success(reelData)
                    } else {
                        Log.e(tag, "❌ Data null dans la réponse")
                        Result.failure(Exception("Données du reel manquantes"))
                    }
                } else {
                    val errorMsg = createReelResponse?.message ?: "Erreur inconnue"
                    Log.e(tag, "❌ Erreur création: $errorMsg")
                    Result.failure(Exception(errorMsg))
                }
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "Erreur inconnue"
                Log.e(tag, "❌ Erreur API: $errorCode")
                Log.e(tag, "📄 Error body: $errorBody")
                Result.failure(Exception("Erreur serveur ($errorCode): $errorBody"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception création reel: ${e.message}", e)
            Result.failure(Exception("Erreur réseau: ${e.message}"))
        }
    }

    /**
     * ✅ Récupérer le feed "For You"
     */
    suspend fun getForYouFeed(page: Int = 1, limit: Int = 10): Result<List<ReelData>> {
        return try {
            Log.d(tag, "🔄 Récupération feed For You (page=$page, limit=$limit)...")
            val response = apiService.getForYouFeed(page = page, limit = limit)

            if (response.isSuccessful) {
                val reelsResponse = response.body()
                Log.d(tag, "📥 Response reçue: ${response.code()}")

                if (reelsResponse != null && reelsResponse.statusCode == 200) {
                    val reels = reelsResponse.data ?: emptyList()
                    Log.d(tag, "✅ ${reels.size} reels récupérés")

                    // Debug des reels
                    reels.forEachIndexed { index, reel ->
                        Log.d(tag, "  [$index] ${reel.reelId} - ${reel.user?.username}")
                    }

                    Result.success(reels)
                } else {
                    Log.e(tag, "❌ Réponse invalide: $reelsResponse")
                    Result.failure(Exception("Échec récupération feed"))
                }
            } else {
                val errorBody = response.errorBody()?.string() ?: "Erreur inconnue"
                Log.e(tag, "❌ Erreur serveur: ${response.code()} - $errorBody")
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception feed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * ✅ Récupérer les reels tendance
     */
    suspend fun getTrendingReels(page: Int = 1, limit: Int = 10): Result<List<ReelData>> {
        return try {
            Log.d(tag, "🔥 Récupération reels tendance...")
            val response = apiService.getTrendingReels(page, limit)

            if (response.isSuccessful && response.body()?.statusCode == 200) {
                val reels = response.body()?.data ?: emptyList()
                Log.d(tag, "✅ ${reels.size} reels tendance récupérés")
                Result.success(reels)
            } else {
                Result.failure(Exception("Échec récupération tendances"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception tendances: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * ✅ Liker/Unliker un reel
     */
    suspend fun toggleLike(reelId: String, currentlyLiked: Boolean): Result<LikeData> {
        return try {
            Log.d(tag, "❤️ Toggle like pour reel: $reelId (currently: $currentlyLiked)")

            val response = if (currentlyLiked) {
                apiService.unlikeReel(reelId)
            } else {
                apiService.likeReel(reelId)
            }

            if (response.isSuccessful) {
                val likeResponse = response.body()
                if (likeResponse != null && likeResponse.statusCode == 200) {
                    val likeData = likeResponse.data
                    if (likeData != null) {
                        Log.d(tag, "✅ Like toggled: ${likeData.hasLiked}, count: ${likeData.likesCount}")
                        Result.success(likeData)
                    } else {
                        Result.failure(Exception("Données de like manquantes"))
                    }
                } else {
                    Result.failure(Exception(likeResponse?.message ?: "Erreur like"))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(tag, "❌ Erreur like: ${response.code()} - $errorBody")
                Result.failure(Exception("Erreur serveur: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception toggle like: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * ✅ Récupérer mes reels
     */
    suspend fun getMyReels(page: Int = 1, limit: Int = 10): Result<List<ReelData>> {
        return try {
            Log.d(tag, "👤 Récupération de mes reels...")
            val response = apiService.getMyReels(page, limit)

            if (response.isSuccessful && response.body()?.statusCode == 200) {
                val reels = response.body()?.data ?: emptyList()
                Log.d(tag, "✅ ${reels.size} de mes reels récupérés")
                Result.success(reels)
            } else {
                Result.failure(Exception("Échec récupération mes reels"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception mes reels: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getReelsByUser(userId: String): Result<List<ReelData>> {
        return try {
            Log.d(tag, "👥 Récupération des reels pour l'utilisateur $userId...")
            val response = apiService.getReelsByUser(userId)

            if (response.isSuccessful) {
                val body = response.body()
                if (body?.statusCode == 200) {
                    val reels = body.data?.reels ?: emptyList()
                    Log.d(tag, "✅ ${reels.size} reels trouvés pour $userId")
                    Result.success(reels)
                } else {
                    Result.failure(Exception(body?.message ?: "Réponse invalide du serveur"))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(tag, "❌ Échec récupération reels user: ${response.code()} - $errorBody")
                Result.failure(Exception("Impossible de récupérer les reels de ce créateur"))
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Exception reels utilisateur: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Convertir Uri en File
     */
    private suspend fun uriToFile(uri: Uri): File {
        return withContext(Dispatchers.IO) {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val file = File.createTempFile("video_", ".mp4", context.cacheDir)

            inputStream?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }

            file
        }
    }
    suspend fun generateAICaption(videoUri: Uri): Result<com.example.projet.data.model.AICaptionData> {
        return withContext(Dispatchers.IO) {
            try {
                Log.d(tag, "🧠 Génération de caption IA pour: $videoUri")

                // Obtenir le fichier depuis l'URI
                val videoFile = getFileFromUri(videoUri)
                if (videoFile == null || !videoFile.exists()) {
                    Log.e(tag, "❌ Fichier vidéo non trouvé pour URI: $videoUri")
                    return@withContext Result.failure(Exception("Fichier vidéo non trouvé"))
                }

                Log.d(tag, "✅ Fichier trouvé: ${videoFile.absolutePath} (${videoFile.length()} bytes)")

                // Obtenir le nom réel du fichier
                val fileName = getFileFromUri(videoUri)

                // Préparer le multipart
                val requestFile = videoFile.asRequestBody("video/*".toMediaType())
                val videoPart = MultipartBody.Part.createFormData(
                    "video",
                    fileName as String?,
                    requestFile
                )

                Log.d(tag, "📤 Envoi du fichier à l'API IA: $fileName")

                // Appeler l'API IA
                val response = RetrofitInstance.aiService.generateCaption(videoPart)

                if (response.isSuccessful && response.body() != null) {
                    val aiResponse = response.body()!!
                    Log.d(tag, "✅ Caption IA générée: ${aiResponse.data.caption}")
                    Log.d(tag, "✅ Hashtags IA: ${aiResponse.data.hashtags}")
                    Log.d(tag, "✅ Catégories IA: ${aiResponse.data.categories}")

                    // CORRECTION: Ajouter le paramètre suggestions
                    val captionData = com.example.projet.data.model.AICaptionData(
                        caption = aiResponse.data.caption,
                        hashtags = aiResponse.data.hashtags,
                        categories = aiResponse.data.categories,
                        confidence = aiResponse.data.confidence,
                        suggestions = aiResponse.data.suggestions ?: emptyList() // Gérer le cas null
                    )

                    // Nettoyer le fichier temporaire
                    videoFile.delete()

                    Result.success(captionData)
                } else {
                    val errorMsg = "Erreur API: ${response.code()} - ${response.message()}"
                    Log.e(tag, "❌ $errorMsg")
                    // Nettoyer le fichier temporaire même en cas d'erreur
                    videoFile.delete()
                    Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception génération caption: ${e.message}")
                Result.failure(e)
            }
        }
    }

    /**
     * ✅ Méthode corrigée pour obtenir un File à partir d'un Uri
     */
    private fun getFileFromUri(uri: Uri): File? {
        return try {
            when (uri.scheme) {
                "content" -> {
                    // Pour les URI content:// (Photo Picker, Gallery, etc.)
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val file = File.createTempFile("video_", ".mp4", context.cacheDir)

                    inputStream?.use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    file
                }
                "file" -> {
                    // Pour les URI file:// (fichiers directs)
                    File(uri.path ?: "")
                }
                else -> {
                    Log.e(tag, "❌ Schéma d'URI non supporté: ${uri.scheme}")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "💥 Erreur conversion Uri en File: ${e.message}")
            null
        }
    }
    suspend fun getReelComments(reelId: String, page: Int = 1, limit: Int = 20): Result<List<CommentData>> {
        return try {
            println("📞 Appel API: Récupération commentaires pour $reelId")

            val response = apiService.getReelComments(
                reelId = reelId,
                page = page,
                limit = limit
            )

            if (response.isSuccessful && response.body()?.statusCode == 200) {
                val comments = response.body()?.data ?: emptyList()
                println("✅ ${comments.size} commentaires reçus")
                Result.success(comments)
            } else {
                println("❌ Erreur API commentaires: ${response.code()} - ${response.message()}")
                Result.failure(Exception("Erreur: ${response.code()}"))
            }
        } catch (e: Exception) {
            println("💥 Exception API commentaires: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun addComment(reelId: String, text: String, parentCommentId: String? = null): Result<CommentResponse> {
        return try {
            println("📞 Appel API: Ajout commentaire pour $reelId")

            val request = AddCommentRequest(text = text)
            val response = apiService.addComment(reelId, request)

            if (response.isSuccessful && response.body()?.statusCode == 200) {
                println("✅ Commentaire ajouté avec succès")
                Result.success(response.body()!!)
            } else {
                println("❌ Erreur API ajout commentaire: ${response.code()} - ${response.message()}")
                Result.failure(Exception("Erreur: ${response.code()}"))
            }
        } catch (e: Exception) {
            println("💥 Exception API ajout commentaire: ${e.message}")
            Result.failure(e)
        }
    }
}
