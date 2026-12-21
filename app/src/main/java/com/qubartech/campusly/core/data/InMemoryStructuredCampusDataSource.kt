package com.qubartech.campusly.core.data

import com.qubartech.campusly.core.model.BusSchedule
import com.qubartech.campusly.core.model.Competition
import com.qubartech.campusly.core.model.DepartmentInfo
import com.qubartech.campusly.core.model.FacultyProfile
import com.qubartech.campusly.core.model.RoutineEntry
import com.qubartech.campusly.core.model.StaffMember
import com.qubartech.campusly.core.model.StudentStat
import javax.inject.Inject

class InMemoryStructuredCampusDataSource @Inject constructor() : StructuredCampusDataSource {
    override fun departments(): List<DepartmentInfo> = listOf(
        DepartmentInfo("CSE", "admission.cse@diu.edu.bd", "+880-2-9812345", "9:00 AM - 5:00 PM"),
        DepartmentInfo("EEE", "admission.eee@diu.edu.bd", "+880-2-9812346", "9:00 AM - 5:00 PM"),
        DepartmentInfo("BBA", "admission.bba@diu.edu.bd", "+880-2-9812347", "9:00 AM - 5:00 PM")
    )

    override fun routines(): List<RoutineEntry> = listOf(
        RoutineEntry("99 Batch", "Friday", "9:00-10:20", "CSE-491", "Machine Learning", "AB4-710"),
        RoutineEntry("99 Batch", "Friday", "10:30-11:50", "CSE-493", "Information Security", "AB4-701"),
        RoutineEntry("99 Batch", "Sunday", "11:00-12:20", "CSE-495", "Mobile Application Lab", "AB4-709"),
        RoutineEntry("100 Batch", "Saturday", "10:00-11:20", "CSE-401", "Compiler Design", "AB4-511")
    )

    override fun busSchedules(): List<BusSchedule> = listOf(
        BusSchedule("Uttara -> DIU", "Thursday", "7:30 AM", "House Building", "Permanent Campus"),
        BusSchedule("Mirpur -> DIU", "Thursday", "7:40 AM", "Mirpur 10", "Permanent Campus"),
        BusSchedule("Dhanmondi -> DIU", "Friday", "8:00 AM", "Dhanmondi 27", "Permanent Campus"),
        BusSchedule("Uttara -> DIU", "Friday", "7:30 AM", "House Building", "Permanent Campus")
    )

    override fun competitions(): List<Competition> = listOf(
        Competition("National Hackathon Finalist", 2025, "ICT Division", "Team DIU reached top 10."),
        Competition("Robotics Fest Champion", 2024, "DIU Robotics Club", "Autonomous rescue bot won first prize."),
        Competition("ICPC Regional", 2023, "ACM Programming Club", "Two teams advanced to regional contest.")
    )

    override fun studentStats(): List<StudentStat> = listOf(
        StudentStat("Active Students", "24,700"),
        StudentStat("Departments", "25"),
        StudentStat("Clubs", "54"),
        StudentStat("Graduates (2025)", "4,820")
    )

    override fun staffMembers(): List<StaffMember> = listOf(
        StaffMember("f001", "Dr. Md. Abul Hasanath", "Professor", "CSE", "+8801712345678", "AB4-512", "md.abulhasanath@diu.edu.bd"),
        StaffMember("f002", "Dr. Amina Rahman", "Professor & Head", "CSE", "+8801812345678", "AB4-510", "amina.rahman@diu.edu.bd"),
        StaffMember("f003", "Md. Tanvir Hasan", "Senior Lecturer", "EEE", "+8801912345678", "AB5-320", "tanvir.hasan@diu.edu.bd")
    )

    override fun facultyProfiles(): List<FacultyProfile> = listOf(
        FacultyProfile(
            id = "f001",
            name = "Dr. Md. Abul Hasanath",
            designation = "Professor",
            department = "Department of CSE",
            email = "md.abulhasanath@diu.edu.bd",
            phone = "+8801712345678",
            officeRoom = "AB4-512",
            profileUrl = "https://profile.diu.ac/md.abulhasanath#PersonalInformation",
            biography = "Professor focusing on data science, intelligent systems, and software engineering education.",
            personalInformation = mapOf(
                "Joining Date" to "2005-09-01",
                "Campus" to "DIU Permanent Campus",
                "Office Hour" to "Sun-Tue, 11:00 AM - 1:00 PM"
            ),
            education = listOf(
                "PhD in Computer Science, University of Dhaka",
                "MSc in Computer Science, University of Dhaka",
                "BSc in Computer Science and Engineering"
            ),
            researchInterests = listOf(
                "Machine Learning",
                "Data Mining",
                "Educational Technology",
                "Software Quality Assurance"
            ),
            publications = listOf(
                "Learning Analytics for Outcome-Based Education (2025)",
                "Hybrid Recommendation Engine for Academic Advising (2024)",
                "Predictive Models for Student Performance (2023)"
            )
        ),
        FacultyProfile(
            id = "f002",
            name = "Dr. Amina Rahman",
            designation = "Professor & Head",
            department = "Department of CSE",
            email = "amina.rahman@diu.edu.bd",
            phone = "+8801812345678",
            officeRoom = "AB4-510",
            profileUrl = "https://profile.diu.ac/",
            biography = "Head of CSE Department working on NLP and AI-enabled learning systems.",
            personalInformation = mapOf(
                "Joining Date" to "2010-01-15",
                "Campus" to "DIU Permanent Campus",
                "Office Hour" to "Mon-Wed, 2:00 PM - 4:00 PM"
            ),
            education = listOf(
                "PhD in Artificial Intelligence, BUET",
                "MSc in CSE, BUET",
                "BSc in CSE, DU"
            ),
            researchInterests = listOf("Natural Language Processing", "Generative AI", "Human Computer Interaction"),
            publications = listOf(
                "Bengali Academic NLP Corpus for Universities (2025)",
                "LLM-Assisted Teaching Framework for Engineering Courses (2024)"
            )
        )
    )
}
