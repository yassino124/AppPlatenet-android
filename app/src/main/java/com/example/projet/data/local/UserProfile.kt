package com.example.projet.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey
    val user_id: String,
    val username: String,
    val email: String,
    val full_name: String,
    val profile_picture: String?,
    val role: String,
    val account_status: String,
    val bio: String? = null,
    val preferred_categories: String? = null // Stocké comme JSON string
)

