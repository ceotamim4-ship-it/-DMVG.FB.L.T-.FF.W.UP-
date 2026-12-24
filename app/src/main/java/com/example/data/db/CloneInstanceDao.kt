package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CloneInstanceDao {

    @Query("SELECT * FROM clone_instances ORDER BY userId ASC, id ASC")
    fun observeAllClones(): Flow<List<CloneInstanceEntity>>

    @Query("SELECT * FROM clone_instances WHERE id = :id LIMIT 1")
    suspend fun getCloneById(id: Int): CloneInstanceEntity?

    @Query("SELECT * FROM clone_instances WHERE userId = :userId LIMIT 1")
    suspend fun getCloneByUserId(userId: Int): CloneInstanceEntity?

    @Query("SELECT MAX(userId) FROM clone_instances")
    suspend fun getMaxUserId(): Int?

    @Query("SELECT COUNT(*) FROM clone_instances")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClone(entity: CloneInstanceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClones(entities: List<CloneInstanceEntity>)

    @Update
    suspend fun updateClone(entity: CloneInstanceEntity)

    @Query("UPDATE clone_instances SET customName = :newName WHERE id = :id")
    suspend fun renameClone(id: Int, newName: String)

    @Query(
        "UPDATE clone_instances SET isGuardChecked = :checked, " +
            "isHiddenInBackground = CASE WHEN :checked = 1 AND hideWhenActive = 1 AND isRunning = 1 THEN 1 ELSE 0 END " +
            "WHERE id = :id"
    )
    suspend fun setGuardChecked(id: Int, checked: Boolean)

    @Query("UPDATE clone_instances SET hideWhenActive = :hide WHERE id = :id")
    suspend fun setHideWhenActive(id: Int, hide: Boolean)

    @Query("UPDATE clone_instances SET autoReceiveCall = :autoReceive WHERE id = :id")
    suspend fun setAutoReceiveCall(id: Int, autoReceive: Boolean)

    @Query("UPDATE clone_instances SET isRunning = :running, isHiddenInBackground = :hidden, lastLaunchedAt = :timestamp WHERE id = :id")
    suspend fun updateRuntimeState(id: Int, running: Boolean, hidden: Boolean, timestamp: Long)

    @Query("DELETE FROM clone_instances WHERE id = :id")
    suspend fun deleteCloneById(id: Int)
}
