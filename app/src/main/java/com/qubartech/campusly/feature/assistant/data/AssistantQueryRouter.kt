package com.qubartech.campusly.feature.assistant.data

import com.qubartech.campusly.feature.assistant.domain.QueryDetection
import com.qubartech.campusly.feature.assistant.domain.QueryDetector
import com.qubartech.campusly.feature.assistant.domain.PendingStructuredContext
import com.qubartech.campusly.feature.assistant.domain.StructuredIntent

import com.qubartech.campusly.core.model.QueryRoute
import javax.inject.Inject

class AssistantQueryRouter @Inject constructor() {
    fun classify(query: String): QueryRoute {
        val lowered = query.lowercase()
        val structured = containsAny(
            lowered,
            "routine", "schedule", "bus", "batch", "department", "admission", "teacher", "staff", "competition", "stats", "student"
        )
        val unstructured = containsAny(
            lowered,
            "notice", "policy", "syllabus", "facebook", "club", "recent", "update", "handbook"
        )

        return when {
            structured && unstructured -> QueryRoute.MIXED
            structured -> QueryRoute.STRUCTURED
            else -> QueryRoute.UNSTRUCTURED
        }
    }

    private fun containsAny(text: String, vararg terms: String): Boolean = terms.any { term ->
        text.contains(term)
    }
}
