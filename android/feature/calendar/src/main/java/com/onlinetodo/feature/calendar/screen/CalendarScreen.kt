package com.onlinetodo.feature.calendar.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onlinetodo.core.model.Todo
import com.onlinetodo.core.model.TodoPriority
import com.onlinetodo.core.model.TodoStatus
import com.onlinetodo.feature.calendar.viewmodel.CalendarViewModel
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNavigateToDetail: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("캘린더") },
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
            // 월 네비게이션
            MonthNavigator(
                yearMonth = uiState.currentMonth,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth
            )

            // 요일 헤더
            DayOfWeekHeader()

            // Outlook 스타일 달력 (주 단위 바 표시) — 스크롤 가능 영역
            Box(
                modifier = Modifier
                    .weight(0.65f)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlookCalendarGrid(
                    yearMonth = uiState.currentMonth,
                    todos = uiState.allMonthTodos,
                    selectedDate = uiState.selectedDate,
                    onDateSelect = viewModel::selectDate
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // 선택된 날짜의 할 일 목록
            Text(
                text = uiState.selectedDate?.let { "${it.monthValue}/${it.dayOfMonth} 할 일" } ?: "날짜를 선택하세요",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(0.35f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.selectedDateTodos.isEmpty()) {
                    item {
                        Text(
                            "이 날의 할 일이 없습니다",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    items(uiState.selectedDateTodos) { todo ->
                        CalendarTodoItem(todo = todo, onClick = { onNavigateToDetail(todo.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthNavigator(
    yearMonth: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Filled.ChevronLeft, "이전 달")
        }
        Text(
            "${yearMonth.year}년 ${yearMonth.monthValue}월",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Filled.ChevronRight, "다음 달")
        }
    }
}

@Composable
private fun DayOfWeekHeader() {
    val days = listOf("일", "월", "화", "수", "목", "금", "토")
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        days.forEach { day ->
            Text(
                text = day,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = when (day) {
                    "일" -> MaterialTheme.colorScheme.error
                    "토" -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

/**
 * Outlook 스타일 달력 그리드: 각 주(week)별로 날짜 + 이벤트 바를 표시
 */
@Composable
private fun OutlookCalendarGrid(
    yearMonth: YearMonth,
    todos: List<Todo>,
    selectedDate: LocalDate?,
    onDateSelect: (LocalDate) -> Unit
) {
    val firstDay = yearMonth.atDay(1)
    val startOffset = firstDay.dayOfWeek.value % 7
    val daysInMonth = yearMonth.lengthOfMonth()

    // 주(week) 단위로 나누기
    val allCells = List(startOffset) { null as LocalDate? } + (1..daysInMonth).map { yearMonth.atDay(it) }
    val weeks = allCells.chunked(7).map { week ->
        if (week.size < 7) week + List(7 - week.size) { null } else week
    }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        weeks.forEach { weekDays ->
            WeekRow(
                weekDays = weekDays,
                selectedDate = selectedDate,
                todos = todos,
                onDateSelect = onDateSelect
            )
        }
    }
}

@Composable
private fun WeekRow(
    weekDays: List<LocalDate?>,
    selectedDate: LocalDate?,
    todos: List<Todo>,
    onDateSelect: (LocalDate) -> Unit
) {
    val validDays = weekDays.filterNotNull()
    if (validDays.isEmpty()) return

    val weekStart = validDays.first()
    val weekEnd = validDays.last()

    // 이 주에 걸치는 할 일들 찾기
    val weekTodos = todos.filter { todo ->
        val s = todo.startDate?.toLocalDate() ?: todo.deadline?.toLocalDate() ?: return@filter false
        val e = todo.deadline?.toLocalDate() ?: s
        !s.isAfter(weekEnd) && !e.isBefore(weekStart)
    }.take(3)  // 최대 3개 바

    Column {
        // 날짜 숫자 Row
        Row(modifier = Modifier.fillMaxWidth()) {
            weekDays.forEach { date ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .padding(1.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            when {
                                date != null && date == selectedDate -> MaterialTheme.colorScheme.primary
                                date != null && date == LocalDate.now() -> MaterialTheme.colorScheme.secondaryContainer
                                else -> Color.Transparent
                            }
                        )
                        .then(if (date != null) Modifier.clickable { onDateSelect(date) } else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    if (date != null) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            fontSize = 12.sp,
                            color = when {
                                date == selectedDate -> MaterialTheme.colorScheme.onPrimary
                                date.dayOfWeek.value == 7 -> MaterialTheme.colorScheme.error
                                date.dayOfWeek.value == 6 -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }

        // 이벤트 바들
        weekTodos.forEach { todo ->
            EventBar(
                todo = todo,
                weekDays = weekDays,
                weekStart = weekStart,
                weekEnd = weekEnd
            )
        }

        // 더보기 표시
        val remainingCount = todos.count { todo ->
            val s = todo.startDate?.toLocalDate() ?: todo.deadline?.toLocalDate() ?: return@count false
            val e = todo.deadline?.toLocalDate() ?: s
            !s.isAfter(weekEnd) && !e.isBefore(weekStart)
        } - 3

        if (remainingCount > 0) {
            Text(
                text = "+$remainingCount",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun EventBar(
    todo: Todo,
    weekDays: List<LocalDate?>,
    weekStart: LocalDate,
    weekEnd: LocalDate
) {
    val todoStart = todo.startDate?.toLocalDate() ?: todo.deadline?.toLocalDate() ?: return
    val todoEnd = todo.deadline?.toLocalDate() ?: todoStart

    // 이 주 내에서의 시작/끝 컬럼 계산
    val barStart = if (todoStart.isBefore(weekStart)) 0
        else weekDays.indexOfFirst { it == todoStart }.coerceAtLeast(0)

    val barEnd = if (todoEnd.isAfter(weekEnd)) 6
        else weekDays.indexOfFirst { it == todoEnd }.coerceAtLeast(barStart)

    val barColor = when (todo.priority) {
        TodoPriority.URGENT -> MaterialTheme.colorScheme.error
        TodoPriority.HIGH -> MaterialTheme.colorScheme.tertiary
        TodoPriority.MEDIUM -> MaterialTheme.colorScheme.primary
        TodoPriority.LOW -> MaterialTheme.colorScheme.outline
    }

    val isDone = todo.status == TodoStatus.DONE
    val alpha = if (isDone) 0.4f else 1.0f

    Row(
        modifier = Modifier.fillMaxWidth().height(20.dp)
    ) {
        // 바 시작 전 빈 공간
        if (barStart > 0) {
            Spacer(modifier = Modifier.weight(barStart.toFloat()))
        }

        // 이벤트 바
        val barSpan = (barEnd - barStart + 1).coerceAtLeast(1)
        Box(
            modifier = Modifier
                .weight(barSpan.toFloat())
                .fillMaxHeight()
                .padding(horizontal = 1.dp, vertical = 1.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(barColor.copy(alpha = alpha * 0.85f)),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = todo.title,
                fontSize = 10.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 3.dp)
            )
        }

        // 바 끝 이후 빈 공간
        val afterEnd = 6 - barEnd
        if (afterEnd > 0) {
            Spacer(modifier = Modifier.weight(afterEnd.toFloat()))
        }
    }
}

@Composable
private fun CalendarTodoItem(todo: Todo, onClick: () -> Unit) {
    val barColor = when (todo.priority) {
        TodoPriority.URGENT -> MaterialTheme.colorScheme.error
        TodoPriority.HIGH -> MaterialTheme.colorScheme.tertiary
        TodoPriority.MEDIUM -> MaterialTheme.colorScheme.primary
        TodoPriority.LOW -> MaterialTheme.colorScheme.outline
    }

    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 우선순위 색상 바
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = todo.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
                // 날짜 범위 표시
                val dateInfo = buildString {
                    todo.startDate?.let { append(it.toLocalDate().toString()) }
                    if (todo.startDate != null && todo.deadline != null) append(" → ")
                    todo.deadline?.let { append(it.toLocalDate().toString()) }
                }
                if (dateInfo.isNotEmpty()) {
                    Text(dateInfo, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // 상태 표시
            if (todo.status == TodoStatus.DONE) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = "완료",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
