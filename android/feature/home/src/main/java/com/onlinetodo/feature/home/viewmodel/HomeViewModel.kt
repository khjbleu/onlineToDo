package com.onlinetodo.feature.home.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onlinetodo.core.common.util.NetworkResult
import com.onlinetodo.core.data.repository.TodoRepository
import com.onlinetodo.core.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val todos: List<Todo> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val selectedStatus: TodoStatus? = null,
    val selectedTeamId: Long? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val showAddDialog: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val todoRepository: TodoRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(FilterState())
    private val _uiExtra = MutableStateFlow(UiExtra())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val todos = _filter.flatMapLatest { filter ->
        todoRepository.getFilteredTodos(
            categoryId = filter.categoryId,
            status = filter.status?.name,
            teamId = filter.teamId
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        todos,
        todoRepository.getCategories(),
        _filter,
        _uiExtra
    ) { todoList, categoryList, filter, extra ->
        HomeUiState(
            todos = todoList,
            categories = categoryList,
            selectedCategoryId = filter.categoryId,
            selectedStatus = filter.status,
            selectedTeamId = filter.teamId,
            isLoading = extra.isLoading,
            error = extra.error,
            showAddDialog = extra.showAddDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiExtra.value = _uiExtra.value.copy(isLoading = true)
            todoRepository.syncFromServer()
            todoRepository.syncCategories()
            _uiExtra.value = _uiExtra.value.copy(isLoading = false)
        }
    }

    fun selectCategory(categoryId: Long?) {
        _filter.value = _filter.value.copy(categoryId = categoryId)
    }

    fun selectStatus(status: TodoStatus?) {
        _filter.value = _filter.value.copy(status = status)
    }

    fun createTodo(title: String, description: String?, categoryId: Long?, deadline: String?, priority: String = "MEDIUM") {
        viewModelScope.launch {
            _uiExtra.value = _uiExtra.value.copy(isLoading = true, showAddDialog = false)
            todoRepository.createTodo(
                title = title,
                description = description,
                categoryId = categoryId,
                priority = priority,
                deadline = deadline
            )
            _uiExtra.value = _uiExtra.value.copy(isLoading = false)
        }
    }

    fun toggleStatus(todoId: Long, currentStatus: TodoStatus) {
        val newStatus = if (currentStatus == TodoStatus.DONE) TodoStatus.TODO else TodoStatus.DONE
        viewModelScope.launch {
            todoRepository.updateStatus(todoId, newStatus.name)
        }
    }

    fun deleteTodo(todoId: Long) {
        viewModelScope.launch {
            todoRepository.deleteTodo(todoId)
        }
    }

    fun showAddDialog() { _uiExtra.value = _uiExtra.value.copy(showAddDialog = true) }
    fun hideAddDialog() { _uiExtra.value = _uiExtra.value.copy(showAddDialog = false) }
    fun clearError() { _uiExtra.value = _uiExtra.value.copy(error = null) }
}

private data class FilterState(
    val categoryId: Long? = null,
    val status: TodoStatus? = null,
    val teamId: Long? = null
)

private data class UiExtra(
    val isLoading: Boolean = false,
    val error: String? = null,
    val showAddDialog: Boolean = false
)
