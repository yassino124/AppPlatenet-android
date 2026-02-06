// file: app/src/main/java/com/example/projet/ui/viewmodels/ReelViewModel.kt
package com.example.projet.ui.viewmodels

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.projet.data.model.ReelData
import com.example.projet.data.repository.ReelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReelViewModel(private val context: Context) : ViewModel() {

    private val reelRepository = ReelRepository(context)
    private val tag = "ReelViewModel"

    // ===== ÉTATS POUR LES REELS =====
    private val _reels = MutableStateFlow<List<ReelData>>(emptyList())
    val reels: StateFlow<List<ReelData>> = _reels.asStateFlow()

    private val _reelsLoading = MutableStateFlow(false)
    val reelsLoading: StateFlow<Boolean> = _reelsLoading.asStateFlow()

    private val _reelsError = MutableStateFlow<String?>(null)
    val reelsError: StateFlow<String?> = _reelsError.asStateFlow()

    // ===== ÉTATS POUR LA CRÉATION =====
    private val _createReelLoading = MutableStateFlow(false)
    val createReelLoading: StateFlow<Boolean> = _createReelLoading.asStateFlow()

    private val _createReelError = MutableStateFlow<String?>(null)
    val createReelError: StateFlow<String?> = _createReelError.asStateFlow()

    private val _createReelSuccess = MutableStateFlow(false)
    val createReelSuccess: StateFlow<Boolean> = _createReelSuccess.asStateFlow()
    // ===== NOUVEAUX ÉTATS POUR L'IA =====
    private val _isGeneratingCaption = MutableStateFlow(false)
    val isGeneratingCaption: StateFlow<Boolean> = _isGeneratingCaption.asStateFlow()

    private val _aiCaption = MutableStateFlow("")
    val aiCaption: StateFlow<String> = _aiCaption.asStateFlow()

    private val _aiHashtags = MutableStateFlow<List<String>>(emptyList())
    val aiHashtags: StateFlow<List<String>> = _aiHashtags.asStateFlow()

    private val _aiCategories = MutableStateFlow<List<String>>(emptyList())
    val aiCategories: StateFlow<List<String>> = _aiCategories.asStateFlow()

    private val _captionError = MutableStateFlow<String?>(null)
    val captionError: StateFlow<String?> = _captionError.asStateFlow()
    // ===== ÉTATS POUR LES LIKES =====
    private val _likeInProgress = MutableStateFlow<Set<String>>(emptySet())
    val likeInProgress: StateFlow<Set<String>> = _likeInProgress.asStateFlow()

    init {
        Log.d(tag, "🎬 ReelViewModel initialisé")
        loadForYouFeed()
    }

    /**
     * ✅ Créer un nouveau reel
     */
    /**
     * ✅ Créer un nouveau reel avec rafraîchissement automatique
     */
    fun createReel(
        videoUri: Uri,
        caption: String,
        hashtags: List<String>? = null,
        categories: List<String>? = null,
        location: String? = null,
        aiEnhanced: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                Log.d(tag, "🎬 Création d'un nouveau reel...")
                _createReelLoading.value = true
                _createReelError.value = null
                _createReelSuccess.value = false

                val result = reelRepository.createReel(
                    videoUri = videoUri,
                    caption = caption,
                    hashtags = hashtags,
                    categories = categories,
                    location = location,
                    aiEnhanced = aiEnhanced
                )

                if (result.isSuccess) {
                    val newReel = result.getOrNull()
                    if (newReel != null) {
                        Log.d(tag, "✅ Reel créé avec succès: ${newReel.reelId}")

                        // 🔥 CORRECTION 1: Ajouter localement immédiatement
                        addReelToFeedLocally(newReel)

                        // 🔥 CORRECTION 2: Rafraîchir le feed depuis le serveur
                        refreshFeedAfterCreation()

                        _createReelSuccess.value = true
                        Log.d(tag, "🎉 État succès mis à true")
                    } else {
                        _createReelError.value = "Reel créé mais données manquantes"
                    }
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Erreur inconnue"
                    Log.e(tag, "❌ Erreur création: $error")
                    _createReelError.value = error
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception création: ${e.message}")
                _createReelError.value = e.message ?: "Erreur inconnue"
            } finally {
                _createReelLoading.value = false
            }
        }
    }

    /**
     * ✅ Charger le feed "For You"
     */
    fun loadForYouFeed(page: Int = 1, limit: Int = 10) {
        viewModelScope.launch {
            try {
                Log.d(tag, "📥 Chargement du feed For You...")
                _reelsLoading.value = true
                _reelsError.value = null

                val result = reelRepository.getForYouFeed(page, limit)

                if (result.isSuccess) {
                    val reels = result.getOrDefault(emptyList())
                    Log.d(tag, "✅ ${reels.size} reels chargés")
                    _reels.value = reels
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Erreur chargement"
                    Log.e(tag, "❌ Erreur feed: $error")
                    _reelsError.value = error
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception feed: ${e.message}")
                _reelsError.value = e.message ?: "Erreur inconnue"
            } finally {
                _reelsLoading.value = false
            }
        }
    }

    /**
     * ✅ Toggle like/unlike d'un reel
     */
    fun toggleLike(reelId: String) {
        // Empêcher les doubles clics
        if (_likeInProgress.value.contains(reelId)) {
            Log.d(tag, "⏳ Like déjà en cours pour $reelId")
            return
        }

        viewModelScope.launch {
            try {
                Log.d(tag, "❤️ Toggle like pour reel: $reelId")

                // Marquer le like en cours
                _likeInProgress.value = _likeInProgress.value + reelId

                // Trouver le reel actuel
                val currentReel = _reels.value.find { it.id == reelId || it.reelId == reelId }
                if (currentReel == null) {
                    Log.e(tag, "❌ Reel non trouvé: $reelId")
                    return@launch
                }

                // Mise à jour optimiste de l'UI
                updateReelLikeUI(reelId, !currentReel.isLiked)

                // Appel API
                val result = reelRepository.toggleLike(reelId, currentReel.isLiked)

                if (result.isSuccess) {
                    val likeData = result.getOrNull()
                    if (likeData != null) {
                        Log.d(tag, "✅ Like mis à jour: ${likeData.hasLiked}, count: ${likeData.likesCount}")

                        // Mise à jour avec les données du serveur
                        _reels.value = _reels.value.map { reel ->
                            if (reel.id == reelId || reel.reelId == reelId) {
                                reel.copy(
                                    isLiked = likeData.hasLiked,
                                    likesCount = likeData.likesCount
                                )
                            } else {
                                reel
                            }
                        }
                    }
                } else {
                    Log.e(tag, "❌ Erreur toggle like: ${result.exceptionOrNull()?.message}")

                    // Rollback en cas d'erreur
                    updateReelLikeUI(reelId, currentReel.isLiked)
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception toggle like: ${e.message}")
            } finally {
                // Retirer le like en cours
                _likeInProgress.value = _likeInProgress.value - reelId
            }
        }
    }

    /**
     * Mise à jour UI optimiste du like
     */
    private fun updateReelLikeUI(reelId: String, isLiked: Boolean) {
        _reels.value = _reels.value.map { reel ->
            if (reel.id == reelId || reel.reelId == reelId) {
                reel.copy(
                    isLiked = isLiked,
                    likesCount = if (isLiked) {
                        reel.likesCount + 1
                    } else {
                        maxOf(0, reel.likesCount - 1)
                    }
                )
            } else {
                reel
            }
        }
    }

    /**
     * ✅ Charger les reels tendance
     */
    fun loadTrendingReels(page: Int = 1, limit: Int = 10) {
        viewModelScope.launch {
            try {
                Log.d(tag, "🔥 Chargement des reels tendance...")
                _reelsLoading.value = true
                _reelsError.value = null

                val result = reelRepository.getTrendingReels(page, limit)

                if (result.isSuccess) {
                    _reels.value = result.getOrDefault(emptyList())
                    Log.d(tag, "✅ ${_reels.value.size} reels tendance chargés")
                } else {
                    _reelsError.value = result.exceptionOrNull()?.message
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception tendances: ${e.message}")
                _reelsError.value = e.message
            } finally {
                _reelsLoading.value = false
            }
        }
    }

    /**
     * ✅ Charger mes reels
     */
    fun loadMyReels(page: Int = 1, limit: Int = 10) {
        viewModelScope.launch {
            try {
                Log.d(tag, "👤 Chargement de mes reels...")
                _reelsLoading.value = true
                _reelsError.value = null

                val result = reelRepository.getMyReels(page, limit)

                if (result.isSuccess) {
                    _reels.value = result.getOrDefault(emptyList())
                    Log.d(tag, "✅ ${_reels.value.size} de mes reels chargés")
                } else {
                    _reelsError.value = result.exceptionOrNull()?.message
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception mes reels: ${e.message}")
                _reelsError.value = e.message
            } finally {
                _reelsLoading.value = false
            }
        }
    }
    fun refreshFeedAfterCreation() {
        viewModelScope.launch {
            Log.d(tag, "🔄 Rafraîchissement FORCÉ du feed après création...")

            // Forcer un rechargement complet
            loadForYouFeed()

            // Alternative: recharger après un court délai
            kotlinx.coroutines.delay(500)
            loadForYouFeed()
        }
    }

    /**
     * ✅ Ajouter un nouveau reel localement (optimistic update)
     */
    private fun addReelToFeedLocally(newReel: ReelData) {
        val currentReels = _reels.value
        _reels.value = listOf(newReel) + currentReels
        Log.d(tag, "✅ Reel ajouté localement: ${newReel.caption?.take(20)}...")
    }
    /**
     * ✅ Réinitialiser l'état de création
     */
    fun clearCreateReelState() {
        _createReelSuccess.value = false
        _createReelError.value = null
    }

    /**
     * ✅ Réinitialiser l'erreur des reels
     */
    fun clearReelsError() {
        _reelsError.value = null
    }

    /**
     * ✅ Rafraîchir le feed
     */
    fun refreshFeed() {
        Log.d(tag, "🔄 Rafraîchissement du feed...")
        loadForYouFeed()
    }

    fun generateAICaption(videoUri: Uri?) {
        if (videoUri == null) {
            _captionError.value = "Veuillez d'abord sélectionner une vidéo"
            return
        }

        viewModelScope.launch {
            _isGeneratingCaption.value = true
            _captionError.value = null

            try {
                Log.d(tag, "🎯 Début génération caption IA...")

                val result = reelRepository.generateAICaption(videoUri)

                if (result.isSuccess) {
                    val aiData = result.getOrNull()!!
                    _aiCaption.value = aiData.caption
                    _aiHashtags.value = aiData.hashtags
                    _aiCategories.value = aiData.categories

                    Log.d(tag, "✅ Caption IA appliquée: ${aiData.caption}")
                    Log.d(tag, "✅ ${aiData.hashtags.size} hashtags suggérés")
                    Log.d(tag, "✅ ${aiData.categories.size} catégories suggérées")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Erreur inconnue"
                    Log.e(tag, "❌ Erreur génération caption: $error")
                    _captionError.value = "Erreur IA: $error"

                    // Fallback vers des suggestions prédéfinies
                    generateFallbackCaption()
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception génération caption: ${e.message}")
                _captionError.value = "Erreur: ${e.message}"

                // Fallback vers des suggestions prédéfinies
                generateFallbackCaption()
            } finally {
                _isGeneratingCaption.value = false
            }
        }
    }

    /**
     * ✅ Fallback si l'IA échoue - Suggestions prédéfinies
     */
    /**
     * ✅ Fallback avec catégories valides
     */
    private fun generateFallbackCaption() {
        val fallbackCaptions = listOf(
            "Découvrez ma dernière création culinaire ! 🍳✨",
            "Une recette savoureuse à partager avec vous 👨‍🍳",
            "Moment cuisine inspirant aujourd'hui 🥘",
            "Plat fait maison avec amour ❤️",
            "Nouvelle expérience culinaire réussie ! 🎉"
        )

        val fallbackHashtags = listOf(
            "food", "cooking", "recipe", "delicious", "homemade",
            "foodie", "yummy", "tasty", "cook", "kitchen"
        )

        // CORRECTION: Utiliser uniquement des catégories valides
        val fallbackCategories = listOf("home_cooking", "fusion", "healthy")

        _aiCaption.value = fallbackCaptions.random()
        _aiHashtags.value = fallbackHashtags.shuffled().take(6)
        _aiCategories.value = fallbackCategories

        Log.d(tag, "🔄 Fallback caption appliqué: ${_aiCaption.value}")
    }

    /**
     * ✅ Appliquer les suggestions IA aux champs principaux
     */
    fun applyAISuggestions(): Triple<String, List<String>, List<String>> {
        return Triple(_aiCaption.value, _aiHashtags.value, _aiCategories.value)
    }

    /**
     * ✅ Réinitialiser les suggestions IA
     */
    fun clearAISuggestions() {
        _aiCaption.value = ""
        _aiHashtags.value = emptyList()
        _aiCategories.value = emptyList()
        _captionError.value = null
    }

    /**
     * ✅ Vérifier si des suggestions IA sont disponibles
     */
    fun hasAISuggestions(): Boolean {
        return _aiCaption.value.isNotBlank() || _aiHashtags.value.isNotEmpty()
    }
}