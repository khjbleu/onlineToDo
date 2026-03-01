package com.onlinetodo.core.data.repository

import com.onlinetodo.core.common.util.NetworkResult
import com.onlinetodo.core.data.mapper.toEntity
import com.onlinetodo.core.data.mapper.toModel
import com.onlinetodo.core.database.dao.TeamDao
import com.onlinetodo.core.model.Team
import com.onlinetodo.core.model.TeamMember
import com.onlinetodo.core.model.TeamRole
import com.onlinetodo.core.network.api.TeamApi
import com.onlinetodo.core.network.dto.CreateTeamRequest
import com.onlinetodo.core.network.dto.JoinTeamRequest
import com.onlinetodo.core.network.dto.TeamMemberDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TeamRepository @Inject constructor(
    private val teamApi: TeamApi,
    private val teamDao: TeamDao
) {
    fun getMyTeams(): Flow<List<Team>> =
        teamDao.getAllTeams().map { list -> list.map { it.toModel() } }

    suspend fun syncTeams(): NetworkResult<Unit> {
        return try {
            val response = teamApi.getMyTeams()
            if (response.isSuccessful && response.body()?.success == true) {
                val teams = response.body()!!.data!!
                teamDao.clearAll()
                teamDao.upsertTeams(teams.map { it.toEntity() })
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), "Team sync failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Sync error")
        }
    }

    suspend fun createTeam(name: String, description: String?): NetworkResult<Team> {
        return try {
            val response = teamApi.createTeam(CreateTeamRequest(name, description))
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()!!.data!!
                teamDao.upsertTeams(listOf(dto.toEntity()))
                NetworkResult.Success(dto.toEntity().toModel())
            } else {
                NetworkResult.Error(response.code(), "Create team failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    suspend fun joinTeam(teamId: Long, inviteCode: String): NetworkResult<Team> {
        return try {
            val response = teamApi.joinTeam(teamId, JoinTeamRequest(inviteCode))
            if (response.isSuccessful && response.body()?.success == true) {
                val dto = response.body()!!.data!!
                teamDao.upsertTeams(listOf(dto.toEntity()))
                NetworkResult.Success(dto.toEntity().toModel())
            } else {
                NetworkResult.Error(response.code(), "Join team failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    suspend fun leaveTeam(teamId: Long): NetworkResult<Unit> {
        return try {
            val response = teamApi.leaveTeam(teamId)
            if (response.isSuccessful) {
                teamDao.deleteTeam(teamId)
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(response.code(), "Leave team failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }

    suspend fun getTeamMembers(teamId: Long): NetworkResult<List<TeamMember>> {
        return try {
            val response = teamApi.getTeamMembers(teamId)
            if (response.isSuccessful && response.body()?.success == true) {
                val members = response.body()!!.data!!.map { it.toTeamMember() }
                NetworkResult.Success(members)
            } else {
                NetworkResult.Error(response.code(), "Get members failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(-1, e.message ?: "Network error")
        }
    }
}

private fun TeamMemberDto.toTeamMember() = TeamMember(
    id = id,
    userId = userId,
    userName = userName,
    userProfileImageUrl = userProfileImageUrl,
    role = TeamRole.valueOf(role)
)
