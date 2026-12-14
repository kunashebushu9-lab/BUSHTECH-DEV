package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppProjectDao {
  @Query("SELECT * FROM app_projects ORDER BY updatedAtMillis DESC")
  fun observeAllProjects(): Flow<List<AppProjectEntity>>

  @Query("SELECT * FROM app_projects WHERE id = :id LIMIT 1")
  suspend fun getProjectById(id: Long): AppProjectEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProject(project: AppProjectEntity): Long

  @Query("DELETE FROM app_projects WHERE id = :id")
  suspend fun deleteProjectById(id: Long)
}
