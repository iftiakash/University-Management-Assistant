package com.qubartech.campusly.core.model

enum class ChatRole {
    USER,
    ASSISTANT
}

enum class UserRole {
    STUDENT,
    TEACHER,
    ADMIN
}

data class SessionUser(
    val uid: String,
    val email: String,
    val role: UserRole
)

enum class QueryRoute {
    STRUCTURED,
    UNSTRUCTURED,
    MIXED
}

enum class SourceDomain {
    ROUTINE,
    EXAM,
    BUS,
    NOTICE,
    CLUB,
    ADMISSION,
    STAFF,
    COMPETITION,
    STATS,
    GENERAL
}

data class SourceAttribution(
    val title: String,
    val domain: SourceDomain,
    val freshness: String
)

data class FacultySearchMatch(
    val name: String,
    val slugName: String,
    val designation: String,
    val department: String,
    val phone: String,
    val email: String,
    val profilePhotoUrl: String = ""
)

data class ChatMessage(
    val id: Long,
    val role: ChatRole,
    val text: String,
    val timestamp: String,
    val route: QueryRoute? = null,
    val sources: List<SourceAttribution> = emptyList(),
    val facultyMatches: List<FacultySearchMatch> = emptyList(),
    val noticeResult: NoticeSearchResult? = null
)

data class DepartmentInfo(
    val name: String,
    val admissionEmail: String,
    val hotline: String,
    val officeHours: String
)

data class RoutineEntry(
    val batch: String,
    val day: String,
    val time: String,
    val courseCode: String,
    val courseTitle: String,
    val room: String
)

data class BusSchedule(
    val route: String,
    val day: String,
    val departure: String,
    val pickupPoint: String,
    val destination: String
)

data class Notice(
    val title: String,
    val date: String,
    val summary: String
)

data class Competition(
    val title: String,
    val year: Int,
    val organizer: String,
    val highlight: String
)

data class StudentStat(
    val label: String,
    val value: String
)

data class StaffMember(
    val id: String,
    val name: String,
    val designation: String,
    val department: String,
    val phone: String,
    val room: String,
    val email: String
)

data class FacultyProfile(
    val id: String,
    val name: String,
    val designation: String,
    val department: String,
    val email: String,
    val phone: String,
    val officeRoom: String,
    val profileUrl: String,
    val biography: String,
    val personalInformation: Map<String, String>,
    val education: List<String>,
    val researchInterests: List<String>,
    val publications: List<String>,
    val profilePhotoUrl: String = ""
)

data class ClubActivity(
    val clubName: String,
    val date: String,
    val title: String,
    val summary: String
)

data class SubjectPerformance(
    val subject: String,
    val score: Int,
    val trendDelta: Int
)

data class LearningInsight(
    val topic: String,
    val riskLevel: String,
    val note: String
)

data class BatchCgpaStat(
    val batch: String,
    val avgCgpa: Double,
    val students: Int
)

data class RecentNotification(
    val title: String,
    val audience: String,
    val date: String
)

data class PersonalDeadline(
    val id: String,
    val title: String,
    val category: String,
    val date: String,
    val status: String
)

data class ManagementAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val lastRunLabel: String,
    val status: SyncStatus = SyncStatus.IDLE
)

enum class SyncStatus {
    IDLE,
    RUNNING,
    SUCCESS
}

data class ManagementSnapshot(
    val departments: List<DepartmentInfo>,
    val routineEntries: List<RoutineEntry>,
    val busSchedules: List<BusSchedule>,
    val notices: List<Notice>,
    val competitions: List<Competition>,
    val studentStats: List<StudentStat>,
    val subjectPerformance: List<SubjectPerformance>,
    val learningInsights: List<LearningInsight>,
    val batchCgpaStats: List<BatchCgpaStat>,
    val recentNotifications: List<RecentNotification>,
    val staffMembers: List<StaffMember>,
    val clubActivities: List<ClubActivity>,
    val actions: List<ManagementAction>
)
