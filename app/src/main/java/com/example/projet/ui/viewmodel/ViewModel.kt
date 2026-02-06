package com.example.projet.ui.viewmodel


import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel

class ThemeViewModel : ViewModel() {
    var isDarkMode = mutableStateOf(false)
        private set

    fun toggleDarkMode(enabled: Boolean) {
        isDarkMode.value = enabled
    }
}

