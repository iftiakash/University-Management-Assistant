package com.qubartech.campusly.feature.notices.data
import com.qubartech.campusly.feature.notices.domain.DiuNoticeRepository
import javax.inject.Inject
import javax.inject.Singleton

data class DiuNoticeItem(
    val id: Int,
    val title: String,
    val description: String,
    val publishedDate: String,
    val imageUrl: String?,
    val fileUrls: List<String>
)

data class DiuNoticePage(
    val items: List<DiuNoticeItem>,
    val currentPage: Int,
    val lastPage: Int,
    val total: Int
)

@Singleton
class DiuNoticeRepositoryImpl @Inject constructor(
    private val api: DiuNoticeApi
) : DiuNoticeRepository {
    override suspend fun getNoticePage(page: Int): Result<DiuNoticePage> = runCatching {
        val response = api.getNotices(page)
        DiuNoticePage(
            items = response.data.map { dto ->
                val imageFile = dto.noticeFiles.firstOrNull { file ->
                    val url = file.fileUrl.lowercase()
                    url.endsWith(".jpg") || url.endsWith(".jpeg") || url.endsWith(".png") || url.endsWith(".webp") || url.endsWith(".gif")
                }
                DiuNoticeItem(
                    id = dto.id,
                    title = dto.title,
                    description = stripHtml(dto.description.orEmpty()),
                    publishedDate = dto.publishedDate,
                    imageUrl = imageFile?.fileUrl,
                    fileUrls = dto.noticeFiles.map { it.fileUrl }.filter { it.isNotBlank() }
                )
            },
            currentPage = response.meta.currentPage,
            lastPage = response.meta.lastPage,
            total = response.meta.total
        )
    }

    private fun stripHtml(html: String): String {
        return html
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&ldquo;", "\u201C")
            .replace("&rdquo;", "\u201D")
            .replace("&lsquo;", "\u2018")
            .replace("&rsquo;", "\u2019")
            .replace("\\r\\n", "\n")
            .trim()
    }
}

