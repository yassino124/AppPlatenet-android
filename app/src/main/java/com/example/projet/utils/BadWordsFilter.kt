package com.example.projet.utils

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.IOException

data class BadWordsData(
    @SerializedName("bad_words") val badWords: List<String>
)

object BadWordsFilter {
    private var badWordsSet: Set<String>? = null
    private val tag = "BadWordsFilter"

    /**
     * Charge la liste des mots interdits depuis le fichier JSON
     */
    fun loadBadWords(context: Context): Set<String> {
        if (badWordsSet != null) {
            return badWordsSet!!
        }

        return try {
            val jsonString = context.assets.open("bad_words.json")
                .bufferedReader()
                .use { it.readText() }

            val gson = Gson()
            val data = gson.fromJson(jsonString, BadWordsData::class.java)
            badWordsSet = data.badWords.map { it.lowercase() }.toSet()
            Log.d(tag, "✅ ${badWordsSet!!.size} bad words loaded")
            badWordsSet!!
        } catch (e: IOException) {
            Log.e(tag, "❌ Error loading bad words file", e)
            emptySet()
        } catch (e: Exception) {
            Log.e(tag, "❌ Error parsing bad words JSON", e)
            emptySet()
        }
    }

    /**
     * Filtre les mots interdits dans un texte en les remplaçant par des astérisques
     * @param text Le texte à filtrer
     * @param context Le contexte pour charger les bad words si nécessaire
     * @return Le texte filtré avec les mots interdits masqués
     */
    fun filterBadWords(text: String, context: Context): String {
        val words = loadBadWords(context)
        if (words.isEmpty() || text.isBlank()) {
            return text
        }

        var filteredText = text
        
        // Parcourir chaque mot interdit et le remplacer dans le texte
        words.forEach { badWord ->
            // Créer un pattern qui correspond au mot entier (insensible à la casse)
            // Le pattern cherche le mot avec des limites de mots (\b) pour éviter les correspondances partielles
            val pattern = Regex("\\b${Regex.escape(badWord)}\\b", RegexOption.IGNORE_CASE)
            
            // Remplacer toutes les occurrences par des astérisques
            filteredText = pattern.replace(filteredText) { matchResult ->
                "*".repeat(matchResult.value.length)
            }
        }

        return filteredText
    }

    /**
     * Vérifie si un texte contient des mots interdits
     * @param text Le texte à vérifier
     * @param context Le contexte pour charger les bad words si nécessaire
     * @return true si le texte contient des mots interdits, false sinon
     */
    fun containsBadWords(text: String, context: Context): Boolean {
        val words = loadBadWords(context)
        if (words.isEmpty()) {
            return false
        }

        val wordsInText = text.lowercase().split(Regex("\\s+|[.,!?;:]"))
        return wordsInText.any { word ->
            val cleanWord = word.trim().replace(Regex("[.,!?;:]"), "")
            words.contains(cleanWord)
        }
    }
}

