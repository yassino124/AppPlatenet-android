// app/src/main/java/com/example/projet/ui/viewmodels/MessageViewModel.kt
package com.example.projet.ui.viewmodels

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.projet.data.model.MessageData
import com.example.projet.data.model.MessagesData
import com.example.projet.data.repository.MessageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MessageViewModel(private val context: Context) : ViewModel() {

    private val messageRepository = MessageRepository(context)
    private val tag = "MessageViewModel"

    // États pour les messages
    private val _messages = MutableStateFlow<List<MessageData>>(emptyList())
    val messages: StateFlow<List<MessageData>> = _messages.asStateFlow()

    private val _messagesLoading = MutableStateFlow(false)
    val messagesLoading: StateFlow<Boolean> = _messagesLoading.asStateFlow()

    private val _messagesError = MutableStateFlow<String?>(null)
    val messagesError: StateFlow<String?> = _messagesError.asStateFlow()

    // État pour le nombre de messages non lus
    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    // Pagination
    private val _currentPage = MutableStateFlow(1)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _hasMoreMessages = MutableStateFlow(true)
    val hasMoreMessages: StateFlow<Boolean> = _hasMoreMessages.asStateFlow()

    init {
        Log.d(tag, "📨 MessageViewModel initialisé")
        loadMessages()
        loadUnreadCount()
    }

    // Charger les messages
    fun loadMessages(page: Int = 1, limit: Int = 20) {
        viewModelScope.launch {
            try {
                Log.d(tag, "📥 Chargement des messages (page: $page)")
                _messagesLoading.value = true
                _messagesError.value = null

                val result = messageRepository.getMessages(page, limit)

                if (result.isSuccess) {
                    val messagesData = result.getOrNull()
                    if (messagesData != null) {
                        if (page == 1) {
                            _messages.value = messagesData.messages
                        } else {
                            _messages.value = _messages.value + messagesData.messages
                        }

                        _currentPage.value = page
                        _hasMoreMessages.value = messagesData.messages.size == limit

                        Log.d(tag, "✅ ${messagesData.messages.size} messages chargés (page: $page)")
                    }
                } else {
                    _messagesError.value = result.exceptionOrNull()?.message
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception chargement messages: ${e.message}")
                _messagesError.value = e.message
            } finally {
                _messagesLoading.value = false
            }
        }
    }

    // Charger plus de messages
    fun loadMoreMessages() {
        if (!_messagesLoading.value && _hasMoreMessages.value) {
            loadMessages(_currentPage.value + 1)
        }
    }

    // Rafraîchir les messages
    fun refreshMessages() {
        loadMessages(1)
        loadUnreadCount()
    }

    // Charger le nombre de messages non lus
    fun loadUnreadCount() {
        viewModelScope.launch {
            try {
                Log.d(tag, "🔔 Chargement du nombre de messages non lus")

                val result = messageRepository.getUnreadCount()

                if (result.isSuccess) {
                    _unreadCount.value = result.getOrDefault(0)
                    Log.d(tag, "✅ $_unreadCount.value messages non lus")
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception chargement compteur: ${e.message}")
            }
        }
    }

    // Marquer un message comme lu
    fun markAsRead(messageId: String) {
        viewModelScope.launch {
            try {
                Log.d(tag, "📖 Marquage message comme lu: $messageId")

                val result = messageRepository.markAsRead(messageId)

                if (result.isSuccess) {
                    // Mettre à jour l'état local
                    _messages.value = _messages.value.map { message ->
                        if (message.messageId == messageId) {
                            message.copy(isRead = true)
                        } else {
                            message
                        }
                    }

                    // Recharger le compteur
                    loadUnreadCount()

                    Log.d(tag, "✅ Message marqué comme lu")
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception marquage message: ${e.message}")
            }
        }
    }

    // Marquer tous les messages comme lus
    fun markAllAsRead() {
        viewModelScope.launch {
            try {
                Log.d(tag, "📖 Marquage de tous les messages comme lus")

                val result = messageRepository.markAllAsRead()

                if (result.isSuccess) {
                    // Mettre à jour l'état local
                    _messages.value = _messages.value.map { it.copy(isRead = true) }

                    // Réinitialiser le compteur
                    _unreadCount.value = 0

                    Log.d(tag, "✅ Tous les messages marqués comme lus")
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception marquage messages: ${e.message}")
            }
        }
    }

    // Supprimer un message
    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            try {
                Log.d(tag, "🗑️ Suppression message: $messageId")

                val result = messageRepository.deleteMessage(messageId)

                if (result.isSuccess) {
                    // Supprimer du state local
                    _messages.value = _messages.value.filter { it.messageId != messageId }

                    Log.d(tag, "✅ Message supprimé")
                }
            } catch (e: Exception) {
                Log.e(tag, "💥 Exception suppression message: ${e.message}")
            }
        }
    }

    // Réinitialiser les erreurs
    fun clearError() {
        _messagesError.value = null
    }
}