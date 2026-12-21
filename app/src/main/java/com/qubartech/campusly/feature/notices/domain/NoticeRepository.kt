package com.qubartech.campusly.feature.notices.domain
import com.qubartech.campusly.core.model.NoticeSearchResult
import com.qubartech.campusly.core.model.ChatMessage

interface NoticeRepository {
    suspend fun searchNotice(query: String, history: List<ChatMessage> = emptyList()): Result<NoticeSearchResult>
}
