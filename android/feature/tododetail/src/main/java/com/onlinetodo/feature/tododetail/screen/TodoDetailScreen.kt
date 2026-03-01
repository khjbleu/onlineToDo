package com.onlinetodo.feature.tododetail.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlinetodo.core.model.*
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

    LaunchedEffect(todoId) {
        viewModel.loadTodo(todoId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.todo?.title ?: "할 일 상세") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                }
            )
        },
        bottomBar = {
            // 코멘트 입력창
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 할 일 정보 카드
            uiState.todo?.let { todo ->
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(todo.title, style = MaterialTheme.typography.titleMedium)

                            todo.description?.let { desc ->
                                Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            HorizontalDivider()

                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                InfoChip("상태", todo.status.name)
                                InfoChip("우선순위", todo.priority.name)
                            }

                            todo.categoryName?.let { InfoChip("카테고리", it) }
                            todo.deadline?.let { InfoChip("마감일", it.toString().replace("T", " ").take(16)) }
                            todo.assigneeName?.let { InfoChip("담당자", it) }
                        }
                    }
                }

                // 첨부파일 섹션
                if (todo.attachments.isNotEmpty()) {
                    item {
                        Text("첨부파일", style = MaterialTheme.typography.titleSmall)
                    }
                    items(todo.attachments) { attachment ->
                        AttachmentItem(attachment)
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

@Composable
private fun InfoChip(label: String, value: String) {
    Row {
        Text("$label: ", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 13.sp)
    }
}

@Composable
private fun AttachmentItem(attachment: Attachment) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (attachment.type == AttachmentType.LINK) Icons.Filled.Link else Icons.Filled.Image,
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
                Text(comment.userName, style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = { onDelete(comment.id) }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "삭제", modifier = Modifier.size(14.dp))
                }
            }
            Text(comment.content, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
