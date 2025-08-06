package com.example.splitruner

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RunDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(run: Run): Long // Retorna a ID da nova corrida

    @Delete
    suspend fun delete(run: Run)

    @Query("SELECT * FROM runs ORDER BY name ASC")
    fun getAllRuns(): Flow<List<Run>>
}