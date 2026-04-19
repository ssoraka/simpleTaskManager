package org.example.taskmanager.dto.response

import org.example.taskmanager.model.TaskStatus

data class TaskResponse(
    val id: Long,
    val title: String,
    val description: String?,
    val status: TaskStatus,
    val createdAt: String,
    val updatedAt: String
) {
}