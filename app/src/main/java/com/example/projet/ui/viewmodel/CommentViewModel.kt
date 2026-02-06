// file: app/src/main/java/com/example/projet/ui/viewmodels/CommentViewModel.kt
package com.example.projet.ui.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.projet.data.model.CommentData
import com.example.projet.data.repository.ReelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CommentViewModel(private val context: Context) : ViewModel() {

    private val reelRepository = ReelRepository(context)
    private val tag = "CommentViewModel"

    // États pour les commentaires
    private val _comments = MutableStateFlow<List<CommentData>>(emptyList())
    val comments: StateFlow<List<CommentData>> = _comments.asStateFlow()

    private val _commentsLoading = MutableStateFlow(false)
    val commentsLoading: StateFlow<Boolean> = _commentsLoading.asStateFlow()

    private val _commentsError = MutableStateFlow<String?>(null)
    val commentsError: StateFlow<String?> = _commentsError.asStateFlow()

    private val _addCommentLoading = MutableStateFlow(false)
    val addCommentLoading: StateFlow<Boolean> = _addCommentLoading.asStateFlow()

    private val _addCommentError = MutableStateFlow<String?>(null)
    val addCommentError: StateFlow<String?> = _addCommentError.asStateFlow()

    private val _addCommentSuccess = MutableStateFlow(false)
    val addCommentSuccess: StateFlow<Boolean> = _addCommentSuccess.asStateFlow()

    /**
     * ✅ Charger les commentaires d'un reel
     */
    fun loadComments(reelId: String, page: Int = 1, limit: Int = 20) {
        viewModelScope.launch {
            try {
                println("💬 Chargement des commentaires pour reel: $reelId")
                _commentsLoading.value = true
                _commentsError.value = null

                val result = reelRepository.getReelComments(reelId, page, limit)

                if (result.isSuccess) {
                    val comments = result.getOrDefault(emptyList())
                    println("✅ ${comments.size} commentaires chargés")
                    _comments.value = comments
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Erreur chargement"
                    println("❌ Erreur chargement commentaires: $error")
                    _commentsError.value = error
                }
            } catch (e: Exception) {
                println("💥 Exception chargement commentaires: ${e.message}")
                _commentsError.value = e.message ?: "Erreur inconnue"
            } finally {
                _commentsLoading.value = false
            }
        }
    }

    /**
     * ✅ Ajouter un commentaire - CORRIGÉ
     */
    fun addComment(reelId: String, text: String, parentCommentId: String? = null) {
        viewModelScope.launch {
            try {
                println("📝 Ajout commentaire pour reel: $reelId")
                _addCommentLoading.value = true
                _addCommentError.value = null
                _addCommentSuccess.value = false

                // Ajouter le commentaire localement pour feedback immédiat
                val tempComment = CommentData(
                    id = "temp_${System.currentTimeMillis()}",
                    userId = "current_user_temp",
                    text = text,
                    createdAt = System.currentTimeMillis().toString(),
                    user = null
                )

                _comments.value = listOf(tempComment) + _comments.value

                // Appeler l'API
                val result = reelRepository.addComment(reelId, text, parentCommentId)

                if (result.isSuccess) {
                    val response = result.getOrNull()
                    if (response != null && response.data?.comment != null) {
                        val newComment = response.data.comment
                        println("✅ Commentaire ajouté: ${newComment.id}")

                        // Remplacer le commentaire temporaire par le vrai
                        _comments.value = _comments.value.map {
                            if (it.id == tempComment.id) {
                                newComment
                            } else {
                                it
                            }
                        }

                        _addCommentSuccess.value = true
                    } else {
                        // Supprimer le commentaire temporaire
                        _comments.value = _comments.value.filter { it.id != tempComment.id }
                        _addCommentError.value = "Réponse invalide de l'API"
                    }
                } else {
                    // Supprimer le commentaire temporaire en cas d'erreur
                    _comments.value = _comments.value.filter { it.id != tempComment.id }
                    val error = result.exceptionOrNull()?.message ?: "Erreur ajout"
                    println("❌ Erreur ajout commentaire: $error")
                    _addCommentError.value = error
                }
            } catch (e: Exception) {
                println("💥 Exception ajout commentaire: ${e.message}")
                _addCommentError.value = e.message ?: "Erreur inconnue"
            } finally {
                _addCommentLoading.value = false
            }
        }
    }

    /**
     * ✅ Réinitialiser l'état d'ajout
     */
    fun clearAddCommentState() {
        _addCommentSuccess.value = false
        _addCommentError.value = null
    }

    /**
     * ✅ Rafraîchir les commentaires
     */
    fun refreshComments(reelId: String) {
        loadComments(reelId)
    }

    /**
     * ✅ Supprimer un commentaire localement (pour UI)
     */
    fun deleteCommentLocally(commentId: String) {
        _comments.value = _comments.value.filter { it.id != commentId }
    }

    /**
     * ✅ Mettre à jour un commentaire localement
     */
    fun updateCommentLocally(updatedComment: CommentData) {
        _comments.value = _comments.value.map {
            if (it.id == updatedComment.id) {
                updatedComment
            } else {
                it
            }
        }
    }
}