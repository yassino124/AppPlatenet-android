// MyApplication.kt
package com.example.projet

import android.app.Application
import com.example.projet.data.remote.RetrofitInstance

class MyApplication : Application() {

    companion object {
        private var instance: MyApplication? = null

        fun getInstance(): MyApplication {
            return instance ?: throw IllegalStateException("Application instance is null. Make sure to set android:name=\".MyApplication\" in AndroidManifest.xml")
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Initialiser RetrofitInstance
        RetrofitInstance.initialize(this)

        println("🚀 APPLICATION: MyApplication démarrée")
    }
}