package com.qubartech.campusly.feature.faculty.data

import com.qubartech.campusly.core.model.FacultyProfile
import com.qubartech.campusly.feature.faculty.domain.DiuEmployeeType
import com.qubartech.campusly.feature.faculty.domain.FacultyRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiuFacultyRepositoryImpl @Inject constructor(
    private val apiService: DiuFacultyApiService
) : FacultyRepository {
    override suspend fun searchFaculty(query: String, type: DiuEmployeeType, departmentKeyword: String?): List<FacultyProfile> {
        val results = apiService.searchFaculty(
            type = type,
            nameKeyword = query,
            departmentKeyword = departmentKeyword,
            userQuery = query
        )
        return results.mapIndexed { index, map ->
            FacultyProfile(
                id = "api_${map["slugName"] ?: index}",
                name = map["name"] ?: "",
                designation = map["designation"] ?: "",
                department = map["department"] ?: "",
                email = map["email"] ?: "",
                phone = map["phone"] ?: "",
                officeRoom = "",
                profileUrl = map["slugName"]?.let { "https://profile.diu.ac/$it" } ?: "",
                biography = "",
                personalInformation = emptyMap(),
                education = emptyList(),
                researchInterests = emptyList(),
                publications = emptyList(),
                profilePhotoUrl = map["profilePhotoUrl"] ?: ""
            )
        }
    }

    override suspend fun loadAll(type: DiuEmployeeType): List<FacultyProfile> {
        val seen = mutableSetOf<String>()
        val items = apiService.searchFaculty(
            type = type,
            nameKeyword = null,
            departmentKeyword = null,
            userQuery = null
        )
        return mapToProfiles(items, type.path, seen)
    }

    private fun mapToProfiles(items: List<Map<String, String>>, fallbackPrefix: String, seen: MutableSet<String>): List<FacultyProfile> {
        val result = mutableListOf<FacultyProfile>()
        items.mapIndexed { index, map ->
                FacultyProfile(
                    id = "api_${map["slugName"] ?: "${fallbackPrefix}_$index"}",
                    name = map["name"] ?: "",
                    designation = map["designation"] ?: "",
                    department = map["department"] ?: "",
                    email = map["email"] ?: "",
                    phone = map["phone"] ?: "",
                    officeRoom = "",
                    profileUrl = map["slugName"]?.let { "https://profile.diu.ac/$it" } ?: "",
                    biography = "",
                    personalInformation = emptyMap(),
                    education = emptyList(),
                    researchInterests = emptyList(),
                    publications = emptyList(),
                    profilePhotoUrl = map["profilePhotoUrl"] ?: ""
                )
            }.forEach { profile ->
                if (profile.name.isNotBlank() && seen.add(profile.id)) {
                    result += profile
                }
            }
        return result
    }
}
