package com.localllm.app.llm

import android.util.Log

class LlamaModel {

    private var modelPtr: Long = 0
    private var isLoaded: Boolean = false

    companion object {
        private const val TAG = "LlamaModel"

        init {
            try {
                System.loadLibrary("localllm")
                Log.d(TAG, "Native library loaded successfully")
            } catch (e: UnsatisfiedLinkError) {
                Log.e(TAG, "Failed to load native library", e)
                throw e
            }
        }
    }

    /**
     * Load a GGUF model from the specified path
     * @param path Absolute path to the model file
     * @param threads Number of threads to use for inference
     * @param contextSize Context window size
     * @return True if model loaded successfully
     */
    fun load(path: String, threads: Int = 4, contextSize: Int = 2048): Boolean {
        if (isLoaded) {
            Log.w(TAG, "Model already loaded, unloading first")
            unload()
        }

        Log.d(TAG, "Loading model: $path (threads=$threads, ctx=$contextSize)")
        modelPtr = loadModel(path, threads, contextSize)

        isLoaded = modelPtr != 0L

        if (isLoaded) {
            Log.d(TAG, "Model loaded successfully, ptr=$modelPtr")
        } else {
            Log.e(TAG, "Failed to load model")
        }

        return isLoaded
    }

    /**
     * Generate text from a prompt
     * @param prompt Input text
     * @param maxTokens Maximum number of tokens to generate
     * @param temperature Sampling temperature (0.0-2.0)
     * @return Generated text
     */
    fun generateText(
        prompt: String,
        maxTokens: Int = 256,
        temperature: Float = 0.7f
    ): String {
        if (!isLoaded) {
            throw IllegalStateException("Model not loaded")
        }

        Log.d(TAG, "Generating text (maxTokens=$maxTokens, temp=$temperature)")
        return generate(modelPtr, prompt, maxTokens, temperature)
    }

    /**
     * Get model information
     * @return Model description string
     */
    fun getInfo(): String {
        if (!isLoaded) {
            return "Model not loaded"
        }

        return getModelInfo(modelPtr)
    }

    /**
     * Unload the model and free resources
     */
    fun unload() {
        if (isLoaded) {
            Log.d(TAG, "Unloading model")
            unload(modelPtr)
            modelPtr = 0
            isLoaded = false
        }
    }

    /**
     * Check if model is currently loaded
     */
    fun isModelLoaded(): Boolean = isLoaded

    // Native methods
    private external fun loadModel(path: String, threads: Int, contextSize: Int): Long
    private external fun generate(ptr: Long, prompt: String, maxTokens: Int, temp: Float): String
    private external fun unload(ptr: Long)
    private external fun getModelInfo(ptr: Long): String
    external fun getVersion(): String
    external fun getRecommendedThreads(): Int
}
