package com.qubartech.campusly.feature.faculty.domain

enum class DiuEmployeeType(val path: String, val label: String) {
    FACULTY("faculty", "Faculty"),
    STAFF("staff", "Staff"),
    OFFICERS("officers", "Officers"),
    EXECUTIVE("executive", "Executive")
}
