package com.qubartech.campusly

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.qubartech.campusly.core.model.UserRole
import com.qubartech.campusly.feature.auth.presentation.AuthEvent
import com.qubartech.campusly.feature.auth.presentation.AuthScreen
import com.qubartech.campusly.feature.auth.presentation.AuthViewModel
import com.qubartech.campusly.feature.auth.presentation.AuthEffect
import com.qubartech.campusly.feature.home.presentation.HomeEvent
import com.qubartech.campusly.feature.home.presentation.HomeViewModel
import com.qubartech.campusly.core.navigation.AppNavHost
import com.qubartech.campusly.core.navigation.AppRoute
import com.qubartech.campusly.core.navigation.NavItem
import com.qubartech.campusly.core.navigation.primaryNavItems
import com.qubartech.campusly.core.navigation.routeSubtitle
import com.qubartech.campusly.core.navigation.routeTitle

@Composable
fun CampuslyApp() {
    val authViewModel: AuthViewModel = hiltViewModel()
    val homeViewModel: HomeViewModel = hiltViewModel()
    val authState by authViewModel.uiState.collectAsState()

    val currentUser = authState.currentUser

    val context = LocalContext.current
    LaunchedEffect(authViewModel) {
        authViewModel.effect.collect { effect ->
            when (effect) {
                is AuthEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                AuthEffect.NavigateToHome -> { /* handled by state */ }
            }
        }
    }

    if (currentUser == null) {
        AuthScreen(state = authState, onEvent = authViewModel::setEvent)
        return
    }

    LaunchedEffect(currentUser.uid, currentUser.role) {
        homeViewModel.setEvent(HomeEvent.SessionChanged(currentUser.uid, currentUser.role))
    }

    val primaryItems = primaryNavItems(currentUser.role)

    // Track selected primary route for bottom bar
    var selectedPrimaryRoute by remember(currentUser.uid) { mutableStateOf<AppRoute>(AppRoute.Workspace) }

    // We use a simple callback to keep bottom nav in sync
    // The actual backstack lives inside AppNavHost

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                route = selectedPrimaryRoute,
                role = currentUser.role,
                onLogout = { authViewModel.setEvent(AuthEvent.Logout) }
            )
        },
        bottomBar = {
            AppBottomBar(
                items = primaryItems,
                selectedRoute = selectedPrimaryRoute,
                onSelect = { selectedPrimaryRoute = it }
            )
        }
    ) { innerPadding ->
        AppNavHost(
            userRole = currentUser.role,
            onLogout = { authViewModel.setEvent(AuthEvent.Logout) },
            selectedPrimaryRoute = selectedPrimaryRoute,
            onPrimaryRouteChange = { selectedPrimaryRoute = it },
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
private fun AppBottomBar(
    items: List<NavItem>,
    selectedRoute: AppRoute,
    onSelect: (AppRoute) -> Unit
) {
    NavigationBar(
        tonalElevation = 0.dp,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        items.forEach { item ->
            NavigationBarItem(
                selected = item.route == selectedRoute,
                onClick = { onSelect(item.route) },
                icon = {
                    Icon(
                        imageVector = if (item.route == selectedRoute) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = Color.White,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun AppTopBar(
    route: AppRoute,
    role: UserRole,
    onLogout: () -> Unit
) {
    Surface(
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Gradient logo badge
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "C",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = routeTitle(route),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = routeSubtitle(route),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // Role pill
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = role.name.lowercase().replaceFirstChar { it.uppercase() },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }

            IconButton(onClick = onLogout) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "Logout",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

