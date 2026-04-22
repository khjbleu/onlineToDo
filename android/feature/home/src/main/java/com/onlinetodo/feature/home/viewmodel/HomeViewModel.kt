package com.onlinetodo.feature.home.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onlinetodo.core.common.datastore.UserPreferencesDataStore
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
    private val todoRepository: TodoRepository,
    private val userPrefs: UserPreferencesDataStore
) : ViewModel() {

    private val _filter = MutableStateFlow(FilterState())
    private val _uiExtra = MutableStateFlow(UiExtra())

    /** 현재 로그인 사용자 ID — userId 격리의 핵심 */
    private val currentUserId: StateFlow<Long?> = userPrefs.userId
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val todos = combine(currentUserId, _filter) { userId, filter ->
        Pair(userId, filter)
    }.flatMapLatest { (userId, filter) ->
        if (userId == null) {
            // 미로그인 상태: 빈 목록 반환
            flow { emit(emptyList()) }
        } else {
            todoRepository.getFilteredTodos(
                userId = userId,
                categoryId = filter.categoryId,
                status = filter.status?.name,
                teamId = filter.teamId
            )
        }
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
            _uiExtra.value = _uiExtra.value.copy(isLoading = true, error = null)
            val syncResult = todoRepository.syncFromServer()
            todoRepository.syncCategories()
            if (syncResult is NetworkResult.Error) {
                _uiExtra.value = _uiExtra.value.copy(
                    isLoading = false,
                    error = "서버 연결 실패: ${syncResult.message}"
                )
            } else {
                _uiExtra.value = _uiExtra.value.copy(isLoading = false)
            }
        }
    }

    fun selectCategory(categoryId: Long?) {
        _filter.value = _filter.value.copy(categoryId = categoryId)
    }

    fun selectStatus(status: TodoStatus?) {
        _filter.value = _filter.value.copy(status = status)
    }

    fun createTodo(
        title: String,
        description: String?,
        categoryId: Long?,
        deadline: String?,
        priority: String = "MEDIUM",
        startDate: String? = null
    ) {
        createTodoWithImages(title, description, categoryId, deadline, priority, startDate, emptyList())
    }

    fun createTodoWithImages(
        title: String,
        description: String?,
        categoryId: Long?,
        deadline: String?,
        priority: String = "MEDIUM",
        startDate: String? = null,
        imageUris: List<Uri> = emptyList()
    ) {
        viewModelScope.launch {
            _uiExtra.value = _uiExtra.value.copy(isLoading = true, showAddDialog = false)
            when (val result = todoRepository.createTodo(
                title = title,
                description = description,
                categoryId = categoryId,
                priority = priority,
                startDate = startDate,
                deadline = deadline
            )) {
                is NetworkResult.Success -> {
                    val todoId = result.data.id
                    if (imageUris.isNotEmpty()) {
                        var uploadError: String? = null
                        imageUris.forEach { uri ->
                            when (val uploadResult = todoRepository.uploadAttachment(todoId, uri)) {
                                is NetworkResult.Error -> uploadError = uploadResult.message
                                else -> {}
                            }
                        }
                        todoRepository.syncFromServer()
                        _uiExtra.value = _uiExtra.value.copy(
                            isLoading = false,
                            error = uploadError?.let { "일부 이미지 업로드 실패: $it" }
                        )
                    } else {
                        _uiExtra.value = _uiExtra.value.copy(isLoading = false)
                    }
                }
                is NetworkResult.Error -> {
                    _uiExtra.value = _uiExtra.value.copy(
                        isLoading = false,
                        error = result.message ?: "할 일 추가에 실패했습니다"
                    )
                }
                is NetworkResult.Loading -> {}
            }
        }
    }

    fun toggleStatus(todoId: Long, currentStatus: TodoStatus) {
        val newStatus = when (currentStatus) {
            TodoStatus.TODO -> TodoStatus.IN_PROGRESS
            TodoStatus.IN_PROGRESS -> TodoStatus.DONE
            TodoStatus.DONE -> TodoStatus.TODO
        }
        viewModelScope.launch {
            when (val result = todoRepository.updateStatus(todoId, newStatus.name)) {
                is NetworkResult.Error -> {
                    _uiExtra.value = _uiExtra.value.copy(error = result.message ?: "상태 변경 실패")
                }
                else -> {}
            }
        }
    }

    fun deleteTodo(todoId: Long) {
        viewModelScope.launch {
            when (val result = todoRepository.deleteTodo(todoId)) {
                is NetworkResult.Error -> {
                    _uiExtra.value = _uiExtra.value.copy(error = result.message ?: "삭제에 실패했습니다")
                }
                else -> {}
            }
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
