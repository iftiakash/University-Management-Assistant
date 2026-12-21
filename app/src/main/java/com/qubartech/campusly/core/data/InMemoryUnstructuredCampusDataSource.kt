package com.qubartech.campusly.core.data

import com.qubartech.campusly.core.model.ClubActivity
import com.qubartech.campusly.core.model.Notice
import javax.inject.Inject

class InMemoryUnstructuredCampusDataSource @Inject constructor() : UnstructuredCampusDataSource {
    override fun notices(): List<Notice> = listOf(
        Notice(
            title = "Midterm Exam Form Fill-up",
            date = "2026-02-18",
            summary = "Form fill-up opens February 21 and closes February 27."
        ),
        Notice(
            title = "DIU Career Fair Registration",
            date = "2026-02-14",
            summary = "Students can register online through the student portal until March 1."
        ),
        Notice(
            title = "Spring Semester Add/Drop Window",
            date = "2026-02-10",
            summary = "Add/drop requests are accepted through the department office."
        )
    )

    override fun clubActivities(): List<ClubActivity> = listOf(
        ClubActivity(
            clubName = "DIU Robotics Club",
            date = "2026-02-15",
            title = "Line Follower Workshop",
            summary = "Hands-on workshop for beginners followed by mini challenge."
        ),
        ClubActivity(
            clubName = "DIU Career Club",
            date = "2026-02-12",
            title = "CV Clinic",
            summary = "Industry mentors reviewed CVs and mock interviews."
        ),
        ClubActivity(
            clubName = "DIU Cultural Club",
            date = "2026-02-08",
            title = "Spring Music Evening",
            summary = "Inter-department performance and open mic session."
        )
    )
}
