package com.onlinetodo.ui.navigation

import kotlinx.serialization.Serializable

sealed class Screen {
    @Serializable object Login : Screen()
    @Serializable object Register : Screen()
    @Serializable object Home : Screen()
    @Serializable data class TodoDetail(val todoId: Long) : Screen()
    @Serializable object Calendar : Screen()
    @Serializable object Team : Screen()
    @Serializable object Settings : Screen()
}
