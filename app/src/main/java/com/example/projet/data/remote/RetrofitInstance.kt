// file: app/src/main/java/com/example/projet/data/remote/RetrofitInstance.kt
package com.example.projet.data.remote

import android.content.Context
import android.util.Log
import com.google.gson.GsonBuilder
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {

    // ✅ Configuration de l'URL de base
    // ÉMULATEUR: http://10.0.2.2:3000/
    // APPAREIL RÉEL: http://VOTRE_IP_LOCAL:3000/ (ex: http://192.168.1.100:3000/)
    //private const val BASE_URL = "http://10.0.2.2:3000/"
    private const val BASE_URL = "https://platenet-api-rsqj.onrender.com/"



    private var appContext: Context? = null
    private val tag = "RetrofitInstance"

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    // Cache du token JWT
    @Volatile
    private var cachedToken: String? = null

    fun setToken(token: String?) {
        cachedToken = token
        Log.d(tag, if (token != null) "✅ Token défini" else "❌ Token retiré")
    }

    fun getToken(): String? = cachedToken

    // ✅ Intercepteur d'authentification
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val url = originalRequest.url.toString()

        // Ne pas ajouter le token aux endpoints d'authentification
        val isAuthEndpoint = url.contains("/auth/")

        if (!isAuthEndpoint && cachedToken != null) {
            Log.d(tag, "🔑 Ajout du token à la requête: ${url.substringAfter(BASE_URL)}")
            val newRequest = originalRequest.newBuilder()
                .header("Authorization", "Bearer $cachedToken")
                .build()
            return@Interceptor chain.proceed(newRequest)
        }

        chain.proceed(originalRequest)
    }

    // ✅ Logging intercepteur (détaillé)
    private val loggingInterceptor = HttpLoggingInterceptor { message ->
        Log.d(tag, "🌐 $message")
    }.apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // ✅ Configuration OkHttp
    private val client = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    // ✅ Configuration Gson
    private val gson = GsonBuilder()
        .setLenient()
        .serializeNulls()
        .create()

    // ✅ Instance Retrofit
    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(client)
            .build()
            .create(ApiService::class.java)
    }
    val aiService: AIService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(client)
            .build()
            .create(AIService::class.java)
    }
}