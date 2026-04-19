package org.example.taskmanager.model

enum class TaskStatus {
    NEW,
    IN_PROGRESS,
    DONE,
    CANCELLED;

    companion object {
        fun fromString(value: String): TaskStatus {
            return entries.find { it.name.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown status: $value")
        }
    }
}