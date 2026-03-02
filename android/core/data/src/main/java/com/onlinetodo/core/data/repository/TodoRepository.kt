package com.onlinetodo.core.data.repository

import android.content.Context
import android.net.Uri
import com.onlinetodo.core.common.util.NetworkResult
import com.onlinetodo.core.data.mapper.*
import com.onlinetodo.core.database.dao.CategoryDao
import com.onlinetodo.core.database.dao.CommentDao
import com.onlinetodo.core.database.dao.TodoDao
import com.onlinetodo.core.database.entity.TodoEntity
import com.onlinetodo.core.model.*
import com.onlinetodo.core.network.api.TodoApi
import com.onlinetodo.core.network.dto.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TodoRepository @Inject constructor(
    private val todoApi: TodoApi,
    private val todoDao: TodoDao,
    private val categoryDao: CategoryDao,
    private val commentDao: CommentDao,
    @ApplicationContext private val context: Context
) {

    // ─── 할 일 목록 (Local DB → UI, 백그라운드에서 Remote 갱신) ───

    fun getMyTodos(): Flow<List<Todo>> =
        todoDao.getMyTodos().map { list -> list.map { it.toModel() } }

    fun getFilteredTodos(categoryId: Long?, status: String?, teamId: Long?): Flow<List<Todo>> =
        todoDao.getFilteredTodos(categoryId, status, teamId).map { list -> list.map { it.toModel() } }

    fun getTodayTodos(): Flow<List<Todo>> =
        todoDao.getTodayTodos().map { list -> list.map { it.toModel() } }

    fun getTodosForDateRange(start: String, end: String): Flow<List<Todo>> =
        todoDao.getTodosForDateRange(start, end).map { list -> list.map { it.toModel() } }

    suspend fun getTodoById(id: Long): Todo? =
        todoDao.getTodoById(id)?.toModel()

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
                NetworkResult.Error(response.code(), response.body()?.error?.message ?: "Unknown error")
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
                NetworkResult.Error(response.code(), response.body()?.error?.message ?: "Unknown error")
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

    suspend fun syncFromServer(): NetworkResult<Unit> {
        return try {
            val response = todoApi.getTodos(size = 200)
            if (response.isSuccessful && response.body()?.success == true) {
                val todos = response.body()!!.data!!.content
                todoDao.upsertTodos(todos.map { it.toEntity() })
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), "Sync failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Sync error")
        }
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
            val inputStream = contentResolver.openInputStream(imageUri) ?: return NetworkResult.Error(-1, "Cannot read file")
            val bytes = inputStream.use { it.readBytes() }
            val fileName = imageUri.lastPathSegment ?: "image.jpg"

            val requestBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("file", fileName, requestBody)

            val response = todoApi.uploadAttachment(todoId, part)
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()!!.data!!
                NetworkResult.Success(
                    Attachment(
                        id = dto.id,
                        type = AttachmentType.valueOf(dto.type),
                        url = dto.url,
                        fileName = dto.fileName
                    )
                )
            } else {
                NetworkResult.Error(response.code(), response.body()?.error?.message ?: "Upload failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Upload error")
        }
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
}
