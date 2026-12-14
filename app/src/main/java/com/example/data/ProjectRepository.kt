package com.example.data

import com.example.builder.AppBuildSpec
import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val dao: AppProjectDao) {
  val allProjects: Flow<List<AppProjectEntity>> = dao.observeAllProjects()

  suspend fun getById(id: Long): AppProjectEntity? = dao.getProjectById(id)

  suspend fun saveProject(
    spec: AppBuildSpec,
    lastApkPath: String? = null,
    lastApkSizeBytes: Long = 0L
  ): Long {
    val existing = if (spec.projectId > 0L) dao.getProjectById(spec.projectId) else null
    val entity = AppProjectEntity.fromBuildSpec(
      spec = spec,
      lastApkPath = lastApkPath ?: existing?.lastApkPath,
      lastApkSizeBytes = if (lastApkSizeBytes > 0L) lastApkSizeBytes else (existing?.lastApkSizeBytes ?: 0L)
    )
    return dao.upsertProject(entity)
  }

  suspend fun deleteProject(id: Long) {
    dao.deleteProjectById(id)
  }
}
