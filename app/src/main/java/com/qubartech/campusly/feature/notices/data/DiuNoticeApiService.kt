package com.qubartech.campusly.feature.notices.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

// ── DTOs ─────────────────────────────────────────────────────────────────────

@Serializable
data class DiuNoticeFileDto(
    val id: Int = 0,
    @SerialName("file_url") val fileUrl: String = "",
    @SerialName("file_name") val fileName: String = ""
)

@Serializable
data class DiuNoticeItemDto(
    val id: Int = 0,
    val title: String = "",
    val description: String? = null,
    @SerialName("published_date") val publishedDate: String = "",
    @SerialName("notice_files") val noticeFiles: List<DiuNoticeFileDto> = emptyList()
)

@Serializable
data class DiuNoticeLinksDto(
    val first: String? = null,
    val last: String? = null,
    val prev: String? = null,
    val next: String? = null
)

@Serializable
data class DiuNoticeMetaDto(
    @SerialName("current_page") val currentPage: Int = 1,
    @SerialName("last_page") val lastPage: Int = 1,
    @SerialName("per_page") val perPage: Int = 40,
    val total: Int = 0
)

@Serializable
data class DiuNoticePageDto(
    val data: List<DiuNoticeItemDto> = emptyList(),
    val links: DiuNoticeLinksDto = DiuNoticeLinksDto(),
    val meta: DiuNoticeMetaDto = DiuNoticeMetaDto()
)

// ── Retrofit Interface ────────────────────────────────────────────────────────

interface DiuNoticeApi {
    @GET("notice")
    suspend fun getNotices(
        @Query("page") page: Int = 1
    ): DiuNoticePageDto
}

