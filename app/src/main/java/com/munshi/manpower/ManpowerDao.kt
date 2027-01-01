package com.munshi.manpower

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ManpowerDao {
    @Insert
    suspend fun insert(entry: WorkerEntry)

    @Query("SELECT * FROM worker_entries ORDER BY id DESC")
    suspend fun getAll(): List<WorkerEntry>

    @Query("DELETE FROM worker_entries")
    suspend fun clearAll()
}
