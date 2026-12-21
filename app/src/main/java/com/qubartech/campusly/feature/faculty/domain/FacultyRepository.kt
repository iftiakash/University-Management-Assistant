package com.qubartech.campusly.feature.faculty.domain

import com.qubartech.campusly.core.model.FacultyProfile

interface FacultyRepository {
    suspend fun searchFaculty(query: String, type: DiuEmployeeType, departmentKeyword: String?): List<FacultyProfile>
    suspend fun loadAll(type: DiuEmployeeType): List<FacultyProfile>
}
