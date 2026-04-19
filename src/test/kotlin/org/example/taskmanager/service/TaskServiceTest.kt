package org.example.taskmanager.service

import org.example.taskmanager.dto.request.CreateTaskRequest
import org.example.taskmanager.exception.TaskNotFoundException
import org.example.taskmanager.mapper.TaskMapper.toResponse
import org.example.taskmanager.model.Task
import org.example.taskmanager.model.TaskStatus
import org.example.taskmanager.repository.TaskRepository
import org.example.taskmanager.service.TaskService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.kotlin.any
import org.mockito.Mockito.anyLong
import org.mockito.kotlin.eq
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import reactor.test.StepVerifier
import java.time.LocalDateTime

@ExtendWith(MockitoExtension::class)
class TaskServiceTest {

    @Mock
    private lateinit var taskRepository: TaskRepository

    private lateinit var taskService: TaskService

    @BeforeEach
    fun setUp() {
        Mockito.clearInvocations(taskRepository)
        taskService = TaskService(taskRepository)
    }

    @Test
    fun `createTask should save and return task response`() {
        // given
        val request = CreateTaskRequest(
            title = "Test Task",
            description = "Test Description"
        )

        val now = LocalDateTime.now()
        val task = Task(
            id = 1L,
            title = request.title,
            description = request.description,
            status = TaskStatus.NEW,
            createdAt = now,
            updatedAt = now
        )

        val expectedResponse = task.toResponse()

        whenever(taskRepository.save(any())).thenReturn(Mono.just(task))

        // when
        val result = taskService.createTask(request)

        // then
        StepVerifier.create(result)
            .assertNext { response ->
                assertEquals(expectedResponse.id, response.id)
                assertEquals(expectedResponse.title, response.title)
                assertEquals(expectedResponse.description, response.description)
                assertEquals(expectedResponse.status, response.status)
            }
            .verifyComplete()

        verify(taskRepository, times(1)).save(any())
    }

    @Test
    fun `getTaskById should return task when exists`() {
        // given
        val taskId = 1L
        val task = createTestTask(taskId, "Test Task")
        val expectedResponse = task.toResponse()

        whenever(taskRepository.findById(taskId)).thenReturn(Mono.just(task))

        // when
        val result = taskService.getTaskById(taskId)

        // then
        StepVerifier.create(result)
            .assertNext { response ->
                assertEquals(expectedResponse.id, response.id)
                assertEquals(expectedResponse.title, response.title)
            }
            .verifyComplete()

        verify(taskRepository, times(1)).findById(taskId)
    }

    @Test
    fun `getTaskById should throw TaskNotFoundException when task not exists`() {
        // given
        val taskId = 999L
        whenever(taskRepository.findById(taskId)).thenReturn(Mono.empty())

        // when
        val result = taskService.getTaskById(taskId)

        // then
        StepVerifier.create(result)
            .expectError(TaskNotFoundException::class.java)
            .verify()

        verify(taskRepository, times(1)).findById(taskId)
    }

    @Test
    fun `getTasks should return page response with tasks`() {
        // given
        val page = 0
        val size = 10
        val status = null

        val tasks = listOf(
            createTestTask(1L, "Task 1"),
            createTestTask(2L, "Task 2")
        )

        val expectedResponses = tasks.map { it.toResponse() }

        whenever(taskRepository.findAll(page, size, status)).thenReturn(Flux.fromIterable(tasks))
        whenever(taskRepository.count(status)).thenReturn(Mono.just(2L))

        // when
        val result = taskService.getTasks(page, size, status)

        // then
        StepVerifier.create(result)
            .assertNext { pageResponse ->
                assertEquals(page, pageResponse.page)
                assertEquals(size, pageResponse.size)
                assertEquals(2L, pageResponse.totalElements)
                assertEquals(1, pageResponse.totalPages)
                assertEquals(expectedResponses.size, pageResponse.content.size)
                assertEquals(expectedResponses[0].title, pageResponse.content[0].title)
                assertEquals(expectedResponses[1].title, pageResponse.content[1].title)
            }
            .verifyComplete()

        verify(taskRepository, times(1)).findAll(page, size, status)
        verify(taskRepository, times(1)).count(status)
    }

    @Test
    fun `getTasks with status filter should return filtered tasks`() {
        // given
        val page = 0
        val size = 10
        val status = TaskStatus.IN_PROGRESS

        val tasks = listOf(
            createTestTask(1L, "Task 1", TaskStatus.IN_PROGRESS),
            createTestTask(2L, "Task 2", TaskStatus.IN_PROGRESS)
        )

        whenever(taskRepository.findAll(page, size, status)).thenReturn(Flux.fromIterable(tasks))
        whenever(taskRepository.count(status)).thenReturn(Mono.just(2L))

        // when
        val result = taskService.getTasks(page, size, status)

        // then
        StepVerifier.create(result)
            .assertNext { pageResponse ->
                assertEquals(2, pageResponse.content.size)
                assertTrue(pageResponse.content.all { it.status == TaskStatus.IN_PROGRESS })
            }
            .verifyComplete()

        verify(taskRepository, times(1)).findAll(page, size, status)
        verify(taskRepository, times(1)).count(status)
    }

