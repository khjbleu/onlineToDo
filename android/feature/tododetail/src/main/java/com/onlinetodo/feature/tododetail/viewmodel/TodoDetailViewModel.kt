package com.onlinetodo.feature.tododetail.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onlinetodo.core.data.repository.TodoRepository
import com.onlinetodo.core.model.Comment
import com.onlinetodo.core.model.Todo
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
}

private data class TodoDetailExtra(
    val todo: Todo? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)
