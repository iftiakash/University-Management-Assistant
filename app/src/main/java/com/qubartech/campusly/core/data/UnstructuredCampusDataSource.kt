package com.qubartech.campusly.core.data

import com.qubartech.campusly.core.model.ClubActivity
import com.qubartech.campusly.core.model.Notice

interface UnstructuredCampusDataSource {
    fun notices(): List<Notice>
    fun clubActivities(): List<ClubActivity>
}
