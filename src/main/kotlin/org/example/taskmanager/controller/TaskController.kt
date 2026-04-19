package org.example.taskmanager.controller

import org.example.taskmanager.dto.request.CreateTaskRequest
import org.example.taskmanager.dto.request.UpdateStatusRequest
import org.example.taskmanager.dto.response.TaskResponse
import org.example.taskmanager.model.TaskStatus
import org.example.taskmanager.service.TaskService
import jakarta.validation.Valid
import org.example.taskmanager.dto.response.PageResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono
import java.net.URI

@RestController
@RequestMapping("/api/tasks")
class TaskController(
    private val taskService: TaskService
) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createTask(
        @Valid @RequestBody request: CreateTaskRequest
    ): Mono<ResponseEntity<TaskResponse>> {
        return taskService.createTask(request)
            .map { response ->
                ResponseEntity
                    .created(URI.create("/api/tasks/${response.id}"))
                    .body(response)
            }
    }

    @GetMapping
    fun getTasks(
        @RequestParam(name = "page", defaultValue = "0") page: Int,
        @RequestParam(name = "size", defaultValue = "10") size: Int,
        @RequestParam(name = "status", required = false) status: TaskStatus?
    ): Mono<PageResponse<TaskResponse>> {
        return taskService.getTasks(page, size, status)
    }

    @GetMapping("/{id}")
    fun getTaskById(
        @PathVariable id: Long
    ): Mono<TaskResponse> {
        return taskService.getTaskById(id)
    }

    @PatchMapping("/{id}/status")
    fun updateTaskStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateStatusRequest
    ): Mono<TaskResponse> {
        return taskService.updateTaskStatus(id, request.status)
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteTask(
        @PathVariable id: Long
    ): Mono<Void> {
        return taskService.deleteTask(id)
    }
}