package com.qubartech.campusly.core.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Provider
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreQueryService @Inject constructor(
    private val firestoreProvider: Provider<FirebaseFirestore>,
    private val functionsProvider: Provider<FirebaseFunctions>
) {
    suspend fun classRoutine(batch: String?, semester: String?, day: String, targetDept: String?): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        val rows = firestore.collection("class_routines")
            .whereEqualTo("day", day)
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "batch" to (doc.getString("batch") ?: ""),
                    "day" to (doc.getString("day") ?: ""),
                    "time" to (doc.getString("time") ?: ""),
                    "courseCode" to (doc.getString("courseCode") ?: ""),
                    "courseTitle" to (doc.getString("courseTitle") ?: ""),
                    "room" to (doc.getString("room") ?: ""),
                    "teacher" to (doc.getString("teacher") ?: ""),
                    "semester" to (doc.getString("semester") ?: ""),
                    "department" to (doc.getString("department") ?: "")
                )
            }
        return rows.filter { row ->
            val batchMatch = batch.isNullOrBlank() || matchesBatch(row["batch"].orEmpty(), batch)
            val semesterMatch = semester.isNullOrBlank() || matchesBatch(row["semester"].orEmpty(), semester)
            val departmentMatch = targetDept.isNullOrBlank() ||
                    row["department"].orEmpty().contains(targetDept, ignoreCase = true) ||
                    row["courseCode"].orEmpty().contains(targetDept, ignoreCase = true)
            batchMatch && semesterMatch && departmentMatch
        }
    }

    suspend fun examSchedule(day: String?, batch: String?, semester: String?, targetDept: String?): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        val query = if (day.isNullOrBlank()) {
            firestore.collection("exam_schedules")
        } else {
            firestore.collection("exam_schedules").whereEqualTo("day", day)
        }
        val rows = query
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "day" to (doc.getString("day") ?: ""),
                    "date" to (doc.getString("date") ?: ""),
                    "time" to (doc.getString("time") ?: ""),
                    "courseCode" to (doc.getString("courseCode") ?: ""),
                    "courseTitle" to (doc.getString("courseTitle") ?: ""),
                    "batch" to (doc.getString("batch") ?: ""),
                    "room" to (doc.getString("room") ?: ""),
                    "semester" to (doc.getString("semester") ?: ""),
                    "department" to (doc.getString("department") ?: "")
                )
            }
        return rows.filter { row ->
            val batchMatch = batch.isNullOrBlank() || matchesBatch(row["batch"].orEmpty(), batch)
            val semesterMatch = semester.isNullOrBlank() || matchesBatch(row["semester"].orEmpty(), semester)
            val departmentMatch = targetDept.isNullOrBlank() ||
                    row["department"].orEmpty().contains(targetDept, ignoreCase = true) ||
                    row["courseCode"].orEmpty().contains(targetDept, ignoreCase = true)
            batchMatch && semesterMatch && departmentMatch
        }
    }

    suspend fun busSchedule(day: String, timeHint: String? = null): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        // Try matching by day first
        var rows = firestore.collection("bus_schedules")
            .whereEqualTo("day", day)
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "day" to (doc.getString("day") ?: ""),
                    "date" to (doc.getString("date") ?: ""),
                    "departure" to (doc.getString("departure") ?: ""),
                    "route" to (doc.getString("route") ?: ""),
                    "pickupPoint" to (doc.getString("pickupPoint") ?: ""),
                    "destination" to (doc.getString("destination") ?: ""),
                    "direction" to (doc.getString("direction") ?: ""),
                    "time" to (doc.getString("time") ?: "")
                )
            }

        // If no day-match results, try matching by date
        if (rows.isEmpty()) {
            rows = firestore.collection("bus_schedules")
                .whereEqualTo("date", day)
                .get()
                .await()
                .documents
                .map { doc ->
                    mapOf(
                        "day" to (doc.getString("day") ?: ""),
                        "date" to (doc.getString("date") ?: ""),
                        "departure" to (doc.getString("departure") ?: ""),
                        "route" to (doc.getString("route") ?: ""),
                        "pickupPoint" to (doc.getString("pickupPoint") ?: ""),
                        "destination" to (doc.getString("destination") ?: ""),
                        "direction" to (doc.getString("direction") ?: ""),
                        "time" to (doc.getString("time") ?: "")
                    )
                }
        }

        val normalizedHint = normalizeTime(timeHint.orEmpty())
        if (normalizedHint.isBlank()) return rows
        return rows.filter { row -> normalizeTime(row["departure"].orEmpty()).contains(normalizedHint) }
    }

    suspend fun admissionInfo(department: String): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        return firestore.collection("admission_contacts")
            .whereEqualTo("department", department)
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "department" to (doc.getString("department") ?: ""),
                    "email" to (doc.getString("email") ?: ""),
                    "phone" to (doc.getString("phone") ?: ""),
                    "officeHour" to (doc.getString("officeHour") ?: "")
                )
            }
    }

    suspend fun facultyInfoByName(nameKeyword: String): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        return firestore.collection("faculty_profiles")
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                val name = doc.getString("name").orEmpty()
                if (!name.contains(nameKeyword, ignoreCase = true)) return@mapNotNull null
                mapOf(
                    "name" to name,
                    "designation" to (doc.getString("designation") ?: ""),
                    "department" to (doc.getString("department") ?: ""),
                    "email" to (doc.getString("email") ?: ""),
                    "phone" to (doc.getString("phone") ?: "")
                )
            }
    }

    suspend fun facultyInfoByDepartment(department: String): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        return firestore.collection("faculty_profiles")
            .whereEqualTo("department", department)
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "name" to (doc.getString("name") ?: ""),
                    "designation" to (doc.getString("designation") ?: ""),
                    "department" to (doc.getString("department") ?: ""),
                    "email" to (doc.getString("email") ?: ""),
                    "phone" to (doc.getString("phone") ?: "")
                )
            }
    }

    /**
     * Vector search via Cloud Function for directory members.
     * Calls searchDirectory callable which generates an embedding for the query
     * and runs Firestore findNearest on directory_members.
     */
    suspend fun searchDirectory(query: String, limit: Int = 10): List<Map<String, String>> {
        // 1. Try vector search via Cloud Function
        val vectorResults = runCatching {
            val functions = functionsProvider.get()
            val data = hashMapOf("query" to query, "limit" to limit)
            val result = functions
                .getHttpsCallable("searchDirectory")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            val resultData = result.data as? Map<String, Any> ?: return@runCatching emptyList()
            val results = resultData["results"] as? List<Map<String, Any>> ?: return@runCatching emptyList()

            results.map { item ->
                mapOf(
                    "name" to (item["name"]?.toString() ?: ""),
                    "designation" to (item["designation"]?.toString() ?: ""),
                    "department" to (item["department"]?.toString() ?: ""),
                    "email" to (item["email"]?.toString() ?: ""),
                    "phone" to (item["phone"]?.toString() ?: ""),
                    "type" to (item["type"]?.toString() ?: "")
                )
            }
        }.getOrElse { emptyList() }

        // 2. Keyword fallback to explicitly match names that vector search might miss
        val firestore = firestoreOrNull()
        val keywordResults = if (firestore != null) {
            val tokens = tokenize(query)
            runCatching {
                firestore.collection("directory_members")
                    .get()
                    .await()
                    .documents
                    .mapNotNull { doc ->
                        val name = doc.getString("name").orEmpty()
                        val department = doc.getString("department").orEmpty()
                        val designation = doc.getString("designation").orEmpty()
                        
                        val combinedText = "$name $department $designation"
                        val containsExact = name.contains(query, ignoreCase = true)
                        val matchesKey = matchesTokens(combinedText, tokens)
                        
                        // Proceed only if it contains the exact query string OR matches the tokens
                        if (!containsExact && !matchesKey) return@mapNotNull null
                        
                        mapOf(
                            "name" to name,
                            "designation" to designation,
                            "department" to department,
                            "email" to (doc.getString("email") ?: ""),
                            "phone" to (doc.getString("phone") ?: ""),
                            "type" to (doc.getString("type") ?: "")
                        )
                    }
            }.getOrElse { emptyList() }
        } else {
            emptyList()
        }

        // Combine, distinct by name/email to avoid duplicates, and limit
        return (vectorResults + keywordResults)
            .distinctBy { it["name"].orEmpty().ifBlank { it["email"] } }
            .take(limit)
    }

    /**
     * Vector search via Cloud Function.
     * Calls searchKnowledge callable which generates an embedding for the query
     * and runs Firestore findNearest on knowledge_chunks.
     */
    suspend fun searchKnowledge(query: String, limit: Int = 5): List<Map<String, String>> {
        return runCatching {
            val functions = functionsProvider.get()
            val data = hashMapOf("query" to query, "limit" to limit)
            val result = functions
                .getHttpsCallable("searchKnowledge")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            val resultData = result.data as? Map<String, Any> ?: return@runCatching emptyList()
            val results = resultData["results"] as? List<Map<String, Any>> ?: return@runCatching emptyList()

            results.map { item ->
                mapOf(
                    "text" to (item["text"]?.toString() ?: ""),
                    "category" to (item["category"]?.toString() ?: ""),
                    "sourceTitle" to (item["sourceTitle"]?.toString() ?: "Knowledge Base"),
                    "freshness" to (item["freshness"]?.toString() ?: "recent"),
                    "domain" to categoryToDomain(item["category"]?.toString() ?: "")
                )
            }
        }.getOrElse {
            // Fallback to keyword search if vector search fails
            unstructuredChunksKeyword(query)
        }
    }

    /**
     * Unified unstructured search — vector-first, keyword fallback.
     */
    suspend fun unstructuredChunks(query: String): List<Map<String, String>> {
        // Try vector search first, fallback to keyword matching
        val vectorResults = runCatching { searchKnowledge(query) }.getOrNull()
        if (!vectorResults.isNullOrEmpty()) return vectorResults

        return unstructuredChunksKeyword(query)
    }

    private suspend fun unstructuredChunksKeyword(query: String): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        val tokens = tokenize(query)

        val notices = firestore.collection("recent_notifications")
            .limit(40)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                val title = doc.getString("title").orEmpty()
                val audience = doc.getString("audience").orEmpty()
                val date = doc.getString("date").orEmpty()
                val source = doc.getString("source").orEmpty()
                val summary = buildString {
                    append(title)
                    if (audience.isNotBlank()) append(" | Audience: $audience")
                    if (date.isNotBlank()) append(" | Date: $date")
                }
                if (!matchesTokens(summary, tokens)) return@mapNotNull null
                mapOf(
                    "text" to summary,
                    "sourceTitle" to (if (source.isBlank()) "Recent Notice" else source),
                    "freshness" to if (date.isBlank()) "recent" else date,
                    "domain" to "NOTICE"
                )
            }

        val clubRows = firestore.collection("club_activities")
            .limit(40)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                val title = doc.getString("title").orEmpty()
                val summary = doc.getString("summary").orEmpty()
                val entityType = doc.getString("entityType").orEmpty()
                val date = doc.getString("date").orEmpty()
                val combinedText = "$title $summary"
                if (!matchesTokens(combinedText, tokens)) return@mapNotNull null
                mapOf(
                    "text" to "${title.ifBlank { "Club update" }}${if (summary.isBlank()) "" else " | $summary"}",
                    "sourceTitle" to "Club Activity (${entityType.ifBlank { "facebook" }})",
                    "freshness" to if (date.isBlank()) "recent" else date,
                    "domain" to "CLUB"
                )
            }

        val knowledgeRows = firestore.collection("knowledge_chunks")
            .limit(30)
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                val text = doc.getString("text").orEmpty()
                if (!matchesTokens(text, tokens)) return@mapNotNull null
                mapOf(
                    "text" to text,
                    "sourceTitle" to (doc.getString("sourceTitle") ?: "Knowledge Base"),
                    "freshness" to (doc.getString("freshness") ?: "recent"),
                    "domain" to "NOTICE"
                )
            }

        return (notices + clubRows + knowledgeRows)
            .distinctBy { "${it["sourceTitle"]}:${it["text"]}" }
            .take(6)
    }

    suspend fun subjectPerformance(): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        return firestore.collection("subject_performance")
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "subject" to (doc.getString("subject") ?: ""),
                    "score" to (doc.getLong("score")?.toString() ?: "0"),
                    "trendDelta" to (doc.getLong("trendDelta")?.toString() ?: "0")
                )
            }
    }

    suspend fun batchCgpaStats(): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        return firestore.collection("batch_cgpa_stats")
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "batch" to (doc.getString("batch") ?: ""),
                    "avgCgpa" to (doc.getDouble("avgCgpa")?.toString() ?: "0"),
                    "students" to (doc.getLong("students")?.toString() ?: "0")
                )
            }
    }

    suspend fun recentNotifications(limit: Long = 8): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        return firestore.collection("recent_notifications")
            .orderBy("date", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "title" to (doc.getString("title") ?: ""),
                    "audience" to (doc.getString("audience") ?: "All"),
                    "date" to (doc.getString("date") ?: "")
                )
            }
    }

    suspend fun personalDeadlines(
        userId: String,
        role: String,
        limit: Long = 8
    ): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        val rows = firestore.collection("deadlines")
            .limit(60)
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "id" to doc.id,
                    "title" to (doc.getString("title") ?: ""),
                    "category" to (doc.getString("category") ?: "General"),
                    "date" to (doc.getString("date") ?: ""),
                    "status" to (doc.getString("status") ?: "open"),
                    "audience" to (doc.getString("audience") ?: "All"),
                    "userId" to (doc.getString("userId") ?: "")
                )
            }

        val roleKey = role.lowercase()
        return rows
            .filter { row ->
                val audience = row["audience"].orEmpty().lowercase()
                val owner = row["userId"].orEmpty()
                owner.isBlank() || owner == userId ||
                    audience == "all" || audience == roleKey
            }
            .sortedBy { it["date"].orEmpty() }
            .take(limit.toInt())
    }

    suspend fun learningInsights(limit: Long = 10): List<Map<String, String>> {
        val firestore = firestoreOrNull() ?: return emptyList()
        return firestore.collection("learning_insights")
            .limit(limit)
            .get()
            .await()
            .documents
            .map { doc ->
                mapOf(
                    "topic" to (doc.getString("topic") ?: ""),
                    "riskLevel" to (doc.getString("riskLevel") ?: ""),
                    "note" to (doc.getString("note") ?: "")
                )
            }
    }

    private fun firestoreOrNull(): FirebaseFirestore? = runCatching {
        firestoreProvider.get()
    }.getOrNull()

    private fun matchesBatch(storedBatch: String, requestedBatch: String): Boolean {
        if (requestedBatch.isBlank()) return true
        val requestedDigits = requestedBatch.filter { it.isDigit() }
        val storedDigits = storedBatch.filter { it.isDigit() }
        if (requestedDigits.isNotBlank() && storedDigits.isNotBlank()) {
            return requestedDigits == storedDigits
        }
        return storedBatch.contains(requestedBatch, ignoreCase = true)
    }

    private fun normalizeTime(value: String): String {
        return value
            .lowercase()
            .replace(" ", "")
            .replace(".", "")
            .replace("am", "am")
            .replace("pm", "pm")
    }

    private fun tokenize(query: String): List<String> {
        return query
            .split(" ", ",", ".", "?", "!", ":", ";")
            .map { it.trim().lowercase() }
            .filter { it.length > 2 }
            .take(10)
    }

    private fun matchesTokens(text: String, tokens: List<String>): Boolean {
        if (tokens.isEmpty()) return true
        return tokens.any { token -> text.contains(token, ignoreCase = true) }
    }

    private fun categoryToDomain(category: String): String = when (category.lowercase()) {
        "bus_schedule" -> "BUS"
        "class_routine" -> "ROUTINE"
        "academic_calendar" -> "GENERAL"
        "course_info" -> "ROUTINE"
        "mark_distribution" -> "GENERAL"
        "contact_info" -> "GENERAL"
        else -> "GENERAL"
    }
}
