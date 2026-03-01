package com.onlinetodo.feature.settings.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlinetodo.feature.settings.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onLogout: () -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoggedOut) {
        if (uiState.isLoggedOut) onLogout()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("설정") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 사용자 정보
            uiState.userName?.let { name ->
                ListItem(
                    headlineContent = { Text(name) },
                    supportingContent = { Text(uiState.userEmail ?: "") },
                    leadingContent = {
                        Icon(Icons.Filled.AccountCircle, null, modifier = Modifier.size(48.dp))
                    }
                )
                HorizontalDivider()
            }

            // 알림 설정
            SettingsSection("알림") {
                SwitchSettingsItem(
                    title = "오늘 할 일 알림",
                    subtitle = "매일 아침 오늘의 할 일을 알려드립니다",
                    checked = uiState.dailyNotificationEnabled,
                    onCheckedChange = viewModel::setDailyNotification
                )
                SwitchSettingsItem(
                    title = "마감일 알림",
                    subtitle = "마감일이 다가오면 알려드립니다",
                    checked = uiState.deadlineNotificationEnabled,
                    onCheckedChange = viewModel::setDeadlineNotification
                )
                SwitchSettingsItem(
                    title = "팀 활동 알림",
                    subtitle = "팀원의 활동을 알려드립니다",
                    checked = uiState.teamNotificationEnabled,
                    onCheckedChange = viewModel::setTeamNotification
                )
            }

            HorizontalDivider()

            // 계정 관리
            SettingsSection("계정") {
                ClickableSettingsItem(
                    title = "로그아웃",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    onClick = viewModel::logout
                )
                ClickableSettingsItem(
                    title = "계정 삭제",
                    icon = Icons.Filled.DeleteForever,
                    textColor = MaterialTheme.colorScheme.error,
                    onClick = { showDeleteDialog = true }
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("계정 삭제") },
            text = { Text("계정을 삭제하면 모든 데이터가 영구적으로 삭제됩니다. 계속하시겠습니까?") },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteAccount(); showDeleteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("삭제") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("취소") } }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
    content()
}

@Composable
private fun SwitchSettingsItem(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle, style = MaterialTheme.typography.bodySmall) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) }
    )
}

@Composable
private fun ClickableSettingsItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    textColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title, color = textColor) },
        leadingContent = { Icon(icon, null, tint = textColor) },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

