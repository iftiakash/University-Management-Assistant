package com.qubartech.campusly.feature.assistant.data

import com.qubartech.campusly.BuildConfig
import com.qubartech.campusly.core.model.QueryRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

import com.qubartech.campusly.feature.assistant.domain.QueryDetection
import com.qubartech.campusly.feature.assistant.domain.QueryDetector
import com.qubartech.campusly.feature.assistant.domain.PendingStructuredContext
import com.qubartech.campusly.feature.assistant.domain.StructuredIntent

import com.qubartech.campusly.core.model.ChatMessage

@Singleton
class OpenAiQueryDetector @Inject constructor(
    private val client: OkHttpClient
) : QueryDetector {

    override suspend fun detect(
        userMessage: String,
        history: List<ChatMessage>,
        pendingContext: PendingStructuredContext?
    ): QueryDetection = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.OPENAI_API_KEY
        if (apiKey.isBlank()) {
            return@withContext localFallback(userMessage, history, pendingContext)
        }

        val rawDetection = runCatching {
            val historyContext = if (history.isNotEmpty()) {
                "Recent Chat History:\n" + history.joinToString("\n") {
                    "${it.role.name}: ${it.text}"
                }
            } else {
                "none"
            }

/*          - ROUTINE  -> route="STRUCTURED"
            - EXAM     -> route="STRUCTURED"
            - BUS      -> route="STRUCTURED"
            - ADMISSION-> route="STRUCTURED"

                ROUTINE -> batch, day
                EXAM -> day or batch
                BUS -> day
                ADMISSION -> department
            */

            val schemaPrompt = """
                You are a routing engine for a university assistant.
                Return ONLY minified JSON with keys:
                route: "STRUCTURED" | "UNSTRUCTURED" | "MIXED"
                intent: "ROUTINE" | "EXAM" | "BUS" | "ADMISSION" | "FACULTY" | "NOTICE" | "GENERAL"
                filters: object of extracted fields
                missingFields: string[]
                clarificationQuestion: short human-readable question asking only for missing structured fields.
                rewrittenQuery: A standalone, descriptive version of the user's message that incorporates context from the history. If no history exists or it's a new topic, this should just be the user's message. Use this for vector search.

                ROUTING RULES (follow strictly):
                - ROUTINE  -> Extract `batch` (e.g. 61) and `semester` (e.g. 12) as separate fields. Never map a 'semester' number to the 'batch' field.
                - FACULTY  -> ALWAYS route="STRUCTURED". Extract facultyName from the message. Names may follow Bangladeshi/South Asian conventions: "Foysal Abak sir" means facultyName="Foysal Abak". The word "sir" or "madam" after a name is a honorific, NOT part of the name. Never list facultyName as missing if a proper name appears in the message.
                - NOTICE   -> route="UNSTRUCTURED" (uses RAG search)
                - GENERAL  -> route="UNSTRUCTURED"

                Structured required fields:
                ROUTINE -> batch or semester, and optionally day (default to Today if not specified)
                FACULTY -> facultyName or department (extract from message; honorifics like sir/madam/dr/professor before or after a name are NOT part of facultyName)
                NOTICE -> query (always present from the user message)
                Route NOTICE when user asks about: notices, announcements, curriculum, events from the university.

                $historyContext

                Pending context:
                ${pendingContext?.let { "intent=${it.intent}, collected=${it.collectedFields}" } ?: "none"}
            """.trimIndent()

            val messagesArray = JSONArray()
                .put(JSONObject().put("role", "system").put("content", schemaPrompt))
                .put(JSONObject().put("role", "user").put("content", userMessage))

            val body = JSONObject()
                .put("model", "gpt-4o-mini")
                .put("messages", messagesArray)
                .put("temperature", 0.0)
                .put("response_format", JSONObject().put("type", "json_object"))
                .toString()

            val request = Request.Builder()
                .url("https://api.openai.com/v1/chat/completions")
                .addHeader("Authorization", "Bearer $apiKey")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful || raw.isBlank()) {
                    return@use localFallback(userMessage, history, pendingContext)
                }
                val parsed = JSONObject(raw)
                val outputText = parsed
                    .optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                parseDetectionJson(extractJson(outputText), userMessage, history, pendingContext)
            }
        }.getOrElse {
            localFallback(userMessage, history, pendingContext)
        }

        enforceLocalSignals(rawDetection, userMessage, pendingContext)
    }

    private fun parseDetectionJson(
        jsonText: String,
        userMessage: String,
        history: List<ChatMessage>,
        pendingContext: PendingStructuredContext?
    ): QueryDetection {
        return runCatching {
            val obj = JSONObject(jsonText)
            val filters = mutableMapOf<String, String>()
            val route = runCatching {
                QueryRoute.valueOf(obj.optString("route", "UNSTRUCTURED"))
            }.getOrDefault(QueryRoute.UNSTRUCTURED)
            val intent = runCatching {
                StructuredIntent.valueOf(obj.optString("intent", "GENERAL"))
            }.getOrDefault(StructuredIntent.GENERAL)
            obj.optJSONObject("filters")?.let { filterObj ->
                filterObj.keys().forEach { key ->
                    val value = filterObj.optString(key).trim()
                    if (value.isNotBlank()) filters[key] = value
                }
            }
            pendingContext?.collectedFields?.forEach { (k, v) ->
                filters.putIfAbsent(k, v)
            }
            val missing = mutableListOf<String>()
            obj.optJSONArray("missingFields")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) missing.add(v)
                }
            }
            QueryDetection(
                route = route,
                intent = intent,
                filters = filters,
                missingFields = missing,
                clarificationQuestion = obj.optString(
                    "clarificationQuestion",
                    "I need a bit more info: ${missing.joinToString(", ")}."
                ),
                rewrittenQuery = obj.optString("rewrittenQuery", userMessage).ifBlank { userMessage }
            )
        }.getOrElse {
            localFallback(userMessage, history, pendingContext)
        }
    }

    private fun extractJson(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start in 0..<end) return raw.substring(start, end + 1)
        return raw
    }

    private fun localFallback(
        userMessage: String,
        history: List<ChatMessage>,
        pendingContext: PendingStructuredContext?
    ): QueryDetection {
        val raw = userMessage.trim()
        val text = raw.lowercase(Locale.getDefault())
        val filters = pendingContext?.collectedFields?.toMutableMap() ?: mutableMapOf()
        val intent = when {
            text.contains("bus") -> StructuredIntent.BUS
            text.contains("exam") || text.contains("midterm") || text.contains("final") -> StructuredIntent.EXAM
            text.contains("admission") || text.contains("department") -> StructuredIntent.ADMISSION
            text.contains("teacher") || text.contains("faculty") || text.contains("professor") ||
                text.contains("sir") || text.contains("madam") -> StructuredIntent.FACULTY
            text.contains("routine") || text.contains("class") || text.contains("batch") || text.contains("semester") -> StructuredIntent.ROUTINE
            text.contains("notice") || text.contains("announcement") || text.contains("circular") ||
                text.contains("news") || text.contains("update") || text.contains("event") -> StructuredIntent.NOTICE
            else -> pendingContext?.intent ?: StructuredIntent.GENERAL
        }

        detectBatch(text)?.let { filters["batch"] = it }
        detectSemester(text)?.let { filters["semester"] = it }
        detectDay(text)?.let { filters["day"] = it }
        detectTime(text)?.let { filters["time"] = it }
        detectDepartment(text)?.let { filters["department"] = it }
        detectFacultyNameRaw(raw)?.let { filters["facultyName"] = it }

        val missing = when (intent) {
            StructuredIntent.ROUTINE -> {
                if (filters["batch"].isNullOrBlank() && filters["semester"].isNullOrBlank()) {
                    listOf("batch or semester")
                } else emptyList()
            }
            StructuredIntent.EXAM -> {
                if (filters["day"].isNullOrBlank() && filters["batch"].isNullOrBlank() && filters["semester"].isNullOrBlank()) {
                    listOf("day, batch, or semester")
                } else emptyList()
            }
            StructuredIntent.BUS -> requiredMissing(filters, "day")
            StructuredIntent.ADMISSION -> requiredMissing(filters, "department")
            StructuredIntent.FACULTY -> {
                if (filters["facultyName"].isNullOrBlank() && filters["department"].isNullOrBlank()) {
                    listOf("facultyName or department")
                } else emptyList()
            }
            StructuredIntent.NOTICE -> emptyList() // query is always the user message
            StructuredIntent.GENERAL -> emptyList()
        }

        val route = when (intent) {
            StructuredIntent.GENERAL -> QueryRoute.UNSTRUCTURED
            StructuredIntent.NOTICE -> QueryRoute.UNSTRUCTURED // uses RAG
            else -> QueryRoute.STRUCTURED
        }
        return QueryDetection(
            route = route,
            intent = intent,
            filters = filters,
            missingFields = missing,
            clarificationQuestion = if (missing.isEmpty()) {
                ""
            } else {
                "To help you accurately, please provide ${missing.joinToString(" and ")}."
            },
            rewrittenQuery = userMessage
        )
    }

    private fun enforceLocalSignals(
        detection: QueryDetection,
        userMessage: String,
        pendingContext: PendingStructuredContext?
    ): QueryDetection {
        val text = userMessage.lowercase(Locale.getDefault())
        val looksLikeFaculty = isFacultySignal(text, userMessage)
        val intentFromPending = pendingContext?.intent == StructuredIntent.FACULTY

        if (!looksLikeFaculty && !intentFromPending) return detection

        val filters = detection.filters.toMutableMap()

        // Try original message first, then the LLM's rewrittenQuery (often cleaner phrasing)
        if (!filters.containsKey("facultyName")) {
            val name = detectFacultyNameRaw(userMessage)
                ?: detectFacultyNameRaw(detection.rewrittenQuery)
            name?.let { filters["facultyName"] = it }
        }
        if (!filters.containsKey("department")) {
            detectDepartment(text)?.let { filters["department"] = it }
        }

        val missing = if (filters["facultyName"].isNullOrBlank() && filters["department"].isNullOrBlank()) {
            listOf("facultyName or department")
        } else {
            emptyList()
        }

        return detection.copy(
            route = QueryRoute.STRUCTURED,
            intent = StructuredIntent.FACULTY,
            filters = filters,
            missingFields = missing,
            clarificationQuestion = if (missing.isEmpty()) {
                detection.clarificationQuestion
            } else {
                "Please share teacher name or department to find contact details."
            },
            rewrittenQuery = detection.rewrittenQuery
        )
    }

    private fun isFacultySignal(text: String, raw: String): Boolean {
        val hasFacultyWord = text.contains("teacher") || text.contains("faculty") ||
            text.contains("professor") || text.contains("sir") || text.contains("madam")
        val hasContactWord = text.contains("phone") || text.contains("number") ||
            text.contains("email") || text.contains("mail") || text.contains("contact")
        val hasLikelyName = detectFacultyNameRaw(raw) != null
        return hasFacultyWord || (hasContactWord && hasLikelyName)
    }

    private fun requiredMissing(filters: Map<String, String>, vararg required: String): List<String> {
        return required.filter { filters[it].isNullOrBlank() }
    }

    private fun detectBatch(text: String): String? {
        val r = """(\d{2,3})\s*batch""".toRegex()
        return r.find(text)?.groupValues?.getOrNull(1)
    }

    private fun detectSemester(text: String): String? {
        val r = """(\d{1,2})\s*(?:th|st|nd|rd)?\s*(?:semester|sem)""".toRegex()
        return r.find(text)?.groupValues?.getOrNull(1)
    }

    private fun detectDay(text: String): String? {
        val days = listOf("saturday", "sunday", "monday", "tuesday", "wednesday", "thursday", "friday")
        return days.firstOrNull { text.contains(it) }?.replaceFirstChar { it.uppercase() }
    }

    private fun detectTime(text: String): String? {
        val twelveHour = """\b\d{1,2}[:.]\d{2}\s*(am|pm)\b""".toRegex()
        val twentyFour = """\b\d{1,2}[:.]\d{2}\b""".toRegex()
        return twelveHour.find(text)?.value?.replace(".", ":")
            ?: twentyFour.find(text)?.value?.replace(".", ":")
    }

    private fun detectDepartment(text: String): String? {
        val known = listOf("cse", "eee", "bba", "civil", "english", "law", "pharmacy", "tex", "swe", "is")
        return known.firstOrNull { text.contains(it) }?.uppercase()
    }

    private fun detectFacultyNameRaw(raw: String): String? {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return null

        // Pattern 1: honorific BEFORE name  -> "sir/madam/professor/dr Foysal Abar"
        val honorificBefore = """(?:^|[\s,])(?:sir|madam|professor|dr\.?|md\.?)\s+([A-Za-z][A-Za-z.\- ]{2,})""".toRegex(RegexOption.IGNORE_CASE)
        // Pattern 2: honorific AFTER name   -> "Foysal Abar sir/madam" (Bangladeshi style)
        val honorificAfter  = """([A-Za-z][A-Za-z.\- ]{2,})\s+(?:sir|madam)\b""".toRegex(RegexOption.IGNORE_CASE)
        // Pattern 3: explicit name label    -> "name: Foysal Abar"
        val nameLabel       = """(?:name)\s*[:\-]?\s*([A-Za-z][A-Za-z.\- ]{2,})""".toRegex(RegexOption.IGNORE_CASE)
        // Pattern 4: "teacher/faculty of/for/named <Name>"
        val teacherOf       = """(?:teacher|faculty|professor)\s+(?:of|for|named|called)?\s*([A-Za-z][A-Za-z.\- ]{2,})""".toRegex(RegexOption.IGNORE_CASE)

        for (pattern in listOf(honorificAfter, honorificBefore, teacherOf, nameLabel)) {
            val capture = pattern.find(cleaned)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                // strip trailing honorifics that may be captured
                .replace(Regex("""(?i)\s*\b(sir|madam|dr\.?|professor)\b\s*$"""), "").trim()
            if (capture.length >= 3) return capture
        }

        // Fallback: strip all known noise words and hope remaining tokens are the name
        val stopwords = setOf(
            "find", "show", "get", "what", "give", "tell", "me", "the", "a", "an",
            "teacher", "faculty", "sir", "madam", "professor", "dr",
            "phone", "number", "email", "mail", "contact", "details", "info",
            "department", "of", "for", "is", "are", "about", "from", "at",
            "please", "can", "you", "his", "her", "their", "its"
        )
        val tokens = cleaned.split(Regex("\\s+"))
            .filter { it.length > 2 }
            .filterNot { it.lowercase(Locale.getDefault()) in stopwords }

        return if (tokens.size in 1..4) tokens.joinToString(" ").trim() else null
    }
}
