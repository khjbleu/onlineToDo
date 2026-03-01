package com.onlinetodo.core.model

data class Category(
    val id: Long = 0,
    val name: String,
    val color: String? = null,
    val icon: String? = null,
    val userId: Long? = null,
    val teamId: Long? = null,
    val sortOrder: Int = 0
)
