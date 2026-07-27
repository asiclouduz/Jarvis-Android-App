package com.example.data.repository

import com.example.data.api.JarvisApiService
import com.example.data.db.ChatDao
import com.example.data.db.ChatMessageEntity
import com.example.data.db.ChatSessionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JarvisRepository(
    private val apiService: JarvisApiService,
    private val chatDao: ChatDao
) {
    val allSessions: Flow<List<ChatSessionEntity>> = chatDao.getAllSessions()

    fun getMessagesForSession(sessionId: Long): Flow<List<ChatMessageEntity>> {
        return chatDao.getMessagesForSession(sessionId)
    }

    suspend fun createNewSession(initialTitle: String = "New Conversation"): Long = withContext(Dispatchers.IO) {
        val newSession = ChatSessionEntity(
            title = initialTitle,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        chatDao.insertSession(newSession)
    }

    suspend fun deleteSession(sessionId: Long) = withContext(Dispatchers.IO) {
        chatDao.deleteSessionById(sessionId)
    }

    suspend fun sendTextMessage(sessionId: Long, userText: String): Result<ChatMessageEntity> = withContext(Dispatchers.IO) {
        try {
            // 1. Check if session title needs updating (first message)
            val currentMessages = chatDao.getMessagesForSessionSync(sessionId)
            if (currentMessages.isEmpty()) {
                val titlePreview = if (userText.length > 28) userText.take(28) + "..." else userText
                chatDao.updateSessionTitle(sessionId, titlePreview)
            } else {
                chatDao.touchSession(sessionId)
            }

            // 2. Insert User message
            val userMsg = ChatMessageEntity(
                sessionId = sessionId,
                role = "user",
                type = "text",
                content = userText,
                timestamp = System.currentTimeMillis()
            )
            chatDao.insertMessage(userMsg)

            // 3. Prepare AI context continuity: prepend last 5-6 exchanges (approx 10-12 messages)
            val recentExchanges = if (currentMessages.size > 10) {
                currentMessages.takeLast(10)
            } else {
                currentMessages
            }

            val promptToSend = if (recentExchanges.isNotEmpty()) {
                val contextBuilder = StringBuilder("Conversation so far:\n")
                for (msg in recentExchanges) {
                    val sender = if (msg.role == "user") "User" else "Jarvis"
                    contextBuilder.append("$sender: ${msg.content}\n")
                }
                contextBuilder.append("\nNew message: $userText")
                contextBuilder.toString()
            } else {
                userText
            }

            // 4. Call API
            val response = apiService.getChatResponse(prompt = promptToSend)

            if (response.status == "ok" && !response.response.isNullOrBlank()) {
                val assistantMsg = ChatMessageEntity(
                    sessionId = sessionId,
                    role = "assistant",
                    type = "text",
                    content = response.response,
                    timestamp = System.currentTimeMillis(),
                    processingTime = response.processingTime
                )
                chatDao.insertMessage(assistantMsg)
                chatDao.pruneOldMessages(sessionId, 50)
                Result.success(assistantMsg)
            } else {
                Result.failure(Exception("Jarvis is thinking too hard, try again 🤖"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
