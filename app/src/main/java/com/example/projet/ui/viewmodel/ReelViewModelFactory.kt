// file: app/src/main/java/com/example/projet/ui/viewmodels/ReelViewModelFactory.kt
package com.example.projet.ui.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class ReelViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReelViewModel::class.java)) {
            return ReelViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}