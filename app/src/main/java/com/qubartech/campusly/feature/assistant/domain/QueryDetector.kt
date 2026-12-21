package com.qubartech.campusly.feature.assistant.domain

import com.qubartech.campusly.core.model.ChatMessage
import com.qubartech.campusly.core.model.QueryRoute

data class QueryDetection(
    val route: QueryRoute,
    val intent: StructuredIntent,
    val filters: Map<String, String>,
    val missingFields: List<String>,
    val clarificationQuestion: String,
    val rewrittenQuery: String
)

interface QueryDetector {
    suspend fun detect(
        userMessage: String,
        history: List<ChatMessage>,
        pendingContext: PendingStructuredContext?
    ): QueryDetection
}
