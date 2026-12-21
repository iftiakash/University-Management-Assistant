package com.qubartech.campusly.feature.assistant.data

import com.qubartech.campusly.feature.faculty.data.DiuFacultyApiService

import com.qubartech.campusly.core.data.FirestoreQueryService

import com.qubartech.campusly.feature.assistant.domain.QueryDetector
import com.qubartech.campusly.feature.assistant.domain.QueryDetection

import com.qubartech.campusly.feature.assistant.domain.AssistantChatRepository
import com.qubartech.campusly.feature.assistant.domain.PendingStructuredContext
import com.qubartech.campusly.feature.assistant.domain.StructuredIntent
import com.qubartech.campusly.feature.assistant.domain.AssistantHandleResult

import com.qubartech.campusly.feature.notices.domain.NoticeRepository
import com.qubartech.campusly.core.model.ChatMessage
import com.qubartech.campusly.core.model.ChatRole
import com.qubartech.campusly.core.model.FacultySearchMatch
import com.qubartech.campusly.core.model.NoticeSearchResult
import com.qubartech.campusly.core.model.QueryRoute
import com.qubartech.campusly.core.model.SourceAttribution
import com.qubartech.campusly.core.model.SourceDomain
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreOpenAiAssistantRepository @Inject constructor(
    private val detector: QueryDetector,
    private val firestoreQueryService: FirestoreQueryService,
    private val diuFacultyApiService: DiuFacultyApiService,
    private val noticeRepository: NoticeRepository
) : AssistantChatRepository {

    override fun quickPrompts(): List<String> = listOf(
        "99 batch Friday class schedule",
        "When does the semester start?",
        "Exam bus schedule May 2025",
        "What is the mark distribution?",
        "Latest exam notices",
        "Find teacher Hasanath phone number"
    )

    override fun welcomeMessage(): ChatMessage = ChatMessage(
        id = System.nanoTime(),
        role = ChatRole.ASSISTANT,
        text = "Hi! I can find class routines, exam schedules, bus times, faculty contacts, and search official DIU notices. Ask me anything!",
        timestamp = LocalTime.now().format(timeFormatter),
        route = QueryRoute.MIXED,
        sources = listOf(SourceAttribution("OpenAI + Firestore + Notice Search", SourceDomain.GENERAL, "Live"))
    )

    override suspend fun handleUserMessage(
        userMessage: String,
        history: List<ChatMessage>,
        pendingContext: PendingStructuredContext?
    ): AssistantHandleResult {
        delay(200)

        // Use the query detector (OpenAI or local fallback)
        val detection = runCatching {
            detector.detect(userMessage, history, pendingContext)
        }.getOrElse {
            localNoticeCheck(userMessage, pendingContext)
        }

        val mergedContext = PendingStructuredContext(
            intent = detection.intent,
            collectedFields = detection.filters
        )

        // Clarification needed
        if (detection.missingFields.isNotEmpty() && detection.intent != StructuredIntent.NOTICE) {
            return AssistantHandleResult(
                message = assistantMessage(
                    text = detection.clarificationQuestion.ifBlank {
                        "To help you, I need: ${detection.missingFields.joinToString(", ")}."
                    },
                    route = detection.route,
                    sources = listOf(SourceAttribution("Campus Assistant", SourceDomain.GENERAL, "Live"))
                ),
                pendingContext = mergedContext
            )
        }

        return runCatching {
            when {
                detection.intent == StructuredIntent.NOTICE -> {
                    AssistantHandleResult(message = handleNotice(detection.rewrittenQuery, history), pendingContext = null)
                }
                detection.route == QueryRoute.STRUCTURED -> {
                    AssistantHandleResult(
                        message = handleStructured(detection, userMessage, history),
                        pendingContext = null
                    )
                }
                detection.route == QueryRoute.UNSTRUCTURED -> {
                    AssistantHandleResult(
                        message = handleUnstructured(detection.rewrittenQuery),
                        pendingContext = null
                    )
                }
                else -> { // MIXED
                    val structured = handleStructured(detection, userMessage, history)
                    val unstructured = handleUnstructured(detection.rewrittenQuery)
                    AssistantHandleResult(
                        message = assistantMessage(
                            text = "${structured.text}\n\n${unstructured.text}",
                            route = QueryRoute.MIXED,
                            sources = structured.sources + unstructured.sources
                        ),
                        pendingContext = null
                    )
                }
            }
        }.getOrElse { e ->
            AssistantHandleResult(
                message = assistantMessage(
                    text = "I couldn't fetch data right now. Please try again.",
                    route = detection.route,
                    sources = listOf(SourceAttribution("Firestore", SourceDomain.GENERAL, "Unavailable"))
                ),
                pendingContext = mergedContext.takeIf { detection.missingFields.isNotEmpty() }
            )
        }
    }

    /** Quick local check so notice queries never fall through to unstructured-only path */
    private fun localNoticeCheck(
        userMessage: String,
        pendingContext: PendingStructuredContext?
    ): QueryDetection {
        val text = userMessage.lowercase()
        val isNotice = text.contains("notice") || text.contains("announcement") ||
            text.contains("circular") || text.contains("news") || text.contains("update")
        return if (isNotice) {
            QueryDetection(
                route = QueryRoute.UNSTRUCTURED,
                intent = StructuredIntent.NOTICE,
                filters = emptyMap(),
                missingFields = emptyList(),
                clarificationQuestion = "",
                rewrittenQuery = userMessage
            )
        } else {
            QueryDetection(
                route = QueryRoute.UNSTRUCTURED,
                intent = StructuredIntent.GENERAL,
                filters = emptyMap(),
                missingFields = emptyList(),
                clarificationQuestion = "",
                rewrittenQuery = userMessage
            )
        }
    }

    private suspend fun handleStructured(detection: QueryDetection, userMessage: String, history: List<ChatMessage>): ChatMessage {
        return when (detection.intent) {
            StructuredIntent.ROUTINE -> {
                val batch = detection.filters["batch"]
                val semester = detection.filters["semester"]
                val dept = detection.filters["department"]
                
                // Default to Today if no day is provided
                val requestedDay = detection.filters["day"]
                val day = if (requestedDay.isNullOrBlank()) {
                    LocalDate.now().dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                } else {
                    requestedDay
                }

                val rows = firestoreQueryService.classRoutine(batch, semester, day, targetDept = dept)
                if (rows.isEmpty()) {
                    val filterDesc = listOfNotNull(
                        batch?.let { "batch $it" },
                        semester?.let { "semester $it" },
                        dept?.let { "department $it" }
                    ).joinToString(", ")
                    assistantMessage(
                        text = "No routine found for $filterDesc on $day.",
                        route = QueryRoute.STRUCTURED,
                        sources = listOf(SourceAttribution("class_routines", SourceDomain.ROUTINE, "Firestore"))
                    )
                } else {
                    val filterDesc = listOfNotNull(
                        batch?.let { "batch $it" },
                        semester?.let { "semester $it" },
                        dept?.let { "$it department" }
                    ).joinToString(", ")
                    assistantMessage(
                        text = rows.joinToString(prefix = "Routine for $filterDesc, $day:\n", separator = "\n") {
                            "- ${it["time"]}: ${it["courseCode"]} ${it["courseTitle"]} (${it["room"]})"
                        },
                        route = QueryRoute.STRUCTURED,
                        sources = listOf(SourceAttribution("class_routines", SourceDomain.ROUTINE, "Firestore"))
                    )
                }
            }

            StructuredIntent.EXAM -> {
                val batch = detection.filters["batch"]
                val semester = detection.filters["semester"]
                val dept = detection.filters["department"]
                val day = detection.filters["day"]
                val rows = firestoreQueryService.examSchedule(day, batch, semester, targetDept = dept)
                if (rows.isEmpty()) {
                    val filterDesc = listOfNotNull(
                        batch?.let { "batch $it" },
                        semester?.let { "semester $it" },
                        dept?.let { "department $it" },
                        day?.let { "on $it" }
                    ).joinToString(", ")
                    assistantMessage(
                        text = "No exam schedule found for $filterDesc.",
                        route = QueryRoute.STRUCTURED,
                        sources = listOf(SourceAttribution("exam_schedules", SourceDomain.EXAM, "Firestore"))
                    )
                } else {
                    val filterDesc = listOfNotNull(
                        batch?.let { "batch $it" },
                        semester?.let { "semester $it" },
                        dept?.let { "$it department" }
                    ).joinToString(", ")
                    assistantMessage(
                        text = rows.joinToString(prefix = "Exam Schedule for $filterDesc:\n", separator = "\n") {
                            val date = it["date"].orEmpty()
                            val datePart = if (date.isBlank()) "" else "$date | "
                            "- ${datePart}${it["time"]}: ${it["courseCode"]} ${it["courseTitle"]} (${it["room"]})"
                        },
                        route = QueryRoute.STRUCTURED,
                        sources = listOf(SourceAttribution("exam_schedules", SourceDomain.EXAM, "Firestore"))
                    )
                }
            }

            StructuredIntent.BUS -> {
                val day = detection.filters["day"].orEmpty()
                val time = detection.filters["time"]
                val rows = firestoreQueryService.busSchedule(day, timeHint = time)
                assistantMessage(
                    text = if (rows.isEmpty()) {
                        if (time.isNullOrBlank()) {
                            "No bus schedule found for $day."
                        } else {
                            "No bus schedule found for $day around $time."
                        }
                    } else {
                        rows.joinToString(
                            prefix = "Bus schedule for $day${time?.let { " around $it" } ?: ""}:\n",
                            separator = "\n"
                        ) {
                            "- ${it["departure"]}: ${it["route"]} (Pickup: ${it["pickupPoint"]}, Destination: ${it["destination"]})"
                        }
                    },
                    route = QueryRoute.STRUCTURED,
                    sources = listOf(SourceAttribution("bus_schedules", SourceDomain.BUS, "Firestore"))
                )
            }

            StructuredIntent.ADMISSION -> {
                val department = detection.filters["department"].orEmpty()
                val rows = firestoreQueryService.admissionInfo(department)
                assistantMessage(
                    text = if (rows.isEmpty()) {
                        "No admission contact found for department $department."
                    } else {
                        rows.joinToString(prefix = "Admission contacts for $department:\n", separator = "\n") {
                            "- ${it["email"]} | ${it["phone"]} | Office hour: ${it["officeHour"]}"
                        }
                    },
                    route = QueryRoute.STRUCTURED,
                    sources = listOf(SourceAttribution("admission_contacts", SourceDomain.ADMISSION, "Firestore"))
                )
            }

            StructuredIntent.FACULTY -> {
                val facultyName = detection.filters["facultyName"]
                val searchQuery = facultyName ?: detection.rewrittenQuery
                // Fetch a slightly larger pool to ensure vector noise doesn't push the exact keyword match out of bounds
                val rows = firestoreQueryService.searchDirectory(searchQuery, limit = 8)

                // If partially/perfectly match name, take only the most relevant result
                val filteredRows = if (facultyName != null && rows.isNotEmpty()) {
                    val perfectMatch = rows.find { it["name"]?.contains(facultyName, ignoreCase = true) == true }
                    if (perfectMatch != null) listOf(perfectMatch) else rows.take(3)
                } else {
                    rows.take(3)
                }

                val facultyMatches = filteredRows.map { item ->
                    FacultySearchMatch(
                        name = item["name"].orEmpty(),
                        slugName = resolveSlugName(item),
                        designation = item["designation"].orEmpty(),
                        department = item["department"].orEmpty(),
                        phone = item["phone"].orEmpty(),
                        email = item["email"].orEmpty(),
                        profilePhotoUrl = item["profilePhotoUrl"].orEmpty()
                    )
                }

                // If no perfect match found but user query contains a name, check results for contains
                val finalMatches = if (facultyMatches.isEmpty() && !searchQuery.isNullOrBlank()) {
                    // Pre-filtered by take(3) and potentially perfectMatch already
                    facultyMatches 
                } else facultyMatches

                assistantMessage(
                    text = if (filteredRows.isEmpty()) {
                        "I could not find a match in the directory."
                    } else {
                        if (filteredRows.size == 1) {
                            "Found a matching directory profile:"
                        } else {
                            "Top ${filteredRows.size} directory matches:"
                        }
                    },
                    route = QueryRoute.STRUCTURED,
                    sources = listOf(SourceAttribution("directory_members", SourceDomain.STAFF, "Firestore")),
                    facultyMatches = finalMatches
                )
            }

            StructuredIntent.GENERAL -> {
                // Use vector search for general campus questions
                val knowledgeResults = firestoreQueryService.searchKnowledge(userMessage)
                if (knowledgeResults.isNotEmpty()) {
                    assistantMessage(
                        text = knowledgeResults.joinToString("\n\n") { it["text"].orEmpty() },
                        route = QueryRoute.UNSTRUCTURED,
                        sources = knowledgeResults.map { chunk ->
                            val domain = runCatching {
                                SourceDomain.valueOf(chunk["domain"].orEmpty().ifBlank { "GENERAL" })
                            }.getOrElse { SourceDomain.GENERAL }
                            SourceAttribution(
                                title = chunk["sourceTitle"] ?: "Knowledge Base",
                                domain = domain,
                                freshness = chunk["freshness"] ?: "recent"
                            )
                        }.distinctBy { it.title to it.domain }
                    )
                } else {
                    assistantMessage(
                        text = "I couldn't find specific information about that. Try asking about class routines, bus schedules, exam dates, or faculty contacts.",
                        route = QueryRoute.UNSTRUCTURED,
                        sources = listOf(SourceAttribution("Campus Assistant", SourceDomain.GENERAL, "Live"))
                    )
                }
            }

            StructuredIntent.NOTICE -> handleNotice(detection.rewrittenQuery, history)
        }
    }

    private suspend fun handleNotice(userMessage: String, history: List<ChatMessage>): ChatMessage {
        val result = noticeRepository.searchNotice(userMessage, history)
        return result.fold(
            onSuccess = { notice ->
                val answerText = buildString {
                    appendLine(notice.answer)
                }
                assistantMessage(
                    text = answerText.trim(),
                    route = QueryRoute.UNSTRUCTURED,
                    sources = listOf(
                        SourceAttribution(
                            title = notice.title.take(40).let { if (notice.title.length > 40) "$it…" else it },
                            domain = SourceDomain.NOTICE,
                            freshness = "90% match"
                        )
                    ),
                    noticeResult = notice
                )
            },
            onFailure = { e ->
                assistantMessage(
                    text = "I couldn't search notices right now. ${e.message?.take(60) ?: "Please try again later."}",
                    route = QueryRoute.UNSTRUCTURED,
                    sources = listOf(SourceAttribution("Notice Search", SourceDomain.NOTICE, "Error"))
                )
            }
        )
    }

    private suspend fun handleUnstructured(userMessage: String): ChatMessage {
        // Try vector search first for knowledge base hits
        val knowledgeResults = runCatching { firestoreQueryService.searchKnowledge(userMessage) }.getOrNull()
        if (!knowledgeResults.isNullOrEmpty()) {
            val sources = knowledgeResults.map { chunk ->
                val domain = runCatching {
                    SourceDomain.valueOf(chunk["domain"].orEmpty().ifBlank { "GENERAL" })
                }.getOrElse { SourceDomain.GENERAL }
                SourceAttribution(
                    title = chunk["sourceTitle"] ?: "Knowledge Base",
                    domain = domain,
                    freshness = chunk["freshness"] ?: "recent"
                )
            }.distinctBy { it.title to it.domain }

            return assistantMessage(
                text = knowledgeResults.joinToString("\n\n") { it["text"].orEmpty() },
                route = QueryRoute.UNSTRUCTURED,
                sources = sources
            )
        }

        // Fallback: keyword-based search on notices/clubs
        val chunks = firestoreQueryService.unstructuredChunks(userMessage)
        val sources = chunks.mapNotNull { row ->
            val domain = runCatching {
                SourceDomain.valueOf(row["domain"].orEmpty().ifBlank { "GENERAL" })
            }.getOrElse { SourceDomain.GENERAL }
            val sourceTitle = row["sourceTitle"].orEmpty()
            if (sourceTitle.isBlank()) return@mapNotNull null
            SourceAttribution(
                title = sourceTitle,
                domain = domain,
                freshness = row["freshness"].orEmpty().ifBlank { "recent" }
            )
        }.distinctBy { it.title to it.domain }

        return assistantMessage(
            text = if (chunks.isEmpty()) {
                "I couldn't find matching information. Try asking about class routines, bus schedules, exam dates, or faculty contacts."
            } else {
                buildString {
                    appendLine("Here are relevant updates:")
                    chunks.forEach { row ->
                        appendLine("- ${row["sourceTitle"]}: ${row["text"]}")
                    }
                }.trim()
            },
            route = QueryRoute.UNSTRUCTURED,
            sources = sources.ifEmpty {
                listOf(SourceAttribution("Campus Feeds", SourceDomain.GENERAL, "Firestore"))
            }
        )
    }

    private fun assistantMessage(
        text: String,
        route: QueryRoute,
        sources: List<SourceAttribution>,
        facultyMatches: List<FacultySearchMatch> = emptyList(),
        noticeResult: NoticeSearchResult? = null
    ): ChatMessage = ChatMessage(
        id = System.nanoTime(),
        role = ChatRole.ASSISTANT,
        text = text,
        timestamp = LocalTime.now().format(timeFormatter),
        route = route,
        sources = sources,
        facultyMatches = facultyMatches,
        noticeResult = noticeResult
    )

    private fun resolveSlugName(item: Map<String, String>): String {
        val directSlug = item["slugName"].orEmpty().trim().trim('/')
        if (directSlug.isNotBlank()) return directSlug

        val profileUrl = item["profileUrl"].orEmpty()
        val fromUrl = profileUrl
            .substringAfter("https://profile.diu.ac/", missingDelimiterValue = "")
            .substringBefore("#")
            .trim()
            .trim('/')
        if (fromUrl.isNotBlank()) return fromUrl

        return slugify(item["name"].orEmpty())
    }



    private fun slugify(name: String): String {
        return name.lowercase()
            .replace(Regex("[^a-z0-9]+"), ".")
            .trim('.')
    }

    private fun extractFacultyNameFromQuery(query: String): String {
        val cleaned = query.trim()
        if (cleaned.isBlank()) return ""

        val patterns = listOf(
            """(?:teacher|faculty|sir|madam|professor|lecturer)\s+(?:name\s+)?(?:is\s+)?([A-Za-z.\- ]{2,})""".toRegex(RegexOption.IGNORE_CASE),
            """(?:phone|number|email|mail|contact)\s+(?:of|for)\s+([A-Za-z.\- ]{2,})""".toRegex(RegexOption.IGNORE_CASE),
            """([A-Za-z.\- ]{2,})\s+(?:sir|madam)\b""".toRegex(RegexOption.IGNORE_CASE)
        )
        patterns.forEach { pattern ->
            val fromPattern = pattern.find(cleaned)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val normalized = normalizeExtractedName(fromPattern)
            if (normalized.isNotBlank()) return normalized
        }

        val tokens = cleaned.split(Regex("\\s+"))
            .filter { it.length > 1 }
            .filterNot { token ->
                val t = token.lowercase()
                t in setOf(
                    "find", "show", "give", "get", "me", "teacher", "faculty", "sir", "madam",
                    "professor", "phone", "number", "email", "contact", "details", "detail",
                    "information", "info", "of", "for", "please"
                )
            }

        return normalizeExtractedName(tokens.joinToString(" ").trim())
    }

    private fun normalizeExtractedName(input: String): String {
        if (input.isBlank()) return ""
        val tokens = input.split(Regex("\\s+"))
            .map { it.trim('.', ',', ':', ';', '-', '_', '(', ')', '[', ']') }
            .filter { it.isNotBlank() }
            .filterNot { token ->
                val t = token.lowercase()
                t in setOf(
                    "teacher", "faculty", "sir", "madam", "professor", "lecturer",
                    "phone", "number", "email", "mail", "contact", "details", "detail",
                    "information", "info", "department", "of", "for", "and"
                )
            }
            .filter { token -> token.any { it.isLetter() } }

        return tokens.joinToString(" ").trim()
    }

    private fun extractDepartmentFromQuery(query: String): String {
        val text = query.lowercase()
        val known = listOf("cse", "eee", "bba", "civil", "english", "law", "economics")
        return known.firstOrNull { text.contains(it) }?.uppercase().orEmpty()
    }

    private companion object {
        val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a")
    }
}
