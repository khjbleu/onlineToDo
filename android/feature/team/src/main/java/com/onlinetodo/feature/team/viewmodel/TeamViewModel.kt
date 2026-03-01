package com.onlinetodo.feature.team.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onlinetodo.core.data.repository.TeamRepository
import com.onlinetodo.core.model.Team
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
    private val teamRepository: TeamRepository
) : ViewModel() {

    val uiState: StateFlow<TeamUiState> = teamRepository.getMyTeams()
        .map { TeamUiState(teams = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TeamUiState(isLoading = true))

    init {
        viewModelScope.launch { teamRepository.syncTeams() }
    }

    fun createTeam(name: String, description: String?) {
        viewModelScope.launch { teamRepository.createTeam(name, description) }
    }

    fun joinTeam(inviteCode: String) {
        viewModelScope.launch { teamRepository.joinTeam(0L, inviteCode) }
    }

    fun leaveTeam(teamId: Long) {
        viewModelScope.launch { teamRepository.leaveTeam(teamId) }
    }
}
