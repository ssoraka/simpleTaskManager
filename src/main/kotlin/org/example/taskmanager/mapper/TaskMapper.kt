package org.example.taskmanager.mapper

import org.example.taskmanager.dto.request.CreateTaskRequest
import org.example.taskmanager.dto.response.TaskResponse
import org.example.taskmanager.model.Task
import org.example.taskmanager.model.TaskStatus
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object TaskMapper {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    fun CreateTaskRequest.toTask(): Task {
        val now = LocalDateTime.now()
        return Task(
            id = null,
            title = title,
            description = description,
            status = TaskStatus.NEW,
            createdAt = now,
            updatedAt = now
        )
    }

    fun Task.withUpdatedStatus(newStatus: TaskStatus): Task {
        return copy(
            status = newStatus,
            updatedAt = LocalDateTime.now()
        )
    }

    fun Task.toResponse(): TaskResponse {
        return TaskResponse(
            id = id ?: throw IllegalArgumentException("Task id cannot be null"),
            title = title,
            description = description,
            status = status,
            createdAt = createdAt.format(org.example.taskmanager.mapper.TaskMapper.formatter),
            updatedAt = updatedAt.format(org.example.taskmanager.mapper.TaskMapper.formatter)
        )
    }
}