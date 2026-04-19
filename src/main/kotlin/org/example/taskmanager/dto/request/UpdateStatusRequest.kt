package org.example.taskmanager.dto.request

import jakarta.validation.constraints.NotNull
import org.example.taskmanager.model.TaskStatus

data class UpdateStatusRequest(
    @field:NotNull(message = "Status is required")
    val status: TaskStatus
)