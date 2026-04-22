package com.onlinetodo.core.database.dao

import androidx.room.*
import com.onlinetodo.core.database.entity.AttachmentEntity

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE todoId = :todoId")
    suspend fun getByTodoId(todoId: Long): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE todoId IN (:todoIds)")
    suspend fun getByTodoIds(todoIds: List<Long>): List<AttachmentEntity>

    @Upsert
    suspend fun upsert(attachments: List<AttachmentEntity>)

    @Query("DELETE FROM attachments WHERE todoId = :todoId")
    suspend fun deleteByTodoId(todoId: Long)

    @Query("DELETE FROM attachments")
    suspend fun deleteAll()

    /** 서버 업로드 대기 중인 첨부파일 조회 */
    @Query("SELECT * FROM attachments WHERE pendingSync = 1")
    suspend fun getPendingSync(): List<AttachmentEntity>

    @Upsert
    suspend fun upsert(attachment: AttachmentEntity)

    @Query("UPDATE attachments SET pendingSync = 0, url = :serverUrl WHERE id = :id")
    suspend fun markSynced(id: Long, serverUrl: String)
}
