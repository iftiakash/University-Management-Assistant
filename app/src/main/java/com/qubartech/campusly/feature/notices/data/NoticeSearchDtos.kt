package com.qubartech.campusly.feature.notices.data
import kotlinx.serialization.Serializable

@Serializable
data class NoticeSearchRequestDto(
    val query: String,
    val history: List<ChatHistoryDto> = emptyList()
)

@Serializable
data class ChatHistoryDto(
    val role: String,
    val content: String
)

@Serializable
data class NoticeFileDtoItem(
    val url: String,
    val type: String
)

@Serializable
data class NoticeSearchResponseDto(
    val answer: String,
    val title: String,
    val publishDate: String,
    val sourceUrl: String,
    val files: List<NoticeFileDtoItem>
)
