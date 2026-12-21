package com.qubartech.campusly.feature.home.presentation

import androidx.lifecycle.viewModelScope
import com.qubartech.campusly.core.data.FirestoreQueryService
import com.qubartech.campusly.core.model.BusSchedule
import com.qubartech.campusly.core.model.PersonalDeadline
import com.qubartech.campusly.core.model.RecentNotification
import com.qubartech.campusly.core.model.RoutineEntry
import com.qubartech.campusly.core.model.SubjectPerformance
import com.qubartech.campusly.core.model.UserRole
import com.qubartech.campusly.core.arch.MviViewModel
import com.qubartech.campusly.core.arch.UiState
import com.qubartech.campusly.core.arch.UiEvent
import com.qubartech.campusly.core.arch.UiEffect
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val notifications: List<RecentNotification> = emptyList(),
    val deadlines: List<PersonalDeadline> = emptyList(),
    val routineEntries: List<RoutineEntry> = emptyList(),
    val busSchedules: List<BusSchedule> = emptyList(),
    val subjectPerformance: List<SubjectPerformance> = emptyList(),
    val cgpaOverview: Float = 0f,
    val cgpaHistory: List<Float> = emptyList(),
    val errorMessage: String? = null
) : UiState

sealed interface HomeEvent : UiEvent {
    data class SessionChanged(val uid: String, val role: UserRole) : HomeEvent
    data object Refresh : HomeEvent
}

