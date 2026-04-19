package org.example.taskmanager.dto.response

data class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int = if (size > 0) ((totalElements + size - 1) / size).toInt() else 0
) {
}
