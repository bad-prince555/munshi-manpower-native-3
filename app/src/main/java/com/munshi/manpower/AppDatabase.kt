package com.munshi.manpower

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [WorkerEntry::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun manpowerDao(): ManpowerDao
}
