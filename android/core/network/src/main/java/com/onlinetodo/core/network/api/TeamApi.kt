package com.onlinetodo.core.network.api

import com.onlinetodo.core.network.dto.*
import retrofit2.Response
import retrofit2.http.*

interface TeamApi {
    @GET("api/teams")
    suspend fun getMyTeams(): Response<ApiResponse<List<TeamDto>>>

    @GET("api/teams/{id}/members")
    suspend fun getTeamMembers(@Path("id") id: Long): Response<ApiResponse<List<TeamMemberDto>>>

    @POST("api/teams")
    suspend fun createTeam(@Body request: CreateTeamRequest): Response<ApiResponse<TeamDto>>

    @POST("api/teams/{id}/join")
    suspend fun joinTeam(
        @Path("id") id: Long,
        @Body request: JoinTeamRequest
    ): Response<ApiResponse<TeamDto>>

    @DELETE("api/teams/{id}/leave")
    suspend fun leaveTeam(@Path("id") id: Long): Response<ApiResponse<Unit>>
}
