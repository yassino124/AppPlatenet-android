package com.example.projet.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class StripePaymentViewModel : ViewModel() {

    private val _paymentState = MutableStateFlow<PaymentState>(PaymentState.Idle)
    val paymentState: StateFlow<PaymentState> = _paymentState

    fun processPayment(
        amount: Double,
        currency: String = "tnd",
        orderId: String
    ) {
        _paymentState.value = PaymentState.Loading

        viewModelScope.launch {
            try {
                // Simulation - À remplacer par un appel à votre backend
                _paymentState.value = PaymentState.Success("pi_simulated_secret_${System.currentTimeMillis()}")
            } catch (e: Exception) {
                _paymentState.value = PaymentState.Error(e.message ?: "Erreur de paiement")
            }
        }
    }
}

sealed class PaymentState {
    object Idle : PaymentState()
    object Loading : PaymentState()
    data class Success(val clientSecret: String) : PaymentState()
    data class Error(val message: String) : PaymentState()
}