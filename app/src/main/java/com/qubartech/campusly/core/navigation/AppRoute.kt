package com.qubartech.campusly.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalActivity
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalActivity
import androidx.compose.material.icons.rounded.School
import androidx.compose.ui.graphics.vector.ImageVector
import com.qubartech.campusly.core.model.UserRole

sealed interface AppRoute {
    data object Workspace : AppRoute
    data object Assistant : AppRoute
    data object NoticeHub : AppRoute
    data object DeadlineAlerts : AppRoute
    data object Insights : AppRoute
    data object Faculty : AppRoute
    data object Ticketing : AppRoute
    data object Management : AppRoute
    data object ResultAnalysis : AppRoute
}

data class NavItem(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

fun primaryNavItems(role: UserRole): List<NavItem> {
    val base = listOf(
        NavItem(AppRoute.Workspace, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
        NavItem(AppRoute.Assistant, "Assistant", Icons.Rounded.Forum, Icons.Outlined.Forum),
        NavItem(AppRoute.NoticeHub, "Notices", Icons.Rounded.Campaign, Icons.Outlined.Campaign),
        NavItem(AppRoute.Faculty, "Faculty", Icons.Rounded.School, Icons.Outlined.School)
    )
    return when (role) {
        UserRole.STUDENT -> base + NavItem(
            AppRoute.Ticketing,
            "Services",
            Icons.Rounded.LocalActivity,
            Icons.Outlined.LocalActivity
        )

        UserRole.TEACHER, UserRole.ADMIN -> base + NavItem(
            AppRoute.Management,
            "Analytics",
            Icons.Rounded.AutoGraph,
            Icons.Outlined.AutoGraph
        )
    }
}

fun canAccessRoute(role: UserRole, route: AppRoute): Boolean {
    return when (route) {
        AppRoute.Management -> role == UserRole.TEACHER || role == UserRole.ADMIN
        else -> true
    }
}

fun routeTitle(route: AppRoute): String {
    return when (route) {
        AppRoute.Workspace -> "Student Dashboard"
        AppRoute.Assistant -> "Campus Assistant"
        AppRoute.NoticeHub -> "Unified Notice Hub"
        AppRoute.DeadlineAlerts -> "Smart Deadline Alerts"
        AppRoute.Insights -> "Result Insights"
        AppRoute.Faculty -> "Faculty & Staff"
        AppRoute.Ticketing -> "Student Services"
        AppRoute.Management -> "Management Analytics"
        AppRoute.ResultAnalysis -> "Result Analysis"
    }
}

fun routeSubtitle(route: AppRoute): String {
    return when (route) {
        AppRoute.Workspace -> "Your daily campus overview"
        AppRoute.Assistant -> "Routine, exam and bus in natural language"
        AppRoute.NoticeHub -> "Verified updates from official sources"
        AppRoute.DeadlineAlerts -> "Never miss forms, tuition or registration"
        AppRoute.Insights -> "Performance trends and actionable suggestions"
        AppRoute.Faculty -> "Call, email, profile and office hours"
        AppRoute.Ticketing -> "Track student service issues with ETA"
        AppRoute.Management -> "Attendance risk and batch-level indicators"
        AppRoute.ResultAnalysis -> "Detailed semester-wise result breakdown"
    }
}
