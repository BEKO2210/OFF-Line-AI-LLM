package com.localllm.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.localllm.app.data.database.AppDatabase
import com.localllm.app.data.database.Chat
import com.localllm.app.data.database.ChatMessage
import com.localllm.app.data.repository.ChatRepository
import com.localllm.app.data.repository.ModelRepository
import com.localllm.app.llm.LlamaInference
import com.localllm.app.data.ModelDownloader
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ChatUiState(
    val chat: Chat? = null,
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val error: String? = null,
    val modelLoaded: Boolean = false
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val chatRepository = ChatRepository(
        database.chatDao(),
        database.chatMessageDao()
    )
    private val modelRepository = ModelRepository(
        database.modelDao(),
        ModelDownloader(application)
    )

    private val llamaInference = LlamaInference(application)

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var currentChatId: Long? = null

    fun loadChat(chatId: Long) {
        currentChatId = chatId

        viewModelScope.launch {
            chatRepository.getChatById(chatId).collect { chat ->
                _uiState.update { it.copy(chat = chat) }
            }
        }

        viewModelScope.launch {
            chatRepository.getMessagesByChatId(chatId).collect { messages ->
                _uiState.update { it.copy(messages = messages) }
            }
        }
    }

    fun loadModel(modelId: String) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(error = null) }

                // Get model from database
                modelRepository.getModelById(modelId).first()?.let { model ->
                    val result = llamaInference.loadModel(
                        modelPath = model.path,
                        threads = 4,
                        contextSize = 2048
                    )

                    if (result.isSuccess) {
                        _uiState.update { it.copy(modelLoaded = true) }
                    } else {
                        _uiState.update {
                            it.copy(
                                modelLoaded = false,
                                error = "Failed to load model: ${result.exceptionOrNull()?.message}"
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        modelLoaded = false,
                        error = "Error loading model: ${e.message}"
                    )
                }
            }
        }
    }

    fun sendMessage(content: String) {
        val chatId = currentChatId ?: return

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isGenerating = true, error = null) }

                // Add user message
                chatRepository.addMessage(chatId, "user", content)

                // Build prompt from conversation history
                val messages = _uiState.value.messages.map { it.role to it.content }
                val userMessages = messages + ("user" to content)
                val prompt = llamaInference.formatChatPrompt(userMessages)

                // Generate response
                val result = llamaInference.generate(
                    prompt = prompt,
                    maxTokens = 256,
                    temperature = 0.7f
                )

                if (result.isSuccess) {
                    val response = result.getOrNull() ?: ""
                    // Add assistant message
                    chatRepository.addMessage(chatId, "assistant", response)
                } else {
                    _uiState.update {
                        it.copy(error = "Generation failed: ${result.exceptionOrNull()?.message}")
                    }
                }

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = "Error: ${e.message}")
                }
            } finally {
                _uiState.update { it.copy(isGenerating = false) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            llamaInference.unloadModel()
        }
    }
}
