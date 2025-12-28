package com.localllm.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.localllm.app.data.DownloadProgress
import com.localllm.app.data.ModelDownloader
import com.localllm.app.data.database.AppDatabase
import com.localllm.app.data.database.LLMModel
import com.localllm.app.data.repository.ModelRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ModelUiState(
    val models: List<LLMModel> = emptyList(),
    val downloadedModels: List<LLMModel> = emptyList(),
    val isDownloading: Boolean = false,
    val downloadProgress: DownloadProgress? = null,
    val error: String? = null
)

class ModelViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val modelDownloader = ModelDownloader(application)
    private val modelRepository = ModelRepository(
        database.modelDao(),
        modelDownloader
    )

    private val _uiState = MutableStateFlow(ModelUiState())
    val uiState: StateFlow<ModelUiState> = _uiState.asStateFlow()

    init {
        loadModels()
    }

    private fun loadModels() {
        viewModelScope.launch {
            modelRepository.getAllModels().collect { models ->
                _uiState.update { it.copy(models = models) }
            }
        }

        viewModelScope.launch {
            modelRepository.getDownloadedModels().collect { models ->
                _uiState.update { it.copy(downloadedModels = models) }
            }
        }
    }

    fun downloadModel(repoId: String, filename: String, modelName: String, quantization: String) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isDownloading = true, error = null) }

                // Create model ID
                val modelId = "$repoId/$filename".replace("/", "_")

                // Add to database as not downloaded
                val model = LLMModel(
                    id = modelId,
                    name = modelName,
                    path = modelRepository.getModelPath(filename),
                    size = 0, // Will be updated after download
                    quantization = quantization,
                    downloaded = false,
                    repoId = repoId,
                    filename = filename
                )
                modelRepository.addModel(model)

                // Download the model
                modelDownloader.downloadModel(repoId, filename).collect { result ->
                    result.onSuccess { progress ->
                        _uiState.update { it.copy(downloadProgress = progress) }

                        // Update size in database when download completes
                        if (progress.percentage >= 100f) {
                            modelRepository.updateModel(
                                model.copy(
                                    size = progress.totalBytes,
                                    downloaded = true
                                )
                            )
                            _uiState.update {
                                it.copy(
                                    isDownloading = false,
                                    downloadProgress = null
                                )
                            }
                        }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isDownloading = false,
                                downloadProgress = null,
                                error = "Download failed: ${error.message}"
                            )
                        }
                        // Delete failed model from database
                        modelRepository.deleteModel(modelId)
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = null,
                        error = "Error: ${e.message}"
                    )
                }
            }
        }
    }

    fun deleteModel(modelId: String) {
        viewModelScope.launch {
            try {
                modelRepository.deleteModel(modelId)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Delete failed: ${e.message}") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun getRecommendedModels(): List<RecommendedModel> = listOf(
        RecommendedModel(
            name = "TinyLlama 1.1B Chat (Q4)",
            repoId = "TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF",
            filename = "tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf",
            quantization = "Q4_K_M",
            estimatedSize = "700 MB",
            description = "Small and fast, good for testing"
        ),
        RecommendedModel(
            name = "Phi-3 Mini (Q4)",
            repoId = "microsoft/Phi-3-mini-4k-instruct-gguf",
            filename = "Phi-3-mini-4k-instruct-q4.gguf",
            quantization = "Q4",
            estimatedSize = "2.3 GB",
            description = "High quality, efficient model"
        ),
        RecommendedModel(
            name = "Qwen2 0.5B Instruct (Q4)",
            repoId = "Qwen/Qwen2-0.5B-Instruct-GGUF",
            filename = "qwen2-0_5b-instruct-q4_0.gguf",
            quantization = "Q4_0",
            estimatedSize = "350 MB",
            description = "Very small and fast"
        )
    )
}

data class RecommendedModel(
    val name: String,
    val repoId: String,
    val filename: String,
    val quantization: String,
    val estimatedSize: String,
    val description: String
)
