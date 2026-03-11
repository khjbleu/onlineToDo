package com.onlinetodo.feature.team.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.onlinetodo.core.model.TeamMember
import com.onlinetodo.feature.team.viewmodel.TeamViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScreen(
    onNavigateBack: () -> Unit,
    viewModel: TeamViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val membersMap by viewModel.teamMembers.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var addTodoForTeam by remember { mutableStateOf<Team?>(null) }
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    // 에러 발생 시 Snackbar 표시
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Short)
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                        onLeave = { viewModel.leaveTeam(team.id) },
                        onAddTodo = {
                            viewModel.loadTeamMembers(team.id)
                            addTodoForTeam = team
                        }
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

    addTodoForTeam?.let { team ->
        AddTeamTodoDialog(
            teamName = team.name,
            members = membersMap[team.id] ?: emptyList(),
            onDismiss = { addTodoForTeam = null },
            onConfirm = { title, desc, assigneeId, priority, startDate, deadline ->
                viewModel.createTeamTodo(
                    teamId = team.id,
                    title = title,
                    description = desc,
                    assigneeId = assigneeId,
                    priority = priority,
                    startDate = startDate,
                    deadline = deadline
                )
                addTodoForTeam = null
            }
        )
    }
}

@Composable
private fun TeamCard(
    team: Team,
    onCopyInviteCode: () -> Unit,
    onLeave: () -> Unit,
    onAddTodo: () -> Unit
) {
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
                IconButton(onClick = onAddTodo) {
                    Icon(Icons.Filled.AddTask, "할 일 추가")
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

            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))

            OutlinedButton(
                onClick = onAddTodo,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(
                    Icons.Filled.AddTask,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("팀 할 일 추가")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTeamTodoDialog(
    teamName: String,
    members: List<TeamMember>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String?, assigneeId: Long?, priority: String, startDate: String?, deadline: String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedAssigneeId by remember { mutableStateOf<Long?>(null) }
    var selectedPriority by remember { mutableStateOf("MEDIUM") }
    var startDateText by remember { mutableStateOf("") }
    var deadlineText by remember { mutableStateOf("") }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }
    var assigneeExpanded by remember { mutableStateOf(false) }
    var priorityExpanded by remember { mutableStateOf(false) }

    val priorities = listOf("LOW" to "낮음", "MEDIUM" to "보통", "HIGH" to "높음", "URGENT" to "긴급")
    val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$teamName 할 일 추가") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("제목 *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("설명 (선택)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // 우선순위 선택
                ExposedDropdownMenuBox(
                    expanded = priorityExpanded,
                    onExpandedChange = { priorityExpanded = it }
                ) {
                    OutlinedTextField(
                        value = priorities.first { it.first == selectedPriority }.second,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("우선순위") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = priorityExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = priorityExpanded, onDismissRequest = { priorityExpanded = false }) {
                        priorities.forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedPriority = value
                                    priorityExpanded = false
                                }
                            )
                        }
                    }
                }

                // 담당자 선택
                if (members.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = assigneeExpanded,
                        onExpandedChange = { assigneeExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = members.find { it.userId == selectedAssigneeId }?.userName ?: "미지정",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("담당자") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = assigneeExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = assigneeExpanded, onDismissRequest = { assigneeExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("미지정") },
                                onClick = { selectedAssigneeId = null; assigneeExpanded = false }
                            )
                            members.forEach { member ->
                                DropdownMenuItem(
                                    text = { Text(member.userName) },
                                    onClick = { selectedAssigneeId = member.userId; assigneeExpanded = false }
                                )
                            }
                        }
                    }
                }

                // 시작일
                OutlinedTextField(
                    value = startDateText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("시작일 (선택)") },
                    trailingIcon = {
                        IconButton(onClick = { showStartDatePicker = true }) {
                            Icon(Icons.Filled.CalendarMonth, "날짜 선택")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // 마감일
                OutlinedTextField(
                    value = deadlineText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("마감일 (선택)") },
                    trailingIcon = {
                        IconButton(onClick = { showDeadlinePicker = true }) {
                            Icon(Icons.Filled.CalendarMonth, "날짜 선택")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(
                            title,
                            description.ifBlank { null },
                            selectedAssigneeId,
                            selectedPriority,
                            startDateText.ifBlank { null }?.let { "${it}T00:00:00" },
                            deadlineText.ifBlank { null }?.let { "${it}T23:59:59" }
                        )
                    }
                },
                enabled = title.isNotBlank()
            ) { Text("추가") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )

    if (showStartDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val date = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        startDateText = date.format(dateFormatter)
                    }
                    showStartDatePicker = false
                }) { Text("확인") }
            },
            dismissButton = { TextButton(onClick = { showStartDatePicker = false }) { Text("취소") } }
        ) {
            DatePicker(state = state)
        }
    }

    if (showDeadlinePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDeadlinePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val date = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        deadlineText = date.format(dateFormatter)
                    }
                    showDeadlinePicker = false
                }) { Text("확인") }
            },
            dismissButton = { TextButton(onClick = { showDeadlinePicker = false }) { Text("취소") } }
        ) {
            DatePicker(state = state)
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
