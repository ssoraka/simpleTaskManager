package org.example.taskmanager.repository

import org.example.taskmanager.model.Task
import org.example.taskmanager.model.TaskStatus
import org.assertj.core.api.Assertions.assertThat
import org.example.taskmanager.AbstractIntegrationTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.simple.JdbcClient
import reactor.core.scheduler.Schedulers
import reactor.test.StepVerifier
import java.time.LocalDateTime

class TaskRepositoryTest : AbstractIntegrationTest() {

    @Autowired
    private lateinit var jdbcClient: JdbcClient

    private lateinit var taskRepository: TaskRepository

    @BeforeEach
    fun setUp() {
        taskRepository = TaskRepository(jdbcClient, Schedulers.boundedElastic())
        jdbcClient.sql("DELETE FROM tasks").update()
    }

    @Test
    fun `save should insert task and return with generated id`() {
        // given
        val now = LocalDateTime.now()
        val task = Task(
            id = null,
            title = "Test Task",
            description = "Test Description",
            status = TaskStatus.NEW,
            createdAt = now,
            updatedAt = now
        )

        // when
        val result = taskRepository.save(task)

        // then
        StepVerifier.create(result)
            .assertNext { savedTask ->
                assertThat(savedTask.id).isNotNull
                assertThat(savedTask.title).isEqualTo("Test Task")
                assertThat(savedTask.description).isEqualTo("Test Description")
                assertThat(savedTask.status).isEqualTo(TaskStatus.NEW)
            }
            .verifyComplete()
    }

    @Test
    fun `findById should return task when exists`() {
        // given
        val savedTask = createTestTask("Existing Task")

        // when
        val result = taskRepository.findById(savedTask.id!!)

        // then
        StepVerifier.create(result)
            .assertNext { foundTask ->
                assertThat(foundTask.id).isEqualTo(savedTask.id)
                assertThat(foundTask.title).isEqualTo("Existing Task")
            }
            .verifyComplete()
    }

    @Test
    fun `findById should return empty when task not exists`() {
        // when
        val result = taskRepository.findById(999L)

        // then
        StepVerifier.create(result)
            .verifyComplete()
    }

    @Test
    fun `findAll should return tasks with pagination`() {
        // given
        createTestTask("Task 1")
        createTestTask("Task 2")
        createTestTask("Task 3")

        // when
        val result = taskRepository.findAll(0, 2, null)

        // then
        StepVerifier.create(result.collectList())
            .assertNext { tasks ->
                assertThat(tasks).hasSize(2)
                assertThat(tasks[0].title).isEqualTo("Task 3")
            }
            .verifyComplete()
    }

    @Test
    fun `count should return total number of tasks`() {
        // given
        createTestTask("Task 1")
        createTestTask("Task 2")

        // when
        val result = taskRepository.count(null)

        // then
        StepVerifier.create(result)
            .assertNext { count ->
                assertThat(count).isEqualTo(2)
            }
            .verifyComplete()
    }

    @Test
    fun `updateStatus should update task status`() {
        // given
        val savedTask = createTestTask("Task to Update")
        val newStatus = TaskStatus.IN_PROGRESS
        val updatedAt = LocalDateTime.now()

        // when
        val result = taskRepository.updateStatus(savedTask.id!!, newStatus, updatedAt)

        // then
        StepVerifier.create(result)
            .assertNext { rowsUpdated ->
                assertThat(rowsUpdated).isEqualTo(1)
            }
            .verifyComplete()
    }

    @Test
    fun `deleteById should remove task`() {
        // given
        val savedTask = createTestTask("Task to Delete")

        // when
        val result = taskRepository.deleteById(savedTask.id!!)

        // then
        StepVerifier.create(result)
            .assertNext { rowsDeleted ->
                assertThat(rowsDeleted).isEqualTo(1)
            }
            .verifyComplete()
    }

    @Test
    fun `existsById should return true when task exists`() {
        // given
        val savedTask = createTestTask("Existing Task")

        // when
        val result = taskRepository.existsById(savedTask.id!!)

        // then
        StepVerifier.create(result)
            .assertNext { exists ->
                assertThat(exists).isTrue()
            }
            .verifyComplete()
    }

    private fun createTestTask(title: String, status: TaskStatus = TaskStatus.NEW): Task {
        val now = LocalDateTime.now()
        val task = Task(
            id = null,
            title = title,
            description = "Description for $title",
            status = status,
            createdAt = now,
            updatedAt = now
        )
        return taskRepository.save(task).block()!!
    }
}