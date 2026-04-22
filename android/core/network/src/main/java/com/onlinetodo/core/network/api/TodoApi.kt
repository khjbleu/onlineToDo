package com.onlinetodo.core.network.api

import com.onlinetodo.core.network.dto.*
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

interface TodoApi {
    @GET("api/todos")
    suspend fun getTodos(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 50,
        @Query("categoryId") categoryId: Long? = null,
        @Query("status") status: String? = null,
        @Query("teamId") teamId: Long? = null
    ): Response<ApiResponse<PagedResponse<TodoDto>>>

    @GET("api/todos/{id}")
    suspend fun getTodo(@Path("id") id: Long): Response<ApiResponse<TodoDto>>

    @POST("api/todos")
    suspend fun createTodo(@Body request: CreateTodoRequest): Response<ApiResponse<TodoDto>>

    @PUT("api/todos/{id}")
    suspend fun updateTodo(
        @Path("id") id: Long,
        @Body request: UpdateTodoRequest
    ): Response<ApiResponse<TodoDto>>

    @PATCH("api/todos/{id}/status")
    suspend fun updateStatus(
        @Path("id") id: Long,
        @Body request: UpdateStatusRequest
    ): Response<ApiResponse<TodoDto>>

    @DELETE("api/todos/{id}")
    suspend fun deleteTodo(@Path("id") id: Long): Response<ApiResponse<Unit>>

    @GET("api/categories")
    suspend fun getCategories(): Response<ApiResponse<List<CategoryDto>>>

    @POST("api/categories")
    suspend fun createCategory(@Body request: CreateCategoryRequest): Response<ApiResponse<CategoryDto>>

    @DELETE("api/categories/{id}")
    suspend fun deleteCategory(@Path("id") id: Long): Response<ApiResponse<Unit>>

    @GET("api/todos/{todoId}/comments")
    suspend fun getComments(@Path("todoId") todoId: Long): Response<ApiResponse<List<CommentDto>>>

    @POST("api/todos/{todoId}/comments")
    suspend fun createComment(
        @Path("todoId") todoId: Long,
        @Body request: CreateCommentRequest
    ): Response<ApiResponse<CommentDto>>

    @DELETE("api/comments/{id}")
    suspend fun deleteComment(@Path("id") id: Long): Response<ApiResponse<Unit>>

    @Multipart
    @POST("api/todos/{todoId}/attachments")
    suspend fun uploadAttachment(
        @Path("todoId") todoId: Long,
        @Part file: MultipartBody.Part
    ): Response<ApiResponse<AttachmentDto>>

    @DELETE("api/todos/{todoId}/attachments/{attachmentId}")
    suspend fun deleteAttachment(
        @Path("todoId") todoId: Long,
        @Path("attachmentId") attachmentId: Long
    ): Response<ApiResponse<Unit>>

    @GET("api/sync")
    suspend fun sync(@Query("since") since: String): Response<ApiResponse<List<TodoDto>>>
}
