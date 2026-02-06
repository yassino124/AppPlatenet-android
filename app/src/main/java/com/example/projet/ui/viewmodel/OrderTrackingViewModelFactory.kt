package com.example.projet.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class OrderTrackingViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(OrderTrackingViewModel::class.java)) {
            return OrderTrackingViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}