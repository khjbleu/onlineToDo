package com.onlinetodo.feature.home.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlinetodo.core.model.*
import com.onlinetodo.feature.home.viewmodel.HomeViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToDetail: (Long) -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToTeam: () -> Unit,
    onNavigateToSettings: () -> Unit,
    openAddDialog: Boolean = false,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // 위젯 + 버튼으로 진입 시 할 일 추가 다이얼로그 자동 열기
    LaunchedEffect(openAddDialog) {
        if (openAddDialog) viewModel.showAddDialog()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("OnlineToDo") },
                actions = {
                    IconButton(onClick = onNavigateToCalendar) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "캘린더")
                    }
                    IconButton(onClick = onNavigateToTeam) {
                        Icon(Icons.Filled.Group, contentDescription = "팀")
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "설정")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = viewModel::showAddDialog) {
                Icon(Icons.Filled.Add, contentDescription = "할 일 추가")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 카테고리 필터
            CategoryFilterRow(
                categories = uiState.categories,
                selectedId = uiState.selectedCategoryId,
                onSelect = viewModel::selectCategory
            )

            // 상태 필터 탭
            StatusFilterRow(
                selectedStatus = uiState.selectedStatus,
                onSelect = viewModel::selectStatus
            )

            // 로딩 / 빈 상태 / 목록
            when {
                uiState.isLoading && uiState.todos.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.todos.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text("할 일이 없습니다", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("+ 버튼으로 추가해보세요", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.todos, key = { it.id }) { todo ->
                            TodoItem(
                                todo = todo,
                                onToggle = { viewModel.toggleStatus(todo.id, todo.status) },
                                onClick = { onNavigateToDetail(todo.id) },
                                onDelete = { viewModel.deleteTodo(todo.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    // 할 일 추가 다이얼로그
    if (uiState.showAddDialog) {
        AddTodoDialog(
            categories = uiState.categories,
            onDismiss = viewModel::hideAddDialog,
            onConfirm = { title, description, categoryId ->
                viewModel.createTodo(title, description, categoryId, null)
            }
        )
    }
}

@Composable
private fun CategoryFilterRow(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selectedId == null,
                onClick = { onSelect(null) },
                label = { Text("전체") }
            )
        }
        items(categories) { category ->
            FilterChip(
                selected = category.id == selectedId,
                onClick = { onSelect(if (category.id == selectedId) null else category.id) },
                label = { Text(category.name) }
            )
        }
    }
}

@Composable
private fun StatusFilterRow(
    selectedStatus: TodoStatus?,
    onSelect: (TodoStatus?) -> Unit
) {
    val statuses = listOf(null to "전체", TodoStatus.TODO to "할 일", TodoStatus.IN_PROGRESS to "진행중", TodoStatus.DONE to "완료")

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(statuses) { (status, label) ->
            FilterChip(
                selected = status == selectedStatus,
                onClick = { onSelect(if (status == selectedStatus) null else status) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun TodoItem(
    todo: Todo,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isDone = todo.status == TodoStatus.DONE

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isDone,
                onCheckedChange = { onToggle() }
            )

            Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                Text(
                    text = todo.title,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (isDone) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    // 카테고리
                    todo.categoryName?.let { cat ->
                        SuggestionChip(
                            onClick = {},
                            label = { Text(cat, fontSize = 11.sp) },
                            modifier = Modifier.height(24.dp)
                        )
                    }

                    // 우선순위
                    val priorityColor = when (todo.priority) {
                        TodoPriority.URGENT -> MaterialTheme.colorScheme.error
                        TodoPriority.HIGH -> MaterialTheme.colorScheme.tertiary
                        TodoPriority.MEDIUM -> MaterialTheme.colorScheme.primary
                        TodoPriority.LOW -> MaterialTheme.colorScheme.outline
                    }
                    val priorityLabel = when (todo.priority) {
                        TodoPriority.URGENT -> "긴급"
                        TodoPriority.HIGH -> "높음"
                        TodoPriority.MEDIUM -> "보통"
                        TodoPriority.LOW -> "낮음"
                    }
                    Text(priorityLabel, fontSize = 11.sp, color = priorityColor)

                    // 코멘트 수
                    if (todo.commentCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Comment, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.outline)
                            Text(" ${todo.commentCount}", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }

                // 데드라인
                todo.deadline?.let {
                    Text(
                        text = "마감: ${it.toString().replace("T", " ").take(16)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // 팀 뱃지
            if (todo.teamId != null) {
                Icon(
                    Icons.Filled.Group,
                    contentDescription = "팀 할 일",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "삭제",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun AddTodoDialog(
    categories: List<Category>,
    onDismiss: () -> Unit,
    onConfirm: (String, String?, Long?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("할 일 추가") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                if (categories.isNotEmpty()) {
                    Text("카테고리", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategoryId == null,
                                onClick = { selectedCategoryId = null },
                                label = { Text("없음", fontSize = 12.sp) }
                            )
                        }
                        items(categories) { cat ->
                            FilterChip(
                                selected = cat.id == selectedCategoryId,
                                onClick = { selectedCategoryId = if (cat.id == selectedCategoryId) null else cat.id },
                                label = { Text(cat.name, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onConfirm(title, description.ifBlank { null }, selectedCategoryId) },
                enabled = title.isNotBlank()
            ) { Text("추가") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}