sealed interface HomeEffect : UiEffect {
    data class ShowToast(val message: String) : HomeEffect
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val queryService: FirestoreQueryService
) : MviViewModel<HomeUiState, HomeEvent, HomeEffect>(HomeUiState()) {

    private var currentUid: String? = null
    private var currentRole: UserRole = UserRole.STUDENT

    override fun handleEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.SessionChanged -> {
                val hasChanged = currentUid != event.uid || currentRole != event.role
                currentUid = event.uid
                currentRole = event.role
                if (hasChanged) {
                    refresh()
                }
            }

            HomeEvent.Refresh -> refresh()
        }
    }

    private fun refresh() {
        val uid = currentUid
        if (uid.isNullOrBlank()) {
            setState { copy(isLoading = false, deadlines = emptyList(), notifications = emptyList()) }
            return
        }

        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null) }
            runCatching {
                val notifications = queryService.recentNotifications(limit = 8)
                    .mapNotNull { row ->
                        val title = row["title"].orEmpty()
                        if (title.isBlank()) return@mapNotNull null
                        RecentNotification(
                            title = title,
                            audience = row["audience"].orEmpty().ifBlank { "All" },
                            date = row["date"].orEmpty()
                        )
                    }

                val deadlines = queryService.personalDeadlines(
                    userId = uid,
                    role = currentRole.name,
                    limit = 8
                ).mapNotNull { row ->
                    val title = row["title"].orEmpty()
                    if (title.isBlank()) return@mapNotNull null
                    PersonalDeadline(
                        id = row["id"].orEmpty(),
                        title = title,
                        category = row["category"].orEmpty().ifBlank { "General" },
                        date = row["date"].orEmpty(),
                        status = row["status"].orEmpty().ifBlank { "open" }
                    )
                }

                val routines = queryService.classRoutine(batch = "99", semester = null, day = "tuesday", targetDept = null).mapNotNull { row ->
                    val courseCode = row["courseCode"].orEmpty()
                    if (courseCode.isBlank()) return@mapNotNull null
                    RoutineEntry(
                        batch = row["batch"].orEmpty(),
                        day = row["day"].orEmpty(),
                        time = row["time"].orEmpty(),
                        courseCode = courseCode,
                        courseTitle = row["courseTitle"].orEmpty(),
                        room = row["room"].orEmpty()
                    )
                }

                val buses = queryService.busSchedule(day = "tuesday").mapNotNull { row ->
                    val route = row["route"].orEmpty()
                    if (route.isBlank()) return@mapNotNull null
                    BusSchedule(
                        route = route,
                        day = row["day"].orEmpty(),
                        departure = row["departure"].orEmpty(),
                        pickupPoint = row["pickupPoint"].orEmpty(),
                        destination = row["destination"].orEmpty()
                    )
                }

                val performance = queryService.subjectPerformance().mapNotNull { row ->
                    val subject = row["subject"].orEmpty()
                    if (subject.isBlank()) return@mapNotNull null
                    SubjectPerformance(
                        subject = subject,
                        score = row["score"]?.toIntOrNull() ?: 0,
                        trendDelta = row["trendDelta"]?.toIntOrNull() ?: 0
                    )
                }

                Triple(notifications, deadlines, Triple(routines, buses, performance))
            }.onSuccess { (notifications, deadlines, extras) ->
                val (routines, buses, performance) = extras
                setState {
                    copy(
                        isLoading = false,
                        notifications = if (notifications.isEmpty()) fallbackNotifications else notifications,
                        deadlines = if (deadlines.isEmpty()) fallbackDeadlines else deadlines,
                        routineEntries = if (routines.isEmpty()) fallbackRoutines else routines,
                        busSchedules = if (buses.isEmpty()) fallbackBuses else buses,
                        subjectPerformance = if (performance.isEmpty()) fallbackPerformance else performance,
                        cgpaOverview = fallbackCgpaOverview,
                        cgpaHistory = fallbackCgpaHistory
                    )
                }
            }.onFailure { throwable ->
                val error = throwable.message ?: "Failed to load dashboard."
                setState {
                    copy(
                        isLoading = false,
                        notifications = fallbackNotifications,
                        deadlines = fallbackDeadlines,
                        routineEntries = fallbackRoutines,
                        busSchedules = fallbackBuses,
                        subjectPerformance = fallbackPerformance,
                        cgpaOverview = fallbackCgpaOverview,
                        cgpaHistory = fallbackCgpaHistory,
                        errorMessage = error
                    )
                }
                setEffect { HomeEffect.ShowToast(error) }
            }
        }
    }

    private companion object {
        val fallbackNotifications = listOf(
            RecentNotification(
                title = "Tuition payment reminder published",
                audience = "Students",
                date = "2026-02-21"
            ),
            RecentNotification(
                title = "Midterm form fill-up deadline update",
                audience = "Students",
                date = "2026-02-20"
            )
        )

        val fallbackDeadlines = listOf(
            PersonalDeadline(
                id = "d1",
                title = "Midterm Form Fill-up",
                category = "Exam",
                date = "2026-02-27",
                status = "open"
            ),
            PersonalDeadline(
                id = "d2",
                title = "Tuition Fee Payment",
                category = "Finance",
                date = "2026-03-02",
                status = "upcoming"
            )
        )

        val fallbackRoutines = listOf(
            RoutineEntry(batch = "99", day = "Tuesday", time = "10:00 AM", courseCode = "CSE323", courseTitle = "Operating Systems", room = "410"),
            RoutineEntry(batch = "99", day = "Tuesday", time = "11:30 AM", courseCode = "CSE331", courseTitle = "Compiler Design", room = "412")
        )

        val fallbackBuses = listOf(
            BusSchedule(route = "Dhanmondi Route", day = "Tuesday", departure = "07:30 AM", pickupPoint = "Jigatola", destination = "Permanent Campus"),
            BusSchedule(route = "Uttara Route", day = "Tuesday", departure = "07:45 AM", pickupPoint = "Azampur", destination = "Permanent Campus")
        )

        val fallbackPerformance = listOf(
            SubjectPerformance("Math-2", 58, -5),
            SubjectPerformance("Database Systems", 71, +2),
            SubjectPerformance("Computer Networks", 63, -1)
        )

        val fallbackCgpaOverview = 3.84f
        val fallbackCgpaHistory = listOf(3.20f, 3.42f, 3.15f, 3.61f, 3.84f)
    }
}
