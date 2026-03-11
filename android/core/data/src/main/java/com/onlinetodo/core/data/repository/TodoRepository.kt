package com.onlinetodo.core.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.onlinetodo.core.common.util.NetworkResult
import com.onlinetodo.core.data.mapper.*
import com.onlinetodo.core.database.dao.AttachmentDao
import com.onlinetodo.core.database.dao.CategoryDao
import com.onlinetodo.core.database.dao.CommentDao
import com.onlinetodo.core.database.dao.TodoDao
import com.onlinetodo.core.database.entity.TodoEntity
import com.onlinetodo.core.model.*
import com.onlinetodo.core.network.api.TodoApi
import com.onlinetodo.core.network.dto.*
import dagger.hilt.android.qualifiers.ApplicationContext
import com.onlinetodo.core.database.entity.AttachmentEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TodoRepository @Inject constructor(
    private val todoApi: TodoApi,
    private val todoDao: TodoDao,
    private val categoryDao: CategoryDao,
    private val commentDao: CommentDao,
    private val attachmentDao: AttachmentDao,
    @ApplicationContext private val context: Context
) {

    // ─── 할 일 목록 (Local DB → UI, 백그라운드에서 Remote 갱신) ───

    /** userId 격리: 현재 로그인 사용자의 할 일만 반환 */
    fun getMyTodos(userId: Long): Flow<List<Todo>> =
        todoDao.getMyTodos(userId).map { list -> list.map { it.toModel() } }

    /** userId 격리 + 첨부파일 포함 — teamId 있을 때는 팀 내 모든 유저의 할일 반환 */
    fun getFilteredTodos(userId: Long, categoryId: Long?, status: String?, teamId: Long?): Flow<List<Todo>> =
        todoDao.getFilteredTodosWithAttachments(userId, categoryId, status, teamId)
            .map { list -> list.map { it.toModel() } }

    fun getTodayTodos(): Flow<List<Todo>> =
        todoDao.getTodayTodos().map { list -> list.map { it.toModel() } }

    fun getTodosForDateRange(start: String, end: String): Flow<List<Todo>> =
        todoDao.getTodosForDateRange(start, end).map { list -> list.map { it.toModel() } }

    suspend fun getTodoById(id: Long): Todo? =
        todoDao.getTodoByIdWithAttachments(id)?.toModel()

    // ─── 할 일 CRUD (오프라인 우선) ───

    /** feature 모듈이 network DTO를 직접 import하지 않아도 되는 편의 메서드 */
    suspend fun createTodo(
        title: String,
        description: String? = null,
        categoryId: Long? = null,
        teamId: Long? = null,
        assigneeId: Long? = null,
        priority: String = "MEDIUM",
        startDate: String? = null,
        deadline: String? = null
    ): NetworkResult<Todo> = createTodo(
        CreateTodoRequest(title, description, categoryId, teamId, assigneeId, priority, startDate, deadline)
    )

    suspend fun createTodo(request: CreateTodoRequest): NetworkResult<Todo> {
        return try {
            val response = todoApi.createTodo(request)
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()!!.data!!
                todoDao.upsertTodo(dto.toEntity())
                NetworkResult.Success(dto.toEntity().toModel())
            } else {
                NetworkResult.Error(response.code(), parseErrorBody(response, "할 일 추가에 실패했습니다"))
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    suspend fun updateTodo(id: Long, request: UpdateTodoRequest): NetworkResult<Todo> {
        return try {
            val response = todoApi.updateTodo(id, request)
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()!!.data!!
                todoDao.upsertTodo(dto.toEntity())
                NetworkResult.Success(dto.toEntity().toModel())
            } else {
                NetworkResult.Error(response.code(), parseErrorBody(response, "할 일 수정에 실패했습니다"))
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    suspend fun updateStatus(id: Long, status: String): NetworkResult<Todo> {
        return try {
            val response = todoApi.updateStatus(id, UpdateStatusRequest(status))
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()!!.data!!
                todoDao.upsertTodo(dto.toEntity())
                NetworkResult.Success(dto.toEntity().toModel())
            } else {
                // Offline: update locally
                val existing = todoDao.getTodoById(id)
                if (existing != null) {
                    val updated = existing.copy(status = status, pendingSync = true, pendingAction = "UPDATE")
                    todoDao.upsertTodo(updated)
                    NetworkResult.Success(updated.toModel())
                } else {
                    NetworkResult.Error(response.code(), "Todo not found")
                }
            }
        } catch (e: Exception) {
            // Offline fallback
            val existing = todoDao.getTodoById(id)
            if (existing != null) {
                val updated = existing.copy(status = status, pendingSync = true, pendingAction = "UPDATE")
                todoDao.upsertTodo(updated)
                NetworkResult.Success(updated.toModel())
            } else {
                NetworkResult.Error(-1, e.message ?: "Network error")
            }
        }
    }

    suspend fun deleteTodo(id: Long): NetworkResult<Unit> {
        return try {
            val response = todoApi.deleteTodo(id)
            if (response.isSuccessful) {
                todoDao.deleteTodo(id)
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), "Delete failed")
            }
        } catch (e: Exception) {
            todoDao.deleteTodo(id)
            NetworkResult.Success(Unit)
        }
    }

    // ─── 서버 동기화 ───

    /**
     * 서버에서 할 일을 동기화합니다.
     * Full Replace 방식: 기존 로컬 데이터를 모두 삭제 후 서버 데이터로 교체.
     * 계정 전환 시 이전 사용자 데이터가 남지 않도록 보장합니다.
     */
    suspend fun syncFromServer(): NetworkResult<Unit> {
        return try {
            val response = todoApi.getTodos(size = 200)
            if (response.isSuccessful && response.body()?.success == true) {
                val todos = response.body()!!.data!!.content
                // Full replace: 기존 데이터 삭제 후 서버 데이터 삽입
                todoDao.deleteAllTodos()
                todoDao.upsertTodos(todos.map { it.toEntity() })
                // 첨부파일도 함께 동기화
                attachmentDao.deleteAll()
                val allAttachments = todos.flatMap { dto ->
                    dto.attachments.map { att -> att.toEntity(dto.id) }
                }
                if (allAttachments.isNotEmpty()) {
                    attachmentDao.upsert(allAttachments)
                }
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), parseErrorBody(response, "동기화에 실패했습니다"))
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "서버에 연결할 수 없습니다")
        }
    }

    /** 로그아웃 / 계정 전환 시 로컬 캐시 전체 삭제 */
    suspend fun clearLocalCache() {
        todoDao.deleteAllTodos()
        categoryDao.deleteAllCategories()
        attachmentDao.deleteAll()
    }

    // ─── 카테고리 ───

    fun getCategories(): Flow<List<Category>> =
        categoryDao.getAllCategories().map { list -> list.map { it.toModel() } }

    suspend fun syncCategories(): NetworkResult<Unit> {
        return try {
            val response = todoApi.getCategories()
            if (response.isSuccessful && response.body()?.success == true) {
                val categories = response.body()!!.data!!
                categoryDao.upsertCategories(categories.map { it.toEntity() })
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), "Category sync failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Sync error")
        }
    }

    suspend fun createCategory(request: CreateCategoryRequest): NetworkResult<Category> {
        return try {
            val response = todoApi.createCategory(request)
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()!!.data!!
                categoryDao.upsertCategory(dto.toEntity())
                NetworkResult.Success(dto.toEntity().toModel())
            } else {
                NetworkResult.Error(response.code(), "Create category failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    // ─── 코멘트 ───

    fun getComments(todoId: Long): Flow<List<Comment>> =
        commentDao.getComments(todoId).map { list -> list.map { it.toModel() } }

    suspend fun syncComments(todoId: Long): NetworkResult<Unit> {
        return try {
            val response = todoApi.getComments(todoId)
            if (response.isSuccessful && response.body()?.success == true) {
                val comments = response.body()!!.data!!
                commentDao.upsertComments(comments.map { it.toEntity() })
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), "Comment sync failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Sync error")
        }
    }

    suspend fun createComment(todoId: Long, content: String): NetworkResult<Comment> {
        return try {
            val response = todoApi.createComment(todoId, CreateCommentRequest(content))
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()!!.data!!
                commentDao.upsertComments(listOf(dto.toEntity()))
                NetworkResult.Success(dto.toEntity().toModel())
            } else {
                NetworkResult.Error(response.code(), "Create comment failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    suspend fun deleteComment(id: Long): NetworkResult<Unit> {
        return try {
            val response = todoApi.deleteComment(id)
            if (response.isSuccessful) {
                commentDao.deleteComment(id)
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), "Delete comment failed")
            }
        } catch (e: Exception) {
            commentDao.deleteComment(id)
            NetworkResult.Success(Unit)
        }
    }

    // ─── 이미지 첨부 ───

    suspend fun uploadAttachment(todoId: Long, imageUri: Uri): NetworkResult<Attachment> {
        return try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(imageUri) ?: "image/jpeg"
            val inputStream = contentResolver.openInputStream(imageUri)
                ?: return NetworkResult.Error(-1, "파일을 읽을 수 없습니다")
            val bytes = inputStream.use { it.readBytes() }

            // content:// URI에서 실제 파일명 조회 (OpenableColumns)
            val fileName = contentResolver.query(imageUri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) cursor.getString(nameIndex) else null
                } else null
            } ?: imageUri.lastPathSegment ?: "image.jpg"

            // 로컬 파일 복사 (오프라인 표시용)
            val localFile = saveToLocalStorage(todoId, fileName, bytes)

            val requestBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("file", fileName, requestBody)

            try {
                val response = todoApi.uploadAttachment(todoId, part)
                if (response.isSuccessful && response.body()?.success == true) {
                    val dto = response.body()!!.data!!
                    // 서버 업로드 성공 — Room에 메타데이터 저장 (pendingSync=false)
                    attachmentDao.upsert(
                        AttachmentEntity(
                            id = dto.id, todoId = todoId, type = dto.type,
                            url = dto.url, fileName = dto.fileName,
                            localFilePath = localFile.absolutePath, pendingSync = false
                        )
                    )
                    NetworkResult.Success(
                        Attachment(
                            id = dto.id,
                            type = AttachmentType.valueOf(dto.type),
                            url = dto.url,
                            fileName = dto.fileName,
                            localFilePath = localFile.absolutePath
                        )
                    )
                } else {
                    // 서버 실패 — 로컬에 pendingSync로 저장
                    savePendingAttachment(todoId, fileName, localFile)
                    NetworkResult.Error(response.code(), parseErrorBody(response, "이미지 업로드에 실패했습니다"))
                }
            } catch (e: Exception) {
                // 네트워크 오류 — 로컬에 pendingSync로 저장
                savePendingAttachment(todoId, fileName, localFile)
                NetworkResult.Error(-1, e.message ?: "업로드 오류가 발생했습니다")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "파일 읽기 오류가 발생했습니다")
        }
    }

    /** 앱 내부 저장소에 이미지 파일 복사 */
    private fun saveToLocalStorage(todoId: Long, fileName: String, bytes: ByteArray): File {
        val dir = File(context.filesDir, "attachments")
        if (!dir.exists()) dir.mkdirs()
        val localFile = File(dir, "${todoId}_${System.currentTimeMillis()}_$fileName")
        localFile.writeBytes(bytes)
        return localFile
    }

    /** 네트워크 실패 시 로컬 DB에 pendingSync 첨부파일 저장 */
    private suspend fun savePendingAttachment(todoId: Long, fileName: String, localFile: File) {
        val tempId = -(System.currentTimeMillis())  // 임시 음수 ID (서버 동기화 후 교체)
        attachmentDao.upsert(
            AttachmentEntity(
                id = tempId, todoId = todoId, type = "IMAGE",
                url = "", fileName = fileName,
                localFilePath = localFile.absolutePath, pendingSync = true
            )
        )
    }

    suspend fun deleteAttachment(todoId: Long, attachmentId: Long): NetworkResult<Unit> {
        return try {
            val response = todoApi.deleteAttachment(todoId, attachmentId)
            if (response.isSuccessful) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), "Delete attachment failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    /** 업로드 대기 중인 첨부파일을 서버에 동기화 */
    suspend fun syncPendingAttachments() {
        val pending = attachmentDao.getPendingSync()
        for (entity in pending) {
            val localFile = entity.localFilePath?.let { File(it) }
            if (localFile == null || !localFile.exists()) continue
            try {
                val bytes = localFile.readBytes()
                val requestBody = bytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData(
                    "file", entity.fileName ?: "image.jpg", requestBody
                )
                val response = todoApi.uploadAttachment(entity.todoId, part)
                if (response.isSuccessful && response.body()?.success == true) {
                    val dto = response.body()!!.data!!
                    attachmentDao.markSynced(entity.id, dto.url)
                }
            } catch (_: Exception) {
                // 네트워크 실패 → 다음 동기화에서 재시도
            }
        }
    }

    /**
     * 비-2xx 응답에서 서버 오류 메시지를 추출합니다.
     * Retrofit은 비-2xx 응답에서 body()가 null이므로 errorBody()를 파싱합니다.
     */
    private fun parseErrorBody(response: retrofit2.Response<*>, fallback: String): String {
        return try {
            val errorBody = response.errorBody()?.string()
                ?: return codeError(response.code(), fallback)
            val msgMatch = """"message"\s*:\s*"([^"]+)"""".toRegex().find(errorBody)
            msgMatch?.groupValues?.get(1) ?: codeError(response.code(), fallback)
        } catch (e: Exception) {
            codeError(response.code(), fallback)
        }
    }

    private fun codeError(code: Int, fallback: String) = when (code) {
        401 -> "로그인이 필요합니다"
        403 -> "접근 권한이 없습니다"
        404 -> "데이터를 찾을 수 없습니다"
        413 -> "파일 크기가 너무 큽니다"
        in 500..599 -> "서버 오류가 발생했습니다"
        else -> fallback
    }
}
