package org.example.taskmanager.controller

import org.example.taskmanager.dto.request.CreateTaskRequest
import org.example.taskmanager.dto.request.UpdateStatusRequest
import org.example.taskmanager.dto.response.PageResponse
import org.example.taskmanager.dto.response.TaskResponse
import org.example.taskmanager.exception.TaskNotFoundException
import org.example.taskmanager.model.TaskStatus
import org.example.taskmanager.service.TaskService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import reactor.core.publisher.Mono
import java.time.LocalDateTime

@WebFluxTest(TaskController::class)
class TaskControllerTest {

    @Autowired
    private lateinit var webTestClient: WebTestClient

    @MockBean
    private lateinit var taskService: TaskService

    private lateinit var sampleTaskResponse: TaskResponse
    private lateinit var sampleCreateRequest: CreateTaskRequest
    private lateinit var sampleUpdateRequest: UpdateStatusRequest

    @BeforeEach
    fun setUp() {
        val now = LocalDateTime.now()
        sampleTaskResponse = TaskResponse(
            id = 1L,
            title = "Test Task",
            description = "Test Description",
            status = TaskStatus.NEW,
            createdAt = now.toString(),
            updatedAt = now.toString()
        )

        sampleCreateRequest = CreateTaskRequest(
            title = "Test Task",
            description = "Test Description"
        )

        sampleUpdateRequest = UpdateStatusRequest(
            status = TaskStatus.DONE
        )
    }

    @Test
    fun `createTask should return 201 with location header and task data`() {
        // given
        val expectedLocation = "/api/tasks/1"

        whenever(taskService.createTask(any()))
            .thenReturn(Mono.just(sampleTaskResponse))

        // when & then
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(sampleCreateRequest)
            .exchange()
            .expectStatus().isCreated
            .expectHeader().valueEquals(HttpHeaders.LOCATION, expectedLocation)
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
            .jsonPath("$.title").isEqualTo("Test Task")
            .jsonPath("$.description").isEqualTo("Test Description")
            .jsonPath("$.status").isEqualTo("NEW")

        verify(taskService, times(1)).createTask(any())
    }

    @Test
    fun `createTask should return 400 when title is empty`() {
        // given
        val invalidRequest = CreateTaskRequest(
            title = "",
            description = "Description"
        )

        // when & then
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(invalidRequest)
            .exchange()
            .expectStatus().isBadRequest

        verify(taskService, never()).createTask(any())
    }

    @Test
    fun `createTask should return 400 when title is too short`() {
        // given
        val invalidRequest = CreateTaskRequest(
            title = "ab",
            description = "Description"
        )

        // when & then
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(invalidRequest)
            .exchange()
            .expectStatus().isBadRequest

        verify(taskService, never()).createTask(any())
    }

    @Test
    fun `createTask should return 400 when title is too long`() {
        // given
        val invalidRequest = CreateTaskRequest(
            title = "a".repeat(101),
            description = "Description"
        )

        // when & then
        webTestClient.post()
            .uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(invalidRequest)
            .exchange()
            .expectStatus().isBadRequest

        verify(taskService, never()).createTask(any())
    }

    @Test
    fun `getTaskById should return 200 with task data`() {
        // given
        val taskId = 1L

        whenever(taskService.getTaskById(taskId))
            .thenReturn(Mono.just(sampleTaskResponse))

        // when & then
        webTestClient.get()
            .uri("/api/tasks/$taskId")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
            .jsonPath("$.title").isEqualTo("Test Task")
            .jsonPath("$.status").isEqualTo("NEW")

        verify(taskService, times(1)).getTaskById(taskId)
    }

    @Test
    fun `getTaskById should return 404 when task not found`() {
        // given
        val taskId = 999L

        whenever(taskService.getTaskById(taskId))
            .thenReturn(Mono.error(TaskNotFoundException(taskId)))

        // when & then
        webTestClient.get()
            .uri("/api/tasks/$taskId")
            .exchange()
            .expectStatus().isNotFound
            .expectBody()
            .jsonPath("$.status").isEqualTo(404)
            .jsonPath("$.message").value<String> { it.contains("Task with id $taskId not found") }

        verify(taskService, times(1)).getTaskById(taskId)
    }

    @Test
    fun `getTasks should return 200 with page response`() {
        // given
        val page = 0
        val size = 10
        val pageResponse = PageResponse(
            content = listOf(sampleTaskResponse),
            page = page,
            size = size,
            totalElements = 1,
            totalPages = 1
        )

        whenever(taskService.getTasks(eq(page), eq(size), isNull()))
            .thenReturn(Mono.just(pageResponse))

        // when & then
        webTestClient.get()
            .uri("/api/tasks?page=$page&size=$size")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.content.length()").isEqualTo(1)
            .jsonPath("$.page").isEqualTo(page)
            .jsonPath("$.size").isEqualTo(size)
            .jsonPath("$.totalElements").isEqualTo(1)
            .jsonPath("$.totalPages").isEqualTo(1)
            .jsonPath("$.content[0].title").isEqualTo("Test Task")

        verify(taskService, times(1)).getTasks(eq(page), eq(size), isNull())
    }

