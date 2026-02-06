package com.example.projet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.navigation.compose.rememberNavController
import com.example.projet.data.remote.RetrofitInstance
import com.example.projet.ui.navigation.AppNavHost
import com.example.projet.ui.theme.ProjetTheme
import com.example.projet.ui.viewmodel.ThemeViewModel
import com.example.projet.utils.AuthManager
import com.stripe.android.PaymentConfiguration

class MainActivity : ComponentActivity() {
    private val themeViewModel: ThemeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 🔥 INITIALISER AuthManager EN PREMIER
        AuthManager.initialize(this)

        // ✅ INITIALISER STRIPE (AJOUT IMPORTANT)
        PaymentConfiguration.init(
            applicationContext,
            "pk_test_51SX6K4PhTgyf9vGveXXsizsWtpqp6kvu9wllt5dYgDtimaEd4b6CiR3k8K24v6DFfozN6jFzdUIgEFhyCXOEBesn00I90YDDtQ" // Remplacez par votre clé publique Stripe
        )

        // Initialiser RetrofitInstance
        RetrofitInstance.initialize(this)

        setContent {
            ProjetTheme(darkTheme = themeViewModel.isDarkMode.value) {
                val navController = rememberNavController()
                AppNavHost(themeViewModel = themeViewModel, navController = navController)
            }
        }
    }
}