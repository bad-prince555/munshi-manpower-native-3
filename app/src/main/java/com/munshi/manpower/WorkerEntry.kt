package com.munshi.manpower

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "worker_entries")
data class WorkerEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val foremanName: String,
    val mobile: String,
    val trade: String,
    val floor: String,
    val skilledWorkers: Int,
    val unskilledWorkers: Int,
    val inTime: String,
    val outTime: String
)
