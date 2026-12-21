package com.qubartech.campusly.feature.assistant.domain

import com.qubartech.campusly.core.model.ChatMessage

data class PendingStructuredContext(
    val intent: StructuredIntent,
    val collectedFields: Map<String, String>
)

enum class StructuredIntent {
    ROUTINE,
    EXAM,
    BUS,
    ADMISSION,
    FACULTY,
    NOTICE,
    GENERAL
}

data class AssistantHandleResult(
    val message: ChatMessage,
    val pendingContext: PendingStructuredContext?
)

interface AssistantChatRepository {
    fun quickPrompts(): List<String>
    fun welcomeMessage(): ChatMessage
    suspend fun handleUserMessage(
        userMessage: String,
        history: List<ChatMessage>,
        pendingContext: PendingStructuredContext?
    ): AssistantHandleResult
}
