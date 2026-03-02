package com.onlinetodo.feature.calendar.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onlinetodo.core.data.repository.TodoRepository
import com.onlinetodo.core.model.Todo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = LocalDate.now(),
    val todosPerDay: Map<LocalDate, Int> = emptyMap(),
    val allMonthTodos: List<Todo> = emptyList(),
    val selectedDateTodos: List<Todo> = emptyList()
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val todoRepository: TodoRepository
) : ViewModel() {

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    private val _selectedDate = MutableStateFlow<LocalDate?>(LocalDate.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthTodos = _currentMonth.flatMapLatest { month ->
        val start = month.atDay(1).toString()
        val end = month.atEndOfMonth().toString()
        todoRepository.getTodosForDateRange("${start}T00:00:00", "${end}T23:59:59")
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        _currentMonth,
        _selectedDate,
        monthTodos
    ) { month, selectedDate, todos ->
        // startDate~deadline 범위를 고려한 일별 카운트
        val todosPerDay = mutableMapOf<LocalDate, Int>()
        todos.forEach { todo ->
            val startDate = todo.startDate?.toLocalDate() ?: todo.deadline?.toLocalDate() ?: return@forEach
            val endDate = todo.deadline?.toLocalDate() ?: startDate
            var date = startDate
            while (!date.isAfter(endDate)) {
                todosPerDay[date] = (todosPerDay[date] ?: 0) + 1
                date = date.plusDays(1)
            }
        }

        // 선택 날짜: startDate~deadline 범위에 포함되는 할 일
        val selectedDateTodos = if (selectedDate != null) {
            todos.filter { todo ->
                val s = todo.startDate?.toLocalDate() ?: todo.deadline?.toLocalDate() ?: return@filter false
                val e = todo.deadline?.toLocalDate() ?: s
                !selectedDate.isBefore(s) && !selectedDate.isAfter(e)
            }
        } else emptyList()

        CalendarUiState(
            currentMonth = month,
            selectedDate = selectedDate,
            todosPerDay = todosPerDay,
            allMonthTodos = todos,
            selectedDateTodos = selectedDateTodos
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState()
    )

    fun previousMonth() {
        _currentMonth.value = _currentMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        _currentMonth.value = _currentMonth.value.plusMonths(1)
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = if (_selectedDate.value == date) null else date
    }
}
