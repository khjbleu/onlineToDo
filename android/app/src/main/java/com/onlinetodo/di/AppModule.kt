package com.onlinetodo.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * 앱 레벨 DI 모듈.
 * SyncManager, NotificationScheduler 는 @Singleton + @Inject constructor 로 자동 바인딩됨.
 * 추가 바인딩이 필요할 때 이 파일에 작성한다.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule
