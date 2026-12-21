package com.qubartech.campusly.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.qubartech.campusly.core.model.LearningInsight
import com.qubartech.campusly.core.model.SubjectPerformance
import com.qubartech.campusly.core.model.UserRole
import com.qubartech.campusly.feature.assistant.presentation.AssistantEvent
import com.qubartech.campusly.feature.assistant.presentation.AssistantScreen
import com.qubartech.campusly.feature.assistant.presentation.AssistantViewModel
import com.qubartech.campusly.feature.deadlines.presentation.DeadlineCenterScreen
import com.qubartech.campusly.feature.faculty.presentation.FacultyScreen
import com.qubartech.campusly.feature.faculty.presentation.FacultyViewModel
import com.qubartech.campusly.feature.home.presentation.HomeViewModel
import com.qubartech.campusly.feature.insights.presentation.InsightsScreen
import com.qubartech.campusly.feature.management.presentation.ManagementScreen
import com.qubartech.campusly.feature.management.presentation.ManagementViewModel
import com.qubartech.campusly.feature.notices.presentation.NoticeHubScreen
import com.qubartech.campusly.feature.notices.presentation.NoticeHubViewModel
import com.qubartech.campusly.feature.ticketing.presentation.ServiceTicketUi
import com.qubartech.campusly.feature.ticketing.presentation.TicketingScreen
import com.qubartech.campusly.feature.workspace.presentation.WorkspaceScreen
import com.qubartech.campusly.feature.results.presentation.ResultAnalysisScreen

