package com.qubartech.campusly.feature.notices.data
import retrofit2.http.Body
import retrofit2.http.POST
interface NoticeApi {
    // The Cloud Function is deployed at /searchNotice (relative to NOTICE_SEARCH_BASE_URL)
    @POST("searchNotice")
    suspend fun searchNotice(
        @Body request: NoticeSearchRequestDto
    ): NoticeSearchResponseDto
}
