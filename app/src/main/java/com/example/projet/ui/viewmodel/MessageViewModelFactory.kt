// app/src/main/java/com/example/projet/ui/viewmodels/MessageViewModelFactory.kt
package com.example.projet.ui.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class MessageViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MessageViewModel::class.java)) {
            return MessageViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}