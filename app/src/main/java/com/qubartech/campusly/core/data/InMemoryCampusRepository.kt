package com.qubartech.campusly.core.data

import com.qubartech.campusly.feature.assistant.data.AssistantQueryRouter

import com.qubartech.campusly.core.domain.CampusRepository

import com.qubartech.campusly.core.model.ChatMessage
import com.qubartech.campusly.core.model.ChatRole
import com.qubartech.campusly.core.model.FacultyProfile
import com.qubartech.campusly.core.model.BatchCgpaStat
import com.qubartech.campusly.core.model.LearningInsight
import com.qubartech.campusly.core.model.ManagementAction
import com.qubartech.campusly.core.model.ManagementSnapshot
import com.qubartech.campusly.core.model.QueryRoute
import com.qubartech.campusly.core.model.RecentNotification
import com.qubartech.campusly.core.model.SourceAttribution
import com.qubartech.campusly.core.model.SourceDomain
import com.qubartech.campusly.core.model.SubjectPerformance
import com.qubartech.campusly.core.model.SyncStatus
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InMemoryCampusRepository @Inject constructor(
    private val structuredSource: StructuredCampusDataSource,
    private val unstructuredSource: UnstructuredCampusDataSource,
    private val router: AssistantQueryRouter,
    private val firestoreQueryService: FirestoreQueryService
) : CampusRepository {

    private val actionTemplates = listOf(
        ManagementAction(
            id = "sync_notices",
            title = "Sync Notices",
            subtitle = "Pull latest DIU notice board and refresh vector index.",
            lastRunLabel = "Never"
        ),
        ManagementAction(
            id = "sync_club_feeds",
            title = "Sync Club Feeds",
            subtitle = "Collect latest Facebook posts from all listed clubs.",
            lastRunLabel = "Never"
        ),
        ManagementAction(
            id = "publish_schedule",
            title = "Publish Schedule Update",
            subtitle = "Push routine and bus schedule changes to users.",
            lastRunLabel = "Never"
        )
    )

    private val actionState: MutableMap<String, ManagementAction> = actionTemplates.associateBy { it.id }.toMutableMap()

    override fun quickPrompts(): List<String> = listOf(
        "99 batch Friday class schedule",
        "Thursday 7:30 AM bus schedule",
        "Recent DIU notices",
        "Latest robotics club activities",
        "Admission contact for CSE"
    )

    override suspend fun managementSnapshot(): ManagementSnapshot = buildSnapshot()

    override suspend fun triggerManagementAction(actionId: String): ManagementSnapshot {
        val current = actionState[actionId] ?: return buildSnapshot()
        actionState[actionId] = current.copy(status = SyncStatus.RUNNING)
        delay(750)
        actionState[actionId] = current.copy(
            status = SyncStatus.SUCCESS,
            lastRunLabel = "Today, ${LocalTime.now().format(timeFormatter)}"
        )
        return buildSnapshot()
    }

    override suspend fun facultyProfiles(): List<FacultyProfile> = structuredSource.facultyProfiles()

    override suspend fun facultyById(facultyId: String): FacultyProfile? {
        return structuredSource.facultyProfiles().firstOrNull { it.id == facultyId }
    }

    override fun welcomeMessage(): ChatMessage = assistantMessage(
        text = "Hello. I am your DIU assistant. Ask me about routines, bus schedules, notices, admissions, clubs, competitions, teachers, or student stats.",
        route = QueryRoute.MIXED,
        sources = listOf(
            SourceAttribution("Campus Knowledge Base", SourceDomain.GENERAL, "Live"),
            SourceAttribution("Firestore + Vector Index", SourceDomain.GENERAL, "Updated daily")
        )
    )

    override suspend fun askAssistant(question: String, history: List<ChatMessage>): ChatMessage {
        delay(500)
        val route = router.classify(question)
        return when (route) {
            QueryRoute.STRUCTURED -> structuredReply(question, route)
            QueryRoute.UNSTRUCTURED -> unstructuredReply(question, route)
            QueryRoute.MIXED -> mixedReply(question, route)
        }
    }

    private fun structuredReply(question: String, route: QueryRoute): ChatMessage {
        val lowered = question.lowercase(Locale.getDefault()).trim()
        val day = detectDay(lowered)
        val batch = detectBatch(lowered)
        val routines = structuredSource.routines()
        val buses = structuredSource.busSchedules()

        return when {
            lowered.contains("routine") || lowered.contains("schedule") || lowered.contains("batch") -> {
                val filtered = routines.filter { entry ->
                    (batch == null || entry.batch.lowercase(Locale.getDefault()).contains(batch)) &&
                        (day == null || entry.day.equals(day, ignoreCase = true))
                }
                if (filtered.isEmpty()) {
                    assistantMessage(
                        text = "I could not find a matching routine. Try: \"99 batch Friday class schedule\".",
                        route = route,
                        sources = listOf(
                            SourceAttribution("Routine Database", SourceDomain.ROUTINE, "Updated every semester")
                        )
                    )
                } else {
                    assistantMessage(
                        text = filtered.joinToString(
                            prefix = "Class routine:\n",
                            separator = "\n"
                        ) { "- ${it.batch}, ${it.day}, ${it.time}: ${it.courseCode} ${it.courseTitle} (${it.room})" },
                        route = route,
                        sources = listOf(
                            SourceAttribution("Routine Database", SourceDomain.ROUTINE, "Updated every semester")
                        )
                    )
                }
            }

            lowered.contains("bus") -> {
                val filtered = buses.filter { bus -> day == null || bus.day.equals(day, ignoreCase = true) }
                assistantMessage(
                    text = filtered.joinToString(
                        prefix = "Bus schedule${if (day == null) "" else " for $day"}:\n",
                        separator = "\n"
                    ) { "- ${it.departure}, ${it.route}, pickup: ${it.pickupPoint}" },
                    route = route,
                    sources = listOf(
                        SourceAttribution("Transport Operations", SourceDomain.BUS, "Updated weekly")
                    )
                )
            }

            lowered.contains("admission") || lowered.contains("department") -> {
                assistantMessage(
                    text = structuredSource.departments().joinToString(
                        prefix = "Department admission contacts:\n",
                        separator = "\n"
                    ) { "- ${it.name}: ${it.admissionEmail} | ${it.hotline}" },
                    route = route,
                    sources = listOf(
                        SourceAttribution("Admissions Directory", SourceDomain.ADMISSION, "Updated weekly")
                    )
                )
            }

            lowered.contains("teacher") || lowered.contains("staff") -> {
                assistantMessage(
                    text = structuredSource.staffMembers().joinToString(
                        prefix = "Teacher and staff highlights:\n",
                        separator = "\n"
                    ) { "- ${it.name}, ${it.designation}, ${it.department} | ${it.email}" },
                    route = route,
                    sources = listOf(
                        SourceAttribution("Faculty and Staff Directory", SourceDomain.STAFF, "Updated weekly")
                    )
                )
            }

            lowered.contains("competition") -> {
                assistantMessage(
                    text = structuredSource.competitions().joinToString(
                        prefix = "Previous competitions:\n",
                        separator = "\n"
                    ) { "- ${it.year}: ${it.title} (${it.highlight})" },
                    route = route,
                    sources = listOf(
                        SourceAttribution("Competition Archive", SourceDomain.COMPETITION, "Updated monthly")
                    )
                )
            }

            else -> {
                assistantMessage(
                    text = structuredSource.studentStats().joinToString(
                        prefix = "Student and result stats:\n",
                        separator = "\n"
                    ) { "- ${it.label}: ${it.value}" },
                    route = route,
                    sources = listOf(
                        SourceAttribution("Analytics Dashboard", SourceDomain.STATS, "Updated daily")
                    )
                )
            }
        }
    }

    private fun unstructuredReply(question: String, route: QueryRoute): ChatMessage {
        val lowered = question.lowercase(Locale.getDefault())
        return when {
            lowered.contains("club") || lowered.contains("facebook") || lowered.contains("robotics") -> {
                assistantMessage(
                    text = unstructuredSource.clubActivities().joinToString(
                        prefix = "Latest club activities:\n",
                        separator = "\n"
                    ) { "- ${it.date}: ${it.clubName} - ${it.title}" },
                    route = route,
                    sources = listOf(
                        SourceAttribution("Qdrant Club Posts Index", SourceDomain.CLUB, "Last sync: 4h ago")
                    )
                )
            }

            else -> {
                assistantMessage(
                    text = unstructuredSource.notices().joinToString(
                        prefix = "Recent notices:\n",
                        separator = "\n"
                    ) { "- ${it.date}: ${it.title} (${it.summary})" },
                    route = route,
                    sources = listOf(
                        SourceAttribution("Qdrant Notice Index", SourceDomain.NOTICE, "Last sync: today")
                    )
                )
            }
        }
    }

    private fun mixedReply(question: String, route: QueryRoute): ChatMessage {
        val structured = structuredReply(question, route)
        val unstructured = unstructuredReply(question, route)
        return assistantMessage(
            text = buildString {
                appendLine("Here is the combined answer from structured and unstructured sources:")
                appendLine()
                appendLine(structured.text)
                appendLine()
                append(unstructured.text)
            },
            route = route,
            sources = structured.sources + unstructured.sources
        )
    }

    private suspend fun buildSnapshot(): ManagementSnapshot {
        val fallbackPerformance = listOf(
            SubjectPerformance("Machine Learning", 84, +6),
            SubjectPerformance("Data Structures", 78, +2),
            SubjectPerformance("Algorithms", 72, -1),
            SubjectPerformance("Database Systems", 66, -4),
            SubjectPerformance("Computer Networks", 61, -5)
        )
        val fallbackInsights = listOf(
            LearningInsight(
                topic = "Database Query Optimization",
                riskLevel = "High",
                note = "Frequent mistakes in JOIN and GROUP BY questions."
            ),
            LearningInsight(
                topic = "Network Layering Concepts",
                riskLevel = "Medium",
                note = "Students confuse OSI and TCP/IP mapping in quizzes."
            ),
            LearningInsight(
                topic = "Algorithm Time Complexity",
                riskLevel = "Low",
                note = "Improving trend but still weak on recurrence relations."
            )
        )
        val fallbackBatchCgpa = listOf(
            BatchCgpaStat("98", 3.58, 220),
            BatchCgpaStat("99", 3.44, 245),
            BatchCgpaStat("100", 3.12, 260)
        )
        val fallbackNotifications = listOf(
            RecentNotification("Midterm Exam Seat Plan Published", "Students", "2026-02-20"),
            RecentNotification("Faculty Meeting on OBE Review", "Teachers", "2026-02-19"),
            RecentNotification("Lab Maintenance Notice", "All", "2026-02-18")
        )

        val livePerformance = firestoreQueryService.subjectPerformance().mapNotNull { row ->
            val subject = row["subject"].orEmpty()
            if (subject.isBlank()) return@mapNotNull null
            SubjectPerformance(
                subject = subject,
                score = row["score"]?.toIntOrNull() ?: 0,
                trendDelta = row["trendDelta"]?.toIntOrNull() ?: 0
            )
        }

        val liveBatchCgpa = firestoreQueryService.batchCgpaStats().mapNotNull { row ->
            val batch = row["batch"].orEmpty()
            if (batch.isBlank()) return@mapNotNull null
            BatchCgpaStat(
                batch = batch,
                avgCgpa = row["avgCgpa"]?.toDoubleOrNull() ?: 0.0,
                students = row["students"]?.toIntOrNull() ?: 0
            )
        }.sortedByDescending { it.avgCgpa }

        val liveNotifications = firestoreQueryService.recentNotifications().mapNotNull { row ->
            val title = row["title"].orEmpty()
            if (title.isBlank()) return@mapNotNull null
            RecentNotification(
                title = title,
                audience = row["audience"].orEmpty().ifBlank { "All" },
                date = row["date"].orEmpty()
            )
        }

        val liveInsights = firestoreQueryService.learningInsights().mapNotNull { row ->
            val topic = row["topic"].orEmpty()
            if (topic.isBlank()) return@mapNotNull null
            LearningInsight(
                topic = topic,
                riskLevel = row["riskLevel"].orEmpty().ifBlank { "Medium" },
                note = row["note"].orEmpty()
            )
        }

        return ManagementSnapshot(
            departments = structuredSource.departments(),
            routineEntries = structuredSource.routines(),
            busSchedules = structuredSource.busSchedules(),
            notices = unstructuredSource.notices(),
            competitions = structuredSource.competitions(),
            studentStats = structuredSource.studentStats(),
            subjectPerformance = if (livePerformance.isEmpty()) fallbackPerformance else livePerformance,
            learningInsights = if (liveInsights.isEmpty()) fallbackInsights else liveInsights,
            batchCgpaStats = if (liveBatchCgpa.isEmpty()) fallbackBatchCgpa else liveBatchCgpa,
            recentNotifications = if (liveNotifications.isEmpty()) fallbackNotifications else liveNotifications,
            staffMembers = structuredSource.staffMembers(),
            clubActivities = unstructuredSource.clubActivities(),
            actions = actionTemplates.map { template ->
                actionState[template.id] ?: template
            }
        )
    }

    private fun detectDay(query: String): String? {
        val days = listOf(
            "saturday",
            "sunday",
            "monday",
            "tuesday",
            "wednesday",
            "thursday",
            "friday"
        )
        return days.firstOrNull { query.contains(it) }?.replaceFirstChar { it.uppercase() }
    }

    private fun detectBatch(query: String): String? {
        val batchRegex = """(\d{2,3})\s*batch""".toRegex()
        return batchRegex.find(query)?.groupValues?.getOrNull(1)
    }

    private fun assistantMessage(
        text: String,
        route: QueryRoute,
        sources: List<SourceAttribution>
    ): ChatMessage = ChatMessage(
        id = System.nanoTime(),
        role = ChatRole.ASSISTANT,
        text = text,
        timestamp = LocalTime.now().format(timeFormatter),
        route = route,
        sources = sources
    )

    private companion object {
        val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a")
    }
}
