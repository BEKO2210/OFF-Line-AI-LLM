package com.localllm.app.llm

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File

class LlamaInference(private val context: Context) {

    private val llamaModel = LlamaModel()
    private var currentModelPath: String? = null

    companion object {
        private const val TAG = "LlamaInference"
    }

    /**
     * Load a model asynchronously
     */
    suspend fun loadModel(
        modelPath: String,
        threads: Int = 4,
        contextSize: Int = 2048
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val file = File(modelPath)
            if (!file.exists()) {
                return@withContext Result.failure(Exception("Model file not found: $modelPath"))
            }

            Log.d(TAG, "Loading model: ${file.name}")

            val success = llamaModel.load(modelPath, threads, contextSize)

            if (success) {
                currentModelPath = modelPath
                Log.d(TAG, "Model loaded: ${llamaModel.getInfo()}")
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to load model"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading model", e)
            Result.failure(e)
        }
    }

    /**
     * Generate text from a prompt
     */
    suspend fun generate(
        prompt: String,
        maxTokens: Int = 256,
        temperature: Float = 0.7f
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!llamaModel.isModelLoaded()) {
                return@withContext Result.failure(Exception("No model loaded"))
            }

            Log.d(TAG, "Generating response...")

            val response = llamaModel.generateText(prompt, maxTokens, temperature)

            Result.success(response)
        } catch (e: Exception) {
            Log.e(TAG, "Error generating text", e)
            Result.failure(e)
        }
    }

    /**
     * Generate text with streaming (simulated token-by-token)
     */
    fun generateStream(
        prompt: String,
        maxTokens: Int = 256,
        temperature: Float = 0.7f
    ): Flow<String> = flow {
        try {
            if (!llamaModel.isModelLoaded()) {
                emit("Error: No model loaded")
                return@flow
            }

            // For true streaming, we'd need to modify the native code
            // For now, we'll emit chunks of the complete response
            val response = llamaModel.generateText(prompt, maxTokens, temperature)

            // Emit word by word to simulate streaming
            val words = response.split(" ")
            var accumulated = ""

            for (word in words) {
                accumulated += "$word "
                emit(accumulated.trim())
                kotlinx.coroutines.delay(50) // Small delay for visual effect
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error in streaming generation", e)
            emit("Error: ${e.message}")
        }
    }

    /**
     * Get current model information
     */
    fun getModelInfo(): String {
        return if (llamaModel.isModelLoaded()) {
            llamaModel.getInfo()
        } else {
            "No model loaded"
        }
    }

    /**
     * Check if a model is currently loaded
     */
    fun isModelLoaded(): Boolean = llamaModel.isModelLoaded()

    /**
     * Unload the current model
     */
    suspend fun unloadModel() = withContext(Dispatchers.IO) {
        Log.d(TAG, "Unloading model")
        llamaModel.unload()
        currentModelPath = null
    }

    /**
     * Get recommended thread count
     */
    fun getRecommendedThreads(): Int = llamaModel.getRecommendedThreads()

    /**
     * Format prompt with chat template
     */
    fun formatChatPrompt(
        messages: List<Pair<String, String>>, // role to content
        systemPrompt: String = "You are a helpful AI assistant."
    ): String {
        val formatted = StringBuilder()

        // Add system prompt
        formatted.append("System: $systemPrompt\n\n")

        // Add conversation history
        for ((role, content) in messages) {
            when (role.lowercase()) {
                "user" -> formatted.append("User: $content\n")
                "assistant" -> formatted.append("Assistant: $content\n")
            }
        }

        // Add final assistant prompt
        formatted.append("Assistant:")

        return formatted.toString()
    }
}
