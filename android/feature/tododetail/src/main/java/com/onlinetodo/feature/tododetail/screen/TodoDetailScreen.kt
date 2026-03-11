package com.onlinetodo.feature.tododetail.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.onlinetodo.core.common.util.formatRelativeTime
import com.onlinetodo.core.model.*
import com.onlinetodo.core.network.BuildConfig
import com.onlinetodo.feature.tododetail.viewmodel.TodoDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoDetailScreen(
    todoId: Long,
    onNavigateBack: () -> Unit,
    viewModel: TodoDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var commentText by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    // 편집 모드 상태
    var isEditMode by remember { mutableStateOf(false) }
    var editTitle by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editPriority by remember { mutableStateOf("MEDIUM") }
    var editStartDate by remember { mutableStateOf("") }
    var editDeadline by remember { mutableStateOf("") }
    var showEditStartDatePicker by remember { mutableStateOf(false) }
    var showEditDeadlinePicker by remember { mutableStateOf(false) }
    var editPriorityExpanded by remember { mutableStateOf(false) }

    val priorities = listOf("LOW" to "낮음", "MEDIUM" to "보통", "HIGH" to "높음", "URGENT" to "긴급")
    val dateFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")

    // todo 로드 시 편집 필드 초기화
    LaunchedEffect(uiState.todo) {
        uiState.todo?.let { todo ->
            editTitle = todo.title
            editDescription = todo.description ?: ""
            editPriority = todo.priority.name
            editStartDate = todo.startDate?.format(dateFormatter) ?: ""
            editDeadline = todo.deadline?.format(dateFormatter) ?: ""
        }
    }

    // 이미지 피커 런처
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.uploadImage(todoId, it) }
    }

    LaunchedEffect(todoId) {
        viewModel.loadTodo(todoId)
    }

    // 에러 스낵바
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
                title = { Text(if (isEditMode) "편집" else (uiState.todo?.title ?: "할 일 상세")) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isEditMode) {
                            isEditMode = false
                            // 편집 취소 → 원래 값 복원
                            uiState.todo?.let { todo ->
                                editTitle = todo.title
                                editDescription = todo.description ?: ""
                                editPriority = todo.priority.name
                                editStartDate = todo.startDate?.format(dateFormatter) ?: ""
                                editDeadline = todo.deadline?.format(dateFormatter) ?: ""
                            }
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(
                            if (isEditMode) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isEditMode) "취소" else "뒤로"
                        )
                    }
                },
                actions = {
                    if (isEditMode) {
                        TextButton(
                            onClick = {
                                if (editTitle.isNotBlank()) {
                                    viewModel.updateTodo(
                                        todoId = todoId,
                                        title = editTitle,
                                        description = editDescription.ifBlank { null },
                                        priority = editPriority,
                                        categoryId = uiState.todo?.categoryId,
                                        startDate = editStartDate.ifBlank { null }?.let { "${it}T00:00:00" },
                                        deadline = editDeadline.ifBlank { null }?.let { "${it}T23:59:59" }
                                    )
                                    isEditMode = false
                                }
                            },
                            enabled = editTitle.isNotBlank()
                        ) {
                            Text("저장", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        IconButton(onClick = { isEditMode = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = "편집")
                        }
                        IconButton(onClick = { imagePickerLauncher.launch("image/*") }) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "이미지 첨부")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .navigationBarsPadding()
                        .imePadding(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("코멘트를 입력하세요...") },
                        modifier = Modifier.weight(1f),
                        maxLines = 3
                    )
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                viewModel.addComment(todoId, commentText)
                                commentText = ""
                            }
                        },
                        enabled = commentText.isNotBlank()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "전송")
                    }
                }
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading && uiState.todo == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.todo?.let { todo ->
                    // 할 일 정보 카드
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isEditMode) {
                                    // === 편집 모드 ===
                                    OutlinedTextField(
                                        value = editTitle,
                                        onValueChange = { editTitle = it },
                                        label = { Text("제목") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = editDescription,
                                        onValueChange = { editDescription = it },
                                        label = { Text("설명") },
                                        minLines = 2,
                                        maxLines = 5,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // 우선순위 드롭다운
                                    ExposedDropdownMenuBox(
                                        expanded = editPriorityExpanded,
                                        onExpandedChange = { editPriorityExpanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = priorities.first { it.first == editPriority }.second,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("우선순위") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = editPriorityExpanded) },
                                            modifier = Modifier.menuAnchor().fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = editPriorityExpanded,
                                            onDismissRequest = { editPriorityExpanded = false }
                                        ) {
                                            priorities.forEach { (value, label) ->
                                                DropdownMenuItem(
                                                    text = { Text(label) },
                                                    onClick = { editPriority = value; editPriorityExpanded = false }
                                                )
                                            }
                                        }
                                    }

                                    // 시작일
                                    OutlinedTextField(
                                        value = editStartDate,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("시작일") },
                                        trailingIcon = {
                                            Row {
                                                if (editStartDate.isNotEmpty()) {
                                                    IconButton(onClick = { editStartDate = "" }) {
                                                        Icon(Icons.Filled.Clear, "초기화", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                IconButton(onClick = { showEditStartDatePicker = true }) {
                                                    Icon(Icons.Filled.CalendarMonth, "날짜 선택")
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // 마감일
                                    OutlinedTextField(
                                        value = editDeadline,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("마감일") },
                                        trailingIcon = {
                                            Row {
                                                if (editDeadline.isNotEmpty()) {
                                                    IconButton(onClick = { editDeadline = "" }) {
                                                        Icon(Icons.Filled.Clear, "초기화", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                IconButton(onClick = { showEditDeadlinePicker = true }) {
                                                    Icon(Icons.Filled.CalendarMonth, "날짜 선택")
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    // === 보기 모드 ===
                                    Text(todo.title, style = MaterialTheme.typography.titleMedium)

                                    todo.description?.let { desc ->
                                        Text(
                                            desc,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    HorizontalDivider()

                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        val statusLabel = when (todo.status) {
                                            TodoStatus.TODO -> "할 일"
                                            TodoStatus.IN_PROGRESS -> "진행중"
                                            TodoStatus.DONE -> "완료"
                                        }
                                        InfoChip("상태", statusLabel)
                                        val priorityLabel = when (todo.priority) {
                                            TodoPriority.URGENT -> "긴급"
                                            TodoPriority.HIGH -> "높음"
                                            TodoPriority.MEDIUM -> "보통"
                                            TodoPriority.LOW -> "낮음"
                                        }
                                        InfoChip("우선순위", priorityLabel)
                                    }

                                    todo.categoryName?.let { InfoChip("카테고리", it) }
                                    todo.startDate?.let {
                                        InfoChip("시작일", it.format(dateFormatter))
                                    }
                                    todo.deadline?.let {
                                        InfoChip("마감일", it.format(dateFormatter))
                                    }
                                    todo.assigneeName?.let { InfoChip("담당자", it) }
                                    InfoChip("작성일", formatRelativeTime(todo.createdAt))
                                }
                            }
                        }
                    }

                    // 이미지 첨부파일 섹션
                    val imageAttachments = todo.attachments.filter { it.type == AttachmentType.IMAGE }
                    val linkAttachments = todo.attachments.filter { it.type == AttachmentType.LINK }

                    if (imageAttachments.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "이미지 (${imageAttachments.size})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                        item {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(imageAttachments, key = { it.id }) { attachment ->
                                    ImageAttachmentItem(
                                        attachment = attachment,
                                        onDelete = {
                                            viewModel.deleteAttachment(todoId, attachment.id)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 링크 첨부파일
                    if (linkAttachments.isNotEmpty()) {
                        item {
                            Text("링크", style = MaterialTheme.typography.titleSmall)
                        }
                        items(linkAttachments, key = { it.id }) { attachment ->
                            LinkAttachmentItem(attachment)
                        }
                    }
                }

                // 코멘트 섹션
                item {
                    Text(
                        "코멘트 (${uiState.comments.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                if (uiState.comments.isEmpty()) {
                    item {
                        Text(
                            "첫 번째 코멘트를 남겨보세요",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(uiState.comments, key = { it.id }) { comment ->
                        CommentItem(
                            comment = comment,
                            onDelete = { viewModel.deleteComment(it) }
                        )
                    }
                }
            }
        }
    }

    // 편집 모드 시작일 DatePicker
    if (showEditStartDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showEditStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val date = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        editStartDate = date.format(dateFormatter)
                    }
                    showEditStartDatePicker = false
                }) { Text("확인") }
            },
            dismissButton = { TextButton(onClick = { showEditStartDatePicker = false }) { Text("취소") } }
        ) { DatePicker(state = state) }
    }

    // 편집 모드 마감일 DatePicker
    if (showEditDeadlinePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showEditDeadlinePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val date = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        editDeadline = date.format(dateFormatter)
                    }
                    showEditDeadlinePicker = false
                }) { Text("확인") }
            },
            dismissButton = { TextButton(onClick = { showEditDeadlinePicker = false }) { Text("취소") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun InfoChip(label: String, value: String) {
    Row {
        Text("$label: ", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp)
    }
}

@Composable
private fun ImageAttachmentItem(attachment: Attachment, onDelete: () -> Unit) {
    // 로컬 파일 우선, 없으면 서버 URL 폴백
    val imageModel: Any = if (!attachment.localFilePath.isNullOrEmpty() &&
        java.io.File(attachment.localFilePath).exists()
    ) {
        java.io.File(attachment.localFilePath)
    } else if (attachment.url.isNotEmpty()) {
        if (attachment.url.startsWith("http")) attachment.url
        else BuildConfig.BASE_URL.trimEnd('/') + attachment.url
    } else {
        "" // pendingSync 상태에서 로컬 파일도 없는 경우
    }

    Card(
        modifier = Modifier.size(160.dp)
    ) {
        Box {
            AsyncImage(
                model = imageModel,
                contentDescription = attachment.fileName,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            // 삭제 버튼
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(28.dp)
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "삭제",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun LinkAttachmentItem(attachment: Attachment) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = attachment.fileName ?: attachment.url,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CommentItem(comment: Comment, onDelete: (Long) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(comment.userName, style = MaterialTheme.typography.labelMedium)
                    Text(
                        formatRelativeTime(comment.createdAt),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onDelete(comment.id) }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "삭제", modifier = Modifier.size(14.dp))
                }
            }
            Text(comment.content, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
