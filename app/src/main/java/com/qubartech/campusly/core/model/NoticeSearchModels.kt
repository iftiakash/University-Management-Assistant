package com.qubartech.campusly.core.model

data class NoticeFile(
    val url: String,
    val type: String
)

data class NoticeSearchResult(
    val answer: String,
    val title: String,
    val publishDate: String,
    val sourceUrl: String,
    val files: List<NoticeFile>
)

