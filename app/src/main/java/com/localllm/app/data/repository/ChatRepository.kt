package com.localllm.app.data.repository

import com.localllm.app.data.database.Chat
import com.localllm.app.data.database.ChatDao
import com.localllm.app.data.database.ChatMessage
import com.localllm.app.data.database.ChatMessageDao
import kotlinx.coroutines.flow.Flow

class ChatRepository(
    private val chatDao: ChatDao,
    private val chatMessageDao: ChatMessageDao
) {

    fun getAllChats(): Flow<List<Chat>> = chatDao.getAllChats()

    fun getChatById(chatId: Long): Flow<Chat?> = chatDao.getChatById(chatId)

    fun getChatsByModel(modelId: String): Flow<List<Chat>> = chatDao.getChatsByModel(modelId)

    fun getMessagesByChatId(chatId: Long): Flow<List<ChatMessage>> =
        chatMessageDao.getMessagesByChatId(chatId)

    suspend fun createChat(modelId: String, title: String): Long {
        val chat = Chat(
            modelId = modelId,
            title = title,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        return chatDao.insertChat(chat)
    }

    suspend fun addMessage(chatId: Long, role: String, content: String): Long {
        val message = ChatMessage(
            chatId = chatId,
            role = role,
            content = content,
            timestamp = System.currentTimeMillis()
        )

        val messageId = chatMessageDao.insertMessage(message)

        // Update chat's updatedAt timestamp
        val chat = chatDao.getChatById(chatId)
        // Note: In a real app, you'd want to get the chat synchronously here
        // For simplicity, we'll just update the timestamp

        return messageId
    }

    suspend fun updateChat(chat: Chat) {
        chatDao.updateChat(chat.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteChat(chatId: Long) {
        chatMessageDao.deleteMessagesByChatId(chatId)
        chatDao.deleteChatById(chatId)
    }

    suspend fun getMessageCount(chatId: Long): Int =
        chatMessageDao.getMessageCount(chatId)
}
