package com.qubartech.campusly.feature.faculty.presentation

import com.qubartech.campusly.feature.faculty.domain.FacultyRepository
import androidx.lifecycle.viewModelScope
import com.qubartech.campusly.core.model.FacultyProfile
import com.qubartech.campusly.core.arch.MviViewModel
import com.qubartech.campusly.core.arch.UiState
import com.qubartech.campusly.core.arch.UiEvent
import com.qubartech.campusly.core.arch.UiEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.qubartech.campusly.feature.faculty.domain.DiuEmployeeType

data class FacultyUiState(
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val facultyList: List<FacultyProfile> = emptyList(),
    val searchQuery: String = "",
    val selectedFacultyId: String? = null,
    val errorMessage: String? = null,
    val selectedType: DiuEmployeeType = DiuEmployeeType.FACULTY,
    val selectedDepartment: String? = null
) : UiState {
    val selectedFaculty: FacultyProfile?
        get() = facultyList.firstOrNull { it.id == selectedFacultyId }
}

sealed interface FacultyEvent : UiEvent {
    data class SearchQueryChanged(val query: String) : FacultyEvent
    data class FacultySelected(val id: String) : FacultyEvent
    data object DetailsClosed : FacultyEvent
    data class EmployeeTypeSelected(val type: DiuEmployeeType) : FacultyEvent
    data class DepartmentFilterSelected(val department: String?) : FacultyEvent
}

sealed interface FacultyEffect : UiEffect {
    data class ShowToast(val message: String) : FacultyEffect
}

@OptIn(FlowPreview::class)
@HiltViewModel
class FacultyViewModel @Inject constructor(
    private val repository: FacultyRepository
) : MviViewModel<FacultyUiState, FacultyEvent, FacultyEffect>(FacultyUiState()) {

    private val _searchQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            _searchQuery
                .debounce(400)
                .distinctUntilChanged()
                .collect { executeSearch() }
        }
    }

    override fun handleEvent(event: FacultyEvent) {
        when (event) {
            is FacultyEvent.SearchQueryChanged -> {
                setState { copy(searchQuery = event.query) }
                _searchQuery.value = event.query
            }
            is FacultyEvent.FacultySelected -> {
                setState { copy(selectedFacultyId = event.id) }
            }
            FacultyEvent.DetailsClosed -> {
                setState { copy(selectedFacultyId = null) }
            }
            is FacultyEvent.EmployeeTypeSelected -> {
                setState { copy(selectedType = event.type, selectedDepartment = null) }
                viewModelScope.launch { executeSearch() }
            }
            is FacultyEvent.DepartmentFilterSelected -> {
                setState { copy(selectedDepartment = event.department) }
                viewModelScope.launch { executeSearch() }
            }
        }
    }

    private suspend fun executeSearch() {
        val query = currentState.searchQuery
        val type = currentState.selectedType
        val dept = currentState.selectedDepartment

        setState { copy(isSearching = true, errorMessage = null) }
        try {
            val results = if (query.isBlank() && dept == null) {
                repository.loadAll(type)
            } else {
                repository.searchFaculty(query, type, dept)
            }
            setState { copy(isSearching = false, facultyList = results) }
        } catch (e: Exception) {
            val err = "Search failed: ${e.message}"
            setState {
                copy(isSearching = false, errorMessage = err)
            }
            setEffect { FacultyEffect.ShowToast(err) }
        }
    }
}
