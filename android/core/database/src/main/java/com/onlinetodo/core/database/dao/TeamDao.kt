package com.onlinetodo.core.database.dao

import androidx.room.*
import com.onlinetodo.core.database.entity.TeamEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TeamDao {
    @Query("SELECT * FROM teams")
    fun getAllTeams(): Flow<List<TeamEntity>>

    @Upsert
    suspend fun upsertTeams(teams: List<TeamEntity>)

    @Query("DELETE FROM teams WHERE id = :id")
    suspend fun deleteTeam(id: Long)

    @Query("DELETE FROM teams")
    suspend fun clearAll()
}
