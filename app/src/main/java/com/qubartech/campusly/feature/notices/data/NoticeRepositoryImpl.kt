package com.qubartech.campusly.feature.notices.data
import com.qubartech.campusly.feature.notices.domain.NoticeRepository
import com.qubartech.campusly.core.model.NoticeSearchResult
import com.qubartech.campusly.core.model.ChatMessage
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoticeRepositoryImpl @Inject constructor(
    private val api: NoticeApi
) : NoticeRepository {
    override suspend fun searchNotice(query: String, history: List<ChatMessage>): Result<NoticeSearchResult> {
        return try {
            val historyDtos = history.map { msg ->
                ChatHistoryDto(
                    role = msg.role.name.lowercase(Locale.getDefault()),
                    content = msg.text
                )
            }
            val response = api.searchNotice(NoticeSearchRequestDto(query = query, history = historyDtos))
            Result.success(response.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
