package com.qubartech.campusly.feature.notices.presentation

import com.qubartech.campusly.feature.notices.domain.NoticeRepository
import androidx.lifecycle.viewModelScope
import com.qubartech.campusly.feature.notices.data.DiuNoticeItem
import com.qubartech.campusly.feature.notices.domain.DiuNoticeRepository
import com.qubartech.campusly.core.arch.MviViewModel
import com.qubartech.campusly.core.arch.UiState
import com.qubartech.campusly.core.arch.UiEvent
import com.qubartech.campusly.core.arch.UiEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NoticeHubUiState(
    val notices: List<DiuNoticeItem> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val currentPage: Int = 0,
    val lastPage: Int = 1,
    val totalCount: Int = 0,
    val errorMessage: String? = null
) : UiState {
    val hasMorePages: Boolean get() = currentPage < lastPage
}

sealed interface NoticeHubEvent : UiEvent {
    data object LoadFirstPage : NoticeHubEvent
    data object LoadNextPage : NoticeHubEvent
}

sealed interface NoticeHubEffect : UiEffect {
    data class ShowToast(val message: String) : NoticeHubEffect
}

@HiltViewModel
class NoticeHubViewModel @Inject constructor(
    private val repository: DiuNoticeRepository
) : MviViewModel<NoticeHubUiState, NoticeHubEvent, NoticeHubEffect>(NoticeHubUiState()) {

    init {
        setEvent(NoticeHubEvent.LoadFirstPage)
    }

    override fun handleEvent(event: NoticeHubEvent) {
        when (event) {
            NoticeHubEvent.LoadFirstPage -> loadFirstPage()
            NoticeHubEvent.LoadNextPage -> loadNextPage()
        }
    }

    private fun loadFirstPage() {
        if (currentState.isLoading) return
        setState { copy(isLoading = true, notices = emptyList(), currentPage = 0, errorMessage = null) }
        viewModelScope.launch {
            repository.getNoticePage(1).fold(
                onSuccess = { page ->
                    setState {
                        copy(
                            isLoading = false,
                            notices = page.items,
                            currentPage = page.currentPage,
                            lastPage = page.lastPage,
                            totalCount = page.total
                        )
                    }
                },
                onFailure = { e ->
                    val error = e.message ?: "Failed to load notices"
                    setState { copy(isLoading = false, errorMessage = error) }
                    setEffect { NoticeHubEffect.ShowToast(error) }
                }
            )
        }
    }

    private fun loadNextPage() {
        val state = currentState
        if (state.isLoadingMore || !state.hasMorePages) return
        val nextPage = state.currentPage + 1
        setState { copy(isLoadingMore = true, errorMessage = null) }
        viewModelScope.launch {
            repository.getNoticePage(nextPage).fold(
                onSuccess = { page ->
                    setState {
                        copy(
                            isLoadingMore = false,
                            notices = notices + page.items,
                            currentPage = page.currentPage,
                            lastPage = page.lastPage,
                            totalCount = page.total
                        )
                    }
                },
                onFailure = { e ->
                    val error = e.message ?: "Failed to load more"
                    setState { copy(isLoadingMore = false, errorMessage = error) }
                    setEffect { NoticeHubEffect.ShowToast(error) }
                }
            )
        }
    }
}
