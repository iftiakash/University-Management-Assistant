package com.qubartech.campusly.feature.faculty.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton
import com.qubartech.campusly.feature.faculty.domain.DiuEmployeeType

private data class FacultyApiRecord(
    val name: String,
    val slugName: String,
    val designation: String,
    val department: String,
    val email: String,
    val phone: String,
    val profilePhotoFile: String
)

@Singleton
class DiuFacultyApiService @Inject constructor(
    private val client: OkHttpClient
) {
    private val cacheTimestampsMs = mutableMapOf<DiuEmployeeType, Long>()
    private val cacheRowsMap = mutableMapOf<DiuEmployeeType, List<FacultyApiRecord>>()

    suspend fun searchFaculty(
        type: DiuEmployeeType,
        nameKeyword: String?,
        departmentKeyword: String?,
        userQuery: String? = null
    ): List<Map<String, String>> = withContext(Dispatchers.IO) {
        val rows = fetchFacultyRows(type)
        if (rows.isEmpty()) return@withContext emptyList()

        val effectiveNameInput = when {
            !nameKeyword.isNullOrBlank() -> nameKeyword
            !userQuery.isNullOrBlank() -> userQuery
            else -> ""
        }

        val cleanedNameTokens = extractNameTokens(effectiveNameInput)
        val cleanedDepartmentTokens = extractDepartmentTokens(departmentKeyword.orEmpty())
        if (cleanedNameTokens.isEmpty() && cleanedDepartmentTokens.isEmpty()) {
            // No filters — return all rows
            return@withContext rows.distinctBy { stableRecordKey(it) }.map { row ->
                mapOf(
                    "name" to row.name,
                    "slugName" to row.slugName,
                    "designation" to row.designation,
                    "department" to row.department,
                    "email" to row.email,
                    "phone" to row.phone,
                    "profilePhotoUrl" to resolveProfilePhotoUrl(row.profilePhotoFile)
                )
            }
        }

        Log.d(
            "DiuFacultyApiService",
            "searchFaculty query rawName=$nameKeyword effectiveName=$effectiveNameInput dept=$departmentKeyword"
        )

        val matches = rows
            .map { row ->
                row to score(
                    row = row,
                    nameTokens = cleanedNameTokens,
                    namePhrase = normalize(cleanedNameTokens.joinToString(" ")),
                    departmentTokens = cleanedDepartmentTokens
                )
            }
            .filter { (_, score) -> score > 0 }
            .sortedByDescending { (_, score) -> score }
            .map { (row, _) -> row }
            .distinctBy { stableRecordKey(it) }
            .take(12)

        matches.map { row ->
            mapOf(
                "name" to row.name,
                "slugName" to row.slugName,
                "designation" to row.designation,
                "department" to row.department,
                "email" to row.email,
                "phone" to row.phone,
                "profilePhotoUrl" to resolveProfilePhotoUrl(row.profilePhotoFile)
            )
        }
    }

    private fun score(
        row: FacultyApiRecord,
        nameTokens: List<String>,
        namePhrase: String,
        departmentTokens: List<String>
    ): Int {
        val normalizedName = normalize(row.name)
        val normalizedSlug = normalize(row.slugName)
        val normalizedDepartment = normalize(row.department)
        val rowNameTokens = tokenize("$normalizedName $normalizedSlug")
        val rowDepartmentTokens = tokenize(normalizedDepartment)

        var score = 0

        if (nameTokens.isNotEmpty()) {
            val matchedCount = nameTokens.count { queryToken ->
                rowNameTokens.any { rowToken -> tokenMatches(rowToken, queryToken) }
            }

            score += when {
                matchedCount == 0 -> -100
                matchedCount == nameTokens.size -> 70
                else -> 30 + (matchedCount * 8)
            }

            if (namePhrase.isNotBlank()) {
                score += when {
                    normalizedName == namePhrase || normalizedSlug == namePhrase -> 55
                    normalizedName.contains(namePhrase) || normalizedSlug.contains(namePhrase) -> 30
                    levenshteinDistance(normalizedName, namePhrase) <= 2 -> 18
                    else -> 0
                }
            }
        }

        if (departmentTokens.isNotEmpty()) {
            val matchedDept = departmentTokens.count { queryToken ->
                rowDepartmentTokens.any { rowToken -> tokenMatches(rowToken, queryToken) }
            }
            score += when {
                matchedDept == 0 -> -25
                matchedDept == departmentTokens.size -> 35
                else -> 16
            }
        }

        if (row.phone.isNotBlank()) score += 3
        if (row.email.isNotBlank()) score += 3

        Log.d(
            "DiuFacultyApiService",
            "score name=$normalizedName dept=$normalizedDepartment score=$score"
        )

        return score
    }

    private suspend fun fetchFacultyRows(type: DiuEmployeeType): List<FacultyApiRecord> {
        val now = System.currentTimeMillis()
        val cached = cacheRowsMap[type] ?: emptyList()
        val timestamp = cacheTimestampsMs[type] ?: 0L

        if (cached.isNotEmpty() && now - timestamp <= CACHE_TTL_MS) {
            return cached
        }

        val request = Request.Builder()
            .url("$FACULTY_API_BASE_URL/public/${type.path}")
            .get()
            .build()

        val parsed = runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val raw = response.body?.string().orEmpty()
                parseFacultyRows(raw)
            }
        }.getOrElse { emptyList() }

        if (parsed.isNotEmpty()) {
            cacheRowsMap[type] = parsed
            cacheTimestampsMs[type] = now
        }
        return parsed
    }

    private fun parseFacultyRows(raw: String): List<FacultyApiRecord> {
        if (raw.isBlank()) return emptyList()

        val arrays = mutableListOf<JSONArray>()
        val trimmed = raw.trim()


        if (trimmed.startsWith("[")) {
            arrays += JSONArray(trimmed)
        } else if (trimmed.startsWith("{")) {
            val root = JSONObject(trimmed)
            if (root.has("data")) {
                val dataOpt = root.opt("data")
                if (dataOpt is JSONArray) {
                    arrays += dataOpt
                }
            }
            collectFacultyArrays(root, arrays, depth = 0)
        } else {
            return emptyList()
        }

        val output = mutableListOf<FacultyApiRecord>()
        arrays.forEach { array ->
            for (i in 0 until array.length()) {
                val row = array.optJSONObject(i) ?: continue
                val name = readAny(row, NAME_KEYS)
                if (name.isBlank()) continue
                output += FacultyApiRecord(
                    name = name,
                    designation = readAny(row, DESIGNATION_KEYS),
                    slugName = readAny(row, SLUG_NAME_KEYS),
                    department = readAny(row, DEPARTMENT_KEYS),
                    email = readAny(row, EMAIL_KEYS),
                    phone = readAny(row, PHONE_KEYS),
                    profilePhotoFile = readAny(row, PROFILE_PHOTO_KEYS)
                )
            }
        }

        Log.d("DiuFacultyApiService", "parseFacultyRows loaded=${output.size}")

        return output.distinctBy { stableRecordKey(it) }
    }

    private fun collectFacultyArrays(
        obj: JSONObject,
        sink: MutableList<JSONArray>,
        depth: Int
    ) {
        if (depth > 3) return
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.opt(key)
            when (value) {
                is JSONArray -> {
                    if (value.length() > 0 && value.opt(0) is JSONObject) {
                        sink += value
                    }
                }

                is JSONObject -> collectFacultyArrays(value, sink, depth + 1)
            }
        }
    }

    private fun readAny(obj: JSONObject, keys: List<String>): String {
        keys.forEach { key ->
            if (obj.has(key)) {
                val value = obj.optString(key).trim()
                if (value.isNotBlank() && value != "null") return value
            }
        }

        // Fallback for nested structures commonly used in profile APIs.
        val personalInfo = obj.optJSONObject("personalInformation")
            ?: obj.optJSONObject("personal_information")
            ?: obj.optJSONObject("contact")

        if (personalInfo != null) {
            keys.forEach { key ->
                if (personalInfo.has(key)) {
                    val value = personalInfo.optString(key).trim()
                    if (value.isNotBlank() && value != "null") return value
                }
            }
        }

        return ""
    }

    private fun normalize(input: String): String {
        return input.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    private fun tokenize(input: String): List<String> {
        return input.split(" ").filter { it.isNotBlank() }
    }

    private fun stableRecordKey(row: FacultyApiRecord): String {
        val slug = normalize(row.slugName)
        if (slug.isNotBlank()) return "slug:$slug"
        val name = normalize(row.name)
        val email = normalize(row.email)
        return "name:$name|email:$email"
    }

    private fun extractNameTokens(input: String): List<String> {
        return tokenize(normalize(input))
            .filter { it !in NAME_STOPWORDS }
            .filter { it.length >= 2 }
            .filterNot { token -> token.all { it.isDigit() } }
    }

    private fun extractDepartmentTokens(input: String): List<String> {
        return tokenize(normalize(input))
            .filter { it !in DEPARTMENT_STOPWORDS }
            .filter { it.length >= 2 }
    }

    private fun tokenMatches(rowToken: String, queryToken: String): Boolean {
        if (rowToken == queryToken) return true
        if (rowToken.startsWith(queryToken) || queryToken.startsWith(rowToken)) {
            if (minOf(rowToken.length, queryToken.length) >= 3) return true
        }
        if (rowToken.contains(queryToken) || queryToken.contains(rowToken)) {
            if (minOf(rowToken.length, queryToken.length) >= 4) return true
        }
        val distance = levenshteinDistance(rowToken, queryToken)
        if (minOf(rowToken.length, queryToken.length) >= 4 && distance <= 1) return true
        return minOf(rowToken.length, queryToken.length) >= 7 && distance <= 2
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)

        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = minOf(
                    curr[j] + 1,
                    prev[j + 1] + 1,
                    prev[j] + cost
                )
            }
            for (k in prev.indices) {
                prev[k] = curr[k]
            }
        }
        return prev[b.length]
    }

    private companion object {
        const val FACULTY_API_BASE_URL = "https://api.diu.ac"
        const val CACHE_TTL_MS = 10 * 60 * 1000L

        val NAME_KEYS = listOf(
            "name", "full_name", "faculty_name", "teacher_name", "employee_name"
        )
        val DESIGNATION_KEYS = listOf(
            "designation", "title", "position", "job_title"
        )
        val DEPARTMENT_KEYS = listOf(
            "department", "department_name", "dept", "dept_name", "faculty"
        )
        val EMAIL_KEYS = listOf(
            "email", "mail", "office_email", "university_email"
        )
        val PHONE_KEYS = listOf(
            "phone_no", "phone", "mobile", "contact", "contact_no", "phone_number"
        )

        val SLUG_NAME_KEYS = listOf(
            "slug_name", "slugName"
        )

        val PROFILE_PHOTO_KEYS = listOf(
            "profile_photo_file", "profilePhotoFile", "profile_photo", "photo"
        )

        val NAME_STOPWORDS = setOf(
            "find", "show", "get", "give", "me", "teacher", "faculty", "professor", "sir",
            "madam", "phone", "number", "email", "mail", "contact", "details", "detail",
            "information", "info", "of", "for", "the", "please", "need", "want"
        )

        val DEPARTMENT_STOPWORDS = setOf(
            "department", "dept", "of", "the"
        )
    }

    private fun resolveProfilePhotoUrl(profilePhotoFile: String): String {
        val raw = profilePhotoFile.trim()
        if (raw.isBlank()) return ""
        if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
        val path = raw.trimStart('/')
        return "$FACULTY_API_BASE_URL/$path"
    }
}
