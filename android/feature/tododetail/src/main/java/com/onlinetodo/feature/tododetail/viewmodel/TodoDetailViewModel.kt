package com.onlinetodo.feature.tododetail.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onlinetodo.core.common.util.NetworkResult
import com.onlinetodo.core.data.repository.TodoRepository
import com.onlinetodo.core.model.Comment
import com.onlinetodo.core.model.Todo
import com.onlinetodo.core.network.dto.UpdateTodoRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TodoDetailUiState(
    val todo: Todo? = null,
    val comments: List<Comment> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class TodoDetailViewModel @Inject constructor(
    private val todoRepository: TodoRepository
) : ViewModel() {

    private val _todoId = MutableStateFlow<Long?>(null)

    private val comments = _todoId.filterNotNull().flatMapLatest { id ->
        todoRepository.getComments(id)
    }

    private val _extra = MutableStateFlow(TodoDetailExtra())

    val uiState: StateFlow<TodoDetailUiState> = combine(
        _extra,
        comments
    ) { extra, commentList ->
        TodoDetailUiState(
            todo = extra.todo,
            comments = commentList,
            isLoading = extra.isLoading,
            error = extra.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodoDetailUiState(isLoading = true)
    )

    fun loadTodo(todoId: Long) {
        _todoId.value = todoId
        viewModelScope.launch {
            _extra.value = _extra.value.copy(isLoading = true)
            val todo = todoRepository.getTodoById(todoId)
            todoRepository.syncComments(todoId)
            _extra.value = _extra.value.copy(todo = todo, isLoading = false)
        }
    }

    fun addComment(todoId: Long, content: String) {
        viewModelScope.launch {
            todoRepository.createComment(todoId, content)
        }
    }

    fun deleteComment(commentId: Long) {
        viewModelScope.launch {
            todoRepository.deleteComment(commentId)
        }
    }

    fun uploadImage(todoId: Long, imageUri: Uri) {
        viewModelScope.launch {
            _extra.value = _extra.value.copy(isLoading = true)
            when (val result = todoRepository.uploadAttachment(todoId, imageUri)) {
                is NetworkResult.Success -> {
                    // 업로드 성공 후 todo 다시 로드
                    todoRepository.syncFromServer()
                    val updatedTodo = todoRepository.getTodoById(todoId)
                    _extra.value = _extra.value.copy(todo = updatedTodo, isLoading = false)
                }
                is NetworkResult.Error -> {
                    _extra.value = _extra.value.copy(
                        isLoading = false,
                        error = result.message
                    )
                }
                is NetworkResult.Loading -> { /* ignore */ }
            }
        }
    }

    fun deleteAttachment(todoId: Long, attachmentId: Long) {
        viewModelScope.launch {
            when (val result = todoRepository.deleteAttachment(todoId, attachmentId)) {
                is NetworkResult.Success -> {
                    todoRepository.syncFromServer()
                    val updatedTodo = todoRepository.getTodoById(todoId)
                    _extra.value = _extra.value.copy(todo = updatedTodo)
                }
                is NetworkResult.Error -> {
                    _extra.value = _extra.value.copy(error = result.message)
                }
                is NetworkResult.Loading -> { /* ignore */ }
            }
        }
    }

    fun updateTodo(
        todoId: Long,
        title: String,
        description: String?,
        priority: String?,
        categoryId: Long?,
        startDate: String?,
        deadline: String?
    ) {
        viewModelScope.launch {
            _extra.value = _extra.value.copy(isLoading = true)
            val request = UpdateTodoRequest(
                title = title,
                description = description,
                priority = priority,
                categoryId = categoryId,
                startDate = startDate,
                deadline = deadline
            )
            when (val result = todoRepository.updateTodo(todoId, request)) {
                is NetworkResult.Success -> {
                    // 첨부파일 포함 재로드 (서버 응답은 attachments 미포함)
                    val updatedTodo = todoRepository.getTodoById(todoId) ?: result.data
                    _extra.value = _extra.value.copy(todo = updatedTodo, isLoading = false)
                }
                is NetworkResult.Error -> {
                    _extra.value = _extra.value.copy(
                        isLoading = false,
                        error = result.message ?: "수정에 실패했습니다"
                    )
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun clearError() {
        _extra.value = _extra.value.copy(error = null)
    }
}

private data class TodoDetailExtra(
    val todo: Todo? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)
