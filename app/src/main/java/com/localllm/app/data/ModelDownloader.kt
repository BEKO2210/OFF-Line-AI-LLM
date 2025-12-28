package com.localllm.app.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class DownloadProgress(
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val percentage: Float
)

class ModelDownloader(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val TAG = "ModelDownloader"
        private const val BUFFER_SIZE = 8192
    }

    /**
     * Get the models directory
     */
    fun getModelsDirectory(): File {
        val modelsDir = File(context.getExternalFilesDir(null), "models")
        if (!modelsDir.exists()) {
            modelsDir.mkdirs()
        }
        return modelsDir
    }

    /**
     * Download a model from HuggingFace
     */
    fun downloadModel(
        repoId: String,
        filename: String
    ): Flow<Result<DownloadProgress>> = flow {
        try {
            val url = "https://huggingface.co/$repoId/resolve/main/$filename"
            Log.d(TAG, "Downloading from: $url")

            val request = Request.Builder()
                .url(url)
                .build()

            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                emit(Result.failure(Exception("Download failed: ${response.code}")))
                return@flow
            }

            val totalBytes = response.body?.contentLength() ?: -1L
            val inputStream = response.body?.byteStream()
                ?: throw Exception("Empty response body")

            val outputFile = File(getModelsDirectory(), filename)
            val outputStream = FileOutputStream(outputFile)

            var bytesDownloaded = 0L
            val buffer = ByteArray(BUFFER_SIZE)
            var bytesRead: Int

            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                bytesDownloaded += bytesRead

                val percentage = if (totalBytes > 0) {
                    (bytesDownloaded.toFloat() / totalBytes.toFloat()) * 100f
                } else {
                    0f
                }

                emit(Result.success(
                    DownloadProgress(
                        bytesDownloaded = bytesDownloaded,
                        totalBytes = totalBytes,
                        percentage = percentage
                    )
                ))
            }

            outputStream.flush()
            outputStream.close()
            inputStream.close()

            Log.d(TAG, "Download complete: ${outputFile.absolutePath}")

        } catch (e: Exception) {
            Log.e(TAG, "Download error", e)
            emit(Result.failure(e))
        }
    }

    /**
     * Check if a model file exists
     */
    fun modelExists(filename: String): Boolean {
        val file = File(getModelsDirectory(), filename)
        return file.exists()
    }

    /**
     * Get model file path
     */
    fun getModelPath(filename: String): String {
        return File(getModelsDirectory(), filename).absolutePath
    }

    /**
     * Delete a model file
     */
    suspend fun deleteModel(filename: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = File(getModelsDirectory(), filename)
            if (file.exists()) {
                val deleted = file.delete()
                Log.d(TAG, "Model deleted: $filename, success=$deleted")
                deleted
            } else {
                Log.w(TAG, "Model file not found: $filename")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting model", e)
            false
        }
    }

    /**
     * Get all downloaded model files
     */
    fun getDownloadedModelFiles(): List<File> {
        val modelsDir = getModelsDirectory()
        return modelsDir.listFiles()?.filter { it.isFile && it.extension == "gguf" } ?: emptyList()
    }

    /**
     * Get file size in bytes
     */
    fun getFileSize(filename: String): Long {
        val file = File(getModelsDirectory(), filename)
        return if (file.exists()) file.length() else 0L
    }

    /**
     * Format bytes to human-readable string
     */
    fun formatFileSize(bytes: Long): String {
        val kb = 1024
        val mb = kb * 1024
        val gb = mb * 1024

        return when {
            bytes >= gb -> String.format("%.2f GB", bytes.toDouble() / gb)
            bytes >= mb -> String.format("%.2f MB", bytes.toDouble() / mb)
            bytes >= kb -> String.format("%.2f KB", bytes.toDouble() / kb)
            else -> "$bytes B"
        }
    }
}
