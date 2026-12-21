package com.qubartech.campusly.feature.notices.domain

import com.qubartech.campusly.feature.notices.data.DiuNoticePage

interface DiuNoticeRepository {
    suspend fun getNoticePage(page: Int): Result<DiuNoticePage>
}
