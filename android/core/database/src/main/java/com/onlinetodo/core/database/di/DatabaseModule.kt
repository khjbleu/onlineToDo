package com.onlinetodo.core.database.di

import android.content.Context
import androidx.room.Room
import com.onlinetodo.core.database.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "online_todo.db"
        )
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .build()

    @Provides
    fun provideTodoDao(db: AppDatabase) = db.todoDao()

    @Provides
    fun provideCategoryDao(db: AppDatabase) = db.categoryDao()

    @Provides
    fun provideCommentDao(db: AppDatabase) = db.commentDao()

    @Provides
    fun provideTeamDao(db: AppDatabase) = db.teamDao()

    @Provides
    fun provideAttachmentDao(db: AppDatabase) = db.attachmentDao()
}
