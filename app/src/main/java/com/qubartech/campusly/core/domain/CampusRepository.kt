package com.qubartech.campusly.core.domain

import com.qubartech.campusly.core.model.ChatMessage
import com.qubartech.campusly.core.model.FacultyProfile
import com.qubartech.campusly.core.model.ManagementSnapshot

interface CampusRepository {
    fun quickPrompts(): List<String>
    suspend fun managementSnapshot(): ManagementSnapshot
    suspend fun triggerManagementAction(actionId: String): ManagementSnapshot
    suspend fun facultyProfiles(): List<FacultyProfile>
    suspend fun facultyById(facultyId: String): FacultyProfile?
    fun welcomeMessage(): ChatMessage
    suspend fun askAssistant(question: String, history: List<ChatMessage>): ChatMessage
}
