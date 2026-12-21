package com.qubartech.campusly.core.data

import com.qubartech.campusly.core.model.BusSchedule
import com.qubartech.campusly.core.model.Competition
import com.qubartech.campusly.core.model.DepartmentInfo
import com.qubartech.campusly.core.model.FacultyProfile
import com.qubartech.campusly.core.model.RoutineEntry
import com.qubartech.campusly.core.model.StaffMember
import com.qubartech.campusly.core.model.StudentStat

interface StructuredCampusDataSource {
    fun departments(): List<DepartmentInfo>
    fun routines(): List<RoutineEntry>
    fun busSchedules(): List<BusSchedule>
    fun competitions(): List<Competition>
    fun studentStats(): List<StudentStat>
    fun staffMembers(): List<StaffMember>
    fun facultyProfiles(): List<FacultyProfile>
}
