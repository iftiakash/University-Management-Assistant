package com.qubartech.campusly.feature.management.presentation

import androidx.lifecycle.viewModelScope
import com.qubartech.campusly.core.domain.CampusRepository
import com.qubartech.campusly.core.model.ManagementSnapshot
import com.qubartech.campusly.core.arch.MviViewModel
import com.qubartech.campusly.core.arch.UiState
import com.qubartech.campusly.core.arch.UiEvent
import com.qubartech.campusly.core.arch.UiEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ManagementUiState(
    val snapshot: ManagementSnapshot? = null,
    val isLoading: Boolean = true
) : UiState

sealed interface ManagementEvent : UiEvent {
    data object Refresh : ManagementEvent
    data class RunAction(val actionId: String) : ManagementEvent
}

sealed interface ManagementEffect : UiEffect {
    data class ShowToast(val message: String) : ManagementEffect
}

@HiltViewModel
class ManagementViewModel @Inject constructor(
    private val repository: CampusRepository
) : MviViewModel<ManagementUiState, ManagementEvent, ManagementEffect>(ManagementUiState()) {

    init {
        setEvent(ManagementEvent.Refresh)
    }

    override fun handleEvent(event: ManagementEvent) {
        when (event) {
            ManagementEvent.Refresh -> refresh()
            is ManagementEvent.RunAction -> runAction(event.actionId)
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            setState { copy(isLoading = true) }
            val snapshot = repository.managementSnapshot()
            setState {
                copy(
                    snapshot = snapshot,
                    isLoading = false
                )
            }
        }
    }

    private fun runAction(actionId: String) {
        viewModelScope.launch {
            setState { copy(isLoading = true) }
            val snapshot = repository.triggerManagementAction(actionId)
            setState {
                copy(snapshot = snapshot, isLoading = false)
            }
        }
    }
}
