package com.onlinetodo.feature.team.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlinetodo.core.model.Team
import com.onlinetodo.feature.team.viewmodel.TeamViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScreen(
    onNavigateBack: () -> Unit,
    viewModel: TeamViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("팀 관리") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로")
                    }
                },
                actions = {
                    IconButton(onClick = { showJoinDialog = true }) {
                        Icon(Icons.Filled.Login, "팀 참여")
                    }
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Filled.Add, "팀 만들기")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.teams.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Group, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.surfaceVariant)
                            Text("소속된 팀이 없습니다", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { showCreateDialog = true }) { Text("팀 만들기") }
                            TextButton(onClick = { showJoinDialog = true }) { Text("초대코드로 참여하기") }
                        }
                    }
                }
            } else {
                items(uiState.teams) { team ->
                    TeamCard(
                        team = team,
                        onCopyInviteCode = {
                            clipboard.setText(AnnotatedString(team.inviteCode))
                        },
                        onLeave = { viewModel.leaveTeam(team.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTeamDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc ->
                viewModel.createTeam(name, desc)
                showCreateDialog = false
            }
        )
    }

    if (showJoinDialog) {
        JoinTeamDialog(
            onDismiss = { showJoinDialog = false },
            onConfirm = { code ->
                viewModel.joinTeam(code)
                showJoinDialog = false
            }
        )
    }
}

@Composable
private fun TeamCard(team: Team, onCopyInviteCode: () -> Unit, onLeave: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(team.name, style = MaterialTheme.typography.titleMedium)
                    team.description?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text("멤버 ${team.memberCount}명", style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Filled.MoreVert, "더보기")
                }
            }

            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("초대코드: ${team.inviteCode}", style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = onCopyInviteCode, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.ContentCopy, "복사", modifier = Modifier.size(16.dp))
                }
            }
        }

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("팀 나가기") },
                onClick = { onLeave(); expanded = false },
                leadingIcon = { Icon(Icons.Filled.ExitToApp, null) }
            )
        }
    }
}

@Composable
private fun CreateTeamDialog(onDismiss: () -> Unit, onConfirm: (String, String?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("팀 만들기") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("팀 이름 *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("설명 (선택)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { if (name.isNotBlank()) onConfirm(name, description.ifBlank { null }) }, enabled = name.isNotBlank()) { Text("만들기") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

@Composable
private fun JoinTeamDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("팀 참여") },
        text = {
            OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("초대 코드 *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = { Button(onClick = { if (code.isNotBlank()) onConfirm(code) }, enabled = code.isNotBlank()) { Text("참여") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}
