package com.example.projet.data.local



import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "session")
data class Session(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val email: String,
    val token: String
)
