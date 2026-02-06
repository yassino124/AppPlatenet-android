// app/src/main/java/com/example/projet/ui/viewmodels/OrderViewModelFactory.kt
package com.example.projet.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class OrderViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OrderViewModel::class.java)) {
            return OrderViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}