@Composable
fun AppNavHost(
    userRole: UserRole,
    onLogout: () -> Unit,
    selectedPrimaryRoute: AppRoute,
    onPrimaryRouteChange: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val homeViewModel: HomeViewModel = hiltViewModel()
    val assistantViewModel: AssistantViewModel = hiltViewModel()
    val facultyViewModel: FacultyViewModel = hiltViewModel()
    val managementViewModel: ManagementViewModel = hiltViewModel()
    val noticeHubViewModel: NoticeHubViewModel = hiltViewModel()

    val assistantState by assistantViewModel.uiState.collectAsState()
    val facultyState by facultyViewModel.uiState.collectAsState()
    val managementState by managementViewModel.uiState.collectAsState()
    val homeState by homeViewModel.uiState.collectAsState()
    val noticeHubState by noticeHubViewModel.uiState.collectAsState()

    val primaryRoutes = primaryNavItems(userRole).map { it.route }.toSet()

    val backStack = remember(userRole) {
        mutableStateListOf<AppRoute>(AppRoute.Workspace)
    }

    // Keep bottom nav in sync when selectedPrimaryRoute changes externally (bottom bar tap)
    LaunchedEffect(selectedPrimaryRoute) {
        if (backStack.lastOrNull() != selectedPrimaryRoute) {
            backStack.clear()
            backStack.add(selectedPrimaryRoute)
        }
    }

    fun navigate(route: AppRoute) {
        if (!canAccessRoute(userRole, route)) return
        if (route in primaryRoutes) {
            backStack.clear()
            backStack.add(route)
            onPrimaryRouteChange(route)
        } else if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    val insightPerformance = managementState.snapshot?.subjectPerformance?.ifEmpty { samplePerformance() }
        ?: samplePerformance()
    val insightTips = managementState.snapshot?.learningInsights?.ifEmpty { sampleInsights() }
        ?: sampleInsights()

    NavDisplay(
        backStack = backStack,
        modifier = modifier.fillMaxSize(),
        onBack = {
            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        },
        entryProvider = entryProvider<AppRoute> {
            entry<AppRoute.Workspace> {
                WorkspaceScreen(
                    role = userRole,
                    homeState = homeState,
                    onNavigate = ::navigate
                )
            }
            entry<AppRoute.Assistant> {
                val context = androidx.compose.ui.platform.LocalContext.current
                LaunchedEffect(assistantViewModel) {
                    assistantViewModel.effect.collect { effect ->
                        when (effect) {
                            is com.qubartech.campusly.feature.assistant.presentation.AssistantEffect.ShowToast -> {
                                android.widget.Toast.makeText(context, effect.message, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
                AssistantScreen(
                    messages = assistantState.messages,
                    quickPrompts = assistantState.quickPrompts,
                    inputText = assistantState.inputText,
                    isLoading = assistantState.isLoading,
                    onInputChange = { assistantViewModel.setEvent(AssistantEvent.InputChanged(it)) },
                    onQuickPromptClick = { assistantViewModel.setEvent(AssistantEvent.QuickPromptClicked(it)) },
                    onSendClick = { assistantViewModel.setEvent(AssistantEvent.SendClicked) }
                )
            }
            entry<AppRoute.NoticeHub> {
                val context = androidx.compose.ui.platform.LocalContext.current
                LaunchedEffect(noticeHubViewModel) {
                    noticeHubViewModel.effect.collect { effect ->
                        when (effect) {
                            is com.qubartech.campusly.feature.notices.presentation.NoticeHubEffect.ShowToast -> {
                                android.widget.Toast.makeText(context, effect.message, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
                NoticeHubScreen(
                    state = noticeHubState,
                    onLoadMore = { noticeHubViewModel.setEvent(com.qubartech.campusly.feature.notices.presentation.NoticeHubEvent.LoadNextPage) },
                    onRetry = { noticeHubViewModel.setEvent(com.qubartech.campusly.feature.notices.presentation.NoticeHubEvent.LoadFirstPage) }
                )
            }
            entry<AppRoute.DeadlineAlerts> {
                DeadlineCenterScreen(deadlines = homeState.deadlines.ifEmpty { sampleDeadlines() })
            }
            entry<AppRoute.Insights> {
                InsightsScreen(
                    subjectPerformance = insightPerformance,
                    insights = insightTips
                )
            }
            entry<AppRoute.Faculty> {
                val context = androidx.compose.ui.platform.LocalContext.current
                LaunchedEffect(facultyViewModel) {
                    facultyViewModel.effect.collect { effect ->
                        when (effect) {
                            is com.qubartech.campusly.feature.faculty.presentation.FacultyEffect.ShowToast -> {
                                android.widget.Toast.makeText(context, effect.message, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
                FacultyScreen(
                    state = facultyState,
                    onFacultyClick = { facultyViewModel.setEvent(com.qubartech.campusly.feature.faculty.presentation.FacultyEvent.FacultySelected(it)) },
                    onCloseDetails = { facultyViewModel.setEvent(com.qubartech.campusly.feature.faculty.presentation.FacultyEvent.DetailsClosed) },
                    onSearchQueryChange = { facultyViewModel.setEvent(com.qubartech.campusly.feature.faculty.presentation.FacultyEvent.SearchQueryChanged(it)) },
                    onTypeSelected = { facultyViewModel.setEvent(com.qubartech.campusly.feature.faculty.presentation.FacultyEvent.EmployeeTypeSelected(it)) },
                    onDepartmentSelected = { facultyViewModel.setEvent(com.qubartech.campusly.feature.faculty.presentation.FacultyEvent.DepartmentFilterSelected(it)) }
                )
            }
            entry<AppRoute.Ticketing> {
                TicketingScreen(tickets = sampleTickets())
            }
            entry<AppRoute.Management> {
                if (canAccessRoute(userRole, AppRoute.Management)) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    LaunchedEffect(managementViewModel) {
                        managementViewModel.effect.collect { effect ->
                            when (effect) {
                                is com.qubartech.campusly.feature.management.presentation.ManagementEffect.ShowToast -> {
                                    android.widget.Toast.makeText(context, effect.message, android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                    ManagementScreen(
                        snapshot = managementState.snapshot,
                        isLoading = managementState.isLoading,
                        onActionClick = { managementViewModel.setEvent(com.qubartech.campusly.feature.management.presentation.ManagementEvent.RunAction(it)) }
                    )
                } else {
                    AccessDeniedPlaceholder()
                }
            }
            entry<AppRoute.ResultAnalysis> {
                ResultAnalysisScreen(
                    onBack = {
                        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                    }
                )
            }
        }
    )
}

// ── Helpers ───────────────────────────────────────────────────────────────────

@Composable
private fun AccessDeniedPlaceholder() {
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text("This panel is available to Teacher/Admin roles only.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun samplePerformance(): List<SubjectPerformance> = listOf(
    SubjectPerformance("Math-2", 58, -5),
    SubjectPerformance("Database Systems", 71, +2),
    SubjectPerformance("Computer Networks", 63, -1)
)

private fun sampleInsights(): List<LearningInsight> = listOf(
    LearningInsight(
        topic = "Math-2",
        riskLevel = "High",
        note = "Focus on integration and sequence exercises before next quiz."
    ),
    LearningInsight(
        topic = "Computer Networks",
        riskLevel = "Medium",
        note = "Revise routing and subnetting problems with guided practice."
    )
)

private fun sampleDeadlines() = listOf(
    com.qubartech.campusly.core.model.PersonalDeadline(
        id = "d1", title = "Tuition Payment", category = "Finance", date = "2026-03-02", status = "upcoming"
    ),
    com.qubartech.campusly.core.model.PersonalDeadline(
        id = "d2", title = "Add/Drop Window Ends", category = "Registration", date = "2026-03-05", status = "open"
    )
)

private fun sampleTickets(): List<ServiceTicketUi> = listOf(
    ServiceTicketUi("SRV-1289", "Transcript correction request", "Registrar", "in-progress", "ETA: 2 days"),
    ServiceTicketUi("SRV-1292", "Student ID replacement", "Student Affairs", "open", "ETA: 3 days")
)





