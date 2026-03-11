package com.onlinetodo.feature.home.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.onlinetodo.core.model.*
import com.onlinetodo.feature.home.viewmodel.HomeViewModel
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToDetail: (Long) -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToTeam: () -> Unit,
    onNavigateToSettings: () -> Unit,
    quickAddCounter: Int = 0,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // 에러 발생 시 Snackbar 표시
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Short)
            viewModel.clearError()
        }
    }

    // 위젯 + 버튼으로 진입 시 할 일 추가 다이얼로그 자동 열기
    // 카운터가 변할 때마다 트리거 (Boolean과 달리 매번 증가하므로 항상 recomposition)
    LaunchedEffect(quickAddCounter) {
        if (quickAddCounter > 0) viewModel.showAddDialog()
    }

    // 삭제 확인 대상 Todo
    var todoToDelete by remember { mutableStateOf<Todo?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                                onDelete = { todoToDelete = todo }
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
            onConfirm = { title, description, categoryId, priority, startDate, deadline, imageUris ->
                viewModel.createTodoWithImages(title, description, categoryId, deadline, priority, startDate, imageUris)
            }
        )
    }

    // 삭제 확인 다이얼로그
    todoToDelete?.let { todo ->
        AlertDialog(
            onDismissRequest = { todoToDelete = null },
            title = { Text("할 일 삭제") },
            text = { Text("\"${todo.title}\"을(를) 삭제하시겠습니까?\n이 작업은 되돌릴 수 없습니다.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTodo(todo.id)
                        todoToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) { Text("삭제") }
            },
            dismissButton = {
                TextButton(onClick = { todoToDelete = null }) { Text("취소") }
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

    // 3-상태 아이콘 및 색상
    val (statusIcon, statusColor) = when (todo.status) {
        TodoStatus.TODO -> Icons.Filled.RadioButtonUnchecked to MaterialTheme.colorScheme.outline
        TodoStatus.IN_PROGRESS -> Icons.Filled.PlayCircle to MaterialTheme.colorScheme.secondary
        TodoStatus.DONE -> Icons.Filled.CheckCircle to MaterialTheme.colorScheme.primary
    }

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
            IconButton(onClick = onToggle, modifier = Modifier.size(40.dp)) {
                Icon(
                    statusIcon,
                    contentDescription = "상태 변경",
                    tint = statusColor,
                    modifier = Modifier.size(28.dp)
                )
            }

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

                // 시작일 ~ 마감일
                val dateInfo = buildString {
                    todo.startDate?.let { append("시작: ${it.toString().replace("T", " ").take(10)}") }
                    if (todo.startDate != null && todo.deadline != null) append("  →  ")
                    todo.deadline?.let { append("마감: ${it.toString().replace("T", " ").take(10)}") }
                }
                if (dateInfo.isNotEmpty()) {
                    Text(
                        text = dateInfo,
                        fontSize = 11.sp,
                        color = if (todo.deadline != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTodoDialog(
    categories: List<Category>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String?, categoryId: Long?, priority: String, startDate: String?, deadline: String?, imageUris: List<Uri>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedPriority by remember { mutableStateOf("MEDIUM") }
    var startDateText by remember { mutableStateOf("") }
    var deadlineText by remember { mutableStateOf("") }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }
    var priorityExpanded by remember { mutableStateOf(false) }
    val selectedImages = remember { mutableStateListOf<Uri>() }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        selectedImages.addAll(uris)
    }

    val priorities = listOf("LOW" to "낮음", "MEDIUM" to "보통", "HIGH" to "높음", "URGENT" to "긴급")
    val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("할 일 추가") },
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

                // 우선순위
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
                                onClick = { selectedPriority = value; priorityExpanded = false }
                            )
                        }
                    }
                }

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

                // 시작일
                OutlinedTextField(
                    value = startDateText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("시작일 (선택)") },
                    trailingIcon = {
                        Row {
                            if (startDateText.isNotEmpty()) {
                                IconButton(onClick = { startDateText = "" }) {
                                    Icon(Icons.Filled.Clear, "초기화", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { showStartDatePicker = true }) {
                                Icon(Icons.Filled.CalendarMonth, "날짜 선택")
                            }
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
                        Row {
                            if (deadlineText.isNotEmpty()) {
                                IconButton(onClick = { deadlineText = "" }) {
                                    Icon(Icons.Filled.Clear, "초기화", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { showDeadlinePicker = true }) {
                                Icon(Icons.Filled.CalendarMonth, "날짜 선택")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // 이미지 첨부
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("이미지 첨부", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { imagePickerLauncher.launch("image/*") }) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("추가")
                    }
                }

                if (selectedImages.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedImages.size) { index ->
                            Box {
                                AsyncImage(
                                    model = selectedImages[index],
                                    contentDescription = "첨부 이미지",
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = { selectedImages.removeAt(index) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "제거",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) onConfirm(
                        title,
                        description.ifBlank { null },
                        selectedCategoryId,
                        selectedPriority,
                        startDateText.ifBlank { null }?.let { "${it}T00:00:00" },
                        deadlineText.ifBlank { null }?.let { "${it}T23:59:59" },
                        selectedImages.toList()
                    )
                },
                enabled = title.isNotBlank()
            ) { Text("추가") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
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
        ) { DatePicker(state = state) }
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
        ) { DatePicker(state = state) }
    }
}
