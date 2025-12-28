package com.localllm.app.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ModelDao {

    @Query("SELECT * FROM llm_models ORDER BY addedAt DESC")
    fun getAllModels(): Flow<List<LLMModel>>

    @Query("SELECT * FROM llm_models WHERE downloaded = 1 ORDER BY addedAt DESC")
    fun getDownloadedModels(): Flow<List<LLMModel>>

    @Query("SELECT * FROM llm_models WHERE id = :modelId")
    fun getModelById(modelId: String): Flow<LLMModel?>

    @Query("SELECT * FROM llm_models WHERE id = :modelId")
    suspend fun getModelByIdSync(modelId: String): LLMModel?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModel(model: LLMModel)

    @Update
    suspend fun updateModel(model: LLMModel)

    @Delete
    suspend fun deleteModel(model: LLMModel)

    @Query("DELETE FROM llm_models WHERE id = :modelId")
    suspend fun deleteModelById(modelId: String)

    @Query("UPDATE llm_models SET downloaded = :downloaded WHERE id = :modelId")
    suspend fun updateDownloadStatus(modelId: String, downloaded: Boolean)
}
