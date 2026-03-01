package com.onlinetodo.core.database.dao

import androidx.room.*
import com.onlinetodo.core.database.entity.CommentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CommentDao {
    @Query("SELECT * FROM comments WHERE todoId = :todoId ORDER BY createdAt DESC")
    fun getComments(todoId: Long): Flow<List<CommentEntity>>

    @Upsert
    suspend fun upsertComments(comments: List<CommentEntity>)

    @Query("DELETE FROM comments WHERE id = :id")
    suspend fun deleteComment(id: Long)

    @Query("DELETE FROM comments WHERE todoId = :todoId")
    suspend fun deleteCommentsByTodoId(todoId: Long)
}
