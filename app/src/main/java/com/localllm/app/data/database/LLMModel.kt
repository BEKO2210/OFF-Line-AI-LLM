package com.localllm.app.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "llm_models")
data class LLMModel(
    @PrimaryKey
    val id: String, // Unique identifier (e.g., "tinyllama-1.1b-q4")
    val name: String, // Display name
    val path: String, // Local file path
    val size: Long, // File size in bytes
    val quantization: String, // e.g., "Q4_K_M", "Q8_0"
    val downloaded: Boolean = false,
    val repoId: String = "", // HuggingFace repo ID
    val filename: String = "", // Original filename
    val addedAt: Long = System.currentTimeMillis()
)