    @Test
    fun `getTasks with status filter should return 200 with filtered tasks`() {
        // given
        val page = 0
        val size = 10
        val status = TaskStatus.IN_PROGRESS

        val filteredTask = sampleTaskResponse.copy(
            id = 2L,
            title = "In Progress Task",
            status = TaskStatus.IN_PROGRESS
        )

        val pageResponse = PageResponse(
            content = listOf(filteredTask),
            page = page,
            size = size,
            totalElements = 1,
            totalPages = 1
        )

        whenever(taskService.getTasks(eq(page), eq(size), eq(status)))
            .thenReturn(Mono.just(pageResponse))

        // when & then
        webTestClient.get()
            .uri("/api/tasks?page=$page&size=$size&status=${status.name}")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.content.length()").isEqualTo(1)
            .jsonPath("$.content[0].status").isEqualTo(status.name)

        verify(taskService, times(1)).getTasks(eq(page), eq(size), eq(status))
    }

    @Test
    fun `getTasks should use default page and size when not provided`() {
        // given
        val defaultPage = 0
        val defaultSize = 10
        val pageResponse = PageResponse<TaskResponse>(
            content = emptyList(),
            page = defaultPage,
            size = defaultSize,
            totalElements = 0,
            totalPages = 0
        )

        whenever(taskService.getTasks(eq(defaultPage), eq(defaultSize), isNull()))
            .thenReturn(Mono.just(pageResponse))

        // when & then
        webTestClient.get()
            .uri("/api/tasks")
            .exchange()
            .expectStatus().isOk

        verify(taskService, times(1)).getTasks(eq(defaultPage), eq(defaultSize), isNull())
    }

    @Test
    fun `updateTaskStatus should return 200 with updated task`() {
        // given
        val taskId = 1L
        val updatedTask = sampleTaskResponse.copy(
            status = TaskStatus.DONE,
            updatedAt = LocalDateTime.now().toString()
        )

        whenever(taskService.updateTaskStatus(eq(taskId), eq(TaskStatus.DONE)))
            .thenReturn(Mono.just(updatedTask))

        // when & then
        webTestClient.patch()
            .uri("/api/tasks/$taskId/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(sampleUpdateRequest)
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(taskId)
            .jsonPath("$.status").isEqualTo(TaskStatus.DONE.name)

        verify(taskService, times(1)).updateTaskStatus(eq(taskId), eq(TaskStatus.DONE))
    }

    @Test
    fun `updateTaskStatus should return 404 when task not found`() {
        // given
        val taskId = 999L

        whenever(taskService.updateTaskStatus(eq(taskId), eq(TaskStatus.DONE)))
            .thenReturn(Mono.error(TaskNotFoundException(taskId)))

        // when & then
        webTestClient.patch()
            .uri("/api/tasks/$taskId/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(sampleUpdateRequest)
            .exchange()
            .expectStatus().isNotFound

        verify(taskService, times(1)).updateTaskStatus(eq(taskId), eq(TaskStatus.DONE))
    }

    @Test
    fun `updateTaskStatus should return 400 when status is null`() {
        // given
        val taskId = 1L
        val invalidRequest = """{"status": null}"""

        // when & then
        webTestClient.patch()
            .uri("/api/tasks/$taskId/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(invalidRequest)
            .exchange()
            .expectStatus().isBadRequest

        verify(taskService, never()).updateTaskStatus(any(), any())
    }

    @Test
    fun `deleteTask should return 204 when task deleted`() {
        // given
        val taskId = 1L

        whenever(taskService.deleteTask(taskId))
            .thenReturn(Mono.empty())

        // when & then
        webTestClient.delete()
            .uri("/api/tasks/$taskId")
            .exchange()
            .expectStatus().isNoContent

        verify(taskService, times(1)).deleteTask(taskId)
    }

    @Test
    fun `deleteTask should return 404 when task not found`() {
        // given
        val taskId = 999L

        whenever(taskService.deleteTask(taskId))
            .thenReturn(Mono.error(TaskNotFoundException(taskId)))

        // when & then
        webTestClient.delete()
            .uri("/api/tasks/$taskId")
            .exchange()
            .expectStatus().isNotFound

        verify(taskService, times(1)).deleteTask(taskId)
    }

    @Test
    fun `getTasks should handle service error`() {
        // given
        val page = 0
        val size = 10

        whenever(taskService.getTasks(eq(page), eq(size), isNull()))
            .thenReturn(Mono.error(RuntimeException("Database error")))

        // when & then
        webTestClient.get()
            .uri("/api/tasks?page=$page&size=$size")
            .exchange()
            .expectStatus().is5xxServerError

        verify(taskService, times(1)).getTasks(eq(page), eq(size), isNull())
    }
}