    @Test
    fun `getTasks should return empty page when no tasks`() {
        // given
        val page = 0
        val size = 10
        val status = null

        whenever(taskRepository.findAll(page, size, status)).thenReturn(Flux.empty())
        whenever(taskRepository.count(status)).thenReturn(Mono.just(0L))

        // when
        val result = taskService.getTasks(page, size, status)

        // then
        StepVerifier.create(result)
            .assertNext { pageResponse ->
                assertEquals(0, pageResponse.content.size)
                assertEquals(0L, pageResponse.totalElements)
                assertEquals(0, pageResponse.totalPages)
            }
            .verifyComplete()
    }

    @Test
    fun `updateTaskStatus should update and return updated task`() {
        // given
        val taskId = 1L
        val newStatus = TaskStatus.DONE
        val existingTask = createTestTask(taskId, "Test Task", TaskStatus.IN_PROGRESS)
        val updatedTask = existingTask.copy(status = newStatus, updatedAt = LocalDateTime.now())

        whenever(taskRepository.existsById(taskId)).thenReturn(Mono.just(true))
        whenever(taskRepository.updateStatus(eq(taskId), eq(newStatus), any()))
            .thenReturn(Mono.just(1))
        whenever(taskRepository.findById(taskId)).thenReturn(Mono.just(updatedTask))

        // when
        val result = taskService.updateTaskStatus(taskId, newStatus)

        // then
        StepVerifier.create(result)
            .assertNext { response ->
                assertEquals(taskId, response.id)
                assertEquals(newStatus, response.status)
            }
            .verifyComplete()

        verify(taskRepository, times(1)).existsById(taskId)
        verify(taskRepository, times(1)).updateStatus(eq(taskId), eq(newStatus), any())
        verify(taskRepository, times(1)).findById(taskId)
    }

    @Test
    fun `updateTaskStatus should throw TaskNotFoundException when task not exists`() {
        // given
        val taskId = 999L
        val newStatus = TaskStatus.DONE

        whenever(taskRepository.existsById(taskId)).thenReturn(Mono.just(false))

        // when
        val result = taskService.updateTaskStatus(taskId, newStatus)

        // then
        StepVerifier.create(result)
            .expectError(TaskNotFoundException::class.java)
            .verify()

        verify(taskRepository, times(1)).existsById(taskId)
        verify(taskRepository, never()).updateStatus(anyLong(), any(), any())
    }

    @Test
    fun `deleteTask should delete task when exists`() {
        // given
        val taskId = 1L

        whenever(taskRepository.existsById(taskId)).thenReturn(Mono.just(true))
        whenever(taskRepository.deleteById(taskId)).thenReturn(Mono.just(1))

        // when
        val result = taskService.deleteTask(taskId)

        // then
        StepVerifier.create(result)
            .verifyComplete()

        verify(taskRepository, times(1)).existsById(taskId)
        verify(taskRepository, times(1)).deleteById(taskId)
    }

    @Test
    fun `deleteTask should throw TaskNotFoundException when task not exists`() {
        // given
        val taskId = 999L

        whenever(taskRepository.existsById(taskId)).thenReturn(Mono.just(false))

        // when
        val result = taskService.deleteTask(taskId)

        // then
        StepVerifier.create(result)
            .expectError(TaskNotFoundException::class.java)
            .verify()

        verify(taskRepository, times(1)).existsById(taskId)
        verify(taskRepository, never()).deleteById(anyLong())
    }

    @Test
    fun `updateTaskStatus should handle repository update failure`() {
        // given
        val taskId = 1L
        val newStatus = TaskStatus.DONE

        whenever(taskRepository.existsById(taskId)).thenReturn(Mono.just(true))
        whenever(taskRepository.updateStatus(eq(taskId), eq(newStatus), any()))
            .thenReturn(Mono.just(0))

        // when
        val result = taskService.updateTaskStatus(taskId, newStatus)

        // then
        StepVerifier.create(result)
            .expectError(TaskNotFoundException::class.java)
            .verify()

        verify(taskRepository, times(1)).existsById(taskId)
        verify(taskRepository, times(1)).updateStatus(eq(taskId), eq(newStatus), any())
        verify(taskRepository, never()).findById(anyLong())
    }

    private fun createTestTask(id: Long, title: String, status: TaskStatus = TaskStatus.NEW): Task {
        val now = LocalDateTime.now()
        return Task(
            id = id,
            title = title,
            description = "Description for $title",
            status = status,
            createdAt = now,
            updatedAt = now
        )
    }
}