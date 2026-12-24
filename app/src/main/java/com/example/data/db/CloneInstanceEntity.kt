package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clone_instances")
data class CloneInstanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val packageName: String,
    val originalName: String,
    val customName: String,
    val category: String,
    val accentColorHex: Long,
    val iconKey: String,
    val isolatedDataPath: String,
    val isolatedCachePath: String,
    val processSlot: String,
    val isGuardChecked: Boolean = false,
    val hideWhenActive: Boolean = true,
    val autoReceiveCall: Boolean = true,
    val autoJoinPillEnabled: Boolean = true,
    val isRunning: Boolean = false,
    val isHiddenInBackground: Boolean = false,
    val isDemoSeed: Boolean = false,
    val lastLaunchedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
