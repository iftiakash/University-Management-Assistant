package com.qubartech.campusly.feature.management.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.qubartech.campusly.core.model.BusSchedule
import com.qubartech.campusly.core.model.ClubActivity
import com.qubartech.campusly.core.model.Competition
import com.qubartech.campusly.core.model.DepartmentInfo
import com.qubartech.campusly.core.model.ManagementAction
import com.qubartech.campusly.core.model.ManagementSnapshot
import com.qubartech.campusly.core.model.Notice
import com.qubartech.campusly.core.model.RecentNotification
import com.qubartech.campusly.core.model.RoutineEntry
import com.qubartech.campusly.core.model.SubjectPerformance
import com.qubartech.campusly.core.model.StaffMember
import com.qubartech.campusly.core.model.StudentStat
import com.qubartech.campusly.core.model.SyncStatus
import com.qubartech.campusly.core.ui.theme.CampuslyTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManagementScreen(
    snapshot: ManagementSnapshot?,
    isLoading: Boolean,
    onActionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (snapshot == null && isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val data = snapshot ?: return

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroCard()
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(data.studentStats) { stat ->
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stat.value,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stat.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Realtime status", "Auto sync", "RAG indexing", "Role based access").forEach { label ->
                    AssistChip(
                        onClick = {},
                        label = { Text(label) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }
        }

        item {
            SubjectPerformanceSection(
                performance = data.subjectPerformance,
                insights = data.learningInsights
            )
        }

        item {
            BatchCgpaSection(data.batchCgpaStats)
        }

        item {
            RecentNotificationsSection(data.recentNotifications)
        }

        item {
            ActionSectionCard(actions = data.actions, onActionClick = onActionClick)
        }

        item {
            DataSectionCard(
                title = "Academic Data Health",
                icon = { Icon(Icons.Rounded.School, contentDescription = null) },
                rows = data.departments.map { "${it.name} | ${it.admissionEmail} | ${it.hotline}" }
            )
        }

        item {
            DataSectionCard(
                title = "Schedule Operations",
                icon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                rows = buildList {
                    addAll(data.routineEntries.take(4).map {
                        "Class: ${it.batch} ${it.day} ${it.time} - ${it.courseCode}"
                    })
                    addAll(data.busSchedules.take(3).map {
                        "Bus: ${it.day} ${it.departure} - ${it.route}"
                    })
                }
            )
        }

        item {
            DataSectionCard(
                title = "Notices and Compliance",
                icon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null) },
                rows = data.notices.map { "${it.date} | ${it.title}" }
            )
        }

        item {
            DataSectionCard(
                title = "Club Intelligence Feed",
                icon = { Icon(Icons.Rounded.Hub, contentDescription = null) },
                rows = data.clubActivities.map { "${it.date} | ${it.clubName} - ${it.title}" }
            )
        }

        item {
            DataSectionCard(
                title = "Faculty and Staff",
                icon = { Icon(Icons.Rounded.People, contentDescription = null) },
                rows = data.staffMembers.map { "${it.name}, ${it.designation}, ${it.department}" } +
                    data.competitions.take(2).map { "Competition: ${it.year} | ${it.title}" }
            )
        }
    }
}

