package com.example.projet.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.projet.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

object AvatarUtils {
    
    // Liste des drawables d'avatars disponibles
    val avatarDrawables = listOf(
        R.drawable.download1,
        R.drawable.download2,
        R.drawable.download3,
        R.drawable.download4,
        R.drawable.download5,
        R.drawable.download6,
        R.drawable.download7,
        R.drawable.download8
    )
    
    /**
     * Convertit un drawable en fichier temporaire pour l'upload
     */
    suspend fun drawableToFile(context: Context, drawableResId: Int): File? = withContext(Dispatchers.IO) {
        try {
            // Lire le drawable en Bitmap
            val bitmap = BitmapFactory.decodeResource(context.resources, drawableResId)
                ?: return@withContext null
            
            // Créer un fichier temporaire
            val cacheDir = context.cacheDir
            val tempFile = File(cacheDir, "avatar_${System.currentTimeMillis()}.jpg")
            
            // Compresser et sauvegarder le bitmap
            FileOutputStream(tempFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            
            tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Crée un MultipartBody.Part à partir d'un fichier pour l'upload
     */
    fun createAvatarPart(file: File): MultipartBody.Part {
        val requestFile = file.asRequestBody("image/jpeg".toMediaType())
        return MultipartBody.Part.createFormData("avatar", file.name, requestFile)
    }
    
    /**
     * Obtient le nom du drawable à partir de son ID
     */
    fun getDrawableName(context: Context, drawableResId: Int): String {
        return context.resources.getResourceEntryName(drawableResId)
    }
}

