package com.onlinetodo.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
    abstract fun categoryDao(): CategoryDao
    abstract fun commentDao(): CommentDao
    abstract fun teamDao(): TeamDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE todos ADD COLUMN startDate TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE attachments ADD COLUMN localFilePath TEXT")
                db.execSQL("ALTER TABLE attachments ADD COLUMN pendingSync INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
