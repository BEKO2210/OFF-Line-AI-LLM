package com.localllm.app.data.repository

import com.localllm.app.data.ModelDownloader
import com.localllm.app.data.database.LLMModel
import com.localllm.app.data.database.ModelDao
import kotlinx.coroutines.flow.Flow

class ModelRepository(
    private val modelDao: ModelDao,
    private val modelDownloader: ModelDownloader
) {

    fun getAllModels(): Flow<List<LLMModel>> = modelDao.getAllModels()

    fun getDownloadedModels(): Flow<List<LLMModel>> = modelDao.getDownloadedModels()

    fun getModelById(modelId: String): Flow<LLMModel?> = modelDao.getModelById(modelId)

    suspend fun addModel(model: LLMModel) {
        modelDao.insertModel(model)
    }

    suspend fun updateModel(model: LLMModel) {
        modelDao.updateModel(model)
    }

    suspend fun deleteModel(modelId: String) {
        val model = modelDao.getModelByIdSync(modelId)
        model?.let {
            // Delete the file
            val filename = it.filename
            if (filename.isNotEmpty()) {
                modelDownloader.deleteModel(filename)
            }
            // Delete from database
            modelDao.deleteModelById(modelId)
        }
    }

    suspend fun updateDownloadStatus(modelId: String, downloaded: Boolean) {
        modelDao.updateDownloadStatus(modelId, downloaded)
    }

    fun getModelPath(filename: String): String {
        return modelDownloader.getModelPath(filename)
    }

    fun modelFileExists(filename: String): Boolean {
        return modelDownloader.modelExists(filename)
    }

    fun getFileSize(filename: String): Long {
        return modelDownloader.getFileSize(filename)
    }

    fun formatFileSize(bytes: Long): String {
        return modelDownloader.formatFileSize(bytes)
    }
}
