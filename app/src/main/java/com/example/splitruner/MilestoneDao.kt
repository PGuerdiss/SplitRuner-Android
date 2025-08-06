package com.example.splitruner

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MilestoneDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(milestone: Milestone)

    @Delete
    suspend fun delete(milestone: Milestone)

    // Garanta que sua função esteja assim:
    @Query("SELECT * FROM milestones WHERE runId = :runId ORDER BY id ASC")
    fun getMilestonesForRun(runId: Long): Flow<List<Milestone>>
}