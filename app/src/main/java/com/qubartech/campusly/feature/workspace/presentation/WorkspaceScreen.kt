package com.qubartech.campusly.feature.workspace.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qubartech.campusly.core.model.*
import com.qubartech.campusly.core.navigation.AppRoute
import com.qubartech.campusly.core.ui.theme.*
import com.qubartech.campusly.feature.home.presentation.HomeUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun WorkspaceScreen(
    role: UserRole,
    homeState: HomeUiState,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier,
    studentName: String = "S.M. Rafi",
    department: String = "Computer Science & Engineering",
    batch: String = "99",
    studentId: String = "0242220005101289",
) {
    if (homeState.isLoading && homeState.routineEntries.isEmpty() && homeState.busSchedules.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val todayDate = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd")) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // ── Compact Hero: Student Identity + CGPA ──────────────────────────────
        item {
            CompactHeroSection(
                studentName = studentName,
                department = department,
                batch = batch,
                studentId = studentId,
                cgpa = homeState.cgpaOverview,
                cgpaHistory = homeState.cgpaHistory,
                todayDate = todayDate,
                onViewDetails = { onNavigate(AppRoute.ResultAnalysis) }
            )
        }

        // ── Next Class Card ───────────────────────────────────────────────────
        val routine = homeState.routineEntries.firstOrNull()
        if (routine != null) {
            item {
                HeroClassCard(routine)
            }
        }

        // ── Campus Shuttles ───────────────────────────────────────────────────
        item {
            Column {
                SectionLabel("Campus Shuttles", icon = Icons.Rounded.DirectionsBus)
                Spacer(modifier = Modifier.height(12.dp))
                val buses = homeState.busSchedules.take(2)
                if (buses.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        buses.forEach { bus ->
                            BusArrivalCard(bus)
                        }
                    }
                } else {
                    EmptyDesignHint("No shuttles currently in service.")
                }
            }
        }

        // ── Latest Notices ────────────────────────────────────────────────────
        item {
            Column {
                SectionLabel("Latest Notices", icon = Icons.Rounded.Campaign)
                Spacer(modifier = Modifier.height(12.dp))
                val notices = homeState.notifications.take(2)
                if (notices.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        notices.forEach { notice ->
                            EditorialNoticeCard(notice)
                        }
                    }
                } else {
                    EmptyDesignHint("You are all caught up for today.")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// Compact Hero Section — Name, Dept, Batch, Roll, CGPA + View Details
// ══════════════════════════════════════════════════════════════════════════════
@Composable
private fun CompactHeroSection(
    studentName: String,
    department: String,
    batch: String,
    studentId: String,
    cgpa: Float,
    cgpaHistory: List<Float>,
    todayDate: String,
    onViewDetails: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            StitchPrimary,
                            StitchPrimaryContainer
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(24.dp)
        ) {
            Column {
                // Date label
                Text(
                    text = todayDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Student name
                Text(
                    text = studentName,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = ManropeFamily),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))

                // Department
                Text(
                    text = department,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Info chips row: Batch + Student ID
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfoChip(label = "Batch", value = batch)
                    InfoChip(label = "ID", value = studentId.takeLast(6))
                }

                Spacer(modifier = Modifier.height(20.dp))

                // CGPA row with trend sparkline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "CGPA",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = if (cgpa > 0f) "%.2f".format(cgpa) else "—",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Black
                            )
                            if (cgpa > 0f) {
                                Text(
                                    text = " / 4.00",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                        }
                    }
                    // Sparkline
                    if (cgpaHistory.size >= 2) {
                        Box(modifier = Modifier.width(72.dp).height(36.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val ws = size.width / (cgpaHistory.size - 1)
                                val range = (cgpaHistory.maxOrNull()!! - cgpaHistory.minOrNull()!!)
                                val path = Path()
                                cgpaHistory.forEachIndexed { i, v ->
                                    val x = i * ws
                                    val ny = 1f - (if (range == 0f) 0.5f else (v - cgpaHistory.minOrNull()!!) / range)
                                    val y = ny * size.height
                                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(
                                    path,
                                    Color.White.copy(alpha = 0.7f),
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // View Details button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.clickable { onViewDetails() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "View Full Result Analysis",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "View details",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.12f)
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(
                text = "$label: ",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// Section Label
// ══════════════════════════════════════════════════════════════════════════════
@Composable
private fun SectionLabel(title: String, icon: ImageVector? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            letterSpacing = 0.5.sp
        )
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// Hero Next Class Card
// ══════════════════════════════════════════════════════════════════════════════
@Composable
private fun HeroClassCard(routine: RoutineEntry) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "NEXT SESSION",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = routine.courseTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ManropeFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = routine.time,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "Room ${routine.room}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// Bus Card
// ══════════════════════════════════════════════════════════════════════════════
@Composable
private fun BusArrivalCard(bus: BusSchedule) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bus.route,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Bound for ${bus.destination}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f)
            ) {
                Text(
                    text = if (bus.departure.contains(":")) "Arriving ${bus.departure}" else "Delayed",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// Notice Card (Editorial)
// ══════════════════════════════════════════════════════════════════════════════
@Composable
private fun EditorialNoticeCard(notice: RecentNotification) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = notice.audience.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = notice.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = notice.date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ══════════════════════════════════════════════════════════════════════════════
// Empty placeholder
// ══════════════════════════════════════════════════════════════════════════════
@Composable
private fun EmptyDesignHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun WorkspaceScreenPreview() {
    CampuslyTheme {
        WorkspaceScreen(
            role = UserRole.STUDENT,
            homeState = HomeUiState(
                isLoading = false,
                cgpaOverview = 3.84f,
                cgpaHistory = listOf(3.20f, 3.42f, 3.15f, 3.61f, 3.84f)
            ),
            onNavigate = {}
        )
    }
}
