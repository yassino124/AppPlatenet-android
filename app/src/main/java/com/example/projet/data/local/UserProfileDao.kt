package com.example.projet.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UserProfileDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfile)
    
    @Query("SELECT * FROM user_profile WHERE user_id = :userId LIMIT 1")
    suspend fun getProfile(userId: String): UserProfile?
    
    @Query("SELECT * FROM user_profile LIMIT 1")
    suspend fun getCurrentProfile(): UserProfile?
    
    @Query("UPDATE user_profile SET profile_picture = :avatarPath WHERE user_id = :userId")
    suspend fun updateAvatar(userId: String, avatarPath: String)
    
    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()
}

