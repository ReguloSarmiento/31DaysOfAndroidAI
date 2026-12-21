package com.example.yaad.data.task

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Task::class], version = 1, exportSchema = false)
abstract class TasksDb : RoomDatabase() {
    abstract fun tasks(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: TasksDb? = null

        fun getInstance(context: Context): TasksDb {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TasksDb::class.java,
                    "tasks.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
