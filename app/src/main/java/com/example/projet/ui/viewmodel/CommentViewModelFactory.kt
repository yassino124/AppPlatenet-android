// File: app/src/main/java/com/example/projet/ui/viewmodels/CommentViewModelFactory.kt
package com.example.projet.ui.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class CommentViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CommentViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CommentViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}