@Composable
private fun BatchCgpaSection(batchStats: List<com.qubartech.campusly.core.model.BatchCgpaStat>) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Batch CGPA Analytics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            val sorted = batchStats.sortedByDescending { it.avgCgpa }
            val highest = sorted.firstOrNull()
            val lowest = sorted.lastOrNull()
            if (highest != null && lowest != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InsightPill(
                        title = "Highest Batch",
                        value = "${highest.batch} (${String.format("%.2f", highest.avgCgpa)})",
                        color = Color(0xFF15803D)
                    )
                    InsightPill(
                        title = "Lowest Batch",
                        value = "${lowest.batch} (${String.format("%.2f", lowest.avgCgpa)})",
                        color = Color(0xFFB91C1C)
                    )
                }
            }

            batchStats.forEach { stat ->
                Text(
                    text = "Batch ${stat.batch}: CGPA ${String.format("%.2f", stat.avgCgpa)} • ${stat.students} students",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecentNotificationsSection(notifications: List<RecentNotification>) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Recent Notifications",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            notifications.take(6).forEach { item ->
                ElevatedCard(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = "Audience: ${item.audience} • ${item.date}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectPerformanceSection(
    performance: List<SubjectPerformance>,
    insights: List<com.qubartech.campusly.core.model.LearningInsight>
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Academic Performance Analytics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Subject-wise performance with risk-focused learning insights.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SubjectBarChart(performance = performance)

            val strongest = performance.maxByOrNull { it.score }
            val weakest = performance.minByOrNull { it.score }
            if (strongest != null && weakest != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InsightPill(
                        title = "Strongest",
                        value = "${strongest.subject} (${strongest.score}%)",
                        color = Color(0xFF15803D)
                    )
                    InsightPill(
                        title = "Needs Focus",
                        value = "${weakest.subject} (${weakest.score}%)",
                        color = Color(0xFFB91C1C)
                    )
                }
            }

            insights.forEach { insight ->
                ElevatedCard(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${insight.topic} • ${insight.riskLevel} risk",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = insight.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectBarChart(performance: List<SubjectPerformance>) {
    if (performance.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        performance.forEach { item ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(item.subject, style = MaterialTheme.typography.labelMedium)
                    val trend = if (item.trendDelta >= 0) "+${item.trendDelta}" else "${item.trendDelta}"
                    Text("${item.score}%  $trend", style = MaterialTheme.typography.labelMedium)
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                ) {
                    drawRoundRect(
                        color = Color.LightGray.copy(alpha = 0.35f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f),
                        style = Stroke(width = 1.2f)
                    )
                    val width = size.width * (item.score / 100f)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = if (item.score >= 75) {
                                listOf(Color(0xFF0F766E), Color(0xFF14B8A6))
                            } else if (item.score >= 65) {
                                listOf(Color(0xFFB45309), Color(0xFFF59E0B))
                            } else {
                                listOf(Color(0xFFB91C1C), Color(0xFFEF4444))
                            }
                        ),
                        size = androidx.compose.ui.geometry.Size(width, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f)
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightPill(
    title: String,
    value: String,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = color)
            Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ActionSectionCard(
    actions: List<ManagementAction>,
    onActionClick: (String) -> Unit
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null)
                Text(
                    text = "Operational Actions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            actions.forEach { action ->
                ElevatedCard(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(action.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(action.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Last run: ${action.lastRunLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onActionClick(action.id) },
                            enabled = action.status != SyncStatus.RUNNING
                        ) {
                            Text(
                                when (action.status) {
                                    SyncStatus.IDLE -> "Run Now"
                                    SyncStatus.RUNNING -> "Running..."
                                    SyncStatus.SUCCESS -> "Run Again"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard() {
    ElevatedCard(shape = RoundedCornerShape(24.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Campus Control Center",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    text = "Track data freshness, sync operations, and assistant knowledge quality.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("Firestore", Color(0xFF1D4ED8))
                    StatusPill("Qdrant", Color(0xFF065F46))
                    StatusPill("LLM Route", Color(0xFF7C2D12))
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    Surface(color = color.copy(alpha = 0.85f), shape = RoundedCornerShape(30.dp)) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}

@Composable
private fun DataSectionCard(
    title: String,
    icon: @Composable () -> Unit,
    rows: List<String>,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    icon()
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Text("${rows.size} items", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            rows.take(6).forEach { row ->
                Text(
                    text = row,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun ManagementScreenPreview() {
    CampuslyTheme {
        ManagementScreen(
            snapshot = ManagementSnapshot(
                departments = listOf(DepartmentInfo("CSE", "admission.cse@diu.edu.bd", "+880-2-9812345", "9:00 AM - 5:00 PM")),
                routineEntries = listOf(RoutineEntry("99 Batch", "Friday", "9:00-10:20", "CSE-491", "Machine Learning", "AB4-710")),
                busSchedules = listOf(BusSchedule("Uttara -> DIU", "Thursday", "7:30 AM", "House Building", "Permanent Campus")),
                notices = listOf(Notice("Midterm Exam Form Fill-up", "2026-02-18", "Form fill-up opens February 21 and closes February 27.")),
                competitions = listOf(Competition("National Hackathon Finalist", 2025, "ICT Division", "Team DIU reached top 10.")),
                studentStats = listOf(StudentStat("Active Students", "24,700"), StudentStat("Departments", "25")),
                subjectPerformance = listOf(
                    SubjectPerformance("Machine Learning", 84, +6),
                    SubjectPerformance("Database Systems", 66, -4),
                    SubjectPerformance("Computer Networks", 61, -5)
                ),
                learningInsights = listOf(
                    com.qubartech.campusly.core.model.LearningInsight(
                        "Database Query Optimization",
                        "High",
                        "Frequent mistakes in JOIN and GROUP BY questions."
                    )
                ),
                batchCgpaStats = listOf(
                    com.qubartech.campusly.core.model.BatchCgpaStat("98", 3.58, 220),
                    com.qubartech.campusly.core.model.BatchCgpaStat("99", 3.44, 245),
                    com.qubartech.campusly.core.model.BatchCgpaStat("100", 3.12, 260)
                ),
                recentNotifications = listOf(
                    RecentNotification("Midterm Exam Seat Plan Published", "Students", "2026-02-20"),
                    RecentNotification("Faculty Meeting on OBE Review", "Teachers", "2026-02-19")
                ),
                staffMembers = listOf(
                    StaffMember(
                        id = "f002",
                        name = "Dr. Amina Rahman",
                        designation = "Professor & Head",
                        department = "CSE",
                        phone = "+8801812345678",
                        room = "AB4-510",
                        email = "amina.rahman@diu.edu.bd"
                    )
                ),
                clubActivities = listOf(ClubActivity("DIU Robotics Club", "2026-02-15", "Line Follower Workshop", "Hands-on workshop.")),
                actions = listOf(
                    ManagementAction(
                        id = "sync_notices",
                        title = "Sync Notices",
                        subtitle = "Pull latest DIU notice board and refresh vector index.",
                        lastRunLabel = "Today, 10:20 AM",
                        status = SyncStatus.SUCCESS
                    )
                )
            ),
            isLoading = false,
            onActionClick = {}
        )
    }
}
