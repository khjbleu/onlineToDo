package com.onlinetodo.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.onlinetodo.core.database.dao.*
import com.onlinetodo.core.database.entity.*

@Database(
    entities = [
        TodoEntity::class,
        CategoryEntity::class,
        AttachmentEntity::class,
        CommentEntity::class,
        TeamEntity::class,
        PendingSyncEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
    abstract fun categoryDao(): CategoryDao
    abstract fun commentDao(): CommentDao
    abstract fun teamDao(): TeamDao
}
