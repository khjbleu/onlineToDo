package com.onlinetodo.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.onlinetodo.core.data.repository.TeamRepository
import com.onlinetodo.core.data.repository.TodoRepository
import com.onlinetodo.widget.TodoWidgetUpdater
import dagger.assisted.Assisted
import kotlinx.coroutines.flow.first
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * 서버에서 최신 데이터를 가져와 Room DB에 저장하는 백그라운드 워커.
 * 네트워크 연결 시 자동으로 실행된다.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val todoRepository: TodoRepository,
    private val teamRepository: TeamRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            // 0. 오프라인에서 대기 중인 이미지 업로드
            todoRepository.syncPendingAttachments()

            // 1. 할 일 목록 동기화
            todoRepository.syncFromServer()

            // 2. 카테고리 동기화
            todoRepository.syncCategories()

            // 3. 팀 동기화
            teamRepository.syncTeams()

            // 4. 위젯 데이터 갱신 — 동기화 완료 후 오늘 할 일을 Room DB에서 직접 조회해 전달
            val todayTodos = todoRepository.getTodayTodos().first()
            TodoWidgetUpdater.update(context, todayTodos)

            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < MAX_RETRY) Result.retry()
            else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME_PERIODIC = "SyncWorker_Periodic"
        const val WORK_NAME_ONE_TIME = "SyncWorker_OneTime"
        private const val MAX_RETRY = 3

        /** 앱 시작 / 포그라운드 진입 시 1회성 즉시 동기화 */
        fun oneTimeRequest(): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(networkConstraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

        /** 30분마다 주기적 동기화 */
        fun periodicRequest(): PeriodicWorkRequest =
            PeriodicWorkRequestBuilder<SyncWorker>(30, TimeUnit.MINUTES)
                .setConstraints(networkConstraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

        private fun networkConstraints() = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
    }
}
