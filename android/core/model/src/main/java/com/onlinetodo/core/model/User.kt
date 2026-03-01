package com.onlinetodo.core.model

data class User(
    val id: Long = 0,
    val email: String,
    val name: String,
    val profileImageUrl: String? = null,
    val provider: AuthProvider = AuthProvider.LOCAL
)

enum class AuthProvider { LOCAL, GOOGLE, NAVER, KAKAO }
