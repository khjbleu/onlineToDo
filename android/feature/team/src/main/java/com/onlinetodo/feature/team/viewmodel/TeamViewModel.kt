package com.onlinetodo.feature.team.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onlinetodo.core.common.util.NetworkResult
import com.onlinetodo.core.data.repository.TeamRepository
import com.onlinetodo.core.data.repository.TodoRepository
import com.onlinetodo.core.model.Team
import com.onlinetodo.core.model.TeamMember
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TeamUiState(
    val teams: List<Team> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class TeamViewModel @Inject constructor(
    private val teamRepository: TeamRepository,
    private val todoRepository: TodoRepository
) : ViewModel() {

    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TeamUiState> = combine(
        teamRepository.getMyTeams(),
        _error
    ) { teams, error ->
        TeamUiState(teams = teams, error = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TeamUiState(isLoading = true))

    private val _membersMap = MutableStateFlow<Map<Long, List<TeamMember>>>(emptyMap())
    val teamMembers: StateFlow<Map<Long, List<TeamMember>>> = _membersMap.asStateFlow()

    init {
        viewModelScope.launch { teamRepository.syncTeams() }
    }

    fun createTeam(name: String, description: String?) {
        viewModelScope.launch {
            when (val result = teamRepository.createTeam(name, description)) {
                is NetworkResult.Error -> _error.value = result.message ?: "팀 생성 실패"
                else -> {}
            }
        }
    }

    fun joinTeam(inviteCode: String) {
        viewModelScope.launch {
            when (val result = teamRepository.joinTeam(0L, inviteCode)) {
                is NetworkResult.Error -> _error.value = result.message ?: "팀 참여 실패"
                else -> {}
            }
        }
    }

    fun leaveTeam(teamId: Long) {
        viewModelScope.launch {
            when (val result = teamRepository.leaveTeam(teamId)) {
                is NetworkResult.Error -> _error.value = result.message ?: "팀 나가기 실패"
                else -> {}
            }
        }
    }

    fun loadTeamMembers(teamId: Long) {
        viewModelScope.launch {
            when (val result = teamRepository.getTeamMembers(teamId)) {
                is NetworkResult.Success -> {
                    _membersMap.update { it + (teamId to result.data) }
                }
                is NetworkResult.Error -> { /* ignore */ }
                is NetworkResult.Loading -> { /* ignore */ }
            }
        }
    }

    fun createTeamTodo(
        teamId: Long,
        title: String,
        description: String?,
        assigneeId: Long?,
        priority: String,
        startDate: String?,
        deadline: String?
    ) {
        viewModelScope.launch {
            when (val result = todoRepository.createTodo(
                title = title,
                description = description,
                teamId = teamId,
                assigneeId = assigneeId,
                priority = priority,
                startDate = startDate,
                deadline = deadline
            )) {
                is NetworkResult.Error -> _error.value = result.message ?: "팀 할 일 추가 실패"
                else -> {}
            }
        }
    }

    fun clearError() { _error.value = null }
}
