package com.example.projet.data.local



import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface SessionDao {

    @Insert
    suspend fun insertSession(session: Session)

    @Query("SELECT * FROM session LIMIT 1")
    suspend fun getSession(): Session?

    @Query("DELETE FROM session")
    suspend fun clearSession()
}
