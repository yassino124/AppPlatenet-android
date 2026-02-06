package com.example.projet.payment

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.stripe.android.PaymentConfiguration
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class StripeService(private val activity: ComponentActivity) {
    private val tag = "StripeService"

    private lateinit var paymentSheet: PaymentSheet
    private var paymentIntentClientSecret: String? = null

    // États observables
    private val _paymentResult = MutableStateFlow<PaymentResult?>(null)
    val paymentResult: StateFlow<PaymentResult?> = _paymentResult

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        initializeStripe()
    }

    private fun initializeStripe() {
        try {
            PaymentConfiguration.init(
                activity.applicationContext,
                "pk_test_51SX6K4PhTgyf9vGveXXsizsWtpqp6kvu9wllt5dYgDtimaEd4b6CiR3k8K24v6DFfozN6jFzdUIgEFhyCXOEBesn00I90YDDtQ"
            )

            paymentSheet = PaymentSheet(
                activity,
                ::onPaymentSheetResult
            )

            Log.d(tag, "✅ Stripe initialisé")
        } catch (e: Exception) {
            Log.e(tag, "❌ Erreur initialisation Stripe: ${e.message}")
        }
    }

    fun preparePayment(clientSecret: String, amount: Double? = null) {
        try {
            Log.d(tag, "💳 Préparation paiement - ClientSecret: ${clientSecret.take(20)}...")
            paymentIntentClientSecret = clientSecret
            _isLoading.value = false
        } catch (e: Exception) {
            Log.e(tag, "❌ Erreur préparation paiement: ${e.message}")
            _paymentResult.value = PaymentResult.Error(e.message ?: "Erreur inconnue")
        }
    }

    fun presentPaymentSheet() {
        activity.lifecycleScope.launch {
            try {
                val clientSecret = paymentIntentClientSecret
                if (clientSecret == null) {
                    _paymentResult.value = PaymentResult.Error("Client secret manquant")
                    return@launch
                }

                val configuration = PaymentSheet.Configuration(
                    merchantDisplayName = "PlateNet",
                    allowsDelayedPaymentMethods = true
                )

                paymentSheet.presentWithPaymentIntent(
                    clientSecret,
                    configuration
                )

                Log.d(tag, "🎯 Présentation Payment Sheet")
            } catch (e: Exception) {
                Log.e(tag, "❌ Erreur présentation Payment Sheet: ${e.message}")
                _paymentResult.value = PaymentResult.Error(e.message ?: "Erreur inconnue")
            }
        }
    }

    private fun onPaymentSheetResult(paymentResult: PaymentSheetResult) {
        activity.lifecycleScope.launch {
            when (paymentResult) {
                is PaymentSheetResult.Completed -> {
                    Log.d(tag, "✅ Paiement réussi!")
                    _paymentResult.value = PaymentResult.Success
                }
                is PaymentSheetResult.Canceled -> {
                    Log.d(tag, "❌ Paiement annulé")
                    _paymentResult.value = PaymentResult.Canceled
                }
                is PaymentSheetResult.Failed -> {
                    Log.e(tag, "💥 Erreur paiement: ${paymentResult.error}")
                    _paymentResult.value = PaymentResult.Error(paymentResult.error.message ?: "Erreur inconnue")
                }
            }
        }
    }

    fun reset() {
        paymentIntentClientSecret = null
        _paymentResult.value = null
        _isLoading.value = false
    }

    sealed class PaymentResult {
        object Success : PaymentResult()
        object Canceled : PaymentResult()
        data class Error(val message: String) : PaymentResult()
    }
}