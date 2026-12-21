package com.qubartech.campusly.feature.notices.data
import com.qubartech.campusly.core.model.NoticeFile
import com.qubartech.campusly.core.model.NoticeSearchResult
fun NoticeSearchResponseDto.toDomain(): NoticeSearchResult {
    return NoticeSearchResult(
        answer = answer,
        title = title,
        publishDate = publishDate,
        sourceUrl = sourceUrl,
        files = files.map { NoticeFile(url = it.url, type = it.type) }
    )
}
