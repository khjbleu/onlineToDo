package com.onlinetodo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.onlinetodo.feature.auth.screen.LoginScreen
import com.onlinetodo.feature.auth.screen.RegisterScreen
import com.onlinetodo.feature.calendar.screen.CalendarScreen
import com.onlinetodo.feature.home.screen.HomeScreen
import com.onlinetodo.feature.settings.screen.SettingsScreen
import com.onlinetodo.feature.team.screen.TeamScreen
import com.onlinetodo.feature.tododetail.screen.TodoDetailScreen
import com.onlinetodo.ui.navigation.Screen

@Composable
fun OnlineToDoNavHost(
    navController: NavHostController = rememberNavController(),
    startDestination: Screen = Screen.Login,
    initialTodoId: Long? = null,
    initialQuickAdd: Boolean = false
) {
    // 자동 로그인(startDestination=Home) 상태에서 딥링크 처리
    // 로그인 화면을 거치지 않아도 initialTodoId가 있으면 TodoDetail로 즉시 이동
    LaunchedEffect(startDestination, initialTodoId) {
        if (startDestination == Screen.Home && initialTodoId != null) {
            navController.navigate(Screen.TodoDetail(initialTodoId))
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable<Screen.Login> {
            LoginScreen(
                onLoginSuccess = {
                    val destination = when {
                        initialTodoId != null -> Screen.TodoDetail(initialTodoId)
                        else -> Screen.Home
                    }
                    navController.navigate(destination) {
                        popUpTo(Screen.Login) { inclusive = true }
                    }
                },
                onNavigateToRegister = { navController.navigate(Screen.Register) }
            )
        }

        composable<Screen.Register> {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(Screen.Home) {
                        popUpTo(Screen.Login) { inclusive = true }
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<Screen.Home> {
            HomeScreen(
                onNavigateToDetail = { todoId ->
                    navController.navigate(Screen.TodoDetail(todoId))
                },
                onNavigateToCalendar = { navController.navigate(Screen.Calendar) },
                onNavigateToTeam = { navController.navigate(Screen.Team) },
                onNavigateToSettings = { navController.navigate(Screen.Settings) },
                openAddDialog = initialQuickAdd
            )
        }

        composable<Screen.TodoDetail> { backStackEntry ->
            val args = backStackEntry.toRoute<Screen.TodoDetail>()
            TodoDetailScreen(
                todoId = args.todoId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<Screen.Calendar> {
            CalendarScreen(
                onNavigateToDetail = { todoId ->
                    navController.navigate(Screen.TodoDetail(todoId))
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<Screen.Team> {
            TeamScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<Screen.Settings> {
            SettingsScreen(
                onLogout = {
                    navController.navigate(Screen.Login) {
                        popUpTo(Screen.Home) { inclusive = true }
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
